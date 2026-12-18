package com.bukukredit.bukukredit.ui.theme

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.graphics.luminance
import com.bukukredit.bukukredit.service.AdaptiveBatteryProfile
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.data.preferences.AmbientMotionStyle
import com.bukukredit.bukukredit.data.preferences.AnimationPreset
import com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.BackdropStylePreset
import com.bukukredit.bukukredit.data.preferences.BlurStylePreset
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.FrameColorPreset
import com.bukukredit.bukukredit.data.preferences.FramePressEffectPreset
import com.bukukredit.bukukredit.data.preferences.FrameStylePreset
import com.bukukredit.bukukredit.data.preferences.GestureScrollRuntime
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences
import com.bukukredit.bukukredit.data.preferences.NavIndicatorStylePreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToLong
import kotlin.math.sin

// Material 3 Emphasized, Ultra-Velvet Expo & Soft Exit curves tuned for ultra-gentle 60–120Hz motion
private val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
private val FluidExpoOutEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
private val VelvetExitEasing = CubicBezierEasing(0.32f, 0.0f, 0.16f, 1.0f)

// Pre-allocated static geometry tables so Canvas.onDraw allocates ZERO objects per frame
private val AMBIENT_BUBBLE_SPECS = arrayOf(
    floatArrayOf(0.16f, 0.00f, 0.17f),
    floatArrayOf(0.42f, 0.28f, 0.13f),
    floatArrayOf(0.76f, 0.55f, 0.21f),
    floatArrayOf(0.88f, 0.14f, 0.12f),
    floatArrayOf(0.28f, 0.72f, 0.16f),
    floatArrayOf(0.62f, 0.85f, 0.14f)
)

private val AMBIENT_STAR_COORDS = arrayOf(
    floatArrayOf(0.12f, 0.12f), floatArrayOf(0.34f, 0.08f),
    floatArrayOf(0.68f, 0.14f), floatArrayOf(0.88f, 0.22f),
    floatArrayOf(0.20f, 0.34f), floatArrayOf(0.52f, 0.28f),
    floatArrayOf(0.78f, 0.44f), floatArrayOf(0.14f, 0.58f),
    floatArrayOf(0.42f, 0.62f), floatArrayOf(0.85f, 0.70f),
    floatArrayOf(0.26f, 0.84f), floatArrayOf(0.64f, 0.88f)
)

/**
 * Coordinates global active scroll status so expensive background infinite animations
 * (ambient backdrop shaders & hero shimmer) automatically pause during active fling/drag
 * gestures, dedicating 100% of Choreographer CPU/GPU budget to silky-smooth scrolling.
 */
object ScrollPerformanceGate {
    private val activeScrollCount = AtomicInteger(0)
    var isActivelyScrolling by mutableStateOf(false)
        private set

    internal fun onScrollStarted() {
        if (activeScrollCount.incrementAndGet() > 0) {
            if (GestureScrollRuntime.current.shaderFreezeDuringScroll) {
                isActivelyScrolling = true
            }
            DisplayRefreshCoordinator.pulseInteractionBoost()
        }
    }

    internal fun onScrollStopped() {
        val remaining = activeScrollCount.decrementAndGet().coerceAtLeast(0)
        if (remaining == 0) {
            activeScrollCount.set(0)
            isActivelyScrolling = false
            DisplayRefreshCoordinator.pulseInteractionBoost()
        }
    }
}

/**
 * Coordinates active horizontal tab switch transitions (Tahap 1) so the root ambient backdrop
 * remains 100% stationary while only floating tab sheets glide left/right over it.
 */
object TabTransitionGate {
    var isTransitioning by mutableStateOf(false)
        internal set
}

/**
 * Adaptive High Refresh Rate (LTPO / VRR) coordinator:
 * Requests full 90/120Hz display refresh instantly on any touch, scroll, fling, or screen transition,
 * and honors the user's [GestureScrollPreferences.touchBoostHoldMs] and [GestureScrollPreferences.framePacingMode].
 */
object DisplayRefreshCoordinator {
    const val BOOST_WINDOW_MS = 1_100L
    private val lastInteractionUptimeMs = AtomicLong(0L)
    private val _interactionTick = MutableStateFlow(0L)
    val interactionTick: StateFlow<Long> = _interactionTick.asStateFlow()

    fun pulseInteractionBoost() {
        if (com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.shouldThrottleHighRefreshRate()) {
            return
        }
        val now = SystemClock.uptimeMillis()
        val prev = lastInteractionUptimeMs.get()
        val coalesceMs = GestureScrollRuntime.current.framePacingMode.boostCoalesceMs
        if (now - prev >= coalesceMs) {
            lastInteractionUptimeMs.set(now)
            _interactionTick.value = now
        }
    }

    fun remainingBoostMillis(): Long {
        val holdWindow = GestureScrollRuntime.current.touchBoostHoldMs.coerceIn(300L, 3000L)
        val elapsed = SystemClock.uptimeMillis() - lastInteractionUptimeMs.get()
        return (holdWindow - elapsed).coerceAtLeast(0L)
    }
}

/**
 * Tracks a [LazyListState]'s scroll activity and notifies [ScrollPerformanceGate] with the user's
 * configured [GestureScrollPreferences.scrollSettleCooldownMs] margin so rapid consecutive swipes
 * stay completely stutter-free.
 */
@Composable
fun BindScrollPerformanceGate(listState: LazyListState) {
    var reportedActive by remember(listState) { mutableStateOf(false) }
    val settleCooldownMs = LocalGestureScrollPreferences.current.scrollSettleCooldownMs.coerceIn(40L, 260L)

    LaunchedEffect(listState, settleCooldownMs) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    if (!reportedActive) {
                        reportedActive = true
                        ScrollPerformanceGate.onScrollStarted()
                    }
                } else if (reportedActive) {
                    delay(settleCooldownMs)
                    if (!listState.isScrollInProgress && reportedActive) {
                        reportedActive = false
                        ScrollPerformanceGate.onScrollStopped()
                    }
                }
            }
    }

    DisposableEffect(listState) {
        onDispose {
            if (reportedActive) {
                reportedActive = false
                ScrollPerformanceGate.onScrollStopped()
            }
        }
    }
}

@Composable
fun BindScrollPerformanceGate(scrollState: ScrollState) {
    var reportedActive by remember(scrollState) { mutableStateOf(false) }
    val settleCooldownMs = LocalGestureScrollPreferences.current.scrollSettleCooldownMs.coerceIn(40L, 260L)

    LaunchedEffect(scrollState, settleCooldownMs) {
        snapshotFlow { scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    if (!reportedActive) {
                        reportedActive = true
                        ScrollPerformanceGate.onScrollStarted()
                    }
                } else if (reportedActive) {
                    delay(settleCooldownMs)
                    if (!scrollState.isScrollInProgress && reportedActive) {
                        reportedActive = false
                        ScrollPerformanceGate.onScrollStopped()
                    }
                }
            }
    }

    DisposableEffect(scrollState) {
        onDispose {
            if (reportedActive) {
                reportedActive = false
                ScrollPerformanceGate.onScrollStopped()
            }
        }
    }
}

/**
 * Tahap 7 GPU Optimization: Zero real-time RenderEffect / Modifier.blur on Android views.
 * Pure glassmorphism (translucent gradients + specular strokes) is rendered with zero GPU blur passes
 * so mid-to-low-spec phones maintain silky 60/90/120fps without thermal throttling.
 */
fun Modifier.optionalStaticBlur(radiusDp: Float): Modifier = this

/**
 * Builds ultra-responsive, silky screen/tab transitions driven by [AppAppearancePreferences.animationPreset],
 * [AppAppearancePreferences.animationSpeed], and [AppAppearancePreferences.smoothnessPreset].
 */
fun buildTabTransitionSpec(
    appearance: AppAppearancePreferences,
    forward: Boolean
): ContentTransform {
    val snappyBase = when (appearance.animationPreset) {
        AnimationPreset.NONE -> 0
        AnimationPreset.FAST -> 160
        AnimationPreset.SMOOTH -> 320
        AnimationPreset.BOUNCY -> 350
        AnimationPreset.ZOOM_FADE -> 300
        AnimationPreset.VERTICAL_LIFT -> 310
        AnimationPreset.FLIP_DEPTH -> 340
        AnimationPreset.CINEMATIC -> 400
        AnimationPreset.FLOAT_GLIDE -> 310
        AnimationPreset.GLASS_MORPH -> 330
        AnimationPreset.SILK_PARALLAX -> 360
        AnimationPreset.SPRING_FLOAT -> 340
    }
    val dur = appearance.scaledDurationMs(snappyBase)
    val exitDur = (dur * 0.68f).toInt().coerceAtLeast(if (dur == 0) 0 else 72)
    val smoothness = appearance.smoothnessPreset

    return when (appearance.animationPreset) {
        AnimationPreset.NONE -> {
            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
        }

        AnimationPreset.FAST -> {
            fadeIn(tween(dur, easing = FluidExpoOutEasing)) togetherWith
                fadeOut(tween(exitDur, easing = VelvetExitEasing))
        }

        AnimationPreset.BOUNCY -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(
                    dampingRatio = (smoothness.springDamping - 0.12f).coerceIn(0.72f, 0.90f),
                    stiffness = (smoothness.springStiffness * 0.72f).coerceIn(200f, 340f)
                )
            )) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    scaleOut(targetScale = 1.015f, animationSpec = tween(exitDur, easing = VelvetExitEasing))
                )
        }

        AnimationPreset.ZOOM_FADE -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + scaleIn(
                initialScale = 0.965f,
                animationSpec = tween(dur, easing = FluidExpoOutEasing)
            )) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    scaleOut(targetScale = 0.98f, animationSpec = tween(exitDur, easing = VelvetExitEasing))
                )
        }

        AnimationPreset.VERTICAL_LIFT -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + slideInVertically(
                tween(dur, easing = FluidExpoOutEasing)
            ) { it / 22 }) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    slideOutVertically(tween(exitDur, easing = VelvetExitEasing)) { -it / 32 }
                )
        }

        AnimationPreset.FLIP_DEPTH -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + scaleIn(
                initialScale = 0.95f,
                animationSpec = tween(dur, easing = FluidExpoOutEasing)
            ) + slideInHorizontally(tween(dur, easing = FluidExpoOutEasing)) {
                if (forward) it / 16 else -it / 16
            }) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) + scaleOut(
                    targetScale = 0.97f,
                    animationSpec = tween(exitDur, easing = VelvetExitEasing)
                ) + slideOutHorizontally(tween(exitDur, easing = VelvetExitEasing)) {
                    if (forward) -it / 22 else it / 22
                }
                )
        }

        AnimationPreset.CINEMATIC -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + slideInHorizontally(
                tween(dur, easing = FluidExpoOutEasing)
            ) {
                if (forward) it / 18 else -it / 18
            } + scaleIn(initialScale = 0.978f, animationSpec = tween(dur, easing = FluidExpoOutEasing))) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    slideOutHorizontally(tween(exitDur, easing = VelvetExitEasing)) {
                        if (forward) -it / 26 else it / 26
                    }
                )
        }

        AnimationPreset.FLOAT_GLIDE -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + slideInHorizontally(
                tween(dur, easing = FluidExpoOutEasing)
            ) {
                if (forward) (it * 0.08f).toInt() else -(it * 0.08f).toInt()
            } + scaleIn(initialScale = 0.986f, animationSpec = tween(dur, easing = FluidExpoOutEasing))) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    slideOutHorizontally(tween(exitDur, easing = VelvetExitEasing)) {
                        if (forward) -(it * 0.05f).toInt() else (it * 0.05f).toInt()
                    }
                )
        }

        AnimationPreset.GLASS_MORPH -> {
            (fadeIn(tween(dur, easing = EmphasizedDecelerateEasing)) + scaleIn(
                initialScale = 0.962f,
                animationSpec = tween(dur, easing = EmphasizedDecelerateEasing)
            )) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    scaleOut(targetScale = 1.018f, animationSpec = tween(exitDur, easing = VelvetExitEasing))
                )
        }

        AnimationPreset.SILK_PARALLAX -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + slideInHorizontally(
                tween(dur, easing = FluidExpoOutEasing)
            ) {
                if (forward) (it * 0.14f).toInt() else -(it * 0.14f).toInt()
            }) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    slideOutHorizontally(tween(exitDur, easing = VelvetExitEasing)) {
                        if (forward) -(it * 0.04f).toInt() else (it * 0.04f).toInt()
                    }
                )
        }

        AnimationPreset.SPRING_FLOAT -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + slideInHorizontally(
                spring(
                    dampingRatio = (smoothness.springDamping - 0.06f).coerceIn(0.76f, 0.92f),
                    stiffness = (smoothness.springStiffness * 0.92f).coerceIn(280f, 520f)
                )
            ) {
                if (forward) (it * 0.09f).toInt() else -(it * 0.09f).toInt()
            } + scaleIn(
                initialScale = 0.974f,
                animationSpec = spring(
                    dampingRatio = (smoothness.springDamping - 0.06f).coerceIn(0.76f, 0.92f),
                    stiffness = (smoothness.springStiffness * 0.92f).coerceIn(280f, 520f)
                )
            )) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    scaleOut(targetScale = 0.985f, animationSpec = tween(exitDur, easing = VelvetExitEasing))
                )
        }

        AnimationPreset.SMOOTH -> {
            (fadeIn(tween(dur, easing = FluidExpoOutEasing)) + slideInHorizontally(
                tween(dur, easing = FluidExpoOutEasing)
            ) {
                if (forward) (it * 0.11f).toInt() else -(it * 0.11f).toInt()
            } + scaleIn(
                initialScale = 0.978f,
                animationSpec = tween(dur, easing = FluidExpoOutEasing)
            )) togetherWith (
                fadeOut(tween(exitDur, easing = VelvetExitEasing)) +
                    slideOutHorizontally(tween(exitDur, easing = VelvetExitEasing)) {
                        if (forward) -(it * 0.07f).toInt() else (it * 0.07f).toInt()
                    } +
                    scaleOut(targetScale = 0.985f, animationSpec = tween(exitDur, easing = VelvetExitEasing))
                )
        }
    }
}

