package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AdaptiveBatteryProfile(val labelId: String) {
    BALANCED("Seimbang"),
    DEEP_ECO("Hemat Ekstra")
}

data class AiGuardianSettings(
    val autoAntiLagAndUnstick: Boolean = true,
    val creditScreenAntiScreenshot: Boolean = true,
    val biometricPromptEnabled: Boolean = false,
    val globalCrashAutoRecoveryEnabled: Boolean = true,
    val pauseAnimationsInBackground: Boolean = true,
    val strictInputSanitizationEnabled: Boolean = true,
    val autoDisableBlurWhileScrolling: Boolean = true,
    val antiDuplicateTransactionGuard: Boolean = true,
    val nominalAnomalyGuardEnabled: Boolean = true,
    val autoPrivacyCurtainEnabled: Boolean = true
)

data class AppIntelligenceSnapshot(
    val settings: AiGuardianSettings = AiGuardianSettings(),
    val activeBatteryProfile: AdaptiveBatteryProfile = AdaptiveBatteryProfile.BALANCED,
    val pendingCrashRecoveryNote: String? = null
)

data class SelfHealCheckResult(
    val repairedIssuesCount: Int = 0,
    val dataAnomaliesDetected: Int = 0,
    val stuckStateCleared: Boolean = false,
    val syncRecoveryTriggered: Boolean = false,
    val summary: String = "Kondisi aplikasi sehat."
)

/**
 * Pengganti ultra-ringan untuk AppIntelligenceGuardian (1.345 baris -> ~115 baris).
 * Menghapus watchdog looper, histogram aktivitas, audit keamanan berat, dan polling memori.
 * Hanya mempertahankan preferensi Kunci Biometrik Sidik Jari, Anti-Screenshot Kredit,
 * dan pengaman anti-transaksi ganda secara instan tanpa beban RAM/CPU.
 */
object AppIntelligenceGuardian {
    private const val PREFS_NAME = "bukukredit_ai_guardian_prefs"
    private const val KEY_CREDIT_ANTI_SCREENSHOT = "credit_screen_anti_screenshot"
    private const val KEY_BIOMETRIC_PROMPT = "biometric_prompt_enabled"
    private const val KEY_AUTO_PRIVACY_CURTAIN = "auto_privacy_curtain"
    private const val KEY_PENDING_CRASH_NOTE = "pending_crash_recovery_note"
    private const val DUPLICATE_TX_WINDOW_MS = 12_000L
    private const val MAX_SINGLE_TX_NOMINAL = 2_000_000_000L

    private val recentTxLock = Any()
    private val recentTxFingerprints = LinkedHashMap<String, Long>()

    private val _snapshot = MutableStateFlow(AppIntelligenceSnapshot())
    val snapshot: StateFlow<AppIntelligenceSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        val p = prefs(appCtx)
        val loaded = AiGuardianSettings(
            creditScreenAntiScreenshot = p.getBoolean(KEY_CREDIT_ANTI_SCREENSHOT, true),
            biometricPromptEnabled = p.getBoolean(KEY_BIOMETRIC_PROMPT, false),
            autoPrivacyCurtainEnabled = p.getBoolean(KEY_AUTO_PRIVACY_CURTAIN, true)
        )
        val crashNote = p.getString(KEY_PENDING_CRASH_NOTE, null)
        _snapshot.update {
            it.copy(
                settings = loaded,
                pendingCrashRecoveryNote = crashNote
            )
        }
    }

    fun updateSettings(context: Context, transform: (AiGuardianSettings) -> AiGuardianSettings) {
        val appCtx = context.applicationContext
        appContext = appCtx
        val next = transform(_snapshot.value.settings)
        _snapshot.update { it.copy(settings = next) }
        prefs(appCtx).edit()
            .putBoolean(KEY_CREDIT_ANTI_SCREENSHOT, next.creditScreenAntiScreenshot)
            .putBoolean(KEY_BIOMETRIC_PROMPT, next.biometricPromptEnabled)
            .putBoolean(KEY_AUTO_PRIVACY_CURTAIN, next.autoPrivacyCurtainEnabled)
            .apply()
    }

    fun consumePendingCrashRecoveryNote(context: Context) {
        prefs(context).edit().remove(KEY_PENDING_CRASH_NOTE).apply()
        _snapshot.update { it.copy(pendingCrashRecoveryNote = null) }
    }

    fun recordCrashRecovery(context: Context, summary: String) {
        runCatching {
            prefs(context).edit().putString(KEY_PENDING_CRASH_NOTE, summary).apply()
        }
        _snapshot.update { it.copy(pendingCrashRecoveryNote = summary) }
    }

    fun updateBatteryProfile(profile: AdaptiveBatteryProfile) {
        if (_snapshot.value.activeBatteryProfile != profile) {
            _snapshot.update { it.copy(activeBatteryProfile = profile) }
        }
    }

    fun recordStuckOperationRecovered(@Suppress("UNUSED_PARAMETER") reason: String) = Unit

    fun validateTransactionAmount(
        actionLabel: String,
        amount: Long,
        maxReferenceAmount: Long? = null
    ): String? {
        if (!_snapshot.value.settings.nominalAnomalyGuardEnabled) return null
        if (amount <= 0L) return "Nominal $actionLabel harus lebih dari Rp 0."
        if (amount > MAX_SINGLE_TX_NOMINAL) {
            return "Nominal $actionLabel terlalu besar (melebihi Rp 2 Miliar). Periksa kembali angka yang dimasukkan."
        }
        if (maxReferenceAmount != null && maxReferenceAmount > 0L && amount > maxReferenceAmount * 5L) {
            return "Nominal $actionLabel jauh melampaui batas wajar transaksi. Periksa kembali angka yang dimasukkan."
        }
        return null
    }

    fun checkAndRecordTransactionFingerprint(
        actionLabel: String,
        fingerprintKey: String
    ): String? {
        if (!_snapshot.value.settings.antiDuplicateTransactionGuard) return null
        val now = System.currentTimeMillis()
        synchronized(recentTxLock) {
            val iter = recentTxFingerprints.entries.iterator()
            while (iter.hasNext()) {
                if (now - iter.next().value > DUPLICATE_TX_WINDOW_MS) iter.remove()
            }
            val prev = recentTxFingerprints[fingerprintKey]
            if (prev != null && now - prev <= DUPLICATE_TX_WINDOW_MS) {
                return "Transaksi $actionLabel yang sama baru saja diproses. Tunggu beberapa detik agar tidak tercatat ganda."
            }
            if (recentTxFingerprints.size >= 200) {
                val oldestKey = recentTxFingerprints.keys.firstOrNull()
                if (oldestKey != null) recentTxFingerprints.remove(oldestKey)
            }
            recentTxFingerprints[fingerprintKey] = now
        }
        return null
    }

    fun clearTransactionFingerprint(fingerprintKey: String) {
        synchronized(recentTxLock) {
            recentTxFingerprints.remove(fingerprintKey)
        }
    }
}
