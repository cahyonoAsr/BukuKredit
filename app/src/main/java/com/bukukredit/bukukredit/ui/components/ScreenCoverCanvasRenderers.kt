package com.bukukredit.bukukredit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.bukukredit.bukukredit.data.preferences.ScreenCoverSpeed
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dispatches to 5 completely distinct procedural Canvas animations (plus pure-black AMOLED).
 * Every theme uses its own motion model, geometry, and color physics — zero shared animation loops.
 */
@Composable
fun ScreenCoverAnimatedBackdrop(
    theme: ScreenCoverTheme,
    speed: ScreenCoverSpeed,
    backdropOpacity: Float,
    modifier: Modifier = Modifier
) {
    if (theme == ScreenCoverTheme.DIGITAL_CLOCK_AMOLED) {
        // Pure #000000 AMOLED true black for zero pixel glow & maximum OLED battery savings
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = Color.Black)
        }
        return
    }

    var elapsedSeconds by remember(theme) { mutableFloatStateOf(0f) }
    val lowRam = AdaptivePerformanceAiEngine.isLowRamModeActive

    LaunchedEffect(theme, speed, lowRam) {
        var prevNanos = 0L
        var accumulatedFrameDelta = 0L
        // Cap update cadence gently on low-RAM devices while staying silky smooth on normal devices
        val minStepNanos = if (lowRam) 33_000_000L else 16_000_000L
        while (true) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val deltaNanos = (frameNanos - prevNanos).coerceIn(0L, 64_000_000L)
                    accumulatedFrameDelta += deltaNanos
                    if (accumulatedFrameDelta >= minStepNanos) {
                        elapsedSeconds += (accumulatedFrameDelta / 1_000_000_000f) * speed.multiplier
                        accumulatedFrameDelta = 0L
                    }
                }
                prevNanos = frameNanos
            }
        }
    }

    val safeAlpha = backdropOpacity.coerceIn(0.45f, 0.95f)
    when (theme) {
        ScreenCoverTheme.FROST_CRYSTAL -> FrostCrystalBackdropCanvas(
            t = elapsedSeconds,
            alpha = safeAlpha,
            modifier = modifier
        )
        ScreenCoverTheme.CYBER_LIGHTNING -> CyberLightningBackdropCanvas(
            t = elapsedSeconds,
            alpha = safeAlpha,
            modifier = modifier
        )
        ScreenCoverTheme.AURORA_BOREALIS -> AuroraBorealisBackdropCanvas(
            t = elapsedSeconds,
            alpha = safeAlpha,
            modifier = modifier
        )
        ScreenCoverTheme.MATRIX_DIGITAL_RAIN -> MatrixDigitalRainBackdropCanvas(
            t = elapsedSeconds,
            alpha = safeAlpha,
            modifier = modifier
        )
        ScreenCoverTheme.GOLDEN_EMBERS -> GoldenEmbersBackdropCanvas(
            t = elapsedSeconds,
            alpha = safeAlpha,
            modifier = modifier
        )
        ScreenCoverTheme.DIGITAL_CLOCK_AMOLED -> Unit
    }
}

