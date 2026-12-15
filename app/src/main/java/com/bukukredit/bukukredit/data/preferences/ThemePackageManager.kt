package com.bukukredit.bukukredit.data.preferences

import androidx.compose.runtime.Immutable
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.SoundClip
import com.bukukredit.bukukredit.service.SoundPackPreset
import org.json.JSONArray
import org.json.JSONObject

/**
 * Self-contained one-click Theme Package bundling ALL 8 app customization domains:
 * 1. Warna dalam (themeMode, colorPalette, surfaceTint, contrast, font, cardStyle)
 * 2. Blur & kaca (blurPreset, glassMaterial, blurRadius, glassAlpha, popupGlassTheme)
 * 3. Navigasi bawah (navBarStyle, navIndicatorStyle, navSlideEffect, navBarElevation)
 * 4. Bingkai & tekan (frameStyle, frameColorPreset, frameWidth, frameGlow, framePressEffect)
 * 5. Tema Batas atas (topBoundaryShape, edgeStyle, handleStyle, effect, depth, thickness, glow)
 * 6. Icon pack (iconPack, buttonIconPack, buttonIconBadgeStyle)
 * 7. Animasi (animationPreset, animationSpeed, smoothness, ambientMotion, shimmer, bounce, haptic)
 * 8. Efek suara (AppSoundPreferences)
 */
@Immutable
data class ThemePackage(
    val id: String,
    val name: String,
    val description: String,
    val author: String = "BukuKredit",
    val version: String = "1.0",
    val isBuiltIn: Boolean = false,
    val previewPrimaryHex: Long = 0xFF0E7C5B,
    val previewSurfaceHex: Long = 0xFFF7FBF9,
    val previewIsDark: Boolean = false,
    val appearance: AppAppearancePreferences = AppAppearancePreferences(),
    val sound: AppSoundPreferences = AppSoundPreferences()
)

@Immutable
data class ThemePackageLibraryState(
    val packages: List<ThemePackage> = ThemePackageManager.BUILT_IN_PACKAGES,
    val activePackageId: String = ThemePackageManager.ID_TEMA_AI,
    val removedBuiltInIds: Set<String> = emptySet()
) {
    val activePackage: ThemePackage?
        get() = packages.firstOrNull { it.id == activePackageId }

    val hasRemovedBuiltIns: Boolean
        get() = removedBuiltInIds.any { it in ThemePackageManager.BUILT_IN_IDS }

    val removablePackageCount: Int
        get() = packages.count { !it.isBuiltIn && !ThemePackageManager.isPermanentBuiltIn(it.id) }
}

object ThemePackageManager {
    const val FORMAT_ID = "bukukredit_theme_package"
    const val SCHEMA_VERSION = 2
    private const val MAX_IMPORT_JSON_CHARS = 256_000

    const val ID_TEMA_AI = "builtin_tema_ai"
    const val ID_TEMA_TERANG = "builtin_tema_terang"
    const val ID_TEMA_GELAP = "builtin_tema_gelap"

    fun isPermanentBuiltIn(packageId: String): Boolean = packageId in BUILT_IN_IDS

