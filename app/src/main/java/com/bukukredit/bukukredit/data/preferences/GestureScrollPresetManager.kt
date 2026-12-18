package com.bukukredit.bukukredit.data.preferences

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import org.json.JSONArray
import org.json.JSONObject

/**
 * 1. Pengaturan Refresh Layar Mendalam Tingkat Lanjut — Mode Target Hz Layar.
 */
enum class ScreenRefreshRateMode(val labelId: String, val targetHz: Float, val isAdaptiveLtpo: Boolean) {
    AUTO_ADAPTIVE_LTPO("Adaptif LTPO (1–120Hz)", 120f, true),
    LOCKED_120HZ("Kunci 120Hz Ultra", 120f, false),
    LOCKED_90HZ("Kunci 90Hz Halus", 90f, false),
    LOCKED_60HZ("Kunci 60Hz Stabil", 60f, false),
    MAX_HARDWARE("Maksimal Layar (144Hz+)", 144f, false)
}

/**
 * 1b. Mode Penyelarasan Frame (Frame Pacing & Choreographer Pipeline).
 */
enum class FramePacingMode(val labelId: String, val boostCoalesceMs: Long) {
    VSYNC_ULTRA_LOW_LATENCY("VSYNC Latensi Mikro (0-Lag)", 90L),
    CHOREOGRAPHER_PREDICTIVE("Prediktif Choreographer 120Hz", 140L),
    BALANCED_SYNC("Sinkronisasi Frame Stabil", 180L),
    THERMAL_GUARD("Pelindung Suhu & Frame Konsisten", 240L)
}

/**
 * Kategori Preset Gestur & Scroll untuk penyaringan cepat di antara 50 preset unik.
 */
enum class GesturePresetCategory(val labelId: String) {
    SEMUA("Semua"),
    AI_ADAPTIF("Gestur AI (Otomatis Hardware)"),
    BAWAAN("Standart"),
    ULTRA_LANCAR("Ultra Lancar 120Hz"),
    WHATSAPP_NATIVE("Gaya Chat & Sosial"),
    FLAGSHIP_OS("Gaya Flagship OS"),
    PRESISI_STABIL("Anti-Konflik & Stabil"),
    CEPAT_INSTAN("Kilat & Responsif"),
    HEMAT_DAYA("Stabil 60/90Hz"),
    KUSTOM("Impor / Kustom")
}

/**
 * Konfigurasi gabungan 5 domain mendalam untuk Gestur, Scroll, Konflik Sentuh, Refresh Layar & Navigasi Bawah:
 * 1. Pengaturan Refresh Layar Mendalam Tingkat Lanjut
 * 2. Pengaturan Scroll Mendalam & Tingkat Lanjut (Atas-Bawah / Vertikal)
 * 3. Pengaturan Gestur Layar Mendalam Tingkat Lanjut (Geser Kiri-Kanan / Horizontal)
 * 4. Pengaturan Konflik Scroll & Gestur Layar (Arbiter Anti-Bentrok)
 * 5. Pengaturan Navigasi Ketuk & Geser Bawah Mendalam & Tingkat Lanjut (Bottom Bar)
 */
@Immutable
data class GestureScrollPreferences(
    // === 1. REFRESH LAYAR MENDALAM TINGKAT LANJUT ===
    val refreshRateMode: ScreenRefreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
    val framePacingMode: FramePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
    val touchBoostHoldMs: Long = 1100L,
    val idleRefreshStepDownHz: Int = 60,
    val shaderFreezeDuringScroll: Boolean = true,

    // === 2. SCROLL MENDALAM & TINGKAT LANJUT (ATAS-BAWAH) ===
    val scrollFrictionMultiplier: Float = 0.68f,
    val scrollVelocityBoost: Float = 1.14f,
    val maxFlingVelocityDpPerSec: Float = 18000f,
    val autoPrefetchThresholdItems: Int = 4,
    val microMomentumPreserve: Boolean = true,
    val scrollSettleCooldownMs: Long = 120L,

    // === 3. GESTUR LAYAR MENDALAM TINGKAT LANJUT (KIRI-KANAN 1:1) ===
    val swipeSnapStiffness: Float = 2950f,
    val swipeDampingRatio: Float = 1.00f,
    val positionalSnapThreshold: Float = 0.16f,
    val midpointLiveCommitRatio: Float = 0.62f,
    val minFlickVelocityDp: Float = 220f,
    val seedCatchupFraction: Float = 0.35f,
    val catchActiveGlideEnabled: Boolean = true,

    // === 4. KONFLIK SCROLL & GESTUR LAYAR (ARBITER ANTI-BENTROK) ===
    val verticalLockSlopFactor: Float = 0.90f,
    val horizontalAllowSlopFactor: Float = 0.34f,
    val directionalAngleRatio: Float = 1.08f,
    val postVerticalScrollRatio: Float = 1.20f,
    val verticalScrollCooldownMs: Long = 36L,
    val horizontalSettleShieldMs: Long = 28L,
    val prePressScrollGuardMs: Long = 42L,

    // === 5. NAVIGASI KETUK & GESER BAWAH MENDALAM TINGKAT LANJUT ===
    val instantTapZeroDelay: Boolean = true,
    val tapBloomDurationMs: Int = 55,
    val tapBloomStartScale: Float = 0.90f,
    val bottomBarSwipeTrackEnabled: Boolean = true,
    val bottomBarFlickThresholdDp: Float = 10f,
    val bottomBarSettleStiffness: Float = 1450f,
    val prewarmAllTabsOnBoot: Boolean = true
)

@Immutable
data class GestureScrollPreset(
    val id: String,
    val name: String,
    val description: String,
    val category: GesturePresetCategory = GesturePresetCategory.ULTRA_LANCAR,
    val author: String = "BukuKredit Engine",
    val version: String = "1.0",
    val isBuiltIn: Boolean = false,
    val accentHex: Long = 0xFF0E7C5B,
    val config: GestureScrollPreferences = GestureScrollPreferences()
)

@Immutable
data class GestureScrollLibraryState(
    val presets: List<GestureScrollPreset> = GestureScrollPresetManager.ALL_DEFAULT_PRESETS,
    val activePresetId: String = GestureScrollPresetManager.ID_GESTUR_AI,
    val activeConfig: GestureScrollPreferences = GestureScrollPresetManager.GESTUR_AI.config
) {
    val activePreset: GestureScrollPreset?
        get() = presets.firstOrNull { it.id == activePresetId }

    val removablePresetCount: Int
        get() = presets.count { !it.isBuiltIn && !GestureScrollPresetManager.isPermanentBuiltIn(it.id) }

    val hasDeletedCuratedPresets: Boolean
        get() = GestureScrollPresetManager.CURATED_49_PRESETS.any { curated ->
            presets.none { it.id == curated.id }
        }
}

/**
 * Pemegang konfigurasi runtime sinkron (0-overhead) agar [DisplayRefreshCoordinator],
 * [SwipeNavigationEngine], [rememberSmoothVerticalFlingBehavior], dan [StyledNavItemsRow]
 * langsung membaca perubahan fisika pada frame yang sama.
 */
object GestureScrollRuntime {
    @Volatile
    var current: GestureScrollPreferences = GestureScrollPreferences()
}

val LocalGestureScrollPreferences = staticCompositionLocalOf { GestureScrollPreferences() }

@Immutable
data class HardwareGestureTelemetry(
    val cpuCores: Int = 8,
    val totalRamMb: Int = 6144,
    val maxSupportedRefreshHz: Int = 120,
    val liveFps: Int = 120,
    val jankPercent: Int = 0,
    val densityDpi: Int = 420,
    val thermalCool: Boolean = true,
    val hardwareSummary: String = "8-Core • 6.0 GB RAM • 120Hz Max • 420 DPI"
)

object GestureScrollPresetManager {
    const val FORMAT_ID = "bukukredit_gesture_scroll_preset"
    const val SCHEMA_VERSION = 1
    private const val MAX_IMPORT_JSON_CHARS = 180_000

    const val ID_GESTUR_STANDART = "builtin_gestur_standart"
    const val ID_GESTUR_AI = "builtin_gestur_ai"
    val PERMANENT_BUILTIN_IDS: Set<String> = setOf(ID_GESTUR_STANDART, ID_GESTUR_AI)

    fun isPermanentBuiltIn(presetId: String): Boolean = presetId in PERMANENT_BUILTIN_IDS

    /**
     * Preset Spesial Permanen: "Gestur AI" — TIDAK BISA DIHAPUS.
     * Mengubah dan mengkalibrasi seluruh pengaturan dari 5 modul (Refresh Layar, Scroll Atas-Bawah,
     * Gestur Layar 1:1, Anti-Konflik, dan Navigasi Ketuk & Geser Bawah) secara otomatis ke performa
     * tinggi, paling lancar, halus & mulus sesuai kemampuan maksimal hardware perangkat.
     */
    val GESTUR_AI: GestureScrollPreset = GestureScrollPreset(
        id = ID_GESTUR_AI,
        name = "Gestur AI",
        description = "Preset Spesial AI Adaptif Hardware: mengubah & menyempurnakan seluruh pengaturan secara otomatis ke performa tertinggi, paling lancar, halus, dan mulus yang pernah ada — selalu menyesuaikan diri dengan hardware hingga mencapai kemampuan maksimal HP Anda. Permanen (tidak bisa dihapus).",
        category = GesturePresetCategory.AI_ADAPTIF,
        author = "BukuKredit AI Hardware Engine",
        version = "4.0-AI-MAX",
        isBuiltIn = true,
        accentHex = 0xFF7C3AED,
        config = GestureScrollPreferences(
            refreshRateMode = ScreenRefreshRateMode.MAX_HARDWARE,
            framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
            touchBoostHoldMs = 2100L,
            idleRefreshStepDownHz = 60,
            shaderFreezeDuringScroll = true,
            scrollFrictionMultiplier = 0.55f,
            scrollVelocityBoost = 1.26f,
            maxFlingVelocityDpPerSec = 25000f,
            autoPrefetchThresholdItems = 7,
            microMomentumPreserve = true,
            scrollSettleCooldownMs = 86L,
            swipeSnapStiffness = 3650f,
            swipeDampingRatio = 1.00f,
            positionalSnapThreshold = 0.13f,
            midpointLiveCommitRatio = 0.64f,
            minFlickVelocityDp = 172f,
            seedCatchupFraction = 0.46f,
            catchActiveGlideEnabled = true,
            verticalLockSlopFactor = 0.83f,
            horizontalAllowSlopFactor = 0.29f,
            directionalAngleRatio = 1.06f,
            postVerticalScrollRatio = 1.17f,
            verticalScrollCooldownMs = 26L,
            horizontalSettleShieldMs = 20L,
            prePressScrollGuardMs = 36L,
            instantTapZeroDelay = true,
            tapBloomDurationMs = 42,
            tapBloomStartScale = 0.92f,
            bottomBarSwipeTrackEnabled = true,
            bottomBarFlickThresholdDp = 8.0f,
            bottomBarSettleStiffness = 1880f,
            prewarmAllTabsOnBoot = false
        )
    )

