package com.bukukredit.bukukredit.data.preferences

/**
 * 6 distinct full-screen animated cover themes:
 * - 5 completely unique animation engines (Aurora Silk, Cyber Matrix, Cosmic Orbit, Liquid Ripple, Prism Geometry)
 * - 1 pure `#000000` AMOLED Digital Clock theme with subtle anti-burn-in pixel shifting.
 */
enum class ScreenCoverTheme(
    val labelId: String,
    val subtitleId: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val isPureBlackClock: Boolean = false
) {
    AURORA_SILK(
        labelId = "Aurora Gelombang Sutra",
        subtitleId = "Pita cahaya utara berlapis meliuk lembut di langit malam",
        accentHex = 0xFF10B981,
        secondaryHex = 0xFF38BDF8
    ),
    CYBER_MATRIX(
        labelId = "Hujan Matrix Digital",
        subtitleId = "Aliran kolom karakter digital neon jatuh bergelombang",
        accentHex = 0xFF00E676,
        secondaryHex = 0xFF00BFA5
    ),
    COSMIC_ORBIT(
        labelId = "Galaksi Orbit Kosmik",
        subtitleId = "Pusaran bintang spiral, cincin planet & meteor melintas",
        accentHex = 0xFF8B5CF6,
        secondaryHex = 0xFFEC4899
    ),
    LIQUID_RIPPLE(
        labelId = "Riak Air & Kunang-Kunang",
        subtitleId = "Cincin air konsentris interaktif & cahaya kunang-kunang",
        accentHex = 0xFF06B6D4,
        secondaryHex = 0xFFFBBF24
    ),
    PRISM_GEOMETRY(
        labelId = "Geometri Kristal Prisma",
        subtitleId = "Poligon kristal berotasi dengan pancaran sinar spektral",
        accentHex = 0xFFF43F5E,
        secondaryHex = 0xFF6366F1
    ),
    DIGITAL_CLOCK_BLACK(
        labelId = "Jam Digital Hitam",
        subtitleId = "Latar hitam pekat AMOLED dengan jam digital tajam & anti burn-in",
        accentHex = 0xFFFFFFFF,
        secondaryHex = 0xFF38BDF8,
        isPureBlackClock = true
    );

    companion object {
        fun fromRaw(raw: String?): ScreenCoverTheme {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: AURORA_SILK
        }
    }
}

enum class ScreenCoverUnlockMode(val labelId: String, val hintId: String) {
    DOUBLE_TAP("Ketuk 2x", "Ketuk layar 2 kali untuk membuka"),
    SWIPE_UP("Geser ke Atas", "Geser layar ke atas untuk membuka"),
    SINGLE_TAP("Ketuk 1x", "Ketuk layar sekali untuk membuka");

    companion object {
        fun fromRaw(raw: String?): ScreenCoverUnlockMode {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: DOUBLE_TAP
        }
    }
}

enum class ScreenCoverSpeed(val labelId: String, val multiplier: Float) {
    ECO_CALM("Tenang (Hemat)", 0.60f),
    NORMAL("Normal", 1.00f),
    DYNAMIC("Dinamis", 1.45f);

    companion object {
        fun fromRaw(raw: String?): ScreenCoverSpeed {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: NORMAL
        }
    }
}

data class ScreenCoverPreferences(
    val enabled: Boolean = false,
    val theme: ScreenCoverTheme = ScreenCoverTheme.AURORA_SILK,
    /** Idle seconds before auto-activating screen cover; `0` means manual trigger only. */
    val idleTimeoutSeconds: Int = 60,
    val unlockMode: ScreenCoverUnlockMode = ScreenCoverUnlockMode.DOUBLE_TAP,
    val animationSpeed: ScreenCoverSpeed = ScreenCoverSpeed.NORMAL,
    /** Extra black dimming veil `0.0f` (100% terang) .. `0.75f` (25% redup malam). */
    val brightnessDimLevel: Float = 0.0f,
    val showClockOverlay: Boolean = true,
    val use24HourFormat: Boolean = true,
    val showSeconds: Boolean = true,
    val showDateInfo: Boolean = true,
    val showBatteryInfo: Boolean = true,
    val showStoreName: Boolean = true,
    val requirePinToUnlock: Boolean = false,
    val keepScreenAwakeWhileCovered: Boolean = false,
    val hideSystemBars: Boolean = true
) {
    fun sanitized(): ScreenCoverPreferences = copy(
        idleTimeoutSeconds = idleTimeoutSeconds.coerceIn(0, 3600),
        brightnessDimLevel = brightnessDimLevel.coerceIn(0f, 0.75f)
    )

    companion object {
        val IDLE_TIMEOUT_OPTIONS: List<Int> = listOf(15, 30, 60, 120, 300, 600, 0)

        fun formatTimeoutLabel(seconds: Int): String = when {
            seconds <= 0 -> "Manual Saja"
            seconds < 60 -> "$seconds detik"
            seconds % 60 == 0 -> "${seconds / 60} menit"
            else -> "${seconds / 60}m ${seconds % 60}d"
        }
    }
}