    /**
     * Preset Tema Spesial Permanen & Default: "Tema AI" — TIDAK BISA DIHAPUS.
     * Mengubah & mengkalibrasi seluruh parameter visual, animasi, GPU blur, dok, dan respons sentuhan
     * secara otomatis ke performa tertinggi, paling lancar, halus & mulus sesuai kemampuan maksimal hardware,
     * serta tersinkronisasi penuh dengan preset spesial "Gestur AI".
     */
    val TEMA_AI: ThemePackage = ThemePackage(
        id = ID_TEMA_AI,
        name = "Tema AI",
        description = "Preset Tema Default & Spesial AI Adaptif Hardware: mengubah pengaturan visual, animasi 120Hz, dan GPU secara otomatis ke performa tertinggi, paling lancar, halus & mulus yang pernah ada sesuai kemampuan maksimal hardware HP Anda. Tersinergi penuh dengan Gestur AI. Permanen (tidak bisa dihapus).",
        author = "BukuKredit AI Hardware Engine",
        version = "4.0-AI-MAX",
        isBuiltIn = true,
        previewPrimaryHex = 0xFF0E7C5B,
        previewSurfaceHex = 0xFFF4F9F7,
        previewIsDark = false,
        appearance = AppAppearancePreferences(
            themeMode = AppThemeMode.SYSTEM,
            colorPalette = AppColorPalette.EMERALD,
            surfaceTintStrength = 0.14f,
            contrastBoost = 0.28f,
            modeAccentTintEnabled = true,
            fontChoice = AppFontChoice.INTER,
            iconPack = AppIconPack.MODERN_ROUNDED,
            buttonIconPack = ButtonIconPack.FOLLOW_APP,
            buttonIconBadgeStyle = ButtonIconBadgeStyle.PLAIN,
            cardStyle = CardStylePreset.OUTLINED,
            navBarStyle = NavBarStylePreset.FLOATING_PILL,
            navDockSymmetrical = true,
            navDockCurved = true,
            navIndicatorStyle = NavIndicatorStylePreset.PILL_CAPSULE,
            navSlideEffect = NavBarSlideEffectPreset.SILK_CAPSULE,
            navBarElevationDp = 5f,
            backdropStyle = BackdropStylePreset.SYSTEM_CLEAN,
            floatingLayerStyle = FloatingLayerStylePreset.CLEAN_FLOAT,
            floatingSurfaceShape = FloatingSurfaceShapePreset.STANDARD_ROUNDED,
            floatingElevationDp = 3f,
            floatingLayerOpacity = 0.86f,
            followSystemAutoTheme = true,
            frameStyle = FrameStylePreset.THIN_SOLID,
            frameColorPreset = FrameColorPreset.AUTO_THEME,
            frameWidthDp = 1.05f,
            frameGlowStrength = 0f,
            framePressEffect = FramePressEffectPreset.CIRCLE_PULSE,
            animationPreset = AnimationPreset.FAST,
            animationSpeed = 1.58f,
            smoothnessPreset = AnimationSmoothnessPreset.ULTRA_SILK,
            highFrameRateEnabled = true,
            ambientMotion = AmbientMotionStyle.OFF,
            staggeredListAnimation = false,
            animatedNumberCounter = true,
            heroShimmerEnabled = false,
            pressBounceEnabled = true,
            navIconBounceEnabled = true,
            blurPreset = BlurStylePreset.OFF,
            glassMaterialStyle = GlassMaterialStyle.STANDARD,
            blurRadiusDp = 0f,
            glassSurfaceAlpha = 0.96f,
            glassBorderAlpha = 0.16f,
            blurCardsEnabled = false,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true,
            popupGlassTheme = PopupGlassThemePreset.AUTO_MONET,
            topBoundaryShape = TopBoundaryShapePreset.MINIMAL_FLAT,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.MONET_SILK,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.HIDDEN,
            topBoundaryEffect = TopBoundaryEffectPreset.TAB_REACTIVE,
            topBoundaryCurveDepthDp = 11f,
            topBoundaryThicknessDp = 1.4f,
            topBoundaryGlowStrength = 0.22f,
            hapticFeedbackEnabled = false
        ),
        sound = AppSoundPreferences(
            enabled = true,
            volume = 0.72f,
            soundPack = SoundPackPreset.SOFT_POP,
            separateModeTone = true,
            navEnabled = true,
            navClip = SoundClip.TAP_SOFT,
            modeSwitchEnabled = true,
            modeSwitchClip = SoundClip.SWITCH_SWOOSH,
            paymentEnabled = true,
            paymentClip = SoundClip.CASH_CHA_CHING,
            lunasEnabled = true,
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveEnabled = true,
            saveClip = SoundClip.SUCCESS_CHIME,
            calculatorEnabled = true,
            calculatorClip = SoundClip.CALCULATOR_KEY,
            notificationEnabled = true,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningEnabled = true,
            warningClip = SoundClip.WARNING_BEEP
        )
    )

    /**
     * Menghitung konfigurasi tampilan & grafis GPU paling optimal untuk "Tema AI" berdasarkan
     * kemampuan hardware nyata (Hz layar, Core CPU, RAM, suhu/jank) dan status sinergi dengan "Gestur AI".
     */
    fun computeHardwareMaxAiAppearance(
        telemetry: HardwareGestureTelemetry,
        isGestureAiActive: Boolean = true,
        basePreferences: AppAppearancePreferences? = null
    ): AppAppearancePreferences {
        val hz = telemetry.maxSupportedRefreshHz
        val cores = telemetry.cpuCores
        val ramMb = telemetry.totalRamMb
        val cool = telemetry.thermalCool
        val lowJank = telemetry.jankPercent <= 4

        val highTierGpu = ramMb >= 5500 && cores >= 6 && hz >= 90 && cool
        val flagshipGpu = ramMb >= 7500 && cores >= 8 && hz >= 115 && cool && lowJank

        // Kecepatan animasi selaras presisi dengan puncak Hz panel layar & ritme VSYNC Gestur AI
        val syncedAnimationSpeed = when {
            hz >= 135 && cool -> if (isGestureAiActive) 1.68f else 1.60f
            hz >= 115 -> if (isGestureAiActive) 1.58f else 1.52f
            hz >= 85 -> if (isGestureAiActive) 1.48f else 1.42f
            else -> if (isGestureAiActive) 1.40f else 1.35f
        }

        // Optimasi GPU zero-stall: blur kartu & ambient shader selalu MATI agar 100% bandwidth GPU
        // dipakai untuk frame scroll 120Hz & geser tab 1:1 tanpa drop frame.
        val allowBackdropDepth = highTierGpu
        val allowNavBlur = ramMb >= 3800 && hz >= 90 && cool
        val allowStaggered = flagshipGpu && !isGestureAiActive
        val topGlow = when {
            flagshipGpu -> 0.24f
            highTierGpu -> 0.18f
            else -> 0.10f
        }

        val preservedHideBalances = basePreferences?.hideBalancesOnDashboard ?: false
        val preservedKeepScreenOn = basePreferences?.keepScreenOn ?: false
        val preservedShowChart = basePreferences?.showDashboardChart ?: true
        val preservedShowQuickActions = basePreferences?.showQuickActions ?: true

        return TEMA_AI.appearance.copy(
            themeMode = AppThemeMode.SYSTEM,
            followSystemAutoTheme = true,
            colorPalette = AppColorPalette.EMERALD,
            surfaceTintStrength = if (highTierGpu) 0.15f else 0.11f,
            contrastBoost = 0.28f,
            cardStyle = CardStylePreset.OUTLINED,
            navBarStyle = NavBarStylePreset.FLOATING_PILL,
            navDockSymmetrical = true,
            navDockCurved = true,
            navIndicatorStyle = NavIndicatorStylePreset.PILL_CAPSULE,
            navSlideEffect = if (isGestureAiActive) {
                NavBarSlideEffectPreset.SILK_CAPSULE
            } else {
                NavBarSlideEffectPreset.LIQUID_GLASS
            },
            navBarElevationDp = if (highTierGpu) 5f else 3f,
            backdropStyle = BackdropStylePreset.SYSTEM_CLEAN,
            floatingLayerStyle = if (flagshipGpu) {
                FloatingLayerStylePreset.AIRY_MINIMAL_SHEET
            } else {
                FloatingLayerStylePreset.CLEAN_FLOAT
            },
            floatingElevationDp = if (highTierGpu) 3.5f else 2f,
            floatingLayerOpacity = if (highTierGpu) 0.86f else 0.92f,
            frameGlowStrength = 0f,
            animationPreset = AnimationPreset.FAST,
            animationSpeed = syncedAnimationSpeed,
            smoothnessPreset = AnimationSmoothnessPreset.ULTRA_SILK,
            highFrameRateEnabled = true,
            ambientMotion = AmbientMotionStyle.OFF,
            staggeredListAnimation = allowStaggered,
            animatedNumberCounter = true,
            heroShimmerEnabled = false,
            pressBounceEnabled = true,
            navIconBounceEnabled = true,
            blurPreset = BlurStylePreset.OFF,
            blurRadiusDp = 0f,
            blurCardsEnabled = false,
            blurNavBarEnabled = allowNavBlur,
            blurBackdropEnabled = allowBackdropDepth,
            popupBlurIntensity = if (highTierGpu) 0.45f else 0.20f,
            popupGlassOpacity = if (highTierGpu) 0.95f else 0.98f,
            topBoundaryEffect = TopBoundaryEffectPreset.TAB_REACTIVE,
            topBoundaryGlowStrength = topGlow,
            hapticFeedbackEnabled = false,
            hideBalancesOnDashboard = preservedHideBalances,
            keepScreenOn = preservedKeepScreenOn,
            showDashboardChart = preservedShowChart,
            showQuickActions = preservedShowQuickActions
        )
    }

