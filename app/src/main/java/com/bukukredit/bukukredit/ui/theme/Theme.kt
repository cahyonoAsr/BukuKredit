package com.bukukredit.bukukredit.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppColorPalette
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.BackdropStylePreset
import com.bukukredit.bukukredit.data.preferences.BlurStylePreset
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.ColorHarmonyMode
import com.bukukredit.bukukredit.data.preferences.CornerStylePreset
import com.bukukredit.bukukredit.data.preferences.FloatingSurfaceShapePreset
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle

val LocalAppAppearance = staticCompositionLocalOf { AppAppearancePreferences() }
val LocalBottomNavOverlayClearance = compositionLocalOf { 0.dp }
val LocalTopCurvedBoundaryClearance = compositionLocalOf { 0.dp }
val LocalFloatingTopHeaderClearance = compositionLocalOf { 0.dp }
val LocalOpenTopNavigation = compositionLocalOf<(() -> Unit)?> { null }
val LocalOpenBadDebtRegistry = compositionLocalOf<(() -> Unit)?> { null }
val LocalBadDebtCount = compositionLocalOf { 0 }

private fun hsvToColor(hue: Float, sat: Float, value: Float): Color {
    val wrappedHue = ((hue % 360f) + 360f) % 360f
    val argb = android.graphics.Color.HSVToColor(
        floatArrayOf(wrappedHue, sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    return Color(argb)
}

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

private fun adjustVibrancy(color: Color, vibrancy: Float, lightnessShift: Float = 0f): Color {
    val hsv = colorToHsv(color)
    val newSat = (hsv[1] * vibrancy).coerceIn(0.08f, 1f)
    val newVal = (hsv[2] + lightnessShift).coerceIn(0.18f, 0.96f)
    return hsvToColor(hsv[0], newSat, newVal)
}

private fun buildColorScheme(
    appearance: AppAppearancePreferences,
    systemDark: Boolean,
    activeAppMode: AppOperatingMode
): ColorScheme {
    val isDark = when (appearance.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.SEPIA -> false
        AppThemeMode.GLASS_LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.MIDNIGHT -> true
        AppThemeMode.FOREST -> true
        AppThemeMode.AMOLED -> true
        AppThemeMode.NEON_CYBER -> true
        AppThemeMode.GLASS_DARK -> true
        AppThemeMode.AURORA_GLASS -> true
        AppThemeMode.GLASS -> systemDark
    }
    val isGlass = (appearance.themeMode == AppThemeMode.GLASS ||
        appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
        appearance.themeMode == AppThemeMode.GLASS_DARK ||
        appearance.themeMode == AppThemeMode.AURORA_GLASS ||
        appearance.cardStyle == CardStylePreset.GLASS ||
        appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
        appearance.cardStyle == CardStylePreset.GRADIENT_GLASS ||
        appearance.cardStyle == CardStylePreset.NEON_CARD ||
        appearance.blurRadiusDp > 0f) && appearance.blurCardsEnabled

    val sat = appearance.customSaturation.coerceIn(0.25f, 1.0f)
    val lightness = appearance.customLightness.coerceIn(0.32f, 0.82f)
    val vibrancy = appearance.colorVibrancy.coerceIn(0.55f, 1.35f)
    val contrast = appearance.contrastBoost.coerceIn(0f, 1f)
    val surfaceTint = appearance.surfaceTintStrength.coerceIn(0f, 1f)
    val blurTint = if (isGlass) appearance.blurTintStrength.coerceIn(0f, 0.45f) else 0f

    val modeHueOffset = if (appearance.modeAccentTintEnabled && activeAppMode == AppOperatingMode.HUTANG_PIUTANG) {
        26f
    } else {
        0f
    }

    val rawPrimary = when {
        appearance.themeMode == AppThemeMode.NEON_CYBER && appearance.colorPalette != AppColorPalette.CUSTOM ->
            lerp(Color(appearance.colorPalette.primaryHex), Color(0xFF00F5D4), 0.55f)
        appearance.colorPalette == AppColorPalette.CUSTOM -> {
            val targetVal = if (isDark) (lightness + 0.28f).coerceIn(0.62f, 0.94f) else lightness.coerceIn(0.32f, 0.68f)
            hsvToColor(appearance.customHue + modeHueOffset, sat, targetVal)
        }
        else -> {
            val raw = Color(appearance.colorPalette.primaryHex)
            val shifted = if (modeHueOffset != 0f) {
                val hsv = colorToHsv(raw)
                hsvToColor(hsv[0] + modeHueOffset, hsv[1], hsv[2])
            } else raw
            if (isDark) lerp(shifted, Color.White, 0.40f) else shifted
        }
    }
    val basePrimary = adjustVibrancy(rawPrimary, vibrancy)
    val primaryHsv = colorToHsv(basePrimary)

    val rawSecondary = when (appearance.colorHarmony) {
        ColorHarmonyMode.ANALOGOUS ->
            hsvToColor(primaryHsv[0] + 34f, (primaryHsv[1] * 0.95f).coerceIn(0.25f, 1f), primaryHsv[2])
        ColorHarmonyMode.COMPLEMENTARY ->
            hsvToColor(primaryHsv[0] + 180f, (primaryHsv[1] * 0.92f).coerceIn(0.25f, 1f), primaryHsv[2])
        ColorHarmonyMode.TRIADIC ->
            hsvToColor(primaryHsv[0] + 120f, (primaryHsv[1] * 0.92f).coerceIn(0.25f, 1f), primaryHsv[2])
        ColorHarmonyMode.MONOCHROME ->
            hsvToColor(primaryHsv[0], (primaryHsv[1] * 0.55f).coerceIn(0.15f, 0.75f), (primaryHsv[2] + if (isDark) -0.10f else 0.14f).coerceIn(0.25f, 0.92f))
        ColorHarmonyMode.CUSTOM_DUAL ->
            hsvToColor(appearance.customSecondaryHue, sat, if (isDark) 0.86f else 0.56f)
        ColorHarmonyMode.AUTO -> when {
            appearance.themeMode == AppThemeMode.NEON_CYBER && appearance.colorPalette != AppColorPalette.CUSTOM ->
                Color(0xFFFF4D94)
            appearance.colorPalette == AppColorPalette.CUSTOM ->
                hsvToColor((appearance.customHue + 40f) % 360f, sat, if (isDark) 0.88f else 0.58f)
            else -> {
                val raw = Color(appearance.colorPalette.secondaryHex)
                if (isDark) lerp(raw, Color.White, 0.35f) else raw
            }
        }
    }
    val baseSecondary = adjustVibrancy(rawSecondary, vibrancy)

    val rawTertiary = when (appearance.colorHarmony) {
        ColorHarmonyMode.ANALOGOUS ->
            hsvToColor(primaryHsv[0] - 34f, (primaryHsv[1] * 0.90f).coerceIn(0.25f, 1f), primaryHsv[2])
        ColorHarmonyMode.COMPLEMENTARY ->
            hsvToColor(primaryHsv[0] + 150f, (primaryHsv[1] * 0.88f).coerceIn(0.25f, 1f), primaryHsv[2])
        ColorHarmonyMode.TRIADIC ->
            hsvToColor(primaryHsv[0] + 240f, (primaryHsv[1] * 0.88f).coerceIn(0.25f, 1f), primaryHsv[2])
        ColorHarmonyMode.MONOCHROME ->
            hsvToColor(primaryHsv[0], (primaryHsv[1] * 0.38f).coerceIn(0.10f, 0.65f), (primaryHsv[2] + if (isDark) -0.18f else 0.22f).coerceIn(0.28f, 0.92f))
        ColorHarmonyMode.CUSTOM_DUAL ->
            hsvToColor((appearance.customSecondaryHue + 48f) % 360f, (sat * 0.85f).coerceIn(0.25f, 1f), if (isDark) 0.84f else 0.50f)
        ColorHarmonyMode.AUTO -> when {
            appearance.themeMode == AppThemeMode.NEON_CYBER && appearance.colorPalette != AppColorPalette.CUSTOM ->
                Color(0xFF9B5DE5)
            appearance.colorPalette == AppColorPalette.CUSTOM ->
                hsvToColor((appearance.customHue + 180f) % 360f, (sat * 0.85f).coerceIn(0.3f, 1f), if (isDark) 0.82f else 0.50f)
            else -> {
                val raw = Color(appearance.colorPalette.tertiaryHex)
                if (isDark) lerp(raw, Color.White, 0.40f) else raw
            }
        }
    }
    val baseTertiary = adjustVibrancy(rawTertiary, vibrancy)

    // Tahap 2 & 7: Glassmorphism applies strictly to backdrop, bottom nav, and top header —
    // inner frame/card surfaces stay 100% opaque (alpha = 1f) and clearly contrasted from background
    // so every number, text label, and button stays crystal-clear for work on every theme.
    val cardTintMix = ((surfaceTint * 0.10f) + (blurTint * 0.14f)).coerceIn(0f, 0.16f)
    val bgTintMix = ((surfaceTint * 0.16f) + (if (isGlass) 0.10f else 0.04f)).coerceIn(0.03f, 0.24f)

    return if (isDark) {
        val isWin11 = appearance.glassMaterialStyle == GlassMaterialStyle.WINDOWS_11_ACRYLIC ||
            appearance.blurPreset == BlurStylePreset.WINDOWS_11_MICA
        val isIphone = appearance.glassMaterialStyle == GlassMaterialStyle.IPHONE_VIBRANCY ||
            appearance.blurPreset == BlurStylePreset.IPHONE_IOS_BLUR
        val isHarmony = appearance.glassMaterialStyle == GlassMaterialStyle.HARMONY_OS_FROST ||
            appearance.blurPreset == BlurStylePreset.HARMONY_OS_BLUR
        val (rawBg, rawLow, rawCont, rawHigh, rawOutline) = when {
            appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC -> listOf(
                Color(0xFF06111D), Color(0xFF0F2032), Color(0xFF172D44), Color(0xFF213C58), Color(0xFF49769E)
            )
            appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_WATER_GLASS -> listOf(
                Color(0xFF051520), Color(0xFF0D2434), Color(0xFF143347), Color(0xFF1C435C), Color(0xFF3E7B9C)
            )
            appearance.glassMaterialStyle == GlassMaterialStyle.CLOUD_VEIL_BLUR -> listOf(
                Color(0xFF120E1F), Color(0xFF1E1832), Color(0xFF282042), Color(0xFF342A54), Color(0xFF6B5896)
            )
            appearance.glassMaterialStyle == GlassMaterialStyle.CLEAR_TUMBLER_LENS -> listOf(
                Color(0xFF0C1118), Color(0xFF171E29), Color(0xFF202937), Color(0xFF2B3748), Color(0xFF566882)
            )
            appearance.glassMaterialStyle == GlassMaterialStyle.MOUNTAIN_SPRING_GLASS -> listOf(
                Color(0xFF051613), Color(0xFF0D2722), Color(0xFF143630), Color(0xFF1C473F), Color(0xFF3F7E72)
            )
            appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> listOf(
                Color(0xFF1A1410), Color(0xFF282019), Color(0xFF322820), Color(0xFF3E3228), Color(0xFF9C8672)
            )
            appearance.glassMaterialStyle == GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> listOf(
                Color(0xFF000000), Color(0xFF071D29), Color(0xFF0B2A3B), Color(0xFF10374D), Color(0xFF38BDF8)
            )
            isWin11 -> listOf(
                Color(0xFF181D24), Color(0xFF232A35), Color(0xFF2B3340), Color(0xFF343E4E), Color(0xFF4F6078)
            )
            isIphone -> listOf(
                Color(0xFF0E1016), Color(0xFF1A1C24), Color(0xFF232630), Color(0xFF2D313E), Color(0xFF4A5268)
            )
            isHarmony -> listOf(
                Color(0xFF0D1322), Color(0xFF161F34), Color(0xFF1E2A45), Color(0xFF273658), Color(0xFF445C8A)
            )
            appearance.themeMode == AppThemeMode.AMOLED -> listOf(
                Color(0xFF000000), Color(0xFF101513), Color(0xFF171E1B), Color(0xFF202925), Color(0xFF34413B)
            )
            appearance.themeMode == AppThemeMode.MIDNIGHT -> listOf(
                Color(0xFF091122), Color(0xFF14213B), Color(0xFF1B2B4C), Color(0xFF243861), Color(0xFF3F5685)
            )
            appearance.themeMode == AppThemeMode.FOREST -> listOf(
                Color(0xFF07140F), Color(0xFF122820), Color(0xFF19352A), Color(0xFF224538), Color(0xFF3A6957)
            )
            appearance.themeMode == AppThemeMode.NEON_CYBER -> listOf(
                Color(0xFF090514), Color(0xFF17102E), Color(0xFF211740), Color(0xFF2D2057), Color(0xFF563F96)
            )
            appearance.themeMode == AppThemeMode.AURORA_GLASS -> listOf(
                Color(0xFF06111B), Color(0xFF122538), Color(0xFF1A334C), Color(0xFF234363), Color(0xFF426B94)
            )
            appearance.themeMode == AppThemeMode.GLASS_DARK -> listOf(
                Color(0xFF0A1017), Color(0xFF16222E), Color(0xFF1E2D3D), Color(0xFF283C52), Color(0xFF49627D)
            )
            else -> listOf(
                Color(0xFF0B1110), Color(0xFF151E1C), Color(0xFF1D2825), Color(0xFF263430), Color(0xFF3E504B)
            )
        }
        val rawDockSource = lerp(rawCont, basePrimary, cardTintMix)
        val bg = resolveBottomNavDockBaseColor(appearance, rawDockSource, isDarkDock = true)
        val isTranslucentInterior = appearance.glassMaterialStyle.isTrueTranslucentInterior
        val hasCustomBg = appearance.customBackgroundImagePath.isNotBlank()
        val darkCardAlpha = when (appearance.glassMaterialStyle) {
            GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> appearance.glassSurfaceAlpha.coerceIn(0.46f, 0.60f)
            GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> appearance.glassSurfaceAlpha.coerceIn(0.56f, 0.72f)
            else -> 1f
        }
        val primaryContRgb = if (appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS) {
            val darkGlassBase = if (hasCustomBg) lerp(Color(0xFF1E1915), basePrimary, 0.24f) else Color(0xFF2A211A)
            lerp(darkGlassBase, basePrimary, if (hasCustomBg) 0.16f else 0.08f)
        } else {
            lerp(basePrimary, Color.Black, 0.62f)
        }
        val surfLowest = lerp(primaryContRgb, Color.Black, 0.20f).copy(alpha = darkCardAlpha)
        val surfLow = primaryContRgb.copy(alpha = darkCardAlpha)
        val surfCont = lerp(primaryContRgb, Color.White, 0.05f).copy(alpha = (darkCardAlpha + 0.06f).coerceAtMost(0.92f))
        val surfHigh = lerp(primaryContRgb, Color.White, 0.10f).copy(alpha = (darkCardAlpha + 0.10f).coerceAtMost(0.94f))
        val onSurf = if (isTranslucentInterior) {
            Color(0xFFFAF6F1)
        } else {
            lerp(DarkOnSurface, Color.White, (contrast * 0.7f + 0.30f).coerceAtMost(1f))
        }
        val onSurfVar = if (isTranslucentInterior) {
            Color(0xFFDCD2C6)
        } else {
            lerp(DarkOnSurfaceVariant, Color(0xFFEAF4F0), (contrast * 0.45f + 0.28f).coerceAtMost(1f))
        }
        val outlineCol = lerp(rawOutline, basePrimary, 0.24f)

        darkColorScheme(
            primary = basePrimary,
            onPrimary = Color(0xFF062018),
            primaryContainer = primaryContRgb.copy(alpha = darkCardAlpha),
            onPrimaryContainer = lerp(basePrimary, Color.White, 0.74f),
            secondary = baseSecondary,
            onSecondary = Color(0xFF2B1800),
            secondaryContainer = lerp(baseSecondary, Color.Black, 0.60f),
            onSecondaryContainer = lerp(baseSecondary, Color.White, 0.74f),
            tertiary = baseTertiary,
            onTertiary = Color(0xFF04202C),
            tertiaryContainer = lerp(baseTertiary, Color.Black, 0.60f),
            onTertiaryContainer = lerp(baseTertiary, Color.White, 0.74f),
            background = bg,
            onBackground = onSurf,
            surface = surfLow,
            onSurface = onSurf,
            surfaceVariant = surfCont,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = surfLowest,
            surfaceContainerLow = surfLow,
            surfaceContainer = surfCont,
            surfaceContainerHigh = surfHigh,
            outline = outlineCol,
            outlineVariant = lerp(rawOutline, Color.White, (contrast * 0.25f + 0.08f).coerceAtMost(0.45f)),
            error = ErrorCoral,
            onError = OnErrorCoral
        )
    } else {
        val isSepia = appearance.themeMode == AppThemeMode.SEPIA
        val isWin11 = appearance.glassMaterialStyle == GlassMaterialStyle.WINDOWS_11_ACRYLIC ||
            appearance.blurPreset == BlurStylePreset.WINDOWS_11_MICA
        val isIphone = appearance.glassMaterialStyle == GlassMaterialStyle.IPHONE_VIBRANCY ||
            appearance.blurPreset == BlurStylePreset.IPHONE_IOS_BLUR
        val isHarmony = appearance.glassMaterialStyle == GlassMaterialStyle.HARMONY_OS_FROST ||
            appearance.blurPreset == BlurStylePreset.HARMONY_OS_BLUR
        val isLightGlass = appearance.themeMode == AppThemeMode.GLASS_LIGHT || isGlass
        val hasCustomBg = appearance.customBackgroundImagePath.isNotBlank()
        // Distinct cool/warm tinted canvas background vs crisp solid bright-white/ivory inner frame cards
        val rawBg = when {
            appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC -> Color(0xFFEAF5FF)
            appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_WATER_GLASS -> Color(0xFFE7F7FE)
            appearance.glassMaterialStyle == GlassMaterialStyle.CLOUD_VEIL_BLUR -> Color(0xFFF6EEFA)
            appearance.glassMaterialStyle == GlassMaterialStyle.CLEAR_TUMBLER_LENS -> Color(0xFFF1F4F9)
            appearance.glassMaterialStyle == GlassMaterialStyle.MOUNTAIN_SPRING_GLASS -> Color(0xFFE7F8F1)
            appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> Color(0xFFE8D5BE)
            appearance.glassMaterialStyle == GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> Color(0xFFEDF5FA)
            isWin11 -> Color(0xFFEAF1F9)
            isIphone -> Color(0xFFEFF3F9)
            isHarmony -> Color(0xFFECF1FA)
            isSepia -> Color(0xFFEEE3D0)
            isLightGlass -> Color(0xFFE7EFF4)
            else -> Color(0xFFEDF2F0)
        }
        val rawCardLowest = if (isSepia) Color(0xFFFFFBF3) else Color(0xFFFFFFFF)
        val rawCardLow = if (isSepia) Color(0xFFFCF7EC) else Color(0xFFFDFEFE)
        val rawCardCont = when {
            isSepia -> Color(0xFFF6EDE0)
            appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC -> Color(0xFFF3F9FF)
            appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_WATER_GLASS -> Color(0xFFF1FAFE)
            appearance.glassMaterialStyle == GlassMaterialStyle.CLOUD_VEIL_BLUR -> Color(0xFFFAF5FD)
            appearance.glassMaterialStyle == GlassMaterialStyle.CLEAR_TUMBLER_LENS -> Color(0xFFF7F9FC)
            appearance.glassMaterialStyle == GlassMaterialStyle.MOUNTAIN_SPRING_GLASS -> Color(0xFFF1FBF7)
            appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> Color(0xFFFBF3E7)
            appearance.glassMaterialStyle == GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> Color(0xFFFAFDFF)
            isWin11 -> Color(0xFFF4F8FC)
            isIphone -> Color(0xFFF5F7FB)
            isHarmony -> Color(0xFFF3F6FC)
            else -> Color(0xFFF5F8F7)
        }
        val rawCardHigh = if (isSepia) Color(0xFFEEE1CE) else Color(0xFFECF1EF)

        val rawDockSource = lerp(rawCardCont, basePrimary, cardTintMix * 0.42f)
        val bg = resolveBottomNavDockBaseColor(appearance, rawDockSource, isDarkDock = false)
        val isTranslucentInterior = appearance.glassMaterialStyle.isTrueTranslucentInterior
        val lightCardAlpha = when (appearance.glassMaterialStyle) {
            GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> appearance.glassSurfaceAlpha.coerceIn(0.50f, 0.64f)
            GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> appearance.glassSurfaceAlpha.coerceIn(0.62f, 0.76f)
            else -> 1f
        }
        val primaryContRgb = if (appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS) {
            if (hasCustomBg) lerp(Color(0xFFFCF8F2), basePrimary, 0.14f) else Color(0xFFFDF5EA)
        } else {
            lerp(basePrimary, Color.White, 0.82f)
        }
        val surfLowest = lerp(primaryContRgb, Color.White, 0.42f).copy(alpha = lightCardAlpha)
        val surfLow = primaryContRgb.copy(alpha = lightCardAlpha)
        val surfCont = lerp(primaryContRgb, basePrimary, 0.04f).copy(alpha = (lightCardAlpha + 0.06f).coerceAtMost(0.92f))
        val surfHigh = lerp(primaryContRgb, basePrimary, 0.08f).copy(alpha = (lightCardAlpha + 0.10f).coerceAtMost(0.94f))

        val baseInk = if (isSepia) Color(0xFF231A12) else Color(0xFF101A17)
        val baseInkVar = if (isSepia) Color(0xFF544333) else Color(0xFF33433E)
        val ink = if (isTranslucentInterior) {
            Color(0xFF1A1511)
        } else {
            lerp(baseInk, Color.Black, (contrast * 0.8f + 0.16f).coerceAtMost(1f))
        }
        val inkVar = if (isTranslucentInterior) {
            Color(0xFF4F4338)
        } else {
            lerp(baseInkVar, Color.Black, (contrast * 0.55f + 0.12f).coerceAtMost(1f))
        }
        val baseOutline = if (isSepia) Color(0xFF9C8770) else Color(0xFF7B9089)
        val baseOutlineVar = if (isSepia) Color(0xFFD5C2A8) else Color(0xFFC7D5D0)

        lightColorScheme(
            primary = basePrimary,
            onPrimary = Color.White,
            primaryContainer = primaryContRgb.copy(alpha = lightCardAlpha),
            onPrimaryContainer = lerp(basePrimary, Color.Black, 0.45f),
            secondary = baseSecondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(baseSecondary, Color.White, 0.84f),
            onSecondaryContainer = lerp(baseSecondary, Color.Black, 0.45f),
            tertiary = baseTertiary,
            onTertiary = Color.White,
            tertiaryContainer = lerp(baseTertiary, Color.White, 0.82f),
            onTertiaryContainer = lerp(baseTertiary, Color.Black, 0.45f),
            background = bg,
            onBackground = ink,
            surface = surfLow,
            onSurface = ink,
            surfaceVariant = surfCont,
            onSurfaceVariant = inkVar,
            surfaceContainerLowest = surfLowest,
            surfaceContainerLow = surfLow,
            surfaceContainer = surfCont,
            surfaceContainerHigh = surfHigh,
            outline = lerp(baseOutline, basePrimary, 0.22f),
            outlineVariant = lerp(baseOutlineVar, basePrimary, 0.16f),
            error = ErrorCoral,
            onError = OnErrorCoral,
            errorContainer = ErrorContainer,
            onErrorContainer = OnErrorContainer
        )
    }
}

fun buildShapesForCornerStyle(cornerStyle: CornerStylePreset): Shapes {
    val base = cornerStyle.baseRadiusDp
    return Shapes(
        extraSmall = RoundedCornerShape((base * 0.5f).toInt().coerceAtLeast(4).dp),
        small = RoundedCornerShape((base * 0.75f).toInt().coerceAtLeast(6).dp),
        medium = RoundedCornerShape(base.dp),
        large = RoundedCornerShape((base + 6).dp),
        extraLarge = RoundedCornerShape((base + 12).dp)
    )
}

fun buildShapesForAppearance(
    cornerStyle: CornerStylePreset,
    floatingShape: FloatingSurfaceShapePreset
): Shapes {
    val base = cornerStyle.baseRadiusDp
    return when (floatingShape) {
        FloatingSurfaceShapePreset.STANDARD_ROUNDED -> buildShapesForCornerStyle(cornerStyle)
        FloatingSurfaceShapePreset.SOFT_SQUIRCLE -> Shapes(
            extraSmall = RoundedCornerShape(10.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
        FloatingSurfaceShapePreset.CAPSULE_PILL -> Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(18.dp),
            medium = RoundedCornerShape(24.dp),
            large = RoundedCornerShape(30.dp),
            extraLarge = RoundedCornerShape(36.dp)
        )
        FloatingSurfaceShapePreset.CUT_CHAMFER -> Shapes(
            extraSmall = CutCornerShape(5.dp),
            small = CutCornerShape(8.dp),
            medium = CutCornerShape(12.dp),
            large = CutCornerShape(16.dp),
            extraLarge = CutCornerShape(22.dp)
        )
        FloatingSurfaceShapePreset.LEAF_ASYMMETRIC -> Shapes(
            extraSmall = RoundedCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 4.dp, bottomStart = 4.dp),
            small = RoundedCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 6.dp, bottomStart = 6.dp),
            medium = RoundedCornerShape(topStart = 24.dp, bottomEnd = 24.dp, topEnd = 8.dp, bottomStart = 8.dp),
            large = RoundedCornerShape(topStart = 28.dp, bottomEnd = 28.dp, topEnd = 10.dp, bottomStart = 10.dp),
            extraLarge = RoundedCornerShape(topStart = 34.dp, bottomEnd = 34.dp, topEnd = 12.dp, bottomStart = 12.dp)
        )
        FloatingSurfaceShapePreset.PETAL_BLOOM -> Shapes(
            extraSmall = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomEnd = 6.dp, bottomStart = 12.dp),
            small = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 8.dp, bottomStart = 18.dp),
            medium = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomEnd = 10.dp, bottomStart = 26.dp),
            large = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomEnd = 12.dp, bottomStart = 30.dp),
            extraLarge = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomEnd = 16.dp, bottomStart = 36.dp)
        )
        FloatingSurfaceShapePreset.CRISP_TECH -> Shapes(
            extraSmall = RoundedCornerShape(3.dp),
            small = RoundedCornerShape(5.dp),
            medium = RoundedCornerShape(8.dp),
            large = RoundedCornerShape(11.dp),
            extraLarge = RoundedCornerShape(14.dp)
        )
        FloatingSurfaceShapePreset.FLOATING_TICKET -> Shapes(
            extraSmall = RoundedCornerShape((base * 0.6f).toInt().coerceAtLeast(6).dp),
            small = RoundedCornerShape((base * 0.9f).toInt().coerceAtLeast(10).dp),
            medium = RoundedCornerShape((base + 4).coerceAtMost(24).dp),
            large = RoundedCornerShape((base + 10).coerceAtMost(30).dp),
            extraLarge = RoundedCornerShape((base + 16).coerceAtMost(36).dp)
        )
    }
}

