package com.bukukredit.bukukredit.service

import android.util.Log
import com.bukukredit.bukukredit.util.InputSanitizer
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

data class SduiBannerConfig(
    val enabled: Boolean = false,
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = "info", // "info", "warning", "critical"
    val dismissible: Boolean = true
)

data class RemoteConfigSduiState(
    val initialized: Boolean = false,
    val lastFetchAtMillis: Long = 0L,
    val lastFetchSucceeded: Boolean = false,
    val configVersion: String = "2026.220-default",
    val hotfixDisableHeavyBlur: Boolean = false,
    val hotfixDisableAmbientMotion: Boolean = false,
    val hotfixMaintenanceMode: Boolean = false,
    val hotfixMaintenanceMessage: String = "",
    val sduiBanner: SduiBannerConfig = SduiBannerConfig(),
    val lastStatusMessage: String = "Menggunakan konfigurasi lokal aman"
)

/**
 * Firebase Remote Config + Play-Compliant Server-Driven UI (SDUI) Engine.
 * Allows instant hotfix kill-switches (heavy blur/animation throttle, maintenance mode)
 * and JSON-driven UI alert banners without requiring a Play Store update or dynamic code execution.
 */
object RemoteConfigSduiEngine {
    private const val TAG = "RemoteConfigSdui"

    private const val KEY_CONFIG_VERSION = "sdui_config_version"
    private const val KEY_HOTFIX_DISABLE_BLUR = "hotfix_disable_heavy_blur"
    private const val KEY_HOTFIX_DISABLE_MOTION = "hotfix_disable_ambient_motion"
    private const val KEY_HOTFIX_MAINTENANCE = "hotfix_maintenance_mode"
    private const val KEY_HOTFIX_MAINTENANCE_MSG = "hotfix_maintenance_message"
    private const val KEY_SDUI_BANNER_JSON = "sdui_banner_json"

    private const val DEFAULT_FETCH_INTERVAL_SECONDS = 3600L // Battery-friendly 1-hour minimum interval

    private val _state = MutableStateFlow(RemoteConfigSduiState())
    val state: StateFlow<RemoteConfigSduiState> = _state.asStateFlow()

    @Volatile
    private var configured = false

    fun initAndFetchAsync(forceNow: Boolean = false) {
        runCatching {
            val rc = Firebase.remoteConfig
            if (!configured) {
                configured = true
                val settings = remoteConfigSettings {
                    minimumFetchIntervalInSeconds = DEFAULT_FETCH_INTERVAL_SECONDS
                    fetchTimeoutInSeconds = 12L
                }
                rc.setConfigSettingsAsync(settings)
                rc.setDefaultsAsync(
                    mapOf(
                        KEY_CONFIG_VERSION to "2026.220-default",
                        KEY_HOTFIX_DISABLE_BLUR to false,
                        KEY_HOTFIX_DISABLE_MOTION to false,
                        KEY_HOTFIX_MAINTENANCE to false,
                        KEY_HOTFIX_MAINTENANCE_MSG to "",
                        KEY_SDUI_BANNER_JSON to "{}"
                    )
                )
            }
            val fetchTask = if (forceNow) rc.fetch(0L).continueWithTask { rc.activate() } else rc.fetchAndActivate()
            fetchTask.addOnCompleteListener { task ->
                applyCurrentValues(
                    succeeded = task.isSuccessful,
                    statusNote = if (task.isSuccessful) {
                        "Remote Config & SDUI tersinkron"
                    } else {
                        "Mode offline — konfigurasi aman lokal aktif"
                    }
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "Remote Config fallback to local defaults: ${err.message}")
            _state.value = _state.value.copy(
                initialized = true,
                lastFetchSucceeded = false,
                lastStatusMessage = "Menggunakan konfigurasi lokal aman"
            )
        }
    }

    suspend fun forceRefreshNow(): Result<RemoteConfigSduiState> {
        return runCatching {
            val rc = Firebase.remoteConfig
            rc.fetch(0L).await()
            rc.activate().await()
            applyCurrentValues(
                succeeded = true,
                statusNote = "Remote Config & SDUI berhasil disegarkan langsung dari server"
            )
            _state.value
        }.onFailure { err ->
            Log.w(TAG, "Manual Remote Config refresh failed: ${err.message}")
            applyCurrentValues(
                succeeded = false,
                statusNote = "Gagal menjangkau server (${err.localizedMessage ?: "offline"}) — konfigurasi lokal dipertahankan"
            )
        }
    }

    private fun applyCurrentValues(succeeded: Boolean, statusNote: String) {
        runCatching {
            val rc = Firebase.remoteConfig
            val version = InputSanitizer.sanitizeText(
                rc.getString(KEY_CONFIG_VERSION).ifBlank { "2026.220-default" },
                maxLength = 40
            )
            val disableBlur = rc.getBoolean(KEY_HOTFIX_DISABLE_BLUR)
            val disableMotion = rc.getBoolean(KEY_HOTFIX_DISABLE_MOTION)
            val maintenanceMode = rc.getBoolean(KEY_HOTFIX_MAINTENANCE)
            val maintenanceMsg = InputSanitizer.sanitizeText(
                rc.getString(KEY_HOTFIX_MAINTENANCE_MSG),
                maxLength = 240
            )
            val banner = parseSduiBannerJson(rc.getString(KEY_SDUI_BANNER_JSON))

            _state.value = RemoteConfigSduiState(
                initialized = true,
                lastFetchAtMillis = System.currentTimeMillis(),
                lastFetchSucceeded = succeeded,
                configVersion = version,
                hotfixDisableHeavyBlur = disableBlur,
                hotfixDisableAmbientMotion = disableMotion,
                hotfixMaintenanceMode = maintenanceMode,
                hotfixMaintenanceMessage = maintenanceMsg,
                sduiBanner = banner,
                lastStatusMessage = statusNote
            )
        }
    }

    internal fun parseSduiBannerJson(rawJson: String): SduiBannerConfig {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "{}") return SduiBannerConfig()
        return runCatching {
            val obj = JSONObject(trimmed)
            val enabled = obj.optBoolean("enabled", false)
            val title = InputSanitizer.sanitizeText(obj.optString("title", ""), maxLength = 80)
            val message = InputSanitizer.sanitizeText(obj.optString("message", ""), maxLength = 240)
            if (!enabled || (title.isBlank() && message.isBlank())) {
                SduiBannerConfig()
            } else {
                val severity = when (obj.optString("severity", "info").lowercase()) {
                    "warning" -> "warning"
                    "critical" -> "critical"
                    else -> "info"
                }
                SduiBannerConfig(
                    enabled = true,
                    id = InputSanitizer.sanitizeText(obj.optString("id", title.hashCode().toString()), maxLength = 40),
                    title = title,
                    message = message,
                    severity = severity,
                    dismissible = obj.optBoolean("dismissible", true)
                )
            }
        }.getOrDefault(SduiBannerConfig())
    }
}
