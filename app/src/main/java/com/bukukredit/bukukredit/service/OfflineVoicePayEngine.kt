package com.bukukredit.bukukredit.service

import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Mesin Asisten Suara AI Bayar 100% OFFLINE (on-device) untuk BukuKredit.
 *
 * Fitur utama:
 * - Memproses banyak hipotesis transkrip suara Android SpeechRecognizer sekaligus
 *   sehingga kesalahan ejaan STT Bahasa Indonesia (mis. "City" -> "Siti", "Yusup" -> "Yusuf",
 *   "Achmad" -> "Ahmad") tetap cocok akurat tanpa internet.
 * - Mengekstrak nama pelanggan, kata kunci barang, nominal angka maupun terbilang
 *   ("dua ratus lima puluh ribu", "150rb", "setengah juta", "lunas"), serta metode bayar
 *   ("tunai", "transfer", "qris") sepenuhnya secara lokal dalam < 5 ms.
 * - Memprioritaskan kontrak AKTIF (belum lunas) di tab Kredit agar bisa langsung klik Bayar otomatis.
 */
data class VoicePayCandidate(
    val credit: CreditContract,
    val score: Int,
    val matchReason: String
)

sealed interface OfflineVoicePayResult {
    data class AutoPayMatch(
        val credit: CreditContract,
        val searchQuery: String,
        val spokenText: String,
        val suggestedAmount: Long?,
        val suggestedMethod: PaymentMethod?,
        val payFullRemaining: Boolean,
        val confidenceScore: Int,
        val summaryText: String
    ) : OfflineVoicePayResult

    data class MultipleMatches(
        val candidates: List<VoicePayCandidate>,
        val searchQuery: String,
        val spokenText: String,
        val suggestedAmount: Long?,
        val suggestedMethod: PaymentMethod?,
        val payFullRemaining: Boolean,
        val summaryText: String
    ) : OfflineVoicePayResult

    data class AlreadyPaidOff(
        val paidCredits: List<CreditContract>,
        val searchQuery: String,
        val spokenText: String,
        val summaryText: String
    ) : OfflineVoicePayResult

    data class NotFound(
        val searchQuery: String,
        val spokenText: String,
        val summaryText: String
    ) : OfflineVoicePayResult
}

object OfflineVoicePayEngine {

    private val COMMAND_STOP_WORDS = setOf(
        "bayar", "bayarin", "bayarkan", "membayar", "pembayaran",
        "catat", "catatkan", "mencatat", "terima", "setor", "setoran",
        "cari", "carikan", "cariin", "mencari", "buka", "bukakan", "lihat", "cek", "tolong", "coba",
        "pelanggan", "debitur", "konsumen", "nasabah", "orang",
        "kredit", "cicilan", "angsuran", "hutang", "utang", "piutang", "tagihan", "kontrak", "tab",
        "tombol", "otomatis", "langsung", "sekarang", "cepat", "klik",
        "atas", "nama", "namanya", "punya", "milik", "si", "yang", "beli", "ambil", "di", "ke", "dari",
        "ya", "dong", "nih", "deh", "aja", "saja", "dong", "dong", "nya", "ini", "itu",
        "rp", "rupiah", "ribu", "rb", "k", "juta", "jt", "ratus", "puluh", "belas",
        "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan",
        "sepuluh", "sebelas", "seratus", "seribu", "sejuta", "setengah", "stengah",
        "tunai", "cash", "kes", "transfer", "tf", "bank", "rekening", "va", "virtual", "account", "qris", "kris", "qr",
        "lunas", "lunasi", "lunaskan", "lunasin", "pelunasan", "semua", "habis", "habiskan", "penuh", "full"
    )

    private val HONORIFIC_WORDS = setOf(
        "pak", "bapak", "bpk", "bp", "bu", "ibu", "ibuk", "mbok",
        "mas", "mbak", "mba", "bang", "abang", "kak", "kakak",
        "om", "tante", "teh", "teteh", "kang", "akang", "haji", "hajjah", "h", "hj", "ustad", "ustadz"
    )

    private val FULL_PAYOFF_KEYWORDS = listOf(
        "lunasi", "lunaskan", "lunasin", "pelunasan", "bayar semua", "bayar penuh",
        "bayar lunas", "lunas semua", "habiskan", "lunas"
    )