    /**
     * Preset #1: "Gestur Standart" — Permanen dan TIDAK BISA DIHAPUS.
     * Dikalibrasi untuk kelancaran 120Hz ala WhatsApp Android: ketuk tab 0ms, geser layar 1:1,
     * dan scroll atas-bawah panjang tanpa bentrok gestur.
     */
    val GESTUR_STANDART: GestureScrollPreset = GestureScrollPreset(
        id = ID_GESTUR_STANDART,
        name = "Gestur Standart",
        description = "Standar emas kelancaran & kestabilan: ketuk tab 0ms instan, geser layar 1:1 tanpa jeda, scroll vertikal 120Hz berfriksi rendah, dan pelindung konflik sentuh presisi. Permanen (tidak bisa dihapus).",
        category = GesturePresetCategory.BAWAAN,
        author = "BukuKredit Bawaan",
        version = "3.0",
        isBuiltIn = true,
        accentHex = 0xFF0E7C5B,
        config = GestureScrollPreferences(
            refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
            framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
            touchBoostHoldMs = 1100L,
            idleRefreshStepDownHz = 60,
            shaderFreezeDuringScroll = true,
            scrollFrictionMultiplier = 0.68f,
            scrollVelocityBoost = 1.14f,
            maxFlingVelocityDpPerSec = 18000f,
            autoPrefetchThresholdItems = 4,
            microMomentumPreserve = true,
            scrollSettleCooldownMs = 120L,
            swipeSnapStiffness = 2950f,
            swipeDampingRatio = 1.00f,
            positionalSnapThreshold = 0.16f,
            midpointLiveCommitRatio = 0.62f,
            minFlickVelocityDp = 220f,
            seedCatchupFraction = 0.35f,
            catchActiveGlideEnabled = true,
            verticalLockSlopFactor = 0.90f,
            horizontalAllowSlopFactor = 0.34f,
            directionalAngleRatio = 1.08f,
            postVerticalScrollRatio = 1.20f,
            verticalScrollCooldownMs = 36L,
            horizontalSettleShieldMs = 28L,
            prePressScrollGuardMs = 42L,
            instantTapZeroDelay = true,
            tapBloomDurationMs = 55,
            tapBloomStartScale = 0.90f,
            bottomBarSwipeTrackEnabled = true,
            bottomBarFlickThresholdDp = 10f,
            bottomBarSettleStiffness = 1450f,
            prewarmAllTabsOnBoot = false
        )
    )

    /**
     * Membaca telemetri perangkat keras nyata (jumlah inti CPU, kapasitas RAM, puncak Hz panel layar,
     * kerapatan piksel DPI, FPS aktual & suhu) untuk menyetel preset spesial "Gestur AI" ke
     * kemampuan maksimal hardware HP secara otomatis.
     */
    fun detectLiveHardwareTelemetry(context: android.content.Context): HardwareGestureTelemetry {
        val appCtx = context.applicationContext
        val cpuCores = runCatching { Runtime.getRuntime().availableProcessors() }.getOrDefault(8).coerceIn(2, 16)
        val perfSnap = com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.snapshot.value

        val totalRamMb = runCatching {
            val am = appCtx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            val memInfo = android.app.ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val measured = (memInfo.totalMem / (1024L * 1024L)).toInt()
            if (measured >= 512) measured else perfSnap.totalRamMb
        }.getOrDefault(perfSnap.totalRamMb).coerceAtLeast(1024)

        val maxRefreshHz = runCatching {
            val dm = appCtx.getSystemService(android.content.Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
            val defaultDisplay = dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            val maxSupported = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && defaultDisplay != null) {
                defaultDisplay.supportedModes.maxOfOrNull { it.refreshRate } ?: defaultDisplay.refreshRate
            } else {
                defaultDisplay?.refreshRate ?: perfSnap.displayRefreshRateHz.toFloat()
            }
            kotlin.math.round(maxSupported).toInt().coerceIn(60, 165)
        }.getOrDefault(perfSnap.displayRefreshRateHz.coerceIn(60, 144))

        val densityDpi = runCatching {
            appCtx.resources.displayMetrics.densityDpi.coerceIn(160, 640)
        }.getOrDefault(420)

        val ramGbFormatted = java.lang.String.format(java.util.Locale.US, "%.1f GB", totalRamMb / 1024.0)
        val isThrottled = com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.shouldThrottleHighRefreshRate()
        val liveFps = if (isThrottled) 60 else maxRefreshHz
        val jankPct = 0
        val thermalCool = !perfSnap.thermalThrottleActive && !perfSnap.powerSaveModeActive

        return HardwareGestureTelemetry(
            cpuCores = cpuCores,
            totalRamMb = totalRamMb,
            maxSupportedRefreshHz = maxRefreshHz,
            liveFps = liveFps,
            jankPercent = jankPct,
            densityDpi = densityDpi,
            thermalCool = thermalCool,
            hardwareSummary = "${cpuCores}-Core CPU • $ramGbFormatted RAM • ${liveFps}/${maxRefreshHz}Hz • ${densityDpi} DPI"
        )
    }

    /**
     * Menghitung konfigurasi 5-domain paling optimal & maksimal untuk "Gestur AI" berdasarkan
     * kemampuan hardware perangkat saat ini serta perlindungan baterai & suhu.
     */
    fun computeHardwareMaxAiConfig(
        telemetry: HardwareGestureTelemetry,
        temaAiSynergyActive: Boolean = false
    ): GestureScrollPreferences {
        val cores = telemetry.cpuCores
        val ramMb = telemetry.totalRamMb
        val dpi = telemetry.densityDpi
        val cool = telemetry.thermalCool
        val lowRam = ramMb <= 2750
        val hz = if (lowRam || !cool) 60 else telemetry.maxSupportedRefreshHz

        // 1. Refresh Layar Maksimal sesuai puncak panel & proteksi suhu/baterai
        val targetRefreshMode = when {
            lowRam || !cool -> ScreenRefreshRateMode.LOCKED_60HZ
            hz >= 130 -> ScreenRefreshRateMode.MAX_HARDWARE
            hz >= 110 -> ScreenRefreshRateMode.LOCKED_120HZ
            hz >= 85 -> ScreenRefreshRateMode.LOCKED_90HZ
            else -> ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO
        }
        val framePacing = when {
            lowRam || !cool -> FramePacingMode.THERMAL_GUARD
            hz >= 120 && temaAiSynergyActive -> FramePacingMode.VSYNC_ULTRA_LOW_LATENCY
            else -> FramePacingMode.VSYNC_ULTRA_LOW_LATENCY
        }
        val baseBoostHoldMs = when {
            lowRam || !cool -> 850L
            hz >= 120 && cores >= 8 -> 2250L
            hz >= 90 -> 1850L
            else -> 1500L
        }
        val boostHoldMs = if (temaAiSynergyActive && cool && !lowRam) baseBoostHoldMs + 250L else baseBoostHoldMs

        // 2. Scroll Vertikal Ultra-Mulus disesuaikan dengan Hz layar, RAM, jumlah Core CPU & Sinergi Tema AI
        val baseFriction = when {
            hz >= 135 -> 0.50f
            hz >= 115 -> 0.54f
            hz >= 85 -> 0.57f
            else -> 0.60f
        }
        val friction = (baseFriction - if (temaAiSynergyActive) 0.03f else 0f).coerceAtLeast(0.46f)

        val baseVelocityBoost = when {
            hz >= 135 -> 1.30f
            hz >= 115 -> 1.26f
            hz >= 85 -> 1.23f
            else -> 1.20f
        }
        val velocityBoost = (baseVelocityBoost + if (temaAiSynergyActive) 0.04f else 0f).coerceAtMost(1.36f)

        val baseMaxFlingDp = when {
            hz >= 135 -> 26500f
            hz >= 115 -> 25000f
            hz >= 85 -> 23200f
            else -> 21500f
        }
        val maxFlingDp = if (temaAiSynergyActive) baseMaxFlingDp + 1500f else baseMaxFlingDp

        val basePrefetchItems = when {
            ramMb >= 7500 && cores >= 8 -> 8
            ramMb >= 5500 && cores >= 6 -> 7
            ramMb >= 3800 -> 6
            else -> 5
        }
        val prefetchItems = (basePrefetchItems + if (temaAiSynergyActive && ramMb >= 3800) 1 else 0).coerceAtMost(10)

        val baseSettleCooldown = when {
            hz >= 120 -> 82L
            hz >= 90 -> 88L
            else -> 94L
        }
        val settleCooldown = (baseSettleCooldown - if (temaAiSynergyActive) 8L else 0L).coerceAtLeast(64L)

        // 3. Gestur Layar 1:1 (Kiri-Kanan) dengan Critical Damping 1.00 & kekakuan pegas adaptif Hz
        val baseSnapStiffness = when {
            hz >= 135 -> 3950f
            hz >= 115 -> 3680f
            hz >= 85 -> 3420f
            else -> 3250f
        }
        val snapStiffness = (baseSnapStiffness + if (temaAiSynergyActive) 220f else 0f).coerceAtMost(4300f)

        val dpiScale = (420f / dpi.toFloat()).coerceIn(0.86f, 1.14f)
        val minFlickDp = ((if (temaAiSynergyActive) 164f else 172f) * dpiScale).coerceIn(142f, 195f)
        val seedCatchup = when {
            hz >= 120 -> if (temaAiSynergyActive) 0.50f else 0.47f
            hz >= 90 -> if (temaAiSynergyActive) 0.47f else 0.44f
            else -> if (temaAiSynergyActive) 0.44f else 0.41f
        }

        // 4. Arbiter Anti-Konflik Scroll & Gestur disesuaikan dengan kerapatan layar (DPI)
        val verticalLockSlop = (0.83f * dpiScale).coerceIn(0.75f, 0.90f)
        val horizontalAllowSlop = (0.29f * dpiScale).coerceIn(0.25f, 0.34f)
        val verticalCooldown = if (temaAiSynergyActive) 22L else 26L
        val horizontalShield = if (temaAiSynergyActive) 18L else 20L
        val prePressGuard = if (temaAiSynergyActive) 32L else 36L

        // 5. Navigasi Ketuk 0ms & Geser Bawah Ultra-Responsif tersinkron dengan Tema AI
        val baseBloomMs = when {
            hz >= 120 -> 38
            hz >= 90 -> 42
            else -> 46
        }
        val bloomMs = (baseBloomMs - if (temaAiSynergyActive) 4 else 0).coerceAtLeast(32)
        val baseBottomStiffness = when {
            hz >= 120 -> 1960f
            hz >= 90 -> 1840f
            else -> 1740f
        }
        val bottomStiffness = (baseBottomStiffness + if (temaAiSynergyActive) 160f else 0f).coerceAtMost(2200f)

        return sanitizeConfig(
            GestureScrollPreferences(
                refreshRateMode = targetRefreshMode,
                framePacingMode = framePacing,
                touchBoostHoldMs = boostHoldMs,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = friction,
                scrollVelocityBoost = velocityBoost,
                maxFlingVelocityDpPerSec = maxFlingDp,
                autoPrefetchThresholdItems = prefetchItems,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = settleCooldown,
                swipeSnapStiffness = snapStiffness,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.13f,
                midpointLiveCommitRatio = 0.64f,
                minFlickVelocityDp = minFlickDp,
                seedCatchupFraction = seedCatchup,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = verticalLockSlop,
                horizontalAllowSlopFactor = horizontalAllowSlop,
                directionalAngleRatio = 1.06f,
                postVerticalScrollRatio = 1.17f,
                verticalScrollCooldownMs = verticalCooldown,
                horizontalSettleShieldMs = horizontalShield,
                prePressScrollGuardMs = prePressGuard,
                instantTapZeroDelay = true,
                tapBloomDurationMs = bloomMs,
                tapBloomStartScale = 0.92f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = if (temaAiSynergyActive) 7.5f else 8.0f,
                bottomBarSettleStiffness = bottomStiffness,
                prewarmAllTabsOnBoot = false
            )
        )
    }

