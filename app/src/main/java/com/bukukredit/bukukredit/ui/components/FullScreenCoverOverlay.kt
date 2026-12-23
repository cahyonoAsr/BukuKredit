package com.bukukredit.bukukredit.ui.components

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Paint
import android.graphics.Typeface
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.data.preferences.ScreenCoverUnlockMode
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val INDONESIAN_LOCALE = Locale.Builder().setLanguage("id").setRegion("ID").build()

// Pre-computed deterministic particle tables (zero per-frame heap allocations)
private val AURORA_STARS: Array<FloatArray> = Array(42) { i ->
    val x = ((i * 73 + 19) % 100) / 100f
    val y = ((i * 41 + 11) % 62) / 100f
    val r = 0.9f + (i % 3) * 0.65f
    val phase = i * 0.77f
    floatArrayOf(x, y, r, phase)
}

private const val MATRIX_COLUMN_COUNT = 22
private val MATRIX_GLYPHS = charArrayOf(
    '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
    'A', 'B', 'C', 'D', 'E', 'F', 'K', 'R', 'X', 'Z',
    '¥', '§', '≡', '∑', '∆', 'Ω', 'λ', 'π', '✦', '◈'
)
private val MATRIX_COL_SEEDS: Array<FloatArray> = Array(MATRIX_COLUMN_COUNT) { i ->
    val speed = 0.24f + ((i * 37) % 10) * 0.042f
    val phase = ((i * 59) % 100) / 100f
    val trailLen = 8f + (i % 7) * 2f
    val glyphOffset = (i * 13).toFloat()
    floatArrayOf(speed, phase, trailLen, glyphOffset)
}

private val COSMIC_STARS: Array<FloatArray> = Array(96) { i ->
    val arm = i % 3
    val radiusFrac = 0.08f + (i / 96f) * 0.88f
    val baseAngle = arm * (2f * PI.toFloat() / 3f) + radiusFrac * 4.2f + ((i * 17) % 10 - 5) * 0.045f
    val size = 1.0f + (i % 4) * 0.65f
    val hueType = (i % 4).toFloat()
    floatArrayOf(radiusFrac, baseAngle, size, hueType)
}

private val FIREFLY_SPECS: Array<FloatArray> = Array(18) { i ->
    val cx = 0.10f + ((i * 47 + 13) % 80) / 100f
    val cy = 0.12f + ((i * 31 + 17) % 76) / 100f
    val fx = 0.35f + (i % 5) * 0.11f
    val fy = 0.28f + ((i * 3) % 5) * 0.10f
    val phase = i * 0.91f
    floatArrayOf(cx, cy, fx, fy, phase)
}

private val AUTO_RIPPLE_ORIGINS: Array<FloatArray> = arrayOf(
    floatArrayOf(0.24f, 0.26f, 0.00f),
    floatArrayOf(0.76f, 0.34f, 0.22f),
    floatArrayOf(0.50f, 0.56f, 0.46f),
    floatArrayOf(0.28f, 0.74f, 0.68f),
    floatArrayOf(0.74f, 0.72f, 0.86f)
)

private data class InteractiveTouchRipple(
    val xFraction: Float,
    val yFraction: Float,
    val bornTimeSec: Float
)

private data class LiveBatteryReading(
    val percent: Int = 100,
    val isCharging: Boolean = false
)

private fun readBatteryStatus(context: Context): LiveBatteryReading {
    return runCatching {
        val intent = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        LiveBatteryReading(percent = pct, isCharging = charging)
    }.getOrDefault(LiveBatteryReading())
}

/**
 * Full-screen edge-to-edge animated screen cover overlay.
 * Renders 5 completely distinct animated themes plus 1 pure `#000000` AMOLED Digital Clock theme,
 * handles touch/swipe unlock gestures cleanly, pauses all frame loops offscreen, and supports
 * optional PIN verification on unlock.
 */
@Composable
fun FullScreenCoverOverlay(
    visible: Boolean,
    prefs: ScreenCoverPreferences,
    storeName: String,
    pinRequired: Boolean,
    onRequestUnlock: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 360)),
        exit = fadeOut(animationSpec = tween(durationMillis = 240)),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
    ) {
        FullScreenCoverContent(
            prefs = prefs,
            storeName = storeName,
            pinRequired = pinRequired,
            onRequestUnlock = onRequestUnlock
        )
    }
}

