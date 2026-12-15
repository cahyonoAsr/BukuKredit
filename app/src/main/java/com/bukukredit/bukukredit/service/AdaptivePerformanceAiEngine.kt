package com.bukukredit.bukukredit.service

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.Choreographer
import com.bukukredit.bukukredit.data.preferences.AmbientMotionStyle
import com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.BlurStylePreset
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

enum class ThermalGuardLevel(val labelId: String) {
    COOL("Dingin & Ideal"),
    WARM("Hangat (Dipantau)"),
    HOT("Panas — Guard Aktif"),
    CRITICAL("Sangat Panas — Hemat Ekstra")
}

enum class NetworkPowerTier(val labelId: String) {
    WIFI_FAST("Wi-Fi Lancar (Hemat Radio)"),
    CELLULAR_STRONG("Seluler Kuat (Adaptif)"),
    CELLULAR_CONSTRAINED("Seluler Lemah/Metered (Hemat Daya)"),
    OFFLINE("Offline (Zero Radio)")
}

enum class PhotoMemoryTier(val labelId: String, val maxDecodePx: Int, val forceRgb565: Boolean) {
    HIGH_QUALITY("Penuh (800px)", 800, false),
    BALANCED("Seimbang (560px)", 560, false),
    MEMORY_SAVER("Hemat RAM (360px • RGB565)", 360, true)
}

enum class DeviceHardwareTier(val labelId: String) {
    ULTRA_HIGH_REFRESH("Layar 90/120Hz (Ultra Silky)"),
    STANDARD_60HZ("Standar 60Hz (Seimbang)"),
    LOW_RAM_SNAPPY("RAM Terbatas (Snappy Zero-Lag)")
}

data class PerformanceAiSettings(
    val jankAutoTunerEnabled: Boolean = true,
    val thermalBatteryGuardEnabled: Boolean = true,
    val smartPhotoMemoryEnabled: Boolean = true,
    val predictivePreloaderEnabled: Boolean = true,
    val adaptiveAnimationTunerEnabled: Boolean = true,
    val smartNetworkRadioSaverEnabled: Boolean = true
)

data class PerformanceAiSnapshot(
    val settings: PerformanceAiSettings = PerformanceAiSettings(),
    val displayRefreshRateHz: Int = 60,
    val liveFps: Int = 60,
    val jankPercent: Int = 0,
    val jankMitigationActive: Boolean = false,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 32.0f,
    val isPowerSaveMode: Boolean = false,
    val thermalLevel: ThermalGuardLevel = ThermalGuardLevel.COOL,
    val thermalThrottleActive: Boolean = false,
    val heapUsedMb: Int = 0,
    val heapMaxMb: Int = 256,
    val heapUsagePercent: Int = 0,
    val totalRamMb: Int = 4096,
    val isLowRamDevice: Boolean = false,
    val photoMemoryTier: PhotoMemoryTier = PhotoMemoryTier.HIGH_QUALITY,
    val networkPowerTier: NetworkPowerTier = NetworkPowerTier.WIFI_FAST,
    val hardwareTier: DeviceHardwareTier = DeviceHardwareTier.STANDARD_60HZ,
    val predictedNextTab: String = "Kredit",
    val lastPrewarmedCount: Int = 0,
    val healthScore: Int = 96,
    val activeStatusNote: String = "Performa layar, suhu, RAM & radio dalam kondisi optimal."
)

data class AiPerformanceTuningPlan(
    val healthScore: Int,
    val diagnosisSummary: String,
    val recommendedSmoothness: AnimationSmoothnessPreset,
    val disableHeavyBlur: Boolean,
    val disableAmbientMotion: Boolean,
    val enableHighRefreshRate: Boolean,
    val recommendedPhotoTier: PhotoMemoryTier,
    val recommendedPollIntervalSec: Int,
    val actionHighlights: List<String>
)

/**
 * Mesin AI Performa, Animasi, Kelancaran, Suhu & Hemat Baterai real-time BukuKredit.
 * Menggabungkan sensor Android nyata (`Choreographer`, `BatteryManager`, `PowerManager`,
 * `ActivityManager`, `ConnectivityManager`) dengan penyesuaian otomatis Firebase AI Logic (Gemini).
 */