    private val VA_KEYWORDS = listOf(
        "va", "virtual account", "bca va", "bni va", "bri va", "mandiri va", "permata va"
    )

    private val TRANSFER_KEYWORDS = listOf(
        "transfer", "tf", "rekening", "bank", "bca", "bri", "bni", "mandiri", "bsi", "seabank"
    )

    private val QRIS_KEYWORDS = listOf(
        "qris", "kris", "keris", "qr", "scan", "dana", "ovo", "gopay", "shopeepay", "linkaja"
    )

    private val TUNAI_KEYWORDS = listOf(
        "tunai", "cash", "kes", "uang tunai", "kontan"
    )

    fun resolve(
        hypotheses: List<String>,
        credits: List<CreditContract>,
        customers: List<Customer> = emptyList()
    ): OfflineVoicePayResult {
        val cleanedHypotheses = hypotheses
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (cleanedHypotheses.isEmpty()) {
            return OfflineVoicePayResult.NotFound(
                searchQuery = "",
                spokenText = "",
                summaryText = "Suara belum terdengar jelas. Silakan ucapkan nama pelanggan."
            )
        }

        val primarySpoken = cleanedHypotheses.first()
        val customersById = customers.associateBy { it.id }

        // Parse payment details from best available hypothesis
        val payFullRemaining = cleanedHypotheses.any { detectFullPayoff(it) }
        val detectedMethod = cleanedHypotheses.firstNotNullOfOrNull { detectPaymentMethod(it) }
        val parsedAmount = cleanedHypotheses
            .map { parseSpokenRupiah(it) }
            .firstOrNull { it > 0L }

        if (credits.isEmpty()) {
            val query = extractCustomerQuery(primarySpoken)
            return OfflineVoicePayResult.NotFound(
                searchQuery = query,
                spokenText = primarySpoken,
                summaryText = "Belum ada data kontrak di tab Kredit."
            )
        }

        val activeCredits = credits.filter {
            it.statusEnum() == CreditStatus.ACTIVE && it.remainingBalance > 0L
        }
        val paidOffCredits = credits.filter {
            it.statusEnum() == CreditStatus.PAID_OFF || it.remainingBalance <= 0L
        }

        // Score every active credit across all STT hypotheses (taking best score per credit)
        val bestActiveById = linkedMapOf<String, VoicePayCandidate>()
        var bestHypothesisQuery = extractCustomerQuery(primarySpoken)
        var bestQueryScore = -1

        for ((hypIndex, hyp) in cleanedHypotheses.withIndex()) {
            val hypQuery = extractCustomerQuery(hyp)
            val hypPenalty = min(hypIndex * 3, 9) // slight preference to top STT hypothesis
            if (hypQuery.isBlank()) continue

            for (credit in activeCredits) {
                val linkedCustomer = customersById[credit.customerId]
                val (rawScore, reason) = scoreCreditMatch(hypQuery, hyp, credit, linkedCustomer)
                val adjustedScore = (rawScore - hypPenalty).coerceAtLeast(0)
                if (adjustedScore >= 58) {
                    val existing = bestActiveById[credit.id]
                    if (existing == null || adjustedScore > existing.score) {
                        bestActiveById[credit.id] = VoicePayCandidate(
                            credit = credit,
                            score = adjustedScore,
                            matchReason = reason
                        )
                    }
                    if (adjustedScore > bestQueryScore) {
                        bestQueryScore = adjustedScore
                        bestHypothesisQuery = hypQuery
                    }
                }
            }
        }

        val rankedActive = bestActiveById.values.sortedWith(
            compareByDescending<VoicePayCandidate> { it.score }
                .thenBy { it.credit.nextDueDateMillis.takeIf { d -> d > 0L } ?: Long.MAX_VALUE }
        )

        if (rankedActive.isNotEmpty()) {
            val top = rankedActive.first()
            val second = rankedActive.getOrNull(1)
            val isUnambiguous = when {
                rankedActive.size == 1 -> top.score >= 62
                second == null -> true
                // Clear winner (e.g., exact full name or product specified)
                top.score >= 90 && (top.score - second.score) >= 8 -> true
                top.score >= 72 && (top.score - second.score) >= 14 -> true
                else -> false
            }

            if (isUnambiguous) {
                val effectiveAmount = when {
                    payFullRemaining -> top.credit.remainingBalance
                    parsedAmount != null && parsedAmount > 0L -> parsedAmount
                    else -> null
                }
                val amountInfo = when {
                    payFullRemaining -> " • Lunasi ${FormatUtils.formatRupiah(top.credit.remainingBalance)}"
                    effectiveAmount != null -> " • ${FormatUtils.formatRupiah(effectiveAmount)}"
                    else -> ""
                }
                val methodInfo = detectedMethod?.let { " (${it.labelId})" }.orEmpty()
                return OfflineVoicePayResult.AutoPayMatch(
                    credit = top.credit,
                    searchQuery = top.credit.customerName,
                    spokenText = primarySpoken,
                    suggestedAmount = effectiveAmount,
                    suggestedMethod = detectedMethod,
                    payFullRemaining = payFullRemaining,
                    confidenceScore = top.score,
                    summaryText = "${top.credit.customerName} ditemukan$amountInfo$methodInfo — membuka Bayar otomatis."
                )
            }

            // Multiple active credits closely match (e.g., 2 customers named "Budi" or 1 customer with 2 active credits)
            val displayQuery = bestHypothesisQuery.ifBlank { top.credit.customerName.substringBefore(" ") }
            return OfflineVoicePayResult.MultipleMatches(
                candidates = rankedActive.take(6),
                searchQuery = displayQuery,
                spokenText = primarySpoken,
                suggestedAmount = parsedAmount,
                suggestedMethod = detectedMethod,
                payFullRemaining = payFullRemaining,
                summaryText = "Ditemukan ${rankedActive.size} kontrak aktif cocok dengan \"$displayQuery\". Pilih 1 untuk langsung Bayar:"
            )
        }

        // No active credit matched — check if the spoken customer exists in PAID_OFF credits
        val matchedPaid = mutableListOf<Pair<CreditContract, Int>>()
        for (hyp in cleanedHypotheses) {
            val hypQuery = extractCustomerQuery(hyp)
            if (hypQuery.isBlank()) continue
            for (credit in paidOffCredits) {
                val (score, _) = scoreCreditMatch(hypQuery, hyp, credit, customersById[credit.customerId])
                if (score >= 68) {
                    matchedPaid.add(credit to score)
                }
            }
        }
        val distinctPaid = matchedPaid
            .groupBy { it.first.id }
            .values
            .map { grp -> grp.maxBy { it.second } }
            .sortedByDescending { it.second }
            .map { it.first }

        if (distinctPaid.isNotEmpty()) {
            val firstPaid = distinctPaid.first()
            return OfflineVoicePayResult.AlreadyPaidOff(
                paidCredits = distinctPaid.take(5),
                searchQuery = firstPaid.customerName,
                spokenText = primarySpoken,
                summaryText = "Kontrak atas nama ${firstPaid.customerName} sudah LUNAS semua."
            )
        }

        val fallbackQuery = bestHypothesisQuery.ifBlank { primarySpoken }
        return OfflineVoicePayResult.NotFound(
            searchQuery = fallbackQuery,
            spokenText = primarySpoken,
            summaryText = "Pelanggan \"$fallbackQuery\" tidak ditemukan di daftar Kredit aktif."
        )
    }