@Composable
private fun FullScreenCoverContent(
    prefs: ScreenCoverPreferences,
    storeName: String,
    pinRequired: Boolean,
    onRequestUnlock: () -> Unit
) {
    // Intercept hardware/gesture Back so cover stays intact until intentionally unlocked
    BackHandler(enabled = true) {
        if (prefs.unlockMode == ScreenCoverUnlockMode.SINGLE_TAP) {
            onRequestUnlock()
        }
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val scope = rememberCoroutineScope()

    // Live wall-clock tick (updates once per second cleanly)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryReading by remember { mutableStateOf(readBatteryStatus(context)) }
    LaunchedEffect(Unit) {
        var tickCount = 0
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (tickCount % 15 == 0) {
                batteryReading = readBatteryStatus(context)
            }
            tickCount++
            delay(1000L)
        }
    }

    // Continuous smooth animation clock — completely paused for pure black clock & when backgrounded
    var elapsedSec by remember(prefs.theme) { mutableFloatStateOf(0f) }
    val needsContinuousAnimation = !prefs.theme.isPureBlackClock
    LaunchedEffect(lifecycleOwner, needsContinuousAnimation, prefs.animationSpeed, windowInfo.isWindowFocused) {
        if (!needsContinuousAnimation) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastFrameNs = 0L
            val speed = prefs.animationSpeed.multiplier
            while (true) {
                if (!windowInfo.isWindowFocused) {
                    lastFrameNs = 0L
                    delay(180L)
                    continue
                }
                withFrameNanos { frameNs ->
                    if (lastFrameNs != 0L) {
                        val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        elapsedSec += dt * speed
                    }
                    lastFrameNs = frameNs
                }
            }
        }
    }

    // Interactive touch ripples for LIQUID_RIPPLE theme
    val touchRipples = remember { mutableStateListOf<InteractiveTouchRipple>() }

    // Swipe-up drag offset for SWIPE_UP unlock mode
    val dragOffsetPx = remember { Animatable(0f) }
    val swipeThresholdPx = with(density) { 110.dp.toPx() }
    var singleTapNoticeVisible by remember { mutableStateOf(false) }
    var singleTapCounter by remember { mutableIntStateOf(0) }
    LaunchedEffect(singleTapCounter) {
        if (singleTapCounter > 0) {
            singleTapNoticeVisible = true
            delay(1600L)
            singleTapNoticeVisible = false
        }
    }

    val gestureModifier = when (prefs.unlockMode) {
        ScreenCoverUnlockMode.SINGLE_TAP -> Modifier.pointerInput(prefs.unlockMode) {
            detectTapGestures(onTap = { onRequestUnlock() })
        }
        ScreenCoverUnlockMode.DOUBLE_TAP -> Modifier.pointerInput(prefs.unlockMode, prefs.theme) {
            detectTapGestures(
                onTap = { pos ->
                    if (prefs.theme == ScreenCoverTheme.LIQUID_RIPPLE && size.width > 0 && size.height > 0) {
                        touchRipples.add(
                            InteractiveTouchRipple(
                                xFraction = (pos.x / size.width.toFloat()).coerceIn(0f, 1f),
                                yFraction = (pos.y / size.height.toFloat()).coerceIn(0f, 1f),
                                bornTimeSec = elapsedSec
                            )
                        )
                        if (touchRipples.size > 6) touchRipples.removeAt(0)
                    }
                    singleTapCounter++
                },
                onDoubleTap = { onRequestUnlock() }
            )
        }
        ScreenCoverUnlockMode.SWIPE_UP -> Modifier
            .pointerInput(prefs.unlockMode, prefs.theme) {
                detectTapGestures(
                    onTap = { pos ->
                        if (prefs.theme == ScreenCoverTheme.LIQUID_RIPPLE && size.width > 0 && size.height > 0) {
                            touchRipples.add(
                                InteractiveTouchRipple(
                                    xFraction = (pos.x / size.width.toFloat()).coerceIn(0f, 1f),
                                    yFraction = (pos.y / size.height.toFloat()).coerceIn(0f, 1f),
                                    bornTimeSec = elapsedSec
                                )
                            )
                            if (touchRipples.size > 6) touchRipples.removeAt(0)
                        }
                        singleTapCounter++
                    }
                )
            }
            .pointerInput(prefs.unlockMode) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        val next = (dragOffsetPx.value + dragAmount).coerceAtMost(0f)
                        scope.launch { dragOffsetPx.snapTo(next) }
                    },
                    onDragEnd = {
                        if (abs(dragOffsetPx.value) >= swipeThresholdPx) {
                            onRequestUnlock()
                        } else {
                            scope.launch {
                                dragOffsetPx.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragOffsetPx.animateTo(0f, spring()) }
                    }
                )
            }
    }

    val dragProgress = (abs(dragOffsetPx.value) / (swipeThresholdPx * 1.8f)).coerceIn(0f, 0.55f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer {
                translationY = dragOffsetPx.value * 0.45f
                alpha = 1f - dragProgress
            }
            .then(gestureModifier)
            .testTag("full_screen_cover_overlay")
    ) {
        // Layer 1: Full-screen Theme Animation or Pure Black AMOLED Surface
        when (prefs.theme) {
            ScreenCoverTheme.AURORA_SILK -> AuroraSilkCanvas(timeSec = elapsedSec)
            ScreenCoverTheme.CYBER_MATRIX -> CyberMatrixCanvas(timeSec = elapsedSec)
            ScreenCoverTheme.COSMIC_ORBIT -> CosmicOrbitCanvas(timeSec = elapsedSec)
            ScreenCoverTheme.LIQUID_RIPPLE -> LiquidRippleFireflyCanvas(
                timeSec = elapsedSec,
                touchRipples = touchRipples
            )
            ScreenCoverTheme.PRISM_GEOMETRY -> PrismGeometryCanvas(timeSec = elapsedSec)
            ScreenCoverTheme.DIGITAL_CLOCK_BLACK -> {
                // Pure #000000 AMOLED true black surface (0 sub-pixel backlight power)
                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            }
        }

        // Layer 2: Clock, Date, Battery & Store Name Overlay
        if (prefs.theme.isPureBlackClock) {
            AmoledDigitalClockCenterpiece(
                nowMillis = nowMillis,
                prefs = prefs,
                storeName = storeName,
                battery = batteryReading
            )
        } else if (prefs.showClockOverlay) {
            AnimatedThemeClockHud(
                nowMillis = nowMillis,
                prefs = prefs,
                storeName = storeName,
                battery = batteryReading
            )
        }

        // Layer 3: Subtle Unlock Hint Footer (respects system bar area gracefully)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (singleTapNoticeVisible && prefs.unlockMode != ScreenCoverUnlockMode.SINGLE_TAP) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = prefs.unlockMode.hintId,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when {
                        pinRequired -> Icons.Rounded.Lock
                        prefs.unlockMode == ScreenCoverUnlockMode.SWIPE_UP -> Icons.Rounded.KeyboardArrowUp
                        else -> Icons.Rounded.TouchApp
                    },
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (prefs.theme.isPureBlackClock) 0.42f else 0.65f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = buildString {
                        append(prefs.unlockMode.hintId)
                        if (pinRequired) append(" • PIN")
                    },
                    color = Color.White.copy(alpha = if (prefs.theme.isPureBlackClock) 0.42f else 0.70f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Layer 4: True Black Dimming Veil (night-friendly & saves AMOLED battery)
        if (prefs.brightnessDimLevel > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = prefs.brightnessDimLevel.coerceIn(0f, 0.75f)))
            )
        }
    }
}

