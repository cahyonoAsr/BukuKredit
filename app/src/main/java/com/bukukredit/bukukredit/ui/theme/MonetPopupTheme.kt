package com.bukukredit.bukukredit.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.view.WindowManager
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.preferences.AnimationPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.FrameColorPreset
import com.bukukredit.bukukredit.data.preferences.FrameStylePreset
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import com.bukukredit.bukukredit.data.preferences.PopupGlassThemePreset
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max

/** Ultra-responsive exponential-out curve: rapid effortless liftoff with velvety soft settle. */
val MonetPopupSilkyEasing = CubicBezierEasing(0.16f, 1.0f, 0.28f, 1.0f)

/** Crisp rapid opacity curve so popup text becomes clear almost instantly without ghosting. */
val MonetPopupAlphaEasing = CubicBezierEasing(0.20f, 0.90f, 0.30f, 1.0f)

/** Gentle accelerated-out exit curve for closing banners, trays, and dropdowns. */
val MonetPopupExitEasing = CubicBezierEasing(0.32f, 0.0f, 0.68f, 1.0f)

/**
 * Zero-recomposition, GPU-only popup entrance motion.
 * Reads [Animatable.value] strictly inside [Modifier.graphicsLayer] so opening any popup
 * triggers ZERO Compose recompositions and runs locked at 60-120Hz via [DisplayRefreshCoordinator].
 */
@Composable
fun Modifier.monetPopupEntranceMotion(
    enabled: Boolean = true,
    appearance: AppAppearancePreferences = LocalAppAppearance.current,
    floatDistanceDp: Dp = 8.dp,
    initialScale: Float = 0.962f,
    enableVerticalFloat: Boolean = true
): Modifier {
    val motionEnabled = enabled && appearance.animationPreset != AnimationPreset.NONE
    val density = LocalDensity.current
    val floatDistancePx = remember(density, floatDistanceDp) {
        with(density) { floatDistanceDp.toPx() }
    }
    val transformProgress = remember(motionEnabled) { Animatable(if (motionEnabled) 0f else 1f) }
    val alphaProgress = remember(motionEnabled) { Animatable(if (motionEnabled) 0f else 1f) }

    LaunchedEffect(motionEnabled) {
        if (motionEnabled) {
            DisplayRefreshCoordinator.pulseInteractionBoost()
            val transformMs = appearance.scaledDurationMs(185).coerceIn(95, 240)
            val alphaMs = appearance.scaledDurationMs(125).coerceIn(70, 165)
            coroutineScope {
                launch {
                    transformProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = transformMs, easing = MonetPopupSilkyEasing)
                    )
                }
                launch {
                    alphaProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = alphaMs, easing = MonetPopupAlphaEasing)
                    )
                }
            }
        }
    }

    if (!motionEnabled) return this

    val scaleDelta = 1f - initialScale
    return this.graphicsLayer {
        val p = transformProgress.value
        val s = initialScale + (scaleDelta * p)
        transformOrigin = TransformOrigin.Center
        scaleX = s
        scaleY = s
        translationY = if (enableVerticalFloat) (1f - p) * floatDistancePx else 0f
        alpha = alphaProgress.value.coerceIn(0f, 1f)
    }
}

/**
 * Multi-tone Monet palette derived live from user appearance settings
 * (Popup Glass Theme, Palette, Custom Hue, Color Harmony, Frame Color, and Theme Mode).
 * Always produces 3 distinct harmonious Monet tones (never a flat single color).
 */
data class MonetPopupTones(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val materialStyle: GlassMaterialStyle,
    val isDark: Boolean,
    val isGlassOrBlur: Boolean
)

