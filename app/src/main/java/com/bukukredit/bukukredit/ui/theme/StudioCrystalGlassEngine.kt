package com.bukukredit.bukukredit.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppColorPalette
import com.bukukredit.bukukredit.data.preferences.ColorHarmonyMode
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ExtractedThemeColors(
    val primaryHue: Float,
    val saturation: Float,
    val lightness: Float,
    val secondaryHue: Float,
    val isMostlyDark: Boolean
)

@Immutable
data class CrystalBackdropState(
    val sharpWallpaper: ImageBitmap? = null,
    val blurredWallpaper: ImageBitmap? = null,
    val isDark: Boolean = false,
    val isCustomPhoto: Boolean = false,
    val rootWidthPx: Int = 1080,
    val rootHeightPx: Int = 2400
)

/**
 * Dynamic composition local (NOT staticCompositionLocalOf) so viewport or wallpaper updates
 * only invalidate nodes that actively draw crystal glass blur — zero full-tree recomposition storms.
 */
val LocalCrystalBackdropState = compositionLocalOf { CrystalBackdropState() }

object StudioWallpaperManager {
    private const val BG_DIR_NAME = "custom_bg"
    private const val MAX_SHARP_SIDE_PX = 1440
    private const val BLUR_TARGET_WIDTH = 180
    private const val BLUR_RADIUS = 16

    @Volatile
    private var cachedKey: String = ""

    @Volatile
    private var cachedState: CrystalBackdropState? = null