// =================================================================================================
// THEME 1: BEKU ES KRISTAL (Frost Crystal — Glass frost creeping from corners, bokeh dew, ice stars)
// =================================================================================================
@Composable
private fun FrostCrystalBackdropCanvas(
    t: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Frosted glacial glass base veil
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A1E33).copy(alpha = (alpha * 0.95f).coerceAtMost(0.95f)),
                    Color(0xFF102A43).copy(alpha = (alpha * 0.80f).coerceAtMost(0.92f)),
                    Color(0xFF0B2239).copy(alpha = (alpha * 0.95f).coerceAtMost(0.95f))
                )
            )
        )

        // 2. Corner icy vignette bloom (breathing frost rim)
        val rimPulse = 0.78f + 0.22f * sin(t * 0.9f)
        val corners = listOf(
            Offset(0f, 0f),
            Offset(w, 0f),
            Offset(0f, h),
            Offset(w, h)
        )
        corners.forEach { corner ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0F7FA).copy(alpha = 0.42f * rimPulse),
                        Color(0xFF7DD3FC).copy(alpha = 0.20f * rimPulse),
                        Color.Transparent
                    ),
                    center = corner,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = corner
            )
        }

        // 3. Procedural creeping frost tendrils from all 4 corners & top/bottom borders
        val growProgress = (t * 0.45f).coerceIn(0.25f, 1.0f)
        val frostGlowColor = Color(0xFFBAE6FD)
        val frostCoreColor = Color(0xFFF0F9FF)

        val seeds = listOf(
            // Top-left & top-right dendrites
            Triple(Offset(0f, h * 0.04f), 0.35f, w * 0.34f),
            Triple(Offset(w * 0.14f, 0f), 1.12f, w * 0.28f),
            Triple(Offset(w, h * 0.05f), 2.75f, w * 0.36f),
            Triple(Offset(w * 0.82f, 0f), 2.02f, w * 0.30f),
            // Bottom-left & bottom-right dendrites
            Triple(Offset(0f, h * 0.93f), -0.42f, w * 0.36f),
            Triple(Offset(w * 0.18f, h), -1.15f, w * 0.32f),
            Triple(Offset(w, h * 0.92f), -2.72f, w * 0.38f),
            Triple(Offset(w * 0.84f, h), -2.04f, w * 0.30f)
        )
        seeds.forEachIndexed { idx, (origin, baseAngle, maxLen) ->
            val sway = sin(t * 0.7f + idx * 1.1f) * 0.04f
            val shimmer = 0.62f + 0.38f * sin(t * 1.4f + idx * 0.9f)
            drawFrostDendrite(
                origin = origin,
                angle = baseAngle + sway,
                length = maxLen * growProgress,
                depth = 3,
                glowColor = frostGlowColor.copy(alpha = 0.36f * shimmer),
                coreColor = frostCoreColor.copy(alpha = 0.78f * shimmer)
            )
        }

        // 4. Shimmering bokeh dew orbs drifting slowly
        for (i in 0 until 18) {
            val seed = i * 37.7f
            val bx = ((sin(seed) * 0.5f + 0.5f) * w + sin(t * 0.35f + i) * 18f)
            val by = (((cos(seed * 1.3f) * 0.5f + 0.5f) * h + t * (8f + (i % 5) * 3f)) % (h + 80f)) - 40f
            val r = (10f + (i % 5) * 9f) * (w / 400f).coerceIn(0.8f, 1.6f)
            val orbAlpha = (0.09f + 0.11f * sin(t * 1.1f + i * 0.7f)).coerceIn(0.04f, 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0F2FE).copy(alpha = orbAlpha * 1.3f),
                        Color(0xFF38BDF8).copy(alpha = orbAlpha * 0.4f),
                        Color.Transparent
                    ),
                    center = Offset(bx, by),
                    radius = r
                ),
                radius = r,
                center = Offset(bx, by)
            )
        }

        // 5. Rotating 6-point crystalline snowflakes drifting downward
        for (i in 0 until 14) {
            val laneX = ((i * 73.1f) % 100f) / 100f * w
            val driftX = laneX + sin(t * 0.8f + i * 1.4f) * (w * 0.04f)
            val fallSpeed = 24f + (i % 4) * 11f
            val driftY = ((i * 97f + t * fallSpeed) % (h + 60f)) - 30f
            val starRadius = (5f + (i % 4) * 3.5f) * (w / 390f).coerceIn(0.85f, 1.5f)
            val rot = t * (0.4f + (i % 3) * 0.25f) * if (i % 2 == 0) 1f else -1f
            val starAlpha = (0.35f + 0.45f * sin(t * 1.8f + i)).coerceIn(0.18f, 0.85f)
            drawSixPointSnowflake(
                center = Offset(driftX, driftY),
                radius = starRadius,
                rotationRad = rot,
                color = Color(0xFFE0F7FA).copy(alpha = starAlpha)
            )
        }

        // 6. Luminous frosted perimeter border frame
        val borderInset = 10f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE0F7FA).copy(alpha = 0.55f * rimPulse),
                    Color(0xFF38BDF8).copy(alpha = 0.18f),
                    Color(0xFFE0F7FA).copy(alpha = 0.55f * rimPulse)
                )
            ),
            topLeft = Offset(borderInset, borderInset),
            size = Size(w - borderInset * 2f, h - borderInset * 2f),
            cornerRadius = CornerRadius(38f, 38f),
            style = Stroke(width = 3.5f)
        )
    }
}