    /**
     * Cleans raw spoken Indonesian text into the most likely customer/product search query.
     */
    fun extractCustomerQuery(rawSpoken: String): String {
        var cleaned = rawSpoken.lowercase(Locale.ROOT)
        // Strip formatted currency/numbers like "rp 250.000", "250rb", "1,5 juta", "150 ribu"
        cleaned = cleaned
            .replace(Regex("(?:rp\\.?\\s*)?\\d+(?:[.,]\\d+)*\\s*(?:juta|jt|ribu|rb|k)?\\b"), " ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val rawTokens = cleaned.split(" ").filter { it.isNotBlank() }
        val filtered = rawTokens.filter { tok ->
            tok !in COMMAND_STOP_WORDS && tok !in HONORIFIC_WORDS && tok.length >= 2
        }
        if (filtered.isNotEmpty()) {
            return filtered.joinToString(" ")
        }
        // Fallback: keep non-stop tokens even if short or honorific
        val softer = rawTokens.filter { it !in COMMAND_STOP_WORDS }
        return softer.joinToString(" ").ifBlank { cleaned }
    }

    private fun detectFullPayoff(raw: String): Boolean {
        val lower = raw.lowercase(Locale.ROOT)
        return FULL_PAYOFF_KEYWORDS.any { kw ->
            Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower)
        }
    }

