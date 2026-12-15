package com.bukukredit.bukukredit.data.firebase

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import java.util.UUID

private const val TAG = "AppCheckInit"

// App Check contract keys defined by Firebase SDK and AI Studio runtime harness.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val META_PREFS_NAME = "bukukredit_appcheck_meta"
private const val META_VERIFIED_DEBUG_TOKEN = "verified_intent_debug_token"
private const val META_MANUAL_DEBUG_TOKEN = "manual_user_debug_token"
private const val META_LOCAL_DEVICE_DEBUG_UUID = "local_device_debug_uuid"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val APP_CHECK_UUID_REGEX = Regex(
    "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
)

data class AppCheckVerificationResult(
    val success: Boolean,
    val providerMode: String,
    val detail: String,
    val signingSha256: String,
    val isRateLimited: Boolean = false
)

data class AppCheckUiSnapshot(
    val isInitialized: Boolean = false,
    val providerMode: String = "Belum diinisialisasi",
    val hasDebugToken: Boolean = false,
    val isManualDebugTokenActive: Boolean = false,
    val activeManualDebugToken: String = "",
    val lastTokenVerified: Boolean = false,
    val lastTokenError: String? = null,
    val isRateLimitedBackoff: Boolean = false,
    val needsProcessRestartForTokenChange: Boolean = false,
    val runtimeSigningSha256: String = ""
)

sealed interface SaveManualDebugTokenResult {
    data class AppliedImmediately(val normalizedUuid: String) : SaveManualDebugTokenResult
    data class SavedRequiresRestart(val normalizedUuid: String) : SaveManualDebugTokenResult
    data class Cleared(val requiresRestart: Boolean) : SaveManualDebugTokenResult
    data class InvalidFormat(val reason: String) : SaveManualDebugTokenResult
}

object AppCheckState {
    private val _uiState = MutableStateFlow(AppCheckUiSnapshot())
    val uiState: StateFlow<AppCheckUiSnapshot> = _uiState.asStateFlow()

    @Volatile
    var isInitialized: Boolean = false
        internal set

    @Volatile
    var providerMode: String = "Belum diinisialisasi"
        internal set

    @Volatile
    var hasDebugToken: Boolean = false
        internal set

    @Volatile
    var isManualDebugTokenActive: Boolean = false
        internal set

    @Volatile
    var activeManualDebugToken: String = ""
        internal set

    @Volatile
    var lastTokenVerified: Boolean = false
        internal set

    @Volatile
    var lastTokenError: String? = null
        internal set

    @Volatile
    var isRateLimitedBackoff: Boolean = false
        internal set

    @Volatile
    var hasInstalledDebugProviderInProcess: Boolean = false
        internal set

    @Volatile
    var hasInstalledRecaptchaProviderInProcess: Boolean = false
        internal set

    @Volatile
    var runtimeSigningSha256: String = ""
        internal set

    @Volatile
    var appContextRef: Context? = null
        internal set

    val needsProcessRestartForTokenChange: Boolean
        get() = hasInstalledDebugProviderInProcess || isRateLimitedBackoff

    internal fun publishSnapshot() {
        _uiState.value = AppCheckUiSnapshot(
            isInitialized = isInitialized,
            providerMode = providerMode,
            hasDebugToken = hasDebugToken,
            isManualDebugTokenActive = isManualDebugTokenActive,
            activeManualDebugToken = activeManualDebugToken,
            lastTokenVerified = lastTokenVerified,
            lastTokenError = lastTokenError,
            isRateLimitedBackoff = isRateLimitedBackoff,
            needsProcessRestartForTokenChange = needsProcessRestartForTokenChange,
            runtimeSigningSha256 = runtimeSigningSha256
        )
    }
}

private val verifyTokenMutex = Mutex()

fun isValidAppCheckDebugUuid(token: String?): Boolean {
    val clean = token?.trim().orEmpty()
    return clean.isNotEmpty() && APP_CHECK_UUID_REGEX.matches(clean)
}