private fun DrawScope.drawFrostDendrite(
    origin: Offset,
    angle: Float,
    length: Float,
    depth: Int,
    glowColor: Color,
    coreColor: Color
) {
    if (depth <= 0 || length < 10f) return
    val end = Offset(
        x = origin.x + cos(angle) * length,
        y = origin.y + sin(angle) * length
    )
    val strokeW = (depth * 1.55f).coerceAtLeast(1.2f)
    drawLine(glowColor, origin, end, strokeWidth = strokeW * 3.0f, cap = StrokeCap.Round)
    drawLine(coreColor, origin, end, strokeWidth = strokeW, cap = StrokeCap.Round)

    val mid = Offset(
        x = origin.x + (end.x - origin.x) * 0.58f,
        y = origin.y + (end.y - origin.y) * 0.58f
    )
    drawFrostDendrite(mid, angle - 0.58f, length * 0.54f, depth - 1, glowColor, coreColor)
    drawFrostDendrite(mid, angle + 0.56f, length * 0.52f, depth - 1, glowColor, coreColor)
    if (depth >= 2) {
        drawFrostDendrite(end, angle + 0.14f, length * 0.45f, depth - 1, glowColor, coreColor)
    }
}

private fun DrawScope.drawSixPointSnowflake(
    center: Offset,
    radius: Float,
    rotationRad: Float,
    color: Color
) {
    for (k in 0 until 3) {
        val a = rotationRad + k * (PI.toFloat() / 3f)
        val dx = cos(a) * radius
        val dy = sin(a) * radius
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(color = color.copy(alpha = color.alpha * 0.9f), radius = radius * 0.22f, center = center)
}

// =================================================================================================
// THEME 2: BADAI PETIR NEON (Cyber Lightning — Procedural branching lightning bolts & plasma sparks)
// =================================================================================================
@Composable
private fun CyberLightningBackdropCanvas(
    t: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Stormy dark indigo/violet backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF07071A).copy(alpha = (alpha * 0.98f).coerceAtMost(0.97f)),
                    Color(0xFF100B2A).copy(alpha = (alpha * 0.88f).coerceAtMost(0.94f)),
                    Color(0xFF060A1D).copy(alpha = (alpha * 0.98f).coerceAtMost(0.97f))
                )
            )
        )

        // 2. Periodic thunder flash ambient glow
        val cycleA = (t * 0.65f) % 2.4f
        val flashA = if (cycleA < 0.35f) (1f - cycleA / 0.35f) else 0f
        val cycleB = ((t + 1.15f) * 0.55f) % 2.9f
        val flashB = if (cycleB < 0.38f) (1f - cycleB / 0.38f) else 0f

        if (flashA > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.30f * flashA),
                        Color(0xFF7C3AED).copy(alpha = 0.14f * flashA),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.28f, h * 0.16f),
                    radius = w * 0.9f
                ),
                radius = w * 0.9f,
                center = Offset(w * 0.28f, h * 0.16f)
            )
        }
        if (flashB > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFC084FC).copy(alpha = 0.28f * flashB),
                        Color(0xFF22D3EE).copy(alpha = 0.12f * flashB),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.78f, h * 0.82f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.78f, h * 0.82f)
            )
        }

        // 3. Continuous top & bottom charged neon arcs + periodic main lightning bolts
        val boltSeedA = (t * 0.65f / 2.4f).toInt()
        val boltSeedB = ((t + 1.15f) * 0.55f / 2.9f).toInt()

        // Subtle live electric rim arc along top & bottom edges
        drawElectricArc(
            start = Offset(w * 0.04f, h * 0.08f),
            end = Offset(w * 0.96f, h * 0.11f),
            segments = 14,
            jitter = w * 0.045f,
            phase = t * 5.2f,
            glowColor = Color(0xFF38BDF8).copy(alpha = 0.28f + 0.35f * flashA),
            coreColor = Color(0xFFE0F2FE).copy(alpha = 0.55f + 0.45f * flashA)
        )
        drawElectricArc(
            start = Offset(w * 0.05f, h * 0.90f),
            end = Offset(w * 0.95f, h * 0.88f),
            segments = 14,
            jitter = w * 0.045f,
            phase = t * 4.6f + 7.3f,
            glowColor = Color(0xFFA855F7).copy(alpha = 0.26f + 0.38f * flashB),
            coreColor = Color(0xFFF3E8FF).copy(alpha = 0.50f + 0.45f * flashB)
        )

        // Dramatic vertical/diagonal lightning strike A
        val strikeAlphaA = (0.22f + 0.78f * flashA)
        val startAX = w * (0.18f + ((boltSeedA * 29) % 64) / 100f)
        val endAX = (startAX + sin(boltSeedA * 1.9f) * w * 0.25f).coerceIn(w * 0.1f, w * 0.9f)
        drawElectricArc(
            start = Offset(startAX, 0f),
            end = Offset(endAX, h * 0.46f),
            segments = 12,
            jitter = w * 0.08f,
            phase = boltSeedA * 13.7f + t * 2.0f,
            glowColor = Color(0xFF38BDF8).copy(alpha = 0.45f * strikeAlphaA),
            coreColor = Color.White.copy(alpha = 0.95f * strikeAlphaA),
            branchOut = true
        )

        // Dramatic bottom-side lightning strike B
        val strikeAlphaB = (0.18f + 0.82f * flashB)
        val startBX = w * (0.20f + ((boltSeedB * 41) % 62) / 100f)
        drawElectricArc(
            start = Offset(startBX, h),
            end = Offset((startBX + cos(boltSeedB * 2.1f) * w * 0.22f).coerceIn(w * 0.1f, w * 0.9f), h * 0.58f),
            segments = 10,
            jitter = w * 0.07f,
            phase = boltSeedB * 19.3f + t * 2.4f,
            glowColor = Color(0xFFC084FC).copy(alpha = 0.42f * strikeAlphaB),
            coreColor = Color(0xFFE0F2FE).copy(alpha = 0.90f * strikeAlphaB),
            branchOut = true
        )

        // 4. Orbiting charged plasma sparks
        for (i in 0 until 24) {
            val angle = t * (0.7f + (i % 4) * 0.22f) + i * 0.83f
            val orbitX = w * 0.5f + cos(angle) * (w * (0.18f + (i % 5) * 0.08f))
            val orbitY = h * (0.12f + ((i * 37) % 76) / 100f) + sin(angle * 1.7f) * 26f
            val sparkAlpha = (0.35f + 0.65f * abs(sin(t * 4.2f + i))).coerceIn(0.15f, 1f)
            val sparkColor = if (i % 2 == 0) Color(0xFF38BDF8) else Color(0xFFC084FC)
            drawCircle(
                color = sparkColor.copy(alpha = sparkAlpha * 0.45f),
                radius = 7f,
                center = Offset(orbitX, orbitY)
            )
            drawCircle(
                color = Color.White.copy(alpha = sparkAlpha),
                radius = 2.4f,
                center = Offset(orbitX, orbitY)
            )
        }
    }
}

