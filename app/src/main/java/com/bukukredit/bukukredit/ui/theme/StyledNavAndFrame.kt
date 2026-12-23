package com.bukukredit.bukukredit.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.bukukredit.bukukredit.data.preferences.AnimationPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.FrameColorPreset
import com.bukukredit.bukukredit.data.preferences.FrameStylePreset
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import com.bukukredit.bukukredit.data.preferences.NavBarSlideEffectPreset
import com.bukukredit.bukukredit.data.preferences.NavBarStylePreset
import com.bukukredit.bukukredit.data.preferences.NavIndicatorStylePreset

@Immutable
data class StyledNavTabSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val badgeCount: Int = 0,
    val testTag: String = "",
    val onClick: () -> Unit
)

/**
 * Resolves the primary frame/border accent color from [AppAppearancePreferences.frameColorPreset].
 */
fun resolveFrameColor(
    appearance: AppAppearancePreferences,
    colorScheme: ColorScheme
): Color = when (appearance.frameColorPreset) {
    FrameColorPreset.AUTO_THEME -> colorScheme.outlineVariant
    FrameColorPreset.PRIMARY_ACCENT -> colorScheme.primary
    FrameColorPreset.NEON_CYAN -> Color(0xFF00E5FF)
    FrameColorPreset.NEON_MAGENTA -> Color(0xFFFF2E93)
    FrameColorPreset.GOLD_LUXURY -> Color(0xFFFFC107)
    FrameColorPreset.EMERALD_GLOW -> Color(0xFF00E676)
    FrameColorPreset.FROST_WHITE -> Color(0xFFFFFFFF)
    FrameColorPreset.CORAL_SUNSET -> Color(0xFFFF6E40)
    FrameColorPreset.ROYAL_VIOLET -> Color(0xFFB388FF)
    FrameColorPreset.RAINBOW_GRADIENT -> Color(0xFF00E5FF)
}

/**
 * Resolves a rich gradient brush for gradient/neon/glass frame borders.
 */
fun resolveFrameBrush(
    appearance: AppAppearancePreferences,
    colorScheme: ColorScheme
): Brush {
    val accent = resolveFrameColor(appearance, colorScheme)
    return when {
        appearance.frameColorPreset == FrameColorPreset.RAINBOW_GRADIENT -> Brush.linearGradient(
            listOf(
                Color(0xFF00E5FF),
                Color(0xFF7C4DFF),
                Color(0xFFFF2E93),
                Color(0xFFFFC107),
                Color(0xFF00E676)
            )
        )
        appearance.frameStyle == FrameStylePreset.GRADIENT_LUXE -> Brush.linearGradient(
            listOf(
                accent,
                colorScheme.tertiary,
                colorScheme.secondary
            )
        )
        appearance.frameStyle == FrameStylePreset.NEON_GLOW -> Brush.linearGradient(
            listOf(
                accent,
                accent.copy(alpha = 0.55f),
                colorScheme.primary
            )
        )
        appearance.frameStyle == FrameStylePreset.GLASS_FROST -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (0.35f + appearance.glassBorderAlpha * 0.8f).coerceAtMost(0.85f)),
                accent.copy(alpha = (0.20f + appearance.glassBorderAlpha * 0.6f).coerceAtMost(0.65f)),
                Color.White.copy(alpha = 0.14f)
            )
        )
        else -> Brush.linearGradient(listOf(accent, accent))
    }
}

/**
 * GPU-drawn glass surface sheen & special frame decorations (double ring, dashed tech, neon glow, prism rim).
 * Uses [drawWithCache] so all Brushes, Strokes, and PathEffects are allocated ONCE per size/theme change
 * (ZERO per-frame GC allocations, and instant zero-cost pass-through when glass & special frames are off).
 */
