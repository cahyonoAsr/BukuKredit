package com.bukukredit.bukukredit.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object CustomerMediaUtils {

    private val maxRamCacheSizeKb: Int =
        ((Runtime.getRuntime().maxMemory() / 1024L) / 10L).toInt().coerceIn(4 * 1024, 14 * 1024)

    private val imageBitmapCache: LruCache<String, ImageBitmap> =
        object : LruCache<String, ImageBitmap>(maxRamCacheSizeKb) {
            override fun sizeOf(key: String, value: ImageBitmap): Int {
                val bytesPerPixel = if (aiForceRgb565) 2L else 4L
                return ((value.width.toLong() * value.height.toLong() * bytesPerPixel) / 1024L).toInt().coerceAtLeast(1)
            }
        }

    @Volatile
    private var turboDiskImageDir: File? = null

    @Volatile
    private var internalPackImageDir: File? = null

    @Volatile
    var turboDiskImageCacheEnabled: Boolean = true

    @Volatile
    var aiMaxDecodeDimensionPx: Int = 560

    @Volatile
    var aiForceRgb565: Boolean = false

    fun configureForDeviceRam(
        @Suppress("UNUSED_PARAMETER") context: Context,
        isLowRamDevice: Boolean,
        totalRamMb: Int
    ) {
        if (isLowRamDevice || totalRamMb <= 2750) {
            aiForceRgb565 = true
            aiMaxDecodeDimensionPx = 360
            runCatching { imageBitmapCache.resize(6 * 1024) }
        } else {
            aiForceRgb565 = false
            aiMaxDecodeDimensionPx = 640
            runCatching { imageBitmapCache.resize(maxRamCacheSizeKb.coerceAtMost(14 * 1024)) }
        }
    }

    fun bindPersistentCacheDirs(context: Context) {
        val app = context.applicationContext
        turboDiskImageDir = File(app.cacheDir, "turbo_image_cache").apply {
            runCatching { mkdirs() }
        }
        internalPackImageDir = File(app.filesDir, "bukukredit_internal_pack/images").apply {
            runCatching { mkdirs() }
        }
    }

    fun ramCacheUsedKb(): Int = imageBitmapCache.size()
    fun ramCacheMaxKb(): Int = maxRamCacheSizeKb
    fun ramCacheItemCount(): Int = imageBitmapCache.snapshot().size

    private fun cacheKeyFor(base64: String): String {
        val len = base64.length
        if (len <= 64) return "$len:$base64"
        val prefix = base64.substring(0, 24)
        val midStart = (len / 2 - 12).coerceAtLeast(0)
        val middle = base64.substring(midStart, (midStart + 24).coerceAtMost(len))
        val suffix = base64.substring(len - 24)
        return "$len:$prefix:$middle:$suffix"
    }

    private fun stableFileNameForKey(key: String): String {
        var h1 = 1125899906842597L
        var h2 = -3750763034362895579L
        for (ch in key) {
            val code = ch.code.toLong()
            h1 = h1 * 31L + code
            h2 = (h2 xor code) * 1099511628211L
        }
        return "img_${java.lang.Long.toUnsignedString(h1, 36)}_${java.lang.Long.toUnsignedString(h2, 36)}.bin"
    }

    fun getCachedImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return imageBitmapCache.get(cacheKeyFor(base64))
    }

    data class ImagePrewarmReport(
        val savedToInternalCount: Int,
        val cachedInDiskCount: Int,
        val warmedInRamCount: Int,
        val totalDiskBytes: Long
    )

    fun prewarmBase64Images(
        context: Context,
        base64List: Collection<String>,
        saveToInternalPack: Boolean,
        maxRamWarmCount: Int = 42
    ): ImagePrewarmReport {
        bindPersistentCacheDirs(context)
        val diskDir = turboDiskImageDir
        val internalDir = internalPackImageDir
        var savedInternal = 0
        var cachedDisk = 0
        var warmedRam = 0
        var totalBytes = 0L
        val seenKeys = HashSet<String>()

        for (raw in base64List) {
            if (raw.isBlank()) continue
            val key = cacheKeyFor(raw)
            if (!seenKeys.add(key)) continue
            val fileName = stableFileNameForKey(key)
            val internalFile = internalDir?.let { File(it, fileName) }
            val diskFile = diskDir?.let { File(it, fileName) }

            val existingFile = when {
                internalFile != null && internalFile.isFile && internalFile.length() > 0L -> internalFile
                diskFile != null && diskFile.isFile && diskFile.length() > 0L -> diskFile
                else -> null
            }

            val bytes: ByteArray? = if (existingFile != null) {
                runCatching { existingFile.readBytes() }.getOrNull()
            } else {
                runCatching { Base64.decode(raw, Base64.DEFAULT) }.getOrNull()
            }

            if (bytes == null || bytes.isEmpty()) continue
            totalBytes += bytes.size.toLong()

            if (saveToInternalPack && internalFile != null) {
                if (!internalFile.exists() || internalFile.length() != bytes.size.toLong()) {
                    runCatching { internalFile.writeBytes(bytes) }
                }
                if (internalFile.isFile && internalFile.length() > 0L) savedInternal++
            }

            if (turboDiskImageCacheEnabled && diskFile != null) {
                if (!diskFile.exists() || diskFile.length() != bytes.size.toLong()) {
                    runCatching { diskFile.writeBytes(bytes) }
                }
                if (diskFile.isFile && diskFile.length() > 0L) cachedDisk++
            }

            if (warmedRam < maxRamWarmCount) {
                if (imageBitmapCache.get(key) != null) {
                    warmedRam++
                } else {
                    val bmp = runCatching {
                        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, b)
                        var sample = 1
                        val maxDim = aiMaxDecodeDimensionPx.coerceIn(240, 1200)
                        if (b.outWidth > 0 && b.outHeight > 0) {
                            val longest = max(b.outWidth, b.outHeight)
                            while (longest / sample > maxDim) {
                                sample *= 2
                            }
                        }
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = sample
                            inMutable = false
                            if (aiForceRgb565) {
                                inPreferredConfig = Bitmap.Config.RGB_565
                            }
                        }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
                    }.getOrNull()
                    if (bmp != null) {
                        imageBitmapCache.put(key, bmp)
                        warmedRam++
                    }
                }
            }
        }
        return ImagePrewarmReport(
            savedToInternalCount = savedInternal,
            cachedInDiskCount = cachedDisk,
            warmedInRamCount = warmedRam,
            totalDiskBytes = totalBytes
        )
    }

    /**
     * Cold-start fast-path: preloads recently saved image files from internal memory & disk cache
     * directly into the RAM LruCache so first screen frames render images with zero Base64 decode lag.
     */
    fun preloadCachedImageFilesToRam(context: Context, maxFiles: Int = 24): Int {
        bindPersistentCacheDirs(context)
        val effectiveMax = if (aiForceRgb565) maxFiles.coerceAtMost(6) else maxFiles.coerceAtMost(16)
        val candidates = ArrayList<File>()
        internalPackImageDir?.listFiles()?.filter { it.isFile && it.length() in 1L..1_500_000L }?.let {
            candidates.addAll(it)
        }
        turboDiskImageDir?.listFiles()?.filter { it.isFile && it.length() in 1L..1_500_000L }?.let {
            candidates.addAll(it)
        }
        if (candidates.isEmpty()) return 0
        val maxDim = aiMaxDecodeDimensionPx.coerceIn(240, 800)
        val useRgb565 = aiForceRgb565
        var warmed = 0
        val seenNames = HashSet<String>()
        candidates
            .sortedByDescending { it.lastModified() }
            .forEach { file ->
                if (warmed >= effectiveMax) return@forEach
                if (!seenNames.add(file.name)) return@forEach
                val bmp = runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                    var sample = 1
                    val longest = max(bounds.outWidth, bounds.outHeight)
                    while (longest / sample > maxDim) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inMutable = false
                        if (useRgb565) {
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                    }
                    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }.getOrNull()
                if (bmp != null) {
                    imageBitmapCache.put("file:${file.name}", bmp)
                    warmed++
                }
            }
        return warmed
    }

    fun clearRamImageCache() {
        imageBitmapCache.evictAll()
    }

    /**
     * Proactively trims the in-memory ImageBitmap LruCache in response to Android OS
     * memory pressure callbacks (`onTrimMemory`) or peak-hour heap optimization,
     * preventing GC stutter and OOM while keeping the hottest active thumbnails in RAM.
     */
    fun trimRamImageCache(level: Int) {
        when {
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE ||
                level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                imageBitmapCache.evictAll()
            }
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                imageBitmapCache.trimToSize((maxRamCacheSizeKb / 4).coerceAtLeast(1024))
            }
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> {
                imageBitmapCache.trimToSize((maxRamCacheSizeKb / 2).coerceAtLeast(2048))
            }
        }
    }

    fun createCameraTempImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, "kyc_camera").apply { mkdirs() }
        // Prune stale temp photos (>24h old) to prevent cache directory bloat
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        runCatching {
            dir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.lastModified() < cutoff) {
                    oldFile.delete()
                }
            }
        }
        val file = File(dir, "kyc_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun encodeUriToCompressedBase64(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int,
        initialQuality: Int,
        maxBase64Chars: Int
    ): String? {
        return try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDimensionPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            val rotatedBitmap = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val currentLongest = max(rotatedBitmap.width, rotatedBitmap.height)
            val scaledBitmap = if (currentLongest > maxDimensionPx) {
                val ratio = maxDimensionPx.toFloat() / currentLongest.toFloat()
                val targetW = (rotatedBitmap.width * ratio).roundToInt().coerceAtLeast(1)
                val targetH = (rotatedBitmap.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rotatedBitmap, targetW, targetH, true).also {
                    if (it !== rotatedBitmap) rotatedBitmap.recycle()
                }
            } else {
                rotatedBitmap
            }

            var quality = initialQuality.coerceIn(35, 92)
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                quality -= 10
            } while (encoded.length > maxBase64Chars && quality >= 30)

            scaledBitmap.recycle()
            if (encoded.length <= maxBase64Chars) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    fun encodeSignatureStrokesToBase64(
        strokes: List<List<Offset>>,
        sourceWidthPx: Float,
        sourceHeightPx: Float
    ): String {
        val targetW = 600
        val targetH = 260
        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val paint = Paint().apply {
            color = Color.parseColor("#111827")
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val scaleX = if (sourceWidthPx > 1f) targetW / sourceWidthPx else 1f
        val scaleY = if (sourceHeightPx > 1f) targetH / sourceHeightPx else 1f

        strokes.forEach { stroke ->
            if (stroke.isEmpty()) return@forEach
            if (stroke.size == 1) {
                val p = stroke.first()
                canvas.drawCircle(p.x * scaleX, p.y * scaleY, 3f, paint)
            } else {
                val path = Path()
                val first = stroke.first()
                path.moveTo(first.x * scaleX, first.y * scaleY)
                for (i in 1 until stroke.size) {
                    val prev = stroke[i - 1]
                    val curr = stroke[i]
                    val midX = ((prev.x + curr.x) * 0.5f) * scaleX
                    val midY = ((prev.y + curr.y) * 0.5f) * scaleY
                    path.quadTo(prev.x * scaleX, prev.y * scaleY, midX, midY)
                }
                val last = stroke.last()
                path.lineTo(last.x * scaleX, last.y * scaleY)
                canvas.drawPath(path, paint)
            }
        }

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun peekCachedImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return imageBitmapCache.get(cacheKeyFor(base64))
    }

    fun decodeBase64ToImageBitmap(base64: String, preferLowMemoryRgb565: Boolean = false): ImageBitmap? {
        if (base64.isBlank() || base64.length > 3_500_000) return null
        val key = cacheKeyFor(base64)
        imageBitmapCache.get(key)?.let { return it }

        val fileName = stableFileNameForKey(key)
        // Check cold-start preloaded file-keyed RAM hit first
        imageBitmapCache.get("file:$fileName")?.let { preloaded ->
            imageBitmapCache.put(key, preloaded)
            return preloaded
        }

        val maxDim = aiMaxDecodeDimensionPx.coerceIn(240, 1200)
        val useRgb565 = preferLowMemoryRgb565 || aiForceRgb565

        fun buildDecodeOptionsForBounds(outW: Int, outH: Int): BitmapFactory.Options {
            var sample = 1
            if (outW > 0 && outH > 0) {
                val longest = max(outW, outH)
                while (longest / sample > maxDim) {
                    sample *= 2
                }
            }
            return BitmapFactory.Options().apply {
                inSampleSize = sample
                inMutable = false
                if (useRgb565) {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
            }
        }

        // Fast-path: decode directly from internal memory or disk cache file (skips Base64 decode!)
        val cachedFile = sequenceOf(
            internalPackImageDir?.let { File(it, fileName) },
            turboDiskImageDir?.let { File(it, fileName) }
        ).firstOrNull { it != null && it.isFile && it.length() > 0L }

        if (cachedFile != null) {
            val fromDisk = try {
                val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(cachedFile.absolutePath, b)
                val opts = buildDecodeOptionsForBounds(b.outWidth, b.outHeight)
                BitmapFactory.decodeFile(cachedFile.absolutePath, opts)?.asImageBitmap()
            } catch (oom: OutOfMemoryError) {
                runCatching { imageBitmapCache.evictAll() }
                null
            } catch (_: Throwable) {
                null
            }
            if (fromDisk != null) {
                imageBitmapCache.put(key, fromDisk)
                return fromDisk
            }
        }

        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            if (turboDiskImageCacheEnabled && bytes.isNotEmpty()) {
                val diskDir = turboDiskImageDir
                if (diskDir != null) {
                    runCatching {
                        val target = File(diskDir, fileName)
                        if (!target.exists() || target.length() != bytes.size.toLong()) {
                            target.writeBytes(bytes)
                        }
                    }
                }
            }
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, b)
            val opts = buildDecodeOptionsForBounds(b.outWidth, b.outHeight)
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            if (decoded != null) {
                imageBitmapCache.put(key, decoded)
            }
            decoded
        } catch (oom: OutOfMemoryError) {
            runCatching { imageBitmapCache.evictAll() }
            null
        } catch (_: Throwable) {
            null
        }
    }

    data class EncodedChatVideo(
        val videoBase64: String,
        val thumbnailBase64: String,
        val fileName: String,
        val durationMs: Long,
        val sizeBytes: Long
    )

    fun createCameraTempVideoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "chat_camera_videos").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        runCatching {
            dir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.lastModified() < cutoff) {
                    oldFile.delete()
                }
            }
        }
        val file = File(dir, "chat_vid_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Reads a short video clip (<= maxRawBytes, safely under Firestore's 1 MiB document cap)
     * into Base64 along with a compressed JPEG preview thumbnail and duration metadata.
     */
    fun encodeVideoUriForChat(
        context: Context,
        uri: Uri,
        maxRawBytes: Int = 480_000
    ): Result<EncodedChatVideo> {
        return try {
            val resolver = context.contentResolver
            var displayName = ""
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx).orEmpty()
                }
            }
            if (displayName.isBlank()) {
                displayName = "video_${System.currentTimeMillis()}.mp4"
            }

            val bytes = resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    if (read == 0) continue
                    total += read
                    if (total > maxRawBytes) {
                        return Result.failure(
                            IllegalArgumentException(
                                "Ukuran video melebihi batas kirim langsung (maks ${maxRawBytes / 1000} KB). Gunakan tombol Rekam Video di chat agar durasi & ukuran otomatis pas."
                            )
                        )
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return Result.failure(IllegalArgumentException("Gagal membaca file video."))

            if (bytes.isEmpty()) {
                return Result.failure(IllegalArgumentException("File video kosong."))
            }

            var durationMs = 0L
            var thumbBase64 = ""
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?.coerceAtLeast(0L) ?: 0L
                val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    val longest = max(frame.width, frame.height)
                    val scaled = if (longest > 420) {
                        val ratio = 420f / longest.toFloat()
                        Bitmap.createScaledBitmap(
                            frame,
                            (frame.width * ratio).roundToInt().coerceAtLeast(1),
                            (frame.height * ratio).roundToInt().coerceAtLeast(1),
                            true
                        ).also { if (it !== frame) frame.recycle() }
                    } else {
                        frame
                    }
                    val thumbOut = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 70, thumbOut)
                    scaled.recycle()
                    val encodedThumb = Base64.encodeToString(thumbOut.toByteArray(), Base64.NO_WRAP)
                    if (encodedThumb.length <= 90_000) {
                        thumbBase64 = encodedThumb
                    }
                }
            } catch (_: Exception) {
                // Thumbnail extraction is best-effort
            } finally {
                runCatching { retriever.release() }
            }

            val videoBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (videoBase64.length > 680_000) {
                return Result.failure(
                    IllegalArgumentException("Ukuran video melebihi kapasitas pesan cloud. Rekam klip singkat (maks ~8 detik).")
                )
            }
            Result.success(
                EncodedChatVideo(
                    videoBase64 = videoBase64,
                    thumbnailBase64 = thumbBase64,
                    fileName = displayName.take(120),
                    durationMs = durationMs,
                    sizeBytes = bytes.size.toLong()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeChatVideoBase64ToCacheFile(
        context: Context,
        messageId: String,
        videoBase64: String
    ): File? {
        if (videoBase64.isBlank()) return null
        return try {
            val dir = File(context.cacheDir, "chat_video_playback").apply { mkdirs() }
            val safeId = messageId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                .ifBlank { "vid_${videoBase64.hashCode()}" }
            val target = File(dir, "$safeId.mp4")
            if (!target.exists() || target.length() == 0L) {
                val bytes = Base64.decode(videoBase64, Base64.DEFAULT)
                target.writeBytes(bytes)
            }
            target
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * High-performance Compose image decoder:
 * - Instant synchronous LruCache hit on frame 0 (zero flash)
 * - Off-main-thread decoding on Dispatchers.Default for uncached Base64 strings (zero frame drops)
 */
@Composable
fun rememberDecodedImageBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    val cached = remember(base64) {
        CustomerMediaUtils.getCachedImageBitmap(base64)
    }
    var decoded by remember(base64) { mutableStateOf(cached) }
    LaunchedEffect(base64) {
        if (decoded == null) {
            decoded = withContext(Dispatchers.Default) {
                CustomerMediaUtils.decodeBase64ToImageBitmap(base64)
            }
        }
    }
    return decoded
}