/**
 * Reusable silky directional transition for in-screen segmented tabs, report periods, and filter views.
 */
fun buildSubSectionTransition(
    appearance: AppAppearancePreferences,
    forward: Boolean
): ContentTransform {
    if (appearance.animationPreset == AnimationPreset.NONE) {
        return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    }
    val enterMs = appearance.scaledDurationMs(220).coerceIn(110, 300)
    val exitMs = (enterMs * 0.62f).toInt().coerceIn(80, 190)
    return (
        fadeIn(tween(enterMs, easing = FluidExpoOutEasing)) +
            slideInHorizontally(tween(enterMs, easing = FluidExpoOutEasing)) { width ->
                if (forward) (width * 0.08f).toInt() else -(width * 0.08f).toInt()
            } +
            scaleIn(
                initialScale = 0.98f,
                animationSpec = tween(enterMs, easing = FluidExpoOutEasing)
            )
        ) togetherWith (
        fadeOut(tween(exitMs, easing = VelvetExitEasing)) +
            slideOutHorizontally(tween(exitMs, easing = VelvetExitEasing)) { width ->
                if (forward) -(width * 0.05f).toInt() else (width * 0.05f).toInt()
            } +
            scaleOut(
                targetScale = 0.988f,
                animationSpec = tween(exitMs, easing = VelvetExitEasing)
            )
        )
}

/**
 * Zero-allocation, scroll-aware ambient backdrop using [drawWithCache] so all RadialGradient
 * and LinearGradient shaders are cached once per size/theme change (ZERO per-frame shader allocations).
 * Automatically freezes frame ticks during active scrolling via [ScrollPerformanceGate].
 */