private fun DrawScope.drawElectricArc(
    start: Offset,
    end: Offset,
    segments: Int,
    jitter: Float,
    phase: Float,
    glowColor: Color,
    coreColor: Color,
    branchOut: Boolean = false
) {
    val path = Path().apply { moveTo(start.x, start.y) }
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    var branchOrigin: Offset? = null
    for (i in 1 until segments) {
        val frac = i.toFloat() / segments.toFloat()
        val envelope = sin(frac * PI.toFloat())
        val wave = sin(phase + i * 2.7f) * 0.65f + cos(phase * 1.3f - i * 4.1f) * 0.35f
        val px = start.x + dx * frac + nx * wave * jitter * envelope
        val py = start.y + dy * frac + ny * wave * jitter * envelope
        path.lineTo(px, py)
        if (branchOut && i == segments / 2) {
            branchOrigin = Offset(px, py)
        }
    }
    path.lineTo(end.x, end.y)

    drawPath(path, color = glowColor, style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color = coreColor, style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    if (branchOrigin != null) {
        val branchEnd = Offset(
            x = branchOrigin.x + nx * jitter * 2.2f + dx * 0.25f,
            y = branchOrigin.y + ny * jitter * 2.2f + dy * 0.25f
        )
        drawElectricArc(
            start = branchOrigin,
            end = branchEnd,
            segments = 5,
            jitter = jitter * 0.55f,
            phase = phase + 3.9f,
            glowColor = glowColor.copy(alpha = glowColor.alpha * 0.7f),
            coreColor = coreColor.copy(alpha = coreColor.alpha * 0.7f),
            branchOut = false
        )
    }
}

// =================================================================================================
// THEME 3: AURORA BOREALIS (Flowing Northern Lights Silk Curtains + Twinkling Starfield)
// =================================================================================================
@Composable
private fun AuroraBorealisBackdropCanvas(
    t: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Arctic night sky base
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF030B17).copy(alpha = (alpha * 0.98f).coerceAtMost(0.96f)),
                    Color(0xFF061A2B).copy(alpha = (alpha * 0.90f).coerceAtMost(0.94f)),
                    Color(0xFF0A1026).copy(alpha = (alpha * 0.96f).coerceAtMost(0.96f))
                )
            )
        )

        // 2. Twinkling deep-sky stars
        for (i in 0 until 42) {
            val sx = (((i * 61.3f) % 97f) / 97f) * w
            val sy = (((i * 43.7f) % 91f) / 91f) * h
            val twinkle = 0.22f + 0.78f * (0.5f + 0.5f * sin(t * (1.2f + (i % 5) * 0.4f) + i * 2.3f))
            val radius = if (i % 6 == 0) 2.8f else 1.5f
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = twinkle * 0.85f),
                radius = radius,
                center = Offset(sx, sy)
            )
        }

        // 3. Three undulating multi-hue silk aurora curtains across the full screen
        drawAuroraRibbon(
            t = t,
            yBase = h * 0.24f,
            bandHeight = h * 0.28f,
            freq = 1.6f,
            phase = 0f,
            topColor = Color(0xFF34D399).copy(alpha = 0.42f),
            bottomColor = Color(0xFF06B6D4).copy(alpha = 0.04f)
        )
        drawAuroraRibbon(
            t = t * 0.82f,
            yBase = h * 0.48f,
            bandHeight = h * 0.30f,
            freq = 2.1f,
            phase = 2.1f,
            topColor = Color(0xFF818CF8).copy(alpha = 0.36f),
            bottomColor = Color(0xFF34D399).copy(alpha = 0.05f)
        )
        drawAuroraRibbon(
            t = t * 1.12f,
            yBase = h * 0.76f,
            bandHeight = h * 0.26f,
            freq = 1.4f,
            phase = 4.4f,
            topColor = Color(0xFF2DD4BF).copy(alpha = 0.34f),
            bottomColor = Color(0xFFA855F7).copy(alpha = 0.04f)
        )
    }
}