// =================================================================================================
// TEMA 1: AURORA GELOMBANG SUTRA (Harmonic Multi-Layer Polar Aurora Curtains)
// =================================================================================================
@Composable
private fun AuroraSilkCanvas(timeSec: Float) {
    val ribbonPath = remember { Path() }
    val bgColors = remember { listOf(Color(0xFF030714), Color(0xFF071B2E), Color(0xFF040A18)) }
    val curtainColors = remember {
        listOf(
            Color(0xFF10B981),
            Color(0xFF22D3EE),
            Color(0xFF818CF8),
            Color(0xFF34D399)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(brush = Brush.verticalGradient(bgColors))

        // Twinkling arctic sky stars
        for (star in AURORA_STARS) {
            val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(timeSec * 1.4f + star[3]))
            drawCircle(
                color = Color.White.copy(alpha = 0.55f * twinkle),
                radius = star[2] * density,
                center = Offset(star[0] * w, star[1] * h)
            )
        }

        // 4 layered flowing silk aurora ribbons with vertical shimmer curtains
        val segments = 24
        for (layer in 0..3) {
            val baseY = h * (0.24f + layer * 0.13f)
            val amp1 = h * (0.045f + layer * 0.010f)
            val amp2 = h * 0.024f
            val speed = (0.52f + layer * 0.14f) * if (layer % 2 == 0) 1f else -1f
            val curtainHeight = h * (0.22f + layer * 0.04f)
            val baseColor = curtainColors[layer]

            ribbonPath.reset()
            for (s in 0..segments) {
                val frac = s / segments.toFloat()
                val x = frac * w
                val wave = sin(frac * PI.toFloat() * (2.2f + layer * 0.45f) + timeSec * speed) * amp1 +
                    cos(frac * PI.toFloat() * 4.5f - timeSec * speed * 1.3f + layer) * amp2
                val y = baseY + wave
                if (s == 0) ribbonPath.moveTo(x, y) else ribbonPath.lineTo(x, y)
            }
            for (s in segments downTo 0) {
                val frac = s / segments.toFloat()
                val x = frac * w
                val wave = sin(frac * PI.toFloat() * (2.2f + layer * 0.45f) + timeSec * speed) * amp1 +
                    cos(frac * PI.toFloat() * 4.5f - timeSec * speed * 1.3f + layer) * amp2
                val lift = curtainHeight * (0.72f + 0.28f * sin(frac * 6f + timeSec * 0.8f + layer))
                ribbonPath.lineTo(x, baseY + wave + lift)
            }
            ribbonPath.close()

            val alphaTop = 0.34f - layer * 0.04f
            drawPath(
                path = ribbonPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = 0f),
                        baseColor.copy(alpha = alphaTop),
                        baseColor.copy(alpha = alphaTop * 0.45f),
                        Color.Transparent
                    ),
                    startY = baseY - amp1 - amp2,
                    endY = baseY + curtainHeight + amp1
                )
            )
        }
    }
}

