package com.bukukredit.bukukredit.service

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class DeviceHardwareTier(val labelId: String) {
    ULTRA_HIGH_REFRESH("Layar 90/120Hz+"),
    STANDARD_60HZ("Standar 60Hz"),
    LOW_RAM_SNAPPY("RAM Terbatas (Mode Hemat 2 GB)")
}

data class PerformanceAiSettings(
    val jankAutoTunerEnabled: Boolean = true,
    val thermalBatteryGuardEnabled: Boolean = true,
    val smartPhotoMemoryEnabled: Boolean = true,
    val predictivePreloaderEnabled: Boolean = false,
    val adaptiveAnimationTunerEnabled: Boolean = true,
    val smartNetworkRadioSaverEnabled: Boolean = true
)

data class PerformanceAiSnapshot(
    val settings: PerformanceAiSettings = PerformanceAiSettings(),
    val displayRefreshRateHz: Int = 60,
    val maxSupportedRefreshHz: Int = 60,
    val cpuCores: Int = 8,
    val totalRamMb: Int = 2048,
    val availableRamMb: Int = 1024,
    val isLowRamDevice: Boolean = false,
    val thermalThrottleActive: Boolean = false,
    val powerSaveModeActive: Boolean = false,
    val batteryLevelPercent: Int = 100,
    val batteryTempCelsius: Float = 32.0f,
    val batteryHealthLabel: String = "Sehat",
    val isCharging: Boolean = false,
    val jankMitigationActive: Boolean = false,
    val healthScore: Int = 100,
    val lastCalibratedAtMillis: Long = 0L,
    val hardwareTier: DeviceHardwareTier = DeviceHardwareTier.STANDARD_60HZ
)

/**
 * Mesin kalibrasi RAM, CPU, Baterai, Suhu & Layar ultra-ringan (zero polling, zero Choreographer loop).
 * Membaca kapasitas RAM, inti CPU, batas refresh panel, BatteryManager, Mode Hemat Baterai OS,
 * dan status termal (API 29+) saat start/resume atau kalibrasi manual agar selalu cepat, stabil & hemat daya.
 */
object AdaptivePerformanceAiEngine {
    private val _snapshot = MutableStateFlow(PerformanceAiSnapshot())
    val snapshot: StateFlow<PerformanceAiSnapshot> = _snapshot.asStateFlow()

    @Volatile
    var isLowRamModeActive: Boolean = false
        private set

    @Volatile
    private var isThermalOrBatteryThrottleActive: Boolean = false

    @Volatile
    private var lastSampleUptimeMs: Long = 0L

    private data class BatteryTelemetry(
        val levelPercent: Int,
        val tempCelsius: Float,
        val healthLabel: String,
        val isHealthWarning: Boolean,
        val isCharging: Boolean,
        val isWarmOrLowBattery: Boolean
    )

    private data class RamTelemetry(
        val totalRamMb: Int,
        val availableRamMb: Int,
        val isLowMemoryNow: Boolean
    )

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val ram = readRamTelemetry(appCtx)
        val cpuCores = runCatching { Runtime.getRuntime().availableProcessors() }
            .getOrDefault(4)
            .coerceIn(2, 16)
        val lowRam = (am?.isLowRamDevice == true) || ram.totalRamMb <= 2750
        isLowRamModeActive = lowRam

        val battery = readBatteryTelemetry(appCtx)
        val powerSave = isPowerSaveMode(appCtx)
        val thermalWarm = isThermalThrottled(appCtx)
        val throttleNow = powerSave || thermalWarm || battery.isWarmOrLowBattery || battery.isHealthWarning
        isThermalOrBatteryThrottleActive = throttleNow
        val maxPanelHz = readMaxSupportedRefreshHz(appCtx)
        val effectiveHz = if (lowRam || throttleNow) 60 else maxPanelHz

        CustomerMediaUtils.configureForDeviceRam(appCtx, isLowRamDevice = lowRam, totalRamMb = ram.totalRamMb)
        if (ram.isLowMemoryNow || ram.availableRamMb < 180) {
            runCatching {
                CustomerMediaUtils.trimRamImageCache(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
            }
        }
        syncGuardianBatteryProfile(lowRam, throttleNow)
        lastSampleUptimeMs = SystemClock.uptimeMillis()

        val score = computeHealthScore(ram, battery, thermalWarm, powerSave)
        val tier = when {
            lowRam -> DeviceHardwareTier.LOW_RAM_SNAPPY
            effectiveHz >= 90 -> DeviceHardwareTier.ULTRA_HIGH_REFRESH
            else -> DeviceHardwareTier.STANDARD_60HZ
        }
        _snapshot.update {
            it.copy(
                displayRefreshRateHz = effectiveHz,
                maxSupportedRefreshHz = maxPanelHz,
                cpuCores = cpuCores,
                totalRamMb = ram.totalRamMb,
                availableRamMb = ram.availableRamMb,
                isLowRamDevice = lowRam,
                thermalThrottleActive = throttleNow,
                powerSaveModeActive = powerSave,
                batteryLevelPercent = battery.levelPercent,
                batteryTempCelsius = battery.tempCelsius,
                batteryHealthLabel = battery.healthLabel,
                isCharging = battery.isCharging,
                jankMitigationActive = lowRam || throttleNow,
                healthScore = score,
                lastCalibratedAtMillis = System.currentTimeMillis(),
                hardwareTier = tier
            )
        }
    }

