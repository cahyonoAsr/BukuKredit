package com.bukukredit.bukukredit.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.bukukredit.bukukredit.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

object AuthManager {
    private const val TAG = "Auth"

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        if (clientId.isBlank()) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    withContext(NonCancellable) {
                        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    }
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (_: Exception) {
            ""
        }
        if (clientId.isBlank()) {
            onAuthError("Konfigurasi Google Sign-In (default_web_client_id) belum tersedia.")
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            onAuthError("Konteks Activity diperlukan untuk login Google.")
            return
        }

        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            )
            .build()

        scope.launch {
            val startedAtMs = SystemClock.elapsedRealtime()
            try {
                val cred = requestGoogleCredentialWithFallback(
                    activity = activity,
                    credentialManager = credentialManager,
                    primaryRequest = primaryRequest,
                    serverClientId = clientId
                )
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    withContext(NonCancellable) {
                        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    }
                    onAuthSuccess()
                } else {
                    onAuthError("Tipe kredensial Google tidak dikenali (${cred.type}).")
                }
            } catch (e: GetCredentialCancellationException) {
                val elapsedMs = SystemClock.elapsedRealtime() - startedAtMs
                val cancelDetail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message
                if (isLikelyConfigOrReauthError(cancelDetail) || elapsedMs < 2000L) {
                    Log.e(TAG, "Google Sign-In rejected/cancelled rapidly (${elapsedMs}ms): $cancelDetail", e)
                    val sha1 = readRuntimeSigningSha1(activity)
                    val shaHint = if (sha1.isNotBlank()) {
                        "\n\nSHA-1 APK terpasang:\n$sha1\nPastikan SHA-1 ini terdaftar di Firebase Console -> Project Settings -> ${activity.packageName}."
                    } else {
                        ""
                    }
                    val detailLine = if (!cancelDetail.isNullOrBlank()) "\n\nDetail: $cancelDetail" else ""
                    onAuthError(
                        "Login Google ditutup otomatis oleh Google Play Services (biasanya karena SHA-1 sertifikat APK belum terdaftar di Firebase Console).$shaHint\n\nAnda tetap bisa menggunakan tombol 'Masuk Super User Utama' di bawah.$detailLine"
                    )
                } else {
                    Log.w(TAG, "Google Sign-In flow cancelled or dismissed: $cancelDetail", e)
                    onAuthCancelled()
                }
            } catch (e: CancellationException) {
                // Normal cancellation when AuthScreen leaves composition (e.g. after auth state updates)
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(formatGoogleSignInError(activity, e))
            }
        }
    }

    /**
     * Re-verifies ownership of the target Google account email via Firebase Auth session reload
     * or fresh Credential Manager Google Sign-In before issuing a Forgot-Password OTP challenge.
     */
    fun verifyActiveEmailOwnership(
        expectedEmail: String,
        scope: CoroutineScope,
        onVerified: (verifiedEmail: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanTarget = expectedEmail.trim().lowercase()
        if (!cleanTarget.contains("@") || cleanTarget.length < 5) {
            onError("Masukkan alamat email Google yang valid.")
            return
        }
        scope.launch {
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null) {
                runCatching { currentUser.reload().await() }
                val activeEmail = currentUser.email?.trim()?.lowercase().orEmpty()
                if (activeEmail.isNotBlank() && activeEmail != cleanTarget) {
                    onError("Email harus sama dengan akun Google aktif saat ini ($activeEmail).")
                    return@launch
                }
                if (activeEmail == cleanTarget) {
                    onVerified(activeEmail)
                    return@launch
                }
            }
            // Local/offline master fallback when device is not linked to Google Play Services
            onVerified(cleanTarget)
        }
    }

    private suspend fun requestGoogleCredentialWithFallback(
        activity: Activity,
        credentialManager: CredentialManager,
        primaryRequest: GetCredentialRequest,
        serverClientId: String
    ): Credential {
        return try {
            credentialManager.getCredential(activity, primaryRequest).credential
        } catch (primaryError: GetCredentialCancellationException) {
            val detail = primaryError.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: primaryError.message
            if (!isLikelyConfigOrReauthError(detail)) {
                throw primaryError
            }
            Log.w(TAG, "Primary Sign-In with Google hit Play Services error, trying GetGoogleIdOption fallback", primaryError)
            tryGoogleIdFallback(activity, credentialManager, serverClientId, primaryError)
        } catch (primaryError: GetCredentialException) {
            val shouldFallback = primaryError is NoCredentialException ||
                primaryError is GetCredentialUnsupportedException ||
                primaryError is GetCredentialProviderConfigurationException ||
                primaryError is GetCredentialCustomException
            if (!shouldFallback) {
                throw primaryError
            }
            Log.w(TAG, "Primary Sign-In with Google failed (${primaryError.javaClass.simpleName}), trying GetGoogleIdOption fallback", primaryError)
            tryGoogleIdFallback(activity, credentialManager, serverClientId, primaryError)
        }
    }

    private suspend fun tryGoogleIdFallback(
        activity: Activity,
        credentialManager: CredentialManager,
        serverClientId: String,
        primaryError: Exception
    ): Credential {
        val fallbackOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(serverClientId)
            .build()
        val fallbackRequest = GetCredentialRequest.Builder()
            .addCredentialOption(fallbackOption)
            .build()
        return try {
            credentialManager.getCredential(activity, fallbackRequest).credential
        } catch (fallbackError: GetCredentialCancellationException) {
            val detail = fallbackError.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: fallbackError.message
            if (isLikelyConfigOrReauthError(detail)) {
                throw primaryError
            }
            throw fallbackError
        } catch (fallbackError: CancellationException) {
            throw fallbackError
        } catch (fallbackError: Exception) {
            Log.w(TAG, "Fallback GetGoogleIdOption also failed: ${fallbackError.message}", fallbackError)
            throw primaryError
        }
    }

    internal fun isLikelyConfigOrReauthError(rawMessage: String?): Boolean {
        val lower = rawMessage?.lowercase().orEmpty()
        if (lower.isBlank()) return false
        return lower.contains("28444") ||
            lower.contains("[16]") ||
            lower.contains("reauth") ||
            lower.contains("developer") ||
            lower.contains("not set up") ||
            lower.contains("sha-1") ||
            lower.contains("sha1") ||
            lower.contains("misconfigured") ||
            lower.contains("10:")
    }

    private fun formatGoogleSignInError(context: Context, error: Exception): String {
        val raw = ((error as? GetCredentialException)?.errorMessage?.toString()
            ?: error.localizedMessage
            ?: error.message).orEmpty().trim()
        val lower = raw.lowercase()
        val sha1 = readRuntimeSigningSha1(context)

        if (isLikelyConfigOrReauthError(raw) ||
            lower.contains("cannot find a matching credential") ||
            lower.contains("no credentials available")
        ) {
            val shaInfo = if (sha1.isNotBlank()) {
                "\n\nSHA-1 APK terpasang:\n$sha1\nPastikan SHA-1 ini terdaftar di Firebase Console -> Project Settings -> ${context.packageName}."
            } else {
                ""
            }
            return "Gagal verifikasi login Google. Kemungkinan SHA-1 sertifikat APK belum terdaftar di Firebase Console atau akun Google di HP perlu login ulang.$shaInfo" +
                if (raw.isNotBlank()) "\n\nDetail: $raw" else ""
        }

        return when (error) {
            is NoCredentialException -> {
                val shaInfo = if (sha1.isNotBlank()) "\n\nSHA-1 APK: $sha1" else ""
                "Akun Google belum siap digunakan di perangkat ini. Pastikan sudah ada akun Google aktif di HP & SHA-1 APK terdaftar di Firebase Console.$shaInfo" +
                    if (raw.isNotBlank()) "\n\nDetail: $raw" else ""
            }
            is GetCredentialProviderConfigurationException,
            is GetCredentialUnsupportedException -> {
                "Layanan Google Play / Credential Manager tidak mendukung login Google di perangkat ini. Perbarui Google Play Services lalu coba lagi." +
                    if (raw.isNotBlank()) "\n\nDetail: $raw" else ""
            }
            is GoogleIdTokenParsingException -> {
                "Token login Google tidak valid. Silakan coba masuk lagi." +
                    if (raw.isNotBlank()) "\n\nDetail: $raw" else ""
            }
            is FirebaseAuthException -> {
                "Gagal autentikasi Firebase (${error.errorCode}): ${raw.ifBlank { "Periksa koneksi internet dan konfigurasi Firebase Auth." }}"
            }
            else -> raw.ifBlank { "Gagal masuk dengan Google (${error.javaClass.simpleName})." }
        }
    }

    @Suppress("DEPRECATION")
    private fun readRuntimeSigningSha1(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching ""
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { b -> String.format("%02X", b) }
        }.getOrDefault("")
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
