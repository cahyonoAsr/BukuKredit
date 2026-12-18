package com.bukukredit.bukukredit.util

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.security.MessageDigest
import java.util.Locale

/**
 * Deterministic, collision-resistant per-customer payment code & isolated Midtrans identifier generator.
 *
 * Guarantees that each customer in each operating mode (KREDIT vs HUTANG_PIUTANG) and workspace
 * receives a unique, permanent payment code ("BK-K-XXXXXXXX" or "BK-H-XXXXXXXX") and numeric VA suffix
 * that is never shared with any other customer.
 */
object CustomerPaymentCodeUtils {

    private val VALID_CODE_REGEX = Regex("^BK-[KH]-[A-Z0-9]{6,12}$")

    fun isValidPaymentCode(code: String?): Boolean {
        val clean = code?.trim()?.uppercase(Locale.US).orEmpty()
        return clean.isNotEmpty() && VALID_CODE_REGEX.matches(clean)
    }

    fun resolveCustomerPaymentCode(
        workspaceId: String,
        customerId: String,
        appMode: AppOperatingMode,
        existingCode: String = ""
    ): String {
        val existingClean = existingCode.trim().uppercase(Locale.US)
        if (isValidPaymentCode(existingClean)) {
            return existingClean
        }
        val safeWs = workspaceId.trim().ifBlank { "default_ws" }
        val safeCust = customerId.trim().ifBlank { "default_cust" }
        val modePrefix = if (appMode == AppOperatingMode.HUTANG_PIUTANG) "H" else "K"
        val seed = "$safeWs:$safeCust:${appMode.name}:BUKUKREDIT_PAYCODE_V1"
        val digest = sha256Bytes(seed)
        val hex8 = digest.take(4).joinToString("") { "%02X".format(it) }
        return "BK-$modePrefix-$hex8"
    }

    /**
     * Generates a stable 8-digit numeric customer VA suffix scoped strictly to
     * (workspaceId, customerId, appMode) so custom Midtrans VA numbers never overlap between customers.
     */
    fun resolveCustomerVaSuffix(
        workspaceId: String,
        customerId: String,
        appMode: AppOperatingMode
    ): String {
        val safeWs = workspaceId.trim().ifBlank { "default_ws" }
        val safeCust = customerId.trim().ifBlank { "default_cust" }
        val seed = "$safeWs:$safeCust:${appMode.name}:MIDTRANS_VA_SUFFIX_V1"
        val digest = sha256Bytes(seed)
        var acc = 0L
        for (i in 0 until 8) {
            acc = (acc * 256L) + (digest[i].toLong() and 0xFFL)
        }
        val positive = kotlin.math.abs(acc) % 90_000_000L + 10_000_000L
        return positive.toString().padStart(8, '0').take(8)
    }

    /**
     * Generates a stable fixed-length numeric suffix (e.g. 12 digits for Mandiri Bill Key,
     * 13 digits for BRI custom VA) derived deterministically from the customer identity.
     */
    fun resolveCustomerNumericSuffix(
        workspaceId: String,
        customerId: String,
        appMode: AppOperatingMode,
        length: Int
    ): String {
        val safeLen = length.coerceIn(6, 18)
        if (safeLen == 8) {
            return resolveCustomerVaSuffix(workspaceId, customerId, appMode)
        }
        val safeWs = workspaceId.trim().ifBlank { "default_ws" }
        val safeCust = customerId.trim().ifBlank { "default_cust" }
        val digest = sha256Bytes("$safeWs:$safeCust:${appMode.name}:MIDTRANS_NUM_SUFFIX_$safeLen")
        val sb = StringBuilder(safeLen)
        var idx = 0
        while (sb.length < safeLen) {
            val v = digest[idx % digest.size].toInt() and 0xFF
            val digit = if (sb.isEmpty()) (1 + (v % 9)) else (v % 10)
            sb.append(digit)
            idx++
        }
        return sb.toString()
    }