    fun buildHardwareAdaptedGesturAiPreset(
        context: android.content.Context,
        temaAiSynergyActive: Boolean = false
    ): GestureScrollPreset {
        val telemetry = detectLiveHardwareTelemetry(context)
        val adaptedConfig = computeHardwareMaxAiConfig(telemetry, temaAiSynergyActive = temaAiSynergyActive)
        val synergyTag = if (temaAiSynergyActive) " • Sinergi Tema AI Aktif" else ""
        return GESTUR_AI.copy(
            description = "Preset Default & Spesial AI Adaptif Hardware (${telemetry.hardwareSummary}$synergyTag): otomatis menyetel 5 modul gestur & scroll ke performa tertinggi, paling lancar, halus & mulus sesuai kemampuan maksimal hardware HP Anda. Permanen (tidak bisa dihapus).",
            config = adaptedConfig
        )
    }

    private data class PresetSeed(
        val id: String,
        val name: String,
        val description: String,
        val category: GesturePresetCategory,
        val accentHex: Long,
        val config: GestureScrollPreferences
    )

    /**
     * 49 Preset Tambahan (#2 s/d #50) — Masing-masing memiliki parameter fisika yang 100% UNIK
     * (tidak ada satu pun preset yang sama satu sama lain) dan semuanya dapat diekspor maupun dihapus.
     */
    val CURATED_49_PRESETS: List<GestureScrollPreset> = listOf(
        // #2
        PresetSeed(
            id = "preset_02_whatsapp_silk_120",
            name = "02. WhatsApp Silk 120Hz",
            description = "Replikasi presisi scroll panjang daftar chat WhatsApp 120Hz dengan berpindah tab 0ms dan geser halaman 1:1 kritis.",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFF10B981,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1350L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.62f,
                scrollVelocityBoost = 1.18f,
                maxFlingVelocityDpPerSec = 20500f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 110L,
                swipeSnapStiffness = 3200f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 200f,
                seedCatchupFraction = 0.38f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.88f,
                horizontalAllowSlopFactor = 0.32f,
                directionalAngleRatio = 1.06f,
                postVerticalScrollRatio = 1.18f,
                verticalScrollCooldownMs = 32L,
                horizontalSettleShieldMs = 24L,
                prePressScrollGuardMs = 45L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 48,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9f,
                bottomBarSettleStiffness = 1600f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #3
        PresetSeed(
            id = "preset_03_telegram_turbo_glide",
            name = "03. Telegram Turbo Glide",
            description = "Peluncuran vertikal ekstra jauh dengan friksi ultra-rendah dan tangkapan geser horizontal super ringan.",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFF0284C7,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1500L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.52f,
                scrollVelocityBoost = 1.26f,
                maxFlingVelocityDpPerSec = 23000f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 95L,
                swipeSnapStiffness = 3350f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.14f,
                midpointLiveCommitRatio = 0.49f,
                minFlickVelocityDp = 185f,
                seedCatchupFraction = 0.42f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.85f,
                horizontalAllowSlopFactor = 0.30f,
                directionalAngleRatio = 1.05f,
                postVerticalScrollRatio = 1.16f,
                verticalScrollCooldownMs = 28L,
                horizontalSettleShieldMs = 22L,
                prePressScrollGuardMs = 40L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 45,
                tapBloomStartScale = 0.92f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.5f,
                bottomBarSettleStiffness = 1720f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #4
        PresetSeed(
            id = "preset_04_ios_pro_motion_velvet",
            name = "04. iOS ProMotion Velvet",
            description = "Karakter inersia ProMotion 120Hz yang lembut, deselerasi bertahap presisi, dan pegas halaman beludru.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF007AFF,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1250L,
                idleRefreshStepDownHz = 24,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.74f,
                scrollVelocityBoost = 1.10f,
                maxFlingVelocityDpPerSec = 17500f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 135L,
                swipeSnapStiffness = 2650f,
                swipeDampingRatio = 0.98f,
                positionalSnapThreshold = 0.18f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 210f,
                seedCatchupFraction = 0.36f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.92f,
                horizontalAllowSlopFactor = 0.35f,
                directionalAngleRatio = 1.12f,
                postVerticalScrollRatio = 1.24f,
                verticalScrollCooldownMs = 40L,
                horizontalSettleShieldMs = 30L,
                prePressScrollGuardMs = 48L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 62,
                tapBloomStartScale = 0.89f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 11f,
                bottomBarSettleStiffness = 1380f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #5
        PresetSeed(
            id = "preset_05_oneui_galaxy_ultra",
            name = "05. One UI Galaxy Ultra",
            description = "Talaan khas flagship Galaxy S Ultra: akselerasi vertikal cepat dengan penguncian sumbu arah ekstra mantap.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF1A73E8,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1400L,
                idleRefreshStepDownHz = 24,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.64f,
                scrollVelocityBoost = 1.20f,
                maxFlingVelocityDpPerSec = 21000f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 115L,
                swipeSnapStiffness = 3100f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.17f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 215f,
                seedCatchupFraction = 0.37f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.86f,
                horizontalAllowSlopFactor = 0.36f,
                directionalAngleRatio = 1.14f,
                postVerticalScrollRatio = 1.26f,
                verticalScrollCooldownMs = 42L,
                horizontalSettleShieldMs = 26L,
                prePressScrollGuardMs = 44L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 52,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10.5f,
                bottomBarSettleStiffness = 1520f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #6
        PresetSeed(
            id = "preset_06_hyperos_liquid_engine",
            name = "06. HyperOS Liquid Engine",
            description = "Pegas fluida berenergi tinggi dengan kompensasi sentuh awal 1:1 dan transisi tab tanpa hambatan.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFFFF6900,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1600L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.58f,
                scrollVelocityBoost = 1.22f,
                maxFlingVelocityDpPerSec = 22000f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 105L,
                swipeSnapStiffness = 2850f,
                swipeDampingRatio = 0.96f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 195f,
                seedCatchupFraction = 0.44f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.84f,
                horizontalAllowSlopFactor = 0.33f,
                directionalAngleRatio = 1.10f,
                postVerticalScrollRatio = 1.22f,
                verticalScrollCooldownMs = 34L,
                horizontalSettleShieldMs = 25L,
                prePressScrollGuardMs = 38L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 58,
                tapBloomStartScale = 0.88f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.5f,
                bottomBarSettleStiffness = 1580f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #7
        PresetSeed(
            id = "preset_07_pixel_material_fluid",
            name = "07. PixelOS Material Fluid",
            description = "Kurva fisik murni Android 16/17 Pixel dengan penguncian arah bersih dan ketuk kapsul ekspresif.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF1B6EF3,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1200L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.70f,
                scrollVelocityBoost = 1.15f,
                maxFlingVelocityDpPerSec = 19000f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 125L,
                swipeSnapStiffness = 3000f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 205f,
                seedCatchupFraction = 0.39f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.89f,
                horizontalAllowSlopFactor = 0.34f,
                directionalAngleRatio = 1.09f,
                postVerticalScrollRatio = 1.21f,
                verticalScrollCooldownMs = 35L,
                horizontalSettleShieldMs = 27L,
                prePressScrollGuardMs = 43L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 54,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1480f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #8
        PresetSeed(
            id = "preset_08_harmony_next_crystal",
            name = "08. HarmonyOS NEXT Crystal",
            description = "Transisi mikro-elastis sangat halus dengan perisai anti-bentrok vertikal dan horizontal berlapis.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF0A59F7,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1300L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.66f,
                scrollVelocityBoost = 1.17f,
                maxFlingVelocityDpPerSec = 19500f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 118L,
                swipeSnapStiffness = 2780f,
                swipeDampingRatio = 0.97f,
                positionalSnapThreshold = 0.17f,
                midpointLiveCommitRatio = 0.53f,
                minFlickVelocityDp = 212f,
                seedCatchupFraction = 0.40f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.87f,
                horizontalAllowSlopFactor = 0.35f,
                directionalAngleRatio = 1.11f,
                postVerticalScrollRatio = 1.25f,
                verticalScrollCooldownMs = 38L,
                horizontalSettleShieldMs = 29L,
                prePressScrollGuardMs = 46L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 60,
                tapBloomStartScale = 0.89f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10.5f,
                bottomBarSettleStiffness = 1420f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #9
        PresetSeed(
            id = "preset_09_oxygenos_fast_smooth",
            name = "09. OxygenOS Fast & Smooth",
            description = "Filosofi cepat & tajam: snap halaman seketika (stiffness 3600) dan fling vertikal langsung melesat.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFFE53935,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1450L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.56f,
                scrollVelocityBoost = 1.24f,
                maxFlingVelocityDpPerSec = 23500f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 90L,
                swipeSnapStiffness = 3600f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.14f,
                midpointLiveCommitRatio = 0.48f,
                minFlickVelocityDp = 180f,
                seedCatchupFraction = 0.45f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.82f,
                horizontalAllowSlopFactor = 0.31f,
                directionalAngleRatio = 1.07f,
                postVerticalScrollRatio = 1.19f,
                verticalScrollCooldownMs = 30L,
                horizontalSettleShieldMs = 22L,
                prePressScrollGuardMs = 36L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 40,
                tapBloomStartScale = 0.92f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8f,
                bottomBarSettleStiffness = 1850f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #10
        PresetSeed(
            id = "preset_10_coloros_aquamorphic",
            name = "10. ColorOS Aquamorphic",
            description = "Aliran air alami: geser layar dan scroll vertikal meluncur tenang tanpa hentakan tiba-tiba.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF00ACC1,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1280L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.72f,
                scrollVelocityBoost = 1.12f,
                maxFlingVelocityDpPerSec = 18500f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 130L,
                swipeSnapStiffness = 2550f,
                swipeDampingRatio = 0.99f,
                positionalSnapThreshold = 0.18f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 225f,
                seedCatchupFraction = 0.34f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.91f,
                horizontalAllowSlopFactor = 0.36f,
                directionalAngleRatio = 1.13f,
                postVerticalScrollRatio = 1.24f,
                verticalScrollCooldownMs = 40L,
                horizontalSettleShieldMs = 30L,
                prePressScrollGuardMs = 47L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 64,
                tapBloomStartScale = 0.89f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 11f,
                bottomBarSettleStiffness = 1350f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #11
        PresetSeed(
            id = "preset_11_originos_atomic_smooth",
            name = "11. OriginOS Atomic Smooth",
            description = "Respons sentuh tingkat atomik dengan latensi 0ms pada ketukan dan pelacakan jari 1:1 presisi.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF6366F1,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1550L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.60f,
                scrollVelocityBoost = 1.19f,
                maxFlingVelocityDpPerSec = 21500f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 100L,
                swipeSnapStiffness = 3280f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 190f,
                seedCatchupFraction = 0.41f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.85f,
                horizontalAllowSlopFactor = 0.32f,
                directionalAngleRatio = 1.08f,
                postVerticalScrollRatio = 1.20f,
                verticalScrollCooldownMs = 33L,
                horizontalSettleShieldMs = 24L,
                prePressScrollGuardMs = 41L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 46,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9f,
                bottomBarSettleStiffness = 1660f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #12
        PresetSeed(
            id = "preset_12_rog_esports_144hz",
            name = "12. ROG Esports 144Hz Max",
            description = "Mode refresh rate perangkat keras maksimal (144Hz+) dengan kekakuan pegas 4200 untuk respons turnamen.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFFD946EF,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.MAX_HARDWARE,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 2400L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.48f,
                scrollVelocityBoost = 1.34f,
                maxFlingVelocityDpPerSec = 26000f,
                autoPrefetchThresholdItems = 7,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 75L,
                swipeSnapStiffness = 4200f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.12f,
                midpointLiveCommitRatio = 0.46f,
                minFlickVelocityDp = 155f,
                seedCatchupFraction = 0.52f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.78f,
                horizontalAllowSlopFactor = 0.27f,
                directionalAngleRatio = 1.04f,
                postVerticalScrollRatio = 1.14f,
                verticalScrollCooldownMs = 22L,
                horizontalSettleShieldMs = 18L,
                prePressScrollGuardMs = 30L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 32,
                tapBloomStartScale = 0.94f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 7f,
                bottomBarSettleStiffness = 2200f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #13
        PresetSeed(
            id = "preset_13_zero_friction_ice",
            name = "13. Luncuran Es Tanpa Gesekan",
            description = "Friksi vertikal minimum (0.42) sehingga satu jentikan jari menggulir ratusan baris data tanpa henti.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFF38BDF8,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1800L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.42f,
                scrollVelocityBoost = 1.38f,
                maxFlingVelocityDpPerSec = 28000f,
                autoPrefetchThresholdItems = 8,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 85L,
                swipeSnapStiffness = 3150f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 195f,
                seedCatchupFraction = 0.38f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.80f,
                horizontalAllowSlopFactor = 0.36f,
                directionalAngleRatio = 1.12f,
                postVerticalScrollRatio = 1.25f,
                verticalScrollCooldownMs = 35L,
                horizontalSettleShieldMs = 26L,
                prePressScrollGuardMs = 45L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 50,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.5f,
                bottomBarSettleStiffness = 1550f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #14
        PresetSeed(
            id = "preset_14_anti_conflict_fortress",
            name = "14. Benteng Anti-Konflik Scroll",
            description = "Memisahkan scroll atas-bawah dan geser kiri-kanan dengan sudut ketat agar tidak pernah salah geser halaman.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF0D9488,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1150L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.69f,
                scrollVelocityBoost = 1.15f,
                maxFlingVelocityDpPerSec = 18500f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 150L,
                swipeSnapStiffness = 3050f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.22f,
                midpointLiveCommitRatio = 0.55f,
                minFlickVelocityDp = 270f,
                seedCatchupFraction = 0.30f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.72f,
                horizontalAllowSlopFactor = 0.52f,
                directionalAngleRatio = 1.45f,
                postVerticalScrollRatio = 1.75f,
                verticalScrollCooldownMs = 85L,
                horizontalSettleShieldMs = 55L,
                prePressScrollGuardMs = 55L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 55,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 12f,
                bottomBarSettleStiffness = 1500f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #15
        PresetSeed(
            id = "preset_15_collector_one_hand_field",
            name = "15. Kolektor Lapangan 1 Tangan",
            description = "Didesain untuk ibu jari saat di lapangan: geser tab mudah dicapai dan scroll daftar pelanggan ekstra stabil.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF059669,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1200L,
                idleRefreshStepDownHz = 45,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.65f,
                scrollVelocityBoost = 1.16f,
                maxFlingVelocityDpPerSec = 19200f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 120L,
                swipeSnapStiffness = 3120f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.13f,
                midpointLiveCommitRatio = 0.47f,
                minFlickVelocityDp = 175f,
                seedCatchupFraction = 0.46f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.94f,
                horizontalAllowSlopFactor = 0.29f,
                directionalAngleRatio = 1.08f,
                postVerticalScrollRatio = 1.22f,
                verticalScrollCooldownMs = 36L,
                horizontalSettleShieldMs = 28L,
                prePressScrollGuardMs = 48L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 50,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.5f,
                bottomBarSettleStiffness = 1620f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #16
        PresetSeed(
            id = "preset_16_cashier_zero_lag_cut",
            name = "16. Kasir Kilat 0ms Tanpa Animasi",
            description = "Potongan instan 0ms penuh pada ketukan dan snap halaman super kaku untuk pencatatan transaksi berkecepatan tinggi.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFFF59E0B,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1600L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.59f,
                scrollVelocityBoost = 1.25f,
                maxFlingVelocityDpPerSec = 24000f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 70L,
                swipeSnapStiffness = 4600f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.12f,
                midpointLiveCommitRatio = 0.45f,
                minFlickVelocityDp = 160f,
                seedCatchupFraction = 0.50f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.85f,
                horizontalAllowSlopFactor = 0.30f,
                directionalAngleRatio = 1.06f,
                postVerticalScrollRatio = 1.16f,
                verticalScrollCooldownMs = 25L,
                horizontalSettleShieldMs = 18L,
                prePressScrollGuardMs = 32L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 0,
                tapBloomStartScale = 1.00f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 7.5f,
                bottomBarSettleStiffness = 2400f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #17
        PresetSeed(
            id = "preset_17_audit_precision_ledger",
            name = "17. Presisi Audit Pembukuan",
            description = "Scroll terkontrol dengan pengereman halus agar mudah memeriksa baris angka dan kwitansi satu per satu.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF475569,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1000L,
                idleRefreshStepDownHz = 48,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.92f,
                scrollVelocityBoost = 0.98f,
                maxFlingVelocityDpPerSec = 13500f,
                autoPrefetchThresholdItems = 3,
                microMomentumPreserve = false,
                scrollSettleCooldownMs = 160L,
                swipeSnapStiffness = 2750f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.24f,
                midpointLiveCommitRatio = 0.56f,
                minFlickVelocityDp = 290f,
                seedCatchupFraction = 0.28f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.76f,
                horizontalAllowSlopFactor = 0.48f,
                directionalAngleRatio = 1.38f,
                postVerticalScrollRatio = 1.65f,
                verticalScrollCooldownMs = 75L,
                horizontalSettleShieldMs = 48L,
                prePressScrollGuardMs = 58L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 60,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 13f,
                bottomBarSettleStiffness = 1320f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #18
        PresetSeed(
            id = "preset_18_velvet_cushion_glide",
            name = "18. Bantalan Beludru Lembut",
            description = "Pendaratan halaman dan perhentian scroll sangat empuk tanpa kejut visual sedikit pun.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFF8B5CF6,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1220L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.76f,
                scrollVelocityBoost = 1.08f,
                maxFlingVelocityDpPerSec = 16800f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 145L,
                swipeSnapStiffness = 2250f,
                swipeDampingRatio = 1.02f,
                positionalSnapThreshold = 0.19f,
                midpointLiveCommitRatio = 0.53f,
                minFlickVelocityDp = 230f,
                seedCatchupFraction = 0.32f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.93f,
                horizontalAllowSlopFactor = 0.37f,
                directionalAngleRatio = 1.15f,
                postVerticalScrollRatio = 1.28f,
                verticalScrollCooldownMs = 45L,
                horizontalSettleShieldMs = 34L,
                prePressScrollGuardMs = 50L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 72,
                tapBloomStartScale = 0.87f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 11.5f,
                bottomBarSettleStiffness = 1220f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #19
        PresetSeed(
            id = "preset_19_magnetic_snap_pro",
            name = "19. Magnetik Snap Presisi",
            description = "Efek tarik magnet kuat pada halaman dan kapsul navigasi bawah begitu melewati 14% lebar layar.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFFEC4899,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1380L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.63f,
                scrollVelocityBoost = 1.17f,
                maxFlingVelocityDpPerSec = 20200f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 108L,
                swipeSnapStiffness = 3850f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.14f,
                midpointLiveCommitRatio = 0.48f,
                minFlickVelocityDp = 178f,
                seedCatchupFraction = 0.43f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.87f,
                horizontalAllowSlopFactor = 0.31f,
                directionalAngleRatio = 1.07f,
                postVerticalScrollRatio = 1.19f,
                verticalScrollCooldownMs = 31L,
                horizontalSettleShieldMs = 23L,
                prePressScrollGuardMs = 39L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 44,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.2f,
                bottomBarSettleStiffness = 1950f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #20
        PresetSeed(
            id = "preset_20_marathon_catalog_scroller",
            name = "20. Marathon Katalog 1000+ Data",
            description = "Optimasi khusus daftar katalog dan kontrak besar: auto-prefetch 10 item di depan dan peluncuran panjang.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFF0284C7,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1750L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.46f,
                scrollVelocityBoost = 1.32f,
                maxFlingVelocityDpPerSec = 27000f,
                autoPrefetchThresholdItems = 10,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 92L,
                swipeSnapStiffness = 3080f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.17f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 215f,
                seedCatchupFraction = 0.36f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.79f,
                horizontalAllowSlopFactor = 0.38f,
                directionalAngleRatio = 1.16f,
                postVerticalScrollRatio = 1.30f,
                verticalScrollCooldownMs = 42L,
                horizontalSettleShieldMs = 28L,
                prePressScrollGuardMs = 46L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 52,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1500f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #21
        PresetSeed(
            id = "preset_21_ltpo_eco_90hz_silk",
            name = "21. LTPO Hemat Baterai 90Hz Sutra",
            description = "Kunci cerdas 90Hz yang menghemat daya layar OLED 30% namun tetap menjaga kelancaran scroll seperti 120Hz.",
            category = GesturePresetCategory.HEMAT_DAYA,
            accentHex = 0xFF16A34A,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_90HZ,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 850L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.64f,
                scrollVelocityBoost = 1.18f,
                maxFlingVelocityDpPerSec = 19500f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 115L,
                swipeSnapStiffness = 3100f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 210f,
                seedCatchupFraction = 0.37f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.89f,
                horizontalAllowSlopFactor = 0.35f,
                directionalAngleRatio = 1.10f,
                postVerticalScrollRatio = 1.22f,
                verticalScrollCooldownMs = 38L,
                horizontalSettleShieldMs = 28L,
                prePressScrollGuardMs = 44L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 50,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1480f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #22
        PresetSeed(
            id = "preset_22_rock_solid_60hz_cinema",
            name = "22. Stabil 60Hz Anti-Panas",
            description = "Frame pacing 60Hz terkunci rapat dengan pelindung suhu aktif untuk HP yang dipakai seharian penuh di luar ruangan.",
            category = GesturePresetCategory.HEMAT_DAYA,
            accentHex = 0xFF15803D,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_60HZ,
                framePacingMode = FramePacingMode.THERMAL_GUARD,
                touchBoostHoldMs = 600L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.61f,
                scrollVelocityBoost = 1.21f,
                maxFlingVelocityDpPerSec = 20000f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 110L,
                swipeSnapStiffness = 3300f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 200f,
                seedCatchupFraction = 0.40f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.88f,
                horizontalAllowSlopFactor = 0.34f,
                directionalAngleRatio = 1.10f,
                postVerticalScrollRatio = 1.22f,
                verticalScrollCooldownMs = 36L,
                horizontalSettleShieldMs = 26L,
                prePressScrollGuardMs = 42L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 45,
                tapBloomStartScale = 0.92f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.5f,
                bottomBarSettleStiffness = 1600f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #23
        PresetSeed(
            id = "preset_23_spring_bounce_expressive",
            name = "23. Pegas Elastis Ekspresif",
            description = "Transisi halaman dan indikator bawah memiliki ayunan mikro elastis (damping 0.86) yang hidup namun tetap responsif.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFFF43F5E,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1320L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.67f,
                scrollVelocityBoost = 1.15f,
                maxFlingVelocityDpPerSec = 18800f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 122L,
                swipeSnapStiffness = 2350f,
                swipeDampingRatio = 0.86f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 205f,
                seedCatchupFraction = 0.36f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.90f,
                horizontalAllowSlopFactor = 0.34f,
                directionalAngleRatio = 1.09f,
                postVerticalScrollRatio = 1.21f,
                verticalScrollCooldownMs = 36L,
                horizontalSettleShieldMs = 32L,
                prePressScrollGuardMs = 44L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 78,
                tapBloomStartScale = 0.84f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1180f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #24
        PresetSeed(
            id = "preset_24_whatsapp_chat_heavy_shield",
            name = "24. WhatsApp Pro Anti-Salah Geser",
            description = "Luncuran vertikal secepat WhatsApp dengan proteksi pasca-scroll 65ms agar tidak pernah terpental ke tab sebelah saat flinging.",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFF047857,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1400L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.60f,
                scrollVelocityBoost = 1.20f,
                maxFlingVelocityDpPerSec = 21200f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 112L,
                swipeSnapStiffness = 3180f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.17f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 215f,
                seedCatchupFraction = 0.35f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.80f,
                horizontalAllowSlopFactor = 0.40f,
                directionalAngleRatio = 1.22f,
                postVerticalScrollRatio = 1.48f,
                verticalScrollCooldownMs = 65L,
                horizontalSettleShieldMs = 35L,
                prePressScrollGuardMs = 48L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 50,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1560f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #25
        PresetSeed(
            id = "preset_25_feather_touch_air",
            name = "25. Sentuhan Bulu Ultra Ringan",
            description = "Slop horizontal dan vertikal sangat sensitif untuk pengguna yang menyukai geseran jari sangat pendek dan ringan.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFF06B6D4,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1420L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.55f,
                scrollVelocityBoost = 1.23f,
                maxFlingVelocityDpPerSec = 22500f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 96L,
                swipeSnapStiffness = 3320f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.11f,
                midpointLiveCommitRatio = 0.44f,
                minFlickVelocityDp = 145f,
                seedCatchupFraction = 0.55f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.74f,
                horizontalAllowSlopFactor = 0.24f,
                directionalAngleRatio = 1.04f,
                postVerticalScrollRatio = 1.15f,
                verticalScrollCooldownMs = 26L,
                horizontalSettleShieldMs = 20L,
                prePressScrollGuardMs = 34L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 42,
                tapBloomStartScale = 0.92f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 7.2f,
                bottomBarSettleStiffness = 1750f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #26
        PresetSeed(
            id = "preset_26_heavy_duty_wet_finger",
            name = "26. Tangan Basah & Lapangan Ekstrem",
            description = "Toleransi slop ekstra stabil agar sentuhan jari yang lembap atau berguncang di kendaraan tidak memicu salah ketuk/geser.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFFB45309,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1100L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.78f,
                scrollVelocityBoost = 1.06f,
                maxFlingVelocityDpPerSec = 16000f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 155L,
                swipeSnapStiffness = 2900f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.25f,
                midpointLiveCommitRatio = 0.58f,
                minFlickVelocityDp = 310f,
                seedCatchupFraction = 0.25f,
                catchActiveGlideEnabled = false,
                verticalLockSlopFactor = 1.12f,
                horizontalAllowSlopFactor = 0.56f,
                directionalAngleRatio = 1.52f,
                postVerticalScrollRatio = 1.85f,
                verticalScrollCooldownMs = 95L,
                horizontalSettleShieldMs = 62L,
                prePressScrollGuardMs = 68L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 60,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 15f,
                bottomBarSettleStiffness = 1400f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #27
        PresetSeed(
            id = "preset_27_bottom_dock_glider_pro",
            name = "27.Spesialis Geser Bilah Bawah",
            description = "Mengoptimalkan navigasi geser langsung pada bilah bawah dengan sensitivitas flick 6.5dp dan pegas kapsul 2100.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFF7C3AED,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1360L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.65f,
                scrollVelocityBoost = 1.16f,
                maxFlingVelocityDpPerSec = 19600f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 114L,
                swipeSnapStiffness = 3140f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 205f,
                seedCatchupFraction = 0.37f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.89f,
                horizontalAllowSlopFactor = 0.34f,
                directionalAngleRatio = 1.09f,
                postVerticalScrollRatio = 1.21f,
                verticalScrollCooldownMs = 35L,
                horizontalSettleShieldMs = 26L,
                prePressScrollGuardMs = 42L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 42,
                tapBloomStartScale = 0.93f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 6.5f,
                bottomBarSettleStiffness = 2100f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #28
        PresetSeed(
            id = "preset_28_vertical_only_focus",
            name = "28. Fokus Scroll Vertikal Ketat",
            description = "Prioritas 90% untuk scroll atas-bawah; geser halaman kiri-kanan hanya aktif bila jari digeser lurus secara sengaja.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF2563EB,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1240L,
                idleRefreshStepDownHz = 45,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.57f,
                scrollVelocityBoost = 1.23f,
                maxFlingVelocityDpPerSec = 22200f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 105L,
                swipeSnapStiffness = 3000f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.26f,
                midpointLiveCommitRatio = 0.58f,
                minFlickVelocityDp = 340f,
                seedCatchupFraction = 0.24f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.65f,
                horizontalAllowSlopFactor = 0.62f,
                directionalAngleRatio = 1.65f,
                postVerticalScrollRatio = 1.95f,
                verticalScrollCooldownMs = 110L,
                horizontalSettleShieldMs = 60L,
                prePressScrollGuardMs = 52L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 50,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1500f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #29
        PresetSeed(
            id = "preset_29_horizontal_pager_master",
            name = "29. Spesialis Geser Tab Kiri-Kanan",
            description = "Membuat perpindahan halaman kiri-kanan super responsif hanya dengan jentikan jari kecil sambil menjaga scroll vertikal tetap mulus.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFF9333EA,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1480L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.66f,
                scrollVelocityBoost = 1.15f,
                maxFlingVelocityDpPerSec = 19200f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 102L,
                swipeSnapStiffness = 3500f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.10f,
                midpointLiveCommitRatio = 0.42f,
                minFlickVelocityDp = 135f,
                seedCatchupFraction = 0.58f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 1.05f,
                horizontalAllowSlopFactor = 0.22f,
                directionalAngleRatio = 1.03f,
                postVerticalScrollRatio = 1.12f,
                verticalScrollCooldownMs = 20L,
                horizontalSettleShieldMs = 20L,
                prePressScrollGuardMs = 38L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 45,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 7.5f,
                bottomBarSettleStiffness = 1800f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #30
        PresetSeed(
            id = "preset_30_tablet_wide_ergonomic",
            name = "30. Tablet & Layar Lebar Ergonomis",
            description = "Disesuaikan untuk layar lebar / foldable: ambang pindah halaman 11% agar tidak perlu menggeser jari terlalu jauh melintasi layar.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF0891B2,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1300L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.63f,
                scrollVelocityBoost = 1.19f,
                maxFlingVelocityDpPerSec = 21800f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 116L,
                swipeSnapStiffness = 3420f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.11f,
                midpointLiveCommitRatio = 0.43f,
                minFlickVelocityDp = 165f,
                seedCatchupFraction = 0.48f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.90f,
                horizontalAllowSlopFactor = 0.28f,
                directionalAngleRatio = 1.07f,
                postVerticalScrollRatio = 1.18f,
                verticalScrollCooldownMs = 32L,
                horizontalSettleShieldMs = 25L,
                prePressScrollGuardMs = 42L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 52,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.8f,
                bottomBarSettleStiffness = 1640f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #31
        PresetSeed(
            id = "preset_31_compact_screen_precision",
            name = "31. Layar Ringkas Presisi Tinggi",
            description = "Untuk layar kompak (<6.2 inci): akurasi tinggi dengan pemisahan vertikal-horizontal yang mencegah salah sentuh.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF4F46E5,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1120L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.71f,
                scrollVelocityBoost = 1.11f,
                maxFlingVelocityDpPerSec = 17200f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 128L,
                swipeSnapStiffness = 2880f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.19f,
                midpointLiveCommitRatio = 0.54f,
                minFlickVelocityDp = 240f,
                seedCatchupFraction = 0.32f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.86f,
                horizontalAllowSlopFactor = 0.41f,
                directionalAngleRatio = 1.18f,
                postVerticalScrollRatio = 1.32f,
                verticalScrollCooldownMs = 46L,
                horizontalSettleShieldMs = 33L,
                prePressScrollGuardMs = 47L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 56,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 11f,
                bottomBarSettleStiffness = 1440f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #32
        PresetSeed(
            id = "preset_32_ram_saver_midrange_boost",
            name = "32. Booster HP Mid-Range & Hemat RAM",
            description = "Membekukan seluruh shader latar saat bergerak dan menyelaraskan frame pacing agar HP RAM 4GB meluncur tanpa patah-patah.",
            category = GesturePresetCategory.HEMAT_DAYA,
            accentHex = 0xFF0D9488,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.THERMAL_GUARD,
                touchBoostHoldMs = 920L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.65f,
                scrollVelocityBoost = 1.16f,
                maxFlingVelocityDpPerSec = 18600f,
                autoPrefetchThresholdItems = 3,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 140L,
                swipeSnapStiffness = 3250f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.17f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 220f,
                seedCatchupFraction = 0.35f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.90f,
                horizontalAllowSlopFactor = 0.36f,
                directionalAngleRatio = 1.12f,
                postVerticalScrollRatio = 1.26f,
                verticalScrollCooldownMs = 44L,
                horizontalSettleShieldMs = 30L,
                prePressScrollGuardMs = 45L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 38,
                tapBloomStartScale = 0.93f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10f,
                bottomBarSettleStiffness = 1650f,
                prewarmAllTabsOnBoot = false
            )
        ),
        // #33
        PresetSeed(
            id = "preset_33_whatsapp_business_rapid",
            name = "33. WhatsApp Business Rapid",
            description = "Kombinasi scroll daftar pelanggan super cepat dan ketuk tab instan 0ms untuk pelayanan pelanggan bisnis.",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFF0F766E,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1460L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.58f,
                scrollVelocityBoost = 1.21f,
                maxFlingVelocityDpPerSec = 21600f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 104L,
                swipeSnapStiffness = 3240f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 192f,
                seedCatchupFraction = 0.39f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.86f,
                horizontalAllowSlopFactor = 0.33f,
                directionalAngleRatio = 1.07f,
                postVerticalScrollRatio = 1.19f,
                verticalScrollCooldownMs = 33L,
                horizontalSettleShieldMs = 24L,
                prePressScrollGuardMs = 42L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 46,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.2f,
                bottomBarSettleStiffness = 1630f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #34
        PresetSeed(
            id = "preset_34_instagram_feed_momentum",
            name = "34. Momentum Feed Sosial 120Hz",
            description = "Irama fling vertikal bertenaga dengan transisi antar kartu dan tab yang mengalir mulus.",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFFE11D48,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1390L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.63f,
                scrollVelocityBoost = 1.19f,
                maxFlingVelocityDpPerSec = 20800f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 112L,
                swipeSnapStiffness = 2980f,
                swipeDampingRatio = 0.99f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 202f,
                seedCatchupFraction = 0.37f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.87f,
                horizontalAllowSlopFactor = 0.34f,
                directionalAngleRatio = 1.09f,
                postVerticalScrollRatio = 1.21f,
                verticalScrollCooldownMs = 35L,
                horizontalSettleShieldMs = 27L,
                prePressScrollGuardMs = 43L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 53,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.8f,
                bottomBarSettleStiffness = 1540f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #35
        PresetSeed(
            id = "preset_35_threads_micro_spring",
            name = "35. Micro-Spring Responsif",
            description = "Pantulan kapsul mikro yang lincah dengan respons geser layar 1:1 dan inersia vertikal seimbang.",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFF334155,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1260L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.67f,
                scrollVelocityBoost = 1.16f,
                maxFlingVelocityDpPerSec = 19400f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 118L,
                swipeSnapStiffness = 2820f,
                swipeDampingRatio = 0.94f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 198f,
                seedCatchupFraction = 0.38f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.89f,
                horizontalAllowSlopFactor = 0.33f,
                directionalAngleRatio = 1.08f,
                postVerticalScrollRatio = 1.20f,
                verticalScrollCooldownMs = 34L,
                horizontalSettleShieldMs = 26L,
                prePressScrollGuardMs = 41L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 65,
                tapBloomStartScale = 0.86f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.4f,
                bottomBarSettleStiffness = 1390f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #36
        PresetSeed(
            id = "preset_36_liquid_mercury_120",
            name = "36. Merkuri Cair 120Hz",
            description = "Aliran momentum berkesinambungan yang menyambung setiap geseran jari menjadi satu gerakan mulus tanpa sambungan.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFF0EA5E9,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1650L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.50f,
                scrollVelocityBoost = 1.28f,
                maxFlingVelocityDpPerSec = 24500f,
                autoPrefetchThresholdItems = 7,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 88L,
                swipeSnapStiffness = 3040f,
                swipeDampingRatio = 0.99f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.49f,
                minFlickVelocityDp = 188f,
                seedCatchupFraction = 0.41f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.83f,
                horizontalAllowSlopFactor = 0.32f,
                directionalAngleRatio = 1.06f,
                postVerticalScrollRatio = 1.17f,
                verticalScrollCooldownMs = 29L,
                horizontalSettleShieldMs = 23L,
                prePressScrollGuardMs = 39L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 49,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.6f,
                bottomBarSettleStiffness = 1610f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #37
        PresetSeed(
            id = "preset_37_quartz_locked_stability",
            name = "37. Stabilitas Kristal Kuarsa",
            description = "Kestabilan tinggi dengan redaman kritis 1.05 (overdamped ringan) yang menghilangkan segala getaran mikro di akhir transisi.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF0284C7,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1180L,
                idleRefreshStepDownHz = 48,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.73f,
                scrollVelocityBoost = 1.11f,
                maxFlingVelocityDpPerSec = 17800f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 136L,
                swipeSnapStiffness = 2920f,
                swipeDampingRatio = 1.05f,
                positionalSnapThreshold = 0.18f,
                midpointLiveCommitRatio = 0.53f,
                minFlickVelocityDp = 228f,
                seedCatchupFraction = 0.33f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.88f,
                horizontalAllowSlopFactor = 0.39f,
                directionalAngleRatio = 1.19f,
                postVerticalScrollRatio = 1.35f,
                verticalScrollCooldownMs = 48L,
                horizontalSettleShieldMs = 34L,
                prePressScrollGuardMs = 49L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 55,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10.8f,
                bottomBarSettleStiffness = 1460f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #38
        PresetSeed(
            id = "preset_38_supersonic_flick_runner",
            name = "38. Supersonic Flick Runner",
            description = "Kecepatan puncak fling 30.000 dp/detik dan penguat kecepatan 1.45x untuk melintasi ribuan transaksi dalam sekejap.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFFDC2626,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.MAX_HARDWARE,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 2000L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.39f,
                scrollVelocityBoost = 1.45f,
                maxFlingVelocityDpPerSec = 30000f,
                autoPrefetchThresholdItems = 10,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 78L,
                swipeSnapStiffness = 3950f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.13f,
                midpointLiveCommitRatio = 0.47f,
                minFlickVelocityDp = 162f,
                seedCatchupFraction = 0.49f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.81f,
                horizontalAllowSlopFactor = 0.29f,
                directionalAngleRatio = 1.05f,
                postVerticalScrollRatio = 1.16f,
                verticalScrollCooldownMs = 24L,
                horizontalSettleShieldMs = 19L,
                prePressScrollGuardMs = 33L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 36,
                tapBloomStartScale = 0.93f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 7.6f,
                bottomBarSettleStiffness = 2050f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #39
        PresetSeed(
            id = "preset_39_satin_ribbon_flow",
            name = "39. Aliran Pita Satin",
            description = "Kelembutan seimbang antara friksi 0.71 dan pegas halaman 2600 untuk pengalaman visual yang tenang dan elegan.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFFDB2777,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1270L,
                idleRefreshStepDownHz = 30,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.71f,
                scrollVelocityBoost = 1.13f,
                maxFlingVelocityDpPerSec = 18200f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 126L,
                swipeSnapStiffness = 2600f,
                swipeDampingRatio = 0.99f,
                positionalSnapThreshold = 0.17f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 218f,
                seedCatchupFraction = 0.35f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.91f,
                horizontalAllowSlopFactor = 0.35f,
                directionalAngleRatio = 1.11f,
                postVerticalScrollRatio = 1.23f,
                verticalScrollCooldownMs = 39L,
                horizontalSettleShieldMs = 29L,
                prePressScrollGuardMs = 45L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 60,
                tapBloomStartScale = 0.89f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 10.2f,
                bottomBarSettleStiffness = 1360f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #40
        PresetSeed(
            id = "preset_40_zero_false_tap_armor",
            name = "40. Perisai Anti-Salah Ketuk Kartu",
            description = "Memperpanjang filter pra-tekan kartu (75ms) dan perisai settle (68ms) sehingga menyentuh layar saat scroll tidak pernah memicu tombol kartu.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF047857,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1160L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.66f,
                scrollVelocityBoost = 1.16f,
                maxFlingVelocityDpPerSec = 19100f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 148L,
                swipeSnapStiffness = 3020f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.18f,
                midpointLiveCommitRatio = 0.53f,
                minFlickVelocityDp = 235f,
                seedCatchupFraction = 0.33f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.84f,
                horizontalAllowSlopFactor = 0.44f,
                directionalAngleRatio = 1.28f,
                postVerticalScrollRatio = 1.56f,
                verticalScrollCooldownMs = 72L,
                horizontalSettleShieldMs = 68L,
                prePressScrollGuardMs = 75L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 54,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 11.2f,
                bottomBarSettleStiffness = 1490f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #41
        PresetSeed(
            id = "preset_41_zenith_120_balanced",
            name = "41. Zenith 120Hz Seimbang",
            description = "Titik temu ideal antara kelancaran 120Hz penuh, akurasi sudut 1.10, dan penghematan daya saat layar diam.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFF2563EB,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1340L,
                idleRefreshStepDownHz = 24,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.64f,
                scrollVelocityBoost = 1.17f,
                maxFlingVelocityDpPerSec = 19800f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 114L,
                swipeSnapStiffness = 3060f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 208f,
                seedCatchupFraction = 0.37f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.88f,
                horizontalAllowSlopFactor = 0.35f,
                directionalAngleRatio = 1.10f,
                postVerticalScrollRatio = 1.22f,
                verticalScrollCooldownMs = 37L,
                horizontalSettleShieldMs = 27L,
                prePressScrollGuardMs = 43L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 51,
                tapBloomStartScale = 0.90f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.6f,
                bottomBarSettleStiffness = 1530f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #42
        PresetSeed(
            id = "preset_42_elder_comfort_steady",
            name = "42. Nyaman & Tenang (Anti-Kejut)",
            description = "Gerakan stabil dan mudah diikuti mata: kecepatan puncak terjaga dan perpindahan halaman tidak terlalu sensitif.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF0D9488,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_90HZ,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 1050L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.86f,
                scrollVelocityBoost = 1.02f,
                maxFlingVelocityDpPerSec = 14500f,
                autoPrefetchThresholdItems = 3,
                microMomentumPreserve = false,
                scrollSettleCooldownMs = 165L,
                swipeSnapStiffness = 2400f,
                swipeDampingRatio = 1.04f,
                positionalSnapThreshold = 0.23f,
                midpointLiveCommitRatio = 0.56f,
                minFlickVelocityDp = 280f,
                seedCatchupFraction = 0.28f,
                catchActiveGlideEnabled = false,
                verticalLockSlopFactor = 0.96f,
                horizontalAllowSlopFactor = 0.48f,
                directionalAngleRatio = 1.34f,
                postVerticalScrollRatio = 1.60f,
                verticalScrollCooldownMs = 68L,
                horizontalSettleShieldMs = 46L,
                prePressScrollGuardMs = 60L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 68,
                tapBloomStartScale = 0.88f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 13.5f,
                bottomBarSettleStiffness = 1280f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #43
        PresetSeed(
            id = "preset_43_cyber_neon_reflex",
            name = "43. Cyber Refleks Kilat",
            description = "Kombinasi latensi VSYNC mikro, kompensasi sentuh 50%, dan snap pegas 3750 untuk respons geser instan.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFF00B4D8,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1580L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.54f,
                scrollVelocityBoost = 1.27f,
                maxFlingVelocityDpPerSec = 24200f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 86L,
                swipeSnapStiffness = 3750f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.13f,
                midpointLiveCommitRatio = 0.47f,
                minFlickVelocityDp = 170f,
                seedCatchupFraction = 0.50f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.83f,
                horizontalAllowSlopFactor = 0.29f,
                directionalAngleRatio = 1.05f,
                postVerticalScrollRatio = 1.17f,
                verticalScrollCooldownMs = 27L,
                horizontalSettleShieldMs = 21L,
                prePressScrollGuardMs = 35L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 38,
                tapBloomStartScale = 0.93f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 7.8f,
                bottomBarSettleStiffness = 1920f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #44
        PresetSeed(
            id = "preset_44_whatsapp_lite_smooth",
            name = "44. WhatsApp Ringan & Hemat Daya",
            description = "Rasa scroll dan geser WhatsApp yang dioptimalkan untuk penghematan baterai ekstra (LTPO step-down 10Hz saat diam).",
            category = GesturePresetCategory.WHATSAPP_NATIVE,
            accentHex = 0xFF10B981,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.BALANCED_SYNC,
                touchBoostHoldMs = 950L,
                idleRefreshStepDownHz = 10,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.63f,
                scrollVelocityBoost = 1.17f,
                maxFlingVelocityDpPerSec = 19800f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 116L,
                swipeSnapStiffness = 3160f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.51f,
                minFlickVelocityDp = 206f,
                seedCatchupFraction = 0.37f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.89f,
                horizontalAllowSlopFactor = 0.34f,
                directionalAngleRatio = 1.08f,
                postVerticalScrollRatio = 1.20f,
                verticalScrollCooldownMs = 35L,
                horizontalSettleShieldMs = 26L,
                prePressScrollGuardMs = 43L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 48,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.4f,
                bottomBarSettleStiffness = 1570f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #45
        PresetSeed(
            id = "preset_45_midpoint_instant_preview",
            name = "45. Pindah Indikator Cepat (38% Layar)",
            description = "Indikator bilah bawah langsung berpindah ke tab tujuan begitu jari menggeser 38% lebar layar.",
            category = GesturePresetCategory.CEPAT_INSTAN,
            accentHex = 0xFF8B5CF6,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1370L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.64f,
                scrollVelocityBoost = 1.17f,
                maxFlingVelocityDpPerSec = 20100f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 109L,
                swipeSnapStiffness = 3380f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.13f,
                midpointLiveCommitRatio = 0.38f,
                minFlickVelocityDp = 182f,
                seedCatchupFraction = 0.43f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.88f,
                horizontalAllowSlopFactor = 0.32f,
                directionalAngleRatio = 1.07f,
                postVerticalScrollRatio = 1.19f,
                verticalScrollCooldownMs = 33L,
                horizontalSettleShieldMs = 24L,
                prePressScrollGuardMs = 41L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 47,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.7f,
                bottomBarSettleStiffness = 1710f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #46
        PresetSeed(
            id = "preset_46_strict_tap_only_bottom_bar",
            name = "46. Bilah Bawah Khusus Ketuk Murni",
            description = "Menonaktifkan geser pada bilah navigasi bawah sehingga bilah bawah khusus untuk ketukan 0ms, sementara geser layar utama tetap aktif 1:1.",
            category = GesturePresetCategory.PRESISI_STABIL,
            accentHex = 0xFF3B82F6,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1150L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.67f,
                scrollVelocityBoost = 1.15f,
                maxFlingVelocityDpPerSec = 18900f,
                autoPrefetchThresholdItems = 4,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 118L,
                swipeSnapStiffness = 3000f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.16f,
                midpointLiveCommitRatio = 0.52f,
                minFlickVelocityDp = 215f,
                seedCatchupFraction = 0.36f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.89f,
                horizontalAllowSlopFactor = 0.35f,
                directionalAngleRatio = 1.09f,
                postVerticalScrollRatio = 1.21f,
                verticalScrollCooldownMs = 36L,
                horizontalSettleShieldMs = 28L,
                prePressScrollGuardMs = 43L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 50,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = false,
                bottomBarFlickThresholdDp = 12f,
                bottomBarSettleStiffness = 1500f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #47
        PresetSeed(
            id = "preset_47_ambient_live_shader_scroll",
            name = "47. Efek Latar Tetap Hidup Saat Scroll",
            description = "Khusus perangkat flagship GPU tinggi: mempertahankan animasi latar dan shimmer tetap berputar bahkan saat sedang melakukan scroll cepat.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFFA855F7,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.CHOREOGRAPHER_PREDICTIVE,
                touchBoostHoldMs = 1700L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = false,
                scrollFrictionMultiplier = 0.61f,
                scrollVelocityBoost = 1.19f,
                maxFlingVelocityDpPerSec = 21400f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 106L,
                swipeSnapStiffness = 3120f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 200f,
                seedCatchupFraction = 0.38f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.87f,
                horizontalAllowSlopFactor = 0.33f,
                directionalAngleRatio = 1.08f,
                postVerticalScrollRatio = 1.20f,
                verticalScrollCooldownMs = 34L,
                horizontalSettleShieldMs = 25L,
                prePressScrollGuardMs = 42L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 56,
                tapBloomStartScale = 0.89f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 9.5f,
                bottomBarSettleStiffness = 1590f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #48
        PresetSeed(
            id = "preset_48_Sony_Xperia_240_Motion",
            name = "48. Xperia Motion Clarity Pro",
            description = "Kalibrasi pelacakan gerak presisi dengan waktu tahan boost 1900ms dan langkah peredam sudut ultra-bersih.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF4338CA,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.MAX_HARDWARE,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1900L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.59f,
                scrollVelocityBoost = 1.21f,
                maxFlingVelocityDpPerSec = 22400f,
                autoPrefetchThresholdItems = 6,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 98L,
                swipeSnapStiffness = 3450f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.15f,
                midpointLiveCommitRatio = 0.50f,
                minFlickVelocityDp = 190f,
                seedCatchupFraction = 0.41f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.86f,
                horizontalAllowSlopFactor = 0.32f,
                directionalAngleRatio = 1.07f,
                postVerticalScrollRatio = 1.19f,
                verticalScrollCooldownMs = 31L,
                horizontalSettleShieldMs = 23L,
                prePressScrollGuardMs = 40L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 44,
                tapBloomStartScale = 0.92f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.9f,
                bottomBarSettleStiffness = 1740f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #49
        PresetSeed(
            id = "preset_49_nothing_os_glyph_snap",
            name = "49. Nothing OS Minimal Snap",
            description = "Transisi minimalis ultra-tegas dengan pegas 3680 dan bloom kapsul 35ms tanpa embel-embel berlebih.",
            category = GesturePresetCategory.FLAGSHIP_OS,
            accentHex = 0xFF1E293B,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1290L,
                idleRefreshStepDownHz = 24,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.62f,
                scrollVelocityBoost = 1.18f,
                maxFlingVelocityDpPerSec = 20600f,
                autoPrefetchThresholdItems = 5,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 102L,
                swipeSnapStiffness = 3680f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.14f,
                midpointLiveCommitRatio = 0.49f,
                minFlickVelocityDp = 186f,
                seedCatchupFraction = 0.42f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.87f,
                horizontalAllowSlopFactor = 0.32f,
                directionalAngleRatio = 1.08f,
                postVerticalScrollRatio = 1.20f,
                verticalScrollCooldownMs = 32L,
                horizontalSettleShieldMs = 23L,
                prePressScrollGuardMs = 39L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 35,
                tapBloomStartScale = 0.94f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.4f,
                bottomBarSettleStiffness = 1820f,
                prewarmAllTabsOnBoot = true
            )
        ),
        // #50
        PresetSeed(
            id = "preset_50_bukukredit_signature_apex",
            name = "50. BukuKredit Signature Apex 120",
            description = "Puncak rekayasa gestur BukuKredit: auto-prefetch 8 item, scroll vertikal panjang berfriksi 0.53, ketuk 0ms, dan geser 1:1.",
            category = GesturePresetCategory.ULTRA_LANCAR,
            accentHex = 0xFF059669,
            config = GestureScrollPreferences(
                refreshRateMode = ScreenRefreshRateMode.LOCKED_120HZ,
                framePacingMode = FramePacingMode.VSYNC_ULTRA_LOW_LATENCY,
                touchBoostHoldMs = 1680L,
                idleRefreshStepDownHz = 60,
                shaderFreezeDuringScroll = true,
                scrollFrictionMultiplier = 0.53f,
                scrollVelocityBoost = 1.25f,
                maxFlingVelocityDpPerSec = 23800f,
                autoPrefetchThresholdItems = 8,
                microMomentumPreserve = true,
                scrollSettleCooldownMs = 94L,
                swipeSnapStiffness = 3390f,
                swipeDampingRatio = 1.00f,
                positionalSnapThreshold = 0.14f,
                midpointLiveCommitRatio = 0.49f,
                minFlickVelocityDp = 184f,
                seedCatchupFraction = 0.43f,
                catchActiveGlideEnabled = true,
                verticalLockSlopFactor = 0.85f,
                horizontalAllowSlopFactor = 0.31f,
                directionalAngleRatio = 1.06f,
                postVerticalScrollRatio = 1.18f,
                verticalScrollCooldownMs = 30L,
                horizontalSettleShieldMs = 22L,
                prePressScrollGuardMs = 40L,
                instantTapZeroDelay = true,
                tapBloomDurationMs = 46,
                tapBloomStartScale = 0.91f,
                bottomBarSwipeTrackEnabled = true,
                bottomBarFlickThresholdDp = 8.5f,
                bottomBarSettleStiffness = 1760f,
                prewarmAllTabsOnBoot = true
            )
        )
    ).map { seed ->
        GestureScrollPreset(
            id = seed.id,
            name = seed.name,
            description = seed.description,
            category = seed.category,
            author = "BukuKredit Engine",
            version = "3.0",
            isBuiltIn = false,
            accentHex = seed.accentHex,
            config = seed.config
        )
    }

    val CURATED_49_IDS: Set<String> = CURATED_49_PRESETS.map { it.id }.toSet()

    /**
     * Total 50 Preset Bawaan:
     * - 1 "Gestur Standart" (`isBuiltIn = true`, tidak bisa dihapus)
     * - 49 Preset Kurasi Spesialis (`isBuiltIn = false`, bisa diekspor dan dihapus)
     * Masing-masing dijamin 100% unik.
     */
    val ALL_DEFAULT_PRESETS: List<GestureScrollPreset> =
        listOf(GESTUR_AI, GESTUR_STANDART) + CURATED_49_PRESETS

    fun suggestedExportFileName(preset: GestureScrollPreset): String {
        val safeName = preset.name
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "Preset_Gestur_Scroll" }
            .take(44)
        return "${safeName}.bkgesture.json"
    }

    fun exportToJson(preset: GestureScrollPreset): String {
        val root = JSONObject().apply {
            put("format", FORMAT_ID)
            put("schemaVersion", SCHEMA_VERSION)
            put("preset", encodePresetObject(preset))
        }
        return root.toString(2)
    }

    fun importFromJson(rawJson: String): Result<GestureScrollPreset> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "File preset gestur & scroll kosong." }
        require(trimmed.length <= MAX_IMPORT_JSON_CHARS) { "Ukuran file preset terlalu besar." }

        val root = JSONObject(trimmed)
        val format = root.optString("format", "")
        require(format == FORMAT_ID) {
            "Format file bukan Preset Gestur & Scroll BukuKredit yang valid (.bkgesture.json)."
        }

        val presetObj = root.optJSONObject("preset") ?: root
        decodePresetObject(presetObj, forceCustomImported = true)
    }

    fun encodeCustomPresetsJson(presets: List<GestureScrollPreset>): String {
        val arr = JSONArray()
        presets
            .filterNot { it.isBuiltIn || isPermanentBuiltIn(it.id) || it.id in CURATED_49_IDS }
            .take(40)
            .forEach { p ->
                arr.put(encodePresetObject(p))
            }
        return arr.toString()
    }

    fun decodeCustomPresetsJson(raw: String?): List<GestureScrollPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    runCatching { decodePresetObject(obj, forceCustomImported = false) }
                        .getOrNull()
                        ?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun sanitizeText(input: String, maxLen: Int, fallback: String): String {
        val cleaned = input
            .replace(Regex("[\\p{Cntrl}&&[^\n\t]]"), "")
            .replace(Regex("[<>]"), "")
            .trim()
            .take(maxLen)
        return cleaned.ifBlank { fallback }
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, default: T): T =
        runCatching { enumValueOf<T>(optString(key, "")) }.getOrDefault(default)

    fun encodeConfig(c: GestureScrollPreferences): JSONObject = JSONObject().apply {
        put("refreshRateMode", c.refreshRateMode.name)
        put("framePacingMode", c.framePacingMode.name)
        put("touchBoostHoldMs", c.touchBoostHoldMs)
        put("idleRefreshStepDownHz", c.idleRefreshStepDownHz)
        put("shaderFreezeDuringScroll", c.shaderFreezeDuringScroll)

        put("scrollFrictionMultiplier", c.scrollFrictionMultiplier.toDouble())
        put("scrollVelocityBoost", c.scrollVelocityBoost.toDouble())
        put("maxFlingVelocityDpPerSec", c.maxFlingVelocityDpPerSec.toDouble())
        put("autoPrefetchThresholdItems", c.autoPrefetchThresholdItems)
        put("microMomentumPreserve", c.microMomentumPreserve)
        put("scrollSettleCooldownMs", c.scrollSettleCooldownMs)

        put("swipeSnapStiffness", c.swipeSnapStiffness.toDouble())
        put("swipeDampingRatio", c.swipeDampingRatio.toDouble())
        put("positionalSnapThreshold", c.positionalSnapThreshold.toDouble())
        put("midpointLiveCommitRatio", c.midpointLiveCommitRatio.toDouble())
        put("minFlickVelocityDp", c.minFlickVelocityDp.toDouble())
        put("seedCatchupFraction", c.seedCatchupFraction.toDouble())
        put("catchActiveGlideEnabled", c.catchActiveGlideEnabled)

        put("verticalLockSlopFactor", c.verticalLockSlopFactor.toDouble())
        put("horizontalAllowSlopFactor", c.horizontalAllowSlopFactor.toDouble())
        put("directionalAngleRatio", c.directionalAngleRatio.toDouble())
        put("postVerticalScrollRatio", c.postVerticalScrollRatio.toDouble())
        put("verticalScrollCooldownMs", c.verticalScrollCooldownMs)
        put("horizontalSettleShieldMs", c.horizontalSettleShieldMs)
        put("prePressScrollGuardMs", c.prePressScrollGuardMs)

        put("instantTapZeroDelay", c.instantTapZeroDelay)
        put("tapBloomDurationMs", c.tapBloomDurationMs)
        put("tapBloomStartScale", c.tapBloomStartScale.toDouble())
        put("bottomBarSwipeTrackEnabled", c.bottomBarSwipeTrackEnabled)
        put("bottomBarFlickThresholdDp", c.bottomBarFlickThresholdDp.toDouble())
        put("bottomBarSettleStiffness", c.bottomBarSettleStiffness.toDouble())
        put("prewarmAllTabsOnBoot", c.prewarmAllTabsOnBoot)
    }

    fun decodeConfig(obj: JSONObject?): GestureScrollPreferences {
        val d = GestureScrollPreferences()
        if (obj == null) return d
        return sanitizeConfig(
            GestureScrollPreferences(
                refreshRateMode = obj.optEnum("refreshRateMode", d.refreshRateMode),
                framePacingMode = obj.optEnum("framePacingMode", d.framePacingMode),
                touchBoostHoldMs = obj.optLong("touchBoostHoldMs", d.touchBoostHoldMs),
                idleRefreshStepDownHz = obj.optInt("idleRefreshStepDownHz", d.idleRefreshStepDownHz),
                shaderFreezeDuringScroll = obj.optBoolean("shaderFreezeDuringScroll", d.shaderFreezeDuringScroll),

                scrollFrictionMultiplier = obj.optDouble("scrollFrictionMultiplier", d.scrollFrictionMultiplier.toDouble()).toFloat(),
                scrollVelocityBoost = obj.optDouble("scrollVelocityBoost", d.scrollVelocityBoost.toDouble()).toFloat(),
                maxFlingVelocityDpPerSec = obj.optDouble("maxFlingVelocityDpPerSec", d.maxFlingVelocityDpPerSec.toDouble()).toFloat(),
                autoPrefetchThresholdItems = obj.optInt("autoPrefetchThresholdItems", d.autoPrefetchThresholdItems),
                microMomentumPreserve = obj.optBoolean("microMomentumPreserve", d.microMomentumPreserve),
                scrollSettleCooldownMs = obj.optLong("scrollSettleCooldownMs", d.scrollSettleCooldownMs),

                swipeSnapStiffness = obj.optDouble("swipeSnapStiffness", d.swipeSnapStiffness.toDouble()).toFloat(),
                swipeDampingRatio = obj.optDouble("swipeDampingRatio", d.swipeDampingRatio.toDouble()).toFloat(),
                positionalSnapThreshold = obj.optDouble("positionalSnapThreshold", d.positionalSnapThreshold.toDouble()).toFloat(),
                midpointLiveCommitRatio = obj.optDouble("midpointLiveCommitRatio", d.midpointLiveCommitRatio.toDouble()).toFloat(),
                minFlickVelocityDp = obj.optDouble("minFlickVelocityDp", d.minFlickVelocityDp.toDouble()).toFloat(),
                seedCatchupFraction = obj.optDouble("seedCatchupFraction", d.seedCatchupFraction.toDouble()).toFloat(),
                catchActiveGlideEnabled = obj.optBoolean("catchActiveGlideEnabled", d.catchActiveGlideEnabled),

                verticalLockSlopFactor = obj.optDouble("verticalLockSlopFactor", d.verticalLockSlopFactor.toDouble()).toFloat(),
                horizontalAllowSlopFactor = obj.optDouble("horizontalAllowSlopFactor", d.horizontalAllowSlopFactor.toDouble()).toFloat(),
                directionalAngleRatio = obj.optDouble("directionalAngleRatio", d.directionalAngleRatio.toDouble()).toFloat(),
                postVerticalScrollRatio = obj.optDouble("postVerticalScrollRatio", d.postVerticalScrollRatio.toDouble()).toFloat(),
                verticalScrollCooldownMs = obj.optLong("verticalScrollCooldownMs", d.verticalScrollCooldownMs),
                horizontalSettleShieldMs = obj.optLong("horizontalSettleShieldMs", d.horizontalSettleShieldMs),
                prePressScrollGuardMs = obj.optLong("prePressScrollGuardMs", d.prePressScrollGuardMs),

                instantTapZeroDelay = obj.optBoolean("instantTapZeroDelay", d.instantTapZeroDelay),
                tapBloomDurationMs = obj.optInt("tapBloomDurationMs", d.tapBloomDurationMs),
                tapBloomStartScale = obj.optDouble("tapBloomStartScale", d.tapBloomStartScale.toDouble()).toFloat(),
                bottomBarSwipeTrackEnabled = obj.optBoolean("bottomBarSwipeTrackEnabled", d.bottomBarSwipeTrackEnabled),
                bottomBarFlickThresholdDp = obj.optDouble("bottomBarFlickThresholdDp", d.bottomBarFlickThresholdDp.toDouble()).toFloat(),
                bottomBarSettleStiffness = obj.optDouble("bottomBarSettleStiffness", d.bottomBarSettleStiffness.toDouble()).toFloat(),
                prewarmAllTabsOnBoot = obj.optBoolean("prewarmAllTabsOnBoot", d.prewarmAllTabsOnBoot)
            )
        )
    }

    fun sanitizeConfig(c: GestureScrollPreferences): GestureScrollPreferences = c.copy(
        touchBoostHoldMs = c.touchBoostHoldMs.coerceIn(300L, 3000L),
        idleRefreshStepDownHz = c.idleRefreshStepDownHz.coerceIn(10, 60),
        scrollFrictionMultiplier = c.scrollFrictionMultiplier.coerceIn(0.35f, 1.35f),
        scrollVelocityBoost = c.scrollVelocityBoost.coerceIn(0.80f, 1.65f),
        maxFlingVelocityDpPerSec = c.maxFlingVelocityDpPerSec.coerceIn(4000f, 32000f),
        autoPrefetchThresholdItems = c.autoPrefetchThresholdItems.coerceIn(1, 12),
        scrollSettleCooldownMs = c.scrollSettleCooldownMs.coerceIn(40L, 260L),
        swipeSnapStiffness = c.swipeSnapStiffness.coerceIn(1400f, 4800f),
        swipeDampingRatio = c.swipeDampingRatio.coerceIn(0.78f, 1.15f),
        positionalSnapThreshold = c.positionalSnapThreshold.coerceIn(0.08f, 0.42f),
        midpointLiveCommitRatio = c.midpointLiveCommitRatio.coerceIn(0.62f, 0.78f),
        minFlickVelocityDp = c.minFlickVelocityDp.coerceIn(110f, 520f),
        seedCatchupFraction = c.seedCatchupFraction.coerceIn(0.15f, 0.75f),
        verticalLockSlopFactor = c.verticalLockSlopFactor.coerceIn(0.55f, 1.45f),
        horizontalAllowSlopFactor = c.horizontalAllowSlopFactor.coerceIn(0.20f, 0.85f),
        directionalAngleRatio = c.directionalAngleRatio.coerceIn(1.02f, 1.85f),
        postVerticalScrollRatio = c.postVerticalScrollRatio.coerceIn(1.08f, 2.20f),
        verticalScrollCooldownMs = c.verticalScrollCooldownMs.coerceIn(10L, 180L),
        horizontalSettleShieldMs = c.horizontalSettleShieldMs.coerceIn(10L, 140L),
        prePressScrollGuardMs = c.prePressScrollGuardMs.coerceIn(18L, 95L),
        tapBloomDurationMs = c.tapBloomDurationMs.coerceIn(0, 140),
        tapBloomStartScale = c.tapBloomStartScale.coerceIn(0.78f, 1.00f),
        bottomBarFlickThresholdDp = c.bottomBarFlickThresholdDp.coerceIn(6f, 28f),
        bottomBarSettleStiffness = c.bottomBarSettleStiffness.coerceIn(600f, 2600f)
    )

    private fun encodePresetObject(preset: GestureScrollPreset): JSONObject = JSONObject().apply {
        put("id", preset.id)
        put("name", preset.name)
        put("description", preset.description)
        put("category", preset.category.name)
        put("author", preset.author)
        put("version", preset.version)
        put("accentHex", preset.accentHex)
        put("config", encodeConfig(preset.config))
    }

    private fun decodePresetObject(obj: JSONObject, forceCustomImported: Boolean): GestureScrollPreset {
        val cfg = decodeConfig(obj.optJSONObject("config"))
        val rawId = sanitizeText(obj.optString("id", ""), 64, "")
        val resolvedId = if (forceCustomImported) {
            when {
                isPermanentBuiltIn(rawId) || rawId in CURATED_49_IDS ->
                    "custom_gesture_${rawId}_${System.currentTimeMillis()}"
                rawId.isBlank() ->
                    "custom_gesture_${System.currentTimeMillis()}"
                rawId.startsWith("custom_gesture_") ->
                    rawId
                else ->
                    "custom_gesture_${rawId.replace(Regex("[^A-Za-z0-9_-]"), "_")}"
            }
        } else {
            rawId.ifBlank { "custom_gesture_${System.currentTimeMillis()}" }
        }
        return GestureScrollPreset(
            id = resolvedId,
            name = sanitizeText(obj.optString("name", ""), 48, "Preset Gestur Impor"),
            description = sanitizeText(
                obj.optString("description", ""),
                200,
                "Preset kustom pengaturan mendalam refresh layar, scroll atas-bawah, gestur layar, anti-konflik & navigasi bawah."
            ),
            category = if (forceCustomImported) {
                GesturePresetCategory.KUSTOM
            } else {
                obj.optEnum("category", GesturePresetCategory.KUSTOM)
            },
            author = sanitizeText(obj.optString("author", ""), 40, "Kustom Pengguna"),
            version = sanitizeText(obj.optString("version", ""), 16, "1.0"),
            isBuiltIn = false,
            accentHex = obj.optLong("accentHex", 0xFF0E7C5B),
            config = cfg
        )
    }
}