fun isTooManyAttemptsMessage(message: String?): Boolean {
    val lower = message?.lowercase().orEmpty()
    return lower.contains("too many attempts") || lower.contains("too_many_attempts")
}

private fun resolveRecaptchaSiteKey(context: Context): String {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    val byName = if (resId != 0) context.getString(resId).trim() else ""
    if (byName.isNotBlank()) return byName
    return runCatching { context.getString(R.string.recaptcha_site_key).trim() }.getOrDefault("")
}

@Suppress("DEPRECATION")
private fun readRuntimeSigningSha256(context: Context): String {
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
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        digest.joinToString(":") { b -> String.format("%02X", b) }
    }.getOrDefault("")
}

/**
 * Configures Firebase App Check before any Firebase operation (AI Logic, Firestore, Auth).
 * Must be invoked as the first call in MainActivity.onCreate() after super.onCreate(),
 * and in MainActivity.onNewIntent() whenever a launch intent carries a debug token.
 * NEVER call from Application.onCreate() or MY_PACKAGE_REPLACED BroadcastReceiver.
 *
 * NOTE: Intentionally does NOT force-refresh tokens synchronously on startup so Firebase SDK's
 * internal RetryManager does not enter "Too many attempts." exponential backoff.
 */
fun configureAppCheck(context: Context, intent: Intent? = null) {
    val appCtx = context.applicationContext
    AppCheckState.appContextRef = appCtx
    if (AppCheckState.runtimeSigningSha256.isBlank()) {
        AppCheckState.runtimeSigningSha256 = readRuntimeSigningSha256(appCtx)
    }
    try {
        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(appCtx).isEmpty()) {
            FirebaseApp.initializeApp(appCtx)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = appCtx.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val tokenPrefs = appCtx.getSharedPreferences(
            "$TOKEN_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = appCtx.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            val rawManualToken = metaPrefs.getString(META_MANUAL_DEBUG_TOKEN, null)?.trim()
            val validManualToken = if (!rawManualToken.isNullOrEmpty() && isValidAppCheckDebugUuid(rawManualToken)) {
                rawManualToken
            } else {
                if (!rawManualToken.isNullOrEmpty()) {
                    // Clean up legacy invalid/non-UUID token (e.g., accidentally pasted FCM token)
                    metaPrefs.edit().remove(META_MANUAL_DEBUG_TOKEN).commit()
                    debugPrefs.edit().clear().commit()
                    tokenPrefs.edit().clear().commit()
                    Log.w(TAG, "Removed invalid non-UUID manual App Check debug token from preferences.")
                }
                null
            }
            val previouslyVerifiedToken = metaPrefs.getString(META_VERIFIED_DEBUG_TOKEN, null)?.trim()

            when {
                // Case 1: Fresh debug token provided via launch Intent (AI Studio Streaming Emulator / CI)
                !intentToken.isNullOrEmpty() -> {
                    val previousSecret = debugPrefs.getString(DEBUG_SECRET_KEY, null)?.trim()
                    // CRITICAL: MUST use synchronous commit() BEFORE FirebaseAppCheck.getInstance().
                    debugPrefs.edit()
                        .putString(DEBUG_SECRET_KEY, intentToken)
                        .commit()
                    metaPrefs.edit()
                        .putString(META_VERIFIED_DEBUG_TOKEN, intentToken)
                        .commit()
                    if (previousSecret != intentToken) {
                        tokenPrefs.edit().clear().commit()
                    }

                    val appCheck = FirebaseAppCheck.getInstance()
                    appCheck.setTokenAutoRefreshEnabled(true)
                    appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    AppCheckState.hasInstalledDebugProviderInProcess = true
                    AppCheckState.hasDebugToken = true
                    AppCheckState.isManualDebugTokenActive = false
                    AppCheckState.activeManualDebugToken = ""
                    AppCheckState.isInitialized = true
                    AppCheckState.providerMode = "Debug Attestation Aktif (Emulator)"
                    Log.d(TAG, "App Check debug secret configured synchronously from Intent.")
                }

                // Case 2: Valid manual UUID debug token explicitly saved by user on physical phone (Debug APK)
                !validManualToken.isNullOrEmpty() -> {
                    val previousSecret = debugPrefs.getString(DEBUG_SECRET_KEY, null)?.trim()
                    // CRITICAL: MUST use synchronous commit() BEFORE FirebaseAppCheck.getInstance().
                    debugPrefs.edit()
                        .putString(DEBUG_SECRET_KEY, validManualToken)
                        .commit()
                    if (previousSecret != validManualToken) {
                        tokenPrefs.edit().clear().commit()
                    }

                    val appCheck = FirebaseAppCheck.getInstance()
                    appCheck.setTokenAutoRefreshEnabled(true)
                    appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    AppCheckState.hasInstalledDebugProviderInProcess = true
                    AppCheckState.hasDebugToken = true
                    AppCheckState.isManualDebugTokenActive = true
                    AppCheckState.activeManualDebugToken = validManualToken
                    AppCheckState.isInitialized = true
                    AppCheckState.providerMode = "Debug Token Manual (HP)"
                    Log.d(TAG, "App Check debug secret configured from user manual UUID token.")
                }

                // Case 3: Reopened in emulator without extra, reuse previously verified harness debug token
                !previouslyVerifiedToken.isNullOrEmpty() -> {
                    debugPrefs.edit()
                        .putString(DEBUG_SECRET_KEY, previouslyVerifiedToken)
                        .commit()

                    val appCheck = FirebaseAppCheck.getInstance()
                    appCheck.setTokenAutoRefreshEnabled(true)
                    appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    AppCheckState.hasInstalledDebugProviderInProcess = true
                    AppCheckState.hasDebugToken = true
                    AppCheckState.isManualDebugTokenActive = false
                    AppCheckState.activeManualDebugToken = ""
                    AppCheckState.isInitialized = true
                    AppCheckState.providerMode = "Debug Attestation Aktif (Auto-Refresh)"
                    Log.d(TAG, "App Check debug secret restored from verified harness cache.")
                }

                // Case 4: Debug APK sideloaded onto a real phone (no emulator intent extra & no manual token)
                else -> {
                    val siteKey = resolveRecaptchaSiteKey(appCtx)
                    if (siteKey.isNotBlank()) {
                        if (debugPrefs.contains(DEBUG_SECRET_KEY)) {
                            debugPrefs.edit().clear().commit()
                            tokenPrefs.edit().clear().commit()
                        }

                        val appCheck = FirebaseAppCheck.getInstance()
                        appCheck.setTokenAutoRefreshEnabled(true)
                        appCheck.installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        AppCheckState.hasInstalledRecaptchaProviderInProcess = true
                        AppCheckState.hasDebugToken = false
                        AppCheckState.isManualDebugTokenActive = false
                        AppCheckState.activeManualDebugToken = ""
                        AppCheckState.isInitialized = true
                        AppCheckState.providerMode = "reCAPTCHA Enterprise (APK HP)"
                        Log.d(TAG, "No debug token in Intent; installed RecaptchaAppCheckProviderFactory.")
                    } else {
                        val appCheck = FirebaseAppCheck.getInstance()
                        appCheck.setTokenAutoRefreshEnabled(true)
                        appCheck.installAppCheckProviderFactory(
                            DebugAppCheckProviderFactory.getInstance()
                        )
                        AppCheckState.hasInstalledDebugProviderInProcess = true
                        AppCheckState.hasDebugToken = false
                        AppCheckState.isManualDebugTokenActive = false
                        AppCheckState.activeManualDebugToken = ""
                        AppCheckState.isInitialized = true
                        AppCheckState.providerMode = "Debug Attestation (Menunggu Token)"
                        Log.w(TAG, "No debug token and no recaptcha_site_key found.")
                    }
                }
            }
        } else {
            // Release APK: Look up recaptcha_site_key safely
            val siteKey = resolveRecaptchaSiteKey(appCtx)
            if (siteKey.isNotBlank()) {
                val appCheck = FirebaseAppCheck.getInstance()
                appCheck.setTokenAutoRefreshEnabled(true)
                appCheck.installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                AppCheckState.hasInstalledRecaptchaProviderInProcess = true
                AppCheckState.hasDebugToken = false
                AppCheckState.isManualDebugTokenActive = false
                AppCheckState.activeManualDebugToken = ""
                AppCheckState.isInitialized = true
                AppCheckState.providerMode = "reCAPTCHA Enterprise Aktif (Rilis)"
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for release build.")
            } else {
                AppCheckState.isInitialized = false
                AppCheckState.providerMode = "Kunci reCAPTCHA tidak ditemukan"
                Log.e(TAG, "recaptcha_site_key resource missing or blank.")
            }
        }
    } catch (e: Exception) {
        AppCheckState.isInitialized = false
        AppCheckState.lastTokenVerified = false
        AppCheckState.lastTokenError = e.localizedMessage ?: e.javaClass.simpleName
        AppCheckState.providerMode = "Gagal inisialisasi: ${AppCheckState.lastTokenError}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    } finally {
        AppCheckState.publishSnapshot()
    }
}

