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
import android.view.Choreographer
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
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

/**
 * Mesin Performa, Animasi, Kelancaran, Suhu & Hemat Baterai on-device real-time BukuKredit.
 * Memantau sensor Android nyata (`Choreographer`, `BatteryManager`, `PowerManager`,
 * `ActivityManager`, `ConnectivityManager`) untuk menjaga stabilitas FPS, suhu, dan daya.
 */
object AdaptivePerformanceAiEngine {
    private const val TAG = "AdaptivePerfEngine"
    private const val PREFS_NAME = "bukukredit_perf_ai_v1"

    private val _snapshot = MutableStateFlow(PerformanceAiSnapshot())
    val snapshot: StateFlow<PerformanceAiSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var appPrefs: SharedPreferences? = null

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val frameMonitorRunning = AtomicBoolean(false)
    private val frameBurstActive = AtomicBoolean(false)
    private var lastFrameTimeNanos = 0L
    private var windowFrames = 0
    private var windowJankFrames = 0
    private var windowStartNanos = 0L
    private var lastPreloadAtMillis = 0L
    private var lastInteractionBurstAtMs = 0L

    private const val BURST_WINDOW_NS = 1_500_000_000L
    private const val BURST_COOLDOWN_NORMAL_MS = 18_000L
    private const val BURST_COOLDOWN_ECO_MS = 35_000L
    private const val INTERACTION_BURST_MIN_GAP_MS = 6_500L

    @Volatile
    private var latestJankMitigation = false

    @Volatile
    private var latestThermalThrottle = false

    private val scheduledBurstRunnable = Runnable {
        if (frameMonitorRunning.get()) {
            beginFrameBurstOnMain()
        }
    }

    private fun beginFrameBurstOnMain() {
        if (!frameMonitorRunning.get()) return
        if (!frameBurstActive.compareAndSet(false, true)) return
        lastFrameTimeNanos = 0L
        windowFrames = 0
        windowJankFrames = 0
        windowStartNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun scheduleNextFrameBurstOnMain() {
        mainHandler.removeCallbacks(scheduledBurstRunnable)
        if (!frameMonitorRunning.get()) return
        val cur = _snapshot.value
        val delayMs = if (cur.isPowerSaveMode || cur.thermalThrottleActive || (!cur.isCharging && cur.batteryPercent <= 25)) {
            BURST_COOLDOWN_ECO_MS
        } else {
            BURST_COOLDOWN_NORMAL_MS
        }
        mainHandler.postDelayed(scheduledBurstRunnable, delayMs)
    }

    /**
     * Triggers a short burst FPS/jank sample after real user touch/scroll interaction
     * (rate-limited) so idle screens keep Choreographer completely asleep for LTPO & battery savings.
     */
    fun notifyUserInteraction() {
        if (!frameMonitorRunning.get() || frameBurstActive.get()) return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastInteractionBurstAtMs < INTERACTION_BURST_MIN_GAP_MS) return
        lastInteractionBurstAtMs = now
        mainHandler.post {
            mainHandler.removeCallbacks(scheduledBurstRunnable)
            beginFrameBurstOnMain()
        }
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!frameMonitorRunning.get() || !frameBurstActive.get()) return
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
            if (elapsedWindowNs >= BURST_WINDOW_NS) {
                if (windowFrames >= 8) {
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
                    val changedMeaningfully =
                        kotlin.math.abs(cur.liveFps - measuredFps) >= 3 ||
                            cur.jankPercent != jankPct ||
                            cur.jankMitigationActive != jankThrottle
                    if (changedMeaningfully) {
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
                    }
                }
                // End burst and release Choreographer so idle CPU & LTPO display can sleep
                windowFrames = 0
                windowJankFrames = 0
                windowStartNanos = 0L
                lastFrameTimeNanos = 0L
                frameBurstActive.set(false)
                scheduleNextFrameBurstOnMain()
                return
            }

            if (frameMonitorRunning.get() && frameBurstActive.get()) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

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
     * Fitur #1: Mulai pemantauan FPS & Jank burst-sampling via Android Choreographer saat aplikasi aktif.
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
        if (_snapshot.value.displayRefreshRateHz != refreshHz) {
            _snapshot.update { it.copy(displayRefreshRateHz = refreshHz) }
        }

        if (frameMonitorRunning.compareAndSet(false, true)) {
            mainHandler.post {
                mainHandler.removeCallbacks(scheduledBurstRunnable)
                beginFrameBurstOnMain()
            }
        }
    }

    fun stopFrameMonitor() {
        if (frameMonitorRunning.compareAndSet(true, false)) {
            frameBurstActive.set(false)
            mainHandler.post {
                mainHandler.removeCallbacks(scheduledBurstRunnable)
                runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
            }
        }
    }

    /**
     * Returns true ONLY during extreme overheating (>=43°C / OS SEVERE thermal) or critical battery
     * (<=5% and not charging) so FLAG_KEEP_SCREEN_ON safely yields to protect battery & hardware longevity.
     */
    fun shouldEmergencyReleaseKeepScreenOn(snap: PerformanceAiSnapshot = _snapshot.value): Boolean {
        if (!snap.settings.thermalBatteryGuardEnabled) return false
        return snap.thermalLevel == ThermalGuardLevel.CRITICAL ||
            (!snap.isCharging && snap.batteryPercent in 1..5)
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

        val meaningfulChange =
            cur.batteryPercent != batteryPct ||
                cur.isCharging != isCharging ||
                kotlin.math.abs(cur.batteryTempCelsius - tempC) >= 0.4f ||
                cur.isPowerSaveMode != isPowerSave ||
                cur.thermalLevel != thermalLevel ||
                cur.thermalThrottleActive != thermalThrottle ||
                kotlin.math.abs(cur.heapUsagePercent - heapPct) >= 3 ||
                cur.photoMemoryTier != photoTier ||
                cur.networkPowerTier != netTier ||
                cur.hardwareTier != hwTier ||
                cur.predictedNextTab != predictedTab

        if (meaningfulChange || cur.heapUsedMb == 0) {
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
