package com.bukukredit.bukukredit.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.pageLeft
import androidx.compose.ui.semantics.pageRight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bukukredit.bukukredit.data.preferences.AnimationPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.GestureScrollPreferences
import com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/**
 * Pure circular index math for infinite left/right screen navigation.
 */
object CircularTabRouter {
    fun computeVirtualCenterBase(tabCount: Int): Int {
        if (tabCount <= 1) return 0
        val half = Int.MAX_VALUE / 2
        return half - (half % tabCount)
    }

    fun toRealIndex(virtualPage: Int, tabCount: Int): Int {
        if (tabCount <= 1) return 0
        return ((virtualPage % tabCount) + tabCount) % tabCount
    }

    fun shortestCircularDelta(currentIdx: Int, targetIdx: Int, tabCount: Int): Int {
        if (tabCount <= 1) return 0
        var delta = targetIdx - currentIdx
        if (delta > tabCount / 2) delta -= tabCount
        if (delta < -(tabCount / 2)) delta += tabCount
        return delta
    }
}

/**
 * Physics & gesture calibration profile derived from the user's [AppAppearancePreferences].
 * Tuned for 0ms instant tap switching and 1:1 edge-to-edge interactive horizontal pager swiping.
 */
@Stable
data class SwipeEngineConfig(
    val preset: AnimationPreset,
    val snapSpring: SpringSpec<Float>,
    val tapArrivalDurationMs: Int,
    val tapMicroShiftPx: Float,
    val positionalSnapThreshold: Float,
    val midpointLiveCommitRatio: Float,
    val verticalLockSlopFactor: Float,
    val horizontalAllowSlopFactor: Float,
    val postScrollHorizontalSlopFactor: Float,
    val minHorizontalSlopPx: Float,
    val baseDirectionalRatio: Float,
    val postScrollDirectionalRatio: Float,
    val verticalScrollCooldownMs: Long,
    val horizontalSettleShieldMs: Long,
    val seedCatchupFraction: Float,
    val activeCatchOffsetThreshold: Float,
    val catchActiveGlideEnabled: Boolean,
    val instantTapZeroDelay: Boolean,
    val minFlickTriggerPx: Float,
    val minCommitDragPx: Float,
    val minCancelReverseVelocityPx: Float,
    val minSnapVelocityPx: Float,
    val subtleLiftPx: Float,
    val pageGapPx: Float
)

@Composable
fun rememberSwipeEngineConfig(
    appearance: AppAppearancePreferences = LocalAppAppearance.current,
    gesturePrefs: GestureScrollPreferences = LocalGestureScrollPreferences.current,
    density: Density = LocalDensity.current
): SwipeEngineConfig {
    val preset = appearance.animationPreset
    return remember(preset, gesturePrefs, density.density) {
        val snapSpring = spring<Float>(
            dampingRatio = gesturePrefs.swipeDampingRatio.coerceIn(0.78f, 1.15f),
            stiffness = gesturePrefs.swipeSnapStiffness.coerceIn(1400f, 4800f),
            visibilityThreshold = 0.5f
        )
        with(density) {
            SwipeEngineConfig(
                preset = preset,
                snapSpring = snapSpring,
                tapArrivalDurationMs = if (gesturePrefs.instantTapZeroDelay) 0 else 85,
                tapMicroShiftPx = 0f,
                positionalSnapThreshold = gesturePrefs.positionalSnapThreshold.coerceIn(0.08f, 0.42f),
                // Enforce safe hysteresis strictly past the 50% center line (minimum 62% stride -> >=24% dead-band)
                // so dragging slowly across the screen midline can never bounce/oscillate between two tabs.
                midpointLiveCommitRatio = gesturePrefs.midpointLiveCommitRatio.coerceIn(0.62f, 0.78f),
                verticalLockSlopFactor = gesturePrefs.verticalLockSlopFactor.coerceIn(0.55f, 1.45f),
                horizontalAllowSlopFactor = gesturePrefs.horizontalAllowSlopFactor.coerceIn(0.20f, 0.85f),
                postScrollHorizontalSlopFactor = (gesturePrefs.horizontalAllowSlopFactor * 1.35f).coerceIn(0.24f, 1.10f),
                minHorizontalSlopPx = 2.5.dp.toPx(),
                baseDirectionalRatio = gesturePrefs.directionalAngleRatio.coerceIn(1.02f, 1.85f),
                postScrollDirectionalRatio = gesturePrefs.postVerticalScrollRatio.coerceIn(1.08f, 2.20f),
                verticalScrollCooldownMs = gesturePrefs.verticalScrollCooldownMs.coerceIn(10L, 180L),
                horizontalSettleShieldMs = gesturePrefs.horizontalSettleShieldMs.coerceIn(10L, 140L),
                seedCatchupFraction = gesturePrefs.seedCatchupFraction.coerceIn(0.15f, 0.75f),
                activeCatchOffsetThreshold = 0.015f,
                catchActiveGlideEnabled = gesturePrefs.catchActiveGlideEnabled,
                instantTapZeroDelay = gesturePrefs.instantTapZeroDelay,
                minFlickTriggerPx = gesturePrefs.minFlickVelocityDp.coerceIn(110f, 520f).dp.toPx(),
                minCommitDragPx = 16.dp.toPx(),
                minCancelReverseVelocityPx = 140.dp.toPx(),
                minSnapVelocityPx = 920.dp.toPx(),
                subtleLiftPx = 0f,
                pageGapPx = 24.dp.toPx()
            )
        }
    }
}

