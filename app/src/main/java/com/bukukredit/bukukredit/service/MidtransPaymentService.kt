package com.bukukredit.bukukredit.service

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.MidtransChannel
import com.bukukredit.bukukredit.data.model.MidtransTransaction
import com.bukukredit.bukukredit.data.model.MidtransTransactionStatus
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.util.CustomerPaymentCodeUtils
import com.bukukredit.bukukredit.util.MidtransFeeCalculator
import com.bukukredit.bukukredit.util.MidtransGrossUpBreakdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class MidtransChargeRequest(
    val workspaceId: String,
    val ownerAccountId: String,
    val appMode: AppOperatingMode,
    val regionCode: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerPaymentCode: String,
    val creditId: String,
    val productName: String,
    val paymentMethod: PaymentMethod,
    val channel: MidtransChannel,
    val grossAmount: Long,
    val netAmount: Long = 0L,
    val notes: String,
    val createdByUid: String,
    val createdByAccountId: String,
    val createdByName: String
)

data class MidtransStatusCheckResult(
    val orderId: String,
    val transactionId: String,
    val status: MidtransTransactionStatus,
    val fraudStatus: String,
    val grossAmount: Long,
    val statusMessage: String,
    val vaNumber: String,
    val billerCode: String,
    val billKey: String,
    val qrString: String,
    val qrUrl: String,
    val expiryMillis: Long,
    val actualChannel: MidtransChannel? = null
) {
    fun hasPaymentInstructions(): Boolean =
        vaNumber.isNotBlank() ||
            (billerCode.isNotBlank() && billKey.isNotBlank()) ||
            qrString.isNotBlank() ||
            qrUrl.isNotBlank()
}

private data class MidtransHttpResponse(
    val httpCode: Int,
    val bodyText: String,
    val json: JSONObject
)

/**
 * Real Midtrans Core API v2 + Snap API client for BukuKredit.
 *
 * Credentials are read strictly from BuildConfig.MIDTRANS_SERVER_KEY and BuildConfig.MIDTRANS_CLIENT_KEY
 * configured via AI Studio Secrets (.env / .env.example). Environment (Production vs Sandbox) is
 * auto-detected from the server key prefix ("Mid-" / "VT-" = Production, "SB-" = Sandbox).
 *
 * All VA, Transfer, and QRIS charges execute real Midtrans API calls (zero fabricated/mock VA or QR).
 * When a requested VA bank (e.g. BCA) is not yet activated in the merchant's Midtrans Dashboard,
 * the client automatically falls back to other active Indonesian VA banks (Permata, BRI, BNI, Mandiri, BCA)
 * and records the exact bank returned by Midtrans so customers can immediately transfer from m-Banking.
 */
object MidtransPaymentService {

    private const val SANDBOX_BASE_URL = "https://api.sandbox.midtrans.com"
    private const val PRODUCTION_BASE_URL = "https://api.midtrans.com"
    private const val SANDBOX_SNAP_URL = "https://app.sandbox.midtrans.com"
    private const val PRODUCTION_SNAP_URL = "https://app.midtrans.com"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_QR_IMAGE_BYTES = 2 * 1024 * 1024
    private const val MAX_API_RESPONSE_BYTES = 2 * 1024 * 1024
    private const val MAX_QR_REDIRECTS = 3

    const val FINISH_REDIRECT_URL = "https://bukukredit.app/midtrans/finish"
    const val UNFINISH_REDIRECT_URL = "https://bukukredit.app/midtrans/unfinish"
    const val ERROR_REDIRECT_URL = "https://bukukredit.app/midtrans/error"
    const val FINISH_APP_URI = "bukukredit://payment/finish"
    const val UNFINISH_APP_URI = "bukukredit://payment/unfinish"
    const val ERROR_APP_URI = "bukukredit://payment/error"

    private fun cleanSecret(raw: String): String =
        raw.trim().removeSurrounding("\"").removeSurrounding("'").trim()

    fun serverKey(): String = cleanSecret(BuildConfig.MIDTRANS_SERVER_KEY)

    fun clientKey(): String = cleanSecret(BuildConfig.MIDTRANS_CLIENT_KEY)

    fun isClientKeyAccidentallyInServerKey(): Boolean {
        val sk = serverKey()
        return sk.contains("-client-", ignoreCase = true)
    }

    fun isProduction(): Boolean {
        val sk = serverKey()
        return when {
            sk.startsWith("SB-", ignoreCase = true) -> false
            sk.startsWith("Mid-", ignoreCase = true) || sk.startsWith("VT-", ignoreCase = true) -> true
            else -> BuildConfig.MIDTRANS_IS_PRODUCTION
        }
    }

    fun environmentLabel(): String =
        if (!isConfigured()) {
            "Belum Dikonfigurasi"
        } else if (isProduction()) {
            "Production (Transaksi Nyata)"
        } else {
            "Sandbox (Mode Uji Coba)"
        }

    fun maskedServerKeyHint(): String {
        val sk = serverKey()
        if (!isConfigured()) return "Belum diatur"
        val prefixLen = minOf(10, sk.length)
        return "${sk.take(prefixLen)}***"
    }

    fun isConfigured(): Boolean {
        val sk = serverKey()
        return sk.isNotBlank() &&
            !sk.startsWith("YOUR_", ignoreCase = true) &&
            !sk.equals("null", ignoreCase = true) &&
            !isClientKeyAccidentallyInServerKey()
    }