val AppShapes = buildShapesForCornerStyle(CornerStylePreset.ROUNDED)

@Composable
fun BukuKreditTheme(
    appearance: AppAppearancePreferences = AppAppearancePreferences(),
    activeAppMode: AppOperatingMode = AppOperatingMode.KREDIT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val targetScheme = remember(appearance, systemDark, activeAppMode) {
        buildColorScheme(appearance, systemDark, activeAppMode)
    }
    val colorAnimMs = if (appearance.animationPreset == com.bukukredit.bukukredit.data.preferences.AnimationPreset.NONE) 0 else 520
    val colorSpec = tween<Color>(durationMillis = colorAnimMs, easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f))
    val animPrimary by animateColorAsState(targetScheme.primary, colorSpec, label = "theme_primary")
    val animOnPrimary by animateColorAsState(targetScheme.onPrimary, colorSpec, label = "theme_on_primary")
    val animPrimaryCont by animateColorAsState(targetScheme.primaryContainer, colorSpec, label = "theme_primary_cont")
    val animOnPrimaryCont by animateColorAsState(targetScheme.onPrimaryContainer, colorSpec, label = "theme_on_primary_cont")
    val animSecondary by animateColorAsState(targetScheme.secondary, colorSpec, label = "theme_secondary")
    val animSecondaryCont by animateColorAsState(targetScheme.secondaryContainer, colorSpec, label = "theme_secondary_cont")
    val animTertiary by animateColorAsState(targetScheme.tertiary, colorSpec, label = "theme_tertiary")
    val animBackground by animateColorAsState(targetScheme.background, colorSpec, label = "theme_bg")
    val animSurface by animateColorAsState(targetScheme.surface, colorSpec, label = "theme_surface")
    val animSurfaceLow by animateColorAsState(targetScheme.surfaceContainerLow, colorSpec, label = "theme_surface_low")
    val animSurfaceCont by animateColorAsState(targetScheme.surfaceContainer, colorSpec, label = "theme_surface_cont")
    val animSurfaceHigh by animateColorAsState(targetScheme.surfaceContainerHigh, colorSpec, label = "theme_surface_high")
    val colorScheme = targetScheme.copy(
        primary = animPrimary,
        onPrimary = animOnPrimary,
        primaryContainer = animPrimaryCont,
        onPrimaryContainer = animOnPrimaryCont,
        secondary = animSecondary,
        secondaryContainer = animSecondaryCont,
        tertiary = animTertiary,
        background = animBackground,
        surface = animSurface,
        surfaceContainerLow = animSurfaceLow,
        surfaceContainer = animSurfaceCont,
        surfaceContainerHigh = animSurfaceHigh
    )
    val typography = remember(appearance.fontChoice, appearance.fontScale) {
        buildTypographyForChoice(appearance.fontChoice, appearance.fontScale)
    }
    val shapes = remember(appearance.cornerStyle, appearance.floatingSurfaceShape) {
        buildShapesForAppearance(appearance.cornerStyle, appearance.floatingSurfaceShape)
    }

    CompositionLocalProvider(LocalAppAppearance provides appearance) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