fun resolveMonetPopupTones(
    appearance: AppAppearancePreferences,
    colorScheme: ColorScheme
): MonetPopupTones {
    val isDark = colorScheme.surface.luminance() < 0.5f
    val popupPreset = appearance.popupGlassTheme
    val isGlassOrBlur = popupPreset != PopupGlassThemePreset.AUTO_MONET ||
        appearance.popupBlurIntensity > 0.08f ||
        appearance.blurRadiusDp > 0f ||
        appearance.themeMode == AppThemeMode.GLASS ||
        appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
        appearance.themeMode == AppThemeMode.GLASS_DARK ||
        appearance.themeMode == AppThemeMode.AURORA_GLASS ||
        appearance.cardStyle == CardStylePreset.GLASS ||
        appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
        appearance.cardStyle == CardStylePreset.GRADIENT_GLASS ||
        appearance.cardStyle == CardStylePreset.NEON_CARD

    if (popupPreset != PopupGlassThemePreset.AUTO_MONET) {
        val rawP = Color(popupPreset.primaryHex)
        val rawS = Color(popupPreset.secondaryHex)
        val rawT = Color(popupPreset.tertiaryHex)
        // Gently harmonize with dark/light mode so contrast and vibrancy feel native
        val toneP = if (isDark) lerp(rawP, Color.White, 0.14f) else lerp(rawP, Color(0xFF10201C), 0.10f)
        val toneS = if (isDark) lerp(rawS, Color.White, 0.12f) else lerp(rawS, Color(0xFF10201C), 0.08f)
        val toneT = if (isDark) lerp(rawT, Color.White, 0.12f) else lerp(rawT, Color(0xFF10201C), 0.08f)
        return MonetPopupTones(
            primary = toneP,
            secondary = toneS,
            tertiary = toneT,
            materialStyle = popupPreset.materialStyle,
            isDark = isDark,
            isGlassOrBlur = true
        )
    }

    val frameAccent = resolveFrameColor(appearance, colorScheme)
    val tonePrimary = when (appearance.frameColorPreset) {
        FrameColorPreset.AUTO_THEME,
        FrameColorPreset.PRIMARY_ACCENT -> colorScheme.primary
        FrameColorPreset.FROST_WHITE -> lerp(colorScheme.primary, Color.White, if (isDark) 0.48f else 0.22f)
        else -> lerp(colorScheme.primary, frameAccent, 0.62f)
    }
    val toneSecondary = when (appearance.frameColorPreset) {
        FrameColorPreset.RAINBOW_GRADIENT -> Color(0xFFFF2E93)
        FrameColorPreset.AUTO_THEME,
        FrameColorPreset.PRIMARY_ACCENT -> colorScheme.secondary
        else -> lerp(colorScheme.secondary, frameAccent, 0.25f)
    }
    val toneTertiary = when (appearance.frameColorPreset) {
        FrameColorPreset.RAINBOW_GRADIENT -> Color(0xFFFFC107)
        FrameColorPreset.AUTO_THEME,
        FrameColorPreset.PRIMARY_ACCENT -> colorScheme.tertiary
        else -> lerp(colorScheme.tertiary, colorScheme.primary, 0.18f)
    }

    return MonetPopupTones(
        primary = tonePrimary,
        secondary = toneSecondary,
        tertiary = toneTertiary,
        materialStyle = appearance.glassMaterialStyle,
        isDark = isDark,
        isGlassOrBlur = isGlassOrBlur
    )
}

/**
 * Builds a high-legibility, multi-tone Monet ColorScheme for popups, forms, and sheets.
 * Even when Blur (up to 42dp) and Ultra-Clear Glass are active, popup surfaces stay safely
 * anchored (86%–99% opacity) with layered Monet tonal separation so underlying screen text
 * NEVER bleeds through and every form input, dropdown, and label stays razor-sharp.
 */