fun Modifier.glassAndFrameOverlay(
    appearance: AppAppearancePreferences,
    colorScheme: ColorScheme,
    cornerRadiusDp: Dp = 20.dp,
    topCornersOnly: Boolean = false,
    drawGlassRim: Boolean = true
): Modifier = this.drawWithCache {
    val isGlassActive = appearance.blurRadiusDp > 0f ||
        appearance.themeMode == AppThemeMode.GLASS ||
        appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
        appearance.themeMode == AppThemeMode.GLASS_DARK ||
        appearance.themeMode == AppThemeMode.AURORA_GLASS ||
        appearance.cardStyle == CardStylePreset.GLASS ||
        appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
        appearance.cardStyle == CardStylePreset.GRADIENT_GLASS ||
        appearance.navBarStyle == NavBarStylePreset.GLASS_DOCK
    val reflection = appearance.glassReflectionStrength.coerceIn(0f, 1f)
    val drawGlass = isGlassActive && reflection > 0.02f
    val drawSpecialFrame = appearance.frameStyle == FrameStylePreset.NEON_GLOW ||
        appearance.frameStyle == FrameStylePreset.GRADIENT_LUXE ||
        appearance.frameStyle == FrameStylePreset.DOUBLE_RING ||
        appearance.frameStyle == FrameStylePreset.DASHED_TECH ||
        appearance.frameStyle == FrameStylePreset.GLASS_FROST

    if (!drawGlass && !drawSpecialFrame) {
        return@drawWithCache onDrawWithContent { drawContent() }
    }

    val radiusPx = cornerRadiusDp.toPx()
    val cornerRad = CornerRadius(radiusPx, radiusPx)
    val isDarkSurf = colorScheme.surface.luminance() < 0.5f

    // Pre-cache glass brushes for this exact size & theme
    val glassLayer1: Brush?
    val glassLayer2: Brush?
    val glassRimBrush: Brush?
    val glassRimInset: Float
    val glassRimStroke: Stroke?

    if (drawGlass) {
        when (appearance.glassMaterialStyle) {
            GlassMaterialStyle.WINDOWS_11_ACRYLIC -> {
                glassLayer1 = Brush.verticalGradient(
                    colors = if (isDarkSurf) {
                        listOf(
                            Color(0xFFCCE7FF).copy(alpha = 0.13f * reflection),
                            Color(0xFF202A38).copy(alpha = 0.06f * reflection),
                            Color(0xFF0078D4).copy(alpha = 0.08f * reflection)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.46f * reflection),
                            Color(0xFFEAF4FF).copy(alpha = 0.18f * reflection),
                            Color(0xFFD6E9FA).copy(alpha = 0.12f * reflection)
                        )
                    }
                )
                glassLayer2 = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = (if (isDarkSurf) 0.07f else 0.22f) * reflection),
                        Color.Transparent,
                        Color(0xFF60CDFF).copy(alpha = (if (isDarkSurf) 0.06f else 0.10f) * reflection),
                        Color.Transparent
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimInset = 0.85.dp.toPx()
                glassRimBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.40f else 0.88f) * reflection),
                        0.18f to Color.White.copy(alpha = (if (isDarkSurf) 0.14f else 0.34f) * reflection),
                        0.85f to Color(0xFF0078D4).copy(alpha = (if (isDarkSurf) 0.16f else 0.14f) * reflection),
                        1.0f to Color.Black.copy(alpha = (if (isDarkSurf) 0.32f else 0.14f) * reflection)
                    )
                )
                glassRimStroke = Stroke(width = 1.1.dp.toPx())
            }
            GlassMaterialStyle.IPHONE_VIBRANCY -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.22f else 0.56f) * reflection),
                        0.32f to Color.White.copy(alpha = (if (isDarkSurf) 0.08f else 0.24f) * reflection),
                        0.72f to Color(0xFF5AC8FA).copy(alpha = (if (isDarkSurf) 0.05f else 0.07f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.12f else 0.32f) * reflection)
                    )
                )
                glassLayer2 = null
                glassRimInset = 0.8.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.68f else 0.96f) * reflection),
                        0.28f to Color.White.copy(alpha = (if (isDarkSurf) 0.16f else 0.32f) * reflection),
                        0.55f to Color(0xFF5AC8FA).copy(alpha = (if (isDarkSurf) 0.12f else 0.16f) * reflection),
                        0.82f to Color.White.copy(alpha = (if (isDarkSurf) 0.22f else 0.44f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.48f else 0.78f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.25.dp.toPx())
            }
            GlassMaterialStyle.HARMONY_OS_FROST -> {
                glassLayer1 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.24f else 0.54f) * reflection),
                        0.45f to Color(0xFF4E8CFF).copy(alpha = 0.14f * reflection),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = (size.width * 0.72f).coerceAtLeast(36f)
                )
                glassLayer2 = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF0A59F7).copy(alpha = (if (isDarkSurf) 0.08f else 0.05f) * reflection)
                    ),
                    startY = 0f,
                    endY = size.height
                )
                glassRimInset = 0.9.dp.toPx()
                glassRimBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.52f else 0.90f) * reflection),
                        0.45f to Color(0xFF4E8CFF).copy(alpha = 0.28f * reflection),
                        1.0f to Color(0xFF8B7CFF).copy(alpha = (if (isDarkSurf) 0.22f else 0.18f) * reflection)
                    )
                )
                glassRimStroke = Stroke(width = 1.2.dp.toPx())
            }
            GlassMaterialStyle.STANDARD -> {
                glassLayer1 = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.10f * reflection),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height
                )
                glassLayer2 = null
                glassRimInset = 0f
                glassRimBrush = null
                glassRimStroke = null
            }
            GlassMaterialStyle.GLOSSY_SHEEN -> {
                glassLayer1 = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f * reflection),
                        Color.White.copy(alpha = 0.06f * reflection),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.10f * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.85f, size.height)
                )
                glassLayer2 = null
                glassRimInset = 0f
                glassRimBrush = null
                glassRimStroke = null
            }
            GlassMaterialStyle.SATIN_MATTE -> {
                glassLayer1 = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f * reflection),
                        colorScheme.surface.copy(alpha = 0.08f * reflection),
                        Color.White.copy(alpha = 0.06f * reflection)
                    )
                )
                glassLayer2 = null
                glassRimInset = 0f
                glassRimBrush = null
                glassRimStroke = null
            }
            GlassMaterialStyle.PRISMATIC -> {
                glassLayer1 = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00E5FF).copy(alpha = 0.16f * reflection),
                        Color(0xFFFF2E93).copy(alpha = 0.12f * reflection),
                        Color(0xFFFFC107).copy(alpha = 0.12f * reflection),
                        Color(0xFF00E676).copy(alpha = 0.14f * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassLayer2 = null
                glassRimInset = 0f
                glassRimBrush = null
                glassRimStroke = null
            }
            GlassMaterialStyle.ICE_CRYSTAL -> {
                glassLayer1 = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f * reflection),
                        Color(0xFFB3E5FC).copy(alpha = 0.08f * reflection),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height
                )
                glassLayer2 = null
                glassRimInset = 0f
                glassRimBrush = null
                glassRimStroke = null
            }
            GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.28f else 0.68f) * reflection),
                        0.28f to Color(0xFFBAE6FD).copy(alpha = (if (isDarkSurf) 0.12f else 0.24f) * reflection),
                        0.68f to Color(0xFFC4B5FD).copy(alpha = (if (isDarkSurf) 0.08f else 0.12f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.18f else 0.44f) * reflection)
                    )
                )
                glassLayer2 = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.16f else 0.36f) * reflection),
                        0.32f to Color.Transparent,
                        0.66f to Color(0xFF38BDF8).copy(alpha = (if (isDarkSurf) 0.10f else 0.12f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.12f else 0.28f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimInset = 0.75.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.84f else 0.98f) * reflection),
                        0.24f to Color(0xFF7DD3FC).copy(alpha = (if (isDarkSurf) 0.42f else 0.56f) * reflection),
                        0.52f to Color.White.copy(alpha = (if (isDarkSurf) 0.22f else 0.48f) * reflection),
                        0.78f to Color(0xFFC4B5FD).copy(alpha = (if (isDarkSurf) 0.36f else 0.44f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.74f else 0.94f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.35.dp.toPx())
            }
            GlassMaterialStyle.LIQUID_WATER_GLASS -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFE0F7FF).copy(alpha = (if (isDarkSurf) 0.26f else 0.62f) * reflection),
                        0.34f to Color(0xFF38BDF8).copy(alpha = (if (isDarkSurf) 0.12f else 0.18f) * reflection),
                        0.74f to Color(0xFF00B4D8).copy(alpha = (if (isDarkSurf) 0.10f else 0.12f) * reflection),
                        1.0f to Color(0xFFCAF0F8).copy(alpha = (if (isDarkSurf) 0.18f else 0.42f) * reflection)
                    )
                )
                glassLayer2 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.20f else 0.46f) * reflection),
                        0.55f to Color(0xFF90E0EF).copy(alpha = (if (isDarkSurf) 0.08f else 0.14f) * reflection),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(size.width * 0.26f, size.height * 0.12f),
                    radius = (size.width * 0.68f).coerceAtLeast(32f)
                )
                glassRimInset = 0.8.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.80f else 0.96f) * reflection),
                        0.32f to Color(0xFF48CAE4).copy(alpha = (if (isDarkSurf) 0.48f else 0.54f) * reflection),
                        0.68f to Color(0xFF90E0EF).copy(alpha = (if (isDarkSurf) 0.32f else 0.46f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.68f else 0.90f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.3.dp.toPx())
            }
            GlassMaterialStyle.CLOUD_VEIL_BLUR -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.24f else 0.72f) * reflection),
                        0.40f to Color(0xFFF5D0FE).copy(alpha = (if (isDarkSurf) 0.12f else 0.24f) * reflection),
                        0.76f to Color(0xFFE0E7FF).copy(alpha = (if (isDarkSurf) 0.09f else 0.20f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.16f else 0.52f) * reflection)
                    )
                )
                glassLayer2 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFF9A8D4).copy(alpha = (if (isDarkSurf) 0.16f else 0.22f) * reflection),
                        0.60f to Color(0xFFC4B5FD).copy(alpha = (if (isDarkSurf) 0.08f else 0.12f) * reflection),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(size.width * 0.72f, size.height * 0.28f),
                    radius = (size.width * 0.76f).coerceAtLeast(36f)
                )
                glassRimInset = 0.8.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.76f else 0.98f) * reflection),
                        0.36f to Color(0xFFF9A8D4).copy(alpha = (if (isDarkSurf) 0.36f else 0.44f) * reflection),
                        0.70f to Color(0xFFC4B5FD).copy(alpha = (if (isDarkSurf) 0.32f else 0.40f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.66f else 0.92f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.25.dp.toPx())
            }
            GlassMaterialStyle.CLEAR_TUMBLER_LENS -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.32f else 0.74f) * reflection),
                        0.18f to Color.White.copy(alpha = (if (isDarkSurf) 0.08f else 0.22f) * reflection),
                        0.78f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.22f else 0.56f) * reflection)
                    )
                )
                glassLayer2 = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.14f else 0.30f) * reflection),
                        0.45f to Color.Transparent,
                        0.82f to Color(0xFFFDE68A).copy(alpha = (if (isDarkSurf) 0.08f else 0.14f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.16f else 0.34f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimInset = 0.7.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.90f else 1.0f) * reflection),
                        0.26f to Color.White.copy(alpha = (if (isDarkSurf) 0.30f else 0.52f) * reflection),
                        0.55f to Color(0xFF7DD3FC).copy(alpha = (if (isDarkSurf) 0.24f else 0.32f) * reflection),
                        0.82f to Color.White.copy(alpha = (if (isDarkSurf) 0.44f else 0.68f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.84f else 0.98f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.4.dp.toPx())
            }
            GlassMaterialStyle.MOUNTAIN_SPRING_GLASS -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFECFDF5).copy(alpha = (if (isDarkSurf) 0.24f else 0.64f) * reflection),
                        0.36f to Color(0xFF6EE7B7).copy(alpha = (if (isDarkSurf) 0.11f else 0.18f) * reflection),
                        0.74f to Color(0xFF38BDF8).copy(alpha = (if (isDarkSurf) 0.09f else 0.12f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.16f else 0.40f) * reflection)
                    )
                )
                glassLayer2 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.18f else 0.42f) * reflection),
                        0.58f to Color(0xFFA7F3D0).copy(alpha = (if (isDarkSurf) 0.09f else 0.16f) * reflection),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = (size.width * 0.70f).coerceAtLeast(32f)
                )
                glassRimInset = 0.8.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.78f else 0.96f) * reflection),
                        0.34f to Color(0xFF6EE7B7).copy(alpha = (if (isDarkSurf) 0.42f else 0.50f) * reflection),
                        0.70f to Color(0xFF7DD3FC).copy(alpha = (if (isDarkSurf) 0.34f else 0.42f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.70f else 0.90f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.3.dp.toPx())
            }
            GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.24f else 0.70f) * reflection),
                        0.32f to Color(0xFFBAE6FD).copy(alpha = (if (isDarkSurf) 0.14f else 0.28f) * reflection),
                        0.70f to Color(0xFFFBCFE8).copy(alpha = (if (isDarkSurf) 0.10f else 0.22f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.18f else 0.54f) * reflection)
                    )
                )
                glassLayer2 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFF9A8D4).copy(alpha = (if (isDarkSurf) 0.16f else 0.24f) * reflection),
                        0.56f to Color(0xFF93C5FD).copy(alpha = (if (isDarkSurf) 0.10f else 0.16f) * reflection),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(size.width * 0.62f, size.height * 0.42f),
                    radius = (size.width * 0.78f).coerceAtLeast(36f)
                )
                glassRimInset = 0.75.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.86f else 0.99f) * reflection),
                        0.28f to Color(0xFF93C5FD).copy(alpha = (if (isDarkSurf) 0.48f else 0.56f) * reflection),
                        0.58f to Color.White.copy(alpha = (if (isDarkSurf) 0.34f else 0.60f) * reflection),
                        0.82f to Color(0xFFF9A8D4).copy(alpha = (if (isDarkSurf) 0.40f else 0.46f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.80f else 0.96f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.35.dp.toPx())
            }
            GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> {
                glassLayer1 = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.30f else 0.62f) * reflection),
                        0.16f to Color.White.copy(alpha = (if (isDarkSurf) 0.08f else 0.16f) * reflection),
                        0.82f to Color.Transparent,
                        1.0f to Color(0xFF38BDF8).copy(alpha = (if (isDarkSurf) 0.24f else 0.22f) * reflection)
                    )
                )
                glassLayer2 = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.16f else 0.28f) * reflection),
                        0.42f to Color.Transparent,
                        0.78f to Color(0xFF38BDF8).copy(alpha = (if (isDarkSurf) 0.14f else 0.12f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.22f else 0.38f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimInset = 0.70.dp.toPx()
                glassRimBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.94f else 1.0f) * reflection),
                        0.26f to Color(0xFF38BDF8).copy(alpha = (if (isDarkSurf) 0.78f else 0.52f) * reflection),
                        0.54f to Color.White.copy(alpha = (if (isDarkSurf) 0.42f else 0.66f) * reflection),
                        0.80f to Color(0xFF22D3EE).copy(alpha = (if (isDarkSurf) 0.72f else 0.46f) * reflection),
                        1.0f to Color.White.copy(alpha = (if (isDarkSurf) 0.90f else 0.98f) * reflection)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                glassRimStroke = Stroke(width = 1.45.dp.toPx())
            }
        }
    } else {
        glassLayer1 = null
        glassLayer2 = null
        glassRimInset = 0f
        glassRimBrush = null
        glassRimStroke = null
    }

    val glassRimTopLeft = Offset(glassRimInset, glassRimInset)
    val glassRimSize = Size(
        (size.width - glassRimInset * 2f).coerceAtLeast(1f),
        (size.height - glassRimInset * 2f).coerceAtLeast(1f)
    )
    val glassRimCorner = CornerRadius(
        (radiusPx - glassRimInset).coerceAtLeast(0f),
        (radiusPx - glassRimInset).coerceAtLeast(0f)
    )

    // Pre-cache special frame decorations
    val strokePx = appearance.frameWidthDp.coerceIn(0.5f, 3.5f).dp.toPx()
    val glowAlpha = appearance.frameGlowStrength.coerceIn(0f, 1f)
    val frameColor = if (drawSpecialFrame) resolveFrameColor(appearance, colorScheme) else Color.Transparent
    val frameBrush = if (drawSpecialFrame) resolveFrameBrush(appearance, colorScheme) else null
    val inset = strokePx * 0.5f
    val frameTopLeft = Offset(inset, inset)
    val rectSize = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f))
    val baseStroke = Stroke(width = strokePx)
    val neonGlowStroke = Stroke(width = strokePx * 3.4f)
    val luxeStroke = Stroke(width = strokePx.coerceAtLeast(1.5.dp.toPx()))
    val dashStroke = if (appearance.frameStyle == FrameStylePreset.DASHED_TECH) {
        Stroke(width = strokePx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f))
    } else null
    val innerPad = strokePx + 2.5.dp.toPx()
    val innerTopLeft = Offset(innerPad, innerPad)
    val innerSize = Size((size.width - innerPad * 2f).coerceAtLeast(1f), (size.height - innerPad * 2f).coerceAtLeast(1f))
    val innerCorner = CornerRadius((radiusPx - 2.dp.toPx()).coerceAtLeast(0f), (radiusPx - 2.dp.toPx()).coerceAtLeast(0f))
    val innerStroke = Stroke(width = (strokePx * 0.7f).coerceAtLeast(1f))

    onDrawWithContent {
        drawContent()

        if (glassLayer1 != null) {
            drawRoundRect(brush = glassLayer1, cornerRadius = cornerRad)
        }
        if (glassLayer2 != null) {
            drawRoundRect(brush = glassLayer2, cornerRadius = cornerRad)
        }
        if (drawGlassRim && glassRimBrush != null && glassRimStroke != null) {
            drawRoundRect(
                brush = glassRimBrush,
                topLeft = glassRimTopLeft,
                size = glassRimSize,
                cornerRadius = glassRimCorner,
                style = glassRimStroke
            )
        }

        if (drawSpecialFrame && frameBrush != null) {
            when (appearance.frameStyle) {
                FrameStylePreset.NEON_GLOW -> {
                    if (glowAlpha > 0.02f) {
                        drawRoundRect(
                            color = frameColor.copy(alpha = 0.24f * glowAlpha),
                            topLeft = frameTopLeft,
                            size = rectSize,
                            cornerRadius = cornerRad,
                            style = neonGlowStroke
                        )
                    }
                    drawRoundRect(
                        brush = frameBrush,
                        topLeft = frameTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRad,
                        style = baseStroke
                    )
                }
                FrameStylePreset.GRADIENT_LUXE -> {
                    drawRoundRect(
                        brush = frameBrush,
                        topLeft = frameTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRad,
                        style = luxeStroke
                    )
                }
                FrameStylePreset.DOUBLE_RING -> {
                    drawRoundRect(
                        color = frameColor.copy(alpha = (0.65f + glowAlpha * 0.3f).coerceAtMost(1f)),
                        topLeft = frameTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRad,
                        style = baseStroke
                    )
                    drawRoundRect(
                        color = frameColor.copy(alpha = 0.36f),
                        topLeft = innerTopLeft,
                        size = innerSize,
                        cornerRadius = innerCorner,
                        style = innerStroke
                    )
                }
                FrameStylePreset.DASHED_TECH -> {
                    if (dashStroke != null) {
                        drawRoundRect(
                            color = frameColor.copy(alpha = (0.72f + glowAlpha * 0.25f).coerceAtMost(1f)),
                            topLeft = frameTopLeft,
                            size = rectSize,
                            cornerRadius = cornerRad,
                            style = dashStroke
                        )
                    }
                }
                FrameStylePreset.GLASS_FROST -> {
                    drawRoundRect(
                        brush = frameBrush,
                        topLeft = frameTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRad,
                        style = baseStroke
                    )
                }
            }
        }
    }
}