@Composable
fun AnimatedAmbientBackdrop(
    appearance: AppAppearancePreferences,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val background = MaterialTheme.colorScheme.background

    val isGlassMode = appearance.themeMode == AppThemeMode.GLASS ||
        appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
        appearance.themeMode == AppThemeMode.GLASS_DARK ||
        appearance.themeMode == AppThemeMode.AURORA_GLASS ||
        appearance.cardStyle == CardStylePreset.GLASS ||
        appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
        appearance.cardStyle == CardStylePreset.GRADIENT_GLASS
    val blurDp = if (isGlassMode) {
        appearance.blurRadiusDp.coerceAtLeast(12f)
    } else {
        appearance.blurRadiusDp
    }

    val motion = if (
        appearance.animationPreset == AnimationPreset.NONE ||
        appearance.smoothnessPreset == AnimationSmoothnessPreset.BATTERY_SAVER
    ) {
        AmbientMotionStyle.OFF
    } else {
        appearance.ambientMotion
    }

    val shouldDrawCanvas = appearance.blurBackdropEnabled && (
        blurDp > 0f ||
            isGlassMode ||
            motion != AmbientMotionStyle.OFF ||
            appearance.backdropStyle != BackdropStylePreset.SYSTEM_CLEAN
        )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
    ) {
        if (shouldDrawCanvas) {
            val speed = appearance.animationSpeed.coerceIn(0.5f, 2.0f)
            val cycleMs = (10_500f / speed).toInt().coerceIn(4500, 18000)
            val phaseState = remember { mutableFloatStateOf(0f) }

            if (motion != AmbientMotionStyle.OFF) {
                val guardianSnap by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
                val perfSnap by com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()
                val pauseBg = guardianSnap.settings.pauseAnimationsInBackground
                val pauseScroll = guardianSnap.settings.autoDisableBlurWhileScrolling
                val isDeepEco = guardianSnap.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO ||
                    (perfSnap.settings.thermalBatteryGuardEnabled && perfSnap.thermalThrottleActive) ||
                    (perfSnap.settings.jankAutoTunerEnabled && perfSnap.jankMitigationActive)
                val lifecycleOwner = LocalLifecycleOwner.current
                val windowInfo = LocalWindowInfo.current
                val context = LocalContext.current
                val powerManager = remember(context) {
                    context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                }
                LaunchedEffect(motion, cycleMs, lifecycleOwner, windowInfo, pauseBg, pauseScroll, isDeepEco) {
                    if (isDeepEco) return@LaunchedEffect
                    val loopBlock: suspend () -> Unit = {
                        var lastStepUptimeMs = 0L
                        var elapsedActiveMs = 0L
                        val maxContinuousIdleMs = cycleMs.toLong().coerceAtMost(8_000L)
                        while (true) {
                            if (pauseBg && !windowInfo.isWindowFocused) {
                                lastStepUptimeMs = 0L
                                snapshotFlow { windowInfo.isWindowFocused }
                                    .first { it }
                                continue
                            }
                            // Keep root ambient backdrop 100% stationary during
                            // BOTH vertical scrolling and horizontal tab switches!
                            if (ScrollPerformanceGate.isActivelyScrolling || TabTransitionGate.isTransitioning) {
                                lastStepUptimeMs = 0L
                                elapsedActiveMs = 0L
                                snapshotFlow {
                                    ScrollPerformanceGate.isActivelyScrolling || TabTransitionGate.isTransitioning
                                }.first { !it }
                                continue
                            }
                            // After one smooth ambient cycle while completely idle, rest GPU until next scroll/tab interaction
                            if (elapsedActiveMs >= maxContinuousIdleMs) {
                                lastStepUptimeMs = 0L
                                snapshotFlow {
                                    ScrollPerformanceGate.isActivelyScrolling || TabTransitionGate.isTransitioning
                                }.first { it }
                                elapsedActiveMs = 0L
                                continue
                            }
                            // Low-overhead ~15fps ambient drift saves ~85% GPU power vs high-refresh redraws
                            val stepDelayMs = if (powerManager?.isPowerSaveMode == true) 110L else 66L
                            delay(stepDelayMs)
                            withFrameNanos {
                                val nowMs = SystemClock.uptimeMillis()
                                if (lastStepUptimeMs != 0L) {
                                    val dtMs = (nowMs - lastStepUptimeMs).coerceIn(0L, 180L).toFloat()
                                    if (dtMs > 0f) {
                                        elapsedActiveMs += dtMs.toLong()
                                        phaseState.floatValue = (phaseState.floatValue + dtMs / cycleMs) % 1f
                                    }
                                }
                                lastStepUptimeMs = nowMs
                            }
                        }
                    }
                    if (pauseBg) {
                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            loopBlock()
                        }
                    } else {
                        loopBlock()
                    }
                }
            }

            val softnessBoost = 1f + (blurDp.coerceIn(0f, 36f) / 34f)
            val intensity = appearance.backdropIntensity.coerceIn(0.2f, 1.6f)
            val baseAlphaScale = if (blurDp > 0f) (0.85f + (blurDp.coerceIn(0f, 36f) / 96f)).coerceAtMost(1.22f) else 0.92f
            val alphaScale = (baseAlphaScale * intensity).coerceIn(0.15f, 1.65f)
            val isDarkBg = background.luminance() < 0.5f

            val backdropPreset = appearance.backdropStyle
            val isLiquidGlassBackdrop = backdropPreset.isLiquidGlassBackdrop
            val useRichBackdropPreset = !isLiquidGlassBackdrop &&
                backdropPreset != BackdropStylePreset.SYSTEM_CLEAN &&
                backdropPreset != BackdropStylePreset.IOS_VIBRANCY_MESH
            val isWin11Blur = !useRichBackdropPreset && (
                appearance.glassMaterialStyle == GlassMaterialStyle.WINDOWS_11_ACRYLIC ||
                    appearance.blurPreset == BlurStylePreset.WINDOWS_11_MICA
                )
            val isIphoneBlur = !useRichBackdropPreset && (
                backdropPreset == BackdropStylePreset.IOS_VIBRANCY_MESH ||
                    appearance.glassMaterialStyle == GlassMaterialStyle.IPHONE_VIBRANCY ||
                    appearance.blurPreset == BlurStylePreset.IPHONE_IOS_BLUR
                )
            val isHarmonyBlur = !useRichBackdropPreset && (
                appearance.glassMaterialStyle == GlassMaterialStyle.HARMONY_OS_FROST ||
                    appearance.blurPreset == BlurStylePreset.HARMONY_OS_BLUR
                )

            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width.coerceAtLeast(1f)
                        val h = size.height.coerceAtLeast(1f)

                        // Pre-allocate ALL OS-authentic & ambient gradient shaders ONCE per size/theme!
                        val rPrimary = (w * 0.64f * softnessBoost).coerceAtLeast(1f)
                        val rSecondary = (w * 0.54f * softnessBoost).coerceAtLeast(1f)
                        val rTertiary = (w * 0.58f * softnessBoost).coerceAtLeast(1f)

                        // Windows 11 Mica/Acrylic Bloom wallpaper shaders (overlapping Fluent cobalt-azure-ice petals + Mica veil)
                        val win11BloomMainR = (w * 0.88f * (0.85f + blurDp / 68f)).coerceAtLeast(1f)
                        val win11BloomCyanR = (w * 0.72f * (0.85f + blurDp / 68f)).coerceAtLeast(1f)
                        val win11BloomIndigoR = (w * 0.78f * (0.85f + blurDp / 68f)).coerceAtLeast(1f)
                        val win11Cobalt = if (isDarkBg) Color(0xFF005FB8) else Color(0xFF0078D4)
                        val win11Azure = if (isDarkBg) Color(0xFF2B88D8) else Color(0xFF4CC2FF)
                        val win11Ice = if (isDarkBg) Color(0xFF4B6EF5) else Color(0xFF86D7FF)
                        val win11MainBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to win11Cobalt.copy(alpha = (if (isDarkBg) 0.44f else 0.30f) * alphaScale.coerceAtMost(1.35f)),
                                0.42f to win11Azure.copy(alpha = (if (isDarkBg) 0.24f else 0.20f) * alphaScale.coerceAtMost(1.35f)),
                                0.78f to win11Ice.copy(alpha = (if (isDarkBg) 0.09f else 0.10f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = win11BloomMainR
                        )
                        val win11CyanBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to win11Azure.copy(alpha = (if (isDarkBg) 0.36f else 0.34f) * alphaScale.coerceAtMost(1.35f)),
                                0.55f to win11Ice.copy(alpha = (if (isDarkBg) 0.14f else 0.16f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = win11BloomCyanR
                        )
                        val win11IndigoBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to win11Ice.copy(alpha = (if (isDarkBg) 0.28f else 0.22f) * alphaScale.coerceAtMost(1.35f)),
                                0.58f to win11Cobalt.copy(alpha = (if (isDarkBg) 0.12f else 0.08f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = win11BloomIndigoR
                        )
                        val win11MicaVeil = Brush.verticalGradient(
                            colors = listOf(
                                background.copy(alpha = if (isDarkBg) 0.56f else 0.54f),
                                background.copy(alpha = if (isDarkBg) 0.42f else 0.40f),
                                background.copy(alpha = if (isDarkBg) 0.62f else 0.60f)
                            )
                        )

                        // iPhone (iOS) High-Vibrancy Mesh Frost shaders (vivid Apple Blue, Iris Violet, Sky Cyan, Warm Coral + creamy frost veil)
                        val iosMeshR1 = (w * 0.84f * (0.90f + blurDp / 64f)).coerceAtLeast(1f)
                        val iosMeshR2 = (w * 0.78f * (0.90f + blurDp / 64f)).coerceAtLeast(1f)
                        val iosMeshR3 = (w * 0.74f * (0.90f + blurDp / 64f)).coerceAtLeast(1f)
                        val iosMeshR4 = (w * 0.68f * (0.90f + blurDp / 64f)).coerceAtLeast(1f)
                        val iosBlueBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF007AFF).copy(alpha = (if (isDarkBg) 0.42f else 0.28f) * alphaScale.coerceAtMost(1.35f)),
                                0.52f to Color(0xFF5AC8FA).copy(alpha = (if (isDarkBg) 0.18f else 0.16f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = iosMeshR1
                        )
                        val iosIrisBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF5856D6).copy(alpha = (if (isDarkBg) 0.38f else 0.24f) * alphaScale.coerceAtMost(1.35f)),
                                0.54f to Color(0xFFAF52DE).copy(alpha = (if (isDarkBg) 0.16f else 0.12f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = iosMeshR2
                        )
                        val iosCoralBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFFFF375F).copy(alpha = (if (isDarkBg) 0.26f else 0.18f) * alphaScale.coerceAtMost(1.35f)),
                                0.56f to Color(0xFFFF9F0A).copy(alpha = (if (isDarkBg) 0.11f else 0.09f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = iosMeshR3
                        )
                        val iosCyanBrush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF64D2FF).copy(alpha = (if (isDarkBg) 0.32f else 0.26f) * alphaScale.coerceAtMost(1.35f)),
                                0.60f to Color(0xFF30D158).copy(alpha = (if (isDarkBg) 0.10f else 0.08f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = iosMeshR4
                        )
                        val iosFrostVeil = Brush.verticalGradient(
                            colors = listOf(
                                background.copy(alpha = if (isDarkBg) 0.48f else 0.58f),
                                background.copy(alpha = if (isDarkBg) 0.36f else 0.46f),
                                background.copy(alpha = if (isDarkBg) 0.58f else 0.64f)
                            )
                        )

                        // HarmonyOS Atmospheric Light & Porcelain Depth shaders (centered sapphire halo + soft lilac/cyan silk rings)
                        val harmonyAuraR = (w * 0.96f * (0.86f + blurDp / 66f)).coerceAtLeast(1f)
                        val harmonyRingR = (w * 0.68f * (0.86f + blurDp / 66f)).coerceAtLeast(1f)
                        val harmonyLowerR = (w * 0.80f * (0.86f + blurDp / 66f)).coerceAtLeast(1f)
                        val harmonyTopHalo = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF0A59F7).copy(alpha = (if (isDarkBg) 0.46f else 0.28f) * alphaScale.coerceAtMost(1.35f)),
                                0.36f to Color(0xFF4E8CFF).copy(alpha = (if (isDarkBg) 0.28f else 0.20f) * alphaScale.coerceAtMost(1.35f)),
                                0.68f to Color(0xFF56CCF2).copy(alpha = (if (isDarkBg) 0.13f else 0.11f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = harmonyAuraR
                        )
                        val harmonyPearlRing = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = if (isDarkBg) 0.16f else 0.48f),
                                0.45f to Color(0xFF8B7CFF).copy(alpha = (if (isDarkBg) 0.24f else 0.15f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = harmonyRingR
                        )
                        val harmonyLowerMist = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF38BDF8).copy(alpha = (if (isDarkBg) 0.28f else 0.20f) * alphaScale.coerceAtMost(1.35f)),
                                0.55f to Color(0xFF7B61FF).copy(alpha = (if (isDarkBg) 0.16f else 0.10f) * alphaScale.coerceAtMost(1.35f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = harmonyLowerR
                        )
                        val harmonyPorcelainVeil = Brush.verticalGradient(
                            colors = listOf(
                                background.copy(alpha = if (isDarkBg) 0.46f else 0.52f),
                                background.copy(alpha = if (isDarkBg) 0.38f else 0.42f),
                                background.copy(alpha = if (isDarkBg) 0.58f else 0.60f)
                            )
                        )

                        val brushPrimary = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to primary.copy(alpha = (0.25f * alphaScale).coerceAtMost(0.55f)),
                                0.55f to primary.copy(alpha = (0.09f * alphaScale).coerceAtMost(0.28f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = rPrimary
                        )
                        val brushSecondary = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to secondary.copy(alpha = (0.20f * alphaScale).coerceAtMost(0.50f)),
                                0.55f to secondary.copy(alpha = (0.07f * alphaScale).coerceAtMost(0.24f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = rSecondary
                        )
                        val brushTertiary = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to tertiary.copy(alpha = (0.19f * alphaScale).coerceAtMost(0.48f)),
                                0.55f to tertiary.copy(alpha = (0.06f * alphaScale).coerceAtMost(0.22f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = rTertiary
                        )

                        val bubbleBrushes = Array(AMBIENT_BUBBLE_SPECS.size) { idx ->
                            val rad = (w * AMBIENT_BUBBLE_SPECS[idx][2] * softnessBoost).coerceAtLeast(1f)
                            val tint = when (idx % 3) {
                                0 -> primary
                                1 -> secondary
                                else -> tertiary
                            }
                            rad to Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to tint.copy(alpha = (0.21f * alphaScale).coerceAtMost(0.50f)),
                                    0.6f to tint.copy(alpha = (0.07f * alphaScale).coerceAtMost(0.22f)),
                                    1.0f to Color.Transparent
                                ),
                                center = Offset.Zero,
                                radius = rad
                            )
                        }

                        val wavePath = Path()
                        val waveBrush0 = Brush.verticalGradient(
                            colors = listOf(
                                primary.copy(alpha = (0.16f * alphaScale).coerceAtMost(0.45f)),
                                primary.copy(alpha = (0.03f * alphaScale).coerceAtMost(0.14f))
                            ),
                            startY = h * 0.65f,
                            endY = h
                        )
                        val waveBrush1 = Brush.verticalGradient(
                            colors = listOf(
                                tertiary.copy(alpha = (0.16f * alphaScale).coerceAtMost(0.45f)),
                                tertiary.copy(alpha = (0.03f * alphaScale).coerceAtMost(0.14f))
                            ),
                            startY = h * 0.75f,
                            endY = h
                        )

                        val starRadiusBase = (34f * softnessBoost).coerceAtLeast(1f)
                        val starBrushPrimary = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to primary.copy(alpha = (0.28f * alphaScale).coerceAtMost(0.58f)),
                                0.55f to primary.copy(alpha = (0.09f * alphaScale).coerceAtMost(0.26f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = starRadiusBase
                        )
                        val starBrushSecondary = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to secondary.copy(alpha = (0.28f * alphaScale).coerceAtMost(0.58f)),
                                0.55f to secondary.copy(alpha = (0.09f * alphaScale).coerceAtMost(0.26f)),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = starRadiusBase
                        )

                        // Tahap 5: Cached multi-tone stationary glass/blur backdrop shaders for BackdropStylePreset
                        val presetAccent1 = Color(backdropPreset.accentHex1)
                        val presetAccent2 = Color(backdropPreset.accentHex2)
                        val presetAccent3 = Color(backdropPreset.accentHex3)
                        val presetVeilColor = Color(
                            if (isDarkBg) backdropPreset.veilTintDarkHex else backdropPreset.veilTintLightHex
                        )
                        val presetR1 = (w * 0.90f * (0.86f + blurDp / 68f)).coerceAtLeast(1f)
                        val presetR2 = (w * 0.78f * (0.86f + blurDp / 68f)).coerceAtLeast(1f)
                        val presetR3 = (w * 0.84f * (0.86f + blurDp / 68f)).coerceAtLeast(1f)
                        val presetScale = alphaScale.coerceAtMost(1.38f)
                        val presetBrush1 = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to presetAccent1.copy(alpha = (if (isDarkBg) 0.42f else 0.30f) * presetScale),
                                0.50f to presetAccent2.copy(alpha = (if (isDarkBg) 0.18f else 0.15f) * presetScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = presetR1
                        )
                        val presetBrush2 = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to presetAccent2.copy(alpha = (if (isDarkBg) 0.36f else 0.28f) * presetScale),
                                0.54f to presetAccent3.copy(alpha = (if (isDarkBg) 0.14f else 0.13f) * presetScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = presetR2
                        )
                        val presetBrush3 = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to presetAccent3.copy(alpha = (if (isDarkBg) 0.32f else 0.24f) * presetScale),
                                0.56f to presetAccent1.copy(alpha = (if (isDarkBg) 0.11f else 0.09f) * presetScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = presetR3
                        )
                        val presetGlassVeil = Brush.verticalGradient(
                            colors = listOf(
                                background.copy(alpha = if (isDarkBg) 0.46f else 0.54f),
                                background.copy(alpha = if (isDarkBg) 0.34f else 0.40f),
                                background.copy(alpha = if (isDarkBg) 0.56f else 0.60f)
                            )
                        )

                        // Liquid Glass Optical Bokeh Field (4 overlapping luminous diffused orbs + soft pearl/obsidian glass veil)
                        val liquidR1 = (w * 0.94f * (0.90f + blurDp / 62f)).coerceAtLeast(1f)
                        val liquidR2 = (w * 0.82f * (0.90f + blurDp / 62f)).coerceAtLeast(1f)
                        val liquidR3 = (w * 0.86f * (0.90f + blurDp / 62f)).coerceAtLeast(1f)
                        val liquidR4 = (w * 0.66f * (0.90f + blurDp / 62f)).coerceAtLeast(1f)
                        val liquidScale = (alphaScale * 1.08f).coerceAtMost(1.48f)
                        val liquidOrb1 = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to presetAccent1.copy(alpha = (if (isDarkBg) 0.50f else 0.36f) * liquidScale),
                                0.46f to presetAccent2.copy(alpha = (if (isDarkBg) 0.24f else 0.18f) * liquidScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = liquidR1
                        )
                        val liquidOrb2 = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to presetAccent2.copy(alpha = (if (isDarkBg) 0.44f else 0.32f) * liquidScale),
                                0.50f to presetAccent3.copy(alpha = (if (isDarkBg) 0.20f else 0.16f) * liquidScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = liquidR2
                        )
                        val liquidOrb3 = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to presetAccent3.copy(alpha = (if (isDarkBg) 0.40f else 0.30f) * liquidScale),
                                0.52f to presetAccent1.copy(alpha = (if (isDarkBg) 0.16f else 0.13f) * liquidScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = liquidR3
                        )
                        val liquidOrbHighlight = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = if (isDarkBg) 0.14f else 0.52f),
                                0.48f to presetAccent2.copy(alpha = (if (isDarkBg) 0.16f else 0.12f) * liquidScale),
                                1.0f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = liquidR4
                        )
                        val liquidGlassVeil = Brush.verticalGradient(
                            colors = listOf(
                                background.copy(alpha = if (isDarkBg) 0.38f else 0.50f),
                                background.copy(alpha = if (isDarkBg) 0.26f else 0.34f),
                                background.copy(alpha = if (isDarkBg) 0.48f else 0.58f)
                            )
                        )

                        onDrawBehind {
                            val phase = phaseState.floatValue % 1f
                            val angle = phase * 2.0 * PI
                            val driftScale = if (motion == AmbientMotionStyle.OFF) 0f else 1f

                            when {
                                isLiquidGlassBackdrop -> {
                                    // Diffused multi-orb Liquid Glass bokeh backdrop + floating atmospheric motion
                                    val dx = w * 0.09f * cos(angle).toFloat() * driftScale
                                    val dy = h * 0.06f * sin(angle).toFloat() * driftScale
                                    translate(w * 0.18f + dx, h * 0.12f + dy) {
                                        drawCircle(liquidOrb1, radius = liquidR1, center = Offset.Zero)
                                    }
                                    translate(w * 0.86f - dx * 0.9f, h * 0.28f - dy * 0.8f) {
                                        drawCircle(liquidOrb2, radius = liquidR2, center = Offset.Zero)
                                    }
                                    translate(w * 0.24f - dy * 0.7f, h * 0.86f + dx * 0.7f) {
                                        drawCircle(liquidOrb3, radius = liquidR3, center = Offset.Zero)
                                    }
                                    translate(w * 0.76f + dx * 0.6f, h * 0.74f - dy * 0.9f) {
                                        drawCircle(liquidOrbHighlight, radius = liquidR4, center = Offset.Zero)
                                    }
                                    if (motion == AmbientMotionStyle.FLOATING_BUBBLES) {
                                        for (idx in AMBIENT_BUBBLE_SPECS.indices) {
                                            val spec = AMBIENT_BUBBLE_SPECS[idx]
                                            val progress = (phase + spec[1]) % 1f
                                            val y = h * (1.12f - progress * 1.24f)
                                            val x = w * spec[0] + sin(angle + idx * 1.3).toFloat() * w * 0.04f
                                            val (rad, brush) = bubbleBrushes[idx]
                                            translate(x, y) {
                                                drawCircle(brush, radius = rad * 0.85f, center = Offset.Zero)
                                            }
                                        }
                                    } else if (motion == AmbientMotionStyle.WAVE_PULSE) {
                                        wavePath.reset()
                                        val baseY = h * 0.76f
                                        val amp = h * 0.036f
                                        wavePath.moveTo(0f, h)
                                        var wx = 0f
                                        val step = (w / 14f).coerceAtLeast(24f)
                                        while (wx <= w + step) {
                                            val nx = (wx / w) * 2.0 * PI
                                            val wy = baseY + sin(nx + angle).toFloat() * amp
                                            wavePath.lineTo(wx, wy)
                                            wx += step
                                        }
                                        wavePath.lineTo(w, h)
                                        wavePath.close()
                                        drawPath(path = wavePath, brush = waveBrush0)
                                    }
                                    drawRect(brush = liquidGlassVeil)
                                }

                                useRichBackdropPreset -> {
                                    // Tahap 5: Stationary-by-default multi-tone glass/blur color wash
                                    val dx = w * 0.05f * cos(angle).toFloat() * driftScale
                                    val dy = h * 0.04f * sin(angle).toFloat() * driftScale
                                    translate(w * 0.18f + dx, h * 0.14f + dy) {
                                        drawCircle(presetBrush1, radius = presetR1, center = Offset.Zero)
                                    }
                                    translate(w * 0.84f - dx * 0.8f, h * 0.34f - dy * 0.7f) {
                                        drawCircle(presetBrush2, radius = presetR2, center = Offset.Zero)
                                    }
                                    translate(w * 0.34f + dy * 0.6f, h * 0.84f - dx * 0.6f) {
                                        drawCircle(presetBrush3, radius = presetR3, center = Offset.Zero)
                                    }
                                    drawRect(brush = presetGlassVeil)
                                }

                                isWin11Blur -> {
                                    // Authentic Windows 11 Bloom + Mica desktop diffusion
                                    val dx1 = w * 0.06f * cos(angle).toFloat() * driftScale
                                    val dy1 = h * 0.04f * sin(angle).toFloat() * driftScale
                                    translate(w * 0.54f + dx1, h * 0.42f + dy1) {
                                        drawCircle(win11MainBrush, radius = win11BloomMainR, center = Offset.Zero)
                                    }
                                    translate(w * 0.24f - dx1 * 0.8f, h * 0.22f + dy1 * 0.7f) {
                                        drawCircle(win11CyanBrush, radius = win11BloomCyanR, center = Offset.Zero)
                                    }
                                    translate(w * 0.78f + dy1 * 0.6f, h * 0.78f - dx1 * 0.6f) {
                                        drawCircle(win11IndigoBrush, radius = win11BloomIndigoR, center = Offset.Zero)
                                    }
                                    // Signature Windows 11 Mica luminosity veil softening wallpaper behind surfaces
                                    drawRect(brush = win11MicaVeil)
                                }

                                isIphoneBlur -> {
                                    // Authentic iPhone iOS Multi-Lobe High-Vibrancy Frosted Mesh
                                    val dx = w * 0.08f * cos(angle).toFloat() * driftScale
                                    val dy = h * 0.06f * sin(angle).toFloat() * driftScale
                                    translate(w * 0.20f + dx, h * 0.14f + dy) {
                                        drawCircle(iosBlueBrush, radius = iosMeshR1, center = Offset.Zero)
                                    }
                                    translate(w * 0.84f - dx, h * 0.30f - dy * 0.7f) {
                                        drawCircle(iosIrisBrush, radius = iosMeshR2, center = Offset.Zero)
                                    }
                                    translate(w * 0.26f - dy * 0.8f, h * 0.84f + dx * 0.6f) {
                                        drawCircle(iosCyanBrush, radius = iosMeshR4, center = Offset.Zero)
                                    }
                                    translate(w * 0.76f + dx * 0.7f, h * 0.76f - dy) {
                                        drawCircle(iosCoralBrush, radius = iosMeshR3, center = Offset.Zero)
                                    }
                                    // Signature creamy iOS UIBlurEffect vibrancy mist overlay
                                    drawRect(brush = iosFrostVeil)
                                }

                                isHarmonyBlur -> {
                                    // Authentic HarmonyOS Centered Atmospheric Light Halo & Ceramic Porcelain Mist
                                    val breathe = 1f + 0.05f * sin(angle).toFloat() * driftScale
                                    val swayX = w * 0.05f * cos(angle).toFloat() * driftScale
                                    translate(w * 0.50f + swayX, h * 0.18f) {
                                        drawCircle(harmonyTopHalo, radius = harmonyAuraR * breathe, center = Offset.Zero)
                                    }
                                    translate(w * 0.50f - swayX * 0.6f, h * 0.24f) {
                                        drawCircle(harmonyPearlRing, radius = harmonyRingR * breathe, center = Offset.Zero)
                                    }
                                    translate(w * 0.52f + swayX * 0.8f, h * 0.86f) {
                                        drawCircle(harmonyLowerMist, radius = harmonyLowerR, center = Offset.Zero)
                                    }
                                    // Signature HarmonyOS soft satin ceramic diffusion veil
                                    drawRect(brush = harmonyPorcelainVeil)
                                }

                                motion == AmbientMotionStyle.OFF -> {
                                    translate(w * 0.16f, h * 0.14f) {
                                        drawCircle(brushPrimary, radius = rPrimary, center = Offset.Zero)
                                    }
                                    translate(w * 0.86f, h * 0.36f) {
                                        drawCircle(brushSecondary, radius = rSecondary, center = Offset.Zero)
                                    }
                                    translate(w * 0.32f, h * 0.84f) {
                                        drawCircle(brushTertiary, radius = rTertiary, center = Offset.Zero)
                                    }
                                }

                                motion == AmbientMotionStyle.AURORA_DRIFT -> {
                                    val c1x = w * (0.22f + 0.13f * cos(angle).toFloat())
                                    val c1y = h * (0.16f + 0.07f * sin(angle).toFloat())
                                    val c2x = w * (0.80f + 0.11f * sin(angle * 1.2).toFloat())
                                    val c2y = h * (0.38f + 0.09f * cos(angle).toFloat())
                                    val c3x = w * (0.36f + 0.16f * cos(angle + 2.1).toFloat())
                                    val c3y = h * (0.82f + 0.06f * sin(angle + 1.4).toFloat())

                                    translate(c1x, c1y) {
                                        drawCircle(brushPrimary, radius = rPrimary, center = Offset.Zero)
                                    }
                                    translate(c2x, c2y) {
                                        drawCircle(brushSecondary, radius = rSecondary, center = Offset.Zero)
                                    }
                                    translate(c3x, c3y) {
                                        drawCircle(brushTertiary, radius = rTertiary, center = Offset.Zero)
                                    }
                                }

                                motion == AmbientMotionStyle.FLOATING_BUBBLES -> {
                                    for (idx in AMBIENT_BUBBLE_SPECS.indices) {
                                        val spec = AMBIENT_BUBBLE_SPECS[idx]
                                        val progress = (phase + spec[1]) % 1f
                                        val y = h * (1.15f - progress * 1.30f)
                                        val x = w * spec[0] + sin(angle + idx * 1.3).toFloat() * w * 0.04f
                                        val (rad, brush) = bubbleBrushes[idx]
                                        translate(x, y) {
                                            drawCircle(brush, radius = rad, center = Offset.Zero)
                                        }
                                    }
                                }

                                motion == AmbientMotionStyle.WAVE_PULSE -> {
                                    for (idx in 0..1) {
                                        wavePath.reset()
                                        val baseY = h * (0.72f + idx * 0.10f)
                                        val amp = h * (0.038f + idx * 0.014f)
                                        wavePath.moveTo(0f, h)
                                        var x = 0f
                                        val step = (w / 14f).coerceAtLeast(24f)
                                        while (x <= w + step) {
                                            val nx = (x / w) * 2.0 * PI
                                            val y = baseY + sin(nx + angle + idx * 1.8).toFloat() * amp
                                            wavePath.lineTo(x, y)
                                            x += step
                                        }
                                        wavePath.lineTo(w, h)
                                        wavePath.close()
                                        drawPath(path = wavePath, brush = if (idx == 0) waveBrush0 else waveBrush1)
                                    }
                                    translate(w * 0.82f, h * 0.16f) {
                                        drawCircle(brushSecondary, radius = rSecondary, center = Offset.Zero)
                                    }
                                }

                                motion == AmbientMotionStyle.STARFIELD_GLOW -> {
                                    for (idx in AMBIENT_STAR_COORDS.indices) {
                                        val pt = AMBIENT_STAR_COORDS[idx]
                                        val twinkle = (0.38f + 0.62f * ((sin(angle * 2.0 + idx * 1.1) + 1.0) / 2.0)).toFloat()
                                        val brush = if (idx % 2 == 0) starBrushPrimary else starBrushSecondary
                                        translate(w * pt[0], h * pt[1]) {
                                            drawCircle(brush, radius = starRadiusBase * (0.55f + 0.45f * twinkle), center = Offset.Zero, alpha = twinkle)
                                        }
                                    }
                                }
                            }
                        }
                    }
            )
        }
    }
}