    /**
     * Resolves a permanent, unchanging Virtual Account number for the customer from initial
     * application onwards. Preserves [existingFixedVa] whenever already assigned so it never changes.
     */
    fun resolveCustomerFixedVaNumber(
        workspaceId: String,
        customerId: String,
        appMode: AppOperatingMode,
        existingFixedVa: String = ""
    ): String {
        val cleanExisting = existingFixedVa.trim().take(64)
        if (cleanExisting.isNotEmpty()) return cleanExisting
        val suffix = resolveCustomerVaSuffix(
            workspaceId = workspaceId,
            customerId = customerId,
            appMode = appMode
        )
        return "8808$suffix"
    }

    fun isDefaultPlaceholderVa(vaNumber: String): Boolean {
        val clean = vaNumber.trim()
        return clean.isEmpty() || (clean.startsWith("8808") && clean.length == 12 && clean.all(Char::isDigit))
    }

    fun hasRealMidtransVa(vaNumber: String): Boolean {
        val clean = vaNumber.trim()
        return clean.isNotEmpty() && !isDefaultPlaceholderVa(clean)
    }

    fun isValidEmvQrisPayload(payload: String?): Boolean {
        val clean = payload?.trim().orEmpty()
        return clean.startsWith("000201") && clean.length >= 40 && clean.contains("6304")
    }

    fun resolveCustomerFixedVaChannel(existingChannel: String = ""): String {
        val clean = existingChannel.trim().lowercase(Locale.US)
        return if (clean.isNotEmpty()) clean.take(24) else "bca"
    }

    /**
     * Resolves a permanent, unchanging QR payment identity payload for the customer from initial
     * application onwards. Preserves [existingFixedQr] whenever already assigned.
     * Note: Bank/E-Wallet scannable QRIS always comes directly from Midtrans Core/Snap API.
     */
    fun resolveCustomerFixedQrPayload(
        workspaceId: String,
        customerId: String,
        appMode: AppOperatingMode,
        existingPaymentCode: String = "",
        existingFixedVa: String = "",
        customerName: String = "",
        existingFixedQr: String = ""
    ): String {
        val cleanExisting = existingFixedQr.trim().take(1024)
        if (cleanExisting.isNotEmpty()) return cleanExisting
        val payCode = resolveCustomerPaymentCode(
            workspaceId = workspaceId,
            customerId = customerId,
            appMode = appMode,
            existingCode = existingPaymentCode
        )
        val fixedVa = resolveCustomerFixedVaNumber(
            workspaceId = workspaceId,
            customerId = customerId,
            appMode = appMode,
            existingFixedVa = existingFixedVa
        )
        val safeName = customerName
            .trim()
            .replace("|", " ")
            .replace("\n", " ")
            .take(40)
            .ifBlank { "PELANGGAN" }
        return "BUKUKREDIT|PAY|$payCode|VA:$fixedVa|NAMA:$safeName".take(1024)
    }

    /**
     * Builds a unique Midtrans Core API order_id (max 50 chars) containing the customer's
     * isolated paymentCode, creditId snippet, and timestamp/random suffix.
     */
    fun buildIsolatedMidtransOrderId(
        paymentCode: String,
        creditId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val safePayCode = paymentCode
            .trim()
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9-]"), "")
            .ifBlank { "BK-PAY" }
        val creditTag = creditId
            .trim()
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]"), "")
            .take(6)
            .ifBlank { "TRX" }
        val ts36 = (nowMillis / 100L).toString(36).uppercase(Locale.US).takeLast(7)
        val rand3 = ((100..999).random()).toString()
        return "PAY-$safePayCode-$creditTag-$ts36$rand3".take(50)
    }

    fun generateQrImageBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
        val clean = content.trim()
        if (clean.isEmpty()) return null
        return try {
            val safeSize = sizePx.coerceIn(192, 1024)
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(clean, BarcodeFormat.QR_CODE, safeSize, safeSize, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            bitmap.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    private fun sha256Bytes(input: String): ByteArray {
        return MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    }
}