// =================================================================================================
// TEMA 2: HUJAN MATRIX DIGITAL (Vertical Falling Code Streams with Glowing Heads)
// =================================================================================================
@Composable
private fun CyberMatrixCanvas(timeSec: Float) {
    val headPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
    }
    val trailPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Deep cyber obsidian gradient
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF010804), Color(0xFF03140B), Color(0xFF010603))
            )
        )

        val colW = w / MATRIX_COLUMN_COUNT.toFloat()
        val cellH = (colW * 1.25f).coerceIn(18f, 36f)
        val rows = (h / cellH).toInt().coerceAtLeast(16) + 6

        headPaint.textSize = (colW * 0.72f).coerceIn(14f, 28f)
        trailPaint.textSize = headPaint.textSize

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            for (c in 0 until MATRIX_COLUMN_COUNT) {
                val spec = MATRIX_COL_SEEDS[c]
                val speed = spec[0]
                val phase = spec[1]
                val trailLen = spec[2].toInt()
                val glyphBase = spec[3].toInt()

                val progress = (timeSec * speed + phase) % 1.45f
                val headRow = (progress * rows).toInt()
                val cx = (c + 0.5f) * colW

                // Faint ambient emerald column glow behind active head
                val headY = headRow * cellH
                if (headY in -cellH..(h + cellH * 2)) {
                    drawCircle(
                        color = Color(0xFF00E676).copy(alpha = 0.14f),
                        radius = colW * 1.15f,
                        center = Offset(cx, headY)
                    )
                }

                for (step in 0 until trailLen) {
                    val row = headRow - step
                    val y = row * cellH
                    if (y < -cellH || y > h + cellH) continue
                    val glyphIdx = (glyphBase + row * 7 + (timeSec * 3.5f).toInt() + step)
                        .let { ((it % MATRIX_GLYPHS.size) + MATRIX_GLYPHS.size) % MATRIX_GLYPHS.size }
                    val ch = MATRIX_GLYPHS[glyphIdx].toString()

                    if (step == 0) {
                        headPaint.color = Color(0xFFD9FFE8).toArgb()
                        native.drawText(ch, cx, y, headPaint)
                    } else {
                        val fade = (1f - step.toFloat() / trailLen.toFloat()).coerceIn(0.06f, 0.92f)
                        val color = if (step <= 2) {
                            Color(0xFF00FF88).copy(alpha = fade * 0.92f)
                        } else {
                            Color(0xFF00C853).copy(alpha = fade * 0.68f)
                        }
                        trailPaint.color = color.toArgb()
                        native.drawText(ch, cx, y, trailPaint)
                    }
                }
            }
        }
    }
}