/**
 * Exact bottom overlay clearance so full-screen scrollable content never gets covered by the bottom bar.
 */
fun bottomBarOverlayClearanceFor(navBarStyle: NavBarStylePreset): Dp = when (navBarStyle) {
    NavBarStylePreset.FLOATING_PILL,
    NavBarStylePreset.GLASS_DOCK,
    NavBarStylePreset.NEON_FLOATING,
    NavBarStylePreset.SPLIT_ISLAND -> 76.dp
    NavBarStylePreset.COMPACT_ICONS -> 64.dp
    NavBarStylePreset.STANDARD,
    NavBarStylePreset.TOP_ACCENT_BAR,
    NavBarStylePreset.ROUNDED_TOP -> 72.dp
}

/**
 * Tahap 3: Clearance automatically follows symmetrical+curved auto-floating vs non-floating docked mode.
 * Returns the exact visible top edge of the bottom navigation dock so screen padding (+12.dp ≈ 2mm) is uniform.
 */
fun bottomBarOverlayClearanceFor(appearance: AppAppearancePreferences): Dp = when {
    appearance.isAutoFloatingNavDock -> 76.dp
    appearance.navBarStyle == NavBarStylePreset.COMPACT_ICONS -> 64.dp
    else -> 72.dp
}

/**
 * Resolves the canonical opaque base RGB color for the bottom navigation dock (and unified app background)
 * so the app backdrop, drawer sheet, and bottom navigation dock always share the exact same base hue/tone.
 */
fun resolveBottomNavDockBaseColor(
    appearance: AppAppearancePreferences,
    baseSurfaceContainer: Color,
    isDarkDock: Boolean
): Color {
    val opaqueBase = baseSurfaceContainer.copy(alpha = 1f)
    return when (appearance.glassMaterialStyle) {
        GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF1A2238) else Color(0xFFFAF4FC),
            0.70f
        )
        GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF061E2B) else Color(0xFFFFFFFF),
            0.76f
        )
        GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF10253A) else Color(0xFFF6FBFF),
            0.66f
        )
        GlassMaterialStyle.LIQUID_WATER_GLASS -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF0A2434) else Color(0xFFF0FAFF),
            0.64f
        )
        GlassMaterialStyle.CLOUD_VEIL_BLUR -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF1E1730) else Color(0xFFFEF7FF),
            0.68f
        )
        GlassMaterialStyle.CLEAR_TUMBLER_LENS -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF171F2C) else Color(0xFFFFFFFF),
            0.72f
        )
        GlassMaterialStyle.MOUNTAIN_SPRING_GLASS -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF0A2621) else Color(0xFFF2FDF8),
            0.64f
        )
        GlassMaterialStyle.WINDOWS_11_ACRYLIC -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF202834) else Color(0xFFF3F8FD),
            0.52f
        )
        GlassMaterialStyle.IPHONE_VIBRANCY -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF1C1C22) else Color(0xFFFCFDFF),
            0.60f
        )
        GlassMaterialStyle.HARMONY_OS_FROST -> lerp(
            opaqueBase,
            if (isDarkDock) Color(0xFF141C2E) else Color(0xFFF4F7FE),
            0.55f
        )
        else -> opaqueBase
    }
}