/**
 * Returns a stable UUID for this physical device that the user can register in
 * Firebase Console -> App Check -> Apps -> Manage debug tokens.
 */
fun getOrCreateLocalDeviceDebugUuid(context: Context): String {
    val appCtx = context.applicationContext
    val metaPrefs = appCtx.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
    val manual = metaPrefs.getString(META_MANUAL_DEBUG_TOKEN, null)?.trim()
    if (isValidAppCheckDebugUuid(manual)) return manual!!

    val storedLocal = metaPrefs.getString(META_LOCAL_DEVICE_DEBUG_UUID, null)?.trim()
    if (isValidAppCheckDebugUuid(storedLocal)) return storedLocal!!

    val generated = UUID.randomUUID().toString()
    metaPrefs.edit().putString(META_LOCAL_DEVICE_DEBUG_UUID, generated).commit()
    return generated
}

fun getSavedManualDebugAppCheckToken(context: Context): String {
    val raw = context.applicationContext
        .getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
        .getString(META_MANUAL_DEBUG_TOKEN, null)
        ?.trim()
        .orEmpty()
    return if (isValidAppCheckDebugUuid(raw)) raw else ""
}

fun hasManualDebugAppCheckToken(context: Context): Boolean {
    return getSavedManualDebugAppCheckToken(context).isNotBlank()
}

