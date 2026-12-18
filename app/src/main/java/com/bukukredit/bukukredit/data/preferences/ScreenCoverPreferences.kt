package com.bukukredit.bukukredit.data.preferences

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * 5 distinct animated full-screen cover themes (each with unique procedural Canvas motion)
 * plus 1 pure-black AMOLED digital clock theme.
 */
enum class ScreenCoverTheme(
    val labelId: String,
    val badgeLabel: String,
    val actionLabel: String,
    val shortDesc: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val isAmoledClock: Boolean = false
) {
    FROST_CRYSTAL(
        labelId = "Beku Es Kristal",
        badgeLabel = "MODE BEKU",
        actionLabel = "Cairkan & Lanjutkan",
        shortDesc = "Jaring kristal es merambat, bokeh embun & bintang salju",
        accentHex = 0xFF7DD3FC,
        secondaryHex = 0xFFE0F2FE
    ),
    CYBER_LIGHTNING(
        labelId = "Badai Petir Neon",
        badgeLabel = "MODE BADAI",
        actionLabel = "Redakan & Lanjutkan",
        shortDesc = "Kilatan petir bercabang neon & percikan plasma listrik",
        accentHex = 0xFF38BDF8,
        secondaryHex = 0xFFC084FC
    ),
    AURORA_BOREALIS(
        labelId = "Aurora Borealis",
        badgeLabel = "MODE AURORA",
        actionLabel = "Buka & Lanjutkan",
        shortDesc = "Tirai cahaya aurora mengalir lembut & langit berbintang",
        accentHex = 0xFF34D399,
        secondaryHex = 0xFF818CF8
    ),
    MATRIX_DIGITAL_RAIN(
        labelId = "Hujan Matrix Siber",
        badgeLabel = "MODE SIBER",
        actionLabel = "Masuk & Lanjutkan",
        shortDesc = "Aliran kode digital neon jatuh vertikal & garis pindai",
        accentHex = 0xFF22C55E,
        secondaryHex = 0xFF86EFAC
    ),
    GOLDEN_EMBERS(
        labelId = "Bara Lampion Emas",
        badgeLabel = "MODE BARA",
        actionLabel = "Hangatkan & Lanjutkan",
        shortDesc = "Kunang-kunang bara emas melayang naik & cincin lampion",
        accentHex = 0xFFF59E0B,
        secondaryHex = 0xFFFDE68A
    ),
    DIGITAL_CLOCK_AMOLED(
        labelId = "Jam Digital Hitam",
        badgeLabel = "AMOLED HITAM",
        actionLabel = "Lanjutkan",
        shortDesc = "Latar hitam pekat AMOLED dengan jam digital besar hemat daya",
        accentHex = 0xFF38BDF8,
        secondaryHex = 0xFFFFFFFF,
        isAmoledClock = true
    );

    companion object {
        fun fromRaw(raw: String?): ScreenCoverTheme =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: FROST_CRYSTAL
    }
}

enum class ScreenCoverSpeed(val labelId: String, val multiplier: Float) {
    ECO_SLOW("Hemat Halus", 0.58f),
    NORMAL("Normal", 1.0f),
    DYNAMIC("Cepat", 1.55f);