    private fun detectPaymentMethod(raw: String): PaymentMethod? {
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            QRIS_KEYWORDS.any { kw -> Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower) } -> PaymentMethod.QRIS
            VA_KEYWORDS.any { kw -> Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower) } -> PaymentMethod.VA
            TRANSFER_KEYWORDS.any { kw -> Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower) } -> PaymentMethod.TRANSFER
            TUNAI_KEYWORDS.any { kw -> Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower) } -> PaymentMethod.TUNAI
            else -> null
        }
    }

    /**
     * Parses both numeric Rupiah ("250 ribu", "150rb", "1,5 juta") and Indonesian spoken words
     * ("dua ratus lima puluh ribu", "seratus ribu", "sejuta", "setengah juta").
     */
    fun parseSpokenRupiah(raw: String): Long {
        val numeric = OfflineAiConnectivity.parseIndonesianRupiah(raw)
        if (numeric > 0L) return numeric

        val lower = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (lower.isBlank()) return 0L

        if (lower.contains("setengah juta") || lower.contains("stengah juta")) {
            return 500_000L
        }

        val words = lower.split(" ")
        var total = 0L
        var current = 0L
        var sawNumberWord = false

        val unitMap = mapOf(
            "satu" to 1L, "dua" to 2L, "tiga" to 3L, "empat" to 4L, "lima" to 5L,
            "enam" to 6L, "tujuh" to 7L, "delapan" to 8L, "sembilan" to 9L,
            "sepuluh" to 10L, "sebelas" to 11L
        )

        var i = 0
        while (i < words.size) {
            val w = words[i]
            when {
                w == "sejuta" -> {
                    total += 1_000_000L
                    sawNumberWord = true
                }
                w == "seribu" -> {
                    total += 1_000L
                    sawNumberWord = true
                }
                w == "seratus" -> {
                    current += 100L
                    sawNumberWord = true
                }
                w in unitMap -> {
                    current += unitMap.getValue(w)
                    sawNumberWord = true
                }
                w == "belas" -> {
                    if (current in 1L..9L) current += 10L
                    sawNumberWord = true
                }
                w == "puluh" -> {
                    current = if (current == 0L) 10L else {
                        val lastDigit = current % 10L
                        val prefix = current - lastDigit
                        prefix + lastDigit * 10L
                    }
                    sawNumberWord = true
                }
                w == "ratus" -> {
                    current = if (current == 0L) 100L else current * 100L
                    sawNumberWord = true
                }
                w == "ribu" || w == "rb" -> {
                    val mult = if (current == 0L) 1L else current
                    total += mult * 1_000L
                    current = 0L
                    sawNumberWord = true
                }
                w == "juta" || w == "jt" -> {
                    val mult = if (current == 0L) 1L else current
                    total += mult * 1_000_000L
                    current = 0L
                    sawNumberWord = true
                }
                w == "setengah" && i > 0 && (words[i - 1] == "juta" || words[i - 1] == "jt") -> {
                    total += 500_000L
                    sawNumberWord = true
                }
                w == "setengah" && i > 0 && (words[i - 1] == "ribu" || words[i - 1] == "rb") -> {
                    total += 500L
                    sawNumberWord = true
                }
                else -> {
                    if (sawNumberWord && total > 0L) {
                        // Stop accumulating once we leave the number phrase
                        break
                    }
                }
            }
            i++
        }

        val combined = total + current
        return if (sawNumberWord && combined in 1_000L..500_000_000L) combined else 0L
    }

    private fun scoreCreditMatch(
        query: String,
        rawSpoken: String,
        credit: CreditContract,
        customer: Customer?
    ): Pair<Int, String> {
        val normQuery = normalizeBasic(query)
        val normName = normalizeBasic(credit.customerName)
        val normNameNoHonorific = stripHonorifics(normName)
        val normProduct = normalizeBasic(credit.productName)
        val normAddress = normalizeBasic(customer?.address.orEmpty())
        val normRegion = normalizeBasic(credit.regionCode)

        if (normQuery.isBlank() || normName.isBlank()) return 0 to ""

        val queryTokens = normQuery.split(" ").filter { it.length >= 2 }
        val nameTokens = normNameNoHonorific.split(" ").filter { it.isNotBlank() }
            .ifEmpty { normName.split(" ").filter { it.isNotBlank() } }
        val productTokens = normProduct.split(" ").filter { it.length >= 2 }
        val extraTokens = (normAddress.split(" ") + normRegion.split(" ")).filter { it.length >= 2 }

        // 1. Exact full customer name match
        if (normQuery == normName || normQuery == normNameNoHonorific) {
            return 100 to "Nama cocok persis"
        }

        // 2. Phonetic exact full name match
        val queryPhonetic = toIndonesianPhonetic(normQuery)
        val namePhonetic = toIndonesianPhonetic(normNameNoHonorific.ifBlank { normName })
        if (queryPhonetic.length >= 3 && queryPhonetic == namePhonetic) {
            return 97 to "Pelafalan nama cocok persis"
        }

        // 3. Direct substring containment on full name
        var bestScore = 0
        var bestReason = ""

        if (normQuery.length >= 3 && (normNameNoHonorific.contains(normQuery) || normName.contains(normQuery))) {
            val ratioBonus = ((normQuery.length.toFloat() / max(normNameNoHonorific.length, 1)) * 12f).toInt()
            bestScore = max(bestScore, 84 + ratioBonus.coerceAtMost(12))
            bestReason = "Nama mengandung \"$query\""
        }

        // 4. Token-by-token smart fuzzy & phonetic matching across customer name (+ product bonus!)
        if (queryTokens.isNotEmpty() && nameTokens.isNotEmpty()) {
            var matchedNameTokens = 0
            var nameScoreSum = 0
            var productBonus = 0
            var extraBonus = 0

            for (qt in queryTokens) {
                val qtPhon = toIndonesianPhonetic(qt)
                var bestTokenScore = 0

                for (nt in nameTokens) {
                    val ntPhon = toIndonesianPhonetic(nt)
                    val tokScore = when {
                        qt == nt -> 100
                        qtPhon.length >= 3 && qtPhon == ntPhon -> 95
                        nt.startsWith(qt) && qt.length >= 3 -> 88
                        qt.startsWith(nt) && nt.length >= 3 -> 85
                        ntPhon.startsWith(qtPhon) && qtPhon.length >= 3 -> 84
                        else -> {
                            val dist = damerauLevenshtein(qt, nt)
                            val phonDist = damerauLevenshtein(qtPhon, ntPhon)
                            val maxLen = max(qt.length, nt.length)
                            val phonMaxLen = max(qtPhon.length, ntPhon.length)
                            val rawSim = if (maxLen > 0) 1f - (dist.toFloat() / maxLen) else 0f
                            val phonSim = if (phonMaxLen > 0) 1f - (phonDist.toFloat() / phonMaxLen) else 0f
                            val sim = max(rawSim, phonSim)
                            when {
                                sim >= 0.82f -> 86
                                sim >= 0.72f && maxLen >= 4 -> 76
                                sim >= 0.65f && maxLen >= 5 -> 68
                                else -> 0
                            }
                        }
                    }
                    if (tokScore > bestTokenScore) bestTokenScore = tokScore
                }

                if (bestTokenScore >= 68) {
                    matchedNameTokens++
                    nameScoreSum += bestTokenScore
                } else {
                    // Check if this query token specifies the product/item or region/address!
                    val matchesProduct = productTokens.any { pt ->
                        pt == qt ||
                            (qt.length >= 3 && pt.startsWith(qt)) ||
                            (qt.length >= 4 && damerauLevenshtein(qt, pt) <= 1)
                    }
                    if (matchesProduct) {
                        productBonus += 14
                    } else {
                        val matchesExtra = extraTokens.any { et ->
                            et == qt || (qt.length >= 4 && et.startsWith(qt))
                        }
                        if (matchesExtra) extraBonus += 8
                    }
                }
            }

            if (matchedNameTokens > 0) {
                val avgName = nameScoreSum / matchedNameTokens
                val queryCoverage = matchedNameTokens.toFloat() / queryTokens.size.toFloat()
                val nameCoverage = matchedNameTokens.toFloat() / nameTokens.size.toFloat()
                // If user said 2 tokens (e.g. "Budi kulkas"), 1 matches name + 1 matches product -> strong match!
                val effectiveCoverage = if (productBonus > 0 || extraBonus > 0) {
                    ((matchedNameTokens + 1).toFloat() / queryTokens.size.toFloat()).coerceAtMost(1f)
                } else {
                    queryCoverage
                }
                val combined = (
                    avgName * (0.68f + 0.24f * effectiveCoverage) +
                        (nameCoverage * 8f) +
                        productBonus +
                        extraBonus
                    ).toInt().coerceAtMost(105)

                if (combined > bestScore) {
                    bestScore = combined
                    bestReason = if (productBonus > 0) {
                        "Cocok nama & barang (${credit.productName})"
                    } else {
                        "Cocok nama pelanggan"
                    }
                }
            }
        }

        // 5. Fallback: check last 4+ digits of phone or KTP if user spoke numbers
        val spokenDigits = rawSpoken.replace(Regex("[^0-9]"), "")
        if (spokenDigits.length >= 4) {
            val phoneDigits = credit.customerPhone.replace(Regex("[^0-9]"), "")
            val ktpDigits = credit.customerKtpNumber.replace(Regex("[^0-9]"), "")
            if (phoneDigits.endsWith(spokenDigits) || (spokenDigits.length >= 6 && phoneDigits.contains(spokenDigits))) {
                if (92 > bestScore) {
                    bestScore = 92
                    bestReason = "Cocok nomor HP"
                }
            } else if (ktpDigits.endsWith(spokenDigits) || (spokenDigits.length >= 6 && ktpDigits.contains(spokenDigits))) {
                if (92 > bestScore) {
                    bestScore = 92
                    bestReason = "Cocok nomor KTP"
                }
            }
        }

        return bestScore to bestReason
    }

    private fun normalizeBasic(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun stripHonorifics(normalized: String): String {
        val parts = normalized.split(" ").filter { it.isNotBlank() && it !in HONORIFIC_WORDS }
        return parts.joinToString(" ").ifBlank { normalized }
    }

    /**
     * Indonesian phonetic canonicalizer to absorb common STT spelling differences:
     * e.g., "City" -> "siti", "Achmad" -> "akmad", "Yusup" <-> "Yusuf", "Djoko" -> "joko",
     * "Rizky" -> "riski", "Putrie" -> "putri", "Soeharto" -> "suharto".
     */
    private fun toIndonesianPhonetic(input: String): String {
        if (input.isBlank()) return ""
        var s = input.lowercase(Locale.ROOT)
            .replace("sy", "s")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("kh", "k")
            .replace("dh", "d")
            .replace("th", "t")
            .replace("dj", "j")
            .replace("tj", "c")
            .replace("oe", "u")
            .replace("ie", "i")
            .replace("ee", "i")
            .replace("ph", "f")
            .replace("v", "f")
            .replace("p", "f") // softens Yusuf/Yusup, Asep/Asef
            .replace("z", "s")
            .replace("q", "k")
            .replace("c", "s") // softens City/Siti
            .replace("y", "i")
            .replace("h", "") // softens Ahmad/Amat, Rahmat/Ramat, Muhamad/Muamad

        // Collapse consecutive duplicate characters ("sittii" -> "siti")
        val sb = StringBuilder(s.length)
        var prev = '\u0000'
        for (ch in s) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString().trim()
    }

    private fun damerauLevenshtein(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        if (abs(m - n) > 4) return max(m, n)

        val d = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) d[i][0] = i
        for (j in 0..n) d[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(d[i - 1][j] + 1, d[i][j - 1] + 1),
                    d[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, d[i - 2][j - 2] + 1)
                }
                d[i][j] = best
            }
        }
        return d[m][n]
    }
}