object AdaptivePerformanceAiEngine {
    private const val TAG = "AdaptivePerfAiEngine"
    private const val PREFS_NAME = "bukukredit_perf_ai_v1"
    private const val PRIMARY_MODEL = "gemini-4-neon"
    private const val FALLBACK_MODEL = "gemini-4-hydrogen"
    private const val PRIMARY_TIMEOUT_MS = 30_000L
    private const val FALLBACK_TIMEOUT_MS = 45_000L

    private val _snapshot = MutableStateFlow(PerformanceAiSnapshot())
    val snapshot: StateFlow<PerformanceAiSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var appPrefs: SharedPreferences? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val frameMonitorRunning = AtomicBoolean(false)
    private var lastFrameTimeNanos = 0L
    private var windowFrames = 0
    private var windowJankFrames = 0
    private var windowStartNanos = 0L
    private var lastPreloadAtMillis = 0L

    @Volatile
    private var latestJankMitigation = false

    @Volatile
    private var latestThermalThrottle = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!frameMonitorRunning.get()) return
            if (lastFrameTimeNanos != 0L) {
                val deltaNs = frameTimeNanos - lastFrameTimeNanos
                val targetHz = _snapshot.value.displayRefreshRateHz.coerceIn(60, 120)
                val frameBudgetNs = 1_000_000_000L / targetHz
                if (deltaNs in 1_000_000L..500_000_000L) {
                    windowFrames++
                    if (deltaNs > (frameBudgetNs * 1.55).toLong()) {
                        windowJankFrames++
                    }
                }
            } else {
                windowStartNanos = frameTimeNanos
            }
            lastFrameTimeNanos = frameTimeNanos

            val elapsedWindowNs = frameTimeNanos - windowStartNanos
            if (elapsedWindowNs >= 1_500_000_000L && windowFrames >= 12) {
                val measuredFps = ((windowFrames.toDouble() * 1_000_000_000.0) / elapsedWindowNs.toDouble())
                    .roundToInt()
                    .coerceIn(1, _snapshot.value.displayRefreshRateHz.coerceAtLeast(60))
                val jankPct = ((windowJankFrames * 100f) / windowFrames.coerceAtLeast(1))
                    .roundToInt()
                    .coerceIn(0, 100)

                val cur = _snapshot.value
                val jankThrottle = if (cur.settings.jankAutoTunerEnabled) {
                    when {
                        jankPct >= 15 -> true
                        jankPct <= 6 -> false
                        else -> cur.jankMitigationActive
                    }
                } else {
                    false
                }
                latestJankMitigation = jankThrottle
                _snapshot.update { state ->
                    val updated = state.copy(
                        liveFps = measuredFps,
                        jankPercent = jankPct,
                        jankMitigationActive = jankThrottle
                    )
                    updated.copy(
                        healthScore = computeHealthScore(updated),
                        activeStatusNote = buildStatusNote(updated)
                    )
                }
                windowFrames = 0
                windowJankFrames = 0
                windowStartNanos = frameTimeNanos
            }

            if (frameMonitorRunning.get()) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    private val tuningSchema = Schema.obj(
        properties = mapOf(
            "healthScore" to Schema.integer("Skor kesehatan performa & baterai 0 sampai 100"),
            "diagnosisSummary" to Schema.string("Analisa singkat 2 kalimat dalam Bahasa Indonesia terkait FPS, suhu baterai, RAM, dan jaringan perangkat saat ini"),
            "recommendedSmoothness" to Schema.enumeration(
                listOf("ULTRA_SILK", "BALANCED", "SNAPPY", "BATTERY_SAVER"),
                "Preset animasi terbaik untuk kondisi HP saat ini"
            ),
            "disableHeavyBlur" to Schema.boolean("True jika blur berat perlu dimatikan demi kelancaran atau hemat baterai"),
            "disableAmbientMotion" to Schema.boolean("True jika animasi latar ambient perlu dimatikan demi suhu/baterai"),
            "enableHighRefreshRate" to Schema.boolean("True jika mode refresh rate tinggi aman diaktifkan"),
            "recommendedPhotoTier" to Schema.enumeration(
                listOf("HIGH_QUALITY", "BALANCED", "MEMORY_SAVER"),
                "Profil resolusi decode foto KYC/katalog paling pas dengan sisa RAM dan jaringan"
            ),
            "recommendedPollIntervalSec" to Schema.integer("Interval sinkronisasi latar belakang yang disarankan dalam detik (45 sampai 240)"),
            "actionHighlights" to Schema.array(
                items = Schema.string("Langkah optimasi konkret dalam Bahasa Indonesia"),
                description = "2 hingga 4 poin hasil optimasi"
            )
        )
    )

    private fun buildJsonModel(modelName: String): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = tuningSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = if (modelName.contains("flash-lite", ignoreCase = true)) {
                        ThinkingLevel.MINIMAL
                    } else {
                        ThinkingLevel.LOW
                    }
                }
            }
        )
    }

    private val primaryModel by lazy { buildJsonModel(PRIMARY_MODEL) }
    private val fallbackModel by lazy { buildJsonModel(FALLBACK_MODEL) }

    fun initialize(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        appPrefs = prefs
        val loaded = PerformanceAiSettings(
            jankAutoTunerEnabled = prefs.getBoolean("jank_auto_tuner", true),
            thermalBatteryGuardEnabled = prefs.getBoolean("thermal_guard", true),
            smartPhotoMemoryEnabled = prefs.getBoolean("smart_photo_mem", true),
            predictivePreloaderEnabled = prefs.getBoolean("predictive_preloader", true),
            adaptiveAnimationTunerEnabled = prefs.getBoolean("adaptive_anim", true),
            smartNetworkRadioSaverEnabled = prefs.getBoolean("smart_net_radio", true)
        )
        _snapshot.update { it.copy(settings = loaded) }
        sampleDeviceTelemetry(context)
    }

    fun updateSettings(context: Context, transform: (PerformanceAiSettings) -> PerformanceAiSettings) {
        val updated = transform(_snapshot.value.settings)
        _snapshot.update { it.copy(settings = updated) }
        val prefs = appPrefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).also {
            appPrefs = it
        }
        prefs.edit()
            .putBoolean("jank_auto_tuner", updated.jankAutoTunerEnabled)
            .putBoolean("thermal_guard", updated.thermalBatteryGuardEnabled)
            .putBoolean("smart_photo_mem", updated.smartPhotoMemoryEnabled)
            .putBoolean("predictive_preloader", updated.predictivePreloaderEnabled)
            .putBoolean("adaptive_anim", updated.adaptiveAnimationTunerEnabled)
            .putBoolean("smart_net_radio", updated.smartNetworkRadioSaverEnabled)
            .apply()
        sampleDeviceTelemetry(context)
    }

    /**
     * Fitur #1: Mulai pemantauan FPS & Jank real-time via Android Choreographer saat aplikasi aktif.
     */
    fun startFrameMonitor(activity: Activity) {
        val refreshHz = runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
            display?.refreshRate?.roundToInt()?.coerceIn(60, 144) ?: 60
        }.getOrDefault(60)
        _snapshot.update { it.copy(displayRefreshRateHz = refreshHz) }

        if (frameMonitorRunning.compareAndSet(false, true)) {
            mainHandler.post {
                lastFrameTimeNanos = 0L
                windowFrames = 0
                windowJankFrames = 0
                windowStartNanos = 0L
                Choreographer.getInstance().postFrameCallback(frameCallback)
            }
        }
    }

    fun stopFrameMonitor() {
        if (frameMonitorRunning.compareAndSet(true, false)) {
            mainHandler.post {
                runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
            }
        }
    }

    fun shouldThrottleHighRefreshRate(): Boolean {
        val cur = _snapshot.value
        return cur.settings.thermalBatteryGuardEnabled &&
            (latestThermalThrottle || cur.isPowerSaveMode || (!cur.isCharging && cur.batteryPercent <= 18))
    }

    fun shouldPauseAmbientMotion(): Boolean {
        val cur = _snapshot.value
        val thermalPause = cur.settings.thermalBatteryGuardEnabled && latestThermalThrottle
        val jankPause = cur.settings.jankAutoTunerEnabled && latestJankMitigation
        return thermalPause || jankPause || cur.isPowerSaveMode
    }

    /**
     * Fitur #2, #3, #5 & #6: Membaca sensor baterai, suhu, thermal status, RAM, dan jaringan nyata
     * lalu menyelaraskan anggaran decode foto & interval sinkronisasi radio.
     */
    fun sampleDeviceTelemetry(context: Context) {
        val appCtx = context.applicationContext
        val cur = _snapshot.value

        // Battery & Temperature
        val batteryIntent = runCatching {
            appCtx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else cur.batteryPercent
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320
        val tempC = (tempTenths / 10f).coerceIn(10f, 70f)
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = pm?.isPowerSaveMode == true
        val osThermalStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        } else {
            PowerManager.THERMAL_STATUS_NONE
        }

        val thermalLevel = when {
            tempC >= 43.0f || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && osThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE) ->
                ThermalGuardLevel.CRITICAL
            tempC >= 39.5f || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && osThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) ->
                ThermalGuardLevel.HOT
            tempC >= 37.0f || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && osThermalStatus >= PowerManager.THERMAL_STATUS_LIGHT) ->
                ThermalGuardLevel.WARM
            else -> ThermalGuardLevel.COOL
        }
        val thermalThrottle = cur.settings.thermalBatteryGuardEnabled &&
            (thermalLevel == ThermalGuardLevel.HOT || thermalLevel == ThermalGuardLevel.CRITICAL)
        latestThermalThrottle = thermalThrottle

        // Memory & Hardware Tier
        val runtime = Runtime.getRuntime()
        val maxHeapMb = (runtime.maxMemory() / (1024L * 1024L)).toInt().coerceAtLeast(64)
        val usedHeapMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(1)
        val heapPct = ((usedHeapMb * 100f) / maxHeapMb).roundToInt().coerceIn(0, 100)

        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
        val isLowRam = (am?.isLowRamDevice == true) || totalRamMb <= 3200

        val hwTier = when {
            isLowRam -> DeviceHardwareTier.LOW_RAM_SNAPPY
            cur.displayRefreshRateHz >= 90 -> DeviceHardwareTier.ULTRA_HIGH_REFRESH
            else -> DeviceHardwareTier.STANDARD_60HZ
        }

        // Network Power Tier (#6)
        val netTier = detectNetworkPowerTier(appCtx)

        // Smart Photo & Memory Tier (#3)
        val photoTier = if (!cur.settings.smartPhotoMemoryEnabled) {
            PhotoMemoryTier.HIGH_QUALITY
        } else {
            when {
                isLowRam || heapPct >= 75 || memInfo.lowMemory || thermalLevel == ThermalGuardLevel.CRITICAL ->
                    PhotoMemoryTier.MEMORY_SAVER
                heapPct >= 55 || netTier == NetworkPowerTier.CELLULAR_CONSTRAINED || thermalLevel == ThermalGuardLevel.HOT ->
                    PhotoMemoryTier.BALANCED
                else -> PhotoMemoryTier.HIGH_QUALITY
            }
        }
        CustomerMediaUtils.aiMaxDecodeDimensionPx = photoTier.maxDecodePx
        CustomerMediaUtils.aiForceRgb565 = photoTier.forceRgb565

        val predictedTab = predictLikelyNextTab(appCtx)

        _snapshot.update { state ->
            val updated = state.copy(
                batteryPercent = batteryPct,
                isCharging = isCharging,
                batteryTempCelsius = tempC,
                isPowerSaveMode = isPowerSave,
                thermalLevel = thermalLevel,
                thermalThrottleActive = thermalThrottle,
                heapUsedMb = usedHeapMb,
                heapMaxMb = maxHeapMb,
                heapUsagePercent = heapPct,
                totalRamMb = totalRamMb,
                isLowRamDevice = isLowRam,
                photoMemoryTier = photoTier,
                networkPowerTier = netTier,
                hardwareTier = hwTier,
                predictedNextTab = predictedTab
            )
            updated.copy(
                healthScore = computeHealthScore(updated),
                activeStatusNote = buildStatusNote(updated)
            )
        }
    }

    private fun detectNetworkPowerTier(context: Context): NetworkPowerTier {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkPowerTier.OFFLINE
        val activeNet = cm.activeNetwork ?: return NetworkPowerTier.OFFLINE
        val caps = cm.getNetworkCapabilities(activeNet) ?: return NetworkPowerTier.OFFLINE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkPowerTier.OFFLINE
        }
        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        if (isWifi) return NetworkPowerTier.WIFI_FAST

        val isUnmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val downKbps = caps.linkDownstreamBandwidthKbps
        return if (!isUnmetered && (downKbps in 1..4500 || cm.isActiveNetworkMetered)) {
            NetworkPowerTier.CELLULAR_CONSTRAINED
        } else {
            NetworkPowerTier.CELLULAR_STRONG
        }
    }

    /**
     * Fitur #6: Interval polling latar belakang adaptif untuk menghemat radio seluler & baterai.
     */
    fun recommendedBackgroundPollIntervalMs(): Long {
        val cur = _snapshot.value
        if (!cur.settings.smartNetworkRadioSaverEnabled) return 60_000L
        return when {
            cur.thermalThrottleActive || cur.isPowerSaveMode -> 180_000L
            cur.networkPowerTier == NetworkPowerTier.OFFLINE -> 150_000L
            cur.networkPowerTier == NetworkPowerTier.CELLULAR_CONSTRAINED -> 140_000L
            !cur.isCharging && cur.batteryPercent <= 25 -> 120_000L
            cur.networkPowerTier == NetworkPowerTier.WIFI_FAST && cur.isCharging -> 45_000L
            else -> 75_000L
        }
    }

    /**
     * Fitur #4: Rekam kebiasaan buka tab per slot jam untuk Predictive Pre-Loader.
     */
    fun recordTabVisit(context: Context, tabLabel: String) {
        val clean = tabLabel.trim()
        if (clean.isBlank()) return
        val prefs = appPrefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).also {
            appPrefs = it
        }
        val hourBucket = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) / 4 // 0..5 (tiap 4 jam)
        val key = "tab_freq_${hourBucket}_$clean"
        val nextCount = (prefs.getInt(key, 0) + 1).coerceAtMost(500)
        prefs.edit().putInt(key, nextCount).apply()
        val predicted = predictLikelyNextTab(context, excludeLabel = clean)
        _snapshot.update { it.copy(predictedNextTab = predicted) }
    }

    private fun predictLikelyNextTab(context: Context, excludeLabel: String? = null): String {
        val prefs = appPrefs ?: context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hourBucket = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) / 4
        val tabs = listOf("Beranda", "Kredit", "Data", "Laporan", "Akun")
            .filterNot { it.equals(excludeLabel, ignoreCase = true) }
        val best = tabs.maxByOrNull { label -> prefs.getInt("tab_freq_${hourBucket}_$label", 0) }
        val bestCount = best?.let { prefs.getInt("tab_freq_${hourBucket}_$it", 0) } ?: 0
        if (best != null && bestCount > 0) return best
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 6..13 -> "Kredit"
            hour in 14..20 -> "Laporan"
            else -> "Data"
        }
    }

    /**
     * Fitur #4: Pramuat bitmap pelanggan/produk prioritas di latar belakang saat CPU & suhu aman.
     */
    suspend fun runPredictivePreloadIfIdle(context: Context, data: LedgerWorkspaceData) {
        val cur = _snapshot.value
        if (!cur.settings.predictivePreloaderEnabled) return
        if (cur.thermalThrottleActive || cur.isPowerSaveMode || cur.heapUsagePercent >= 72) return
        if (cur.settings.smartNetworkRadioSaverEnabled && cur.networkPowerTier == NetworkPowerTier.CELLULAR_CONSTRAINED && !cur.isCharging) return
        val now = System.currentTimeMillis()
        if (now - lastPreloadAtMillis < 45_000L) return
        lastPreloadAtMillis = now

        val prewarmTargets = buildList {
            data.profile?.storeLogoBase64?.takeIf { it.isNotBlank() }?.let { add(it) }
            when (cur.predictedNextTab) {
                "Data" -> {
                    data.customers.take(10).forEach { c ->
                        if (c.facePhotoBase64.isNotBlank()) add(c.facePhotoBase64)
                    }
                    data.products.take(10).forEach { p ->
                        if (p.photoBase64.isNotBlank()) add(p.photoBase64)
                    }
                }
                else -> {
                    data.customers.take(6).forEach { c ->
                        if (c.facePhotoBase64.isNotBlank()) add(c.facePhotoBase64)
                    }
                    data.products.take(6).forEach { p ->
                        if (p.photoBase64.isNotBlank()) add(p.photoBase64)
                    }
                }
            }
        }
        if (prewarmTargets.isEmpty()) return

        val warmed = withContext(Dispatchers.IO) {
            var count = 0
            prewarmTargets.forEach { b64 ->
                if (CustomerMediaUtils.getCachedImageBitmap(b64) == null) {
                    if (CustomerMediaUtils.decodeBase64ToImageBitmap(b64) != null) {
                        count++
                    }
                }
            }
            count
        }
        if (warmed > 0) {
            _snapshot.update { it.copy(lastPrewarmedCount = warmed) }
        }
    }

    /**
     * Fitur #5 (Gemini AI Auto-Tuner): Analisa telemetri real-time perangkat dengan Firebase AI Logic
     * untuk merekomendasikan profil animasi, blur, foto, dan sinkronisasi paling optimal.
     */
    suspend fun analyzeAndRecommendWithGemini(
        context: Context,
        currentAppearance: AppAppearancePreferences
    ): BusinessAiResult<AiPerformanceTuningPlan> {
        sampleDeviceTelemetry(context)
        val snap = _snapshot.value
        if (OfflineAiConnectivity.isOfflineNow(context)) {
            return OfflineUxStudioAiEngine.buildOfflinePerformanceTuningPlan(snap, currentAppearance)
        }
        val prompt = buildString {
            appendLine("Anda adalah insinyur optimasi performa, animasi 60-120Hz, dan ketahanan baterai Android untuk aplikasi BukuKredit.")
            appendLine("Telemetri perangkat nyata saat ini:")
            appendLine("- Layar: ${snap.displayRefreshRateHz}Hz | FPS terukur: ${snap.liveFps} fps | Jank: ${snap.jankPercent}%")
            appendLine("- Baterai: ${snap.batteryPercent}% (${if (snap.isCharging) "Sedang mengisi daya" else "Tidak diisi"}) | Suhu baterai: ${"%.1f".format(snap.batteryTempCelsius)}°C | Status Thermal: ${snap.thermalLevel.labelId} | Power Saver OS: ${snap.isPowerSaveMode}")
            appendLine("- Memori: Heap ${snap.heapUsedMb}/${snap.heapMaxMb} MB (${snap.heapUsagePercent}%) | Total RAM: ${snap.totalRamMb} MB | Low-RAM device: ${snap.isLowRamDevice}")
            appendLine("- Jaringan: ${snap.networkPowerTier.labelId}")
            appendLine("- Pengaturan tampilan saat ini: Smoothness=${currentAppearance.smoothnessPreset.name}, HighHz=${currentAppearance.highFrameRateEnabled}, Ambient=${currentAppearance.ambientMotion.name}, BlurKartu=${currentAppearance.blurCardsEnabled}, BlurDok=${currentAppearance.blurNavBarEnabled}")
            appendLine("Tugas: Berikan skor kesehatan (0-100), diagnosa 2 kalimat yang jujur & mudah dipahami, serta konfigurasi optimal animasi, blur, ambient, profil foto, dan interval sinkronisasi agar HP tetap mulus dan hemat baterai.")
        }

        val models = listOf(
            Triple(PRIMARY_MODEL, PRIMARY_TIMEOUT_MS) { primaryModel },
            Triple(FALLBACK_MODEL, FALLBACK_TIMEOUT_MS) { fallbackModel }
        )
        var lastError = "Gagal menghubungi Gemini AI Performance Tuner."
        var lastThrowable: Throwable? = null
        for ((modelName, timeoutMs, provider) in models) {
            try {
                val raw = withTimeout(timeoutMs) {
                    provider().generateContent(prompt).text
                }
                if (raw.isNullOrBlank()) {
                    lastError = "Model AI mengembalikan respons kosong."
                    continue
                }
                val cleanRaw = raw.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val json = JSONObject(cleanRaw)
                val smoothness = runCatching {
                    AnimationSmoothnessPreset.valueOf(json.optString("recommendedSmoothness", "BALANCED").uppercase())
                }.getOrDefault(AnimationSmoothnessPreset.BALANCED)
                val photoTier = runCatching {
                    PhotoMemoryTier.valueOf(json.optString("recommendedPhotoTier", "BALANCED").uppercase())
                }.getOrDefault(PhotoMemoryTier.BALANCED)
                val highlightsArr: JSONArray? = json.optJSONArray("actionHighlights")
                val highlights = if (highlightsArr != null) {
                    (0 until highlightsArr.length()).mapNotNull { i ->
                        highlightsArr.optString(i, "").trim().takeIf { it.isNotEmpty() }
                    }
                } else emptyList()

                val plan = AiPerformanceTuningPlan(
                    healthScore = json.optInt("healthScore", snap.healthScore).coerceIn(0, 100),
                    diagnosisSummary = json.optString("diagnosisSummary", ""),
                    recommendedSmoothness = smoothness,
                    disableHeavyBlur = json.optBoolean("disableHeavyBlur", false),
                    disableAmbientMotion = json.optBoolean("disableAmbientMotion", false),
                    enableHighRefreshRate = json.optBoolean("enableHighRefreshRate", snap.displayRefreshRateHz >= 90),
                    recommendedPhotoTier = photoTier,
                    recommendedPollIntervalSec = json.optInt("recommendedPollIntervalSec", 75).coerceIn(45, 240),
                    actionHighlights = highlights
                )
                return BusinessAiResult.Success(plan, PRIMARY_MODEL)
            } catch (te: TimeoutCancellationException) {
                Log.w(TAG, "Gemini perf tuner timed out on $modelName after ${timeoutMs}ms; trying fallback if available")
                lastThrowable = te
                lastError = "Analisa Gemini AI melebihi batas waktu. Coba lagi saat koneksi internet stabil."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini perf tuner failed on $modelName: ${e.message}")
                lastThrowable = e
                val msg = e.localizedMessage.orEmpty()
                lastError = msg.takeIf { it.isNotBlank() } ?: "Gagal menjalankan analisa performa AI."
                if (OfflineAiConnectivity.isNetworkFailure(e, context)) break
                if (!msg.contains("not found", ignoreCase = true) && !msg.contains("404", ignoreCase = true)) {
                    delay(250L)
                }
            }
        }
        if (OfflineAiConnectivity.isNetworkFailure(lastThrowable, context)) {
            return OfflineUxStudioAiEngine.buildOfflinePerformanceTuningPlan(snap, currentAppearance)
        }
        return BusinessAiResult.Error(lastError)
    }

    fun applyTuningPlanToAppearance(
        current: AppAppearancePreferences,
        plan: AiPerformanceTuningPlan
    ): AppAppearancePreferences {
        CustomerMediaUtils.aiMaxDecodeDimensionPx = plan.recommendedPhotoTier.maxDecodePx
        CustomerMediaUtils.aiForceRgb565 = plan.recommendedPhotoTier.forceRgb565
        _snapshot.update { it.copy(photoMemoryTier = plan.recommendedPhotoTier) }

        return current.copy(
            smoothnessPreset = plan.recommendedSmoothness,
            highFrameRateEnabled = plan.enableHighRefreshRate,
            ambientMotion = if (plan.disableAmbientMotion) AmbientMotionStyle.OFF else current.ambientMotion,
            heroShimmerEnabled = if (plan.disableHeavyBlur || plan.disableAmbientMotion) false else current.heroShimmerEnabled,
            blurCardsEnabled = if (plan.disableHeavyBlur) false else current.blurCardsEnabled,
            blurPreset = if (plan.disableHeavyBlur) BlurStylePreset.OFF else current.blurPreset
        )
    }

    private fun computeHealthScore(s: PerformanceAiSnapshot): Int {
        var score = 100
        if (s.jankPercent >= 20) score -= 18 else if (s.jankPercent >= 10) score -= 8
        when (s.thermalLevel) {
            ThermalGuardLevel.CRITICAL -> score -= 24
            ThermalGuardLevel.HOT -> score -= 14
            ThermalGuardLevel.WARM -> score -= 5
            ThermalGuardLevel.COOL -> Unit
        }
        if (s.heapUsagePercent >= 82) score -= 16 else if (s.heapUsagePercent >= 65) score -= 7
        if (!s.isCharging && s.batteryPercent <= 15) score -= 10
        if (s.networkPowerTier == NetworkPowerTier.CELLULAR_CONSTRAINED) score -= 4
        return score.coerceIn(25, 100)
    }

    private fun buildStatusNote(s: PerformanceAiSnapshot): String = when {
        s.thermalThrottleActive -> "Pelindung Panas aktif (${"%.1f".format(s.batteryTempCelsius)}°C) — animasi berat & high-Hz diredam otomatis."
        s.jankMitigationActive -> "Anti-Jank aktif (${s.jankPercent}% drop) — efek latar diringankan agar guliran tetap mulus."
        s.photoMemoryTier == PhotoMemoryTier.MEMORY_SAVER -> "Mode Hemat RAM Foto aktif (${s.heapUsagePercent}% heap) — dekode gambar diringankan otomatis."
        s.networkPowerTier == NetworkPowerTier.CELLULAR_CONSTRAINED -> "Hemat Radio Seluler aktif — sinkronisasi latar belakang dijadwalkan lebih hemat daya."
        else -> "Layar ${s.liveFps}/${s.displayRefreshRateHz}Hz mulus, suhu ${"%.1f".format(s.batteryTempCelsius)}°C dingin, dan memori optimal."
    }
}