fun buildReadableMonetPopupColorScheme(
    base: ColorScheme,
    appearance: AppAppearancePreferences
): ColorScheme {
    val tones = resolveMonetPopupTones(appearance, base)
    val isDark = tones.isDark
    // Tahap 2: Everything INSIDE popup frames stays 100% opaque (alpha = 1f) with ZERO blur or glass wash
    // so all inputs, text, and action buttons remain crystal-clear for work across all themes.
    val solidBase = base.primaryContainer.copy(alpha = 1f)
    val tintScale = appearance.popupMonetTintStrength.coerceIn(0.15f, 1f)
    val popupSurfaceAlpha = when (tones.materialStyle) {
        GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> if (isDark) 0.72f else 0.76f
        GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> if (isDark) 0.80f else 0.84f
        else -> 1f
    }

    val popupSurface = solidBase.copy(alpha = popupSurfaceAlpha)

    val popupSurfaceLowest = lerp(
        solidBase,
        if (isDark) Color.Black else Color.White,
        if (isDark) 0.22f else 0.34f
    ).copy(alpha = (popupSurfaceAlpha + 0.04f).coerceAtMost(1f))

    val popupSurfaceLow = solidBase.copy(alpha = (popupSurfaceAlpha + 0.04f).coerceAtMost(1f))

    val popupSurfaceCont = lerp(
        solidBase,
        tones.primary,
        (if (isDark) 0.06f else 0.04f) * tintScale
    ).copy(alpha = (popupSurfaceAlpha + 0.06f).coerceAtMost(1f))

    val popupSurfaceHigh = lerp(
        solidBase,
        if (isDark) Color.White else tones.primary,
        (if (isDark) 0.08f else 0.06f) * tintScale
    ).copy(alpha = (popupSurfaceAlpha + 0.08f).coerceAtMost(1f))

    // Boost text contrast inside glass/blur mode so form text is always crisp
    val contrastBoost = if (tones.isGlassOrBlur) 0.34f else 0.14f
    val readableOnSurface = if (isDark) {
        lerp(base.onSurface.copy(alpha = 1f), Color.White, contrastBoost)
    } else {
        lerp(base.onSurface.copy(alpha = 1f), Color(0xFF0A110F), contrastBoost)
    }
    val readableOnSurfaceVariant = if (isDark) {
        lerp(base.onSurfaceVariant.copy(alpha = 1f), Color(0xFFE8F0EC), contrastBoost)
    } else {
        lerp(base.onSurfaceVariant.copy(alpha = 1f), Color(0xFF22302B), contrastBoost)
    }
    val readableOutline = lerp(
        base.outline.copy(alpha = 1f),
        tones.primary,
        (if (isDark) 0.42f else 0.34f) * tintScale.coerceAtLeast(0.55f)
    )
    val readableOutlineVariant = lerp(
        base.outlineVariant.copy(alpha = 1f),
        tones.secondary,
        (if (isDark) 0.34f else 0.28f) * tintScale.coerceAtLeast(0.55f)
    )

    return base.copy(
        primary = if (appearance.popupGlassTheme != PopupGlassThemePreset.AUTO_MONET) {
            lerp(base.primary, tones.primary, 0.55f)
        } else base.primary,
        secondary = if (appearance.popupGlassTheme != PopupGlassThemePreset.AUTO_MONET) {
            lerp(base.secondary, tones.secondary, 0.55f)
        } else base.secondary,
        tertiary = if (appearance.popupGlassTheme != PopupGlassThemePreset.AUTO_MONET) {
            lerp(base.tertiary, tones.tertiary, 0.55f)
        } else base.tertiary,
        surface = popupSurface,
        background = popupSurface,
        onSurface = readableOnSurface,
        onBackground = readableOnSurface,
        surfaceVariant = popupSurfaceCont,
        onSurfaceVariant = readableOnSurfaceVariant,
        surfaceContainerLowest = popupSurfaceLowest,
        surfaceContainerLow = popupSurfaceLow,
        surfaceContainer = popupSurfaceCont,
        surfaceContainerHigh = popupSurfaceHigh,
        outline = readableOutline,
        outlineVariant = readableOutlineVariant
    )
}

/**
 * Multi-tone Monet frame brush — always sweeps across Primary -> Secondary -> Tertiary
 * (or full spectrum when Rainbow/Prism is selected) so popup frames never look flat.
 */