/**
 * Validates and persists a Firebase Console App Check Debug Token UUID locally.
 *
 * IMPORTANT: Firebase's DebugAppCheckProvider is a singleton inside FirebaseApp that reads
 * DEBUG_SECRET once on first creation and holds an in-memory RetryManager.
 * - If DebugAppCheckProvider has NOT been instantiated yet in this process and there is no
 *   active rate-limit backoff, this installs it immediately without needing a restart.
 * - If DebugAppCheckProvider WAS already instantiated (or SDK is in "Too many attempts." backoff),
 *   this synchronously commits the new UUID and returns SavedRequiresRestart so the UI can cleanly
 *   restart the app process to apply the fresh token with zero RetryManager backoff.
 */
fun saveManualDebugAppCheckToken(context: Context, rawToken: String?): SaveManualDebugTokenResult {
    val appCtx = context.applicationContext
    val clean = rawToken?.trim().orEmpty()
    val metaPrefs = appCtx.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

    if (FirebaseApp.getApps(appCtx).isEmpty()) {
        FirebaseApp.initializeApp(appCtx)
    }
    val persistenceKey = FirebaseApp.getInstance().persistenceKey
    val debugPrefs = appCtx.getSharedPreferences("$DEBUG_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)
    val tokenPrefs = appCtx.getSharedPreferences("$TOKEN_STORE_PREFIX$persistenceKey", Context.MODE_PRIVATE)

    if (clean.isEmpty()) {
        metaPrefs.edit().remove(META_MANUAL_DEBUG_TOKEN).commit()
        debugPrefs.edit().clear().commit()
        tokenPrefs.edit().clear().commit()
        AppCheckState.isManualDebugTokenActive = false
        AppCheckState.activeManualDebugToken = ""
        AppCheckState.lastTokenVerified = false
        AppCheckState.lastTokenError = null

        val needsRestart = AppCheckState.hasInstalledDebugProviderInProcess || AppCheckState.isRateLimitedBackoff
        if (!needsRestart) {
            configureAppCheck(appCtx, null)
        } else {
            AppCheckState.providerMode = "Mode Otomatis (Perlu Mulai Ulang)"
            AppCheckState.publishSnapshot()
        }
        return SaveManualDebugTokenResult.Cleared(requiresRestart = needsRestart)
    }

    if (!isValidAppCheckDebugUuid(clean)) {
        val looksLikeFcm = clean.contains(":") || clean.length > 45
        val reason = if (looksLikeFcm) {
            "Token ini terlihat seperti Token FCM (notifikasi), bukan Debug Token App Check. " +
                "Debug Token App Check harus berbentuk UUID 36 karakter (contoh: a1b2c3d4-e5f6-7890-abcd-ef1234567890) " +
                "dari Firebase Console -> App Check -> Apps -> Manage debug tokens."
        } else {
            "Format Debug Token tidak valid. Harus berupa UUID 36 karakter (format 8-4-4-4-12 dengan tanda '-'), " +
                "bukan teks biasa atau potongan token."
        }
        return SaveManualDebugTokenResult.InvalidFormat(reason)
    }

    // Synchronous .commit() guarantees the new UUID is on disk before any provider reads it.
    metaPrefs.edit()
        .putString(META_MANUAL_DEBUG_TOKEN, clean)
        .putString(META_LOCAL_DEVICE_DEBUG_UUID, clean)
        .commit()
    debugPrefs.edit()
        .putString(DEBUG_SECRET_KEY, clean)
        .commit()
    tokenPrefs.edit()
        .clear()
        .commit()

    AppCheckState.lastTokenVerified = false
    AppCheckState.lastTokenError = null

    val requiresRestart = AppCheckState.hasInstalledDebugProviderInProcess || AppCheckState.isRateLimitedBackoff
    return if (requiresRestart) {
        AppCheckState.hasDebugToken = true
        AppCheckState.isManualDebugTokenActive = true
        AppCheckState.activeManualDebugToken = clean
        AppCheckState.providerMode = "Debug Token Manual (Menunggu Mulai Ulang)"
        AppCheckState.publishSnapshot()
        SaveManualDebugTokenResult.SavedRequiresRestart(clean)
    } else {
        configureAppCheck(appCtx, null)
        SaveManualDebugTokenResult.AppliedImmediately(clean)
    }
}

/**
 * Cleanly restarts the application into a brand-new OS process so FirebaseAppCheck and
 * DebugAppCheckProvider initialize fresh from committed SharedPreferences with zero RetryManager backoff.
 */
fun restartAppForAppCheck(context: Context) {
    val appCtx = context.applicationContext
    val launchIntent = appCtx.packageManager.getLaunchIntentForPackage(appCtx.packageName) ?: return
    val component = launchIntent.component ?: return
    val restartIntent = Intent.makeRestartActivityTask(component)
    appCtx.startActivity(restartIntent)
    if (context is Activity) {
        context.finishAffinity()
    }
    Runtime.getRuntime().exit(0)
}

/**
 * Verifies App Check token exchange directly and returns the real underlying reason if it fails.
 * Defaults to forceRefresh = false so valid cached tokens are reused without triggering
 * Firebase App Check SDK's "Too many attempts." exponential backoff.
 */
suspend fun verifyAppCheckTokenNow(forceRefresh: Boolean = false): AppCheckVerificationResult {
    return verifyTokenMutex.withLock {
        val appCtx = AppCheckState.appContextRef
        val sha256 = AppCheckState.runtimeSigningSha256.ifBlank {
            if (appCtx != null) readRuntimeSigningSha256(appCtx) else ""
        }
        try {
            val result = withTimeoutOrNull(12_000L) {
                FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh).await()
            }
            if (result != null && result.token.isNotBlank()) {
                AppCheckState.lastTokenVerified = true
                AppCheckState.lastTokenError = null
                AppCheckState.isRateLimitedBackoff = false
                AppCheckState.publishSnapshot()
                AppCheckVerificationResult(
                    success = true,
                    providerMode = AppCheckState.providerMode,
                    detail = "Token App Check valid & aktif (${AppCheckState.providerMode}).",
                    signingSha256 = sha256,
                    isRateLimited = false
                )
            } else {
                AppCheckState.lastTokenVerified = false
                AppCheckState.lastTokenError = "Timeout saat mengambil token App Check"
                AppCheckState.publishSnapshot()
                AppCheckVerificationResult(
                    success = false,
                    providerMode = AppCheckState.providerMode,
                    detail = "Waktu habis saat meminta token App Check. Periksa koneksi internet & Google Play Services di HP.",
                    signingSha256 = sha256,
                    isRateLimited = false
                )
            }
        } catch (e: Exception) {
            val raw = e.localizedMessage ?: e.javaClass.simpleName
            val rateLimited = isTooManyAttemptsMessage(raw)
            AppCheckState.lastTokenVerified = false
            AppCheckState.lastTokenError = raw
            if (rateLimited) {
                AppCheckState.isRateLimitedBackoff = true
            }
            AppCheckState.publishSnapshot()
            Log.e(TAG, "Direct App Check token verification failed: $raw", e)
            val friendlyDetail = if (rateLimited) {
                "Firebase App Check sedang menahan percobaan sementara ('Too many attempts.') karena percobaan sebelumnya gagal. " +
                    "Pastikan UUID Debug Token sudah didaftarkan di Firebase Console -> App Check -> Apps -> Manage debug tokens, lalu ketuk tombol 'Mulai Ulang Aplikasi' untuk mereset batas percobaan."
            } else {
                raw
            }
            AppCheckVerificationResult(
                success = false,
                providerMode = AppCheckState.providerMode,
                detail = friendlyDetail,
                signingSha256 = sha256,
                isRateLimited = rateLimited
            )
        }
    }
}

