package com.bukukredit.bukukredit.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.RemoteConfigSduiEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AnimationPreset
import com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import com.bukukredit.bukukredit.data.preferences.TopBoundaryEdgeStylePreset
import com.bukukredit.bukukredit.data.preferences.TopBoundaryEffectPreset
import com.bukukredit.bukukredit.data.preferences.TopBoundaryHandleStylePreset
import com.bukukredit.bukukredit.data.preferences.TopBoundaryShapePreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val UltraVelvetEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

/**
 * Top safe inset above the screen's topmost title header so it clears the status bar cleanly.
 */
fun topCurvedBoundaryClearanceFor(statusBarTopDp: Dp): Dp {
    return if (statusBarTopDp > 8.dp) statusBarTopDp + 4.dp else 10.dp
}

/**
 * Mathematically mirror-symmetric (`x' = width - x`, `y' = y`) top drawer boundary contour
 * supporting all 14 precision [TopBoundaryShapePreset] geometries. Every left-half point and
 * Bézier handle has an exact mirrored right-half twin with clean C1/G2 symmetry at `x = width * 0.5f`.
 */
internal fun buildPrecisionTopBoundaryCurvePath(
    shape: TopBoundaryShapePreset,
    width: Float,
    apexY: Float,
    depth: Float
): Path {
    val w = width
    val halfW = w * 0.5f
    val d = depth.coerceAtLeast(1f)
    val shoulderY = apexY + d

    return Path().apply {
        when (shape) {
            TopBoundaryShapePreset.ANDROID_17_ARCH -> {
                val liftY = apexY + d * 0.14f
                moveTo(0f, shoulderY)
                cubicTo(w * 0.055f, liftY, w * 0.235f, apexY, halfW, apexY)
                cubicTo(w * 0.765f, apexY, w * 0.945f, liftY, w, shoulderY)
            }

            TopBoundaryShapePreset.ROUNDED_SQUARE -> {
                // Precision squircle / rounded-rectangle drawer: exact circular-cubic corners (kappa = 0.5523)
                val r = (d * 1.15f).coerceAtMost(w * 0.16f)
                val k = 0.55228475f
                moveTo(0f, apexY + r)
                cubicTo(0f, apexY + r * (1f - k), r * (1f - k), apexY, r, apexY)
                lineTo(w - r, apexY)
                cubicTo(w - r * (1f - k), apexY, w, apexY + r * (1f - k), w, apexY + r)
            }

            TopBoundaryShapePreset.SOFT_PILLOW_RECT -> {
                // Superellipse deep pillow rectangle with subtle 15% elevated center crown
                val r = (d * 1.25f).coerceAtMost(w * 0.22f)
                val flatY = apexY + d * 0.16f
                moveTo(0f, shoulderY)
                cubicTo(0f, flatY + d * 0.18f, r * 0.28f, flatY, r, flatY)
                cubicTo(w * 0.32f, flatY, w * 0.40f, apexY, halfW, apexY)
                cubicTo(w * 0.60f, apexY, w * 0.68f, flatY, w - r, flatY)
                cubicTo(w - r * 0.28f, flatY, w, flatY + d * 0.18f, w, shoulderY)
            }

            TopBoundaryShapePreset.SHARP_CHAMFER -> {
                // Precision 45° architectural chamfered corners with micro-fillet polish
                val c = (d * 1.15f).coerceAtMost(w * 0.14f)
                val micro = (c * 0.18f).coerceAtMost(6f)
                moveTo(0f, apexY + c)
                lineTo(c - micro, apexY + micro)
                quadraticTo(c, apexY, c + micro, apexY)
                lineTo(w - c - micro, apexY)
                quadraticTo(w - c, apexY, w - c + micro, apexY + micro)
                lineTo(w, apexY + c)
            }

            TopBoundaryShapePreset.NOTCH_CREST -> {
                // Symmetrical outer wings rising smoothly into a precision centered crest island
                val wingY = apexY + d * 0.68f
                val cornerR = (d * 0.45f).coerceAtMost(w * 0.08f)
                moveTo(0f, shoulderY)
                quadraticTo(0f, wingY, cornerR, wingY)
                lineTo(w * 0.26f, wingY)
                cubicTo(w * 0.34f, wingY, w * 0.36f, apexY, w * 0.43f, apexY)
                lineTo(w * 0.57f, apexY)
                cubicTo(w * 0.64f, apexY, w * 0.66f, wingY, w * 0.74f, wingY)
                lineTo(w - cornerR, wingY)
                quadraticTo(w, wingY, w, shoulderY)
            }

            TopBoundaryShapePreset.VALLEY_CRADLE -> {
                // Raised symmetrical left/right shoulders dipping gently into a centered cradle valley
                val valleyY = apexY + d * 0.64f
                val cornerR = (d * 0.65f).coerceAtMost(w * 0.10f)
                moveTo(0f, shoulderY)
                cubicTo(0f, apexY + d * 0.15f, cornerR * 0.35f, apexY, cornerR, apexY)
                lineTo(w * 0.20f, apexY)
                cubicTo(w * 0.33f, apexY, w * 0.38f, valleyY, halfW, valleyY)
                cubicTo(w * 0.62f, valleyY, w * 0.67f, apexY, w * 0.80f, apexY)
                lineTo(w - cornerR, apexY)
                cubicTo(w - cornerR * 0.35f, apexY, w, apexY + d * 0.15f, w, shoulderY)
            }

            TopBoundaryShapePreset.DOUBLE_WAVE -> {
                // Twin harmonic sinusoidal waves meeting smoothly at exact center crest
                val steps = 72
                for (i in 0..steps) {
                    val u = i.toFloat() / steps.toFloat() // 0..1
                    val x = w * u
                    // Symmetrical envelope * dual wave: f(u) == f(1 - u) identically
                    val edgeDrop = 0.5f * (1f + cos(2.0 * PI * (u - 0.5)).toFloat())
                    val harmonic = 0.5f * (1f + cos(4.0 * PI * (u - 0.5)).toFloat())
                    val lift = (edgeDrop * 0.68f + harmonic * 0.32f).coerceIn(0f, 1f)
                    val y = shoulderY - d * lift
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }

            TopBoundaryShapePreset.GENTLE_HILL -> {
                // Exact C-infinity cosine bell arch from x=0 to x=w
                val steps = 72
                for (i in 0..steps) {
                    val u = i.toFloat() / steps.toFloat()
                    val x = w * u
                    val bell = 0.5f * (1f + cos(2.0 * PI * (u - 0.5)).toFloat())
                    val y = shoulderY - d * bell
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }

            TopBoundaryShapePreset.STEPPED_TERRACE -> {
                // Dual-tier architectural terrace rising symmetrically toward centered top deck
                val midY = apexY + d * 0.50f
                val r = (d * 0.36f).coerceAtMost(w * 0.06f)
                moveTo(0f, shoulderY)
                quadraticTo(0f, midY, r, midY)
                lineTo(w * 0.22f - r, midY)
                cubicTo(w * 0.25f, midY, w * 0.27f, apexY, w * 0.32f, apexY)
                lineTo(w * 0.68f, apexY)
                cubicTo(w * 0.73f, apexY, w * 0.75f, midY, w * 0.78f + r, midY)
                lineTo(w - r, midY)
                quadraticTo(w, midY, w, shoulderY)
            }

            TopBoundaryShapePreset.TRAPEZOID_DECK -> {
                // Precision geometric trapezoid slopes rising into a flat elevated central deck
                val slopeEnd = w * 0.19f
                val blend = w * 0.035f
                moveTo(0f, shoulderY)
                lineTo(slopeEnd - blend, apexY + d * 0.16f)
                quadraticTo(slopeEnd, apexY, slopeEnd + blend, apexY)
                lineTo(w - slopeEnd - blend, apexY)
                quadraticTo(w - slopeEnd, apexY, w - slopeEnd + blend, apexY + d * 0.16f)
                lineTo(w, shoulderY)
            }

            TopBoundaryShapePreset.CROWN_SCOOP -> {
                // Graceful inward S-curve swoops flanking a smooth elevated central crown
                val dipY = apexY + d * 0.76f
                moveTo(0f, apexY + d * 0.42f)
                cubicTo(w * 0.08f, apexY + d * 0.42f, w * 0.12f, dipY, w * 0.22f, dipY)
                cubicTo(w * 0.33f, dipY, w * 0.38f, apexY, halfW, apexY)
                cubicTo(w * 0.62f, apexY, w * 0.67f, dipY, w * 0.78f, dipY)
                cubicTo(w * 0.88f, dipY, w * 0.92f, apexY + d * 0.42f, w, apexY + d * 0.42f)
            }

            TopBoundaryShapePreset.CAPSULE_ISLAND -> {
                // Deep ultra-rounded pill-top capsule shoulders
                val r = (d * 1.45f).coerceAtMost(w * 0.24f)
                val k = 0.62f
                moveTo(0f, shoulderY)
                cubicTo(0f, apexY + d * (1f - k), r * (1f - k), apexY, r, apexY)
                lineTo(w - r, apexY)
                cubicTo(w - r * (1f - k), apexY, w, apexY + d * (1f - k), w, shoulderY)
            }

            TopBoundaryShapePreset.MINIMAL_FLAT -> {
                // Razor-clean flat shelf with subtle 6dp symmetric edge bevel
                val microD = (d * 0.28f).coerceIn(3f, 8f)
                val r = (microD * 1.4f).coerceAtMost(w * 0.05f)
                moveTo(0f, apexY + microD)
                quadraticTo(0f, apexY, r, apexY)
                lineTo(w - r, apexY)
                quadraticTo(w, apexY, w, apexY + microD)
            }

            TopBoundaryShapePreset.DIAMOND_PEAK -> {
                // Symmetrical faceted chevron rising to a softly rounded diamond apex at center
                val midShoulderY = apexY + d * 0.65f
                val peakSoft = w * 0.06f
                moveTo(0f, shoulderY)
                quadraticTo(w * 0.04f, midShoulderY, w * 0.12f, midShoulderY * 0.92f + apexY * 0.08f)
                lineTo(halfW - peakSoft, apexY + d * 0.12f)
                quadraticTo(halfW, apexY, halfW + peakSoft, apexY + d * 0.12f)
                lineTo(w * 0.88f, midShoulderY * 0.92f + apexY * 0.08f)
                quadraticTo(w * 0.96f, midShoulderY, w, shoulderY)
            }
        }
    }
}

/**
 * Builds the closed downward-extending drawer body path bounded along its top by the exact
 * mirrored [TopBoundaryShapePreset] contour.
 */
internal fun buildPrecisionTopBoundaryBodyPath(
    shape: TopBoundaryShapePreset,
    width: Float,
    height: Float,
    apexY: Float,
    depth: Float
): Path {
    val curve = buildPrecisionTopBoundaryCurvePath(
        shape = shape,
        width = width,
        apexY = apexY,
        depth = depth
    )
    return curve.apply {
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }
}

/**
 * Returns the vertical center-apex offset for each shape so the centered Android 17 drawer
 * handle pill always sits at the exact ergonomic distance below the center contour.
 */
private fun centerContourY(shape: TopBoundaryShapePreset, apexY: Float, depth: Float): Float {
    return when (shape) {
        TopBoundaryShapePreset.VALLEY_CRADLE -> apexY + depth * 0.64f
        else -> apexY
    }
}

/**
 * Custom clipping shape matching any of the 14 [TopBoundaryShapePreset] silhouettes so
 * scrolled cards glide smoothly behind the curved upper lip.
 */
private class PrecisionTopDrawerClipShape(
    private val shapePreset: TopBoundaryShapePreset,
    private val apexInsetDp: Dp,
    private val curveDepthDp: Dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        val apexY = with(density) { apexInsetDp.toPx() }.coerceIn(0f, h)
        val depth = with(density) { curveDepthDp.toPx() }.coerceAtMost((h - apexY).coerceAtLeast(1f))
        return Outline.Generic(
            buildPrecisionTopBoundaryBodyPath(
                shape = shapePreset,
                width = w,
                height = h,
                apexY = apexY,
                depth = depth
            )
        )
    }
}

/**
 * Scroll-aware silky phase clock (0f..1f) driven by Choreographer [withFrameNanos].
 * Automatically freezes during active scroll gestures via [ScrollPerformanceGate] and
 * stops completely for static or battery-saver modes so frame pacing stays locked at 60–120Hz.
 */
@Composable
private fun rememberTopBoundaryEffectPhase(
    appearance: AppAppearancePreferences,
    forceAnimateInPreview: Boolean = false
): androidx.compose.runtime.State<Float> {
    val effect = appearance.topBoundaryEffect
    val staticZero = remember { mutableFloatStateOf(0f) }
    // Fast-path: zero Flow subscriptions or LaunchedEffects for static/reactive/none presets!
    if (effect == TopBoundaryEffectPreset.STATIC_CLEAN ||
        effect == TopBoundaryEffectPreset.TAB_REACTIVE ||
        appearance.animationPreset == AnimationPreset.NONE ||
        (!forceAnimateInPreview && appearance.smoothnessPreset == AnimationSmoothnessPreset.BATTERY_SAVER)
    ) {
        return staticZero
    }

    val remoteConfigState by RemoteConfigSduiEngine.state.collectAsStateWithLifecycle()
    val guardianSnap by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
    val needsLoop = forceAnimateInPreview || !remoteConfigState.hotfixDisableAmbientMotion

    val phaseState = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val context = LocalContext.current
    val powerManager = remember(context) {
        context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    val pauseOnBackground = guardianSnap.settings.pauseAnimationsInBackground
    val pauseOnScroll = guardianSnap.settings.autoDisableBlurWhileScrolling

    LaunchedEffect(needsLoop, appearance.animationSpeed, effect, lifecycleOwner, windowInfo, pauseOnBackground, pauseOnScroll) {
        if (!needsLoop) {
            phaseState.floatValue = 0f
            return@LaunchedEffect
        }
        val baseCycleSeconds = when (effect) {
            TopBoundaryEffectPreset.SILK_SHIMMER -> 4.2f
            TopBoundaryEffectPreset.BREATHING_AURA -> 3.8f
            TopBoundaryEffectPreset.CENTER_PULSE -> 3.4f
            TopBoundaryEffectPreset.AURORA_FLOW -> 5.6f
            TopBoundaryEffectPreset.LIQUID_GLINT -> 4.6f
            TopBoundaryEffectPreset.STARLIGHT_SPARK -> 4.0f
            TopBoundaryEffectPreset.TAB_REACTIVE,
            TopBoundaryEffectPreset.STATIC_CLEAN -> 4.5f
        }
        val speed = appearance.animationSpeed.coerceIn(0.5f, 2.0f)
        val cycleMs = (baseCycleSeconds * 1000f / speed).coerceIn(1800f, 9000f)

        val runLoop: suspend () -> Unit = {
            var lastUptimeMs = 0L
            while (true) {
                if (pauseOnBackground && !windowInfo.isWindowFocused) {
                    lastUptimeMs = 0L
                    snapshotFlow { windowInfo.isWindowFocused }.first { it }
                    continue
                }
                if (!forceAnimateInPreview && pauseOnScroll && ScrollPerformanceGate.isActivelyScrolling) {
                    lastUptimeMs = 0L
                    snapshotFlow { ScrollPerformanceGate.isActivelyScrolling }.first { !it }
                    continue
                }
                val stepDelayMs = if (powerManager?.isPowerSaveMode == true) 56L else 33L
                delay(stepDelayMs)
                withFrameNanos {
                    val nowMs = SystemClock.uptimeMillis()
                    if (lastUptimeMs != 0L) {
                        val dtMs = (nowMs - lastUptimeMs).coerceIn(0L, 140L).toFloat()
                        if (dtMs > 0f) {
                            phaseState.floatValue = (phaseState.floatValue + dtMs / cycleMs) % 1f
                        }
                    }
                    lastUptimeMs = nowMs
                }
            }
        }

        if (pauseOnBackground) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                runLoop()
            }
        } else {
            runLoop()
        }
    }
    return phaseState
}