    fun buildHardwareAdaptedTemaAiPackage(
        context: android.content.Context,
        isGestureAiActive: Boolean = true,
        basePreferences: AppAppearancePreferences? = null
    ): ThemePackage {
        val telemetry = GestureScrollPresetManager.detectLiveHardwareTelemetry(context)
        val adaptedAppearance = computeHardwareMaxAiAppearance(
            telemetry = telemetry,
            isGestureAiActive = isGestureAiActive,
            basePreferences = basePreferences
        )
        val synergyLabel = if (isGestureAiActive) " • Sinergi Gestur AI Maksimal" else ""
        return TEMA_AI.copy(
            description = "Preset Tema Default & Spesial AI Adaptif Hardware (${telemetry.hardwareSummary}$synergyLabel): otomatis mengoptimalkan GPU, animasi 120Hz, dan kejernihan visual ke performa tertinggi, paling lancar, halus & mulus. Permanen (tidak bisa dihapus).",
            appearance = adaptedAppearance
        )
    }

    val TEMA_TERANG: ThemePackage = ThemePackage(
        id = ID_TEMA_TERANG,
        name = "Terang (Sistem Otomatis)",
        description = "Tema terang bawaan ikuti sistem otomatis: bersih & ringan, dok simetris melengkung otomatis mengambang. Bawaan permanen (tidak bisa dihapus).",
        author = "BukuKredit Bawaan",
        version = "2.9",
        isBuiltIn = true,
        previewPrimaryHex = 0xFF0E7C5B,
        previewSurfaceHex = 0xFFF7FBF9,
        previewIsDark = false,
        appearance = AppAppearancePreferences(
            themeMode = AppThemeMode.LIGHT,
            colorPalette = AppColorPalette.EMERALD,
            surfaceTintStrength = 0.16f,
            contrastBoost = 0.25f,
            modeAccentTintEnabled = true,
            fontChoice = AppFontChoice.INTER,
            iconPack = AppIconPack.MODERN_ROUNDED,
            buttonIconPack = ButtonIconPack.FOLLOW_APP,
            buttonIconBadgeStyle = ButtonIconBadgeStyle.PLAIN,
            cardStyle = CardStylePreset.OUTLINED,
            navBarStyle = NavBarStylePreset.FLOATING_PILL,
            navDockSymmetrical = true,
            navDockCurved = true,
            navIndicatorStyle = NavIndicatorStylePreset.PILL_CAPSULE,
            navSlideEffect = NavBarSlideEffectPreset.LIQUID_GLASS,
            navBarElevationDp = 6f,
            backdropStyle = BackdropStylePreset.SYSTEM_CLEAN,
            floatingLayerStyle = FloatingLayerStylePreset.CLEAN_FLOAT,
            floatingSurfaceShape = FloatingSurfaceShapePreset.STANDARD_ROUNDED,
            floatingElevationDp = 4f,
            floatingLayerOpacity = 0.80f,
            followSystemAutoTheme = true,
            frameStyle = FrameStylePreset.THIN_SOLID,
            frameColorPreset = FrameColorPreset.AUTO_THEME,
            frameWidthDp = 1.1f,
            frameGlowStrength = 0f,
            framePressEffect = FramePressEffectPreset.CIRCLE_PULSE,
            animationPreset = AnimationPreset.FAST,
            animationSpeed = 1.45f,
            smoothnessPreset = AnimationSmoothnessPreset.ULTRA_SILK,
            highFrameRateEnabled = true,
            ambientMotion = AmbientMotionStyle.OFF,
            staggeredListAnimation = true,
            animatedNumberCounter = true,
            heroShimmerEnabled = false,
            pressBounceEnabled = true,
            navIconBounceEnabled = true,
            blurPreset = BlurStylePreset.OFF,
            glassMaterialStyle = GlassMaterialStyle.STANDARD,
            blurRadiusDp = 0f,
            glassSurfaceAlpha = 0.94f,
            glassBorderAlpha = 0.18f,
            blurCardsEnabled = false,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true,
            popupGlassTheme = PopupGlassThemePreset.AUTO_MONET,
            topBoundaryShape = TopBoundaryShapePreset.MINIMAL_FLAT,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.FROSTED_GLASS_RIM,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.HIDDEN,
            topBoundaryEffect = TopBoundaryEffectPreset.TAB_REACTIVE,
            topBoundaryCurveDepthDp = 12f,
            topBoundaryThicknessDp = 1.6f,
            topBoundaryGlowStrength = 0.30f,
            hapticFeedbackEnabled = false
        ),
        sound = AppSoundPreferences(
            enabled = true,
            volume = 0.75f,
            soundPack = SoundPackPreset.SOFT_POP,
            separateModeTone = true,
            navEnabled = true,
            navClip = SoundClip.TAP_SOFT,
            modeSwitchEnabled = true,
            modeSwitchClip = SoundClip.SWITCH_SWOOSH,
            paymentEnabled = true,
            paymentClip = SoundClip.CASH_CHA_CHING,
            lunasEnabled = true,
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveEnabled = true,
            saveClip = SoundClip.SUCCESS_CHIME,
            calculatorEnabled = true,
            calculatorClip = SoundClip.CALCULATOR_KEY,
            notificationEnabled = true,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningEnabled = true,
            warningClip = SoundClip.WARNING_BEEP
        )
    )