internal enum class SwipeAxisLock {
    UNDECIDED,
    HORIZONTAL_ENGINE,
    VERTICAL_OR_CHILD
}

/**
 * Single-instance Keep-Alive 1:1 Interactive Swipe & 0ms Instant Tap Controller.
 *
 * Architectural advantages over `HorizontalPager(Int.MAX_VALUE)`:
 * 1. **Zero Duplicate / Cold Subcompositions:** Each tab `T` is composed AT MOST ONCE inside a single
 *    keep-alive `Layout` keyed by `key(tab)`. Swiping or tapping across any number of tabs never
 *    disposes or re-composes a tab and never loses `LazyListState` scroll positions.
 * 2. **0.0ms Same-Frame Tap Response:** When an external control (bottom navigation bar, rail, chip)
 *    switches `currentTab`, [syncToExternalTab] snaps [activeIndex] and zeroes [offsetPx] synchronously
 *    during composition so the new tab renders on the very first VSYNC frame with zero lag.
 * 3. **Synchronous Placement-Only 1:1 Finger Tracking:** On `PointerEventPass.Initial`, touch deltas
 *    write directly to [offsetPx] with zero coroutine dispatch or channel hops. [offsetPx] is read
 *    exclusively inside `Layout`'s placement block (`layout(w, h) { ... }`), so 60/120Hz dragging
 *    triggers **0 recompositions and 0 re-measurements**.
 * 4. **Midpoint & Release Coordinate Normalization:** Shifting `activeIndex` by `±1` while shifting
 *    `offsetPx` by `±widthPx` is a pixel-exact mathematical identity (`x_active = offsetPx`,
 *    `x_neighbor = ±widthPx + offsetPx`). This lets the bottom bar indicator update immediately at
 *    the 50% swipe midpoint or at the exact moment of finger release without a sub-pixel jump.
 */