/**
 * Exact 1 mm (~6.dp) uniform top gap between the floating top boundary capsule and the first
 * content card / search bar across ALL 5 tabs (Beranda, Kredit, Data, Laporan, Akun).
 */
val TOP_CONTENT_GAP_1MM_DP: Dp = 6.dp

/**
 * Full-screen layout placing a floating frosted Crystal Glass top boundary capsule
 * (with integrated Nova Studio Top Navigation trigger) directly above the scrollable content sheet.
 * When Crystal Glass mode is active, the sheet body stays transparent so the sharp wallpaper shines
 * cleanly between frosted foreground cards and every tab aligns at exact [TOP_CONTENT_GAP_1MM_DP].
 */
@Composable
fun Android17UpwardDrawerLayout(
    activeTabKey: String,
    topHeader: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    appearance: AppAppearancePreferences = LocalAppAppearance.current,
    drawerContent: @Composable BoxScope.() -> Unit
) {
    val safeTopHeaderPadding = LocalTopCurvedBoundaryClearance.current.coerceAtLeast(8.dp)
    val openTopNavigation = LocalOpenTopNavigation.current
    val openBadDebtRegistry = LocalOpenBadDebtRegistry.current
    val badDebtCount = LocalBadDebtCount.current
    val crystalState = LocalCrystalBackdropState.current
    val isDarkSurface = crystalState.isDark ||
        MaterialTheme.colorScheme.background.red * 0.299f +
            MaterialTheme.colorScheme.background.green * 0.587f +
            MaterialTheme.colorScheme.background.blue * 0.114f < 0.45f
    val isCrystalMode = crystalState.sharpWallpaper != null && (
        appearance.glassMaterialStyle == GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS ||
            crystalState.isCustomPhoto ||
            !appearance.blurBackdropEnabled
        )

    Column(modifier = modifier.fillMaxSize()) {
        // Floating Frosted Top Boundary Capsule (left title, right Macet (N) pill + far-right circular GridView nav trigger)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = safeTopHeaderPadding,
                    bottom = 0.dp
                )
                .then(
                    if (isCrystalMode) {
                        Modifier.crystalGlassBackdrop(
                            cornerRadiusDp = 24.dp,
                            drawCrystalRim = true
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f))
                    }
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("floating_top_boundary_${activeTabKey.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                topHeader()
            }

            if (openBadDebtRegistry != null) {
                Spacer(modifier = Modifier.width(8.dp))
                val macetBg = if (isDarkSurface) {
                    Color(0xFF5D2026).copy(alpha = 0.88f)
                } else {
                    Color(0xFFF6D5D8).copy(alpha = 0.92f)
                }
                val macetBorder = if (isDarkSurface) {
                    Color(0xFFA84C54).copy(alpha = 0.62f)
                } else {
                    Color(0xFFE7B6BB).copy(alpha = 0.88f)
                }
                val macetContent = if (isDarkSurface) {
                    Color(0xFFFFD8DB)
                } else {
                    Color(0xFF6B1419)
                }
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(macetBg)
                        .border(width = 1.dp, color = macetBorder, shape = RoundedCornerShape(16.dp))
                        .clickable { openBadDebtRegistry() }
                        .padding(horizontal = 11.dp)
                        .testTag("floating_top_macet_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = "Daftar Pelanggan Macet",
                        tint = macetContent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Macet ($badDebtCount)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = macetContent,
                        maxLines = 1
                    )
                }
            }

            if (openTopNavigation != null) {
                Spacer(modifier = Modifier.width(8.dp))
                val navBtnBg = if (isDarkSurface) {
                    Color(0xFF2B3137).copy(alpha = 0.88f)
                } else {
                    Color(0xFFFAF6EE).copy(alpha = 0.92f)
                }
                val navBtnBorder = if (isDarkSurface) {
                    Color.White.copy(alpha = 0.24f)
                } else {
                    Color.White.copy(alpha = 0.78f)
                }
                val navBtnTint = if (isDarkSurface) {
                    Color(0xFFF3F5F7)
                } else {
                    Color(0xFF202224)
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(navBtnBg)
                        .border(width = 1.dp, color = navBtnBorder, shape = CircleShape)
                        .clickable { openTopNavigation() }
                        .testTag("floating_top_nav_trigger"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "Buka Navigasi Atas",
                        tint = navBtnTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (isCrystalMode) {
            // Transparent host over razor-sharp wallpaper so every tab starts at exact 1 mm (6.dp) gap
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("android17_upward_drawer_${activeTabKey.lowercase()}"),
                content = drawerContent
            )
        } else {
            // Legacy full-width edge-to-edge precision curved drawer sheet for classic non-glass themes
            PrecisionTopBoundaryDrawerHost(
                activeTriggerKey = activeTabKey,
                appearance = appearance,
                forceAnimateInPreview = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("android17_upward_drawer_${activeTabKey.lowercase()}"),
                drawerContent = drawerContent
            )
        }
    }
}