    val TEMA_GELAP: ThemePackage = ThemePackage(
        id = ID_TEMA_GELAP,
        name = "Gelap (Sistem Otomatis)",
        description = "Tema gelap bawaan ikuti sistem otomatis: nyaman di mata, lapisan mengambang halus. Bawaan permanen (tidak bisa dihapus).",
        author = "BukuKredit Bawaan",
        version = "2.9",
        isBuiltIn = true,
        previewPrimaryHex = 0xFF2DD4BF,
        previewSurfaceHex = 0xFF0F171A,
        previewIsDark = true,
        appearance = AppAppearancePreferences(
            themeMode = AppThemeMode.DARK,
            colorPalette = AppColorPalette.TEAL,
            surfaceTintStrength = 0.22f,
            contrastBoost = 0.22f,
            modeAccentTintEnabled = true,
            fontChoice = AppFontChoice.INTER,
            iconPack = AppIconPack.MINIMAL_OUTLINE,
            buttonIconPack = ButtonIconPack.FOLLOW_APP,
            buttonIconBadgeStyle = ButtonIconBadgeStyle.PLAIN,
            cardStyle = CardStylePreset.OUTLINED,
            navBarStyle = NavBarStylePreset.FLOATING_PILL,
            navDockSymmetrical = true,
            navDockCurved = true,
            navIndicatorStyle = NavIndicatorStylePreset.PILL_CAPSULE,
            navSlideEffect = NavBarSlideEffectPreset.SILK_CAPSULE,
            navBarElevationDp = 6f,
            backdropStyle = BackdropStylePreset.SYSTEM_CLEAN,
            floatingLayerStyle = FloatingLayerStylePreset.VELVET_SHADOW_FLOAT,
            floatingSurfaceShape = FloatingSurfaceShapePreset.STANDARD_ROUNDED,
            floatingElevationDp = 5f,
            floatingLayerOpacity = 0.78f,
            followSystemAutoTheme = true,
            frameStyle = FrameStylePreset.THIN_SOLID,
            frameColorPreset = FrameColorPreset.PRIMARY_ACCENT,
            frameWidthDp = 1.15f,
            frameGlowStrength = 0.20f,
            framePressEffect = FramePressEffectPreset.CIRCLE_PULSE,
            animationPreset = AnimationPreset.SMOOTH,
            animationSpeed = 1.35f,
            smoothnessPreset = AnimationSmoothnessPreset.ULTRA_SILK,
            highFrameRateEnabled = true,
            ambientMotion = AmbientMotionStyle.OFF,
            staggeredListAnimation = true,
            animatedNumberCounter = true,
            heroShimmerEnabled = false,
            pressBounceEnabled = true,
            navIconBounceEnabled = true,
            blurPreset = BlurStylePreset.OFF,
            glassMaterialStyle = GlassMaterialStyle.SATIN_MATTE,
            blurRadiusDp = 0f,
            glassSurfaceAlpha = 0.94f,
            glassBorderAlpha = 0.22f,
            blurCardsEnabled = false,
            blurNavBarEnabled = true,
            blurBackdropEnabled = true,
            popupGlassTheme = PopupGlassThemePreset.VELVET_GLASS,
            topBoundaryShape = TopBoundaryShapePreset.MINIMAL_FLAT,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.MONET_SILK,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.HIDDEN,
            topBoundaryEffect = TopBoundaryEffectPreset.TAB_REACTIVE,
            topBoundaryCurveDepthDp = 12f,
            topBoundaryThicknessDp = 1.6f,
            topBoundaryGlowStrength = 0.32f,
            hapticFeedbackEnabled = false
        ),
        sound = AppSoundPreferences(
            enabled = true,
            volume = 0.70f,
            soundPack = SoundPackPreset.MINIMAL_CLICK,
            separateModeTone = true,
            navEnabled = true,
            navClip = SoundClip.TAP_TICK,
            modeSwitchEnabled = true,
            modeSwitchClip = SoundClip.SWITCH_SWOOSH,
            paymentEnabled = true,
            paymentClip = SoundClip.COIN_DROP,
            lunasEnabled = true,
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveEnabled = true,
            saveClip = SoundClip.SUCCESS_CHIME,
            calculatorEnabled = true,
            calculatorClip = SoundClip.TAP_TICK,
            notificationEnabled = true,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningEnabled = true,
            warningClip = SoundClip.WARNING_BEEP
        )
    )