/**
 * Records an App Check rejection from runtime Firebase calls without ever clobbering
 * the user's explicit manual Debug Token or emulator debug provider.
 */
fun recordAppCheckRuntimeError(error: Throwable?) {
    val raw = error?.localizedMessage ?: error?.javaClass?.simpleName ?: return
    AppCheckState.lastTokenVerified = false
    AppCheckState.lastTokenError = raw
    if (isTooManyAttemptsMessage(raw)) {
        AppCheckState.isRateLimitedBackoff = true
    }
    AppCheckState.publishSnapshot()
}

/**
 * Automatically applies a Firebase App Check Debug Token UUID assigned by Master Super Admin
 * (from the Super User's Firestore license) onto the Super User's physical device in Debug builds.
 * Never overrides an active AI Studio Streaming Emulator launch-intent token.
 * Returns null if no change was needed (already applied or not applicable).
 */
fun syncAssignedAppCheckTokenFromSuperAdmin(
    context: Context,
    assignedToken: String?
): SaveManualDebugTokenResult? {
    if (!BuildConfig.DEBUG) return null
    val clean = assignedToken?.trim().orEmpty()
    if (!isValidAppCheckDebugUuid(clean)) return null

    val appCtx = context.applicationContext
    val metaPrefs = appCtx.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
    val hasEmulatorToken = !metaPrefs.getString(META_VERIFIED_DEBUG_TOKEN, null).isNullOrBlank()
    if (hasEmulatorToken) return null

    val currentManual = getSavedManualDebugAppCheckToken(appCtx)
    if (currentManual.equals(clean, ignoreCase = true) && AppCheckState.isManualDebugTokenActive) {
        return null
    }
    return saveManualDebugAppCheckToken(appCtx, clean)
}

/**
 * Safe no-op retained for binary/source compatibility:
 * NEVER silently overwrites a user's manual Debug Token or emulator debug token
 * with reCAPTCHA Enterprise mid-session.
 */
fun recoverAppCheckProviderOnRejection() {
    Log.d(TAG, "Preserving active App Check provider (${AppCheckState.providerMode}) without automatic override.")
}