fun resolveMonetPopupFrameBrush(
    appearance: AppAppearancePreferences,
    tones: MonetPopupTones,
    width: Float,
    height: Float
): Brush {
    val end = Offset(max(width, 1f), max(height, 1f))
    return when {
        appearance.frameColorPreset == FrameColorPreset.RAINBOW_GRADIENT ||
            appearance.popupGlassTheme == PopupGlassThemePreset.CRYSTAL_PRISM -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF00E5FF),
                Color(0xFF7C4DFF),
                Color(0xFFFF2E93),
                Color(0xFFFFC107),
                Color(0xFF00E676)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.WINDOWS_11_ACRYLIC -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.56f else 0.94f),
                Color(0xFF0078D4).copy(alpha = 0.85f),
                Color(0xFF4CC2FF).copy(alpha = 0.88f),
                Color(0xFF60CDFF).copy(alpha = 0.78f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.IPHONE_VIBRANCY -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.78f else 0.98f),
                Color(0xFF007AFF).copy(alpha = 0.80f),
                Color(0xFF5856D6).copy(alpha = 0.75f),
                Color.White.copy(alpha = if (tones.isDark) 0.64f else 0.92f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.88f else 0.98f),
                Color(0xFF38BDF8).copy(alpha = 0.86f),
                Color(0xFFA78BFA).copy(alpha = 0.82f),
                Color.White.copy(alpha = if (tones.isDark) 0.78f else 0.96f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.LIQUID_WATER_GLASS -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.84f else 0.96f),
                Color(0xFF00B4D8).copy(alpha = 0.86f),
                Color(0xFF48CAE4).copy(alpha = 0.84f),
                Color(0xFF90E0EF).copy(alpha = 0.92f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.CLOUD_VEIL_BLUR -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.82f else 0.98f),
                Color(0xFFF472B6).copy(alpha = 0.78f),
                Color(0xFFA78BFA).copy(alpha = 0.80f),
                Color.White.copy(alpha = if (tones.isDark) 0.72f else 0.95f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.CLEAR_TUMBLER_LENS -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.92f else 1.0f),
                Color(0xFFFB7185).copy(alpha = 0.76f),
                Color(0xFF38BDF8).copy(alpha = 0.78f),
                Color.White.copy(alpha = if (tones.isDark) 0.88f else 0.98f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.MOUNTAIN_SPRING_GLASS -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.82f else 0.96f),
                Color(0xFF10B981).copy(alpha = 0.84f),
                Color(0xFF38BDF8).copy(alpha = 0.80f),
                Color(0xFFA7F3D0).copy(alpha = 0.90f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.88f else 0.99f),
                Color(0xFF93C5FD).copy(alpha = if (tones.isDark) 0.72f else 0.88f),
                Color(0xFFF9A8D4).copy(alpha = if (tones.isDark) 0.62f else 0.72f),
                Color.White.copy(alpha = if (tones.isDark) 0.82f else 0.96f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.94f else 1.0f),
                Color(0xFF38BDF8).copy(alpha = if (tones.isDark) 0.88f else 0.78f),
                Color(0xFF67E8F9).copy(alpha = if (tones.isDark) 0.82f else 0.72f),
                Color.White.copy(alpha = if (tones.isDark) 0.90f else 0.98f)
            ),
            start = Offset.Zero,
            end = end
        )
        tones.materialStyle == GlassMaterialStyle.HARMONY_OS_FROST -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.68f else 0.95f),
                Color(0xFF0A59F7).copy(alpha = 0.86f),
                Color(0xFF4E8CFF).copy(alpha = 0.82f),
                Color(0xFF8B7CFF).copy(alpha = 0.80f)
            ),
            start = Offset.Zero,
            end = end
        )
        appearance.frameStyle == FrameStylePreset.GLASS_FROST ||
            tones.materialStyle == GlassMaterialStyle.ICE_CRYSTAL -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tones.isDark) 0.78f else 0.94f),
                tones.primary.copy(alpha = 0.90f),
                tones.secondary.copy(alpha = 0.85f),
                tones.tertiary.copy(alpha = 0.88f)
            ),
            start = Offset.Zero,
            end = end
        )
        else -> Brush.linearGradient(
            colors = listOf(
                tones.primary,
                tones.secondary,
                tones.tertiary,
                tones.primary.copy(alpha = 0.92f)
            ),
            start = Offset.Zero,
            end = end
        )
    }
}

/**
 * Sculpted Multi-Tone Monet Popup Container used by all dialogs, forms, and custom overlays.
 * - Multi-tone Monet gradient border integrated with Popup Glass Theme, Frame Style, Width & Glow.
 * - Multi-tone Monet ambient radial washes (Primary top-left, Secondary top-right, Tertiary bottom-right).
 * - Multi-style Glass Reflection & Frost Sheen honoring [PopupGlassThemePreset] & [GlassMaterialStyle].
 * - Top 3.5.dp luminous multi-tone Monet ribbon.
 * - Silky velvety GPU entrance animation (scale + gentle vertical float + fade).
 * - High-legibility opaque-anchored surface + readable ColorScheme override so text stays razor-sharp.
 */