private fun DrawScope.drawAuroraRibbon(
    t: Float,
    yBase: Float,
    bandHeight: Float,
    freq: Float,
    phase: Float,
    topColor: Color,
    bottomColor: Color
) {
    val w = size.width
    val steps = 28
    val path = Path()
    for (i in 0..steps) {
        val frac = i.toFloat() / steps.toFloat()
        val x = frac * w
        val wave = sin(frac * PI.toFloat() * freq + t * 0.9f + phase) * (bandHeight * 0.26f) +
            cos(frac * PI.toFloat() * (freq * 1.7f) - t * 0.65f + phase) * (bandHeight * 0.14f)
        val y = yBase + wave
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    for (i in steps downTo 0) {
        val frac = i.toFloat() / steps.toFloat()
        val x = frac * w
        val wave = sin(frac * PI.toFloat() * freq + t * 0.9f + phase + 0.5f) * (bandHeight * 0.22f)
        val y = yBase + bandHeight + wave
        path.lineTo(x, y)
    }
    path.close()

    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, topColor, bottomColor, Color.Transparent),
            startY = (yBase - bandHeight * 0.3f).coerceAtLeast(0f),
            endY = yBase + bandHeight * 1.25f
        )
    )
}

// =================================================================================================
// THEME 4: HUJAN MATRIX SIBER (Matrix Digital Rain — Vertical falling neon glyph streams & scanline)
// =================================================================================================
@Composable
private fun MatrixDigitalRainBackdropCanvas(
    t: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Deep cyber terminal obsidian base
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF020B06).copy(alpha = (alpha * 0.98f).coerceAtMost(0.97f)),
                    Color(0xFF04140B).copy(alpha = (alpha * 0.92f).coerceAtMost(0.95f)),
                    Color(0xFF020B06).copy(alpha = (alpha * 0.98f).coerceAtMost(0.97f))
                )
            )
        )

        // 2. Cascading digital glyph columns at varied speeds and trail lengths
        val colCount = 22
        val colW = w / colCount
        val cellH = (h / 36f).coerceIn(18f, 34f)

        for (col in 0 until colCount) {
            val speedPx = 110f + ((col * 37) % 130).toFloat()
            val trailCells = 8 + (col % 8)
            val totalSpan = h + trailCells * cellH
            val headY = ((col * 173f + t * speedPx) % totalSpan) - cellH
            val cx = col * colW + colW * 0.5f

            for (step in 0 until trailCells) {
                val y = headY - step * cellH
                if (y < -cellH || y > h + cellH) continue
                val decay = (1f - step.toFloat() / trailCells.toFloat()).coerceIn(0f, 1f)
                val glyphSeed = ((col * 31 + (y / cellH).toInt() * 17 + (t * 6f).toInt()) and 0x7)
                val isHead = step == 0
                val glyphColor = if (isHead) {
                    Color(0xFFDCFCE7).copy(alpha = 0.95f)
                } else {
                    Color(0xFF22C55E).copy(alpha = decay * decay * 0.72f)
                }

                // Draw crisp geometric digital glyph (binary bars, split matrix blocks, cyber dot)
                val bw = colW * 0.42f
                val bh = cellH * 0.56f
                when (glyphSeed % 4) {
                    0 -> {
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(cx - bw * 0.5f, y - bh * 0.5f),
                            size = Size(bw, bh * 0.34f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(cx - bw * 0.5f, y + bh * 0.1f),
                            size = Size(bw * 0.65f, bh * 0.34f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                    1 -> {
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(cx - bw * 0.22f, y - bh * 0.5f),
                            size = Size(bw * 0.44f, bh),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                    2 -> {
                        drawCircle(
                            color = glyphColor,
                            radius = (bw * 0.34f).coerceAtLeast(2.5f),
                            center = Offset(cx, y)
                        )
                    }
                    else -> {
                        drawLine(
                            color = glyphColor,
                            start = Offset(cx - bw * 0.45f, y - bh * 0.35f),
                            end = Offset(cx + bw * 0.45f, y + bh * 0.35f),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = glyphColor,
                            start = Offset(cx + bw * 0.45f, y - bh * 0.35f),
                            end = Offset(cx - bw * 0.45f, y + bh * 0.35f),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // 3. Smooth glowing horizontal cyber scanner beam sweeping vertically
        val scanY = ((t * 95f) % (h + 160f)) - 80f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF4ADE80).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                startY = (scanY - 40f).coerceAtLeast(0f),
                endY = scanY + 40f
            ),
            topLeft = Offset(0f, (scanY - 40f).coerceAtLeast(0f)),
            size = Size(w, 80f)
        )
    }
}

// =================================================================================================
// THEME 5: BARA LAMPION EMAS (Golden Embers — Rising glowing fireflies & warm lantern bokeh)
// =================================================================================================
@Composable
private fun GoldenEmbersBackdropCanvas(
    t: Float,
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Warm obsidian-to-amber dusk gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF100A05).copy(alpha = (alpha * 0.98f).coerceAtMost(0.96f)),
                    Color(0xFF1D1208).copy(alpha = (alpha * 0.90f).coerceAtMost(0.94f)),
                    Color(0xFF2D1607).copy(alpha = (alpha * 0.96f).coerceAtMost(0.96f))
                )
            )
        )

        // 2. Warm breathing lantern hearth glow at bottom horizon
        val hearthPulse = 0.80f + 0.20f * sin(t * 1.15f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF59E0B).copy(alpha = 0.34f * hearthPulse),
                    Color(0xFFEA580C).copy(alpha = 0.14f * hearthPulse),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 1.02f),
                radius = w * 0.95f
            ),
            radius = w * 0.95f,
            center = Offset(w * 0.5f, h * 1.02f)
        )

        // 3. Soft expanding floating lantern bokeh rings rising slowly
        for (i in 0 until 10) {
            val riseSpeed = 16f + (i % 4) * 7f
            val progress = ((i * 0.13f + (t * riseSpeed) / h) % 1f)
            val ly = h * (1.06f - progress * 1.18f)
            val lx = ((i * 53f % 86f) + 7f) / 100f * w + sin(t * 0.55f + i * 1.3f) * (w * 0.06f)
            val radius = (18f + (i % 4) * 14f) * (0.75f + 0.35f * sin(progress * PI.toFloat()))
            val ringAlpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f) * 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE68A).copy(alpha = ringAlpha),
                        Color(0xFFF59E0B).copy(alpha = ringAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(lx, ly),
                    radius = radius
                ),
                radius = radius,
                center = Offset(lx, ly)
            )
            drawCircle(
                color = Color(0xFFFCD34D).copy(alpha = ringAlpha * 0.75f),
                radius = radius * 0.72f,
                center = Offset(lx, ly),
                style = Stroke(width = 1.4f)
            )
        }

        // 4. Rising flickering golden firefly embers weaving upward on thermal drafts
        for (i in 0 until 32) {
            val riseSpeed = 38f + (i % 6) * 15f
            val progress = ((i * 0.071f + (t * riseSpeed) / h) % 1f)
            val ey = h * (1.04f - progress * 1.12f)
            val baseX = ((i * 29.3f) % 96f + 2f) / 100f * w
            val ex = baseX + sin(t * (1.1f + (i % 3) * 0.35f) + i * 1.7f) * (w * 0.055f)
            val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
            val flicker = 0.5f + 0.5f * sin(t * 5.0f + i * 2.9f)
            val emberAlpha = (fade * (0.45f + 0.55f * flicker)).coerceIn(0f, 1f)
            val r = (2.2f + (i % 4) * 1.4f)

            drawCircle(
                color = Color(0xFFF59E0B).copy(alpha = emberAlpha * 0.42f),
                radius = r * 3.1f,
                center = Offset(ex, ey)
            )
            drawCircle(
                color = Color(0xFFFEF3C7).copy(alpha = emberAlpha),
                radius = r,
                center = Offset(ex, ey)
            )
        }
    }
}