/**
 * Compact live interactive preview of the selected Top Boundary Theme for Appearance Settings.
 */
@Composable
fun TopBoundaryMiniPreview(
    appearance: AppAppearancePreferences,
    previewPulseKey: Int,
    headerContent: @Composable () -> Unit,
    bodyContent: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            headerContent()
        }
        PrecisionTopBoundaryDrawerHost(
            activeTriggerKey = "preview_$previewPulseKey",
            appearance = appearance,
            forceAnimateInPreview = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            drawerContent = bodyContent
        )
    }
}

@Composable
private fun PrecisionTopBoundaryDrawerHost(
    activeTriggerKey: String,
    appearance: AppAppearancePreferences,
    forceAnimateInPreview: Boolean,
    modifier: Modifier = Modifier,
    drawerContent: @Composable BoxScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val tones = resolveMonetPopupTones(appearance, colorScheme)

    val animPrimary by animateColorAsState(
        targetValue = tones.primary,
        animationSpec = tween(durationMillis = 420, easing = UltraVelvetEasing),
        label = "topBoundaryPrimary"
    )
    val animSecondary by animateColorAsState(
        targetValue = tones.secondary,
        animationSpec = tween(durationMillis = 420, easing = UltraVelvetEasing),
        label = "topBoundarySecondary"
    )
    val animTertiary by animateColorAsState(
        targetValue = tones.tertiary,
        animationSpec = tween(durationMillis = 420, easing = UltraVelvetEasing),
        label = "topBoundaryTertiary"
    )
    val animSurface by animateColorAsState(
        targetValue = colorScheme.background,
        animationSpec = tween(durationMillis = 420, easing = UltraVelvetEasing),
        label = "topBoundarySurface"
    )
    val animSurfaceTop by animateColorAsState(
        targetValue = colorScheme.background,
        animationSpec = tween(durationMillis = 420, easing = UltraVelvetEasing),
        label = "topBoundarySurfaceTop"
    )

    // Smoothly morph curve depth, thickness, and glow strength with ultra-velvet deceleration
    val animCurveDepthDp by animateDpAsState(
        targetValue = appearance.topBoundaryCurveDepthDp.coerceIn(8f, 34f).dp,
        animationSpec = tween(durationMillis = 420, easing = UltraVelvetEasing),
        label = "topBoundaryCurveDepth"
    )
    val animStrokeWidthDp by animateDpAsState(
        targetValue = appearance.topBoundaryThicknessDp.coerceIn(0.8f, 4.2f).dp,
        animationSpec = tween(durationMillis = 360, easing = UltraVelvetEasing),
        label = "topBoundaryStrokeWidth"
    )
    val animGlowStrength by animateFloatAsState(
        targetValue = appearance.topBoundaryGlowStrength.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 380, easing = UltraVelvetEasing),
        label = "topBoundaryGlowStrength"
    )

    // Silky tab-switch symmetrical center-outward light wave + spring-cushioned handle pulse
    val tabBloomWave = remember { Animatable(1f) }
    val handlePulse = remember { Animatable(0f) }
    LaunchedEffect(
        activeTriggerKey,
        appearance.topBoundaryShape,
        appearance.topBoundaryEdgeStyle,
        appearance.topBoundaryEffect
    ) {
        if (appearance.animationPreset == AnimationPreset.NONE) {
            tabBloomWave.snapTo(1f)
            handlePulse.snapTo(0f)
        } else {
            tabBloomWave.snapTo(0f)
            handlePulse.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 90, easing = UltraVelvetEasing)
            )
            // Smooth simultaneous decay of handle and outward sweep of the center bloom
            handlePulse.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 680f
                )
            )
        }
    }
    LaunchedEffect(
        activeTriggerKey,
        appearance.topBoundaryShape,
        appearance.topBoundaryEdgeStyle,
        appearance.topBoundaryEffect
    ) {
        if (appearance.animationPreset != AnimationPreset.NONE) {
            tabBloomWave.snapTo(0f)
            tabBloomWave.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = appearance.scaledDurationMs(240).coerceIn(130, 320),
                    easing = UltraVelvetEasing
                )
            )
        }
    }

    // State<Float> read ONLY inside drawWithCache/onDrawBehind -> ZERO recompositions of drawerContent!
    val effectPhaseState = rememberTopBoundaryEffectPhase(
        appearance = appearance,
        forceAnimateInPreview = forceAnimateInPreview
    )

    val apexInsetDp = 7.dp
    val shapePreset = appearance.topBoundaryShape
    val edgeStyle = appearance.topBoundaryEdgeStyle
    val handleStyle = appearance.topBoundaryHandleStyle
    val effectPreset = appearance.topBoundaryEffect
    val isGlass = tones.isGlassOrBlur
    val isDark = tones.isDark

    val layerPreset = appearance.floatingLayerStyle
    val baseLayerAlpha = if (isDark) layerPreset.sheetAlphaDark else layerPreset.sheetAlphaLight
    val baseTopAlpha = if (isDark) layerPreset.topCapAlphaDark else layerPreset.topCapAlphaLight
    val opacityBlend = appearance.floatingLayerOpacity.coerceIn(0.20f, 0.98f)
    val drawerBodyAlpha = ((baseLayerAlpha * 0.58f) + (opacityBlend * 0.42f)).coerceIn(0.22f, 0.86f)
    val drawerTopCapAlpha = ((baseTopAlpha * 0.58f) + (opacityBlend * 0.42f)).coerceIn(0.30f, 0.92f)

    val tintedDrawerTop = animSurfaceTop
    val tintedDrawerBody = animSurface

    Box(modifier = modifier) {
        // Layer 1: Curve-bounded translucent floating sheet (area above top curve stays 100% transparent
        // so the stationary root AmbientBlurBackdrop stays completely undisturbed on tab switches & vertical scroll!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) {
                        return@drawWithCache onDrawBehind { }
                    }
                    val apexY = apexInsetDp.toPx()
                    val depthPx = animCurveDepthDp.toPx()
                    val sheetCurve = buildPrecisionTopBoundaryCurvePath(
                        shape = shapePreset,
                        width = w,
                        apexY = apexY,
                        depth = depthPx
                    )
                    val sheetFillPath = Path().apply {
                        addPath(sheetCurve)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val sheetBrush = Brush.verticalGradient(
                        colors = listOf(
                            tintedDrawerTop.copy(alpha = drawerTopCapAlpha),
                            tintedDrawerBody.copy(alpha = drawerBodyAlpha),
                            tintedDrawerBody.copy(alpha = (drawerBodyAlpha * 0.88f).coerceAtLeast(0.18f))
                        ),
                        startY = apexY,
                        endY = h
                    )
                    onDrawBehind {
                        drawPath(path = sheetFillPath, brush = sheetBrush)
                    }
                }
        ) {
            // Scrollable screen content runs at full 100% native hardware speed over the stationary background
            drawerContent()

            // Layer 2: Precision curve rim + ambient halo + handle (zero opaque header mask!)
            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(apexInsetDp + animCurveDepthDp + 24.dp)
                    .align(Alignment.TopCenter)
                    .testTag("android17_top_curved_boundary")
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) {
                            return@drawWithCache onDrawBehind { }
                        }

                        val apexY = apexInsetDp.toPx()
                        val depthPx = animCurveDepthDp.toPx()
                        val strokePx = animStrokeWidthDp.toPx()

                        // Pre-build & cache ALL curve geometry and static strokes/brushes ONCE per size/theme!
                        val curvePath = buildPrecisionTopBoundaryCurvePath(
                            shape = shapePreset,
                            width = w,
                            apexY = apexY,
                            depth = depthPx
                        )
                        val shadowPath = buildPrecisionTopBoundaryCurvePath(
                            shape = shapePreset,
                            width = w,
                            apexY = apexY - 1.8.dp.toPx(),
                            depth = depthPx
                        )
                        val innerBevelPath = buildPrecisionTopBoundaryCurvePath(
                            shape = shapePreset,
                            width = w,
                            apexY = apexY + 1.5.dp.toPx(),
                            depth = depthPx
                        )
                        val shadowAlpha = (if (isDark) 0.24f else 0.10f) * (0.55f + 0.45f * animGlowStrength)
                        val shadowColor = Color.Black.copy(alpha = shadowAlpha)
                        val shadowStroke = Stroke(
                            width = 3.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val haloStroke = Stroke(
                            width = strokePx * if (edgeStyle == TopBoundaryEdgeStylePreset.NEON_BEAM) 3.4f else 2.5f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val baseEffectiveGlow = when (edgeStyle) {
                            TopBoundaryEdgeStylePreset.NEON_BEAM -> maxOf(animGlowStrength, 0.72f)
                            TopBoundaryEdgeStylePreset.PRISM_AURORA -> maxOf(animGlowStrength, 0.58f)
                            TopBoundaryEdgeStylePreset.SOFT_AMBIENT -> maxOf(animGlowStrength, 0.40f)
                            else -> if (isGlass) maxOf(animGlowStrength, 0.30f) else animGlowStrength
                        }
                        val isDynamicHalo = effectPreset == TopBoundaryEffectPreset.AURORA_FLOW ||
                            effectPreset == TopBoundaryEffectPreset.BREATHING_AURA
                        val staticHaloBrush = if (!isDynamicHalo && baseEffectiveGlow > 0.05f) {
                            val glowAlpha = (baseEffectiveGlow * if (isDark) 0.32f else 0.20f).coerceIn(0.05f, 0.42f)
                            buildSymmetricalEdgeBrush(
                                edgeStyle = edgeStyle,
                                primary = animPrimary,
                                secondary = animSecondary,
                                tertiary = animTertiary,
                                width = w,
                                alpha = glowAlpha,
                                phase = 0f
                            )
                        } else null

                        val fadeCapHeight = apexY + (depthPx * 0.55f + 10.dp.toPx()).coerceAtMost(h - apexY)
                        val fadeCapBrush = Brush.verticalGradient(
                            colors = listOf(
                                tintedDrawerTop.copy(alpha = drawerTopCapAlpha * 0.60f),
                                Color.Transparent
                            ),
                            startY = apexY + 2.dp.toPx(),
                            endY = fadeCapHeight
                        )
                        val fadeCapSize = Size(w, (fadeCapHeight - apexY).coerceAtLeast(0f))
                        val handleAnchorY = centerContourY(shapePreset, apexY, depthPx) + 8.5.dp.toPx()

                        onDrawBehind {
                            val effectPhase = effectPhaseState.value
                            val breathingFactor = if (effectPreset == TopBoundaryEffectPreset.BREATHING_AURA) {
                                0.78f + 0.34f * (0.5f + 0.5f * sin(effectPhase * 2.0 * PI).toFloat())
                            } else {
                                1f
                            }

                            // 1) Lightweight single-pass elevation shadow right above the top lip
                            drawPath(path = shadowPath, color = shadowColor, style = shadowStroke)

                            // 3) Outer ambient Monet halo along the exact contour
                            if (staticHaloBrush != null) {
                                drawPath(path = curvePath, brush = staticHaloBrush, style = haloStroke)
                            } else if (isDynamicHalo) {
                                val effectiveGlow = baseEffectiveGlow * breathingFactor
                                if (effectiveGlow > 0.05f) {
                                    val glowAlpha = (effectiveGlow * if (isDark) 0.32f else 0.20f).coerceIn(0.05f, 0.42f)
                                    val haloBrush = buildSymmetricalEdgeBrush(
                                        edgeStyle = edgeStyle,
                                        primary = animPrimary,
                                        secondary = animSecondary,
                                        tertiary = animTertiary,
                                        width = w,
                                        alpha = glowAlpha,
                                        phase = if (effectPreset == TopBoundaryEffectPreset.AURORA_FLOW) effectPhase else 0f
                                    )
                                    drawPath(path = curvePath, brush = haloBrush, style = haloStroke)
                                }
                            }

                            // 4) Soft top frosted cushion just below the rim
                            drawRect(
                                brush = fadeCapBrush,
                                topLeft = Offset(0f, apexY),
                                size = fadeCapSize
                            )

                            val flowPhase = if (effectPreset == TopBoundaryEffectPreset.AURORA_FLOW) effectPhase else 0f

                            // Render selected Edge Style with exact left-to-right symmetry
                            drawPrecisionTopEdge(
                                edgeStyle = edgeStyle,
                                shapePreset = shapePreset,
                                rimPath = curvePath,
                                innerBevelPath = innerBevelPath,
                                width = w,
                                apexY = apexY,
                                depthPx = depthPx,
                                strokePx = strokePx,
                                primary = animPrimary,
                                secondary = animSecondary,
                                tertiary = animTertiary,
                                isDark = isDark,
                                flowPhase = flowPhase
                            )

                            // Render silky animated overlay effects strictly along the exact symmetrical path
                            drawTopBoundaryAnimatedEffects(
                                effectPreset = effectPreset,
                                rimPath = curvePath,
                                shapePreset = shapePreset,
                                width = w,
                                apexY = apexY,
                                depthPx = depthPx,
                                strokePx = strokePx,
                                primary = animPrimary,
                                tertiary = animTertiary,
                                isDark = isDark,
                                phase = effectPhase,
                                tabBloomProgress = tabBloomWave.value
                            )

                            // Render centered precision Android 17 drawer grabber handle
                            drawPrecisionTopHandle(
                                handleStyle = handleStyle,
                                width = w,
                                anchorY = handleAnchorY,
                                primary = animPrimary,
                                tertiary = animTertiary,
                                isDark = isDark,
                                pulse = handlePulse.value
                            )
                        }
                    }
            )
        }
    }
}