/**
 * Unified, deeply customizable Bottom Navigation Bar honoring ALL 8 [NavBarStylePreset]s,
 * Tahap 3 automatic floating/docked rule (`navDockSymmetrical && navDockCurved`),
 * [FrameStylePreset], [FrameColorPreset], [GlassMaterialStyle], blur transparency, and [TactileNavItem].
 */
@Composable
fun StyledBottomNavBar(
    tabs: List<StyledNavTabSpec>,
    appearance: AppAppearancePreferences = LocalAppAppearance.current,
    baseContainerColor: Color = MaterialTheme.colorScheme.background,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val shouldFloat = appearance.isAutoFloatingNavDock
    val isGlassNav = appearance.blurNavBarEnabled && (
        appearance.blurRadiusDp > 0f ||
            appearance.themeMode == AppThemeMode.GLASS ||
            appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
            appearance.themeMode == AppThemeMode.GLASS_DARK ||
            appearance.themeMode == AppThemeMode.AURORA_GLASS ||
            appearance.cardStyle == CardStylePreset.GLASS ||
            appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
            appearance.cardStyle == CardStylePreset.GRADIENT_GLASS ||
            appearance.navBarStyle == NavBarStylePreset.GLASS_DOCK
        )
    val navAlpha = when {
        appearance.glassMaterialStyle == GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS ->
            appearance.glassSurfaceAlpha.coerceIn(0.38f, 0.54f)
        appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS ->
            appearance.glassSurfaceAlpha.coerceIn(0.50f, 0.68f)
        appearance.glassMaterialStyle == GlassMaterialStyle.CLEAR_TUMBLER_LENS ->
            appearance.glassSurfaceAlpha.coerceIn(0.42f, 0.64f)
        appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_CRYSTAL_OPTIC ->
            appearance.glassSurfaceAlpha.coerceIn(0.46f, 0.68f)
        appearance.glassMaterialStyle == GlassMaterialStyle.LIQUID_WATER_GLASS ->
            appearance.glassSurfaceAlpha.coerceIn(0.48f, 0.70f)
        appearance.glassMaterialStyle == GlassMaterialStyle.CLOUD_VEIL_BLUR ->
            appearance.glassSurfaceAlpha.coerceIn(0.54f, 0.74f)
        appearance.glassMaterialStyle == GlassMaterialStyle.MOUNTAIN_SPRING_GLASS ->
            appearance.glassSurfaceAlpha.coerceIn(0.48f, 0.70f)
        appearance.glassMaterialStyle == GlassMaterialStyle.IPHONE_VIBRANCY ->
            appearance.glassSurfaceAlpha.coerceIn(0.50f, 0.76f)
        appearance.glassMaterialStyle == GlassMaterialStyle.WINDOWS_11_ACRYLIC ->
            appearance.glassSurfaceAlpha.coerceIn(0.58f, 0.82f)
        appearance.glassMaterialStyle == GlassMaterialStyle.HARMONY_OS_FROST ->
            appearance.glassSurfaceAlpha.coerceIn(0.56f, 0.80f)
        appearance.navBarStyle == NavBarStylePreset.GLASS_DOCK ->
            appearance.glassSurfaceAlpha.coerceIn(0.36f, 0.80f)
        isGlassNav ->
            appearance.glassSurfaceAlpha.coerceIn(0.42f, 0.94f)
        else -> 0.96f
    }
    // `colorScheme.background` is already resolved from `resolveBottomNavDockBaseColor(...)` in Theme.kt,
    // so the dock and app background always share the exact same base RGB color.
    val osDockBase = baseContainerColor.copy(alpha = 1f)
    val resolvedContainer = osDockBase.copy(alpha = navAlpha)
    val frameColor = resolveFrameColor(appearance, colorScheme)
    val frameWidth = appearance.frameWidthDp.coerceIn(0.5f, 3.5f).dp
    val navElevation = appearance.navBarElevationDp.coerceIn(0f, 16f).dp
    val selectedIndex = tabs.indexOfFirst { it.selected }.coerceAtLeast(0)

    fun resolveBarBorder(defaultAlpha: Float): BorderStroke? = when (appearance.frameStyle) {
        FrameStylePreset.NONE -> null
        FrameStylePreset.THIN_SOLID -> BorderStroke(1.dp, frameColor.copy(alpha = 0.72f))
        FrameStylePreset.BOLD_SOLID -> BorderStroke(frameWidth.coerceAtLeast(2.dp), frameColor.copy(alpha = 0.88f))
        FrameStylePreset.NEON_GLOW,
        FrameStylePreset.GRADIENT_LUXE,
        FrameStylePreset.DOUBLE_RING,
        FrameStylePreset.DASHED_TECH,
        FrameStylePreset.GLASS_FROST -> null // Drawn with richer GPU brush/glow via glassAndFrameOverlay
        FrameStylePreset.AUTO -> when (appearance.navBarStyle) {
            NavBarStylePreset.NEON_FLOATING ->
                BorderStroke(1.8.dp, if (appearance.frameColorPreset == FrameColorPreset.AUTO_THEME) colorScheme.primary else frameColor)
            NavBarStylePreset.GLASS_DOCK ->
                BorderStroke(1.dp, Color.White.copy(alpha = (0.22f + appearance.glassBorderAlpha * 0.8f).coerceAtMost(0.68f)))
            NavBarStylePreset.FLOATING_PILL,
            NavBarStylePreset.SPLIT_ISLAND,
            NavBarStylePreset.ROUNDED_TOP ->
                BorderStroke(1.dp, frameColor.copy(alpha = defaultAlpha))
            else ->
                if (appearance.frameColorPreset != FrameColorPreset.AUTO_THEME) {
                    BorderStroke(frameWidth, frameColor.copy(alpha = 0.65f))
                } else null
        }
    }

    val lightNavElevation = navElevation.coerceAtMost(4.dp)

    // Tahap 3 Auto-Floating vs Auto-Docked Rule:
    // Symmetrical AND curved -> automatically FLOATING with balanced outer margins and full curved pill/island silhouette.
    // Non-symmetrical OR non-curved -> automatically DOCKED flush edge-to-edge at bottom (non-floating).
    if (shouldFloat) {
        val floatingCornerDp = when (appearance.navBarStyle) {
            NavBarStylePreset.FLOATING_PILL -> 34.dp
            NavBarStylePreset.NEON_FLOATING -> 30.dp
            NavBarStylePreset.GLASS_DOCK -> 26.dp
            NavBarStylePreset.SPLIT_ISLAND -> 22.dp
            else -> 28.dp
        }
        val floatingHorizontalMargin = when (appearance.navBarStyle) {
            NavBarStylePreset.SPLIT_ISLAND -> 18.dp
            NavBarStylePreset.GLASS_DOCK -> 10.dp
            else -> 12.dp
        }
        val effectiveOverlayAppearance = remember(appearance) {
            when (appearance.navBarStyle) {
                NavBarStylePreset.GLASS_DOCK -> appearance.copy(
                    glassReflectionStrength = appearance.glassReflectionStrength.coerceAtLeast(0.45f)
                )
                NavBarStylePreset.NEON_FLOATING -> if (appearance.frameStyle == FrameStylePreset.AUTO) {
                    appearance.copy(
                        frameStyle = FrameStylePreset.NEON_GLOW,
                        frameGlowStrength = appearance.frameGlowStrength.coerceAtLeast(0.70f)
                    )
                } else appearance
                else -> appearance
            }
        }
        val rowHeight = if (appearance.navBarStyle == NavBarStylePreset.SPLIT_ISLAND) 68.dp else 70.dp
        val rowHorizPad = if (appearance.navBarStyle == NavBarStylePreset.SPLIT_ISLAND) 6.dp else 4.dp
        val borderAlpha = when (appearance.navBarStyle) {
            NavBarStylePreset.NEON_FLOATING -> 0.85f
            NavBarStylePreset.GLASS_DOCK -> 0.45f
            else -> 0.60f
        }
        val navTonalElev = if (isGlassNav || navAlpha < 0.92f) 0.dp else lightNavElevation
        val navShadowElev = if (isGlassNav || navAlpha < 0.92f) 0.dp else lightNavElevation

        val isLiquidOptic = appearance.glassMaterialStyle.isLiquidGlassOptic
        val useCrystalNavBlur = appearance.blurNavBarEnabled &&
            LocalCrystalBackdropState.current.blurredWallpaper != null
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = floatingHorizontalMargin, vertical = 6.dp)
        ) {
            Surface(
                color = if (useCrystalNavBlur) Color.Transparent else resolvedContainer,
                shape = RoundedCornerShape(floatingCornerDp),
                tonalElevation = if (useCrystalNavBlur) 0.dp else navTonalElev,
                shadowElevation = if (useCrystalNavBlur) 0.dp else navShadowElev,
                border = if (useCrystalNavBlur || isLiquidOptic) null else resolveBarBorder(borderAlpha),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useCrystalNavBlur) {
                            Modifier.crystalGlassBackdrop(
                                cornerRadiusDp = floatingCornerDp,
                                drawCrystalRim = true
                            )
                        } else {
                            Modifier.glassAndFrameOverlay(
                                appearance = effectiveOverlayAppearance,
                                colorScheme = colorScheme,
                                cornerRadiusDp = floatingCornerDp,
                                drawGlassRim = isLiquidOptic
                            )
                        }
                    )
            ) {
                StyledNavItemsRow(
                    tabs = tabs,
                    selectedIndex = selectedIndex,
                    appearance = appearance,
                    colorScheme = colorScheme,
                    frameColor = frameColor,
                    heightDp = rowHeight,
                    horizontalPad = rowHorizPad,
                    topAccentRailColor = null
                )
            }
        }
    } else {
        // Non-symmetrical or non-curved dock -> automatically anchored flush to bottom (non-floating)
        val topCurvedOnly = appearance.navDockCurved && !appearance.navDockSymmetrical
        val dockedShape = if (topCurvedOnly) {
            RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        } else {
            RoundedCornerShape(0.dp)
        }
        val dockedCornerDp = if (topCurvedOnly) 26.dp else 0.dp
        val rowHeight = if (appearance.navBarStyle == NavBarStylePreset.COMPACT_ICONS) 64.dp else 72.dp
        val rowHorizPad = if (appearance.navBarStyle == NavBarStylePreset.COMPACT_ICONS) 2.dp else 4.dp
        val suppressFlatGlassLine = isGlassNav || navAlpha < 0.92f
        val useCrystalNavBlur = appearance.blurNavBarEnabled &&
            LocalCrystalBackdropState.current.blurredWallpaper != null
        val dockedBorder = if (useCrystalNavBlur || (!topCurvedOnly && suppressFlatGlassLine)) null else resolveBarBorder(0.45f)

        Surface(
            color = if (useCrystalNavBlur) Color.Transparent else resolvedContainer,
            shape = dockedShape,
            tonalElevation = if (useCrystalNavBlur || suppressFlatGlassLine) 0.dp else (navElevation * 0.5f).coerceAtMost(4.dp),
            shadowElevation = if (!useCrystalNavBlur && topCurvedOnly && !suppressFlatGlassLine) lightNavElevation else 0.dp,
            border = dockedBorder,
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (useCrystalNavBlur) {
                        Modifier.crystalGlassBackdrop(
                            cornerRadiusDp = dockedCornerDp,
                            drawCrystalRim = true
                        )
                    } else {
                        Modifier.glassAndFrameOverlay(
                            appearance = appearance,
                            colorScheme = colorScheme,
                            cornerRadiusDp = dockedCornerDp,
                            topCornersOnly = topCurvedOnly,
                            drawGlassRim = false
                        )
                    }
                )
        ) {
            StyledNavItemsRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                appearance = appearance,
                colorScheme = colorScheme,
                frameColor = frameColor,
                heightDp = rowHeight,
                horizontalPad = rowHorizPad,
                topAccentRailColor = null
            )
        }
    }
}

