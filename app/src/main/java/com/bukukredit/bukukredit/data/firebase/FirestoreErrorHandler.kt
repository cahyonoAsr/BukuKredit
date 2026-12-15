package com.bukukredit.bukukredit.data.firebase

import android.util.Log
import com.bukukredit.bukukredit.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

private fun maskEmailForDiagnostics(rawEmail: String?): String? {
    val clean = rawEmail?.trim().orEmpty()
    if (clean.isEmpty()) return null
    val atIdx = clean.indexOf('@')
    if (atIdx <= 1) return "***"
    val domain = clean.substring(atIdx + 1)
    return "${clean.take(2)}***@${domain.ifBlank { "***" }}"
}

private fun maskUidForDiagnostics(rawUid: String?): String? {
    val clean = rawUid?.trim().orEmpty()
    if (clean.isEmpty()) return null
    return if (clean.length <= 6) "***" else "${clean.take(4)}***${clean.takeLast(2)}"
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val isQuotaExhausted = com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(rootError)
    if (isQuotaExhausted) {
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted()
    }
    val isExpectedOfflineFallback = isQuotaExhausted ||
        (rootError is FirebaseFirestoreException && rootError.code == FirebaseFirestoreException.Code.UNAVAILABLE) ||
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.isNetworkFailure(rootError)

    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val currentUser = auth?.currentUser
    val isDebug = BuildConfig.DEBUG

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", if (isDebug) provider.email else maskEmailForDiagnostics(provider.email))
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("authenticated", currentUser != null)
        put("userId", if (isDebug) currentUser?.uid else maskUidForDiagnostics(currentUser?.uid))
        put("email", if (isDebug) currentUser?.email else maskEmailForDiagnostics(currentUser?.email))
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    if (isExpectedOfflineFallback) {
        Log.i(
            "FirestoreOfflineGuard",
            "Beralih ke Cache Lokal 100 MB (${operationType.value}) pada ${path ?: "unknown"}: ${
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.formatFriendlyErrorMessage(rootError.message)
            }"
        )
        return jsonString
    }

    if (isDebug) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    } else {
        Log.e(
            "FirestoreError",
            "Firestore Error (${operationType.value}) on ${path ?: "unknown"}: ${rootError.javaClass.simpleName}: ${rootError.message.orEmpty().take(160)}"
        )
    }
    return jsonString
}