/**
 * Symmetrical palindrome horizontal brush (`x = 0` .. `x = width`) so left-to-right and
 * right-to-left color transitions are always 100% mirror-identical.
 */
private fun buildSymmetricalEdgeBrush(
    edgeStyle: TopBoundaryEdgeStylePreset,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    width: Float,
    alpha: Float,
    phase: Float = 0f
): Brush {
    val safeAlpha = alpha.coerceIn(0f, 1f)
    // Optional gentle smooth phase blend keeping exact mirror symmetry!
    val blend = if (phase > 0f) 0.5f - 0.5f * cos(phase * 2.0 * PI).toFloat() else 0f
    val cEdge = lerp(primary, tertiary, blend * 0.65f)
    val cMid = lerp(secondary, primary, blend * 0.45f)
    val cCenter = lerp(tertiary, secondary, blend * 0.55f)

    val colors = when (edgeStyle) {
        TopBoundaryEdgeStylePreset.PRISM_AURORA -> listOf(
            Color(0xFF00E5FF).copy(alpha = safeAlpha),
            Color(0xFF7C4DFF).copy(alpha = safeAlpha),
            Color(0xFFFF4081).copy(alpha = safeAlpha),
            Color(0xFFFFD740).copy(alpha = safeAlpha),
            Color(0xFFFF4081).copy(alpha = safeAlpha),
            Color(0xFF7C4DFF).copy(alpha = safeAlpha),
            Color(0xFF00E5FF).copy(alpha = safeAlpha)
        )

        TopBoundaryEdgeStylePreset.METALLIC_CHROME -> listOf(
            Color(0xFF78909C).copy(alpha = safeAlpha),
            Color(0xFFECEFF1).copy(alpha = safeAlpha),
            Color(0xFF90A4AE).copy(alpha = safeAlpha),
            Color(0xFFFFFFFF).copy(alpha = safeAlpha),
            Color(0xFF90A4AE).copy(alpha = safeAlpha),
            Color(0xFFECEFF1).copy(alpha = safeAlpha),
            Color(0xFF78909C).copy(alpha = safeAlpha)
        )

        TopBoundaryEdgeStylePreset.GOLD_FILIGREE -> listOf(
            Color(0xFFB8860B).copy(alpha = safeAlpha),
            Color(0xFFF6D365).copy(alpha = safeAlpha),
            Color(0xFFFFF1B8).copy(alpha = safeAlpha),
            Color(0xFFF6D365).copy(alpha = safeAlpha),
            Color(0xFFB8860B).copy(alpha = safeAlpha)
        )

        TopBoundaryEdgeStylePreset.FROSTED_GLASS_RIM -> listOf(
            lerp(cEdge, Color.White, 0.52f).copy(alpha = safeAlpha * 0.72f),
            Color.White.copy(alpha = safeAlpha * 0.92f),
            lerp(cCenter, Color.White, 0.65f).copy(alpha = safeAlpha),
            Color.White.copy(alpha = safeAlpha * 0.92f),
            lerp(cEdge, Color.White, 0.52f).copy(alpha = safeAlpha * 0.72f)
        )

        else -> listOf(
            cEdge.copy(alpha = safeAlpha),
            cMid.copy(alpha = safeAlpha * 0.94f),
            cCenter.copy(alpha = safeAlpha),
            cMid.copy(alpha = safeAlpha * 0.94f),
            cEdge.copy(alpha = safeAlpha)
        )
    }

    return Brush.horizontalGradient(
        colors = colors,
        startX = 0f,
        endX = width
    )
}