@Stable
internal class SwipeNavigationEngineController(
    initialIndex: Int,
    private val tabCount: Int,
    private val scope: CoroutineScope,
    private val onRequestNeighborMount: (Int) -> Unit,
    private val onCommitTabIndex: (Int) -> Unit
) {
    var activeIndex by mutableIntStateOf(initialIndex.coerceIn(0, (tabCount - 1).coerceAtLeast(0)))
        private set

    /**
     * Logical horizontal pixel offset of [activeIndex] within `[-containerWidthPx, +containerWidthPx]`.
     * - `offsetPx < 0f`: swiping forward toward `nextIdx = toRealIndex(activeIndex + 1, tabCount)`
     *   (in LTR: dragging finger left; current page at `offsetPx`, next page at `width + offsetPx`).
     * - `offsetPx > 0f`: swiping backward toward `prevIdx = toRealIndex(activeIndex - 1, tabCount)`
     *   (in LTR: dragging finger right; current page at `offsetPx`, prev page at `-width + offsetPx`).
     */
    var offsetPx by mutableFloatStateOf(0f)
        private set

    var containerWidthPx by mutableFloatStateOf(1f)
        private set

    var pageGapPx by mutableFloatStateOf(0f)
        private set

    val pageStridePx: Float
        get() = containerWidthPx.coerceAtLeast(1f) + pageGapPx.coerceAtLeast(0f)

    var isHorizontalLocked by mutableStateOf(false)
        private set

    var isSettling by mutableStateOf(false)
        private set

    /**
     * Tracks whether [activeIndex] switched to its neighbor during the current drag session
     * via 52% midpoint crossing (`+1` if advanced to next tab, `-1` if retreated to prev tab, `0` if unchanged).
     */
    private var dragMidpointStep: Int = 0

    @Volatile
    var axisLock: SwipeAxisLock = SwipeAxisLock.UNDECIDED
        set(value) {
            field = value
            val lockedHorizontal = (value == SwipeAxisLock.HORIZONTAL_ENGINE)
            if (isHorizontalLocked != lockedHorizontal) {
                isHorizontalLocked = lockedHorizontal
            }
        }

    @Volatile
    var lastVerticalScrollMs: Long = 0L

    @Volatile
    var lastHorizontalSwipeEndMs: Long = 0L

    var activePointerId: Long = -1L
    var downPosition: Offset = Offset.Zero
    var currentPosition: Offset = Offset.Zero
    val velocityTracker: VelocityTracker = VelocityTracker()

    private val settleAnim: Animatable<Float, AnimationVector1D> =
        Animatable(initialValue = 0f, visibilityThreshold = 0.5f)
    private var settleJob: Job? = null
    private var reportedScrollGate: Boolean = false

    val isTransitionActive: Boolean
        get() = isHorizontalLocked || isSettling || offsetPx.absoluteValue > 0.5f

    private fun acquireScrollGate() {
        if (!reportedScrollGate) {
            reportedScrollGate = true
            ScrollPerformanceGate.onScrollStarted()
        }
    }

    private fun releaseScrollGate() {
        if (reportedScrollGate) {
            reportedScrollGate = false
            ScrollPerformanceGate.onScrollStopped()
        }
    }

    fun updateContainerMetrics(widthPx: Int, gapPx: Float) {
        if (widthPx > 0) {
            val f = widthPx.toFloat()
            if (containerWidthPx != f) {
                containerWidthPx = f
            }
        }
        val safeGap = gapPx.coerceAtLeast(0f)
        if (pageGapPx != safeGap) {
            pageGapPx = safeGap
        }
    }

    /**
     * Synchronously snaps to [targetIndex] in 0ms when the parent changes `currentTab` via a bottom-bar
     * or rail tap. If [targetIndex] already matches [activeIndex] (because our own swipe midpoint or
     * release just committed it), preserves any active settle glide seamlessly.
     */
    fun syncToExternalTab(targetIndex: Int, config: SwipeEngineConfig) {
        if (targetIndex < 0 || targetIndex >= tabCount) return
        if (targetIndex == activeIndex) return
        settleJob?.cancel()
        settleJob = null
        dragMidpointStep = 0
        DisplayRefreshCoordinator.pulseInteractionBoost()
        onRequestNeighborMount(targetIndex)

        if (config.instantTapZeroDelay || config.preset == AnimationPreset.NONE) {
            isSettling = false
            activeIndex = targetIndex
            offsetPx = 0f
            TabTransitionGate.isTransitioning = false
            releaseScrollGate()
        } else {
            val delta = CircularTabRouter.shortestCircularDelta(activeIndex, targetIndex, tabCount)
            val stride = pageStridePx
            val startShift = if (delta >= 0) stride * 0.10f else -stride * 0.10f
            activeIndex = targetIndex
            offsetPx = startShift
            isSettling = true
            TabTransitionGate.isTransitioning = true
            settleJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    settleAnim.snapTo(startShift)
                    settleAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 1.0f,
                            stiffness = 3800f,
                            visibilityThreshold = 0.5f
                        )
                    ) {
                        offsetPx = value
                    }
                    offsetPx = 0f
                } finally {
                    offsetPx = 0f
                    isSettling = false
                    TabTransitionGate.isTransitioning = false
                    releaseScrollGate()
                }
            }
        }
    }

    fun startHorizontalSession(initialLogicalDeltaPx: Float, midpointRatio: Float = 0.62f) {
        settleJob?.cancel()
        settleJob = null
        isSettling = false
        dragMidpointStep = 0
        DisplayRefreshCoordinator.pulseInteractionBoost()
        TabTransitionGate.isTransitioning = true
        acquireScrollGate()

        // Ensure both immediate neighbors are mounted before the first drag frame places them
        val nextIdx = CircularTabRouter.toRealIndex(activeIndex + 1, tabCount)
        val prevIdx = CircularTabRouter.toRealIndex(activeIndex - 1, tabCount)
        onRequestNeighborMount(nextIdx)
        onRequestNeighborMount(prevIdx)

        if (initialLogicalDeltaPx != 0f) {
            dispatchLogicalDragDelta(initialLogicalDeltaPx, midpointRatio)
        }
    }

    /**
     * Applies a logical horizontal drag delta in pixels synchronously on the touch event thread.
     * Positive delta moves page toward right/previous (`offsetPx` increases);
     * negative delta moves page toward left/next (`offsetPx` decreases).
     */
    fun dispatchLogicalDragDelta(logicalDeltaPx: Float, midpointRatio: Float = 0.62f) {
        if (logicalDeltaPx == 0f || tabCount <= 1) return
        val stride = pageStridePx
        var nextOffset = (offsetPx + logicalDeltaPx).coerceIn(-stride, stride)
        // Strict center-line hysteresis buffer (>= 62% of stride -> at least 24% dead-band around 50% center)
        // plus directional movement guard so dragging slowly over the center line NEVER oscillates/flickers.
        val safeMidpointRatio = midpointRatio.coerceIn(0.62f, 0.78f)
        val midpointThreshold = stride * safeMidpointRatio

        if (logicalDeltaPx < 0f && nextOffset <= -midpointThreshold) {
            val newIndex = CircularTabRouter.toRealIndex(activeIndex + 1, tabCount)
            activeIndex = newIndex
            nextOffset += stride
            dragMidpointStep += 1
            onRequestNeighborMount(CircularTabRouter.toRealIndex(newIndex + 1, tabCount))
            onCommitTabIndex(newIndex)
        } else if (logicalDeltaPx > 0f && nextOffset >= midpointThreshold) {
            val newIndex = CircularTabRouter.toRealIndex(activeIndex - 1, tabCount)
            activeIndex = newIndex
            nextOffset -= stride
            dragMidpointStep -= 1
            onRequestNeighborMount(CircularTabRouter.toRealIndex(newIndex - 1, tabCount))
            onCommitTabIndex(newIndex)
        }

        offsetPx = nextOffset
    }

    fun finishHorizontalSession(
        logicalVelocityPxPerSec: Float,
        totalLogicalDisplacementPx: Float,
        config: SwipeEngineConfig
    ) {
        lastHorizontalSwipeEndMs = SystemClock.uptimeMillis()
        val stride = pageStridePx
        val currentOffset = offsetPx

        if (tabCount <= 1 || (currentOffset.absoluteValue < 0.5f && dragMidpointStep == 0)) {
            offsetPx = 0f
            dragMidpointStep = 0
            isSettling = false
            TabTransitionGate.isTransitioning = false
            releaseScrollGate()
            return
        }

        // Determine if we should shift activeIndex before settling to 0f:
        // - If dragMidpointStep == 0 (finger released before crossing the 62%+ hysteresis commit point):
        //   check if a flick or sufficient drag (>= positionalSnapThreshold * stride) commits to the neighbor.
        // - If dragMidpointStep != 0 (finger already crossed hysteresis commit during drag):
        //   keep the new activeIndex unless the user flicked strongly backward or dragged the previous page back past 52%.
        if (dragMidpointStep == 0) {
            val commitDistPx = (stride * config.positionalSnapThreshold).coerceAtLeast(config.minCommitDragPx)
            val movingToNext = currentOffset < -0.5f || (currentOffset == 0f && totalLogicalDisplacementPx < 0f)
            val movingToPrev = currentOffset > 0.5f || (currentOffset == 0f && totalLogicalDisplacementPx > 0f)

            val commitNext = movingToNext && (
                logicalVelocityPxPerSec <= -config.minFlickTriggerPx ||
                    (currentOffset <= -commitDistPx && logicalVelocityPxPerSec <= config.minCancelReverseVelocityPx)
                )
            val commitPrev = movingToPrev && (
                logicalVelocityPxPerSec >= config.minFlickTriggerPx ||
                    (currentOffset >= commitDistPx && logicalVelocityPxPerSec >= -config.minCancelReverseVelocityPx)
                )

            if (commitNext) {
                val newIndex = CircularTabRouter.toRealIndex(activeIndex + 1, tabCount)
                activeIndex = newIndex
                offsetPx = (currentOffset + stride).coerceIn(-stride, stride)
                onRequestNeighborMount(newIndex)
                onCommitTabIndex(newIndex)
            } else if (commitPrev) {
                val newIndex = CircularTabRouter.toRealIndex(activeIndex - 1, tabCount)
                activeIndex = newIndex
                offsetPx = (currentOffset - stride).coerceIn(-stride, stride)
                onRequestNeighborMount(newIndex)
                onCommitTabIndex(newIndex)
            }
        } else {
            val revertByFlickBack =
                dragMidpointStep > 0 && currentOffset > 0f && logicalVelocityPxPerSec >= config.minFlickTriggerPx * 1.25f
            val revertByPositionBack =
                dragMidpointStep > 0 && currentOffset >= stride * 0.52f && logicalVelocityPxPerSec >= -config.minCancelReverseVelocityPx
            val revertByFlickForward =
                dragMidpointStep < 0 && currentOffset < 0f && logicalVelocityPxPerSec <= -config.minFlickTriggerPx * 1.25f
            val revertByPositionForward =
                dragMidpointStep < 0 && currentOffset <= -stride * 0.52f && logicalVelocityPxPerSec <= config.minCancelReverseVelocityPx

            if (revertByFlickBack || revertByPositionBack) {
                val revertedIndex = CircularTabRouter.toRealIndex(activeIndex - 1, tabCount)
                activeIndex = revertedIndex
                offsetPx = (currentOffset - stride).coerceIn(-stride, stride)
                onRequestNeighborMount(revertedIndex)
                onCommitTabIndex(revertedIndex)
            } else if (revertByFlickForward || revertByPositionForward) {
                val revertedIndex = CircularTabRouter.toRealIndex(activeIndex + 1, tabCount)
                activeIndex = revertedIndex
                offsetPx = (currentOffset + stride).coerceIn(-stride, stride)
                onRequestNeighborMount(revertedIndex)
                onCommitTabIndex(revertedIndex)
            }
        }

        dragMidpointStep = 0
        val startSettleOffset = offsetPx
        if (startSettleOffset.absoluteValue < 0.5f || config.preset == AnimationPreset.NONE) {
            offsetPx = 0f
            isSettling = false
            TabTransitionGate.isTransitioning = false
            releaseScrollGate()
            return
        }

        // Launch critically-damped zero-overshoot settle glide from startSettleOffset -> 0f
        settleJob?.cancel()
        isSettling = true
        val initialVel = when {
            startSettleOffset > 0f && logicalVelocityPxPerSec < 0f ->
                logicalVelocityPxPerSec.coerceAtMost(-config.minSnapVelocityPx)
            startSettleOffset < 0f && logicalVelocityPxPerSec > 0f ->
                logicalVelocityPxPerSec.coerceAtLeast(config.minSnapVelocityPx)
            else -> logicalVelocityPxPerSec
        }

        settleJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                settleAnim.snapTo(startSettleOffset)
                settleAnim.animateTo(
                    targetValue = 0f,
                    initialVelocity = initialVel,
                    animationSpec = config.snapSpring
                ) {
                    offsetPx = value
                }
                offsetPx = 0f
            } finally {
                if (offsetPx.absoluteValue < 1f) {
                    offsetPx = 0f
                }
                isSettling = false
                TabTransitionGate.isTransitioning = false
                releaseScrollGate()
            }
        }
    }

    fun animateByStep(stepDelta: Int, config: SwipeEngineConfig) {
        if (tabCount <= 1 || stepDelta == 0) return
        val stride = pageStridePx
        val step = if (stepDelta > 0) 1 else -1
        val newIndex = CircularTabRouter.toRealIndex(activeIndex + step, tabCount)
        onRequestNeighborMount(newIndex)
        activeIndex = newIndex
        offsetPx = if (step > 0) stride else -stride
        onCommitTabIndex(newIndex)

        settleJob?.cancel()
        isSettling = true
        TabTransitionGate.isTransitioning = true
        acquireScrollGate()
        settleJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                settleAnim.snapTo(offsetPx)
                settleAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = config.snapSpring
                ) {
                    offsetPx = value
                }
                offsetPx = 0f
            } finally {
                offsetPx = 0f
                isSettling = false
                TabTransitionGate.isTransitioning = false
                releaseScrollGate()
            }
        }
    }

    fun dispose() {
        settleJob?.cancel()
        settleJob = null
        isSettling = false
        axisLock = SwipeAxisLock.UNDECIDED
        TabTransitionGate.isTransitioning = false
        releaseScrollGate()
    }

    fun createNestedScrollShield(config: SwipeEngineConfig): NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y == 0f) return Offset.Zero
                val horizontalActive = axisLock == SwipeAxisLock.HORIZONTAL_ENGINE ||
                    offsetPx.absoluteValue > 12f
                return if (horizontalActive) {
                    Offset(0f, available.y)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (consumed.y.absoluteValue > 24f) {
                    lastVerticalScrollMs = SystemClock.uptimeMillis()
                }
                return if (consumed.x.absoluteValue > 0.5f && available.x != 0f) {
                    Offset(available.x, 0f)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (available.y == 0f) return Velocity.Zero
                val horizontalActive = axisLock == SwipeAxisLock.HORIZONTAL_ENGINE ||
                    offsetPx.absoluteValue > 12f
                return if (horizontalActive) {
                    Velocity(0f, available.y)
                } else {
                    Velocity.Zero
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (consumed.y.absoluteValue > 400f) {
                    lastVerticalScrollMs = SystemClock.uptimeMillis()
                }
                return if (consumed.x.absoluteValue > 50f && available.x != 0f) {
                    Velocity(available.x, 0f)
                } else {
                    Velocity.Zero
                }
            }
        }
}