    /** Permanent non-deletable built-in packages: Tema AI (default), Terang & Gelap. */
    val BUILT_IN_PACKAGES: List<ThemePackage> = listOf(TEMA_AI, TEMA_TERANG, TEMA_GELAP)

    val BUILT_IN_IDS: Set<String> = setOf(ID_TEMA_AI, ID_TEMA_TERANG, ID_TEMA_GELAP)

    fun suggestedExportFileName(pkg: ThemePackage): String {
        val safeName = pkg.name
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "Paket_Tema" }
            .take(40)
        return "${safeName}.bktheme.json"
    }

    fun exportToJson(pkg: ThemePackage): String {
        val root = JSONObject().apply {
            put("format", FORMAT_ID)
            put("schemaVersion", SCHEMA_VERSION)
            put("package", encodePackageObject(pkg))
        }
        return root.toString(2)
    }

    fun importFromJson(rawJson: String): Result<ThemePackage> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "File paket tema kosong." }
        require(trimmed.length <= MAX_IMPORT_JSON_CHARS) { "Ukuran file paket tema terlalu besar." }

        val root = JSONObject(trimmed)
        val format = root.optString("format", "")
        require(format == FORMAT_ID) {
            "Format file bukan Paket Tema BukuKredit yang valid (.bktheme.json)."
        }

        val pkgObj = root.optJSONObject("package") ?: root
        val decoded = decodePackageObject(pkgObj, forceCustomImported = true)
        decoded
    }

    fun encodeCustomPackagesJson(packages: List<ThemePackage>): String {
        val arr = JSONArray()
        packages
            .filterNot { it.isBuiltIn || it.id in BUILT_IN_IDS }
            .take(30)
            .forEach { pkg ->
                arr.put(encodePackageObject(pkg))
            }
        return arr.toString()
    }

    fun decodeCustomPackagesJson(raw: String?): List<ThemePackage> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    runCatching { decodePackageObject(obj, forceCustomImported = false) }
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

    private fun encodePackageObject(pkg: ThemePackage): JSONObject = JSONObject().apply {
        put("id", pkg.id)
        put("name", pkg.name)
        put("description", pkg.description)
        put("author", pkg.author)
        put("version", pkg.version)
        put("previewPrimaryHex", pkg.previewPrimaryHex)
        put("previewSurfaceHex", pkg.previewSurfaceHex)
        put("previewIsDark", pkg.previewIsDark)
        put("appearance", encodeAppearance(pkg.appearance))
        put("sound", encodeSound(pkg.sound))
    }

    private fun decodePackageObject(obj: JSONObject, forceCustomImported: Boolean): ThemePackage {
        val appearance = decodeAppearance(obj.optJSONObject("appearance"))
        val sound = decodeSound(obj.optJSONObject("sound"))
        val rawId = sanitizeText(obj.optString("id", ""), 64, "")
        val resolvedId = if (forceCustomImported) {
            when {
                rawId in BUILT_IN_IDS ->
                    "imported_${rawId}_${System.currentTimeMillis()}"
                rawId.isBlank() ->
                    "imported_${System.currentTimeMillis()}"
                rawId.startsWith("imported_") ->
                    rawId
                else ->
                    "imported_${rawId.replace(Regex("[^A-Za-z0-9_-]"), "_")}"
            }
        } else {
            rawId.ifBlank { "imported_${System.currentTimeMillis()}" }
        }

        val isDarkTheme = obj.optBoolean(
            "previewIsDark",
            appearance.themeMode == AppThemeMode.DARK ||
                appearance.themeMode == AppThemeMode.MIDNIGHT ||
                appearance.themeMode == AppThemeMode.FOREST ||
                appearance.themeMode == AppThemeMode.AMOLED ||
                appearance.themeMode == AppThemeMode.NEON_CYBER ||
                appearance.themeMode == AppThemeMode.GLASS_DARK ||
                appearance.themeMode == AppThemeMode.AURORA_GLASS
        )
        val defaultPrimary = if (isDarkTheme) 0xFF2DD4BF else 0xFF0E7C5B
        val defaultSurface = if (isDarkTheme) 0xFF0F171A else 0xFFF7FBF9

        return ThemePackage(
            id = resolvedId,
            name = sanitizeText(obj.optString("name", ""), 42, "Tema Impor"),
            description = sanitizeText(
                obj.optString("description", ""),
                180,
                "Paket tema impor lengkap (warna, blur, navigasi, bingkai, batas atas, ikon, animasi & suara)."
            ),
            author = sanitizeText(obj.optString("author", ""), 40, "Impor Pengguna"),
            version = sanitizeText(obj.optString("version", ""), 16, "1.0"),
            isBuiltIn = false,
            previewPrimaryHex = obj.optLong("previewPrimaryHex", defaultPrimary),
            previewSurfaceHex = obj.optLong("previewSurfaceHex", defaultSurface),
            previewIsDark = isDarkTheme,
            appearance = appearance,
            sound = sound
        )
    }

    fun encodeAppearance(a: AppAppearancePreferences): JSONObject = JSONObject().apply {
        put("themeMode", a.themeMode.name)
        put("colorPalette", a.colorPalette.name)
        put("customHue", a.customHue.toDouble())
        put("customSaturation", a.customSaturation.toDouble())
        put("customLightness", a.customLightness.toDouble())
        put("customSecondaryHue", a.customSecondaryHue.toDouble())
        put("colorHarmony", a.colorHarmony.name)
        put("colorVibrancy", a.colorVibrancy.toDouble())
        put("surfaceTintStrength", a.surfaceTintStrength.toDouble())
        put("contrastBoost", a.contrastBoost.toDouble())
        put("modeAccentTintEnabled", a.modeAccentTintEnabled)
        put("fontChoice", a.fontChoice.name)
        put("fontScale", a.fontScale.toDouble())
        put("iconPack", a.iconPack.name)
        put("buttonIconPack", a.buttonIconPack.name)
        put("buttonIconBadgeStyle", a.buttonIconBadgeStyle.name)
        put("buttonSize", a.buttonSize.name)
        put("cornerStyle", a.cornerStyle.name)
        put("cardStyle", a.cardStyle.name)
        put("layoutDensity", a.layoutDensity.name)
        put("navBarStyle", a.navBarStyle.name)
        put("navDockSymmetrical", a.navDockSymmetrical)
        put("navDockCurved", a.navDockCurved)
        put("navIndicatorStyle", a.navIndicatorStyle.name)
        put("navSlideEffect", a.navSlideEffect.name)
        put("navBarElevationDp", a.navBarElevationDp.toDouble())
        put("backdropStyle", a.backdropStyle.name)
        put("floatingLayerStyle", a.floatingLayerStyle.name)
        put("floatingSurfaceShape", a.floatingSurfaceShape.name)
        put("floatingElevationDp", a.floatingElevationDp.toDouble())
        put("floatingLayerOpacity", a.floatingLayerOpacity.toDouble())
        put("followSystemAutoTheme", a.followSystemAutoTheme)
        put("frameStyle", a.frameStyle.name)
        put("frameColorPreset", a.frameColorPreset.name)
        put("frameWidthDp", a.frameWidthDp.toDouble())
        put("frameGlowStrength", a.frameGlowStrength.toDouble())
        put("framePressEffect", a.framePressEffect.name)
        put("animationPreset", a.animationPreset.name)
        put("animationSpeed", a.animationSpeed.toDouble())
        put("smoothnessPreset", a.smoothnessPreset.name)
        put("highFrameRateEnabled", a.highFrameRateEnabled)
        put("ambientMotion", a.ambientMotion.name)
        put("staggeredListAnimation", a.staggeredListAnimation)
        put("animatedNumberCounter", a.animatedNumberCounter)
        put("heroShimmerEnabled", a.heroShimmerEnabled)
        put("pressBounceEnabled", a.pressBounceEnabled)
        put("navIconBounceEnabled", a.navIconBounceEnabled)
        put("blurPreset", a.blurPreset.name)
        put("glassMaterialStyle", a.glassMaterialStyle.name)
        put("glassReflectionStrength", a.glassReflectionStrength.toDouble())
        put("blurRadiusDp", a.blurRadiusDp.toDouble())
        put("glassSurfaceAlpha", a.glassSurfaceAlpha.toDouble())
        put("glassBorderAlpha", a.glassBorderAlpha.toDouble())
        put("backdropIntensity", a.backdropIntensity.toDouble())
        put("blurTintStrength", a.blurTintStrength.toDouble())
        put("blurCardsEnabled", a.blurCardsEnabled)
        put("blurNavBarEnabled", a.blurNavBarEnabled)
        put("blurBackdropEnabled", a.blurBackdropEnabled)
        put("popupGlassTheme", a.popupGlassTheme.name)
        put("popupBlurIntensity", a.popupBlurIntensity.toDouble())
        put("popupGlassOpacity", a.popupGlassOpacity.toDouble())
        put("popupMonetTintStrength", a.popupMonetTintStrength.toDouble())
        put("topBoundaryShape", a.topBoundaryShape.name)
        put("topBoundaryEdgeStyle", a.topBoundaryEdgeStyle.name)
        put("topBoundaryHandleStyle", a.topBoundaryHandleStyle.name)
        put("topBoundaryEffect", a.topBoundaryEffect.name)
        put("topBoundaryCurveDepthDp", a.topBoundaryCurveDepthDp.toDouble())
        put("topBoundaryThicknessDp", a.topBoundaryThicknessDp.toDouble())
        put("topBoundaryGlowStrength", a.topBoundaryGlowStrength.toDouble())
        put("hapticFeedbackEnabled", a.hapticFeedbackEnabled)
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, default: T): T =
        runCatching { enumValueOf<T>(optString(key, "")) }.getOrDefault(default)

    fun decodeAppearance(obj: JSONObject?): AppAppearancePreferences {
        val d = AppAppearancePreferences()
        if (obj == null) return d
        return AppAppearancePreferences(
            themeMode = obj.optEnum("themeMode", d.themeMode),
            colorPalette = obj.optEnum("colorPalette", d.colorPalette),
            customHue = obj.optDouble("customHue", d.customHue.toDouble()).toFloat().coerceIn(0f, 360f),
            customSaturation = obj.optDouble("customSaturation", d.customSaturation.toDouble()).toFloat().coerceIn(0.25f, 1.0f),
            customLightness = obj.optDouble("customLightness", d.customLightness.toDouble()).toFloat().coerceIn(0.32f, 0.82f),
            customSecondaryHue = obj.optDouble("customSecondaryHue", d.customSecondaryHue.toDouble()).toFloat().coerceIn(0f, 360f),
            colorHarmony = obj.optEnum("colorHarmony", d.colorHarmony),
            colorVibrancy = obj.optDouble("colorVibrancy", d.colorVibrancy.toDouble()).toFloat().coerceIn(0.55f, 1.35f),
            surfaceTintStrength = obj.optDouble("surfaceTintStrength", d.surfaceTintStrength.toDouble()).toFloat().coerceIn(0f, 1f),
            contrastBoost = obj.optDouble("contrastBoost", d.contrastBoost.toDouble()).toFloat().coerceIn(0f, 1f),
            modeAccentTintEnabled = obj.optBoolean("modeAccentTintEnabled", d.modeAccentTintEnabled),
            fontChoice = obj.optEnum("fontChoice", d.fontChoice),
            fontScale = obj.optDouble("fontScale", d.fontScale.toDouble()).toFloat().coerceIn(0.85f, 1.25f),
            iconPack = obj.optEnum("iconPack", d.iconPack),
            buttonIconPack = obj.optEnum("buttonIconPack", d.buttonIconPack),
            buttonIconBadgeStyle = obj.optEnum("buttonIconBadgeStyle", d.buttonIconBadgeStyle),
            buttonSize = obj.optEnum("buttonSize", d.buttonSize),
            cornerStyle = obj.optEnum("cornerStyle", d.cornerStyle),
            cardStyle = obj.optEnum("cardStyle", d.cardStyle),
            layoutDensity = obj.optEnum("layoutDensity", d.layoutDensity),
            navBarStyle = obj.optEnum("navBarStyle", d.navBarStyle),
            navDockSymmetrical = obj.optBoolean("navDockSymmetrical", d.navDockSymmetrical),
            navDockCurved = obj.optBoolean("navDockCurved", d.navDockCurved),
            navIndicatorStyle = obj.optEnum("navIndicatorStyle", d.navIndicatorStyle),
            navSlideEffect = obj.optEnum("navSlideEffect", d.navSlideEffect),
            navBarElevationDp = obj.optDouble("navBarElevationDp", d.navBarElevationDp.toDouble()).toFloat().coerceIn(0f, 16f),
            backdropStyle = obj.optEnum("backdropStyle", d.backdropStyle),
            floatingLayerStyle = obj.optEnum("floatingLayerStyle", d.floatingLayerStyle),
            floatingSurfaceShape = obj.optEnum("floatingSurfaceShape", d.floatingSurfaceShape),
            floatingElevationDp = obj.optDouble("floatingElevationDp", d.floatingElevationDp.toDouble()).toFloat().coerceIn(0f, 14f),
            floatingLayerOpacity = obj.optDouble("floatingLayerOpacity", d.floatingLayerOpacity.toDouble()).toFloat().coerceIn(0.20f, 0.98f),
            followSystemAutoTheme = obj.optBoolean("followSystemAutoTheme", d.followSystemAutoTheme),
            frameStyle = obj.optEnum("frameStyle", d.frameStyle),
            frameColorPreset = obj.optEnum("frameColorPreset", d.frameColorPreset),
            frameWidthDp = obj.optDouble("frameWidthDp", d.frameWidthDp.toDouble()).toFloat().coerceIn(0.5f, 3.5f),
            frameGlowStrength = obj.optDouble("frameGlowStrength", d.frameGlowStrength.toDouble()).toFloat().coerceIn(0f, 1f),
            framePressEffect = obj.optEnum("framePressEffect", d.framePressEffect),
            animationPreset = obj.optEnum("animationPreset", d.animationPreset),
            animationSpeed = obj.optDouble("animationSpeed", d.animationSpeed.toDouble()).toFloat().coerceIn(0.5f, 2.0f),
            smoothnessPreset = obj.optEnum("smoothnessPreset", d.smoothnessPreset),
            highFrameRateEnabled = obj.optBoolean("highFrameRateEnabled", d.highFrameRateEnabled),
            ambientMotion = obj.optEnum("ambientMotion", d.ambientMotion),
            staggeredListAnimation = obj.optBoolean("staggeredListAnimation", d.staggeredListAnimation),
            animatedNumberCounter = obj.optBoolean("animatedNumberCounter", d.animatedNumberCounter),
            heroShimmerEnabled = obj.optBoolean("heroShimmerEnabled", d.heroShimmerEnabled),
            pressBounceEnabled = obj.optBoolean("pressBounceEnabled", d.pressBounceEnabled),
            navIconBounceEnabled = obj.optBoolean("navIconBounceEnabled", d.navIconBounceEnabled),
            blurPreset = obj.optEnum("blurPreset", d.blurPreset),
            glassMaterialStyle = obj.optEnum("glassMaterialStyle", d.glassMaterialStyle),
            glassReflectionStrength = obj.optDouble("glassReflectionStrength", d.glassReflectionStrength.toDouble()).toFloat().coerceIn(0f, 1f),
            blurRadiusDp = obj.optDouble("blurRadiusDp", d.blurRadiusDp.toDouble()).toFloat().coerceIn(0f, 42f),
            glassSurfaceAlpha = obj.optDouble("glassSurfaceAlpha", d.glassSurfaceAlpha.toDouble()).toFloat().coerceIn(0.32f, 1.0f),
            glassBorderAlpha = obj.optDouble("glassBorderAlpha", d.glassBorderAlpha.toDouble()).toFloat().coerceIn(0f, 0.55f),
            backdropIntensity = obj.optDouble("backdropIntensity", d.backdropIntensity.toDouble()).toFloat().coerceIn(0.2f, 1.6f),
            blurTintStrength = obj.optDouble("blurTintStrength", d.blurTintStrength.toDouble()).toFloat().coerceIn(0f, 0.45f),
            blurCardsEnabled = obj.optBoolean("blurCardsEnabled", d.blurCardsEnabled),
            blurNavBarEnabled = obj.optBoolean("blurNavBarEnabled", d.blurNavBarEnabled),
            blurBackdropEnabled = obj.optBoolean("blurBackdropEnabled", d.blurBackdropEnabled),
            popupGlassTheme = obj.optEnum("popupGlassTheme", d.popupGlassTheme),
            popupBlurIntensity = obj.optDouble("popupBlurIntensity", d.popupBlurIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
            popupGlassOpacity = obj.optDouble("popupGlassOpacity", d.popupGlassOpacity.toDouble()).toFloat().coerceIn(0.84f, 0.99f),
            popupMonetTintStrength = obj.optDouble("popupMonetTintStrength", d.popupMonetTintStrength.toDouble()).toFloat().coerceIn(0.15f, 1f),
            topBoundaryShape = obj.optEnum("topBoundaryShape", d.topBoundaryShape),
            topBoundaryEdgeStyle = obj.optEnum("topBoundaryEdgeStyle", d.topBoundaryEdgeStyle),
            topBoundaryHandleStyle = obj.optEnum("topBoundaryHandleStyle", d.topBoundaryHandleStyle),
            topBoundaryEffect = obj.optEnum("topBoundaryEffect", d.topBoundaryEffect),
            topBoundaryCurveDepthDp = obj.optDouble("topBoundaryCurveDepthDp", d.topBoundaryCurveDepthDp.toDouble()).toFloat().coerceIn(8f, 34f),
            topBoundaryThicknessDp = obj.optDouble("topBoundaryThicknessDp", d.topBoundaryThicknessDp.toDouble()).toFloat().coerceIn(0.8f, 4.2f),
            topBoundaryGlowStrength = obj.optDouble("topBoundaryGlowStrength", d.topBoundaryGlowStrength.toDouble()).toFloat().coerceIn(0f, 1f),
            hapticFeedbackEnabled = obj.optBoolean("hapticFeedbackEnabled", d.hapticFeedbackEnabled)
        )
    }

    fun encodeSound(s: AppSoundPreferences): JSONObject = JSONObject().apply {
        put("enabled", s.enabled)
        put("volume", s.volume.toDouble())
        put("soundPack", s.soundPack.name)
        put("separateModeTone", s.separateModeTone)
        put("navEnabled", s.navEnabled)
        put("navClip", s.navClip.name)
        put("modeSwitchEnabled", s.modeSwitchEnabled)
        put("modeSwitchClip", s.modeSwitchClip.name)
        put("paymentEnabled", s.paymentEnabled)
        put("paymentClip", s.paymentClip.name)
        put("lunasEnabled", s.lunasEnabled)
        put("lunasClip", s.lunasClip.name)
        put("saveEnabled", s.saveEnabled)
        put("saveClip", s.saveClip.name)
        put("calculatorEnabled", s.calculatorEnabled)
        put("calculatorClip", s.calculatorClip.name)
        put("notificationEnabled", s.notificationEnabled)
        put("notificationClip", s.notificationClip.name)
        put("warningEnabled", s.warningEnabled)
        put("warningClip", s.warningClip.name)
    }

    fun decodeSound(obj: JSONObject?): AppSoundPreferences {
        val d = AppSoundPreferences()
        if (obj == null) return d
        return AppSoundPreferences(
            enabled = obj.optBoolean("enabled", d.enabled),
            volume = obj.optDouble("volume", d.volume.toDouble()).toFloat().coerceIn(0f, 1f),
            soundPack = obj.optEnum("soundPack", d.soundPack),
            separateModeTone = obj.optBoolean("separateModeTone", d.separateModeTone),
            navEnabled = obj.optBoolean("navEnabled", d.navEnabled),
            navClip = obj.optEnum("navClip", d.navClip),
            modeSwitchEnabled = obj.optBoolean("modeSwitchEnabled", d.modeSwitchEnabled),
            modeSwitchClip = obj.optEnum("modeSwitchClip", d.modeSwitchClip),
            paymentEnabled = obj.optBoolean("paymentEnabled", d.paymentEnabled),
            paymentClip = obj.optEnum("paymentClip", d.paymentClip),
            lunasEnabled = obj.optBoolean("lunasEnabled", d.lunasEnabled),
            lunasClip = obj.optEnum("lunasClip", d.lunasClip),
            saveEnabled = obj.optBoolean("saveEnabled", d.saveEnabled),
            saveClip = obj.optEnum("saveClip", d.saveClip),
            calculatorEnabled = obj.optBoolean("calculatorEnabled", d.calculatorEnabled),
            calculatorClip = obj.optEnum("calculatorClip", d.calculatorClip),
            notificationEnabled = obj.optBoolean("notificationEnabled", d.notificationEnabled),
            notificationClip = obj.optEnum("notificationClip", d.notificationClip),
            warningEnabled = obj.optBoolean("warningEnabled", d.warningEnabled),
            warningClip = obj.optEnum("warningClip", d.warningClip)
        )
    }
}