    fun configurationWarningMessage(): String? {
        val sk = serverKey()
        return when {
            isClientKeyAccidentallyInServerKey() ->
                "MIDTRANS_SERVER_KEY berisi Client Key, bukan Server Key. Masukkan Server Key (Mid-server-... untuk transaksi nyata atau SB-Mid-server-... untuk Sandbox) di panel Secrets AI Studio."
            sk.isBlank() || sk.startsWith("YOUR_", ignoreCase = true) || sk.equals("null", ignoreCase = true) ->
                "MIDTRANS_SERVER_KEY belum diatur di panel Secrets AI Studio. Masukkan Server Key Production (Mid-server-...) untuk transaksi nyata VA, Transfer, dan QRIS."
            else -> null
        }
    }

    private fun baseUrl(): String = if (isProduction()) PRODUCTION_BASE_URL else SANDBOX_BASE_URL

    private fun snapBaseUrl(): String = if (isProduction()) PRODUCTION_SNAP_URL else SANDBOX_SNAP_URL

    private fun basicAuthHeader(): String {
        val raw = "${serverKey()}:"
        val encoded = Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "Basic $encoded"
    }

    fun isSnapCheckoutUrl(url: String?): Boolean {
        val clean = url?.trim().orEmpty()
        if (clean.isEmpty()) return false
        return clean.contains("/snap/", ignoreCase = true) ||
            clean.contains("vtweb", ignoreCase = true) ||
            clean.contains("app.midtrans.com", ignoreCase = true) ||
            clean.contains("app.sandbox.midtrans.com", ignoreCase = true)
    }

    /**
     * Validates that a checkout/redirect URL uses HTTPS on a trusted Midtrans host
     * before loading in WebView or launching an external browser Intent.
     */
    fun validateTrustedCheckoutUrl(rawUrl: String?): String? {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val parsed = runCatching { URL(clean) }.getOrNull() ?: return null
        if (!parsed.protocol.equals("https", ignoreCase = true)) return null
        val host = parsed.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (!isTrustedMidtransHost(host)) return null
        return parsed.toString()
    }

    fun isTrustedMidtransHost(host: String): Boolean {
        val h = host.trim().lowercase(Locale.ROOT)
        return h == "api.midtrans.com" ||
            h == "api.sandbox.midtrans.com" ||
            h == "app.midtrans.com" ||
            h == "app.sandbox.midtrans.com" ||
            h.endsWith(".midtrans.com") ||
            h.endsWith(".veritrans.co.id")
    }

    fun bankCodeLabel(channel: MidtransChannel): String = when (channel) {
        MidtransChannel.BCA -> "BCA Virtual Account (m-BCA / myBCA / KlikBCA)"
        MidtransChannel.BNI -> "BNI VA • Kode Bank 009 (BNI Mobile & Bank Lain)"
        MidtransChannel.BRI -> "BRI VA / BRIVA • Kode Bank 002 (BRImo & Bank Lain)"
        MidtransChannel.PERMATA -> "Permata VA • Kode Bank 013 (Bisa dari SEMUA m-Banking)"
        MidtransChannel.MANDIRI -> "Mandiri Bill • Kode Perusahaan 70012 (Livin' by Mandiri)"
        MidtransChannel.QRIS -> "QRIS Resmi Midtrans (Semua m-Banking & E-Wallet)"
    }

    fun mBankingTransferSteps(channel: MidtransChannel): String = when (channel) {
        MidtransChannel.BCA ->
            "Cara bayar di m-BCA / myBCA:\n1. Pilih m-Transfer -> BCA Virtual Account.\n2. Tempel Nomor VA di atas.\n3. Pastikan nama & nominal sesuai, lalu masukkan PIN."
        MidtransChannel.BNI ->
            "Cara bayar dari m-Banking:\n• BNI Mobile / wondr: Transfer -> Virtual Account Billing -> Tempel No. VA.\n• Dari BCA/BRI/Mandiri/Bank Lain: Transfer Antar Bank -> Bank BNI (009) -> Tempel No. VA -> masukkan nominal persis."
        MidtransChannel.BRI ->
            "Cara bayar dari m-Banking:\n• BRImo: Menu BRIVA -> Tambah Transaksi Baru -> Tempel No. BRIVA.\n• Dari BCA/BNI/Mandiri/Bank Lain: Transfer Antar Bank -> Bank BRI (002) -> Tempel No. BRIVA -> masukkan nominal persis."
        MidtransChannel.PERMATA ->
            "Bisa ditransfer dari SEMUA m-Banking (BCA Mobile, BRImo, Livin', BNI Mobile, SeaBank, dll):\n1. Pilih Transfer Antar Bank (Online / ATM Bersama).\n2. Pilih Bank Permata (Kode 013) -> Tempel Nomor VA.\n3. Masukkan nominal persis, lalu konfirmasi bayar."
        MidtransChannel.MANDIRI ->
            "Cara bayar di Livin' by Mandiri:\n1. Pilih menu Bayar -> Multipayment.\n2. Cari Midtrans / masukkan Kode Perusahaan (70012).\n3. Masukkan Kode Bayar (Bill Key) di atas -> Lanjut Bayar."
        MidtransChannel.QRIS ->
            "Buka menu Scan / QRIS di m-Banking (BCA, BRImo, Livin', BNI, SeaBank) atau E-Wallet (GoPay, OVO, DANA, ShopeePay) lalu pindai kode QR di atas."
    }

    private fun validatePublicHttpsUrl(rawUrl: String): URL? {
        val parsed = runCatching { URL(rawUrl.trim()) }.getOrNull() ?: return null
        if (!parsed.protocol.equals("https", ignoreCase = true)) return null
        val host = parsed.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (host.isBlank() ||
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal")
        ) {
            return null
        }
        val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull().orEmpty()
        if (addresses.isEmpty()) return null
        for (addr in addresses) {
            if (addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                return null
            }
        }
        return parsed
    }

