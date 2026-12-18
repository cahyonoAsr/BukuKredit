package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.SharedPreferences
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InternalMemoryCacheSnapshot(
    val autoSaveInternalEnabled: Boolean = false,
    val turboCacheEnabled: Boolean = false
)

/**
 * Pengganti ultra-ringan untuk InternalMemoryCacheEngine (tanpa Database 7 Lapis, tanpa SQLite 64MB MMAP,
 * tanpa duplikasi database_snapshot.json, dan tanpa prewarm 48 foto Base64 di RAM).
 * Hanya menyimpan/membaca preferensi tema & mode aplikasi secara sinkron (< 1 ms) untuk cold-start instan.
 */
object InternalMemoryCacheEngine {

    private const val PREFS_NAME = "bukukredit_internal_cache_engine_v1"
    private const val KEY_SYNC_THEME_MODE = "sync_theme_mode"
    private const val KEY_SYNC_APP_MODE = "sync_app_mode"

    private val _snapshot = MutableStateFlow(InternalMemoryCacheSnapshot())
    val snapshot: StateFlow<InternalMemoryCacheSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var lastThemeModeName: String = ""
    @Volatile
    private var lastModeName: String = ""

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readSyncAppearance(context: Context): AppAppearancePreferences {
        return runCatching {
            val raw = prefs(context).getString(KEY_SYNC_THEME_MODE, null)
            val mode = if (raw.isNullOrBlank()) AppThemeMode.SYSTEM else AppThemeMode.valueOf(raw)
            AppAppearancePreferences(themeMode = mode)
        }.getOrElse { AppAppearancePreferences() }
    }

    fun readSyncSoundPreferences(@Suppress("UNUSED_PARAMETER") context: Context): AppSoundPreferences =
        AppSoundPreferences(enabled = false)

    fun readSyncSoundPrefs(context: Context): AppSoundPreferences =
        readSyncSoundPreferences(context)

    fun readSyncAppMode(context: Context): AppOperatingMode {
        val raw = prefs(context).getString(KEY_SYNC_APP_MODE, null)
        return runCatching {
            if (raw.isNullOrBlank()) AppOperatingMode.KREDIT else AppOperatingMode.valueOf(raw)
        }.getOrDefault(AppOperatingMode.KREDIT)
    }

    fun saveUiMotionMirror(
        context: Context,
        appearance: AppAppearancePreferences,
        @Suppress("UNUSED_PARAMETER") soundPrefs: AppSoundPreferences,
        appMode: AppOperatingMode,
        @Suppress("UNUSED_PARAMETER") receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences(),
        @Suppress("UNUSED_PARAMETER") calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
        @Suppress("UNUSED_PARAMETER") forceWriteFiles: Boolean = false
    ) {
        val themeName = appearance.themeMode.name
        if (themeName == lastThemeModeName && appMode.name == lastModeName) return
        lastThemeModeName = themeName
        lastModeName = appMode.name
        runCatching {
            prefs(context).edit()
                .putString(KEY_SYNC_THEME_MODE, themeName)
                .putString(KEY_SYNC_APP_MODE, appMode.name)
                .apply()
        }
    }
}