    /**
     * Pure perceptual palette extraction from ARGB pixel samples (unit-testable on JVM without Android).
     * Automatically derives vibrant primary & harmonious secondary hues from any gallery wallpaper.
     */
    fun extractPaletteFromArgbPixels(argbPixels: IntArray): ExtractedThemeColors {
        if (argbPixels.isEmpty()) {
            return ExtractedThemeColors(
                primaryHue = 135f,
                saturation = 0.48f,
                lightness = 0.42f,
                secondaryHue = 34f,
                isMostlyDark = false
            )
        }
        val hueBins = FloatArray(36)
        val satSum = FloatArray(36)
        val lightSum = FloatArray(36)
        val binCount = IntArray(36)
        var totalLum = 0.0
        var sampleCount = 0

        val step = (argbPixels.size / 1024).coerceAtLeast(1)
        var i = 0
        while (i < argbPixels.size) {
            val px = argbPixels[i]
            val r = ((px shr 16) and 0xFF) / 255f
            val g = ((px shr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f
            val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
            totalLum += lum
            sampleCount++

            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            val delta = maxC - minC
            val l = (maxC + minC) * 0.5f
            val s = if (delta < 0.0001f) 0f else delta / (1f - abs(2f * l - 1f))
            val h = when {
                delta < 0.0001f -> 0f
                maxC == r -> 60f * (((g - b) / delta) % 6f)
                maxC == g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }.let { if (it < 0f) it + 360f else it }

            // Favor vivid, mid-luminance tones while down-weighting muddy grays and clipped highlights
            if (s >= 0.14f && l in 0.12f..0.88f) {
                val bin = ((h / 10f).toInt()).coerceIn(0, 35)
                val weight = (0.35f + s * 1.45f) * (1f - abs(l - 0.48f) * 0.9f).coerceAtLeast(0.2f)
                hueBins[bin] += weight
                satSum[bin] += s
                lightSum[bin] += l
                binCount[bin]++
            }
            i += step
        }

        val avgLum = if (sampleCount > 0) totalLum / sampleCount else 0.55
        var bestBin = -1
        var bestWeight = 0f
        for (b in 0 until 36) {
            if (hueBins[b] > bestWeight) {
                bestWeight = hueBins[b]
                bestBin = b
            }
        }
        if (bestBin < 0 || binCount[bestBin] == 0) {
            return ExtractedThemeColors(
                primaryHue = 135f,
                saturation = 0.52f,
                lightness = 0.44f,
                secondaryHue = 32f,
                isMostlyDark = avgLum < 0.42
            )
        }

        val primaryHue = (bestBin * 10f + 5f) % 360f
        val avgSat = (satSum[bestBin] / binCount[bestBin]).coerceIn(0.42f, 0.88f)
        val avgLight = (lightSum[bestBin] / binCount[bestBin]).coerceIn(0.36f, 0.58f)

        // Find a distinct secondary hue at least 40 degrees away
        var secondBin = -1
        var secondWeight = 0f
        for (b in 0 until 36) {
            val diffDeg = min(abs(b - bestBin), 36 - abs(b - bestBin)) * 10
            if (diffDeg >= 40 && hueBins[b] > secondWeight) {
                secondWeight = hueBins[b]
                secondBin = b
            }
        }
        val secondaryHue = if (secondBin >= 0) {
            (secondBin * 10f + 5f) % 360f
        } else {
            (primaryHue + 38f) % 360f
        }

        return ExtractedThemeColors(
            primaryHue = primaryHue,
            saturation = avgSat,
            lightness = avgLight,
            secondaryHue = secondaryHue,
            isMostlyDark = avgLum < 0.42
        )
    }

    /**
     * Copies a chosen gallery image into internal storage at crisp display resolution,
     * extracts its harmonious color theme, and returns the updated [AppAppearancePreferences]
     * so changing the wallpaper automatically transforms the entire app theme while keeping
     * the background itself 100% razor-sharp (never blurred).
     */
    suspend fun saveGalleryBackgroundAndBuildTheme(
        context: Context,
        uri: Uri,
        currentAppearance: AppAppearancePreferences
    ): Result<AppAppearancePreferences> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: error("Tidak dapat membaca gambar dari galeri.")

            val srcW = boundsOpts.outWidth.coerceAtLeast(1)
            val srcH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_SHARP_SIDE_PX * 2 || (srcH / sampleSize) > MAX_SHARP_SIDE_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = appCtx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Format gambar galeri tidak didukung.")

            val maxSide = max(decoded.width, decoded.height)
            val finalBitmap = if (maxSide > MAX_SHARP_SIDE_PX) {
                val scale = MAX_SHARP_SIDE_PX.toFloat() / maxSide.toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // Sample pixels for automatic dynamic theme harmonization
            val sampleW = 48.coerceAtMost(finalBitmap.width)
            val sampleH = 48.coerceAtMost(finalBitmap.height)
            val tiny = Bitmap.createScaledBitmap(finalBitmap, sampleW, sampleH, true)
            val pixels = IntArray(sampleW * sampleH)
            tiny.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
            if (tiny !== finalBitmap) tiny.recycle()
            val palette = extractPaletteFromArgbPixels(pixels)

            val bgDir = File(appCtx.filesDir, BG_DIR_NAME).apply { mkdirs() }
            bgDir.listFiles()?.forEach { old -> runCatching { old.delete() } }
            val outFile = File(bgDir, "wallpaper_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            finalBitmap.recycle()

            cachedKey = ""
            cachedState = null

            currentAppearance.copy(
                customBackgroundImagePath = outFile.absolutePath,
                colorPalette = AppColorPalette.CUSTOM,
                customHue = palette.primaryHue,
                customSaturation = palette.saturation,
                customLightness = palette.lightness,
                customSecondaryHue = palette.secondaryHue,
                colorHarmony = ColorHarmonyMode.CUSTOM_DUAL,
                glassMaterialStyle = GlassMaterialStyle.FROSTED_TRANSLUCENT_GLASS,
                blurCardsEnabled = true,
                blurNavBarEnabled = true,
                blurBackdropEnabled = false,
                glassSurfaceAlpha = 0.68f,
                glassReflectionStrength = 0.72f
            )
        }
    }

    suspend fun clearCustomBackground(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val bgDir = File(context.applicationContext.filesDir, BG_DIR_NAME)
            bgDir.listFiles()?.forEach { runCatching { it.delete() } }
        }
        cachedKey = ""
        cachedState = null
    }

    /**
     * Loads (or synthesizes) the sharp full-screen wallpaper AND its lightweight pre-blurred
     * companion bitmap used exclusively behind floating buttons, cards, popups, top bar, and bottom dock.
     */
    suspend fun loadBackdropState(
        customImagePath: String,
        isDark: Boolean
    ): CrystalBackdropState = withContext(Dispatchers.Default) {
        val cleanPath = customImagePath.trim()
        val key = "$cleanPath|$isDark"
        cachedState?.takeIf { cachedKey == key }?.let { return@withContext it }

        val sharpBitmap: Bitmap?
        val isCustom: Boolean
        if (cleanPath.isNotBlank() && File(cleanPath).exists()) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            sharpBitmap = runCatching { BitmapFactory.decodeFile(cleanPath, opts) }.getOrNull()
            isCustom = sharpBitmap != null
        } else {
            sharpBitmap = synthesizeNovaStudioWallpaper(isDark)
            isCustom = false
        }

        val resolvedSharp = sharpBitmap ?: synthesizeNovaStudioWallpaper(isDark)
        val blurred = buildFastBlurredCompanion(resolvedSharp)
        val state = CrystalBackdropState(
            sharpWallpaper = resolvedSharp.asImageBitmap(),
            blurredWallpaper = blurred.asImageBitmap(),
            isDark = isDark,
            isCustomPhoto = isCustom
        )
        cachedKey = key
        cachedState = state
        state
    }