private fun DrawScope.drawPrecisionTopEdge(
    edgeStyle: TopBoundaryEdgeStylePreset,
    shapePreset: TopBoundaryShapePreset,
    rimPath: Path,
    innerBevelPath: Path,
    width: Float,
    apexY: Float,
    depthPx: Float,
    strokePx: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isDark: Boolean,
    flowPhase: Float
) {
    val rimAlpha = if (isDark) 0.92f else 0.88f
    val mainBrush = buildSymmetricalEdgeBrush(
        edgeStyle = edgeStyle,
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        width = width,
        alpha = rimAlpha,
        phase = flowPhase
    )

    // Subtle specular glass catchlight used across most styles
    val specularPeak = if (isDark) 0.30f else 0.70f
    val specularBrush = Brush.horizontalGradient(
        colors = listOf(
            Color.White.copy(alpha = specularPeak * 0.16f),
            Color.White.copy(alpha = specularPeak * 0.70f),
            Color.White.copy(alpha = specularPeak),
            Color.White.copy(alpha = specularPeak * 0.70f),
            Color.White.copy(alpha = specularPeak * 0.16f)
        ),
        startX = 0f,
        endX = width
    )

    when (edgeStyle) {
        TopBoundaryEdgeStylePreset.SOFT_AMBIENT -> {
            // Ultra-minimal borderless edge: delicate inner specular hairline only
            drawPath(
                path = rimPath,
                brush = specularBrush,
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryEdgeStylePreset.DOUBLE_PRECISION -> {
            // Outer crisp Monet contour + precision parallel inner contour spaced 3.4dp below
            drawPath(
                path = rimPath,
                brush = mainBrush,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val secondPath = buildPrecisionTopBoundaryCurvePath(
                shape = shapePreset,
                width = width,
                apexY = apexY + (strokePx + 2.4.dp.toPx()),
                depth = depthPx
            )
            drawPath(
                path = secondPath,
                brush = buildSymmetricalEdgeBrush(
                    edgeStyle = edgeStyle,
                    primary = tertiary,
                    secondary = primary,
                    tertiary = secondary,
                    width = width,
                    alpha = rimAlpha * 0.56f,
                    phase = flowPhase
                ),
                style = Stroke(width = (strokePx * 0.58f).coerceAtLeast(1.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryEdgeStylePreset.NEON_BEAM -> {
            // Wide soft neon bloom + vivid mid-tube + incandescent white-hot inner filament
            drawPath(
                path = rimPath,
                brush = buildSymmetricalEdgeBrush(
                    edgeStyle = edgeStyle,
                    primary = primary,
                    secondary = secondary,
                    tertiary = tertiary,
                    width = width,
                    alpha = if (isDark) 0.45f else 0.30f,
                    phase = flowPhase
                ),
                style = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rimPath,
                brush = mainBrush,
                style = Stroke(width = strokePx * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rimPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.92f),
                        Color.White.copy(alpha = 0.55f)
                    ),
                    startX = 0f,
                    endX = width
                ),
                style = Stroke(width = (strokePx * 0.42f).coerceAtLeast(0.8.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryEdgeStylePreset.CRYSTAL_BEVEL -> {
            // 3D beveled crystal prism: dark subtle underside + refracted Monet mid-band + bright top catchlight
            val deepPath = buildPrecisionTopBoundaryCurvePath(
                shape = shapePreset,
                width = width,
                apexY = apexY + 2.6.dp.toPx(),
                depth = depthPx
            )
            drawPath(
                path = deepPath,
                color = Color.Black.copy(alpha = if (isDark) 0.35f else 0.14f),
                style = Stroke(width = strokePx * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = innerBevelPath,
                brush = mainBrush,
                style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rimPath,
                brush = specularBrush,
                style = Stroke(width = (strokePx * 0.65f).coerceAtLeast(1.1.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryEdgeStylePreset.DASHED_CYBER -> {
            // Precision subtle solid track + crisp symmetrical dashed tech accents
            drawPath(
                path = rimPath,
                brush = buildSymmetricalEdgeBrush(
                    edgeStyle = edgeStyle,
                    primary = primary,
                    secondary = secondary,
                    tertiary = tertiary,
                    width = width,
                    alpha = rimAlpha * 0.28f,
                    phase = flowPhase
                ),
                style = Stroke(width = strokePx * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val dashOn = 10.dp.toPx()
            val dashOff = 6.dp.toPx()
            drawPath(
                path = rimPath,
                brush = mainBrush,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashOn, dashOff), 0f)
                )
            )
        }

        TopBoundaryEdgeStylePreset.GOLD_FILIGREE -> {
            drawPath(
                path = innerBevelPath,
                brush = specularBrush,
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rimPath,
                brush = mainBrush,
                style = Stroke(width = strokePx * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val filigreeInner = buildPrecisionTopBoundaryCurvePath(
                shape = shapePreset,
                width = width,
                apexY = apexY + strokePx + 2.2.dp.toPx(),
                depth = depthPx
            )
            drawPath(
                path = filigreeInner,
                brush = buildSymmetricalEdgeBrush(
                    edgeStyle = edgeStyle,
                    primary = primary,
                    secondary = secondary,
                    tertiary = tertiary,
                    width = width,
                    alpha = 0.45f,
                    phase = flowPhase
                ),
                style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        else -> {
            // MONET_SILK, PRISM_AURORA, FROSTED_GLASS_RIM, METALLIC_CHROME
            drawPath(
                path = innerBevelPath,
                brush = specularBrush,
                style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rimPath,
                brush = mainBrush,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawTopBoundaryAnimatedEffects(
    effectPreset: TopBoundaryEffectPreset,
    rimPath: Path,
    shapePreset: TopBoundaryShapePreset,
    width: Float,
    apexY: Float,
    depthPx: Float,
    strokePx: Float,
    primary: Color,
    tertiary: Color,
    isDark: Boolean,
    phase: Float,
    tabBloomProgress: Float
) {
    // 1. Symmetrical center-outward silky sheen on tab switch / theme switch
    if (effectPreset != TopBoundaryEffectPreset.STATIC_CLEAN && tabBloomProgress in 0.01f..0.99f) {
        val fade = sin(tabBloomProgress * PI).toFloat().coerceIn(0f, 1f)
        val spread = (0.04f + tabBloomProgress * 0.48f).coerceIn(0.04f, 0.50f)
        val leftStop = (0.5f - spread).coerceIn(0.01f, 0.49f)
        val rightStop = (0.5f + spread).coerceIn(0.51f, 0.99f)
        val bloomPeak = (if (isDark) 0.72f else 0.85f) * fade
        val sweepBrush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                (leftStop - 0.08f).coerceAtLeast(0f) to Color.Transparent,
                leftStop to Color.White.copy(alpha = bloomPeak),
                0.5f to lerp(tertiary, Color.White, 0.6f).copy(alpha = bloomPeak * 0.45f),
                rightStop to Color.White.copy(alpha = bloomPeak),
                (rightStop + 0.08f).coerceAtMost(1f) to Color.Transparent,
                1f to Color.Transparent
            ),
            startX = 0f,
            endX = width
        )
        drawPath(
            path = rimPath,
            brush = sweepBrush,
            style = Stroke(width = strokePx * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // 2. Continuous scroll-aware symmetrical effects
    when (effectPreset) {
        TopBoundaryEffectPreset.SILK_SHIMMER -> {
            // Symmetrical twin silk ribbons gliding smoothly from center outward to left & right edges
            val p = phase.coerceIn(0f, 1f)
            val env = sin(p * PI).toFloat().coerceIn(0f, 1f)
            val dist = p * 0.48f
            val lPos = (0.5f - dist).coerceIn(0.02f, 0.49f)
            val rPos = (0.5f + dist).coerceIn(0.51f, 0.98f)
            val peak = (if (isDark) 0.52f else 0.74f) * env
            if (peak > 0.02f) {
                val silkBrush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color.Transparent,
                        (lPos - 0.10f).coerceAtLeast(0f) to Color.Transparent,
                        lPos to Color.White.copy(alpha = peak),
                        (lPos + 0.09f).coerceAtMost(0.5f) to Color.Transparent,
                        (rPos - 0.09f).coerceAtLeast(0.5f) to Color.Transparent,
                        rPos to Color.White.copy(alpha = peak),
                        (rPos + 0.10f).coerceAtMost(1f) to Color.Transparent,
                        1f to Color.Transparent
                    ),
                    startX = 0f,
                    endX = width
                )
                drawPath(
                    path = rimPath,
                    brush = silkBrush,
                    style = Stroke(width = strokePx * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        TopBoundaryEffectPreset.CENTER_PULSE -> {
            // Luminous pearl breathing at exact center apex + symmetrical ripple band
            val wave = sin(phase * PI).toFloat().coerceIn(0f, 1f)
            val centerAlpha = (if (isDark) 0.56f else 0.72f) * wave
            val halfSpan = 0.08f + phase * 0.36f
            val pulseBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    (0.5f - halfSpan).coerceAtLeast(0.01f) to Color.Transparent,
                    0.5f to lerp(primary, Color.White, 0.70f).copy(alpha = centerAlpha),
                    (0.5f + halfSpan).coerceAtMost(0.99f) to Color.Transparent,
                    1f to Color.Transparent
                ),
                startX = 0f,
                endX = width
            )
            drawPath(
                path = rimPath,
                brush = pulseBrush,
                style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryEffectPreset.LIQUID_GLINT -> {
            // Dual mirrored liquid-glass specular glints oscillating gracefully across shoulders
            val swing = 0.5f - 0.5f * cos(phase * 2.0 * PI).toFloat() // 0..1..0
            val offset = 0.08f + swing * 0.36f
            val lPos = (0.5f - offset).coerceIn(0.04f, 0.46f)
            val rPos = (0.5f + offset).coerceIn(0.54f, 0.96f)
            val glintAlpha = if (isDark) 0.62f else 0.84f
            val glintBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    (lPos - 0.06f).coerceAtLeast(0f) to Color.Transparent,
                    lPos to Color.White.copy(alpha = glintAlpha),
                    (lPos + 0.06f).coerceAtMost(0.5f) to Color.Transparent,
                    (rPos - 0.06f).coerceAtLeast(0.5f) to Color.Transparent,
                    rPos to Color.White.copy(alpha = glintAlpha),
                    (rPos + 0.06f).coerceAtMost(1f) to Color.Transparent,
                    1f to Color.Transparent
                ),
                startX = 0f,
                endX = width
            )
            drawPath(
                path = rimPath,
                brush = glintBrush,
                style = Stroke(width = strokePx * 1.35f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryEffectPreset.STARLIGHT_SPARK -> {
            // 3 symmetrical pairs of soft starlight pearls twinkling along the upper contour
            val anchors = floatArrayOf(0.14f, 0.31f, 0.50f)
            val sparkBaseY = centerContourY(shapePreset, apexY, depthPx)
            anchors.forEachIndexed { idx, frac ->
                val twinkle = 0.5f + 0.5f * sin((phase * 2.0 * PI) + idx * 2.1).toFloat()
                val alpha = (0.15f + twinkle * 0.72f).coerceIn(0f, 0.9f)
                val radius = (1.6.dp.toPx() + twinkle * 1.8.dp.toPx())
                val approxY = if (frac == 0.50f) sparkBaseY else apexY + depthPx * (1f - (frac * 2f)).coerceIn(0f, 1f) * 0.35f
                val positions = if (abs(frac - 0.5f) < 0.01f) {
                    floatArrayOf(width * 0.5f)
                } else {
                    floatArrayOf(width * frac, width * (1f - frac))
                }
                positions.forEach { cx ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = alpha),
                                tertiary.copy(alpha = alpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(cx, approxY),
                            radius = radius * 2.4f
                        ),
                        radius = radius * 2.4f,
                        center = Offset(cx, approxY)
                    )
                }
            }
        }

        else -> Unit
    }
}

private fun DrawScope.drawPrecisionTopHandle(
    handleStyle: TopBoundaryHandleStylePreset,
    width: Float,
    anchorY: Float,
    primary: Color,
    tertiary: Color,
    isDark: Boolean,
    pulse: Float
) {
    if (handleStyle == TopBoundaryHandleStylePreset.HIDDEN) return

    val safeY = anchorY.coerceAtLeast(4.dp.toPx())
    val pillAlpha = (0.72f + 0.24f * pulse).coerceAtMost(0.96f)
    val sheenAlpha = if (isDark) 0.24f else 0.48f

    when (handleStyle) {
        TopBoundaryHandleStylePreset.ANDROID_17_PILL -> {
            val pillW = (40.dp + 10.dp * pulse).toPx().coerceAtMost(width * 0.26f)
            val pillH = 4.dp.toPx()
            val left = (width - pillW) * 0.5f
            val corner = CornerRadius(pillH * 0.5f, pillH * 0.5f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        primary.copy(alpha = pillAlpha),
                        tertiary.copy(alpha = pillAlpha),
                        primary.copy(alpha = pillAlpha)
                    ),
                    startX = left,
                    endX = left + pillW
                ),
                topLeft = Offset(left, safeY),
                size = Size(pillW, pillH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = Color.White.copy(alpha = sheenAlpha),
                topLeft = Offset(left + 1.dp.toPx(), safeY + 0.5.dp.toPx()),
                size = Size((pillW - 2.dp.toPx()).coerceAtLeast(0f), pillH * 0.42f),
                cornerRadius = CornerRadius(pillH * 0.35f, pillH * 0.35f)
            )
        }

        TopBoundaryHandleStylePreset.DUAL_DOTS_PILL -> {
            val pillW = (32.dp + 8.dp * pulse).toPx().coerceAtMost(width * 0.22f)
            val pillH = 3.8.dp.toPx()
            val left = (width - pillW) * 0.5f
            val centerY = safeY + pillH * 0.5f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(primary.copy(alpha = pillAlpha), tertiary.copy(alpha = pillAlpha), primary.copy(alpha = pillAlpha)),
                    startX = left,
                    endX = left + pillW
                ),
                topLeft = Offset(left, safeY),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
            )
            val dotGap = 6.5.dp.toPx() + 2.dp.toPx() * pulse
            val dotR = 2.dp.toPx()
            drawCircle(color = primary.copy(alpha = pillAlpha * 0.82f), radius = dotR, center = Offset(left - dotGap, centerY))
            drawCircle(color = primary.copy(alpha = pillAlpha * 0.82f), radius = dotR, center = Offset(left + pillW + dotGap, centerY))
        }

        TopBoundaryHandleStylePreset.SLIM_NEEDLE -> {
            val pillW = (58.dp + 12.dp * pulse).toPx().coerceAtMost(width * 0.34f)
            val pillH = 2.4.dp.toPx()
            val left = (width - pillW) * 0.5f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        primary.copy(alpha = pillAlpha * 0.25f),
                        primary.copy(alpha = pillAlpha),
                        tertiary.copy(alpha = pillAlpha),
                        primary.copy(alpha = pillAlpha),
                        primary.copy(alpha = pillAlpha * 0.25f)
                    ),
                    startX = left,
                    endX = left + pillW
                ),
                topLeft = Offset(left, safeY + 0.8.dp.toPx()),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
            )
        }

        TopBoundaryHandleStylePreset.CHEVRON_GRIP -> {
            val halfSpan = (12.dp + 3.dp * pulse).toPx()
            val lift = 3.2.dp.toPx()
            val cx = width * 0.5f
            val chev = Path().apply {
                moveTo(cx - halfSpan, safeY + lift)
                lineTo(cx, safeY)
                lineTo(cx + halfSpan, safeY + lift)
            }
            drawPath(
                path = chev,
                brush = Brush.horizontalGradient(
                    colors = listOf(primary.copy(alpha = pillAlpha), tertiary.copy(alpha = pillAlpha), primary.copy(alpha = pillAlpha)),
                    startX = cx - halfSpan,
                    endX = cx + halfSpan
                ),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        TopBoundaryHandleStylePreset.WIDE_BAR -> {
            val pillW = (66.dp + 10.dp * pulse).toPx().coerceAtMost(width * 0.38f)
            val pillH = 4.6.dp.toPx()
            val left = (width - pillW) * 0.5f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        primary.copy(alpha = pillAlpha),
                        tertiary.copy(alpha = pillAlpha),
                        primary.copy(alpha = pillAlpha)
                    ),
                    startX = left,
                    endX = left + pillW
                ),
                topLeft = Offset(left, safeY),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = sheenAlpha),
                topLeft = Offset(left + 1.5.dp.toPx(), safeY + 0.6.dp.toPx()),
                size = Size((pillW - 3.dp.toPx()).coerceAtLeast(0f), pillH * 0.40f),
                cornerRadius = CornerRadius(pillH * 0.35f, pillH * 0.35f)
            )
        }

        TopBoundaryHandleStylePreset.HIDDEN -> Unit
    }
}