/**
 * Top-level skippable navigation items row with cleanly separated animations:
 * - **Tap (Ketuk):** Snaps directly onto the tapped tab and plays a crisp in-place bloom/pop animation
 *   with ZERO horizontal sliding across intermediate tabs.
 * - **Drag/Swipe (Geser):** Tracks the finger 1:1 synchronously with elastic stretch, kinetic slide
 *   accent, magnetic icon wave, and soft spring settle upon release.
 */
@Composable
private fun StyledNavItemsRow(
    tabs: List<StyledNavTabSpec>,
    selectedIndex: Int,
    appearance: AppAppearancePreferences,
    colorScheme: ColorScheme,
    frameColor: Color,
    heightDp: Dp,
    horizontalPad: Dp = 4.dp,
    topAccentRailColor: Color? = null
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val latestTabs by rememberUpdatedState(tabs)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestSlideEffect by rememberUpdatedState(appearance.navSlideEffect)
    val latestIndicatorStyle by rememberUpdatedState(appearance.navIndicatorStyle)
    val latestHapticEnabled by rememberUpdatedState(appearance.hapticFeedbackEnabled)
    val latestAnimPreset by rememberUpdatedState(appearance.animationPreset)
    val flickThresholdPx = with(density) { 12f.dp.toPx() }
    val velvetEasing = remember { CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f) }

    val slideAccent = if (appearance.frameColorPreset == FrameColorPreset.AUTO_THEME) {
        colorScheme.primary
    } else {
        frameColor
    }
    val activeFillColor = colorScheme.primaryContainer
    val slideSecondary = colorScheme.secondary
    val slideTertiary = colorScheme.tertiary
    val indicatorStrokeDp = appearance.frameWidthDp.coerceIn(0.8f, 3.2f)
    val indicatorGlowStrength = appearance.frameGlowStrength.coerceIn(0f, 1f)

    // Draw/GraphicsLayer-only states: NEVER read during composition -> ZERO recompositions while animating!
    val rowWidthPxState = remember { mutableIntStateOf(0) }
    val indicatorSlot = remember { Animatable(selectedIndex.toFloat()) }
    // Dedicated in-place tap bloom animations (used ONLY on tap — never horizontal slide!)
    val tapPopScale = remember { Animatable(1f) }
    val tapPopAlpha = remember { Animatable(1f) }
    // Synchronous 0-allocation drag slot written directly on touch MOVE (NaN when not actively dragging)
    val dragSlotOverride = remember { mutableFloatStateOf(Float.NaN) }
    val liveSlideVel = remember { mutableFloatStateOf(0f) }
    val liveRippleOriginX = remember { mutableFloatStateOf(0f) }
    val isDraggingRef = remember { BooleanArray(1) }
    val isDragGlideRunningRef = remember { BooleanArray(1) }
    val wasLastChangeFromDragRef = remember { BooleanArray(1) }

    val slidePresence = remember { Animatable(0f) }
    val rippleWave = remember { Animatable(1f) }
    val glideJobHolder = remember { arrayOfNulls<Job>(1) }
    val presenceJobHolder = remember { arrayOfNulls<Job>(1) }
    val rippleJobHolder = remember { arrayOfNulls<Job>(1) }

    // Separated TAP sync: indicator snaps synchronously on draw with ZERO scale/alpha delay!
    LaunchedEffect(selectedIndex, tabs.size) {
        if (tabs.isEmpty()) return@LaunchedEffect
        val clampedIdx = selectedIndex.coerceIn(0, tabs.lastIndex)
        if (isDraggingRef[0]) return@LaunchedEffect

        if (wasLastChangeFromDragRef[0]) {
            wasLastChangeFromDragRef[0] = false
            return@LaunchedEffect
        }

        glideJobHolder[0]?.cancel()
        isDragGlideRunningRef[0] = false
        liveSlideVel.floatValue = 0f
        indicatorSlot.snapTo(clampedIdx.toFloat())
        tapPopAlpha.snapTo(1f)
        val bloomMs = 70
        val bloomStart = 0.90f
        if (latestAnimPreset == AnimationPreset.NONE || bloomMs <= 0 || bloomStart >= 0.995f) {
            tapPopScale.snapTo(1f)
        } else {
            tapPopScale.snapTo(bloomStart)
            tapPopScale.animateTo(1f, tween(durationMillis = bloomMs, easing = velvetEasing))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp)
            .padding(horizontal = horizontalPad)
            .onSizeChanged { if (it.width != rowWidthPxState.intValue) rowWidthPxState.intValue = it.width }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val currentTabsAtDown = latestTabs
                    if (currentTabsAtDown.size <= 1) {
                        return@awaitEachGesture
                    }

                    var totalDragX = 0f
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        change.consume()
                        totalDragX += over
                    }
                    if (drag != null) {
                        DisplayRefreshCoordinator.pulseInteractionBoost()
                        isDraggingRef[0] = true
                        isDragGlideRunningRef[0] = false
                        glideJobHolder[0]?.cancel()
                        coroutineScope.launch {
                            tapPopScale.snapTo(1f)
                            tapPopAlpha.snapTo(1f)
                        }

                        val currentTabs = latestTabs
                        val maxW = size.width.toFloat().coerceAtLeast(1f)
                        val dragStartIndex = latestSelectedIndex.coerceIn(0, currentTabs.lastIndex)
                        var hoveredIndex = dragStartIndex
                        val initialSlotW = maxW / currentTabs.size.toFloat()
                        val startX = drag.position.x.coerceIn(0f, maxW)
                        val startSlot = ((startX / initialSlotW) - 0.5f).coerceIn(0f, currentTabs.lastIndex.toFloat())

                        // Lock immediately 1:1 to finger position synchronously — ZERO coroutine churn, ZERO trailing lag!
                        liveSlideVel.floatValue = 0f
                        dragSlotOverride.floatValue = startSlot

                        presenceJobHolder[0]?.cancel()
                        presenceJobHolder[0] = coroutineScope.launch {
                            slidePresence.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 70, easing = velvetEasing)
                            )
                        }

                        fun triggerCrossingFeedback(targetIdx: Int, slotWidth: Float) {
                            if (latestHapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (latestSlideEffect == NavBarSlideEffectPreset.WATER_RIPPLE) {
                                liveRippleOriginX.floatValue = (targetIdx + 0.5f) * slotWidth
                                rippleJobHolder[0]?.cancel()
                                rippleJobHolder[0] = coroutineScope.launch {
                                    rippleWave.snapTo(0f)
                                    rippleWave.animateTo(1f, tween(240, easing = velvetEasing))
                                }
                            }
                        }

                        val initialIdx = (startX / initialSlotW).toInt().coerceIn(0, currentTabs.lastIndex)
                        if (initialIdx != hoveredIndex) {
                            hoveredIndex = initialIdx
                            triggerCrossingFeedback(initialIdx, initialSlotW)
                        }

                        var smoothedDx = 0f
                        val completed = horizontalDrag(drag.id) { change ->
                            val dx = change.position.x - change.previousPosition.x
                            change.consume()
                            totalDragX += dx
                            smoothedDx = smoothedDx * 0.40f + dx * 0.60f

                            val tabsNow = latestTabs
                            if (tabsNow.size > 1) {
                                val wNow = size.width.toFloat().coerceAtLeast(1f)
                                val clampedX = change.position.x.coerceIn(0f, wNow)
                                val slotW = wNow / tabsNow.size.toFloat()
                                val targetSlotFloat = ((clampedX / slotW) - 0.5f)
                                    .coerceIn(0f, tabsNow.lastIndex.toFloat())

                                // Pure synchronous state write: 0 coroutine launches per frame!
                                liveSlideVel.floatValue = (smoothedDx / 24f).coerceIn(-1f, 1f)
                                dragSlotOverride.floatValue = targetSlotFloat

                                val targetIdx = (clampedX / slotW).toInt().coerceIn(0, tabsNow.lastIndex)
                                if (targetIdx != hoveredIndex) {
                                    hoveredIndex = targetIdx
                                    triggerCrossingFeedback(targetIdx, slotW)
                                }
                            }
                        }

                        val releaseSlot = dragSlotOverride.floatValue
                        dragSlotOverride.floatValue = Float.NaN
                        isDraggingRef[0] = false

                        val tabsAtEnd = latestTabs
                        var finalIdx = hoveredIndex
                        if (completed && tabsAtEnd.size > 1 && hoveredIndex == dragStartIndex && abs(totalDragX) >= flickThresholdPx) {
                            val step = if (totalDragX > 0f) 1 else -1
                            val nextIdx = (dragStartIndex + step).coerceIn(0, tabsAtEnd.lastIndex)
                            if (nextIdx != dragStartIndex) {
                                finalIdx = nextIdx
                                val endSlotW = size.width.toFloat().coerceAtLeast(1f) / tabsAtEnd.size.toFloat()
                                if (latestHapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (latestSlideEffect == NavBarSlideEffectPreset.WATER_RIPPLE) {
                                    liveRippleOriginX.floatValue = (nextIdx + 0.5f) * endSlotW
                                    rippleJobHolder[0]?.cancel()
                                    rippleJobHolder[0] = coroutineScope.launch {
                                        rippleWave.snapTo(0f)
                                        rippleWave.animateTo(1f, tween(260, easing = velvetEasing))
                                    }
                                }
                            }
                        }

                        // Commit destination tab cleanly ONCE upon finger lift — marked as drag-originated
                        // so LaunchedEffect preserves the drag spring settle instead of triggering tap bloom!
                        if (finalIdx in tabsAtEnd.indices && finalIdx != dragStartIndex) {
                            wasLastChangeFromDragRef[0] = true
                            tabsAtEnd[finalIdx].onClick()
                        }

                        // Dedicated DRAG release spring settle into exact destination slot center
                        if (tabsAtEnd.isNotEmpty()) {
                            val targetSlot = finalIdx.coerceIn(0, tabsAtEnd.lastIndex).toFloat()
                            val startSnapVel = liveSlideVel.floatValue
                            glideJobHolder[0]?.cancel()
                            isDragGlideRunningRef[0] = true
                            glideJobHolder[0] = coroutineScope.launch {
                                try {
                                    if (!releaseSlot.isNaN()) {
                                        indicatorSlot.snapTo(releaseSlot)
                                    }
                                    launch {
                                        if (latestAnimPreset == AnimationPreset.NONE) {
                                            indicatorSlot.snapTo(targetSlot)
                                        } else {
                                            indicatorSlot.animateTo(
                                                targetValue = targetSlot,
                                                initialVelocity = (startSnapVel * 3.6f).coerceIn(-6f, 6f),
                                                animationSpec = spring(
                                                    dampingRatio = 0.98f,
                                                    stiffness = 1850f
                                                )
                                            )
                                        }
                                    }
                                    launch {
                                        animate(
                                            initialValue = startSnapVel,
                                            targetValue = 0f,
                                            animationSpec = tween(durationMillis = 115, easing = velvetEasing)
                                        ) { value, _ ->
                                            liveSlideVel.floatValue = value
                                        }
                                    }
                                } finally {
                                    isDragGlideRunningRef[0] = false
                                }
                            }
                        }

                        presenceJobHolder[0]?.cancel()
                        presenceJobHolder[0] = coroutineScope.launch {
                            slidePresence.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 150, easing = velvetEasing)
                            )
                        }
                    }
                }
            }
            .drawWithCache {
                val borderStrokePx = indicatorStrokeDp.dp.toPx()
                val cachedBorderStroke = Stroke(width = borderStrokePx)
                val cachedRingStroke = Stroke(width = (borderStrokePx * 1.45f).coerceAtLeast(1.8.dp.toPx()))
                val cachedGlassStroke = Stroke(width = 1.3.dp.toPx())
                val cachedSilkStroke = Stroke(width = 1.dp.toPx())
                val pad2Px = 2.dp.toPx()
                val sqCornerRad = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                val minPillW = 44.dp.toPx()
                val minPillH = 38.dp.toPx()
                val minCircleR = 26.dp.toPx()
                val minSqW = 42.dp.toPx()
                val minAuraR = 30.dp.toPx()
                val topRailHeightPx = 3.dp.toPx()
                val topRailPadPx = 14.dp.toPx()
                val topRailMinW = 16.dp.toPx()
                val topRailCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val isLiquidOpticNav = appearance.glassMaterialStyle.isLiquidGlassOptic
                val isDarkIndicator = colorScheme.surface.luminance() < 0.5f
                val liquidLensFill = if (isDarkIndicator) {
                    Color.White.copy(alpha = 0.16f)
                } else {
                    Color.White.copy(alpha = 0.62f)
                }
                val liquidLensTint = slideAccent.copy(alpha = if (isDarkIndicator) 0.22f else 0.11f)
                val liquidLensSpecularStroke = Stroke(width = 1.25.dp.toPx())
                val liquidLensSpecularColor = Color.White.copy(alpha = if (isDarkIndicator) 0.58f else 0.92f)
                val activeFill84 = activeFillColor.copy(alpha = 0.84f)
                val activeFill80 = activeFillColor.copy(alpha = 0.80f)
                val accentBorderPill = slideAccent.copy(alpha = 0.30f + 0.34f * indicatorGlowStrength)
                val accentBorderSq = slideAccent.copy(alpha = 0.34f + 0.34f * indicatorGlowStrength)
                val accentRingFill = slideAccent.copy(alpha = 0.12f)
                val accentRingStroke = slideAccent.copy(alpha = 0.68f + 0.28f * indicatorGlowStrength)
                val auraCoreColor = slideAccent.copy(alpha = 0.30f + 0.22f * indicatorGlowStrength)
                val auraOuterColor = activeFillColor.copy(alpha = 0.26f)
                val beamStrokeTop = 2.6.dp.toPx()
                val beamStrokeBot = 2.2.dp.toPx()
                val railStrokeW = 2.8.dp.toPx()
                val yTopBeam = 3.dp.toPx()
                val yBotRail = size.height - 5.dp.toPx()

                onDrawBehind {
                    val count = latestTabs.size
                    if (count <= 0 || size.width <= 0f) return@onDrawBehind

                    val slotW = size.width / count.toFloat()
                    val isDragActive = !dragSlotOverride.floatValue.isNaN()
                    val rawSlot = when {
                        isDragActive -> dragSlotOverride.floatValue
                        isDragGlideRunningRef[0] -> indicatorSlot.value
                        else -> latestSelectedIndex.toFloat()
                    }
                    val slotPos = rawSlot.coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())
                    val cx = (slotPos + 0.5f) * slotW
                    val cy = size.height * 0.5f
                    val presence = slidePresence.value.coerceIn(0f, 1f)
                    val dragVel = liveSlideVel.floatValue

                    // Stretch/squeeze applies ONLY during drag/slide settling (never during in-place taps!)
                    val glideVelNorm = if (!isDragActive && presence > 0.01f) {
                        (abs(indicatorSlot.velocity) * 0.085f).coerceAtMost(0.14f)
                    } else 0f
                    val dragVelNorm = (abs(dragVel) * 0.12f * presence).coerceAtMost(0.14f)
                    val tapScale = tapPopScale.value.coerceIn(0.65f, 1.08f)
                    val tapAlpha = tapPopAlpha.value.coerceIn(0f, 1f)
                    val stretchFactor = (1f + maxOf(glideVelNorm, dragVelNorm)) * tapScale
                    val squeezeFactor = (1f - maxOf(glideVelNorm, dragVelNorm) * 0.22f) * tapScale

                    // Optional TOP_ACCENT_BAR luminous rail: expands in-place on tap, glides 1:1 on drag!
                    if (topAccentRailColor != null) {
                        val pad = topRailPadPx.coerceAtMost(slotW * 0.25f)
                        val baseRailW = (slotW - pad * 2f).coerceAtLeast(topRailMinW)
                        val railW = (baseRailW * tapScale).coerceAtMost(size.width)
                        drawRoundRect(
                            color = topAccentRailColor.copy(alpha = topAccentRailColor.alpha * tapAlpha),
                            topLeft = Offset((cx - railW * 0.5f).coerceIn(0f, (size.width - railW).coerceAtLeast(0f)), 0f),
                            size = Size(railW, topRailHeightPx),
                            cornerRadius = topRailCorner
                        )
                    }

                    // 1) Active indicator: blooms in-place on tap, glides fluidly on horizontal drag
                    when (latestIndicatorStyle) {
                        NavIndicatorStylePreset.PILL_CAPSULE -> {
                            val baseW = (slotW * 0.86f).coerceAtLeast(minPillW)
                            val pillW = (baseW * stretchFactor).coerceAtMost(size.width * 0.62f)
                            val pillH = (size.height * 0.84f * squeezeFactor).coerceAtLeast(minPillH * 0.72f)
                            val tl = Offset(
                                (cx - pillW * 0.5f).coerceIn(pad2Px, (size.width - pillW - pad2Px).coerceAtLeast(pad2Px)),
                                cy - pillH * 0.5f
                            )
                            val sz = Size(pillW, pillH)
                            val cr = CornerRadius(pillH * 0.5f, pillH * 0.5f)
                            if (isLiquidOpticNav) {
                                drawRoundRect(color = liquidLensFill.copy(alpha = liquidLensFill.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = liquidLensTint.copy(alpha = liquidLensTint.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = liquidLensSpecularColor.copy(alpha = liquidLensSpecularColor.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr, style = liquidLensSpecularStroke)
                            } else {
                                drawRoundRect(color = activeFill84.copy(alpha = activeFill84.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = accentBorderPill.copy(alpha = accentBorderPill.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr, style = cachedBorderStroke)
                            }
                        }

                        NavIndicatorStylePreset.CIRCLE -> {
                            val baseR = (minOf(slotW, size.height) * 0.45f).coerceAtLeast(minCircleR)
                            val w = baseR * 2f * stretchFactor
                            val h = baseR * 2f * squeezeFactor
                            val tl = Offset((cx - w * 0.5f).coerceIn(pad2Px, (size.width - w - pad2Px).coerceAtLeast(pad2Px)), cy - h * 0.5f)
                            val sz = Size(w, h)
                            val cr = CornerRadius(h * 0.5f, h * 0.5f)
                            if (isLiquidOpticNav) {
                                drawRoundRect(color = liquidLensFill.copy(alpha = liquidLensFill.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = liquidLensTint.copy(alpha = liquidLensTint.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = liquidLensSpecularColor.copy(alpha = liquidLensSpecularColor.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr, style = liquidLensSpecularStroke)
                            } else {
                                drawRoundRect(color = activeFill80.copy(alpha = activeFill80.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = accentBorderPill.copy(alpha = accentBorderPill.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr, style = cachedBorderStroke)
                            }
                        }

                        NavIndicatorStylePreset.ROUNDED_SQUARE -> {
                            val baseW = (slotW * 0.80f).coerceAtLeast(minSqW)
                            val w = (baseW * stretchFactor).coerceAtMost(size.width * 0.62f)
                            val h = (size.height * 0.84f * squeezeFactor).coerceAtLeast(minPillH * 0.72f)
                            val tl = Offset((cx - w * 0.5f).coerceIn(pad2Px, (size.width - w - pad2Px).coerceAtLeast(pad2Px)), cy - h * 0.5f)
                            val sz = Size(w, h)
                            if (isLiquidOpticNav) {
                                drawRoundRect(color = liquidLensFill.copy(alpha = liquidLensFill.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = sqCornerRad)
                                drawRoundRect(color = liquidLensTint.copy(alpha = liquidLensTint.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = sqCornerRad)
                                drawRoundRect(color = liquidLensSpecularColor.copy(alpha = liquidLensSpecularColor.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = sqCornerRad, style = liquidLensSpecularStroke)
                            } else {
                                drawRoundRect(color = activeFill80.copy(alpha = activeFill80.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = sqCornerRad)
                                drawRoundRect(color = accentBorderSq.copy(alpha = accentBorderSq.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = sqCornerRad, style = cachedBorderStroke)
                            }
                        }

                        NavIndicatorStylePreset.RING_OUTLINE -> {
                            val baseR = (minOf(slotW, size.height) * 0.45f).coerceAtLeast(minCircleR)
                            val w = baseR * 2f * stretchFactor
                            val h = baseR * 2f * squeezeFactor
                            val tl = Offset((cx - w * 0.5f).coerceIn(pad2Px, (size.width - w - pad2Px).coerceAtLeast(pad2Px)), cy - h * 0.5f)
                            val sz = Size(w, h)
                            val cr = CornerRadius(h * 0.5f, h * 0.5f)
                            if (isLiquidOpticNav) {
                                drawRoundRect(color = liquidLensFill.copy(alpha = liquidLensFill.alpha * 0.65f * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = liquidLensSpecularColor.copy(alpha = liquidLensSpecularColor.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr, style = cachedRingStroke)
                            } else {
                                drawRoundRect(color = accentRingFill.copy(alpha = accentRingFill.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr)
                                drawRoundRect(color = accentRingStroke.copy(alpha = accentRingStroke.alpha * tapAlpha), topLeft = tl, size = sz, cornerRadius = cr, style = cachedRingStroke)
                            }
                        }

                        NavIndicatorStylePreset.GLOW_AURA -> {
                            val auraR = (minOf(slotW, size.height) * 0.54f).coerceAtLeast(minAuraR) * tapScale
                            val centerPt = Offset(cx, cy)
                            drawCircle(color = auraOuterColor.copy(alpha = auraOuterColor.alpha * tapAlpha), radius = auraR, center = centerPt)
                            drawCircle(color = auraCoreColor.copy(alpha = auraCoreColor.alpha * tapAlpha), radius = auraR * 0.68f, center = centerPt)
                            if (isLiquidOpticNav) {
                                drawCircle(
                                    color = liquidLensSpecularColor.copy(alpha = 0.55f * tapAlpha),
                                    radius = auraR * 0.72f,
                                    center = centerPt,
                                    style = liquidLensSpecularStroke
                                )
                            }
                        }
                    }

                    // 2) Dedicated finger-slide kinetic accent layer (active ONLY while dragging/swiping across tabs)
                    if (presence <= 0.01f || count <= 1) return@onDrawBehind

                    val effect = latestSlideEffect
                    val basePillW = (slotW * 0.86f).coerceAtLeast(minPillH)
                    val pillW = (basePillW * stretchFactor).coerceAtMost(size.width * 0.65f)
                    val pillH = (size.height * (0.82f - abs(dragVel) * 0.03f)).coerceAtLeast(34.dp.toPx())
                    val halfPillW = pillW * 0.5f
                    val clampedCx = cx.coerceIn(halfPillW, (size.width - halfPillW).coerceAtLeast(halfPillW))
                    val topY = cy - pillH * 0.5f
                    val corner = CornerRadius(pillH * 0.5f, pillH * 0.5f)

                    when (effect) {
                        NavBarSlideEffectPreset.LIQUID_GLASS -> {
                            val tl = Offset(clampedCx - halfPillW, topY)
                            val sz = Size(pillW, pillH)
                            drawRoundRect(color = Color.White.copy(alpha = 0.22f * presence), topLeft = tl, size = sz, cornerRadius = corner)
                            drawRoundRect(color = slideAccent.copy(alpha = 0.14f * presence), topLeft = tl, size = sz, cornerRadius = corner)
                            drawRoundRect(color = Color.White.copy(alpha = 0.52f * presence), topLeft = tl, size = sz, cornerRadius = corner, style = cachedGlassStroke)
                        }

                        NavBarSlideEffectPreset.SILK_CAPSULE -> {
                            val tl = Offset(clampedCx - halfPillW, topY)
                            val sz = Size(pillW, pillH)
                            drawRoundRect(color = slideAccent.copy(alpha = 0.12f * presence), topLeft = tl, size = sz, cornerRadius = corner)
                            drawRoundRect(color = slideAccent.copy(alpha = 0.40f * presence), topLeft = tl, size = sz, cornerRadius = corner, style = cachedSilkStroke)
                        }

                        NavBarSlideEffectPreset.AURORA_TRAIL -> {
                            val trailSpan = (slotW * (0.70f + abs(dragVel) * 0.85f)).coerceAtLeast(32.dp.toPx())
                            val trailStartX = (clampedCx - dragVel * trailSpan).coerceIn(0f, size.width)
                            val leftX = (minOf(clampedCx, trailStartX) - halfPillW * 0.60f).coerceIn(0f, size.width)
                            val rightX = (maxOf(clampedCx, trailStartX) + halfPillW * 0.60f).coerceIn(leftX, size.width)
                            val ribbonW = (rightX - leftX).coerceAtLeast(pillW).coerceAtMost(size.width - leftX)
                            drawRoundRect(
                                color = slideSecondary.copy(alpha = 0.22f * presence),
                                topLeft = Offset(leftX, topY + pad2Px),
                                size = Size(ribbonW, (pillH - pad2Px * 2f).coerceAtLeast(10f)),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = slideAccent.copy(alpha = 0.22f * presence),
                                topLeft = Offset(clampedCx - halfPillW, topY + pad2Px),
                                size = Size(pillW, (pillH - pad2Px * 2f).coerceAtLeast(10f)),
                                cornerRadius = corner
                            )
                        }

                        NavBarSlideEffectPreset.NEON_BEAM -> {
                            val beamHalfW = (slotW * 0.44f * stretchFactor).coerceAtLeast(22.dp.toPx())
                            val yBotBeam = size.height - yTopBeam
                            drawLine(
                                color = slideAccent.copy(alpha = 0.86f * presence),
                                start = Offset((clampedCx - beamHalfW).coerceAtLeast(0f), yTopBeam),
                                end = Offset((clampedCx + beamHalfW).coerceAtMost(size.width), yTopBeam),
                                strokeWidth = beamStrokeTop,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = slideAccent.copy(alpha = 0.68f * presence),
                                start = Offset((clampedCx - beamHalfW * 0.85f).coerceAtLeast(0f), yBotBeam),
                                end = Offset((clampedCx + beamHalfW * 0.85f).coerceAtMost(size.width), yBotBeam),
                                strokeWidth = beamStrokeBot,
                                cap = StrokeCap.Round
                            )
                        }

                        NavBarSlideEffectPreset.MAGNETIC_WAVE -> {
                            val dotW = (slotW * 0.34f).coerceAtLeast(16.dp.toPx())
                            drawLine(
                                color = slideAccent.copy(alpha = 0.80f * presence),
                                start = Offset(clampedCx - dotW * 0.5f, yBotRail),
                                end = Offset(clampedCx + dotW * 0.5f, yBotRail),
                                strokeWidth = railStrokeW,
                                cap = StrokeCap.Round
                            )
                        }

                        NavBarSlideEffectPreset.WATER_RIPPLE -> {
                            val waveP = rippleWave.value
                            if (waveP < 0.99f) {
                                val fade = (1f - waveP) * presence
                                val maxR = (slotW * 0.82f).coerceAtLeast(34.dp.toPx())
                                drawCircle(
                                    color = slideAccent.copy(alpha = 0.52f * fade),
                                    radius = 10.dp.toPx() + maxR * waveP,
                                    center = Offset(liveRippleOriginX.floatValue.coerceIn(0f, size.width), cy),
                                    style = cachedGlassStroke
                                )
                            }
                        }

                        NavBarSlideEffectPreset.MINIMAL_RAIL -> {
                            val railW = (slotW * 0.50f * stretchFactor).coerceAtLeast(24.dp.toPx())
                            drawLine(
                                color = slideAccent.copy(alpha = 0.85f * presence),
                                start = Offset(clampedCx - railW * 0.5f, yBotRail),
                                end = Offset(clampedCx + railW * 0.5f, yBotRail),
                                strokeWidth = railStrokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
    ) {
        val liftPxBase = with(density) {
            when (appearance.navSlideEffect) {
                NavBarSlideEffectPreset.MAGNETIC_WAVE -> 4.5.dp.toPx()
                NavBarSlideEffectPreset.MINIMAL_RAIL -> 1.5.dp.toPx()
                else -> 2.2.dp.toPx()
            }
        }
        val scaleBoostBase = when (appearance.navSlideEffect) {
            NavBarSlideEffectPreset.MAGNETIC_WAVE -> 0.10f
            NavBarSlideEffectPreset.MINIMAL_RAIL -> 0.025f
            else -> 0.05f
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { idx, tab ->
                key(tab.id) {
                    TactileNavItem(
                        selected = tab.selected,
                        onClick = tab.onClick,
                        icon = tab.icon,
                        label = tab.label,
                        badgeCount = tab.badgeCount,
                        drawIndividualIndicator = false,
                        instantTapMode = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val presence = slidePresence.value
                                val count = latestTabs.size
                                val widthPx = rowWidthPxState.intValue
                                if (presence > 0.01f && count > 1 && widthPx > 0) {
                                    val activePos = dragSlotOverride.floatValue.let {
                                        if (it.isNaN()) indicatorSlot.value else it
                                    }
                                    val distSlots = abs(activePos - idx.toFloat())
                                    if (distSlots < 1.10f) {
                                        val bell = 0.5f * (1f + cos(PI * (distSlots / 1.10f)).toFloat())
                                        val influence = bell * presence
                                        translationY = -liftPxBase * influence
                                        val s = 1f + scaleBoostBase * influence
                                        scaleX = s
                                        scaleY = s
                                    } else {
                                        translationY = 0f
                                        scaleX = 1f
                                        scaleY = 1f
                                    }
                                } else {
                                    translationY = 0f
                                    scaleX = 1f
                                    scaleY = 1f
                                }
                            }
                            .let { if (tab.testTag.isNotBlank()) it.testTag(tab.testTag) else it }
                    )
                }
            }
        }
    }
}

/**
 * Floating Action Button that automatically adopts the translucent circular Liquid Glass lens
 * with luminous specular rim when a Liquid Glass theme is active, and stays Material 3 standard otherwise.
 */
@Composable
fun StyledFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val colorScheme = MaterialTheme.colorScheme
    val hasCrystalBlur = LocalCrystalBackdropState.current.blurredWallpaper != null
    val isLiquidOptic = appearance.glassMaterialStyle.isLiquidGlassOptic
    if (hasCrystalBlur) {
        val isDark = colorScheme.surface.luminance() < 0.5f
        FloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = Color.Transparent,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp
            ),
            modifier = modifier.crystalGlassBackdrop(
                cornerRadiusDp = 28.dp,
                tintColor = containerColor,
                tintAlpha = if (isDark) 0.54f else 0.50f,
                drawCrystalRim = true
            )
        ) {
            content()
        }
    } else if (isLiquidOptic) {
        val isDark = colorScheme.surface.luminance() < 0.5f
        val glassFill = lerp(
            if (isDark) Color(0xFF1A2636) else Color(0xFFFFFFFF),
            containerColor,
            if (isDark) 0.42f else 0.24f
        ).copy(alpha = if (isDark) 0.68f else 0.74f)
        val glassIconColor = if (isDark) Color.White else containerColor
        FloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = glassFill,
            contentColor = glassIconColor,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp
            ),
            modifier = modifier
                .clip(CircleShape)
                .glassAndFrameOverlay(
                    appearance = appearance.copy(
                        glassReflectionStrength = appearance.glassReflectionStrength.coerceAtLeast(0.75f)
                    ),
                    colorScheme = colorScheme,
                    cornerRadiusDp = 28.dp,
                    drawGlassRim = true
                )
        ) {
            content()
        }
    } else {
        FloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            modifier = modifier
        ) {
            content()
        }
    }
}