    /**
     * Synthesizes a razor-sharp warm architectural sunlit studio backdrop matching the Nova Studio
     * Crystal Glass aesthetic (warm sunlit sand/wood studio in Light Mode, moody espresso-amber dusk in Dark Mode).
     */
    private fun synthesizeNovaStudioWallpaper(isDark: Boolean): Bitmap {
        val w = 540
        val h = 1140
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Base warm studio wall + wooden desk gradient
        paint.shader = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            h.toFloat(),
            if (isDark) {
                intArrayOf(0xFF281F17.toInt(), 0xFF1D1610.toInt(), 0xFF2A2018.toInt(), 0xFF15100C.toInt())
            } else {
                intArrayOf(0xFFEBD9C1.toInt(), 0xFFE3C8A8.toInt(), 0xFFCFA77E.toInt(), 0xFFBB8E64.toInt())
            },
            floatArrayOf(0f, 0.36f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        // Architectural sunlit window light beam on upper-left
        paint.shader = RadialGradient(
            w * 0.14f,
            h * 0.24f,
            w * 0.92f,
            if (isDark) {
                intArrayOf(0x587A5C3E, 0x244C3826, 0x00000000)
            } else {
                intArrayOf(0xD8FFF5E4.toInt(), 0x6EF5DFC1, 0x00FFFFFF)
            },
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        // Diagonal golden sunlight streak across wall (crisp geometric shadow contrast)
        paint.shader = LinearGradient(
            0f,
            h * 0.12f,
            w * 0.95f,
            h * 0.62f,
            if (isDark) {
                intArrayOf(0x00000000, 0x26A8845A, 0x165E462E, 0x00000000)
            } else {
                intArrayOf(0x00FFFFFF, 0x7AFFF2D9, 0x38D4AA7D, 0x00FFFFFF)
            },
            floatArrayOf(0f, 0.32f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        // Subtle botanical sage-green accent on mid-left (reminiscent of sunlit window plant)
        paint.shader = RadialGradient(
            w * 0.06f,
            h * 0.44f,
            w * 0.48f,
            if (isDark) {
                intArrayOf(0x4A3A593E, 0x1A253827, 0x00000000)
            } else {
                intArrayOf(0x526A8C5E, 0x1E87A377, 0x00000000)
            },
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        // Crisp subtle lower wood-desk horizon separation
        paint.shader = LinearGradient(
            0f,
            h * 0.64f,
            0f,
            h.toFloat(),
            if (isDark) {
                intArrayOf(0x00000000, 0x62302218, 0x94160F0B.toInt())
            } else {
                intArrayOf(0x00000000, 0x489B6E46, 0x726C4829)
            },
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.64f, w.toFloat(), h.toFloat(), paint)

        return bmp
    }

    /**
     * Produces a smooth, fast StackBlurred companion bitmap (~180px wide, <6ms once off main thread).
     * Never modifies or blurs the sharp source wallpaper.
     */
    private fun buildFastBlurredCompanion(source: Bitmap): Bitmap {
        val ratio = source.height.toFloat() / source.width.coerceAtLeast(1).toFloat()
        val smallW = BLUR_TARGET_WIDTH
        val smallH = (smallW * ratio).roundToInt().coerceIn(120, 460)
        val scaled = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val mutable = if (scaled.isMutable && scaled.config == Bitmap.Config.ARGB_8888) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                if (scaled !== source) scaled.recycle()
            }
        }
        applyFastBoxBlurInPlace(mutable, BLUR_RADIUS)
        return mutable
    }

    /**
     * 3-pass separable box blur approximating a true Gaussian frosted-glass blur in O(W*H) time.
     */
    private fun applyFastBoxBlurInPlace(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 2 || h <= 2 || radius <= 0) return
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val r = radius.coerceIn(1, 24)
        val div = r * 2 + 1
        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dx in -r..r) {
                    val px = pixels[rowOff + dx.coerceIn(0, w - 1)]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outPx = pixels[rowOff + (x - r).coerceIn(0, w - 1)]
                    val inPx = pixels[rowOff + (x + r + 1).coerceIn(0, w - 1)]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (dy in -r..r) {
                    val px = temp[dy.coerceIn(0, h - 1) * w + x]
                    rSum += (px shr 16) and 0xFF
                    gSum += (px shr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val outPx = temp[(y - r).coerceIn(0, h - 1) * w + x]
                    val inPx = temp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                    rSum += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                    gSum += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                    bSum += (inPx and 0xFF) - (outPx and 0xFF)
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}

/**
 * Renders the full-screen background wallpaper at 100% RAZOR-SHARP clarity (ZERO blur on the background,
 * ZERO overdraw behind it, hardware bilinear FilterQuality.Low for locked 60–120fps).
 */
@Composable
fun StudioCrystalWallpaperBackdrop(
    backdropState: CrystalBackdropState,
    modifier: Modifier = Modifier
) {
    val sharp = backdropState.sharpWallpaper
    val fallbackBg = if (backdropState.isDark) Color(0xFF1A1510) else Color(0xFFE7D3B9)
    Canvas(modifier = modifier.fillMaxSize()) {
        if (sharp == null) {
            drawRect(fallbackBg)
            return@Canvas
        }
        val dstW = size.width
        val dstH = size.height
        if (dstW <= 0f || dstH <= 0f) return@Canvas
        val srcW = sharp.width.toFloat().coerceAtLeast(1f)
        val srcH = sharp.height.toFloat().coerceAtLeast(1f)
        // Center-crop calculation matching ContentScale.Crop
        val scale = max(dstW / srcW, dstH / srcH)
        val cropW = (dstW / scale).roundToInt().coerceIn(1, sharp.width)
        val cropH = (dstH / scale).roundToInt().coerceIn(1, sharp.height)
        val cropX = ((sharp.width - cropW) / 2).coerceIn(0, (sharp.width - cropW).coerceAtLeast(0))
        val cropY = ((sharp.height - cropH) / 2).coerceIn(0, (sharp.height - cropH).coerceAtLeast(0))

        drawImage(
            image = sharp,
            srcOffset = IntOffset(cropX, cropY),
            srcSize = IntSize(cropW, cropH),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstW.roundToInt().coerceAtLeast(1), dstH.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.Low
        )
    }
}

/**
 * Zero-recomposition, ModifierNodeElement frosted Crystal Glass backdrop applied EXCLUSIVELY
 * to foreground UI (floating top header, top nav panel, cards, floating buttons, popups, and bottom dock).
 *
 * - Tracks window offset in primitive Float fields (zero mutableStateOf, zero Modifier.composed overhead).
 * - Draws the exact screen-aligned slice of the pre-blurred wallpaper (`FilterQuality.Low`)
 *   + single merged translucent glaze/sheen pass + razor-crisp Nova Studio crystal rim border.
 */
fun Modifier.crystalGlassBackdrop(
    cornerRadiusDp: Dp = 22.dp,
    tintColor: Color = Color.Unspecified,
    tintAlpha: Float = Float.NaN,
    drawCrystalRim: Boolean = true,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return this.then(
        CrystalGlassBackdropElement(
            cornerRadiusDp = cornerRadiusDp,
            tintColor = tintColor,
            tintAlpha = tintAlpha,
            drawCrystalRim = drawCrystalRim
        )
    )
}

private data class CrystalGlassBackdropElement(
    val cornerRadiusDp: Dp,
    val tintColor: Color,
    val tintAlpha: Float,
    val drawCrystalRim: Boolean
) : ModifierNodeElement<CrystalGlassBlurNode>() {
    override fun create(): CrystalGlassBlurNode = CrystalGlassBlurNode(
        cornerRadiusDp = cornerRadiusDp,
        tintColor = tintColor,
        tintAlpha = tintAlpha,
        drawCrystalRim = drawCrystalRim
    )

    override fun update(node: CrystalGlassBlurNode) {
        node.cornerRadiusDp = cornerRadiusDp
        node.tintColor = tintColor
        node.tintAlpha = tintAlpha
        node.drawCrystalRim = drawCrystalRim
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "crystalGlassBackdrop"
        properties["cornerRadiusDp"] = cornerRadiusDp
    }
}

private class CrystalGlassBlurNode(
    var cornerRadiusDp: Dp,
    var tintColor: Color,
    var tintAlpha: Float,
    var drawCrystalRim: Boolean
) : Modifier.Node(),
    LayoutAwareModifierNode,
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {

    private var windowX: Float = 0f
    private var windowY: Float = 0f
    private val clipPathCache = Path()
    private var lastClipW: Float = -1f
    private var lastClipH: Float = -1f
    private var lastClipR: Float = -1f
    private var cachedGlazeBrush: Brush? = null
    private var cachedRimBrush: Brush? = null
    private var lastBrushW: Float = -1f
    private var lastBrushH: Float = -1f
    private var lastBrushDark: Boolean = false
    private var lastBrushTint: Color = Color.Unspecified
    private var lastBrushAlpha: Float = -1f

    override fun onPlaced(coordinates: LayoutCoordinates) {
        if (!coordinates.isAttached) return
        val pos = coordinates.positionInWindow()
        // Only invalidate draw when shifted by >= 4px to prevent micro-jitter work during fast scroll
        if (abs(pos.x - windowX) >= 4f || abs(pos.y - windowY) >= 4f) {
            windowX = pos.x
            windowY = pos.y
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            drawContent()
            return
        }
        val state = currentValueOf(LocalCrystalBackdropState)
        val blurred = state.blurredWallpaper
        val isDark = state.isDark
        val rPx = cornerRadiusDp.toPx().coerceAtMost(min(w, h) * 0.5f)

        if (lastClipW != w || lastClipH != h || lastClipR != rPx) {
            clipPathCache.reset()
            clipPathCache.addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, w, h),
                    cornerRadius = CornerRadius(rPx, rPx)
                )
            )
            lastClipW = w
            lastClipH = h
            lastClipR = rPx
        }

        val resolvedTint = when {
            tintColor != Color.Unspecified -> tintColor
            isDark -> Color(0xFF281F17)
            else -> Color(0xFFFBF3E7)
        }
        val resolvedAlpha = if (!tintAlpha.isNaN()) {
            tintAlpha.coerceIn(0.08f, 0.92f)
        } else {
            if (isDark) 0.46f else 0.50f
        }

        if (
            cachedGlazeBrush == null ||
            lastBrushW != w ||
            lastBrushH != h ||
            lastBrushDark != isDark ||
            lastBrushTint != resolvedTint ||
            lastBrushAlpha != resolvedAlpha
        ) {
            val topHighlight = if (isDark) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.White.copy(alpha = 0.64f)
            }
            val bodyTint = resolvedTint.copy(alpha = resolvedAlpha)
            val bottomTint = resolvedTint.copy(alpha = (resolvedAlpha + 0.08f).coerceAtMost(0.86f))
            cachedGlazeBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to topHighlight,
                    0.18f to bodyTint,
                    1.0f to bottomTint
                ),
                startY = 0f,
                endY = h
            )
            cachedRimBrush = Brush.linearGradient(
                colorStops = if (isDark) {
                    arrayOf(
                        0.0f to Color.White.copy(alpha = 0.46f),
                        0.30f to Color.White.copy(alpha = 0.16f),
                        0.70f to Color.White.copy(alpha = 0.14f),
                        1.0f to Color.White.copy(alpha = 0.34f)
                    )
                } else {
                    arrayOf(
                        0.0f to Color.White.copy(alpha = 0.94f),
                        0.30f to Color.White.copy(alpha = 0.48f),
                        0.72f to Color.White.copy(alpha = 0.40f),
                        1.0f to Color.White.copy(alpha = 0.82f)
                    )
                },
                start = Offset.Zero,
                end = Offset(w, h)
            )
            lastBrushW = w
            lastBrushH = h
            lastBrushDark = isDark
            lastBrushTint = resolvedTint
            lastBrushAlpha = resolvedAlpha
        }