    companion object {
        fun fromRaw(raw: String?): ScreenCoverSpeed =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

data class ScreenCoverPreferences(
    val enabled: Boolean = true,
    val theme: ScreenCoverTheme = ScreenCoverTheme.FROST_CRYSTAL,
    val timeoutSeconds: Int = 60,
    val animationSpeed: ScreenCoverSpeed = ScreenCoverSpeed.NORMAL,
    val showClockAndDate: Boolean = true,
    val showSeconds: Boolean = true,
    val backdropOpacity: Float = 0.74f,
    val tapAnywhereToDismiss: Boolean = false,
    val pauseWhenKeyboardOpen: Boolean = true,
    val keepScreenOnWhileActive: Boolean = false
) {
    val timeoutMillis: Long
        get() = timeoutSeconds.coerceIn(10, 1800) * 1000L

    fun formattedTimeoutLabel(): String = when {
        timeoutSeconds < 60 -> "$timeoutSeconds dtk"
        timeoutSeconds % 60 == 0 -> "${timeoutSeconds / 60} mnt"
        else -> "${timeoutSeconds / 60}m ${timeoutSeconds % 60}d"
    }
}

object ScreenCoverPreferencesStore {
    private const val MMKV_ID = "bukukredit_screen_cover_prefs"
    private const val KEY_ENABLED = "sc_enabled"
    private const val KEY_THEME = "sc_theme"
    private const val KEY_TIMEOUT_SEC = "sc_timeout_sec"
    private const val KEY_SPEED = "sc_speed"
    private const val KEY_SHOW_CLOCK = "sc_show_clock"
    private const val KEY_SHOW_SECONDS = "sc_show_seconds"
    private const val KEY_OPACITY = "sc_opacity"
    private const val KEY_TAP_ANYWHERE = "sc_tap_anywhere"
    private const val KEY_PAUSE_IME = "sc_pause_ime"
    private const val KEY_KEEP_AWAKE = "sc_keep_awake"

    @Volatile
    private var loaded = false

    private val _state = MutableStateFlow(ScreenCoverPreferences())
    val state: StateFlow<ScreenCoverPreferences> = _state.asStateFlow()

    fun ensureLoaded(context: Context): StateFlow<ScreenCoverPreferences> {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    val kv = MmkvEngine.bucket(context.applicationContext, MMKV_ID)
                    _state.value = ScreenCoverPreferences(
                        enabled = kv.getBoolean(KEY_ENABLED, true),
                        theme = ScreenCoverTheme.fromRaw(kv.getString(KEY_THEME, ScreenCoverTheme.FROST_CRYSTAL.name)),
                        timeoutSeconds = kv.getInt(KEY_TIMEOUT_SEC, 60).coerceIn(15, 600),
                        animationSpeed = ScreenCoverSpeed.fromRaw(kv.getString(KEY_SPEED, ScreenCoverSpeed.NORMAL.name)),
                        showClockAndDate = kv.getBoolean(KEY_SHOW_CLOCK, true),
                        showSeconds = kv.getBoolean(KEY_SHOW_SECONDS, true),
                        backdropOpacity = kv.getFloat(KEY_OPACITY, 0.74f).coerceIn(0.45f, 0.95f),
                        tapAnywhereToDismiss = kv.getBoolean(KEY_TAP_ANYWHERE, false),
                        pauseWhenKeyboardOpen = kv.getBoolean(KEY_PAUSE_IME, true),
                        keepScreenOnWhileActive = kv.getBoolean(KEY_KEEP_AWAKE, false)
                    )
                    loaded = true
                }
            }
        }
        return state
    }

    fun update(context: Context, transform: (ScreenCoverPreferences) -> ScreenCoverPreferences) {
        ensureLoaded(context)
        val next = transform(_state.value).let { p ->
            p.copy(
                timeoutSeconds = p.timeoutSeconds.coerceIn(15, 600),
                backdropOpacity = p.backdropOpacity.coerceIn(0.45f, 0.95f)
            )
        }
        _state.value = next
        val kv = MmkvEngine.bucket(context.applicationContext, MMKV_ID)
        kv.write {
            putBoolean(KEY_ENABLED, next.enabled)
            putString(KEY_THEME, next.theme.name)
            putInt(KEY_TIMEOUT_SEC, next.timeoutSeconds)
            putString(KEY_SPEED, next.animationSpeed.name)
            putBoolean(KEY_SHOW_CLOCK, next.showClockAndDate)
            putBoolean(KEY_SHOW_SECONDS, next.showSeconds)
            putFloat(KEY_OPACITY, next.backdropOpacity)
            putBoolean(KEY_TAP_ANYWHERE, next.tapAnywhereToDismiss)
            putBoolean(KEY_PAUSE_IME, next.pauseWhenKeyboardOpen)
            putBoolean(KEY_KEEP_AWAKE, next.keepScreenOnWhileActive)
        }
    }
}

/**
 * Zero-recomposition activity tracker & instant full-screen preview bridge between
 * SettingsScreen and MainActivity's top-level FullScreenIdleCoverOverlay.
 */
object ScreenCoverRuntimeController {
    private val lastActivityUptimeMs = AtomicLong(SystemClock.uptimeMillis())

    private val _previewTheme = MutableStateFlow<ScreenCoverTheme?>(null)
    val previewTheme: StateFlow<ScreenCoverTheme?> = _previewTheme.asStateFlow()

    fun recordUserActivity() {
        lastActivityUptimeMs.set(SystemClock.uptimeMillis())
    }

    fun idleDurationMillis(): Long {
        val now = SystemClock.uptimeMillis()
        val last = lastActivityUptimeMs.get()
        return (now - last).coerceAtLeast(0L)
    }

    fun startPreview(theme: ScreenCoverTheme) {
        _previewTheme.value = theme
    }

    fun stopPreview() {
        _previewTheme.value = null
        recordUserActivity()
    }
}