/**
 * Smooth, visibly rolling Rupiah counter animation with subtle highlight pop and optional Privacy Masking.
 */
@Composable
fun AnimatedRupiahText(
    targetAmount: Long,
    masked: Boolean,
    formatter: (Long) -> String,
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    fontFamily: FontFamily? = JetBrainsMonoFontFamily,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppAppearance.current
    val animEnabled = appearance.animatedNumberCounter &&
        appearance.animationPreset != AnimationPreset.NONE &&
        !masked

    val animatedFloat = remember { Animatable(targetAmount.toFloat()) }
    val pulseScale = remember { Animatable(1f) }
    LaunchedEffect(targetAmount, animEnabled) {
        if (animEnabled && animatedFloat.value != targetAmount.toFloat()) {
            DisplayRefreshCoordinator.pulseInteractionBoost()
            pulseScale.snapTo(1.032f)
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 260f)
            )
        }
    }
    LaunchedEffect(targetAmount, animEnabled) {
        if (animEnabled && animatedFloat.value != targetAmount.toFloat()) {
            animatedFloat.animateTo(
                targetValue = targetAmount.toFloat(),
                animationSpec = tween(
                    durationMillis = appearance.scaledDurationMs(580).coerceAtLeast(220),
                    easing = FluidExpoOutEasing
                )
            )
        } else if (animatedFloat.value != targetAmount.toFloat()) {
            animatedFloat.snapTo(targetAmount.toFloat())
        }
    }

    val roundedAmount = animatedFloat.value.roundToLong()
    val displayText = remember(masked, roundedAmount) {
        if (masked) "Rp •••••••" else formatter(roundedAmount)
    }

    Text(
        text = displayText,
        style = style,
        color = color,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        modifier = modifier.graphicsLayer {
            val s = pulseScale.value
            scaleX = s
            scaleY = s
        }
    )
}