    fun startFrameMonitor(activity: Activity) {
        val appCtx = activity.applicationContext
        val ram = readRamTelemetry(appCtx)
        val battery = readBatteryTelemetry(appCtx)
        val powerSave = isPowerSaveMode(appCtx)
        val thermalWarm = isThermalThrottled(appCtx)
        val throttleNow = powerSave || thermalWarm || battery.isWarmOrLowBattery || battery.isHealthWarning
        isThermalOrBatteryThrottleActive = throttleNow

        if (ram.isLowMemoryNow || ram.availableRamMb < 180) {
            runCatching {
                CustomerMediaUtils.trimRamImageCache(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
            }
        }

        val (activeHz, maxHz) = runCatching {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
            val current = display?.refreshRate?.roundToInt()?.coerceIn(60, 165) ?: 60
            val maxSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && display != null) {
                display.supportedModes.maxOfOrNull { it.refreshRate }?.roundToInt()?.coerceIn(60, 165) ?: current
            } else {
                current
            }
            current to maxOf(current, maxSupported)
        }.getOrDefault(60 to 60)

        val lowRam = isLowRamModeActive
        val cappedHz = if (lowRam || throttleNow) 60 else maxOf(activeHz, maxHz)
        syncGuardianBatteryProfile(lowRam, throttleNow)
        lastSampleUptimeMs = SystemClock.uptimeMillis()
        val score = computeHealthScore(ram, battery, thermalWarm, powerSave)

        _snapshot.update {
            it.copy(
                displayRefreshRateHz = cappedHz,
                maxSupportedRefreshHz = maxHz,
                availableRamMb = ram.availableRamMb,
                thermalThrottleActive = throttleNow,
                powerSaveModeActive = powerSave,
                batteryLevelPercent = battery.levelPercent,
                batteryTempCelsius = battery.tempCelsius,
                batteryHealthLabel = battery.healthLabel,
                isCharging = battery.isCharging,
                jankMitigationActive = lowRam || throttleNow,
                healthScore = score,
                lastCalibratedAtMillis = System.currentTimeMillis(),
                hardwareTier = when {
                    lowRam -> DeviceHardwareTier.LOW_RAM_SNAPPY
                    cappedHz >= 90 -> DeviceHardwareTier.ULTRA_HIGH_REFRESH
                    else -> DeviceHardwareTier.STANDARD_60HZ
                }
            )
        }
    }

    fun stopFrameMonitor() = Unit

    fun sampleDeviceTelemetry(context: Context, minIntervalMs: Long = 1500L) {
        val nowUptime = SystemClock.uptimeMillis()
        if (lastSampleUptimeMs != 0L && nowUptime - lastSampleUptimeMs < minIntervalMs) {
            return
        }
        forceRecalibrateHardware(context)
    }

