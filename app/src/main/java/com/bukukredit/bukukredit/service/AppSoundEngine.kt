package com.bukukredit.bukukredit.service

import androidx.compose.runtime.staticCompositionLocalOf
import com.bukukredit.bukukredit.data.model.AppOperatingMode

enum class SoundPackPreset(val labelId: String, val description: String) {
    MODERN_CHIME("Modern Chime", "Senyap (Mode Ringan)"),
    CASH_REGISTER("Kasir & Koin", "Senyap (Mode Ringan)"),
    SOFT_POP("Soft Pop Halus", "Senyap (Mode Ringan)"),
    BANK_BELL("Lonceng Bank", "Senyap (Mode Ringan)"),
    MINIMAL_CLICK("Minimalis Ringan", "Senyap (Mode Ringan)"),
    CUSTOM("Kustom Per Fitur", "Senyap (Mode Ringan)")
}

enum class SoundClip(val labelId: String, val shortHint: String) {
    NONE("Senyap (Mati)", "Tidak ada suara"),
    TAP_SOFT("Ketuk Halus", "Senyap"),
    TAP_TICK("Klik Presisi", "Senyap"),
    POP_BUBBLE("Pop Lembut", "Senyap"),
    CASH_CHA_CHING("Kasir Cha-Ching", "Senyap"),
    COIN_DROP("Koin Masuk", "Senyap"),
    SUCCESS_CHIME("Chime Sukses", "Senyap"),
    LUNAS_FANFARE("Fanfare Lunas", "Senyap"),
    SWITCH_SWOOSH("Swoosh Mode", "Senyap"),
    NOTIFICATION_DING("Lonceng Notif", "Senyap"),
    WARNING_BEEP("Peringatan Halus", "Senyap"),
    CALCULATOR_KEY("Tombol Kalkulator", "Senyap")
}

enum class SoundEvent(val labelId: String, val subtitle: String) {
    NAVIGATION("Navigasi & Tab", ""),
    MODE_SWITCH("Beralih Mode", ""),
    PAYMENT_SUCCESS("Pembayaran", ""),
    PAID_OFF_LUNAS("Pelunasan", ""),
    RECORD_SAVED("Simpan Data", ""),
    CALCULATOR_TAP("Kalkulator", ""),
    NOTIFICATION("Notifikasi", ""),
    WARNING_ERROR("Peringatan", "")
}

data class AppSoundPreferences(
    val enabled: Boolean = false,
    val volume: Float = 0f,
    val soundPack: SoundPackPreset = SoundPackPreset.MINIMAL_CLICK,
    val separateModeTone: Boolean = false,
    val navEnabled: Boolean = false,
    val navClip: SoundClip = SoundClip.NONE,
    val modeSwitchEnabled: Boolean = false,
    val modeSwitchClip: SoundClip = SoundClip.NONE,
    val paymentEnabled: Boolean = false,
    val paymentClip: SoundClip = SoundClip.NONE,
    val lunasEnabled: Boolean = false,
    val lunasClip: SoundClip = SoundClip.NONE,
    val saveEnabled: Boolean = false,
    val saveClip: SoundClip = SoundClip.NONE,
    val calculatorEnabled: Boolean = false,
    val calculatorClip: SoundClip = SoundClip.NONE,
    val notificationEnabled: Boolean = false,
    val notificationClip: SoundClip = SoundClip.NONE,
    val warningEnabled: Boolean = false,
    val warningClip: SoundClip = SoundClip.NONE
) {
    fun applyPack(pack: SoundPackPreset): AppSoundPreferences = copy(soundPack = pack, enabled = false)
}

val LocalPlayAppSound = staticCompositionLocalOf<(SoundEvent) -> Unit> { {} }
val LocalAppSoundPlayer = LocalPlayAppSound

/**
 * Mode Ringan HP 2 GB: Mesin efek suara (SoundPool/AudioTrack/sintesis PCM) dinonaktifkan sepenuhnya
 * untuk menghemat RAM, thread audio, dan baterai.
 */
object AppSoundEngine {
    fun init(@Suppress("UNUSED_PARAMETER") context: android.content.Context) = Unit
    fun play(
        @Suppress("UNUSED_PARAMETER") event: SoundEvent,
        @Suppress("UNUSED_PARAMETER") prefs: AppSoundPreferences,
        @Suppress("UNUSED_PARAMETER") appMode: AppOperatingMode = AppOperatingMode.KREDIT
    ) = Unit
    fun release() = Unit
}