/**
 * Zero-allocation, scroll-aware diagonal light shimmer overlay for Hero Cards.
 * Caches its LinearGradient shader once via [drawWithCache] and pauses during active scrolling.
 */
@Composable
fun HeroShimmerOverlay(
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppAppearance.current
    if (!appearance.heroShimmerEnabled ||
        appearance.animationPreset == AnimationPreset.NONE ||
        appearance.smoothnessPreset == AnimationSmoothnessPreset.BATTERY_SAVER
    ) return

    val guardianSnap by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
    val pauseBg = guardianSnap.settings.pauseAnimationsInBackground
    val pauseScroll = guardianSnap.settings.autoDisableBlurWhileScrolling
    if (guardianSnap.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO) return

    val cycleMs = (3800f / appearance.animationSpeed.coerceIn(0.5f, 2.0f)).toInt().coerceIn(1800, 8000)
    val progressState = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val context = LocalContext.current
    val powerManager = remember(context) {
        context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }

    LaunchedEffect(cycleMs, lifecycleOwner, windowInfo, pauseBg, pauseScroll) {
        val shimmerLoop: suspend () -> Unit = {
            var lastStepUptimeMs = 0L
            while (true) {
                if (pauseBg && !windowInfo.isWindowFocused) {
                    lastStepUptimeMs = 0L
                    snapshotFlow { windowInfo.isWindowFocused }
                        .first { it }
                    continue
                }
                if (ScrollPerformanceGate.isActivelyScrolling || TabTransitionGate.isTransitioning) {
                    lastStepUptimeMs = 0L
                    snapshotFlow {
                        ScrollPerformanceGate.isActivelyScrolling || TabTransitionGate.isTransitioning
                    }.first { !it }
                    continue
                }
                val currentProgress = progressState.floatValue
                if (currentProgress < 0.08f || currentProgress > 0.92f) {
                    val restMs = ((cycleMs * 0.16f).toLong()).coerceIn(300L, 1_300L)
                    delay(restMs)
                    progressState.floatValue = 0.08f
                    lastStepUptimeMs = SystemClock.uptimeMillis()
                    continue
                }
                if (powerManager?.isPowerSaveMode == true) {
                    delay(24L)
                }
                withFrameNanos {
                    val nowMs = SystemClock.uptimeMillis()
                    if (lastStepUptimeMs != 0L) {
                        val dtMs = (nowMs - lastStepUptimeMs).coerceIn(0L, 140L).toFloat()
                        if (dtMs > 0f) {
                            progressState.floatValue = (progressState.floatValue + dtMs / cycleMs) % 1f
                        }
                    }
                    lastStepUptimeMs = nowMs
                }
            }
        }
        if (pauseBg) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                shimmerLoop()
            }
        } else {
            shimmerLoop()
        }
    }

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bandW = (size.width * 0.52f).coerceAtLeast(1f)
                val cachedBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(bandW, size.height)
                )
                onDrawBehind {
                    val p = progressState.floatValue
                    if (p in 0.08f..0.92f) {
                        val shift = -0.55f + p * 2.10f
                        val left = size.width * shift - bandW * 0.5f
                        translate(left = left, top = 0f) {
                            drawRect(brush = cachedBrush, size = androidx.compose.ui.geometry.Size(bandW, size.height))
                        }
                    }
                }
            }
    )
}

/**
 * Separate-page GPU-composited Tab Host with optional infinite left-and-right swipe navigation.
 *
 * - When [swipeEnabled] is true and [onTabSelected] is supplied, renders a truly endless circular
 *   [HorizontalPager] (no edge boundary in either direction) with 1:1 finger tracking, critically
 *   damped silk spring physics, zero-recomposition RenderThread [graphicsLayer] depth transitions,
 *   120Hz display refresh boost, and shortest-path circular gliding on tab bar clicks.
 * - Pre-warms immediate left/right neighbors after the first frames so dragging starts with 0ms hitch.
 */