    fun forceRecalibrateHardware(context: Context): PerformanceAiSnapshot {
        val appCtx = context.applicationContext
        if (_snapshot.value.lastCalibratedAtMillis == 0L) {
            initialize(appCtx)
            return _snapshot.value
        }
        val ram = readRamTelemetry(appCtx)
        val battery = readBatteryTelemetry(appCtx)
        val powerSave = isPowerSaveMode(appCtx)
        val thermalWarm = isThermalThrottled(appCtx)
        val throttleNow = powerSave || thermalWarm || battery.isWarmOrLowBattery || battery.isHealthWarning
        isThermalOrBatteryThrottleActive = throttleNow
        val lowRam = isLowRamModeActive
        val maxPanelHz = maxOf(_snapshot.value.maxSupportedRefreshHz, readMaxSupportedRefreshHz(appCtx))
        val effectiveHz = if (lowRam || throttleNow) 60 else maxPanelHz

        if (ram.isLowMemoryNow || ram.availableRamMb < 180) {
            runCatching {
                CustomerMediaUtils.trimRamImageCache(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
            }
        }

        syncGuardianBatteryProfile(lowRam, throttleNow)
        lastSampleUptimeMs = SystemClock.uptimeMillis()
        val score = computeHealthScore(ram, battery, thermalWarm, powerSave)

        _snapshot.update {
            it.copy(
                displayRefreshRateHz = effectiveHz,
                maxSupportedRefreshHz = maxPanelHz,
                availableRamMb = ram.availableRamMb,
                thermalThrottleActive = throttleNow,
                powerSaveModeActive = powerSave,
                batteryLevelPercent = battery.levelPercent,
                batteryTempCelsius = battery.tempCelsius,
                batteryHealthLabel = battery.healthLabel,
                isCharging = battery.isCharging,
                jankMitigationActive = lowRam || throttleNow,
                healthScore = score,
                lastCalibratedAtMillis = System.currentTimeMillis(),
                hardwareTier = when {
                    lowRam -> DeviceHardwareTier.LOW_RAM_SNAPPY
                    effectiveHz >= 90 -> DeviceHardwareTier.ULTRA_HIGH_REFRESH
                    else -> DeviceHardwareTier.STANDARD_60HZ
                }
            )
        }
        return _snapshot.value
    }

    fun shouldThrottleHighRefreshRate(): Boolean = isLowRamModeActive || isThermalOrBatteryThrottleActive

    private fun syncGuardianBatteryProfile(lowRam: Boolean, throttleNow: Boolean) {
        val profile = if (lowRam || throttleNow) {
            AdaptiveBatteryProfile.DEEP_ECO
        } else {
            AdaptiveBatteryProfile.BALANCED
        }
        AppIntelligenceGuardian.updateBatteryProfile(profile)
    }

    private fun readRamTelemetry(context: Context): RamTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        return runCatching {
            am?.getMemoryInfo(memInfo)
            val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(512)
            val availMb = (memInfo.availMem / (1024L * 1024L)).toInt().coerceIn(0, totalMb)
            RamTelemetry(
                totalRamMb = totalMb,
                availableRamMb = availMb,
                isLowMemoryNow = memInfo.lowMemory
            )
        }.getOrDefault(
            RamTelemetry(totalRamMb = 2048, availableRamMb = 1024, isLowMemoryNow = false)
        )
    }

    private fun computeHealthScore(
        ram: RamTelemetry,
        battery: BatteryTelemetry,
        thermalWarm: Boolean,
        powerSave: Boolean
    ): Int {
        var score = 100
        if (ram.isLowMemoryNow) score -= 22
        else if (ram.availableRamMb < 250) score -= 12
        if (thermalWarm) score -= 18
        if (battery.tempCelsius >= 43.0f) score -= 16
        else if (battery.tempCelsius >= 40.5f) score -= 8
        if (battery.isHealthWarning) score -= 18
        if (battery.levelPercent <= 15 && !battery.isCharging) score -= 10
        if (powerSave) score -= 5
        return score.coerceIn(35, 100)
    }

    private fun readMaxSupportedRefreshHz(context: Context): Int {
        return runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            val maxSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && display != null) {
                display.supportedModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
            } else {
                display?.refreshRate ?: 60f
            }
            maxSupported.roundToInt().coerceIn(60, 165)
        }.getOrDefault(60)
    }

    private fun isPowerSaveMode(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return runCatching { pm.isPowerSaveMode }.getOrDefault(false)
    }

    private fun isThermalThrottled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return runCatching {
            pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
        }.getOrDefault(false)
    }

    private fun readBatteryTelemetry(context: Context): BatteryTelemetry {
        return runCatching {
            val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = statusIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = statusIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 100
            val tempTenths = statusIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320
            val tempC = (tempTenths / 10f).coerceIn(10f, 75f)
            val plugged = statusIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val isCharging = plugged != 0
            val healthCode = statusIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
                ?: BatteryManager.BATTERY_HEALTH_GOOD
            val (healthLabel, isHealthWarning) = when (healthCode) {
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Panas Berlebih" to true
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Tegangan Tinggi" to true
                BatteryManager.BATTERY_HEALTH_DEAD,
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Perlu Perhatian" to true
                BatteryManager.BATTERY_HEALTH_COLD -> "Dingin" to false
                else -> "Sehat" to false
            }
            val warmOrLow = tempC >= 41.0f || (pct <= 15 && !isCharging)
            BatteryTelemetry(
                levelPercent = pct,
                tempCelsius = tempC,
                healthLabel = healthLabel,
                isHealthWarning = isHealthWarning,
                isCharging = isCharging,
                isWarmOrLowBattery = warmOrLow
            )
        }.getOrDefault(
            BatteryTelemetry(
                levelPercent = 100,
                tempCelsius = 32.0f,
                healthLabel = "Sehat",
                isHealthWarning = false,
                isCharging = false,
                isWarmOrLowBattery = false
            )
        )
    }
}