// =================================================================================================
// TEMA 3: GALAKSI ORBIT KOSMIK (Spiral Galaxy + Planetary Orbits + Shooting Meteors)
// =================================================================================================
@Composable
private fun CosmicOrbitCanvas(timeSec: Float) {
    val starColors = remember {
        arrayOf(
            Color(0xFFE0E7FF),
            Color(0xFFC084FC),
            Color(0xFFF472B6),
            Color(0xFF67E8F9)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.48f
        val maxR = min(w, h) * 0.48f

        // Deep cosmic nebula backdrop
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1A0B3B), Color(0xFF0A051D), Color(0xFF03020A)),
                center = Offset(cx, cy),
                radius = maxR * 1.9f
            )
        )

        // Luminous galactic core glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFA855F7).copy(alpha = 0.32f),
                    Color(0xFFEC4899).copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = maxR * 0.72f
            ),
            radius = maxR * 0.72f,
            center = Offset(cx, cy)
        )

        // 3 tilted orbital rings & orbiting planets
        for (ring in 0..2) {
            val rx = maxR * (0.36f + ring * 0.26f)
            val ry = rx * (0.42f + ring * 0.08f)
            val ringColor = starColors[(ring + 1) % starColors.size]
            drawOval(
                color = ringColor.copy(alpha = 0.22f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.1.dp.toPx())
            )
            val orbitAngle = timeSec * (0.55f - ring * 0.13f) + ring * 2.1f
            val px = cx + cos(orbitAngle) * rx
            val py = cy + sin(orbitAngle) * ry
            val planetR = (5.5f + ring * 1.8f) * density
            drawCircle(
                color = ringColor.copy(alpha = 0.30f),
                radius = planetR * 2.3f,
                center = Offset(px, py)
            )
            drawCircle(
                color = ringColor,
                radius = planetR,
                center = Offset(px, py)
            )
        }

        // Rotating 3-arm logarithmic spiral galaxy stars
        for (star in COSMIC_STARS) {
            val dist = star[0] * maxR * 1.18f
            val angularSpeed = 0.12f + (1f - star[0]) * 0.34f
            val angle = star[1] + timeSec * angularSpeed
            val sx = cx + cos(angle) * dist
            val sy = cy + sin(angle) * dist * 0.78f
            val twinkle = 0.45f + 0.55f * sin(timeSec * 2.1f + star[1] * 3f)
            val col = starColors[star[3].toInt() % starColors.size]
            drawCircle(
                color = col.copy(alpha = (0.85f * twinkle).coerceIn(0.15f, 0.95f)),
                radius = star[2] * density * 0.75f,
                center = Offset(sx, sy)
            )
        }

        // Periodic diagonal shooting meteor every ~4.5s
        val meteorCycle = timeSec % 4.5f
        if (meteorCycle < 0.85f) {
            val p = meteorCycle / 0.85f
            val seed = (timeSec / 4.5f).toInt()
            val startX = w * (0.15f + (seed * 37 % 70) / 100f)
            val startY = h * (0.08f + (seed * 23 % 32) / 100f)
            val dx = w * 0.34f
            val dy = h * 0.18f
            val headX = startX + dx * p
            val headY = startY + dy * p
            val tailX = headX - dx * 0.24f
            val tailY = headY - dy * 0.24f
            val fade = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0xFFE0F2FE).copy(alpha = 0.92f * fade)),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY)
                ),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = fade),
                radius = 2.6.dp.toPx(),
                center = Offset(headX, headY)
            )
        }
    }
}