@Composable
fun <T : Enum<T>> SmoothKeepAliveTabHost(
    currentTab: T,
    allTabs: List<T>,
    modifier: Modifier = Modifier,
    prewarmIdleTabs: Boolean = false,
    onTabSelected: ((T) -> Unit)? = null,
    swipeEnabled: Boolean = onTabSelected != null,
    tabContent: @Composable (T) -> Unit
) {
    if (allTabs.size <= 1) {
        Box(modifier = modifier.fillMaxSize()) {
            tabContent(currentTab)
        }
        return
    }

    if (swipeEnabled && onTabSelected != null) {
        HorizontalSwipeNavigationEngine(
            currentTab = currentTab,
            allTabs = allTabs,
            modifier = modifier,
            prewarmIdleTabs = prewarmIdleTabs,
            onTabSelected = onTabSelected,
            tabContent = tabContent
        )
        return
    }

    val appearance = LocalAppAppearance.current
    val density = LocalDensity.current

    var settledTab by remember(allTabs) { mutableStateOf(currentTab) }
    var exitingTab by remember(allTabs) { mutableStateOf<T?>(null) }
    var transitionDirection by remember(allTabs) { mutableFloatStateOf(1f) }
    val progress = remember(allTabs) { Animatable(1f) }

    // Lightweight LRU cache of up to 3 recently visited tabs (never prewarms all 5 on startup,
    // and Layout skips measuring/placing idle tabs — 0ms instant switch between frequent tabs).
    val recentTabs = remember(allTabs) { mutableStateListOf(currentTab) }
    val mountedTabs = remember(settledTab, exitingTab, recentTabs.size, recentTabs.firstOrNull(), recentTabs.lastOrNull()) {
        buildList {
            recentTabs.forEach { if (it !in this) add(it) }
            val exit = exitingTab
            if (exit != null && exit !in this) add(exit)
            if (settledTab !in this) add(settledTab)
        }
    }

    LaunchedEffect(currentTab) {
        DisplayRefreshCoordinator.pulseInteractionBoost()
        val fromTab = settledTab
        recentTabs.remove(currentTab)
        recentTabs.add(currentTab)
        // Keep up to 5 visited tabs warm (still 100% lazy on startup — 0 unvisited tabs composed upfront,
        // while switching between Beranda, Kredit, Data, Laporan, and Akun has 0ms re-composition cost).
        val maxWarmTabs = allTabs.size.coerceAtMost(5)
        while (recentTabs.size > maxWarmTabs) {
            val candidate = recentTabs.firstOrNull { it != currentTab && it != fromTab }
            if (candidate != null) recentTabs.remove(candidate) else break
        }

        if (currentTab == fromTab) {
            exitingTab = null
            progress.snapTo(1f)
            return@LaunchedEffect
        }

        val preset = appearance.animationPreset
        if (preset == AnimationPreset.NONE) {
            exitingTab = null
            settledTab = currentTab
            progress.snapTo(1f)
            return@LaunchedEffect
        }

        transitionDirection = if (currentTab.ordinal >= fromTab.ordinal) 1f else -1f
        exitingTab = fromTab
        settledTab = currentTab
        progress.snapTo(0f)

        val baseMs = when (preset) {
            AnimationPreset.NONE -> 0
            AnimationPreset.FAST -> 65
            AnimationPreset.SMOOTH -> 85
            AnimationPreset.BOUNCY -> 95
            AnimationPreset.ZOOM_FADE -> 85
            AnimationPreset.VERTICAL_LIFT -> 88
            AnimationPreset.FLIP_DEPTH -> 96
            AnimationPreset.CINEMATIC -> 100
            AnimationPreset.FLOAT_GLIDE -> 85
            AnimationPreset.GLASS_MORPH -> 90
            AnimationPreset.SILK_PARALLAX -> 96
            AnimationPreset.SPRING_FLOAT -> 95
        }
        val durationMs = appearance.scaledDurationMs(baseMs).coerceIn(55, 110)

        TabTransitionGate.isTransitioning = true
        try {
            if (preset == AnimationPreset.BOUNCY || preset == AnimationPreset.SPRING_FLOAT) {
                val smoothness = appearance.smoothnessPreset
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = (smoothness.springDamping).coerceIn(0.88f, 0.96f),
                        stiffness = (smoothness.springStiffness * 2.2f).coerceIn(1050f, 1750f)
                    )
                )
            } else {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = FluidExpoOutEasing
                    )
                )
            }
            exitingTab = null
        } finally {
            TabTransitionGate.isTransitioning = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            TabTransitionGate.isTransitioning = false
        }
    }

    val subtleLiftPx = with(density) { 4.dp.toPx() }
    val verticalLiftPx = with(density) { 16.dp.toPx() }
    val preset = appearance.animationPreset
    val activeIdx = mountedTabs.indexOf(settledTab).coerceAtLeast(0)
    val exitingIdx = exitingTab?.let { mountedTabs.indexOf(it) }?.takeIf { it >= 0 && it != activeIdx } ?: -1

    Layout(
        modifier = modifier.fillMaxSize(),
        content = {
            mountedTabs.forEach { tab ->
                key(tab) {
                    val isEntering = tab == settledTab
                    val isExiting = tab == exitingTab && exitingTab != settledTab
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Never allocate dual full-screen Offscreen FBOs during tab switches —
                                // ModulateAlpha/Auto keeps full 60-120fps on mid-range GPUs!
                                compositingStrategy = if ((isEntering && exitingIdx >= 0) || isExiting) {
                                    CompositingStrategy.ModulateAlpha
                                } else {
                                    CompositingStrategy.Auto
                                }
                                val dynamicTravelPx = (size.width * 0.042f).coerceAtLeast(16f)
                                when {
                                    isEntering && exitingIdx >= 0 -> {
                                        val p = progress.value.coerceIn(0f, 1.04f)
                                        val pClamped = p.coerceIn(0f, 1f)
                                        val tIn = (pClamped / 0.65f).coerceIn(0f, 1f)
                                        alpha = tIn * tIn * (3f - 2f * tIn)
                                        when (preset) {
                                            AnimationPreset.FAST -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 0.68f) * (1f - pClamped)
                                                translationY = 0f
                                                val s = 0.986f + 0.014f * pClamped
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.ZOOM_FADE -> {
                                                val s = 0.955f + 0.045f * p
                                                scaleX = s
                                                scaleY = s
                                                translationX = 0f
                                                translationY = subtleLiftPx * (1f - pClamped)
                                            }
                                            AnimationPreset.VERTICAL_LIFT -> {
                                                translationX = 0f
                                                translationY = verticalLiftPx * (1f - pClamped)
                                                val s = 0.975f + 0.025f * pClamped
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.FLIP_DEPTH -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 1.05f) * (1f - pClamped)
                                                translationY = 0f
                                                rotationY = transitionDirection * 4.5f * (1f - pClamped)
                                                cameraDistance = 18f * density.density
                                                val s = 0.96f + 0.04f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.CINEMATIC -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 1.12f) * (1f - pClamped)
                                                translationY = subtleLiftPx * (1f - pClamped)
                                                val s = 0.968f + 0.032f * pClamped
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.FLOAT_GLIDE -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 0.90f) * (1f - pClamped)
                                                translationY = subtleLiftPx * 0.6f * (1f - pClamped)
                                                val s = 0.986f + 0.014f * pClamped
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.GLASS_MORPH -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 0.45f) * (1f - pClamped)
                                                translationY = subtleLiftPx * 1.15f * (1f - pClamped)
                                                val s = 0.962f + 0.038f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.SILK_PARALLAX -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 1.35f) * (1f - pClamped)
                                                translationY = 0f
                                                val s = 0.982f + 0.018f * pClamped
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.SPRING_FLOAT -> {
                                                translationX = transitionDirection * (dynamicTravelPx * 0.96f) * (1f - p)
                                                translationY = subtleLiftPx * 1.25f * (1f - pClamped)
                                                val s = 0.972f + 0.028f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            else -> {
                                                // SMOOTH & BOUNCY: silky floating Shared-Axis glide + feather depth arrival
                                                translationX = transitionDirection * dynamicTravelPx * (1f - p)
                                                translationY = subtleLiftPx * (1f - pClamped)
                                                val s = 0.976f + 0.024f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                        }
                                    }

                                    isExiting -> {
                                        val p = progress.value.coerceIn(0f, 1f)
                                        val tOut = (p / 0.72f).coerceIn(0f, 1f)
                                        alpha = 1f - (tOut * tOut * (3f - 2f * tOut))
                                        when (preset) {
                                            AnimationPreset.ZOOM_FADE -> {
                                                val s = 1f - 0.026f * p
                                                scaleX = s
                                                scaleY = s
                                                translationX = 0f
                                                translationY = 0f
                                            }
                                            AnimationPreset.VERTICAL_LIFT -> {
                                                translationX = 0f
                                                translationY = -(verticalLiftPx * 0.42f) * p
                                                val s = 1f - 0.020f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.FLIP_DEPTH -> {
                                                translationX = -transitionDirection * (dynamicTravelPx * 0.65f) * p
                                                rotationY = -transitionDirection * 3.8f * p
                                                cameraDistance = 18f * density.density
                                                val s = 1f - 0.03f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.GLASS_MORPH -> {
                                                translationX = -transitionDirection * (dynamicTravelPx * 0.28f) * p
                                                translationY = -(subtleLiftPx * 0.6f) * p
                                                val s = 1f + 0.016f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            AnimationPreset.SILK_PARALLAX -> {
                                                translationX = -transitionDirection * (dynamicTravelPx * 0.34f) * p
                                                translationY = 0f
                                                val s = 1f - 0.016f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                            else -> {
                                                translationX = -transitionDirection * (dynamicTravelPx * 0.48f) * p
                                                translationY = 0f
                                                val s = 1f - 0.020f * p
                                                scaleX = s
                                                scaleY = s
                                            }
                                        }
                                    }

                                    else -> {
                                        alpha = 1f
                                        translationX = 0f
                                        translationY = 0f
                                        rotationY = 0f
                                        scaleX = 1f
                                        scaleY = 1f
                                    }
                                }
                            }
                    ) {
                        tabContent(tab)
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val exitingPlaceable = if (exitingIdx >= 0) {
            measurables.getOrNull(exitingIdx)?.measure(constraints)
        } else {
            null
        }
        val activePlaceable = measurables.getOrNull(activeIdx)?.measure(constraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            exitingPlaceable?.placeRelative(0, 0, zIndex = 0f)
            activePlaceable?.placeRelative(0, 0, zIndex = 1f)
        }
    }
}

/**
 * Zero-recomposition expressive spring-animated icon for bottom NavigationBar / NavigationRail.
 */
@Composable
fun AnimatedNavIcon(
    selected: Boolean,
    imageVector: ImageVector,
    contentDescription: String,
    pressed: Boolean = false,
    tint: Color = LocalContentColor.current,
    showInnerPressRing: Boolean = true,
    instantSwitch: Boolean = false
) {
    val appearance = LocalAppAppearance.current
    val density = LocalDensity.current
    val animEnabled = appearance.animationPreset != AnimationPreset.NONE
    val bounce = appearance.navIconBounceEnabled && animEnabled
    val pressEnabled = appearance.pressBounceEnabled && animEnabled
    val primaryColor = MaterialTheme.colorScheme.primary
    val liftPx = with(density) { 1.5.dp.toPx() }
    val pressSinkPx = with(density) { 2.5.dp.toPx() }

    val staticTarget = if (selected && bounce) 1f else 0f
    val progressValue = if (instantSwitch || !animEnabled) {
        staticTarget
    } else {
        animateFloatAsState(
            targetValue = staticTarget,
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = 1420f
            ),
            label = "nav_icon_progress"
        ).value
    }

    if (!showInnerPressRing) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.graphicsLayer {
                val p = progressValue
                val s = 1f + 0.10f * p
                scaleX = s
                scaleY = s
                translationY = -liftPx * p
            }
        )
        return
    }

    val pressScaleAnim = remember { Animatable(1f) }
    val pressRingAnim = remember { Animatable(0f) }

    LaunchedEffect(pressed, pressEnabled) {
        if (!pressEnabled) {
            pressScaleAnim.snapTo(1f)
            pressRingAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (pressed) {
            DisplayRefreshCoordinator.pulseInteractionBoost()
            pressScaleAnim.animateTo(
                targetValue = 0.91f,
                animationSpec = tween(durationMillis = 45, easing = FluidExpoOutEasing)
            )
        } else {
            pressScaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = 1350f
                )
            )
        }
    }

    LaunchedEffect(pressed, selected, animEnabled) {
        if (!animEnabled) {
            pressRingAnim.snapTo(0f)
            return@LaunchedEffect
        }
        if (pressed) {
            pressRingAnim.snapTo(0.24f)
            pressRingAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 70, easing = FluidExpoOutEasing)
            )
        } else if (pressRingAnim.value > 0f) {
            pressRingAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 115, easing = FluidExpoOutEasing)
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.drawBehind {
            val ringP = pressRingAnim.value
            if (ringP > 0.01f) {
                val radius = size.minDimension * (0.62f + 0.42f * ringP)
                drawCircle(
                    color = primaryColor.copy(alpha = 0.22f * ringP),
                    radius = radius
                )
            }
        }
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.graphicsLayer {
                val p = progressValue
                val pressS = pressScaleAnim.value
                val s = (1f + 0.11f * p) * pressS
                scaleX = s
                scaleY = s
                translationY = (-liftPx * p) + ((1f - pressS).coerceAtLeast(0f) * pressSinkPx)
            }
        )
    }
}

/**
 * Expressive, GPU-accelerated navigation item where icon & label remain crisp and stable with
 * zero layout jitter (consistent FontWeight, GPU-only emphasis), velvety color/spring transitions,
 * and optional standalone indicator when not hosted inside [StyledBottomNavBar]'s continuous glider.
 */