@Composable
fun MonetPopupContainer(
    modifier: Modifier = Modifier,
    cornerRadiusDp: Dp = 24.dp,
    shape: Shape = RoundedCornerShape(cornerRadiusDp),
    topCornersOnly: Boolean = false,
    animateEntrance: Boolean = true,
    showTopRibbon: Boolean = true,
    appearanceOverride: AppAppearancePreferences? = null,
    content: @Composable () -> Unit
) {
    val appearance = appearanceOverride ?: LocalAppAppearance.current
    val baseScheme = MaterialTheme.colorScheme
    val rawTones = remember(appearance, baseScheme) {
        resolveMonetPopupTones(appearance, baseScheme)
    }
    val colorAnimMs = if (appearance.animationPreset == AnimationPreset.NONE) 0 else 200
    val colorSpec = remember(colorAnimMs) {
        tween<Color>(durationMillis = colorAnimMs, easing = MonetPopupSilkyEasing)
    }
    val animToneP by animateColorAsState(rawTones.primary, colorSpec, label = "popup_tone_p")
    val animToneS by animateColorAsState(rawTones.secondary, colorSpec, label = "popup_tone_s")
    val animToneT by animateColorAsState(rawTones.tertiary, colorSpec, label = "popup_tone_t")
    val tones = rawTones.copy(primary = animToneP, secondary = animToneS, tertiary = animToneT)

    val readableScheme = remember(appearance, baseScheme) {
        buildReadableMonetPopupColorScheme(baseScheme, appearance)
    }

    val tintScale = appearance.popupMonetTintStrength.coerceIn(0.15f, 1f)
    val blurGlowScale = appearance.popupBlurIntensity.coerceIn(0f, 1f)

    val hasCrystalBlur = LocalCrystalBackdropState.current.blurredWallpaper != null

    MaterialTheme(colorScheme = readableScheme) {
        Surface(
            modifier = modifier
                .monetPopupEntranceMotion(
                    enabled = animateEntrance,
                    appearance = appearance,
                    floatDistanceDp = 8.dp,
                    initialScale = 0.962f,
                    enableVerticalFloat = !topCornersOnly
                )
                .then(
                    if (hasCrystalBlur) {
                        Modifier.crystalGlassBackdrop(
                            cornerRadiusDp = cornerRadiusDp,
                            tintColor = readableScheme.surface.copy(alpha = 1f),
                            tintAlpha = if (tones.isDark) 0.80f else 0.86f,
                            drawCrystalRim = true
                        )
                    } else {
                        Modifier.clip(shape)
                    }
                )
                .drawWithCache {
                    val radiusPx = cornerRadiusDp.toPx()
                    val cornerRad = CornerRadius(radiusPx, radiusPx)
                    val w = max(size.width, 1f)
                    val h = max(size.height, 1f)

                    // Pre-build & cache all gradients, strokes, and geometry ONCE per size/theme
                    val baseWash = (if (tones.isDark) 0.09f else 0.055f) * (0.50f + 0.50f * tintScale)
                    val topWashBrush = Brush.radialGradient(
                        colors = listOf(
                            tones.primary.copy(alpha = baseWash.coerceAtMost(0.12f)),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.08f, h * 0.06f),
                        radius = max(w, h) * 0.58f
                    )
                    val bottomWashBrush = Brush.radialGradient(
                        colors = listOf(
                            tones.tertiary.copy(alpha = (baseWash * 0.85f).coerceAtMost(0.11f)),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.92f),
                        radius = max(w, h) * 0.56f
                    )

                    val ribbonH = 3.5.dp.toPx()
                    val ribbonSize = Size(w, ribbonH)
                    val ribbonBrush = if (showTopRibbon) {
                        Brush.horizontalGradient(
                            colors = listOf(tones.primary, tones.secondary, tones.tertiary)
                        )
                    } else null

                    val baseWidthDp = appearance.frameWidthDp.coerceIn(1.2f, 3.5f)
                    val resolvedWidthDp = when (appearance.frameStyle) {
                        FrameStylePreset.NONE -> 1.5f
                        FrameStylePreset.THIN_SOLID -> max(baseWidthDp, 1.6f)
                        FrameStylePreset.BOLD_SOLID -> max(baseWidthDp, 2.6f)
                        FrameStylePreset.NEON_GLOW -> max(baseWidthDp, 2.1f)
                        FrameStylePreset.GRADIENT_LUXE -> max(baseWidthDp, 2.2f)
                        FrameStylePreset.DOUBLE_RING -> max(baseWidthDp, 1.9f)
                        FrameStylePreset.DASHED_TECH -> max(baseWidthDp, 1.9f)
                        FrameStylePreset.GLASS_FROST -> max(baseWidthDp, 2.0f)
                        FrameStylePreset.AUTO -> max(baseWidthDp, 1.9f)
                    }
                    val strokePx = resolvedWidthDp.dp.toPx()
                    val inset = strokePx * 0.5f
                    val outerTopLeft = Offset(inset, inset)
                    val rectSize = Size(max(w - strokePx, 1f), max(h - strokePx, 1f))
                    val frameBrush = resolveMonetPopupFrameBrush(appearance, tones, w, h)
                    val glowAlpha = max(appearance.frameGlowStrength, blurGlowScale * 0.72f).coerceIn(0.18f, 1f)
                    val mainStroke = Stroke(width = strokePx)
                    val neonGlowStroke = Stroke(width = strokePx * 3.4f)
                    val softGlowStroke = Stroke(width = strokePx * 2.6f)

                    val doubleInnerPad = strokePx + 3.dp.toPx()
                    val doubleInnerTopLeft = Offset(doubleInnerPad, doubleInnerPad)
                    val doubleInnerSize = Size(max(w - doubleInnerPad * 2f, 1f), max(h - doubleInnerPad * 2f, 1f))
                    val doubleInnerRadVal = max(radiusPx - 3.dp.toPx(), 0f)
                    val doubleInnerRad = CornerRadius(doubleInnerRadVal, doubleInnerRadVal)
                    val doubleInnerStroke = Stroke(width = max(strokePx * 0.58f, 1f))
                    val doubleInnerBrush = if (appearance.frameStyle == FrameStylePreset.DOUBLE_RING) {
                        Brush.linearGradient(
                            colors = listOf(
                                tones.tertiary.copy(alpha = 0.65f),
                                tones.primary.copy(alpha = 0.48f),
                                tones.secondary.copy(alpha = 0.65f)
                            ),
                            start = Offset(w, 0f),
                            end = Offset(0f, h)
                        )
                    } else null

                    val dashStroke = if (appearance.frameStyle == FrameStylePreset.DASHED_TECH) {
                        Stroke(width = strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 9f), 0f))
                    } else null
                    val dashInnerPad = strokePx + 2.dp.toPx()
                    val dashInnerTopLeft = Offset(dashInnerPad, dashInnerPad)
                    val dashInnerSize = Size(max(w - dashInnerPad * 2f, 1f), max(h - dashInnerPad * 2f, 1f))
                    val dashInnerRadVal = max(radiusPx - 2.dp.toPx(), 0f)
                    val dashInnerRad = CornerRadius(dashInnerRadVal, dashInnerRadVal)
                    val dashInnerStroke = Stroke(width = 1.dp.toPx())

                    val bevelPad = strokePx + 1.dp.toPx()
                    val bevelTopLeft = Offset(bevelPad, bevelPad)
                    val bevelSize = Size(max(w - bevelPad * 2f, 1f), max(h - bevelPad * 2f, 1f))
                    val bevelRadVal = max(radiusPx - 1.dp.toPx(), 0f)
                    val bevelRad = CornerRadius(bevelRadVal, bevelRadVal)
                    val isLiquidOpticPopup = tones.materialStyle.isLiquidGlassOptic
                    val bevelColor = Color.White.copy(
                        alpha = when {
                            isLiquidOpticPopup && tones.isDark -> 0.34f
                            isLiquidOpticPopup -> 0.78f
                            tones.isDark -> 0.14f
                            else -> 0.46f
                        }
                    )
                    val bevelStroke = Stroke(width = (if (isLiquidOpticPopup) 1.25f else 0.85f).dp.toPx())

                    val isTranslucentInteriorPopup = tones.materialStyle.isTrueTranslucentInterior
                    val topGlassSheenBrush = if (isTranslucentInteriorPopup) {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = if (tones.isDark) 0.20f else 0.48f),
                                0.28f to Color.White.copy(alpha = if (tones.isDark) 0.05f else 0.14f),
                                0.78f to Color.Transparent,
                                1.0f to Color.White.copy(alpha = if (tones.isDark) 0.14f else 0.34f)
                            )
                        )
                    } else null

                    onDrawWithContent {
                        // 1) Subtle multi-tone Monet edge tint + translucent optical glass sheen
                        drawRect(brush = topWashBrush)
                        drawRect(brush = bottomWashBrush)
                        if (topGlassSheenBrush != null) {
                            drawRect(brush = topGlassSheenBrush)
                        }

                        // 2) Draw crisp form content
                        drawContent()

                        // 3) Top multi-tone Monet luminous accent ribbon
                        if (ribbonBrush != null) {
                            drawRect(
                                brush = ribbonBrush,
                                topLeft = Offset.Zero,
                                size = ribbonSize
                            )
                        }

                        // 4) Multi-tone Monet Outer Frame Border
                        when (appearance.frameStyle) {
                            FrameStylePreset.NEON_GLOW -> {
                                drawRoundRect(
                                    brush = frameBrush,
                                    topLeft = outerTopLeft,
                                    size = rectSize,
                                    cornerRadius = cornerRad,
                                    alpha = 0.28f * glowAlpha,
                                    style = neonGlowStroke
                                )
                                drawRoundRect(
                                    brush = frameBrush,
                                    topLeft = outerTopLeft,
                                    size = rectSize,
                                    cornerRadius = cornerRad,
                                    style = mainStroke
                                )
                            }
                            FrameStylePreset.DOUBLE_RING -> {
                                drawRoundRect(
                                    brush = frameBrush,
                                    topLeft = outerTopLeft,
                                    size = rectSize,
                                    cornerRadius = cornerRad,
                                    style = mainStroke
                                )
                                if (doubleInnerBrush != null) {
                                    drawRoundRect(
                                        brush = doubleInnerBrush,
                                        topLeft = doubleInnerTopLeft,
                                        size = doubleInnerSize,
                                        cornerRadius = doubleInnerRad,
                                        style = doubleInnerStroke
                                    )
                                }
                            }
                            FrameStylePreset.DASHED_TECH -> {
                                drawRoundRect(
                                    brush = frameBrush,
                                    topLeft = outerTopLeft,
                                    size = rectSize,
                                    cornerRadius = cornerRad,
                                    style = dashStroke ?: mainStroke
                                )
                                drawRoundRect(
                                    brush = frameBrush,
                                    topLeft = dashInnerTopLeft,
                                    size = dashInnerSize,
                                    cornerRadius = dashInnerRad,
                                    alpha = 0.25f,
                                    style = dashInnerStroke
                                )
                            }
                            else -> {
                                if (glowAlpha > 0.18f) {
                                    drawRoundRect(
                                        brush = frameBrush,
                                        topLeft = outerTopLeft,
                                        size = rectSize,
                                        cornerRadius = cornerRad,
                                        alpha = 0.18f * glowAlpha,
                                        style = softGlowStroke
                                    )
                                }
                                drawRoundRect(
                                    brush = frameBrush,
                                    topLeft = outerTopLeft,
                                    size = rectSize,
                                    cornerRadius = cornerRad,
                                    style = mainStroke
                                )
                                drawRoundRect(
                                    color = bevelColor,
                                    topLeft = bevelTopLeft,
                                    size = bevelSize,
                                    cornerRadius = bevelRad,
                                    style = bevelStroke
                                )
                            }
                        }
                    }
                },
            shape = shape,
            color = if (hasCrystalBlur) Color.Transparent else readableScheme.surface,
            contentColor = readableScheme.onSurface,
            tonalElevation = if (hasCrystalBlur || tones.materialStyle.isTrueTranslucentInterior) 0.dp else 2.dp,
            shadowElevation = if (hasCrystalBlur || topCornersOnly || tones.materialStyle.isTrueTranslucentInterior) 0.dp else 14.dp
        ) {
            SyncDialogWindowSecureFlag(LocalScreenSecurityEnabled.current)
            content()
        }
    }
}