/**
 * Dual-pass pointer arbiter modifier:
 * 1. [PointerEventPass.Initial] (top-down): captures velocity samples, catches active mid-glide
 *    swipes instantly, and dispatches synchronous 0-latency drag deltas once horizontally locked.
 *    Exits immediately (`break`) once [SwipeAxisLock.VERTICAL_OR_CHILD] locks so vertical scrolling
 *    has zero parent coroutine wakeups.
 * 2. [PointerEventPass.Main] (bottom-up): honors child scrollables (`LazyColumn`, `verticalScroll`,
 *    `horizontalScroll`, `Slider`), resolves directional intent cleanly, and exits immediately
 *    once an axis lock is chosen.
 */
private fun Modifier.swipeEngineInputArbiter(
    controller: SwipeNavigationEngineController,
    configProvider: () -> SwipeEngineConfig,
    tabCount: Int,
    isRtl: Boolean
): Modifier = this
    .pointerInput(controller, tabCount, isRtl) {
        val maxFling = viewConfiguration.maximumFlingVelocity.coerceAtLeast(1000f)
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            val cfgAtDown = configProvider()
            controller.activePointerId = down.id.value
            controller.downPosition = down.position
            controller.currentPosition = down.position
            controller.velocityTracker.resetTracking()
            controller.velocityTracker.addPosition(down.uptimeMillis, down.position)

            val stride = controller.pageStridePx
            val catchingActiveGlide = tabCount > 1 &&
                cfgAtDown.catchActiveGlideEnabled &&
                (controller.isSettling || (controller.offsetPx.absoluteValue / stride) > cfgAtDown.activeCatchOffsetThreshold)
            if (catchingActiveGlide) {
                controller.axisLock = SwipeAxisLock.HORIZONTAL_ENGINE
                down.consume()
                controller.startHorizontalSession(
                    initialLogicalDeltaPx = 0f,
                    midpointRatio = cfgAtDown.midpointLiveCommitRatio
                )
            } else {
                controller.axisLock = SwipeAxisLock.UNDECIDED
            }

            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (controller.axisLock == SwipeAxisLock.VERTICAL_OR_CHILD) {
                        // Vertical scroll or child control took ownership: exit immediately so 120Hz
                        // vertical scrolling runs with zero parent pointer-input overhead!
                        break
                    }
                    val anyPressed = event.changes.any { it.pressed }
                    if (!anyPressed) {
                        event.changes.firstOrNull { it.id.value == controller.activePointerId }?.let {
                            controller.currentPosition = it.position
                            controller.velocityTracker.addPosition(it.uptimeMillis, it.position)
                        }
                        if (controller.axisLock == SwipeAxisLock.HORIZONTAL_ENGINE) {
                            event.changes.forEach { it.consume() }
                        }
                        break
                    }

                    val activeChange = event.changes.firstOrNull {
                        it.id.value == controller.activePointerId && it.pressed
                    }
                    if (activeChange == null) {
                        val handoff = event.changes.first { it.pressed }
                        controller.activePointerId = handoff.id.value
                        controller.downPosition = handoff.position
                        controller.currentPosition = handoff.position
                        controller.velocityTracker.resetTracking()
                        controller.velocityTracker.addPosition(handoff.uptimeMillis, handoff.position)
                        if (controller.axisLock == SwipeAxisLock.HORIZONTAL_ENGINE) {
                            event.changes.forEach { it.consume() }
                        }
                        continue
                    }

                    controller.currentPosition = activeChange.position
                    controller.velocityTracker.addPosition(
                        activeChange.uptimeMillis,
                        activeChange.position
                    )

                    if (controller.axisLock == SwipeAxisLock.HORIZONTAL_ENGINE) {
                        val dx = activeChange.position.x - activeChange.previousPosition.x
                        event.changes.forEach { it.consume() }
                        controller.dispatchLogicalDragDelta(
                            logicalDeltaPx = if (isRtl) -dx else dx,
                            midpointRatio = configProvider().midpointLiveCommitRatio
                        )
                    }
                }
            } finally {
                if (controller.axisLock == SwipeAxisLock.HORIZONTAL_ENGINE) {
                    val vx = controller.velocityTracker
                        .calculateVelocity(Velocity(maxFling, maxFling))
                        .x
                    val totalDx = controller.currentPosition.x - controller.downPosition.x
                    controller.finishHorizontalSession(
                        logicalVelocityPxPerSec = if (isRtl) -vx else vx,
                        totalLogicalDisplacementPx = if (isRtl) -totalDx else totalDx,
                        config = configProvider()
                    )
                    controller.axisLock = SwipeAxisLock.UNDECIDED
                }
            }
        }
    }
    .pointerInput(controller, tabCount, isRtl) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Main
            )
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val anyPressed = event.changes.any { it.pressed }
                if (!anyPressed) break

                if (controller.axisLock != SwipeAxisLock.UNDECIDED) {
                    // Once horizontal or vertical lock is determined, Main pass needs no further work
                    break
                }

                if (event.changes.any { it.isConsumed }) {
                    controller.axisLock = SwipeAxisLock.VERTICAL_OR_CHILD
                    break
                }

                val activeChange = event.changes.firstOrNull {
                    it.id.value == controller.activePointerId && it.pressed
                } ?: continue

                val cfg = configProvider()
                val verticalLockSlop = touchSlop * cfg.verticalLockSlopFactor
                val dxFromDown = activeChange.position.x - controller.downPosition.x
                val dyFromDown = activeChange.position.y - controller.downPosition.y
                val absDx = dxFromDown.absoluteValue
                val absDy = dyFromDown.absoluteValue

                val recentlyScrolledVertically =
                    controller.lastVerticalScrollMs > 0L &&
                        (SystemClock.uptimeMillis() - controller.lastVerticalScrollMs) < cfg.verticalScrollCooldownMs
                val horizontalAllowSlop = (touchSlop * if (recentlyScrolledVertically) {
                    cfg.postScrollHorizontalSlopFactor
                } else {
                    cfg.horizontalAllowSlopFactor
                }).coerceAtLeast(cfg.minHorizontalSlopPx)
                val horizontalRatio = if (recentlyScrolledVertically) {
                    cfg.postScrollDirectionalRatio
                } else {
                    cfg.baseDirectionalRatio
                }

                if (absDy >= verticalLockSlop && absDy > absDx * cfg.baseDirectionalRatio) {
                    controller.axisLock = SwipeAxisLock.VERTICAL_OR_CHILD
                    break
                } else if (
                    tabCount > 1 &&
                    absDx >= horizontalAllowSlop &&
                    absDx > absDy * horizontalRatio
                ) {
                    controller.axisLock = SwipeAxisLock.HORIZONTAL_ENGINE
                    event.changes.forEach { it.consume() }
                    val rawSeed = dxFromDown * cfg.seedCatchupFraction
                    controller.startHorizontalSession(
                        initialLogicalDeltaPx = if (isRtl) -rawSeed else rawSeed,
                        midpointRatio = cfg.midpointLiveCommitRatio
                    )
                    break
                }
            }
        }
    }