@Composable
fun TactileNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    drawIndividualIndicator: Boolean = true,
    instantTapMode: Boolean = false
) {
    val appearance = LocalAppAppearance.current
    val colorScheme = MaterialTheme.colorScheme
    val animEnabled = appearance.animationPreset != AnimationPreset.NONE
    val pressEnabled = appearance.pressBounceEnabled && animEnabled
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = if (instantTapMode) {
        false
    } else {
        interactionSource.collectIsPressedAsState().value
    }

    val accentColor = if (appearance.frameColorPreset == FrameColorPreset.AUTO_THEME) {
        colorScheme.primary
    } else {
        resolveFrameColor(appearance, colorScheme)
    }
    val activeFillColor = colorScheme.primaryContainer
    // Direct crisp content color (zero per-frame recomposition storm on tab taps; GPU indicator glides smoothly underneath)
    val contentColor = if (selected) {
        colorScheme.onPrimaryContainer
    } else {
        colorScheme.onSurfaceVariant
    }

    // Synchronous 0ms emphasis when instantTapMode is active (e.g. bottom dock); spring-damped for standalone rail items
    val activeProgressValue = if (instantTapMode || !animEnabled) {
        if (selected) 1f else 0f
    } else {
        animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.90f, stiffness = 1480f),
            label = "tactile_nav_active_progress"
        ).value
    }

    val pressEffect = appearance.framePressEffect
    val targetPressScale = when {
        instantTapMode -> 1f
        pressEffect == FramePressEffectPreset.DEEP_SQUEEZE -> 0.91f
        pressEffect == FramePressEffectPreset.SOFT_FADE -> 0.972f
        else -> 0.945f
    }

    val pressScaleAnim = remember { Animatable(1f) }
    val pressProgressAnim = remember { Animatable(0f) }
    val pressAlphaAnim = remember { Animatable(0f) }

    if (!instantTapMode) {
        LaunchedEffect(isPressed, pressEnabled, pressEffect) {
            if (!pressEnabled) {
                pressScaleAnim.snapTo(1f)
                pressProgressAnim.snapTo(0f)
                pressAlphaAnim.snapTo(0f)
                return@LaunchedEffect
            }
        if (isPressed) {
            DisplayRefreshCoordinator.pulseInteractionBoost()
            launch {
                pressScaleAnim.animateTo(
                    targetValue = targetPressScale,
                    animationSpec = tween(durationMillis = 38, easing = FluidExpoOutEasing)
                )
            }
            launch {
                pressProgressAnim.snapTo(0.38f)
                pressProgressAnim.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 75, easing = FluidExpoOutEasing)
                )
            }
            launch {
                pressAlphaAnim.animateTo(
                    targetValue = 0.70f,
                    animationSpec = tween(durationMillis = 42, easing = FluidExpoOutEasing)
                )
            }
        } else {
            launch {
                pressScaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = if (pressEffect == FramePressEffectPreset.DEEP_SQUEEZE) 0.80f else 0.88f,
                        stiffness = 1480f
                    )
                )
            }
            if (pressAlphaAnim.value > 0.01f) {
                launch {
                    pressProgressAnim.animateTo(
                        targetValue = 1.08f,
                        animationSpec = tween(durationMillis = 105, easing = FluidExpoOutEasing)
                    )
                }
                    launch {
                        pressAlphaAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 115, easing = FluidExpoOutEasing)
                        )
                    }
                }
            }
        }
    }

    val strokeWidthDp = appearance.frameWidthDp.coerceIn(0.8f, 3.2f)
    val glowStrength = appearance.frameGlowStrength.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 60.dp)
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .graphicsLayer {
                val s = pressScaleAnim.value
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                if (!drawIndividualIndicator) return@drawBehind
                val activeP = activeProgressValue
                if (activeP > 0.01f) {
                    val clampedAlpha = activeP.coerceIn(0f, 1f)
                    val borderStroke = strokeWidthDp.dp.toPx()
                    when (appearance.navIndicatorStyle) {
                        NavIndicatorStylePreset.CIRCLE -> {
                            val baseR = (size.minDimension * 0.47f).coerceAtLeast(28.dp.toPx())
                            val currentR = baseR * (0.66f + 0.34f * activeP)
                            drawCircle(
                                color = activeFillColor.copy(alpha = 0.78f * clampedAlpha),
                                radius = currentR,
                                center = center
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = (0.30f + 0.35f * glowStrength) * clampedAlpha),
                                radius = currentR,
                                center = center,
                                style = Stroke(width = borderStroke)
                            )
                        }
                        NavIndicatorStylePreset.PILL_CAPSULE -> {
                            val padX = size.width * 0.08f
                            val padY = size.height * 0.08f
                            val w = (size.width - padX * 2f) * (0.72f + 0.28f * activeP)
                            val h = (size.height - padY * 2f) * (0.78f + 0.22f * activeP)
                            val tl = Offset((size.width - w) * 0.5f, (size.height - h) * 0.5f)
                            val cr = CornerRadius(h * 0.5f, h * 0.5f)
                            drawRoundRect(
                                color = activeFillColor.copy(alpha = 0.82f * clampedAlpha),
                                topLeft = tl,
                                size = Size(w, h),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = accentColor.copy(alpha = (0.34f + 0.35f * glowStrength) * clampedAlpha),
                                topLeft = tl,
                                size = Size(w, h),
                                cornerRadius = cr,
                                style = Stroke(width = borderStroke)
                            )
                        }
                        NavIndicatorStylePreset.ROUNDED_SQUARE -> {
                            val padX = size.width * 0.10f
                            val padY = size.height * 0.07f
                            val w = (size.width - padX * 2f) * (0.74f + 0.26f * activeP)
                            val h = (size.height - padY * 2f) * (0.78f + 0.22f * activeP)
                            val tl = Offset((size.width - w) * 0.5f, (size.height - h) * 0.5f)
                            val cr = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                            drawRoundRect(
                                color = activeFillColor.copy(alpha = 0.78f * clampedAlpha),
                                topLeft = tl,
                                size = Size(w, h),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = accentColor.copy(alpha = (0.36f + 0.35f * glowStrength) * clampedAlpha),
                                topLeft = tl,
                                size = Size(w, h),
                                cornerRadius = cr,
                                style = Stroke(width = borderStroke)
                            )
                        }
                        NavIndicatorStylePreset.RING_OUTLINE -> {
                            val baseR = (size.minDimension * 0.47f).coerceAtLeast(28.dp.toPx())
                            val currentR = baseR * (0.68f + 0.32f * activeP)
                            drawCircle(
                                color = accentColor.copy(alpha = 0.12f * clampedAlpha),
                                radius = currentR,
                                center = center
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = (0.68f + 0.28f * glowStrength) * clampedAlpha),
                                radius = currentR,
                                center = center,
                                style = Stroke(width = (borderStroke * 1.45f).coerceAtLeast(1.8.dp.toPx()))
                            )
                        }
                        NavIndicatorStylePreset.GLOW_AURA -> {
                            val auraR = (size.minDimension * 0.54f).coerceAtLeast(32.dp.toPx()) * (0.70f + 0.30f * activeP)
                            val auraBrush = Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = (0.38f + 0.24f * glowStrength) * clampedAlpha),
                                    activeFillColor.copy(alpha = 0.35f * clampedAlpha),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = auraR.coerceAtLeast(1f)
                            )
                            drawCircle(brush = auraBrush, radius = auraR, center = center)
                        }
                    }
                }
            }
            .drawWithContent {
                drawContent()
                val pressAlpha = pressAlphaAnim.value.coerceIn(0f, 1f)
                if (pressAlpha > 0.01f) {
                    val p = pressProgressAnim.value
                    val baseCoverR = (size.minDimension * 0.46f).coerceAtLeast(28.dp.toPx())
                    val ringStroke = (strokeWidthDp * 1.25f).coerceIn(1.4f, 3.0f).dp.toPx()
                    when (pressEffect) {
                        FramePressEffectPreset.CIRCLE_PULSE -> {
                            val r = baseCoverR * p
                            drawCircle(
                                color = accentColor.copy(alpha = 0.14f * pressAlpha),
                                radius = r,
                                center = center
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = 0.36f * pressAlpha),
                                radius = r,
                                center = center,
                                style = Stroke(width = ringStroke)
                            )
                        }
                        FramePressEffectPreset.BORDER_GLOW -> {
                            val pad = 4.dp.toPx()
                            val cr = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                            drawRoundRect(
                                color = accentColor.copy(alpha = 0.12f * pressAlpha),
                                topLeft = Offset(pad, pad),
                                size = Size((size.width - pad * 2f).coerceAtLeast(1f), (size.height - pad * 2f).coerceAtLeast(1f)),
                                cornerRadius = cr
                            )
                            drawRoundRect(
                                color = accentColor.copy(alpha = 0.52f * pressAlpha),
                                topLeft = Offset(pad, pad),
                                size = Size((size.width - pad * 2f).coerceAtLeast(1f), (size.height - pad * 2f).coerceAtLeast(1f)),
                                cornerRadius = cr,
                                style = Stroke(width = ringStroke)
                            )
                        }
                        FramePressEffectPreset.RIPPLE_WAVE -> {
                            val r1 = baseCoverR * p
                            val r2 = (baseCoverR * (p * 0.68f)).coerceAtLeast(4f)
                            drawCircle(
                                color = accentColor.copy(alpha = 0.10f * pressAlpha),
                                radius = r1,
                                center = center
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = 0.42f * pressAlpha),
                                radius = r1,
                                center = center,
                                style = Stroke(width = ringStroke)
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = 0.30f * pressAlpha),
                                radius = r2,
                                center = center,
                                style = Stroke(width = (ringStroke * 0.75f).coerceAtLeast(1.2.dp.toPx()))
                            )
                        }
                        FramePressEffectPreset.NEON_FLASH -> {
                            val r = baseCoverR * p
                            drawCircle(
                                color = accentColor.copy(alpha = 0.18f * pressAlpha),
                                radius = r,
                                center = center
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.62f * pressAlpha),
                                radius = r,
                                center = center,
                                style = Stroke(width = (ringStroke * 0.85f).coerceAtLeast(1.4.dp.toPx()))
                            )
                        }
                        FramePressEffectPreset.GLASS_SHIMMER -> {
                            val r = baseCoverR * 0.94f
                            val sweepX = size.width * (-0.3f + 1.6f * p)
                            val shimmerBrush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.34f * pressAlpha),
                                    accentColor.copy(alpha = 0.22f * pressAlpha),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - 24.dp.toPx(), 0f),
                                end = Offset(sweepX + 24.dp.toPx(), size.height)
                            )
                            drawCircle(brush = shimmerBrush, radius = r, center = center)
                        }
                        FramePressEffectPreset.DEEP_SQUEEZE -> {
                            val r = baseCoverR * (0.90f + 0.14f * p)
                            drawCircle(
                                color = accentColor.copy(alpha = 0.16f * pressAlpha),
                                radius = r,
                                center = center
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = 0.46f * pressAlpha),
                                radius = r,
                                center = center,
                                style = Stroke(width = ringStroke)
                            )
                        }
                        FramePressEffectPreset.SOFT_FADE -> {
                            drawCircle(
                                color = accentColor.copy(alpha = 0.12f * pressAlpha),
                                radius = baseCoverR * 0.95f,
                                center = center
                            )
                        }
                    }
                }
            }
            .padding(horizontal = 4.dp, vertical = 5.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(badge = { Badge { Text("$badgeCount") } }) {
                    AnimatedNavIcon(
                        selected = selected,
                        imageVector = icon,
                        contentDescription = label,
                        pressed = isPressed,
                        tint = contentColor,
                        showInnerPressRing = false,
                        instantSwitch = instantTapMode
                    )
                }
            } else {
                AnimatedNavIcon(
                    selected = selected,
                    imageVector = icon,
                    contentDescription = label,
                    pressed = isPressed,
                    tint = contentColor,
                    showInnerPressRing = false,
                    instantSwitch = instantTapMode
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
                // Keep constant FontWeight so switching tabs NEVER triggers text layout width jitter;
                // drive active emphasis purely on the GPU via graphicsLayer alpha & micro-scale.
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                modifier = Modifier.graphicsLayer {
                    val p = activeProgressValue.coerceIn(0f, 1f)
                    alpha = 0.78f + 0.22f * p
                    val ls = 0.97f + 0.03f * p
                    scaleX = ls
                    scaleY = ls
                }
            )
        }
    }
}

/**
 * Tactile GPU-composited press compression & elastic spring rebound for NavigationBarItem / NavigationRailItem.
 * Driven natively by [isPressed] from Material3's [MutableInteractionSource] so touch/click never conflicts.
 */