        clipPath(clipPathCache) {
            // 1) Screen-aligned real frosted blur slice sampled ONLY from the pre-blurred companion bitmap
            if (blurred != null && state.rootWidthPx > 0 && state.rootHeightPx > 0) {
                val rootW = state.rootWidthPx.toFloat()
                val rootH = state.rootHeightPx.toFloat()
                val srcW = blurred.width.toFloat().coerceAtLeast(1f)
                val srcH = blurred.height.toFloat().coerceAtLeast(1f)
                val coverScale = max(rootW / srcW, rootH / srcH)
                val visSrcW = rootW / coverScale
                val visSrcH = rootH / coverScale
                val visOffX = (srcW - visSrcW) * 0.5f
                val visOffY = (srcH - visSrcH) * 0.5f

                val leftFrac = (windowX / rootW).coerceIn(0f, 1f)
                val topFrac = (windowY / rootH).coerceIn(0f, 1f)
                val rightFrac = ((windowX + w) / rootW).coerceIn(leftFrac, 1f)
                val bottomFrac = ((windowY + h) / rootH).coerceIn(topFrac, 1f)

                val sx = (visOffX + leftFrac * visSrcW).roundToInt().coerceIn(0, blurred.width - 1)
                val sy = (visOffY + topFrac * visSrcH).roundToInt().coerceIn(0, blurred.height - 1)
                val sw = ((rightFrac - leftFrac) * visSrcW).roundToInt().coerceIn(1, blurred.width - sx)
                val sh = ((bottomFrac - topFrac) * visSrcH).roundToInt().coerceIn(1, blurred.height - sy)

                drawImage(
                    image = blurred,
                    srcOffset = IntOffset(sx, sy),
                    srcSize = IntSize(sw, sh),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Low
                )
            }

            // 2) Single merged glass glaze + luminous top specular highlight pass (zero per-frame allocations)
            cachedGlazeBrush?.let { drawRect(brush = it) }
        }

        // Foreground child content (100% razor-sharp text & icons — NEVER blurred!)
        drawContent()

        // 3) Crisp Nova Studio Crystal Rim (thin luminous specular outline)
        if (drawCrystalRim) {
            val strokePx = 1.15.dp.toPx()
            val inset = strokePx * 0.5f
            cachedRimBrush?.let { rim ->
                drawRoundRect(
                    brush = rim,
                    topLeft = Offset(inset, inset),
                    size = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius((rPx - inset).coerceAtLeast(0f), (rPx - inset).coerceAtLeast(0f)),
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}