/**
 * Broadcasts whether anti-screenshot protection (FLAG_SECURE) is currently active for the screen,
 * so every separate Android Dialog / ModalBottomSheet / DatePicker window also blocks captures.
 */
val LocalScreenSecurityEnabled = compositionLocalOf { false }

private fun findDialogWindow(view: android.view.View): android.view.Window? {
    var parent: android.view.ViewParent? = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) return parent.window
        parent = (parent as? android.view.View)?.parent
    }
    return null
}

private fun applyDialogWindowSecureFlag(view: android.view.View, secure: Boolean) {
    val dialogWindow = findDialogWindow(view) ?: return
    // Disable Android's slow legacy XML dialog window transition so Compose's 120Hz
    // GPU graphicsLayer entrance runs on frame 1 with zero double-fade lag.
    if (dialogWindow.attributes.windowAnimations != 0) {
        runCatching { dialogWindow.setWindowAnimations(0) }
    }
    // Tahap 5: Real frosted window backdrop blur behind popups on Android 12+ (API 31+)
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        runCatching {
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            dialogWindow.attributes.blurBehindRadius = 26
        }
    }
    val currentHasFlag = (dialogWindow.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
    if (secure && !currentHasFlag) {
        dialogWindow.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
    } else if (!secure && currentHasFlag) {
        dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    val decor = dialogWindow.decorView
    val commit = {
        if (decor.isAttachedToWindow) {
            runCatching {
                val attrs = dialogWindow.attributes
                var changed = false
                if (attrs.windowAnimations != 0) {
                    attrs.windowAnimations = 0
                    changed = true
                }
                val newFlags = if (secure) {
                    attrs.flags or WindowManager.LayoutParams.FLAG_SECURE
                } else {
                    attrs.flags and WindowManager.LayoutParams.FLAG_SECURE.inv()
                }
                if (newFlags != attrs.flags) {
                    attrs.flags = newFlags
                    changed = true
                }
                if (changed) {
                    dialogWindow.windowManager?.updateViewLayout(decor, attrs)
                }
            }
        }
    }
    if (decor.isAttachedToWindow) {
        commit()
    } else {
        decor.post { commit() }
    }
}

@Composable
fun SyncDialogWindowSecureFlag(secure: Boolean) {
    val view = LocalView.current
    SideEffect {
        applyDialogWindowSecureFlag(view, secure)
    }
    LaunchedEffect(view, secure) {
        applyDialogWindowSecureFlag(view, secure)
    }
}

/**
 * Drop-in replacement for Material 3 [androidx.compose.material3.AlertDialog] with
 * multi-tone Monet framing, live popup glass theme integration, silky entrance animation,
 * and guaranteed text legibility in Blur & Glass mode.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonetAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape? = null,
    containerColor: Color = Color.Unspecified,
    iconContentColor: Color = Color.Unspecified,
    titleContentColor: Color = Color.Unspecified,
    textContentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 6.dp,
    properties: DialogProperties = DialogProperties()
) {
    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseCorner = (appearance.cornerStyle.baseRadiusDp + 8).coerceIn(14, 30).dp
    val resolvedShape = shape ?: RoundedCornerShape(baseCorner)
    val edgePadModifier = if (properties.usePlatformDefaultWidth) {
        Modifier
    } else {
        Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
    }
    val effectiveProperties = remember(properties, isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else properties.securePolicy,
            usePlatformDefaultWidth = properties.usePlatformDefaultWidth,
            decorFitsSystemWindows = properties.decorFitsSystemWindows
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = effectiveProperties
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        MonetPopupContainer(
            modifier = modifier
                .then(edgePadModifier)
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp),
            cornerRadiusDp = baseCorner,
            shape = resolvedShape
        ) {
            val scheme = MaterialTheme.colorScheme
            val resolvedIconColor = if (iconContentColor != Color.Unspecified) iconContentColor else scheme.primary
            val resolvedTitleColor = if (titleContentColor != Color.Unspecified) titleContentColor else scheme.onSurface
            val resolvedTextColor = if (textContentColor != Color.Unspecified) textContentColor else scheme.onSurfaceVariant

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalContentColor provides resolvedIconColor) {
                            icon()
                        }
                    }
                }

                if (title != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (text != null) 12.dp else 16.dp),
                        contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                    ) {
                        CompositionLocalProvider(LocalContentColor provides resolvedTitleColor) {
                            ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                                title()
                            }
                        }
                    }
                }

                if (text != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        CompositionLocalProvider(LocalContentColor provides resolvedTextColor) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                text()
                            }
                        }
                    }
                }

                // Multi-tone Monet hairline divider separating form body and action buttons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = 0.30f),
                                    scheme.secondary.copy(alpha = 0.30f),
                                    scheme.tertiary.copy(alpha = 0.30f)
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (dismissButton != null) {
                            dismissButton()
                        }
                        confirmButton()
                    }
                }
            }
        }
    }
}

/**
 * Drop-in replacement for Material 3 [androidx.compose.material3.DatePickerDialog] with
 * multi-tone Monet framing and high-legibility colors in Blur & Glass mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonetDatePickerDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    tonalElevation: Dp = 6.dp,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    content: @Composable ColumnScope.() -> Unit
) {
    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseScheme = MaterialTheme.colorScheme
    val readableScheme = remember(appearance, baseScheme) {
        buildReadableMonetPopupColorScheme(baseScheme, appearance)
    }
    val tones = remember(appearance, baseScheme) {
        resolveMonetPopupTones(appearance, baseScheme)
    }
    val effectiveProperties = remember(properties, isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else properties.securePolicy,
            usePlatformDefaultWidth = properties.usePlatformDefaultWidth,
            decorFitsSystemWindows = properties.decorFitsSystemWindows
        )
    }

    MaterialTheme(colorScheme = readableScheme) {
        DatePickerDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier.monetPopupEntranceMotion(
                enabled = true,
                appearance = appearance,
                floatDistanceDp = 8.dp,
                initialScale = 0.962f
            ),
            dismissButton = dismissButton,
            shape = shape,
            tonalElevation = tonalElevation,
            colors = DatePickerDefaults.colors(containerColor = readableScheme.surface),
            properties = effectiveProperties
        ) {
            SyncDialogWindowSecureFlag(isScreenSecure)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(tones.primary, tones.secondary, tones.tertiary)
                        )
                    )
            )
            content()
        }
    }
}