fun Modifier.navItemPressScale(isPressed: Boolean): Modifier = composed {
    val appearance = LocalAppAppearance.current
    if (!appearance.pressBounceEnabled || appearance.animationPreset == AnimationPreset.NONE) {
        return@composed this
    }
    val scaleAnim = remember { Animatable(1f) }
    LaunchedEffect(isPressed) {
        if (isPressed) {
            DisplayRefreshCoordinator.pulseInteractionBoost()
            scaleAnim.animateTo(
                targetValue = 0.91f,
                animationSpec = tween(durationMillis = 36, easing = FluidExpoOutEasing)
            )
        } else {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 1480f
                )
            )
        }
    }
    this.graphicsLayer {
        val s = scaleAnim.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Scroll-safe tactile spring press scale & frame press effect for action buttons and cards.
 * Responds immediately on touch down (even for fast taps) while canceling cleanly on scroll drags,
 * and draws the user's chosen [FramePressEffectPreset] + [FrameColorPreset] on the GPU.
 */
fun Modifier.tactilePressScale(): Modifier = composed {
    val appearance = LocalAppAppearance.current
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    if (!appearance.pressBounceEnabled || appearance.animationPreset == AnimationPreset.NONE) {
        return@composed this
    }
    var pressed by remember { mutableStateOf(false) }
    val scaleAnim = remember { Animatable(1f) }
    val effectAlphaAnim = remember { Animatable(0f) }
    val effectSweepAnim = remember { Animatable(0f) }
    var downAtMs by remember { mutableLongStateOf(0L) }
    val smoothness = appearance.smoothnessPreset
    val pressEffect = appearance.framePressEffect
    val pressColor = if (appearance.frameColorPreset == FrameColorPreset.AUTO_THEME) {
        colorScheme.primary
    } else {
        resolveFrameColor(appearance, colorScheme)
    }
    val cornerRadiusDp = appearance.cornerStyle.baseRadiusDp.dp
    val targetScale = when (pressEffect) {
        FramePressEffectPreset.DEEP_SQUEEZE -> 0.90f
        FramePressEffectPreset.SOFT_FADE -> 0.968f
        else -> 0.94f
    }

    LaunchedEffect(pressed, pressEffect) {
        if (pressed) {
            downAtMs = SystemClock.uptimeMillis()
            DisplayRefreshCoordinator.pulseInteractionBoost()
            launch {
                scaleAnim.animateTo(
                    targetValue = targetScale,
                    animationSpec = tween(durationMillis = 42, easing = FluidExpoOutEasing)
                )
            }
            launch {
                effectSweepAnim.snapTo(0.24f)
                effectSweepAnim.animateTo(1f, tween(115, easing = FluidExpoOutEasing))
            }
            launch {
                effectAlphaAnim.animateTo(1f, tween(45, easing = FluidExpoOutEasing))
            }
        } else {
            val elapsed = SystemClock.uptimeMillis() - downAtMs
            if (downAtMs > 0L && elapsed in 0L..14L) {
                delay(14L - elapsed)
            }
            launch {
                scaleAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = (smoothness.springDamping - 0.08f).coerceIn(0.76f, 0.90f),
                        stiffness = (smoothness.springStiffness * 1.65f).coerceIn(760f, 1280f)
                    )
                )
            }
            if (effectAlphaAnim.value > 0.01f) {
                launch {
                    effectAlphaAnim.animateTo(0f, tween(130, easing = FluidExpoOutEasing))
                }
            }
        }
    }

    this
        .graphicsLayer {
            val s = scaleAnim.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val a = effectAlphaAnim.value.coerceIn(0f, 1f)
            if (a > 0.01f) {
                val p = effectSweepAnim.value
                val cr = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())
                val strokePx = appearance.frameWidthDp.coerceIn(1.2f, 3.2f).dp.toPx()
                when (pressEffect) {
                    FramePressEffectPreset.BORDER_GLOW,
                    FramePressEffectPreset.NEON_FLASH -> {
                        drawRoundRect(
                            color = pressColor.copy(alpha = 0.28f * a),
                            cornerRadius = cr,
                            style = Stroke(width = strokePx * 3.0f)
                        )
                        drawRoundRect(
                            color = (if (pressEffect == FramePressEffectPreset.NEON_FLASH) Color.White else pressColor)
                                .copy(alpha = 0.78f * a),
                            cornerRadius = cr,
                            style = Stroke(width = strokePx)
                        )
                    }
                    FramePressEffectPreset.GLASS_SHIMMER -> {
                        val sweepX = size.width * (-0.3f + 1.6f * p)
                        val shimmer = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.34f * a),
                                pressColor.copy(alpha = 0.22f * a),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - 36.dp.toPx(), 0f),
                            end = Offset(sweepX + 36.dp.toPx(), size.height)
                        )
                        drawRoundRect(brush = shimmer, cornerRadius = cr)
                    }
                    FramePressEffectPreset.RIPPLE_WAVE -> {
                        val maxR = size.maxDimension * 0.55f
                        drawCircle(
                            color = pressColor.copy(alpha = 0.14f * a),
                            radius = maxR * p,
                            center = center
                        )
                        drawCircle(
                            color = pressColor.copy(alpha = 0.45f * a),
                            radius = maxR * p,
                            center = center,
                            style = Stroke(width = strokePx)
                        )
                    }
                    FramePressEffectPreset.CIRCLE_PULSE,
                    FramePressEffectPreset.DEEP_SQUEEZE -> {
                        drawRoundRect(
                            color = pressColor.copy(alpha = 0.14f * a),
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = pressColor.copy(alpha = 0.55f * a),
                            cornerRadius = cr,
                            style = Stroke(width = strokePx * 1.25f)
                        )
                    }
                    FramePressEffectPreset.SOFT_FADE -> {
                        drawRoundRect(
                            color = pressColor.copy(alpha = 0.10f * a),
                            cornerRadius = cr
                        )
                    }
                }
            }
        }
        .pointerInput(appearance.hapticFeedbackEnabled) {
            val slop = viewConfiguration.touchSlop
            val prePressMoveLimit = slop * 0.45f
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val downTimeMs = SystemClock.uptimeMillis()
                    val guardMs = GestureScrollRuntime.current.prePressScrollGuardMs.coerceIn(18L, 95L)
                    var triggeredPress = false
                    var dragging = false
                    var lifted = false

                    while (!lifted && !dragging) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed || change.isConsumed) {
                            if (change?.isConsumed == true) {
                                dragging = true
                            } else {
                                lifted = true
                            }
                        } else {
                            val dist = hypot(
                                (change.position.x - downPos.x).toDouble(),
                                (change.position.y - downPos.y).toDouble()
                            )
                            if (dist > prePressMoveLimit && !triggeredPress) {
                                // Finger started scrolling within pre-press window: abort without
                                // firing haptics or press animations!
                                dragging = true
                            } else if (dist > slop) {
                                dragging = true
                            } else if (!triggeredPress && (SystemClock.uptimeMillis() - downTimeMs) >= guardMs) {
                                triggeredPress = true
                                pressed = true
                                if (appearance.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }

                    if (lifted && !dragging && !triggeredPress && !ScrollPerformanceGate.isActivelyScrolling) {
                        // Fast tap (< guardMs without scroll): pulse press bounce cleanly
                        pressed = true
                        if (appearance.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    pressed = false
                }
            }
        }
}

/**
 * Card elevation & border helpers honoring [FrameStylePreset], [FrameColorPreset], [CardStylePreset],
 * frame width/glow, and deep blur glass border alpha.
 *
 * Cached via [remember] so vertical scrolling across hundreds of cards allocates 0 shaders and
 * 0 [BorderStroke] instances per scroll frame.
 */
@Composable
fun cardBorderForAppearance(appearance: AppAppearancePreferences): BorderStroke? {
    val colorScheme = MaterialTheme.colorScheme
    return remember(appearance, colorScheme) {
        val widthDp = appearance.frameWidthDp.coerceIn(0.5f, 3.5f).dp
        val glow = appearance.frameGlowStrength.coerceIn(0f, 1f)
        val customColor = resolveFrameColor(appearance, colorScheme)

        if (appearance.glassMaterialStyle.isTrueTranslucentInterior && appearance.frameStyle != FrameStylePreset.NONE) {
            val isDark = colorScheme.surface.luminance() < 0.5f
            val specularBrush = when (appearance.glassMaterialStyle) {
                GlassMaterialStyle.ULTRA_TRANSPARENT_GLASS -> Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.78f else 0.96f),
                        Color(0xFF38BDF8).copy(alpha = if (isDark) 0.62f else 0.44f),
                        Color.White.copy(alpha = if (isDark) 0.34f else 0.62f),
                        Color(0xFF22D3EE).copy(alpha = if (isDark) 0.56f else 0.38f),
                        Color.White.copy(alpha = if (isDark) 0.72f else 0.92f)
                    )
                )
                else -> Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.68f else 0.94f),
                        Color(0xFF93C5FD).copy(alpha = if (isDark) 0.44f else 0.46f),
                        Color(0xFFF9A8D4).copy(alpha = if (isDark) 0.36f else 0.38f),
                        Color.White.copy(alpha = if (isDark) 0.58f else 0.88f)
                    )
                )
            }
            return@remember BorderStroke(
                width = widthDp.coerceIn(1.1.dp, 1.8.dp),
                brush = specularBrush
            )
        }

        when (appearance.frameStyle) {
            FrameStylePreset.NONE -> null
            FrameStylePreset.THIN_SOLID -> BorderStroke(
                width = 1.dp,
                color = customColor.copy(alpha = (0.55f + glow * 0.35f).coerceAtMost(0.95f))
            )
            FrameStylePreset.BOLD_SOLID -> BorderStroke(
                width = widthDp.coerceAtLeast(2.dp),
                color = customColor.copy(alpha = (0.72f + glow * 0.25f).coerceAtMost(1f))
            )
            FrameStylePreset.GLASS_FROST -> BorderStroke(
                width = widthDp,
                brush = resolveFrameBrush(appearance, colorScheme)
            )
            FrameStylePreset.NEON_GLOW,
            FrameStylePreset.GRADIENT_LUXE -> BorderStroke(
                width = widthDp.coerceAtLeast(1.4.dp),
                brush = resolveFrameBrush(appearance, colorScheme)
            )
            FrameStylePreset.DOUBLE_RING,
            FrameStylePreset.DASHED_TECH -> BorderStroke(
                width = widthDp,
                color = customColor.copy(alpha = (0.68f + glow * 0.28f).coerceAtMost(0.98f))
            )
            FrameStylePreset.AUTO -> when {
                appearance.frameColorPreset != FrameColorPreset.AUTO_THEME ->
                    BorderStroke(widthDp, resolveFrameBrush(appearance, colorScheme))
                appearance.cardStyle == CardStylePreset.OUTLINED ->
                    BorderStroke(
                        widthDp.coerceAtLeast(1.2.dp),
                        colorScheme.outline.copy(alpha = (0.55f + appearance.contrastBoost * 0.35f).coerceAtMost(0.95f))
                    )
                appearance.cardStyle == CardStylePreset.NEON_CARD ->
                    BorderStroke(widthDp.coerceAtLeast(1.5.dp), colorScheme.primary.copy(alpha = 0.85f))
                appearance.cardStyle == CardStylePreset.GRADIENT_GLASS ->
                    BorderStroke(
                        widthDp,
                        Brush.linearGradient(
                            listOf(
                                colorScheme.primary.copy(alpha = 0.55f),
                                colorScheme.tertiary.copy(alpha = 0.45f)
                            )
                        )
                    )
                (appearance.cardStyle == CardStylePreset.GLASS ||
                    appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
                    appearance.themeMode == AppThemeMode.GLASS ||
                    appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
                    appearance.themeMode == AppThemeMode.GLASS_DARK ||
                    appearance.themeMode == AppThemeMode.AURORA_GLASS ||
                    appearance.blurRadiusDp > 0f) && appearance.blurCardsEnabled ->
                    BorderStroke(
                        widthDp,
                        colorScheme.onSurface.copy(alpha = appearance.glassBorderAlpha.coerceIn(0.06f, 0.55f))
                    )
                else -> BorderStroke(
                    width = 1.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun cardElevationForAppearance(appearance: AppAppearancePreferences): CardElevation = when (appearance.cardStyle) {
    CardStylePreset.ELEVATED -> CardDefaults.cardElevation(defaultElevation = 1.dp)
    CardStylePreset.NEON_CARD -> CardDefaults.cardElevation(defaultElevation = 1.dp)
    CardStylePreset.FLAT,
    CardStylePreset.OUTLINED,
    CardStylePreset.GLASS,
    CardStylePreset.FROSTED_GLASS,
    CardStylePreset.GRADIENT_GLASS -> CardDefaults.cardElevation(defaultElevation = 0.dp)
}

/**
 * Low-friction, high-momentum vertical [FlingBehavior] calibrated for effortless 60/120Hz
 * up-and-down list gliding (matching WhatsApp's native chat list momentum feel).
 */
@Composable
fun rememberSmoothVerticalFlingBehavior(): FlingBehavior {
    val gesturePrefs = LocalGestureScrollPreferences.current
    val density = LocalDensity.current
    return remember(
        gesturePrefs.scrollFrictionMultiplier,
        gesturePrefs.scrollVelocityBoost,
        gesturePrefs.maxFlingVelocityDpPerSec,
        gesturePrefs.microMomentumPreserve,
        density.density
    ) {
        val friction = gesturePrefs.scrollFrictionMultiplier.coerceIn(0.35f, 1.35f)
        val velocityBoost = gesturePrefs.scrollVelocityBoost.coerceIn(0.80f, 1.65f)
        val maxVelPx = with(density) {
            gesturePrefs.maxFlingVelocityDpPerSec.coerceIn(4000f, 32000f).dp.toPx()
        }
        val preserveMomentum = gesturePrefs.microMomentumPreserve
        val decaySpec = exponentialDecay<Float>(
            frictionMultiplier = friction,
            absVelocityThreshold = 0.5f
        )
        var lastFlingEndMs = 0L
        var lastResidualVelocity = 0f

        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                if (initialVelocity.absoluteValue <= 1f) return initialVelocity
                DisplayRefreshCoordinator.pulseInteractionBoost()
                val nowMs = SystemClock.uptimeMillis()
                val carryMomentum = if (
                    preserveMomentum &&
                    (nowMs - lastFlingEndMs) < 280L &&
                    (initialVelocity * lastResidualVelocity) > 0f
                ) {
                    lastResidualVelocity * 0.25f
                } else {
                    0f
                }
                val rawBoosted = if (initialVelocity.absoluteValue > 340f) {
                    (initialVelocity * velocityBoost) + carryMomentum
                } else {
                    initialVelocity
                }
                val boostedVelocity = rawBoosted.coerceIn(-maxVelPx, maxVelPx)
                var velocityLeft = boostedVelocity
                var lastValue = 0f
                AnimationState(
                    initialValue = 0f,
                    initialVelocity = boostedVelocity
                ).animateDecay(decaySpec) {
                    val delta = value - lastValue
                    val consumed = scrollBy(delta)
                    lastValue = value
                    velocityLeft = this.velocity
                    lastResidualVelocity = this.velocity
                    lastFlingEndMs = SystemClock.uptimeMillis()
                    if ((delta - consumed).absoluteValue > 0.5f) {
                        this.cancelAnimation()
                    }
                }
                return velocityLeft
            }
        }
    }
}