// =================================================================================================
// TEMA 4: RIAK AIR & KUNANG-KUNANG (Concentric Water Ripples + Organic Drifting Fireflies)
// =================================================================================================
@Composable
private fun LiquidRippleFireflyCanvas(
    timeSec: Float,
    touchRipples: List<InteractiveTouchRipple>
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val maxRadius = min(w, h) * 0.44f

        // Midnight tranquil pond backdrop
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF031019), Color(0xFF062333), Color(0xFF020B12))
            )
        )

        // Timed autonomous water drops producing concentric rings
        for (origin in AUTO_RIPPLE_ORIGINS) {
            val cycle = ((timeSec * 0.24f) + origin[2]) % 1f
            val cx = origin[0] * w
            val cy = origin[1] * h
            for (ring in 0..2) {
                val rProg = (cycle - ring * 0.14f)
                if (rProg in 0.01f..1f) {
                    val radius = rProg * maxRadius
                    val alpha = (1f - rProg) * (1f - rProg) * 0.48f
                    drawCircle(
                        color = Color(0xFF22D3EE).copy(alpha = alpha),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = (2.2f - rProg * 1.4f).coerceAtLeast(0.6f).dp.toPx())
                    )
                }
            }
        }

        // Interactive tap ripples triggered by user's finger
        for (tap in touchRipples) {
            val age = timeSec - tap.bornTimeSec
            if (age in 0f..2.6f) {
                val p = age / 2.6f
                val cx = tap.xFraction * w
                val cy = tap.yFraction * h
                for (ring in 0..1) {
                    val rp = (p - ring * 0.16f)
                    if (rp in 0.01f..1f) {
                        val alpha = (1f - rp) * (1f - rp) * 0.72f
                        drawCircle(
                            color = Color(0xFF67E8F9).copy(alpha = alpha),
                            radius = rp * maxRadius * 1.15f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        // Warm golden-amber fireflies gliding along Lissajous paths
        for (fly in FIREFLY_SPECS) {
            val driftX = sin(timeSec * fly[2] + fly[4]) * w * 0.09f
            val driftY = cos(timeSec * fly[3] + fly[4] * 1.3f) * h * 0.07f
            val fx = (fly[0] * w + driftX).coerceIn(12f, w - 12f)
            val fy = (fly[1] * h + driftY).coerceIn(12f, h - 12f)
            val pulse = 0.25f + 0.75f * (0.5f + 0.5f * sin(timeSec * 2.4f + fly[4] * 2f))
            val haloR = (12f + 10f * pulse) * density
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE047).copy(alpha = 0.45f * pulse),
                        Color(0xFFF59E0B).copy(alpha = 0.14f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(fx, fy),
                    radius = haloR
                ),
                radius = haloR,
                center = Offset(fx, fy)
            )
            drawCircle(
                color = Color(0xFFFEF9C3).copy(alpha = 0.92f * pulse),
                radius = 2.4.dp.toPx(),
                center = Offset(fx, fy)
            )
        }
    }
}

// =================================================================================================
// TEMA 5: GEOMETRI KRISTAL PRISMA (Rotating Morphing Crystal Polygons + Spectral Light Beams)
// =================================================================================================
@Composable
private fun PrismGeometryCanvas(timeSec: Float) {
    val polyPath = remember { Path() }
    val palette = remember {
        arrayOf(
            Color(0xFFF43F5E),
            Color(0xFF8B5CF6),
            Color(0xFF06B6D4),
            Color(0xFFF59E0B),
            Color(0xFFEC4899)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val cx = w * 0.5f
        val cy = h * 0.48f
        val baseR = min(w, h) * 0.44f

        // Royal obsidian-indigo prism backdrop
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF090516), Color(0xFF150B2E), Color(0xFF06040F)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )

        // Sweeping spectral light rays from center
        val rayCount = 8
        for (r in 0 until rayCount) {
            val rayAngle = timeSec * 0.22f + r * (2f * PI.toFloat() / rayCount)
            val ex = cx + cos(rayAngle) * (w + h) * 0.5f
            val ey = cy + sin(rayAngle) * (w + h) * 0.5f
            val col = palette[r % palette.size]
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(col.copy(alpha = 0.22f), Color.Transparent),
                    start = Offset(cx, cy),
                    end = Offset(ex, ey)
                ),
                start = Offset(cx, cy),
                end = Offset(ex, ey),
                strokeWidth = 28.dp.toPx()
            )
        }

        // 5 nested rotating breathing crystal polygons with facet spokes
        val sidesList = intArrayOf(6, 8, 6, 4, 3)
        for (layer in 0 until 5) {
            val sides = sidesList[layer]
            val breath = 1f + 0.08f * sin(timeSec * (0.9f + layer * 0.2f) + layer * 1.2f)
            val radius = baseR * (1.02f - layer * 0.17f) * breath
            val rot = timeSec * (0.28f + layer * 0.12f) * if (layer % 2 == 0) 1f else -1f
            val col = palette[layer % palette.size]

            polyPath.reset()
            for (v in 0 until sides) {
                val theta = rot + v * (2f * PI.toFloat() / sides)
                val vx = cx + cos(theta) * radius
                val vy = cy + sin(theta) * radius
                if (v == 0) polyPath.moveTo(vx, vy) else polyPath.lineTo(vx, vy)
            }
            polyPath.close()

            drawPath(
                path = polyPath,
                color = col.copy(alpha = 0.06f + layer * 0.02f)
            )
            drawPath(
                path = polyPath,
                color = col.copy(alpha = 0.65f - layer * 0.06f),
                style = Stroke(width = (1.9f - layer * 0.18f).coerceAtLeast(1f).dp.toPx())
            )

            // Draw glowing crystal corner vertices & inner spoke lines on outer 2 prisms
            if (layer <= 1) {
                for (v in 0 until sides) {
                    val theta = rot + v * (2f * PI.toFloat() / sides)
                    val vx = cx + cos(theta) * radius
                    val vy = cy + sin(theta) * radius
                    drawCircle(
                        color = Color.White.copy(alpha = 0.78f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(vx, vy)
                    )
                    if (layer == 0) {
                        val oppositeTheta = theta + PI.toFloat()
                        val ox = cx + cos(oppositeTheta) * radius * 0.32f
                        val oy = cy + sin(oppositeTheta) * radius * 0.32f
                        drawLine(
                            color = col.copy(alpha = 0.22f),
                            start = Offset(vx, vy),
                            end = Offset(ox, oy),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// TEMA 6: JAM DIGITAL HITAM AMOLED (Pure #000000 Black Background + Anti Burn-In Pixel Shift)
// =================================================================================================
@Composable
private fun AmoledDigitalClockCenterpiece(
    nowMillis: Long,
    prefs: ScreenCoverPreferences,
    storeName: String,
    battery: LiveBatteryReading
) {
    val date = remember(nowMillis / 1000L) { Date(nowMillis) }
    val minuteBucket = (nowMillis / 60_000L).toInt()
    // Gentle anti-burn-in pixel shift (+/- 10dp) rotating every minute
    val density = LocalDensity.current
    val shiftX = remember(minuteBucket, density.density) {
        with(density) { (sin(minuteBucket * 0.75) * 10.0).toFloat().dp.toPx().roundToInt() }
    }
    val shiftY = remember(minuteBucket, density.density) {
        with(density) { (cos(minuteBucket * 0.55) * 12.0).toFloat().dp.toPx().roundToInt() }
    }

    val hourMin = remember(nowMillis / 1000L, prefs.use24HourFormat) {
        SimpleDateFormat(if (prefs.use24HourFormat) "HH:mm" else "hh:mm", INDONESIAN_LOCALE).format(date)
    }
    val secondsStr = remember(nowMillis / 1000L) {
        SimpleDateFormat("ss", INDONESIAN_LOCALE).format(date)
    }
    val amPmStr = remember(nowMillis / 1000L, prefs.use24HourFormat) {
        if (prefs.use24HourFormat) "" else SimpleDateFormat("a", INDONESIAN_LOCALE).format(date)
    }
    val dateLabel = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", INDONESIAN_LOCALE).format(date)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .offset { IntOffset(shiftX, shiftY) }
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (prefs.showStoreName && storeName.isNotBlank()) {
                Text(
                    text = storeName.uppercase(INDONESIAN_LOCALE),
                    color = Color.White.copy(alpha = 0.52f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.4.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Crisp ultra-large digital clock
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = hourMin,
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 76.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2).sp
                )
                if (prefs.showSeconds || amPmStr.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(
                        modifier = Modifier.padding(bottom = 12.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        if (amPmStr.isNotEmpty()) {
                            Text(
                                text = amPmStr,
                                color = Color(0xFF38BDF8),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (prefs.showSeconds) {
                            Text(
                                text = ":$secondsStr",
                                color = Color.White.copy(alpha = 0.65f),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Thin luminous accent hairline
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF38BDF8).copy(alpha = 0.55f))
            )

            if (prefs.showDateInfo) {
                Text(
                    text = dateLabel,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            if (prefs.showBatteryInfo) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                        contentDescription = null,
                        tint = if (battery.isCharging) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = buildString {
                            append("${battery.percent}%")
                            if (battery.isCharging) append(" • Mengisi")
                        },
                        color = Color.White.copy(alpha = 0.72f),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// =================================================================================================
// CLOCK HUD FOR THE 5 ANIMATED THEMES
// =================================================================================================
@Composable
private fun AnimatedThemeClockHud(
    nowMillis: Long,
    prefs: ScreenCoverPreferences,
    storeName: String,
    battery: LiveBatteryReading
) {
    val date = remember(nowMillis / 1000L) { Date(nowMillis) }
    val timePattern = remember(prefs.use24HourFormat, prefs.showSeconds) {
        when {
            prefs.use24HourFormat && prefs.showSeconds -> "HH:mm:ss"
            prefs.use24HourFormat -> "HH:mm"
            prefs.showSeconds -> "hh:mm:ss a"
            else -> "hh:mm a"
        }
    }
    val timeText = remember(nowMillis / 1000L, timePattern) {
        SimpleDateFormat(timePattern, INDONESIAN_LOCALE).format(date)
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", INDONESIAN_LOCALE).format(date)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            if (prefs.showStoreName && storeName.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = storeName,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = timeText,
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (prefs.showSeconds) 50.sp else 64.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                textAlign = TextAlign.Center
            )

            if (prefs.showDateInfo) {
                Text(
                    text = dateText,
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            if (prefs.showBatteryInfo) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.26f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                        contentDescription = null,
                        tint = if (battery.isCharging) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${battery.percent}%",
                        color = Color.White.copy(alpha = 0.85f),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * Compact static miniature preview thumbnail rendered inside the Settings theme selector
 * so each of the 6 screen cover themes is immediately visually distinguishable.
 */
@Composable
fun ScreenCoverThemeMiniPreview(
    theme: ScreenCoverTheme,
    modifier: Modifier = Modifier
) {
    val accent = Color(theme.accentHex)
    val secondary = Color(theme.secondaryHex)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (theme) {
                ScreenCoverTheme.AURORA_SILK -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF040A1A), Color(0xFF08223A))))
                    val p = Path().apply {
                        moveTo(0f, h * 0.55f)
                        quadraticTo(w * 0.35f, h * 0.15f, w * 0.65f, h * 0.50f)
                        quadraticTo(w * 0.85f, h * 0.72f, w, h * 0.35f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(p, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.72f), secondary.copy(alpha = 0.58f))))
                }
                ScreenCoverTheme.CYBER_MATRIX -> {
                    drawRect(Color(0xFF020C06))
                    for (col in 0..5) {
                        val x = (col + 0.5f) * (w / 6f)
                        val dropH = h * (0.35f + (col % 3) * 0.25f)
                        drawLine(
                            brush = Brush.verticalGradient(listOf(Color.Transparent, accent)),
                            start = Offset(x, 0f),
                            end = Offset(x, dropH),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color(0xFFD9FFE8), radius = 1.6.dp.toPx(), center = Offset(x, dropH))
                    }
                }
                ScreenCoverTheme.COSMIC_ORBIT -> {
                    drawRect(Brush.radialGradient(listOf(Color(0xFF1D0D42), Color(0xFF04020B))))
                    drawOval(
                        color = accent.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.14f, h * 0.30f),
                        size = Size(w * 0.72f, h * 0.40f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(secondary, radius = 3.dp.toPx(), center = Offset(w * 0.78f, h * 0.44f))
                    drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(w * 0.5f, h * 0.5f))
                }
                ScreenCoverTheme.LIQUID_RIPPLE -> {
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF031420), Color(0xFF072B3D))))
                    drawCircle(accent.copy(alpha = 0.55f), radius = min(w, h) * 0.36f, style = Stroke(1.3.dp.toPx()))
                    drawCircle(accent.copy(alpha = 0.32f), radius = min(w, h) * 0.20f, style = Stroke(1.1.dp.toPx()))
                    drawCircle(secondary, radius = 2.2.dp.toPx(), center = Offset(w * 0.72f, h * 0.28f))
                    drawCircle(secondary.copy(alpha = 0.8f), radius = 1.8.dp.toPx(), center = Offset(w * 0.28f, h * 0.70f))
                }
                ScreenCoverTheme.PRISM_GEOMETRY -> {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF0D0620), Color(0xFF1B0E3B))))
                    val r = min(w, h) * 0.34f
                    val hex = Path().apply {
                        for (i in 0 until 6) {
                            val a = (i * 60.0) * PI / 180.0
                            val px = w * 0.5f + cos(a).toFloat() * r
                            val py = h * 0.5f + sin(a).toFloat() * r
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(hex, accent.copy(alpha = 0.82f), style = Stroke(1.5.dp.toPx()))
                    drawRoundRect(
                        color = secondary.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.36f, h * 0.36f),
                        size = Size(w * 0.28f, h * 0.28f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(1.2.dp.toPx())
                    )
                }
                ScreenCoverTheme.DIGITAL_CLOCK_BLACK -> {
                    drawRect(Color.Black)
                }
            }
        }
        if (theme.isPureBlackClock) {
            Text(
                text = "12:00",
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