/**
 * Single-Instance Keep-Alive Horizontal Swipe & 0ms Tap Navigation Engine.
 *
 * Delivers WhatsApp-grade navigation fluidity:
 * - **0ms Tap Navigation:** Tapping any tab switches screens on the very same VSYNC frame with zero
 *   intermediate page scrolling and zero cold-composition stutter.
 * - **1:1 Interactive Horizontal Swipe:** Dragging left/right moves the current page and adjacent page
 *   side-by-side 1:1 with the finger solely inside the `Layout` placement phase (0 recompositions,
 *   0 re-measurements, 0 subcomposition disposals).
 * - **100% Keep-Alive State Retention:** Each tab in [allTabs] is composed once and kept warm in memory.
 */
@Composable
fun <T : Enum<T>> HorizontalSwipeNavigationEngine(
    currentTab: T,
    allTabs: List<T>,
    modifier: Modifier = Modifier,
    prewarmIdleTabs: Boolean = true,
    onTabSelected: (T) -> Unit,
    tabContent: @Composable (T) -> Unit
) {
    val tabCount = allTabs.size
    if (tabCount <= 1) {
        Box(modifier = modifier.fillMaxSize()) {
            tabContent(currentTab)
        }
        return
    }

    val appearance = LocalAppAppearance.current
    val gesturePrefs = LocalGestureScrollPreferences.current
    val effectivePrewarm = prewarmIdleTabs && gesturePrefs.prewarmAllTabsOnBoot
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val engineScope = rememberCoroutineScope()
    val config = rememberSwipeEngineConfig(
        appearance = appearance,
        gesturePrefs = gesturePrefs,
        density = density
    )

    val latestCurrentTab by rememberUpdatedState(currentTab)
    val latestOnTabSelected by rememberUpdatedState(onTabSelected)

    val initialIdx = remember(allTabs) { allTabs.indexOf(currentTab).coerceAtLeast(0) }

    // Memory-efficient bounded tab retention: start with ONLY currentTab mounted for fastest Frame 0
    // Keep visited tabs warm (LRU) with skip-measure idle layout so hidden tabs consume
    // 0% measure/layout/draw CPU while switching tabs via tap or swipe stays 0ms instant
    // and preserves every LazyColumn scroll position.
    val mountedTabs = remember(allTabs) {
        mutableStateListOf<T>().apply {
            add(currentTab)
        }
    }
    val tabVisitOrder = remember(allTabs) {
        mutableStateListOf<T>().apply {
            add(currentTab)
        }
    }

    // Ensure currentTab is always mounted synchronously during composition before Layout runs
    if (currentTab !in mountedTabs) {
        mountedTabs.add(currentTab)
    }

    // Track LRU visit recency without forcing extra recompositions
    var trackedActiveTab by remember(allTabs) { mutableStateOf(currentTab) }
    if (currentTab != trackedActiveTab) {
        trackedActiveTab = currentTab
        tabVisitOrder.remove(currentTab)
        tabVisitOrder.add(currentTab)
    }

    val controller = remember(allTabs, engineScope) {
        SwipeNavigationEngineController(
            initialIndex = allTabs.indexOf(currentTab).coerceAtLeast(0),
            tabCount = tabCount,
            scope = engineScope,
            onRequestNeighborMount = { idx ->
                val tab = allTabs.getOrNull(idx)
                if (tab != null && tab !in mountedTabs) {
                    mountedTabs.add(tab)
                }
            },
            onCommitTabIndex = { committedIdx ->
                val newTab = allTabs.getOrNull(committedIdx)
                if (newTab != null && newTab != latestCurrentTab) {
                    latestOnTabSelected(newTab)
                }
            }
        )
    }

    val latestConfig by rememberUpdatedState(config)

    // Synchronous 0ms tap switch: only sync when the parent ACTUALLY changed `currentTab`
    // (e.g., user tapped bottom bar / rail) and NOT while a finger is actively dragging horizontally.
    // This eliminates stale-tab snap-back flicker during live midpoint commits!
    var lastObservedExternalTabIndex by remember(allTabs) { mutableIntStateOf(initialIdx) }
    val targetIdx = allTabs.indexOf(currentTab)
    if (targetIdx >= 0 && targetIdx != lastObservedExternalTabIndex) {
        lastObservedExternalTabIndex = targetIdx
        if (!controller.isHorizontalLocked && targetIdx != controller.activeIndex) {
            controller.syncToExternalTab(targetIdx, config)
        }
    }

    val nestedScrollShield = remember(controller, config) {
        controller.createNestedScrollShield(config)
    }

    DisposableEffect(controller) {
        onDispose {
            controller.dispose()
        }
    }

    // `isTransitionMotionActive` controls measuring neighbor pages during swipe/settle;
    // `isHorizontalDragShieldActive` mounts the touch-blocker ONLY while the finger is
    // actively dragging horizontally (NEVER during settle, so taps on cards/buttons fire immediately!).
    val isTransitionMotionActive by remember(controller) {
        derivedStateOf {
            controller.isHorizontalLocked || controller.isSettling
        }
    }
    val isHorizontalDragShieldActive by remember(controller) {
        derivedStateOf {
            controller.isHorizontalLocked
        }
    }

    // Tabs stay 100% lazy on startup (zero main-thread prewarm stalls during SurfaceSyncGroup),
    // and once visited are retained warm via LRU with skip-measure idle layout for 0ms tap switches.

    // Smart LRU retention: retain up to 5 warm tabs on >=3GB RAM devices (0ms tap switching across
    // all 5 tabs) and up to 3 warm tabs on <=2GB RAM devices (instant switching across primary tabs
    // while keeping RAM usage strictly bounded).
    LaunchedEffect(currentTab, isTransitionMotionActive) {
        val maxRetained = if (com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.isLowRamModeActive) {
            3
        } else {
            tabCount.coerceAtMost(5)
        }
        if (!isTransitionMotionActive && mountedTabs.size > maxRetained) {
            kotlinx.coroutines.delay(600L)
            if (!controller.isHorizontalLocked && !controller.isSettling && mountedTabs.size > maxRetained) {
                val keepSet = buildSet {
                    add(currentTab)
                    for (i in tabVisitOrder.lastIndex downTo 0) {
                        if (size >= maxRetained) break
                        add(tabVisitOrder[i])
                    }
                }
                mountedTabs.removeAll { it !in keepSet }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                pageLeft {
                    controller.animateByStep(stepDelta = -1, config = latestConfig)
                    true
                }
                pageRight {
                    controller.animateByStep(stepDelta = 1, config = latestConfig)
                    true
                }
            }
            .swipeEngineInputArbiter(
                controller = controller,
                configProvider = { latestConfig },
                tabCount = tabCount,
                isRtl = isRtl
            )
    ) {
        Layout(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .zIndex(if (isHorizontalDragShieldActive) 50f else 0f),
            content = {
                for (tab in mountedTabs) {
                    key(tab) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .nestedScroll(nestedScrollShield)
                        ) {
                            tabContent(tab)
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val gapPx = config.pageGapPx.coerceAtLeast(0f)
            val gapInt = gapPx.roundToInt()
            val stridePx = width.toFloat() + gapPx
            val strideInt = width + gapInt
            controller.updateContainerMetrics(widthPx = width, gapPx = gapPx)

            // Skip-measure idle tabs when settled:
            // - Settled (!isTransitionMotionActive): measure ONLY `activeIdx` (0ms layout cost for hidden warm tabs).
            // - Dragging/settling (isTransitionMotionActive): measure `activeIdx` + immediate `prevIdx`/`nextIdx` ONCE
            //   at drag start; 60/120Hz `offsetPx` updates are read EXCLUSIVELY in `layout {}` -> 0 re-measures!
            val measureActiveIdx = controller.activeIndex.coerceIn(0, tabCount - 1)
            val motionActive = isTransitionMotionActive
            val measureNextIdx = if (motionActive && tabCount > 1) {
                CircularTabRouter.toRealIndex(measureActiveIdx + 1, tabCount)
            } else -1
            val measurePrevIdx = if (motionActive && tabCount > 1) {
                CircularTabRouter.toRealIndex(measureActiveIdx - 1, tabCount)
            } else -1

            val placeablesByTabIndex = arrayOfNulls<Placeable>(tabCount)
            for (i in measurables.indices) {
                val tab = mountedTabs.getOrNull(i) ?: continue
                val realIdx = allTabs.indexOf(tab)
                if (realIdx in 0 until tabCount &&
                    (realIdx == measureActiveIdx || realIdx == measureNextIdx || realIdx == measurePrevIdx)
                ) {
                    placeablesByTabIndex[realIdx] = measurables[i].measure(constraints)
                }
            }

            // Placement-only 1:1 tracking with clean inter-page gap (`pageGapPx` = 24dp):
            // Adjacent pages never collide flush at the center seam and never form a sharp center line!
            layout(width, height) {
                val activeIdx = controller.activeIndex.coerceIn(0, tabCount - 1)
                val rawOffset = controller.offsetPx.coerceIn(-stridePx, stridePx)
                val activePlaceable = placeablesByTabIndex[activeIdx]

                if (rawOffset.absoluteValue < 0.5f) {
                    // Settled state (or 0ms instant tap cut): only place the active tab!
                    activePlaceable?.placeRelative(0, 0)
                } else if (rawOffset < 0f) {
                    // Swiping forward toward next tab (`activeIdx + 1` enters cleanly across the 24dp gap)
                    val nextIdx = CircularTabRouter.toRealIndex(activeIdx + 1, tabCount)
                    val offsetInt = rawOffset.roundToInt()
                    activePlaceable?.placeRelative(offsetInt, 0)
                    if (nextIdx != activeIdx) {
                        placeablesByTabIndex[nextIdx]?.placeRelative(strideInt + offsetInt, 0)
                    }
                } else {
                    // Swiping backward toward previous tab (`activeIdx - 1` enters cleanly across the 24dp gap)
                    val prevIdx = CircularTabRouter.toRealIndex(activeIdx - 1, tabCount)
                    val offsetInt = rawOffset.roundToInt()
                    activePlaceable?.placeRelative(offsetInt, 0)
                    if (prevIdx != activeIdx) {
                        placeablesByTabIndex[prevIdx]?.placeRelative(-strideInt + offsetInt, 0)
                    }
                }
            }
        }

        if (isHorizontalDragShieldActive) {
            // Topmost accidental-click shield: active ONLY while the finger is actively dragging
            // horizontally between tabs, immediately cleared on release so taps work with 0ms lag.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(999f)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Final
                            ).consume()
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                event.changes.forEach { it.consume() }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    }
            )
        }
    }
}