    private fun readStreamBounded(stream: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        BufferedInputStream(stream).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                if (read == 0) continue
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
        }
        return out.toByteArray()
    }

    /**
     * Verifies live connectivity & Server Key authentication directly against Midtrans API.
     * HTTP 404 ("Transaction doesn't exist") confirms valid Server Key + live Midtrans API reachability.
     */
    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        configurationWarningMessage()?.let { warn ->
            return@withContext Result.failure(IllegalStateException(warn))
        }
        try {
            val envLabel = environmentLabel()
            val resp = executeHttp(
                method = "GET",
                url = "${baseUrl()}/v2/BUKUKREDIT-PING-CHECK/status",
                jsonBody = null
            )
            val statusCode = resp.json.optString("status_code", "")
            when {
                resp.httpCode == 401 || statusCode == "401" -> {
                    Result.failure(
                        IllegalStateException(
                            "Otentikasi Midtrans ($envLabel) ditolak (401). Pastikan MIDTRANS_SERVER_KEY di panel Secrets AI Studio benar dan sesuai akun Midtrans Anda."
                        )
                    )
                }
                resp.httpCode == 404 || statusCode == "404" || resp.httpCode in 200..299 -> {
                    Result.success("Terhubung ke Midtrans $envLabel — Kunci Server valid & siap transaksi nyata.")
                }
                else -> {
                    val errMsg = extractMidtransErrorMessage(resp)
                        ?: "Respons Midtrans HTTP ${resp.httpCode}"
                    Result.failure(IllegalStateException("Midtrans $envLabel: $errMsg"))
                }
            }
        } catch (e: Throwable) {
            Result.failure(
                IllegalStateException("Gagal menghubungi server Midtrans: ${e.localizedMessage ?: "Periksa koneksi internet"}")
            )
        }
    }

    suspend fun fetchQrImageBitmap(qrUrl: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val cleanUrl = qrUrl.trim()
        if (cleanUrl.isEmpty() || isSnapCheckoutUrl(cleanUrl)) return@withContext null

        fun tryDownload(includeAuth: Boolean): ImageBitmap? {
            return try {
                var currentUrl = cleanUrl
                for (hop in 0..MAX_QR_REDIRECTS) {
                    val parsed = validatePublicHttpsUrl(currentUrl) ?: return null
                    val host = parsed.host.orEmpty()
                    val conn = (parsed.openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        requestMethod = "GET"
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        if (includeAuth && isTrustedMidtransHost(host) && isConfigured()) {
                            setRequestProperty("Authorization", basicAuthHeader())
                        }
                        setRequestProperty("Accept", "image/png,image/jpeg,image/*")
                    }
                    try {
                        val code = conn.responseCode
                        if (code in setOf(301, 302, 303, 307, 308)) {
                            val location = conn.getHeaderField("Location")?.trim().orEmpty()
                            if (location.isBlank() || hop == MAX_QR_REDIRECTS) return null
                            currentUrl = URL(parsed, location).toString()
                            continue
                        }
                        if (code in 200..299) {
                            val bytes = readStreamBounded(conn.inputStream, MAX_QR_IMAGE_BYTES) ?: return null
                            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }
                        return null
                    } finally {
                        conn.disconnect()
                    }
                }
                null
            } catch (_: Throwable) {
                null
            }
        }

        // Try tokenized public Midtrans QR PNG URL first without Basic Auth, then with Basic Auth
        tryDownload(includeAuth = false) ?: tryDownload(includeAuth = true)
    }

    suspend fun createCharge(request: MidtransChargeRequest): Result<MidtransTransaction> =
        withContext(Dispatchers.IO) {
            configurationWarningMessage()?.let { warn ->
                return@withContext Result.failure(IllegalStateException(warn))
            }
            val desiredNet = if (request.netAmount > 0L) request.netAmount else request.grossAmount
            if (desiredNet < 1000L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Nominal pembayaran Midtrans minimal Rp 1.000")
                )
            }

            try {
                val now = System.currentTimeMillis()
                val isolatedPayCode = CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
                    workspaceId = request.workspaceId,
                    customerId = request.customerId,
                    appMode = request.appMode,
                    existingCode = request.customerPaymentCode
                )
                val vaSuffix8 = CustomerPaymentCodeUtils.resolveCustomerVaSuffix(
                    workspaceId = request.workspaceId,
                    customerId = request.customerId,
                    appMode = request.appMode
                )
                val vaSuffix12 = CustomerPaymentCodeUtils.resolveCustomerNumericSuffix(
                    workspaceId = request.workspaceId,
                    customerId = request.customerId,
                    appMode = request.appMode,
                    length = 12
                )
                val vaSuffix13 = CustomerPaymentCodeUtils.resolveCustomerNumericSuffix(
                    workspaceId = request.workspaceId,
                    customerId = request.customerId,
                    appMode = request.appMode,
                    length = 13
                )
                val baseOrderId = CustomerPaymentCodeUtils.buildIsolatedMidtransOrderId(
                    paymentCode = isolatedPayCode,
                    creditId = request.creditId,
                    nowMillis = now
                )

                var finalOrderId = baseOrderId
                var effectiveChannel = request.channel
                var usedBreakdown = MidtransFeeCalculator.calculate(
                    netAmount = desiredNet,
                    paymentMethod = request.paymentMethod,
                    channel = request.channel
                )
                var parsed: MidtransStatusCheckResult? = null
                var lastErrorMsg = ""
                var authRejected = false
                var attemptIndex = 0

                fun nextOrderId(tag: String): String {
                    attemptIndex++
                    return if (attemptIndex == 1) baseOrderId
                    else "${baseOrderId.take(46)}$tag$attemptIndex"
                }

                fun tryCoreAttempt(
                    channelToUse: MidtransChannel,
                    tag: String,
                    includeCustomVa: Boolean,
                    includeCustomExpiry: Boolean,
                    qrisAcquirer: String?
                ): Boolean {
                    if (parsed != null || authRejected) return parsed != null
                    val attemptOrderId = nextOrderId(tag)
                    val attemptBreakdown = MidtransFeeCalculator.calculate(
                        netAmount = desiredNet,
                        paymentMethod = request.paymentMethod,
                        channel = channelToUse,
                        isGopayFallback = (qrisAcquirer == "__GOPAY__")
                    )
                    val body = buildCoreChargeBody(
                        orderId = attemptOrderId,
                        isolatedPayCode = isolatedPayCode,
                        vaSuffix8 = vaSuffix8,
                        vaSuffix12 = vaSuffix12,
                        vaSuffix13 = vaSuffix13,
                        request = request,
                        breakdown = attemptBreakdown,
                        channelToUse = channelToUse,
                        includeCustomVa = includeCustomVa,
                        includeCustomExpiry = includeCustomExpiry,
                        qrisAcquirer = qrisAcquirer
                    )
                    val resp = executeHttp("POST", "${baseUrl()}/v2/charge", body.toString())
                    val err = extractMidtransErrorMessage(resp)
                    if (err == null) {
                        val p = parseResponseFields(resp.json)
                        if (p.hasPaymentInstructions()) {
                            finalOrderId = p.orderId.ifBlank { attemptOrderId }
                            effectiveChannel = p.actualChannel ?: channelToUse
                            usedBreakdown = attemptBreakdown
                            parsed = p
                            return true
                        } else {
                            lastErrorMsg = "Midtrans Core API belum mengembalikan nomor VA / QR."
                        }
                    } else {
                        lastErrorMsg = err
                        if (isAuthError(resp.httpCode, err)) {
                            authRejected = true
                        }
                    }
                    return false
                }

                if (request.channel == MidtransChannel.QRIS) {
                    // Attempt 1: Core API QRIS with acquirer "gopay" (30-min QRIS-compliant expiry)
                    tryCoreAttempt(
                        channelToUse = MidtransChannel.QRIS,
                        tag = "Q",
                        includeCustomVa = false,
                        includeCustomExpiry = true,
                        qrisAcquirer = "gopay"
                    )
                    // Attempt 2: Core API QRIS with acquirer "airpay shopee"
                    if (parsed == null && !authRejected) {
                        tryCoreAttempt(
                            channelToUse = MidtransChannel.QRIS,
                            tag = "Q",
                            includeCustomVa = false,
                            includeCustomExpiry = true,
                            qrisAcquirer = "airpay shopee"
                        )
                    }
                    // Attempt 3: Core API QRIS using Midtrans merchant default acquirer & default expiry
                    if (parsed == null && !authRejected) {
                        tryCoreAttempt(
                            channelToUse = MidtransChannel.QRIS,
                            tag = "Q",
                            includeCustomVa = false,
                            includeCustomExpiry = false,
                            qrisAcquirer = null
                        )
                    }
                    // Attempt 4: Core API GoPay QRIS (returns official scannable QR PNG / qr_string on accounts with GoPay QRIS active)
                    if (parsed == null && !authRejected) {
                        tryCoreAttempt(
                            channelToUse = MidtransChannel.QRIS,
                            tag = "G",
                            includeCustomVa = false,
                            includeCustomExpiry = false,
                            qrisAcquirer = "__GOPAY__"
                        )
                    }
                } else {
                    // Attempt 1: Requested VA bank WITH deterministic per-customer VA suffix
                    tryCoreAttempt(
                        channelToUse = request.channel,
                        tag = "V",
                        includeCustomVa = true,
                        includeCustomExpiry = true,
                        qrisAcquirer = null
                    )
                    // Attempt 2: Requested VA bank letting Midtrans auto-assign VA & default expiry
                    if (parsed == null && !authRejected) {
                        tryCoreAttempt(
                            channelToUse = request.channel,
                            tag = "V",
                            includeCustomVa = false,
                            includeCustomExpiry = false,
                            qrisAcquirer = null
                        )
                    }
                    // Attempt 3: Automatically try other real Indonesian VA banks (Permata -> BRI -> BNI -> Mandiri -> BCA)
                    // whenever the requested bank fails on Core API so the customer immediately receives a real
                    // m-Banking Virtual Account number directly inside the popup without leaving the app!
                    if (parsed == null && !authRejected) {
                        val fallbackBanks = listOf(
                            MidtransChannel.PERMATA,
                            MidtransChannel.BRI,
                            MidtransChannel.BNI,
                            MidtransChannel.MANDIRI,
                            MidtransChannel.BCA
                        ).filter { it != request.channel }
                        for (altBank in fallbackBanks) {
                            if (parsed != null || authRejected) break
                            val ok = tryCoreAttempt(
                                channelToUse = altBank,
                                tag = "F",
                                includeCustomVa = false,
                                includeCustomExpiry = false,
                                qrisAcquirer = null
                            )
                            if (ok) break
                        }
                    }
                }

                // Final fallback: Real Midtrans Snap API (/snap/v1/transactions)
                // Always works when merchant account uses Snap Checkout instead of Core API direct charge
                if (parsed == null && !authRejected) {
                    val snapBreakdown = MidtransFeeCalculator.calculate(
                        netAmount = desiredNet,
                        paymentMethod = request.paymentMethod,
                        channel = request.channel
                    )
                    val (snap1, snap1Err) = tryCreateSnapTransaction(
                        orderId = nextOrderId("S"),
                        isolatedPayCode = isolatedPayCode,
                        request = request,
                        breakdown = snapBreakdown,
                        restrictChannel = true
                    )
                    if (snap1 != null && snap1.first.hasPaymentInstructions()) {
                        finalOrderId = snap1.second
                        effectiveChannel = request.channel
                        usedBreakdown = snapBreakdown
                        parsed = snap1.first
                    } else {
                        if (!snap1Err.isNullOrBlank()) lastErrorMsg = snap1Err
                        val (snap2, snap2Err) = tryCreateSnapTransaction(
                            orderId = nextOrderId("S"),
                            isolatedPayCode = isolatedPayCode,
                            request = request,
                            breakdown = snapBreakdown,
                            restrictChannel = false
                        )
                        if (snap2 != null && snap2.first.hasPaymentInstructions()) {
                            finalOrderId = snap2.second
                            effectiveChannel = request.channel
                            usedBreakdown = snapBreakdown
                            parsed = snap2.first
                        } else if (!snap2Err.isNullOrBlank()) {
                            lastErrorMsg = snap2Err
                        }
                    }
                }

                val validParsed = parsed ?: return@withContext Result.failure(
                    IllegalStateException(
                        buildString {
                            append("Gagal membuat tagihan ${request.channel.label} di Midtrans (${environmentLabel()}): ")
                            append(lastErrorMsg.ifBlank { "Kanal pembayaran belum aktif di Dashboard Midtrans." })
                            append(" Periksa aktivasi kanal VA/QRIS di Dashboard Midtrans Anda.")
                        }
                    )
                )

                val defaultExpiryMs = if (effectiveChannel == MidtransChannel.QRIS && !isSnapCheckoutUrl(validParsed.qrUrl)) {
                    now + 30L * 60L * 1000L
                } else {
                    now + 24L * 60L * 60L * 1000L
                }
                val expiryMs = if (validParsed.expiryMillis > 0L) {
                    validParsed.expiryMillis
                } else {
                    defaultExpiryMs
                }

                val fallbackNote = if (effectiveChannel != request.channel) {
                    val autoTag = "[Auto ${effectiveChannel.label} karena ${request.channel.label} belum aktif]"
                    if (request.notes.isBlank()) autoTag else "${request.notes.trim()} $autoTag"
                } else {
                    request.notes
                }
                val encodedNotes = MidtransFeeCalculator.appendGrossUpMetadata(
                    userNotes = fallbackNote,
                    netAmount = usedBreakdown.netAmount,
                    feeAmount = usedBreakdown.totalFeeAmount
                )

                val tx = MidtransTransaction(
                    id = finalOrderId,
                    userId = request.workspaceId,
                    ownerAccountId = request.ownerAccountId,
                    appMode = request.appMode.name,
                    regionCode = request.regionCode,
                    customerId = request.customerId,
                    customerName = request.customerName,
                    customerPaymentCode = isolatedPayCode,
                    creditId = request.creditId,
                    productName = request.productName,
                    orderId = finalOrderId,
                    midtransTransactionId = validParsed.transactionId,
                    paymentMethod = request.paymentMethod.name,
                    channel = effectiveChannel.code,
                    grossAmount = usedBreakdown.grossAmount,
                    status = validParsed.status.name,
                    vaNumber = validParsed.vaNumber,
                    billerCode = validParsed.billerCode,
                    billKey = validParsed.billKey,
                    qrString = validParsed.qrString,
                    qrUrl = validParsed.qrUrl,
                    expiryMillis = expiryMs,
                    settledAtMillis = if (validParsed.status.isPaid()) now else 0L,
                    settledPaymentId = "",
                    settledRecorded = false,
                    notes = encodedNotes,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    createdByUid = request.createdByUid,
                    createdByAccountId = request.createdByAccountId,
                    createdByName = request.createdByName
                )
                Result.success(tx)
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }

    private fun buildCoreChargeBody(
        orderId: String,
        isolatedPayCode: String,
        vaSuffix8: String,
        vaSuffix12: String,
        vaSuffix13: String,
        request: MidtransChargeRequest,
        breakdown: MidtransGrossUpBreakdown,
        channelToUse: MidtransChannel,
        includeCustomVa: Boolean,
        includeCustomExpiry: Boolean,
        qrisAcquirer: String?
    ): JSONObject {
        val safeFirstName = request.customerName
            .trim()
            .replace(Regex("[^A-Za-z0-9 .'-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Pelanggan" }
            .take(50)
        val safePermataName = request.customerName
            .trim()
            .replace(Regex("[^A-Za-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Pelanggan" }
            .take(20)
        val syntheticEmail = "${isolatedPayCode.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}@bukukredit.app"

        return JSONObject().apply {
            put("transaction_details", JSONObject().apply {
                put("order_id", orderId)
                put("gross_amount", breakdown.grossAmount)
            })
            put("customer_details", JSONObject().apply {
                put("first_name", safeFirstName)
                put("last_name", isolatedPayCode.take(20))
                put("email", syntheticEmail)
                val phoneClean = request.customerPhone.filter { it.isDigit() || it == '+' }.take(20)
                if (phoneClean.isNotBlank()) {
                    put("phone", phoneClean)
                }
            })
            put("item_details", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", request.creditId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(50).ifBlank { isolatedPayCode })
                    put("price", breakdown.netAmount)
                    put("quantity", 1)
                    val modeTag = if (request.appMode == AppOperatingMode.HUTANG_PIUTANG) "Hutang" else "Kredit"
                    val cleanProduct = request.productName
                        .trim()
                        .replace(Regex("[^A-Za-z0-9 ._-]"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .ifBlank { "Cicilan" }
                    val itemTitle = "$modeTag $cleanProduct $isolatedPayCode"
                    put("name", itemTitle.take(50))
                })
                if (breakdown.totalFeeAmount > 0L) {
                    put(JSONObject().apply {
                        put("id", "MIDTRANS-ADMIN-FEE")
                        put("price", breakdown.totalFeeAmount)
                        put("quantity", 1)
                        put("name", "Biaya Layanan Midtrans")
                    })
                }
            })
            if (includeCustomExpiry) {
                put("custom_expiry", JSONObject().apply {
                    if (channelToUse == MidtransChannel.QRIS) {
                        put("expiry_duration", 30)
                        put("unit", "minute")
                    } else {
                        put("expiry_duration", 24)
                        put("unit", "hour")
                    }
                })
            }
            put("custom_field1", request.customerId.take(255))
            put("custom_field2", isolatedPayCode.take(255))
            put("custom_field3", request.creditId.take(255))

            when (channelToUse) {
                MidtransChannel.QRIS -> {
                    if (qrisAcquirer == "__GOPAY__") {
                        put("payment_type", "gopay")
                    } else {
                        put("payment_type", "qris")
                        if (!qrisAcquirer.isNullOrBlank()) {
                            put("qris", JSONObject().apply {
                                put("acquirer", qrisAcquirer)
                            })
                        }
                    }
                }
                MidtransChannel.MANDIRI -> {
                    put("payment_type", "echannel")
                    put("echannel", JSONObject().apply {
                        // Midtrans Mandiri eChannel enforces max 10 chars for bill_info1 and max 30 chars for bill_info2
                        put("bill_info1", "Bayar:")
                        put("bill_info2", "$isolatedPayCode $safeFirstName".take(30))
                        if (includeCustomVa) {
                            put("bill_key", vaSuffix12)
                        }
                    })
                }
                MidtransChannel.PERMATA -> {
                    put("payment_type", "bank_transfer")
                    put("bank_transfer", JSONObject().apply {
                        put("bank", "permata")
                        if (includeCustomVa) {
                            put("permata", JSONObject().apply {
                                put("recipient_name", safePermataName)
                            })
                        }
                    })
                }
                MidtransChannel.BCA, MidtransChannel.BNI -> {
                    put("payment_type", "bank_transfer")
                    put("bank_transfer", JSONObject().apply {
                        put("bank", channelToUse.code)
                        if (includeCustomVa) {
                            put("va_number", vaSuffix8)
                        }
                    })
                }
                MidtransChannel.BRI -> {
                    put("payment_type", "bank_transfer")
                    put("bank_transfer", JSONObject().apply {
                        put("bank", "bri")
                        if (includeCustomVa) {
                            // Midtrans BRI VA requires 13-18 digits when custom va_number is specified
                            put("va_number", vaSuffix13)
                        }
                    })
                }
            }
        }
    }

    private fun tryCreateSnapTransaction(
        orderId: String,
        isolatedPayCode: String,
        request: MidtransChargeRequest,
        breakdown: MidtransGrossUpBreakdown,
        restrictChannel: Boolean
    ): Pair<Pair<MidtransStatusCheckResult, String>?, String?> {
        val syntheticEmail = "${isolatedPayCode.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")}@bukukredit.app"
        val snapBody = JSONObject().apply {
            put("transaction_details", JSONObject().apply {
                put("order_id", orderId)
                put("gross_amount", breakdown.grossAmount)
            })
            put("customer_details", JSONObject().apply {
                put("first_name", request.customerName.trim().ifBlank { "Pelanggan" }.take(50))
                put("last_name", isolatedPayCode.take(20))
                put("email", syntheticEmail)
                val phoneClean = request.customerPhone.filter { it.isDigit() || it == '+' }.take(20)
                if (phoneClean.isNotBlank()) {
                    put("phone", phoneClean)
                }
            })
            put("item_details", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", request.creditId.take(50).ifBlank { isolatedPayCode })
                    put("price", breakdown.netAmount)
                    put("quantity", 1)
                    val modeTag = if (request.appMode == AppOperatingMode.HUTANG_PIUTANG) "Hutang" else "Kredit"
                    val itemTitle = "$modeTag ${request.productName.trim().ifBlank { "Cicilan" }} ($isolatedPayCode)"
                    put("name", itemTitle.take(50))
                })
                if (breakdown.totalFeeAmount > 0L) {
                    put(JSONObject().apply {
                        put("id", "MIDTRANS-ADMIN-FEE")
                        put("price", breakdown.totalFeeAmount)
                        put("quantity", 1)
                        put("name", "Biaya Layanan Midtrans")
                    })
                }
            })
            if (restrictChannel) {
                put("enabled_payments", JSONArray().apply {
                    when (request.channel) {
                        MidtransChannel.QRIS -> {
                            put("other_qris")
                            put("gopay")
                            put("shopeepay")
                        }
                        else -> {
                            // Include requested bank first plus all active Indonesian VA options so m-Banking always works
                            when (request.channel) {
                                MidtransChannel.BCA -> put("bca_va")
                                MidtransChannel.BNI -> put("bni_va")
                                MidtransChannel.BRI -> put("bri_va")
                                MidtransChannel.MANDIRI -> put("echannel")
                                MidtransChannel.PERMATA -> put("permata_va")
                                MidtransChannel.QRIS -> Unit
                            }
                            listOf("permata_va", "bri_va", "bni_va", "echannel", "bca_va", "cimb_va", "other_va")
                                .forEach { put(it) }
                        }
                    }
                })
            }
            put("callbacks", JSONObject().apply {
                put("finish", FINISH_REDIRECT_URL)
                put("unfinish", UNFINISH_REDIRECT_URL)
                put("error", ERROR_REDIRECT_URL)
            })
            put("custom_field1", request.customerId.take(255))
            put("custom_field2", isolatedPayCode.take(255))
            put("custom_field3", request.creditId.take(255))
        }
        val resp = runCatching {
            executeHttp("POST", "${snapBaseUrl()}/snap/v1/transactions", snapBody.toString())
        }.getOrElse { err ->
            return null to err.localizedMessage
        }
        if (resp.httpCode !in 200..299) {
            return null to extractMidtransErrorMessage(resp)
        }
        val redirectUrl = validateTrustedCheckoutUrl(resp.json.optString("redirect_url", ""))
            ?: return null to "Midtrans Snap tidak mengembalikan URL checkout yang valid."
        val token = resp.json.optString("token", "").trim()

        val result = MidtransStatusCheckResult(
            orderId = orderId,
            transactionId = token,
            status = MidtransTransactionStatus.PENDING,
            fraudStatus = "",
            grossAmount = breakdown.grossAmount,
            statusMessage = "Halaman pembayaran Midtrans siap digunakan",
            vaNumber = "",
            billerCode = "",
            billKey = "",
            qrString = "",
            qrUrl = redirectUrl,
            expiryMillis = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        )
        return (result to orderId) to null
    }

    suspend fun checkTransactionStatus(orderId: String): Result<MidtransStatusCheckResult> =
        withContext(Dispatchers.IO) {
            configurationWarningMessage()?.let { warn ->
                return@withContext Result.failure(IllegalStateException(warn))
            }
            val cleanOrderId = orderId.trim()
            if (cleanOrderId.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Order ID Midtrans kosong"))
            }
            try {
                val resp = executeHttp(
                    method = "GET",
                    url = "${baseUrl()}/v2/$cleanOrderId/status",
                    jsonBody = null
                )
                val statusCode = resp.json.optString("status_code", "")
                if (statusCode == "404" || resp.httpCode == 404) {
                    return@withContext Result.failure(
                        IllegalStateException("Menunggu pelanggan memilih bank VA / QRIS di halaman Midtrans ($cleanOrderId)")
                    )
                }
                val err = extractMidtransErrorMessage(resp)
                if (err != null) {
                    return@withContext Result.failure(IllegalStateException(err))
                }
                Result.success(parseResponseFields(resp.json))
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }

    suspend fun cancelTransaction(orderId: String): Result<MidtransTransactionStatus> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.success(MidtransTransactionStatus.CANCEL)
            }
            val cleanOrderId = orderId.trim()
            if (cleanOrderId.isEmpty()) {
                return@withContext Result.success(MidtransTransactionStatus.CANCEL)
            }
            try {
                val resp = executeHttp(
                    method = "POST",
                    url = "${baseUrl()}/v2/$cleanOrderId/cancel",
                    jsonBody = "{}"
                )
                val parsed = parseResponseFields(resp.json)
                Result.success(parsed.status)
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }

    private fun isAuthError(httpCode: Int, errorMsg: String): Boolean {
        return httpCode == 401 ||
            errorMsg.contains("Unknown Merchant", ignoreCase = true) ||
            errorMsg.contains("Access denied", ignoreCase = true) ||
            errorMsg.contains("unauthorized", ignoreCase = true)
    }

    private fun isChannelUnavailableError(errorMsg: String): Boolean {
        val m = errorMsg.lowercase(Locale.ROOT)
        return m.contains("not activated") ||
            m.contains("not enabled") ||
            m.contains("not available") ||
            m.contains("not allowed") ||
            m.contains("payment channel") ||
            m.contains("payment_type") ||
            m.contains("payment type") ||
            m.contains("does not have access") ||
            m.contains("inactive") ||
            m.contains("kode 402") ||
            m.contains("http 402")
    }

    private fun extractMidtransErrorMessage(resp: MidtransHttpResponse): String? {
        val json = resp.json
        val errMessages = buildList {
            val errArr = json.optJSONArray("error_messages")
            if (errArr != null) {
                for (i in 0 until errArr.length()) {
                    val m = errArr.optString(i, "").trim()
                    if (m.isNotEmpty()) add(m)
                }
            }
            val valArr = json.optJSONArray("validation_messages")
            if (valArr != null) {
                for (i in 0 until valArr.length()) {
                    val m = valArr.optString(i, "").trim()
                    if (m.isNotEmpty()) add(m)
                }
            }
        }
        val statusCode = json.optString("status_code", "").trim()
        val statusMsg = json.optString("status_message", "").trim()
        val hasErrorStatusCode = statusCode.startsWith("4") || statusCode.startsWith("5") || statusCode.startsWith("3")
        val hasHttpError = resp.httpCode !in 200..299
        if (!hasHttpError && !hasErrorStatusCode && errMessages.isEmpty()) {
            return null
        }
        val combined = buildList {
            if (errMessages.isNotEmpty()) add(errMessages.joinToString("; "))
            if (statusMsg.isNotEmpty()) add(statusMsg)
        }.distinct().joinToString(" — ")
        if (resp.httpCode == 401 || statusCode == "401") {
            val envLabel = environmentLabel()
            return "Otentikasi Midtrans ($envLabel) ditolak: ${combined.ifBlank { "Periksa MIDTRANS_SERVER_KEY di panel Secrets AI Studio" }}"
        }
        return combined.ifBlank {
            "Gagal terhubung ke Midtrans (HTTP ${resp.httpCode}${if (statusCode.isNotEmpty()) ", kode $statusCode" else ""})"
        }
    }

    private fun executeHttp(
        method: String,
        url: String,
        jsonBody: String?
    ): MidtransHttpResponse {
        val parsed = validatePublicHttpsUrl(url)
            ?: throw IllegalArgumentException("URL Midtrans tidak valid atau tidak aman")
        if (!isTrustedMidtransHost(parsed.host.orEmpty())) {
            throw IllegalArgumentException("Host Midtrans tidak dikenali")
        }
        val conn = (parsed.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            useCaches = false
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-store")
            setRequestProperty("Authorization", basicAuthHeader())
            if (jsonBody != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
        }
        try {
            if (jsonBody != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyBytes = stream?.let { readStreamBounded(it, MAX_API_RESPONSE_BYTES) }
            val bodyText = bodyBytes?.toString(Charsets.UTF_8).orEmpty()
            if (bodyText.isBlank()) {
                throw IllegalStateException("Respons Midtrans kosong (HTTP $code)")
            }
            val json = runCatching { JSONObject(bodyText) }.getOrElse {
                throw IllegalStateException("Respons Midtrans tidak valid (HTTP $code): ${bodyText.take(120)}")
            }
            return MidtransHttpResponse(httpCode = code, bodyText = bodyText, json = json)
        } finally {
            conn.disconnect()
        }
    }

    private fun parseResponseFields(json: JSONObject): MidtransStatusCheckResult {
        val orderId = json.optString("order_id", "")
        val transactionId = json.optString("transaction_id", "")
        val rawTxStatus = json.optString("transaction_status", "pending")
        val fraudStatus = json.optString("fraud_status", "")
        val statusMessage = json.optString("status_message", "")
        val rawAmount = json.optString("gross_amount", "0")
        val grossAmount = rawAmount.substringBefore('.').toLongOrNull() ?: 0L
        val paymentType = json.optString("payment_type", "").trim().lowercase(Locale.ROOT)

        val normalizedStatus = when {
            rawTxStatus.equals("capture", ignoreCase = true) &&
                fraudStatus.equals("challenge", ignoreCase = true) -> MidtransTransactionStatus.PENDING
            else -> MidtransTransactionStatus.fromRaw(rawTxStatus)
        }

        var actualChannel: MidtransChannel? = null
        var vaNumber = json.optString("permata_va_number", "").trim()
        if (vaNumber.isNotBlank()) {
            actualChannel = MidtransChannel.PERMATA
        }
        if (vaNumber.isBlank()) {
            val bcaVa = json.optString("bca_va_number", "").trim()
            if (bcaVa.isNotBlank()) {
                vaNumber = bcaVa
                actualChannel = MidtransChannel.BCA
            }
        }
        if (vaNumber.isBlank()) {
            val vaArr = json.optJSONArray("va_numbers")
            if (vaArr != null && vaArr.length() > 0) {
                val firstObj = vaArr.optJSONObject(0)
                vaNumber = firstObj?.optString("va_number", "").orEmpty().trim()
                val bankRaw = firstObj?.optString("bank", "").orEmpty().trim().lowercase(Locale.ROOT)
                if (bankRaw.isNotBlank()) {
                    actualChannel = when (bankRaw) {
                        "bca" -> MidtransChannel.BCA
                        "bni" -> MidtransChannel.BNI
                        "bri" -> MidtransChannel.BRI
                        "permata" -> MidtransChannel.PERMATA
                        else -> null
                    }
                }
            }
        }
        val billerCode = json.optString("biller_code", "").trim()
        val billKey = json.optString("bill_key", "").trim()
        if (billerCode.isNotBlank() && billKey.isNotBlank()) {
            actualChannel = MidtransChannel.MANDIRI
        }

        val qrString = json.optString("qr_string", "").trim()
        if (paymentType == "qris" || paymentType == "gopay" || qrString.isNotBlank()) {
            actualChannel = MidtransChannel.QRIS
        }
        var qrUrl = json.optString("redirect_url", "").trim()
        val actions = json.optJSONArray("actions")
        if (actions != null) {
            var v2QrUrl = ""
            var v1QrUrl = ""
            for (i in 0 until actions.length()) {
                val act = actions.optJSONObject(i) ?: continue
                val actName = act.optString("name", "")
                val actUrl = act.optString("url", "").trim()
                if (actUrl.isBlank()) continue
                if (actName.equals("generate-qr-code-v2", ignoreCase = true)) {
                    v2QrUrl = actUrl
                } else if (actName.contains("qr-code", ignoreCase = true) && v1QrUrl.isBlank()) {
                    v1QrUrl = actUrl
                }
            }
            if (v1QrUrl.isNotBlank()) {
                qrUrl = v1QrUrl
            } else if (v2QrUrl.isNotBlank()) {
                qrUrl = v2QrUrl
            }
        }

        val expiryStr = json.optString("expiry_time", "")
        val expiryMillis = parseMidtransTimestampMillis(expiryStr)

        return MidtransStatusCheckResult(
            orderId = orderId,
            transactionId = transactionId,
            status = normalizedStatus,
            fraudStatus = fraudStatus,
            grossAmount = grossAmount,
            statusMessage = statusMessage,
            vaNumber = vaNumber,
            billerCode = billerCode,
            billKey = billKey,
            qrString = qrString,
            qrUrl = qrUrl,
            expiryMillis = expiryMillis,
            actualChannel = actualChannel
        )
    }

    private fun parseMidtransTimestampMillis(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    if (!pattern.contains("X")) {
                        timeZone = TimeZone.getTimeZone("Asia/Jakarta")
                    }
                }
                val parsed = sdf.parse(clean)
                if (parsed != null) return parsed.time
            } catch (_: Throwable) {
                // try next pattern
            }
        }
        return 0L
    }
}
