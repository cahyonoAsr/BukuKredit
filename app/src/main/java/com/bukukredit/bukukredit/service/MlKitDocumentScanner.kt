package com.bukukredit.bukukredit.service

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.bukukredit.bukukredit.util.InputSanitizer
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class MlKitScanResult(
    val fullText: String,
    val detectedNik: String? = null,
    val detectedName: String? = null,
    val detectedAddress: String? = null,
    val detectedPhone: String? = null,
    val detectedAmountRupiah: Long? = null,
    val lineCount: Int = 0,
    val elapsedMs: Long = 0L
)

/**
 * Lightweight 100% On-Device Google ML Kit Text Recognition engine.
 * Extracts Indonesian KTP details (NIK 16 digit, Nama, Alamat), phone numbers,
 * and receipt nominal totals directly on-device with zero cloud latency and full offline support.
 */
object MlKitDocumentScanner {
    private val NIK_REGEX = Regex("\\b\\d{16}\\b")
    private val PHONE_REGEX = Regex("(?:\\+62|62|0)8[1-9][0-9]{7,11}")
    private val RUPIAH_REGEX = Regex("(?:Rp\\.?\\s*)?(\\d{1,3}(?:[.,]\\d{3})+)")

    suspend fun scanFromUri(context: Context, uri: Uri): Result<MlKitScanResult> = withContext(Dispatchers.Default) {
        val startMs = System.currentTimeMillis()
        runCatching {
            val image = InputImage.fromFilePath(context.applicationContext, uri)
            val rawText = recognizeTextOnDevice(image)
            parseStructuredText(rawText, System.currentTimeMillis() - startMs)
        }
    }

    suspend fun scanFromBitmap(bitmap: Bitmap): Result<MlKitScanResult> = withContext(Dispatchers.Default) {
        val startMs = System.currentTimeMillis()
        runCatching {
            val image = InputImage.fromBitmap(bitmap, 0)
            val rawText = recognizeTextOnDevice(image)
            parseStructuredText(rawText, System.currentTimeMillis() - startMs)
        }
    }

    private suspend fun recognizeTextOnDevice(image: InputImage): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (cont.isActive) cont.resume(visionText.text.orEmpty())
                    }
                    .addOnFailureListener { err ->
                        if (cont.isActive) cont.resumeWithException(err)
                    }
                cont.invokeOnCancellation {
                    runCatching { recognizer.close() }
                }
            }
        } finally {
            runCatching { recognizer.close() }
        }
    }

    internal fun parseStructuredText(rawText: String, elapsedMs: Long): MlKitScanResult {
        val sanitized = InputSanitizer.sanitizeText(rawText, maxLength = 4000, allowNewlines = true)
        val lines = sanitized.lines().map { it.trim() }.filter { it.isNotEmpty() }

        val detectedNik = extractIndonesianNik16(sanitized, lines)

        var detectedName: String? = null
        var detectedAddress: String? = null

        lines.forEachIndexed { idx, line ->
            val upper = line.uppercase()
            if (detectedName == null && upper.contains("NAMA")) {
                val afterColon = line.substringAfter(":", "").trim()
                val candidate = if (afterColon.length >= 2) {
                    afterColon
                } else {
                    lines.getOrNull(idx + 1).orEmpty().trim()
                }
                if (candidate.length >= 2 && !candidate.uppercase().contains("TEMPAT")) {
                    detectedName = InputSanitizer.sanitizeText(candidate, maxLength = 80)
                }
            }
            if (detectedAddress == null && upper.contains("ALAMAT")) {
                val afterColon = line.substringAfter(":", "").trim()
                val candidate = if (afterColon.length >= 3) {
                    afterColon
                } else {
                    lines.getOrNull(idx + 1).orEmpty().trim()
                }
                if (candidate.length >= 3) {
                    detectedAddress = InputSanitizer.sanitizeText(candidate, maxLength = 160)
                }
            }
        }

        val detectedPhone = PHONE_REGEX.find(sanitized.replace(" ", "").replace("-", ""))?.value
            ?.let { InputSanitizer.sanitizePhone(it) }

        val detectedAmount = RUPIAH_REGEX.findAll(sanitized)
            .mapNotNull { match ->
                match.groupValues.getOrNull(1)
                    ?.replace(".", "")
                    ?.replace(",", "")
                    ?.toLongOrNull()
            }
            .filter { it in 1_000L..10_000_000_000L }
            .maxOrNull()

        return MlKitScanResult(
            fullText = sanitized,
            detectedNik = detectedNik,
            detectedName = detectedName,
            detectedAddress = detectedAddress,
            detectedPhone = detectedPhone,
            detectedAmountRupiah = detectedAmount,
            lineCount = lines.size,
            elapsedMs = elapsedMs
        )
    }

    /**
     * Robust Indonesian e-KTP 16-digit NIK extractor:
     * 1. Prioritizes lines anchored by "NIK" (or the immediately following line).
     * 2. Handles OCR digit confusions (O/D/Q->0, I/l/|->1, Z->2, S->5, B->8) and spaces/hyphens inside the 16 digits.
     * 3. Falls back to scanning digit-dense lines across the entire KTP for an exact 16-digit sequence.
     */
    private fun extractIndonesianNik16(sanitized: String, lines: List<String>): String? {
        // Pass 1: Line anchored with "NIK" label or the line right below it
        lines.forEachIndexed { idx, line ->
            val upper = line.uppercase()
            if (upper.contains("NIK")) {
                val afterNik = line.substringAfter("NIK", "").substringAfter(":", line.substringAfter("NIK", ""))
                findExact16DigitsInCandidate(afterNik)?.let { return it }
                lines.getOrNull(idx + 1)?.let { nextLine ->
                    findExact16DigitsInCandidate(nextLine)?.let { return it }
                }
            }
        }
        // Pass 2: Any individual line whose normalized digit core yields a 16-digit NIK
        for (line in lines) {
            findExact16DigitsInCandidate(line)?.let { return it }
        }
        // Pass 3: Whole-document fallback after OCR digit normalization
        val normalizedAll = normalizeOcrDigits(sanitized)
        return NIK_REGEX.find(normalizedAll)?.value
    }

    private fun findExact16DigitsInCandidate(raw: String): String? {
        if (raw.isBlank()) return null
        val normalized = normalizeOcrDigits(raw)
        // Direct 16-digit match
        NIK_REGEX.find(normalized)?.value?.let { return it }
        // Collapse spaces, dashes, dots, and colons inside digit clusters (e.g. "3275 0412 0890 0001")
        val collapsed = normalized.replace(Regex("[\\s\\-.:]+"), "")
        val exactMatch = Regex("(?<!\\d)\\d{16}(?!\\d)").find(collapsed)?.value
        if (exactMatch != null) return exactMatch
        // Extract contiguous 16 digits if line is predominantly digits (>= 14 digits)
        val digitsOnly = normalized.filter(Char::isDigit)
        if (digitsOnly.length == 16) return digitsOnly
        return null
    }

    private fun normalizeOcrDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when (ch) {
                    'O', 'o', 'D', 'Q' -> '0'
                    'I', 'i', 'l', '|', '!' -> '1'
                    'Z', 'z' -> '2'
                    'S', 's' -> '5'
                    'B' -> '8'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
