package com.bukukredit.bukukredit.service

import android.graphics.Bitmap
import android.util.Log
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface BusinessAiResult<out T> {
    data class Success<T>(val data: T, val modelUsed: String) : BusinessAiResult<T>
    data class Error(val message: String) : BusinessAiResult<Nothing>
}

// 1. AI Credit Scoring
data class AiCreditRiskAssessment(
    val riskLevel: String, // RENDAH, SEDANG, TINGGI
    val score: Int, // 0..100 (makin tinggi makin layak)
    val recommendedDpPercent: Int,
    val recommendedMinDpRupiah: Long,
    val summary: String,
    val keyFactors: List<String>,
    val approvalAdvice: String
)

// 2. AI WhatsApp Collection Reminder
enum class WhatsAppReminderTone(val apiValue: String, val labelId: String) {
    FRIENDLY("RAMAH", "Ramah & Sopan"),
    FIRM_POLITE("TEGAS_SOPAN", "Tegas & Profesional"),
    PERSONAL("KEKELUARGAAN", "Pendekatan Kekeluargaan")
}

data class AiWhatsAppReminderDraft(
    val toneLabel: String,
    val messageText: String,
    val followUpTip: String
)

// 3. AI Cashflow Executive Analyst & Forecast
data class AiCashflowAnalystReport(
    val executiveSummary: String,
    val forecast7DaysRupiah: Long,
    val forecast30DaysRupiah: Long,
    val forecastConfidence: String,
    val topRiskHighlight: String,
    val topOpportunityHighlight: String,
    val recommendations: List<String>
)

// 4. AI Voice / Chat Collector Assistant
enum class CollectorCommandIntent {
    RECORD_PAYMENT,
    LIST_OVERDUE,
    LIST_DUE_TODAY,
    CHECK_CUSTOMER,
    OPEN_ROUTE,
    UNKNOWN;

    companion object {
        fun fromRaw(raw: String): CollectorCommandIntent =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

data class AiCollectorCommandPlan(
    val intent: CollectorCommandIntent,
    val customerQuery: String,
    val amountRupiah: Long,
    val paymentMethod: PaymentMethod,
    val regionQuery: String,
    val assistantReply: String
)

// 5a. AI Vision Photo Verification
data class AiDocumentPhotoVerification(
    val qualityScore: Int,
    val isAcceptable: Boolean,
    val clarityStatus: String,
    val detectedIssues: List<String>,
    val recommendation: String
)

// 5b. AI Fraud & Remittance Anomaly Audit
data class AiFraudFinding(
    val severity: String, // TINGGI, SEDANG, RENDAH
    val title: String,
    val detail: String,
    val actionTip: String
)

data class AiFraudAuditReport(
    val overallRiskLevel: String, // AMAN, WASPADA, TINGGI
    val anomalyScore: Int, // 0..100 (makin tinggi makin aman)
    val summary: String,
    val findings: List<AiFraudFinding>
)

// 6. AI Smart Collection Route
data class AiCollectionRouteStop(
    val creditId: String,
    val priorityRank: Int,
    val priorityBadge: String, // KRITIS, TINGGI, NORMAL
    val reason: String,
    val suggestedVisitWindow: String,
    val approachTip: String
)

data class AiCollectionRoutePlan(
    val routeSummary: String,
    val estimatedCollectableRupiah: Long,
    val stops: List<AiCollectionRouteStop>
)

/**
 * Mesin AI Bisnis terpadu BukuKredit berbasis Firebase AI Logic (`Firebase.ai`).
 * Menggunakan `gemini-4-neon` (dengan failover otomatis `gemini-4-hydrogen`) tanpa
 * memerlukan API key klien (diamankan via App Check).
 */
object GeminiBusinessAiService {
    private const val TAG = "GeminiBusinessAiService"
    private const val PRIMARY_MODEL = "gemini-4-neon"
    private const val FALLBACK_MODEL = "gemini-4-hydrogen"
    private const val REQUEST_TIMEOUT_MS = 60_000L

    private val creditRiskSchema = Schema.obj(
        properties = mapOf(
            "riskLevel" to Schema.enumeration(listOf("RENDAH", "SEDANG", "TINGGI"), "Tingkat risiko gagal bayar"),
            "score" to Schema.integer("Skor kelayakan kredit 0 sampai 100 (makin tinggi makin layak)"),
            "recommendedDpPercent" to Schema.integer("Persentase DP/bayar awal aman yang disarankan (0-60)"),
            "recommendedMinDpRupiah" to Schema.integer("Nominal rupiah DP/bayar awal aman yang disarankan"),
            "summary" to Schema.string("Ringkasan analisa kelayakan kredit 2 kalimat dalam Bahasa Indonesia"),
            "keyFactors" to Schema.array(Schema.string("Faktor risiko atau kekuatan singkat"), "2 hingga 4 faktor utama"),
            "approvalAdvice" to Schema.string("Keputusan singkat yang disarankan (misal: Layak Disetujui, Setujui dengan DP Lebih Besar, atau Tinjau Ulang)")
        )
    )

    private val whatsappSchema = Schema.obj(
        properties = mapOf(
            "toneLabel" to Schema.string("Label gaya bahasa yang dipakai"),
            "messageText" to Schema.string("Isi pesan WhatsApp siap kirim dalam Bahasa Indonesia yang sopan, jelas, dan persuasif tanpa markdown aneh"),
            "followUpTip" to Schema.string("Saran tindak lanjut singkat 1 kalimat jika belum dibalas")
        )
    )

    private val cashflowSchema = Schema.obj(
        properties = mapOf(
            "executiveSummary" to Schema.string("Ringkasan eksekutif kondisi arus kas & piutang 2-3 kalimat"),
            "forecast7DaysRupiah" to Schema.integer("Prediksi pemasukan cicilan 7 hari ke depan dalam rupiah"),
            "forecast30DaysRupiah" to Schema.integer("Prediksi pemasukan cicilan 30 hari ke depan dalam rupiah"),
            "forecastConfidence" to Schema.enumeration(listOf("TINGGI", "SEDANG", "RENDAH"), "Tingkat keyakinan prediksi"),
            "topRiskHighlight" to Schema.string("Sorotan risiko kredit macet atau wilayah/barang yang perlu perhatian"),
            "topOpportunityHighlight" to Schema.string("Sorotan performa terbaik atau peluang penagihan cepat"),
            "recommendations" to Schema.array(Schema.string("Satu strategi konkret singkat"), "3 sampai 4 rekomendasi tindakan")
        )
    )

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "intent" to Schema.enumeration(
                listOf("RECORD_PAYMENT", "LIST_OVERDUE", "LIST_DUE_TODAY", "CHECK_CUSTOMER", "OPEN_ROUTE", "UNKNOWN"),
                "Jenis perintah yang dimaksud kolektor/pengguna"
            ),
            "customerQuery" to Schema.string("Nama atau potongan nama pelanggan yang disebut (kosong jika tidak ada)"),
            "amountRupiah" to Schema.integer("Nominal pembayaran dalam rupiah murni tanpa titik (0 jika tidak disebut)"),
            "paymentMethod" to Schema.enumeration(listOf("TUNAI", "TRANSFER", "QRIS"), "Metode pembayaran"),
            "regionQuery" to Schema.string("Nama atau kode wilayah yang disebut (kosong jika tidak ada)"),
            "assistantReply" to Schema.string("Jawaban konfirmasi singkat 1-2 kalimat dalam Bahasa Indonesia")
        )
    )

    private val photoVerifySchema = Schema.obj(
        properties = mapOf(
            "qualityScore" to Schema.integer("Skor kejelasan dan kelayakan foto 0 sampai 100"),
            "isAcceptable" to Schema.boolean("True jika foto cukup jelas dan layak dijadikan dokumentasi kredit"),
            "clarityStatus" to Schema.enumeration(listOf("SANGAT_JELAS", "CUKUP_JELAS", "BURAM_PERLU_ULANG"), "Status ketajaman foto"),
            "detectedIssues" to Schema.array(Schema.string("Kendala yang terlihat misal buram, silau, terpotong, terlalu gelap"), "Daftar kendala (kosong jika tidak ada)"),
            "recommendation" to Schema.string("Saran perbaikan singkat 1 kalimat dalam Bahasa Indonesia")
        )
    )

    private val fraudAuditSchema = Schema.obj(
        properties = mapOf(
            "overallRiskLevel" to Schema.enumeration(listOf("AMAN", "WASPADA", "TINGGI"), "Tingkat risiko anomali workspace"),
            "anomalyScore" to Schema.integer("Skor integritas keamanan kas & data 0 sampai 100"),
            "summary" to Schema.string("Ringkasan audit setoran harian & potensi anomali dalam 2 kalimat"),
            "findings" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "severity" to Schema.enumeration(listOf("TINGGI", "SEDANG", "RENDAH"), "Tingkat keparahan temuan"),
                        "title" to Schema.string("Judul temuan singkat"),
                        "detail" to Schema.string("Penjelasan singkat dengan angka/fakta dari data"),
                        "actionTip" to Schema.string("Tindakan verifikasi yang disarankan")
                    )
                ),
                "Daftar 1 sampai 5 temuan audit"
            )
        )
    )

    private val routePlanSchema = Schema.obj(
        properties = mapOf(
            "routeSummary" to Schema.string("Ringkasan strategi rute penagihan hari ini dalam 2 kalimat"),
            "estimatedCollectableRupiah" to Schema.integer("Estimasi total rupiah yang realistis tertagih hari ini"),
            "stops" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "creditId" to Schema.string("ID kontrak kredit persis seperti yang diberikan di daftar input"),
                        "priorityRank" to Schema.integer("Urutan kunjungan mulai dari 1"),
                        "priorityBadge" to Schema.enumeration(listOf("KRITIS", "TINGGI", "NORMAL"), "Tingkat prioritas"),
                        "reason" to Schema.string("Alasan singkat kenapa dikunjungi di urutan ini"),
                        "suggestedVisitWindow" to Schema.string("Rekomendasi waktu kunjungan singkat misal Pagi 08:30-10:00"),
                        "approachTip" to Schema.string("Tips pendekatan singkat saat menagih")
                    )
                ),
                "Daftar urutan kunjungan penagihan terprioritas"
            )
        )
    )

    private val businessSystemInstruction = content {
        text(
            "Anda adalah Analis AI Kredit, Penagihan, & Keuangan profesional (Gemini 4 Neon) untuk aplikasi BukuKredit Indonesia. " +
                "Selalu gunakan Bahasa Indonesia yang natural, sopan, objektif, dan berbasis angka nyata dari data yang diberikan. " +
                "Jangan mengarang data pelanggan atau nominal yang tidak ada."
        )
    }

    private fun buildJsonModel(modelName: String, schema: Schema, temperatureValue: Float = 0.25f): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = temperatureValue
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = schema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = if (modelName.contains("flash-lite", ignoreCase = true)) {
                        ThinkingLevel.MINIMAL
                    } else {
                        ThinkingLevel.LOW
                    }
                }
            },
            systemInstruction = businessSystemInstruction
        )

    private val creditRiskPrimary by lazy { buildJsonModel(PRIMARY_MODEL, creditRiskSchema, 0.20f) }
    private val creditRiskFallback by lazy { buildJsonModel(FALLBACK_MODEL, creditRiskSchema, 0.20f) }

    private val whatsappPrimary by lazy { buildJsonModel(PRIMARY_MODEL, whatsappSchema, 0.55f) }
    private val whatsappFallback by lazy { buildJsonModel(FALLBACK_MODEL, whatsappSchema, 0.55f) }

    private val cashflowPrimary by lazy { buildJsonModel(PRIMARY_MODEL, cashflowSchema, 0.25f) }
    private val cashflowFallback by lazy { buildJsonModel(FALLBACK_MODEL, cashflowSchema, 0.25f) }

    private val commandPrimary by lazy { buildJsonModel(PRIMARY_MODEL, commandSchema, 0.15f) }
    private val commandFallback by lazy { buildJsonModel(FALLBACK_MODEL, commandSchema, 0.15f) }

    private val photoPrimary by lazy { buildJsonModel(PRIMARY_MODEL, photoVerifySchema, 0.20f) }
    private val photoFallback by lazy { buildJsonModel(FALLBACK_MODEL, photoVerifySchema, 0.20f) }

    private val fraudPrimary by lazy { buildJsonModel(PRIMARY_MODEL, fraudAuditSchema, 0.20f) }
    private val fraudFallback by lazy { buildJsonModel(FALLBACK_MODEL, fraudAuditSchema, 0.20f) }

    private val routePrimary by lazy { buildJsonModel(PRIMARY_MODEL, routePlanSchema, 0.25f) }
    private val routeFallback by lazy { buildJsonModel(FALLBACK_MODEL, routePlanSchema, 0.25f) }

    private fun isTransientError(error: Throwable): Boolean {
        val msg = error.localizedMessage.orEmpty()
        return msg.contains("high demand", ignoreCase = true) ||
            msg.contains("overloaded", ignoreCase = true) ||
            msg.contains("unavailable", ignoreCase = true) ||
            msg.contains("503", ignoreCase = true) ||
            msg.contains("429", ignoreCase = true) ||
            msg.contains("resource exhausted", ignoreCase = true)
    }

    private suspend fun <T> executeStructured(
        models: List<Pair<String, () -> GenerativeModel>>,
        invokeModel: suspend (GenerativeModel) -> String?,
        parser: (JSONObject) -> T,
        offlineFallback: (suspend () -> BusinessAiResult<T>)? = null
    ): BusinessAiResult<T> {
        if (offlineFallback != null && OfflineAiConnectivity.isOfflineNow()) {
            return offlineFallback()
        }
        var lastError: Throwable? = null
        for ((index, entry) in models.withIndex()) {
            val (modelName, provider) = entry
            try {
                val raw = withTimeout(REQUEST_TIMEOUT_MS) { invokeModel(provider()) }
                    ?: throw IllegalStateException("Respons model Gemini kosong.")
                val parsed = parser(JSONObject(raw))
                return BusinessAiResult.Success(parsed, PRIMARY_MODEL)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = e
                    Log.e(TAG, "Timeout pada $modelName", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                lastError = e
                Log.e(TAG, "Gagal memanggil $modelName: ${e.message}", e)
                if (offlineFallback != null && OfflineAiConnectivity.isNetworkFailure(e)) {
                    break
                }
                if (index < models.lastIndex && isTransientError(e)) {
                    delay(450L)
                }
            }
        }
        if (offlineFallback != null && OfflineAiConnectivity.isNetworkFailure(lastError)) {
            return offlineFallback()
        }
        val msg = when (lastError) {
            is TimeoutCancellationException -> "Analisa AI melewati batas waktu 60 detik. Periksa koneksi lalu coba lagi."
            else -> lastError?.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Gagal menghubungi layanan Gemini AI. Pastikan koneksi internet & App Check aktif."
        }
        return BusinessAiResult.Error(msg)
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx, "").trim().takeIf { it.isNotEmpty() }
        }
    }

    // =========================================================================
    // FITUR 1: Skor Risiko & Kelayakan Kredit Pelanggan (AI Credit Scoring)
    // =========================================================================
    suspend fun evaluateCreditRisk(
        customer: Customer?,
        customerKtpNumber: String,
        itemName: String,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        installmentAmount: Long,
        isHutangMode: Boolean,
        existingCredits: List<CreditContract>
    ): BusinessAiResult<AiCreditRiskAssessment> {
        val customerHistory = if (customer != null) {
            existingCredits.filter {
                it.customerId == customer.id ||
                    (customerKtpNumber.length >= 8 && FormatUtils.normalizeKtp(it.customerKtpNumber) == FormatUtils.normalizeKtp(customerKtpNumber))
            }
        } else {
            emptyList()
        }
        val overdueHist = customerHistory.count { it.dueUrgency() == DueUrgency.OVERDUE }
        val activeHist = customerHistory.count { it.statusEnum() == CreditStatus.ACTIVE }
        val paidOffHist = customerHistory.count { it.statusEnum() == CreditStatus.PAID_OFF }
        val activeDebtSum = customerHistory.filter { it.statusEnum() == CreditStatus.ACTIVE }.sumOf { it.remainingBalance }
        val dpRatioPct = if (totalPrice > 0L) ((downPayment * 100.0) / totalPrice).toInt() else 0

        val prompt = buildString {
            appendLine("Evaluasi kelayakan & risiko pengajuan ${if (isHutangMode) "Hutang Piutang" else "Kredit Barang"} berikut:")
            appendLine("- Pelanggan: ${customer?.name ?: "Belum dipilih"} (No HP: ${customer?.phone?.ifBlank { "Kosong" } ?: "Kosong"}, Alamat: ${customer?.address?.ifBlank { "Kosong" } ?: "Kosong"})")
            appendLine("- Kelengkapan KYC: KTP ${if (customerKtpNumber.length >= 16) "16 digit lengkap" else "${customerKtpNumber.length} digit"}, Foto Wajah ${if (customer?.facePhotoBase64?.isNotBlank() == true) "Ada" else "Belum"}, Foto KTP ${if (customer?.ktpPhotoBase64?.isNotBlank() == true) "Ada" else "Belum"}")
            appendLine("- Riwayat di toko: Lunas=$paidOffHist, Aktif=$activeHist (sisa tanggungan Rp $activeDebtSum), Pernah/Sedang Terlambat=$overdueHist")
            appendLine("- Barang/Keterangan: ${itemName.ifBlank { "-" }}")
            appendLine("- Total Harga/Pinjaman: Rp $totalPrice | DP/Bayar Awal: Rp $downPayment ($dpRatioPct%) | Pokok Cicilan: Rp ${(totalPrice - downPayment).coerceAtLeast(0L)}")
            appendLine("- Pola: ${frequency.labelId}, Tenor $totalInstallments kali, Cicilan Rp $installmentAmount / ${frequency.unitLabel}")
            appendLine("Berikan skor kelayakan 0-100, tingkat risiko (RENDAH/SEDANG/TINGGI), saran persentase & nominal DP aman dalam rupiah bulat kelipatan 50000, faktor utama, dan rekomendasi keputusan.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { creditRiskPrimary }, FALLBACK_MODEL to { creditRiskFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                AiCreditRiskAssessment(
                    riskLevel = json.optString("riskLevel", "SEDANG").uppercase(),
                    score = json.optInt("score", 65).coerceIn(0, 100),
                    recommendedDpPercent = json.optInt("recommendedDpPercent", 20).coerceIn(0, 80),
                    recommendedMinDpRupiah = json.optLong("recommendedMinDpRupiah", downPayment).coerceAtLeast(0L),
                    summary = json.optString("summary", ""),
                    keyFactors = json.optJSONArray("keyFactors").toStringList(),
                    approvalAdvice = json.optString("approvalAdvice", "Tinjau kelengkapan data")
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.evaluateCreditRisk(
                    customer = customer,
                    customerKtpNumber = customerKtpNumber,
                    itemName = itemName,
                    totalPrice = totalPrice,
                    downPayment = downPayment,
                    frequency = frequency,
                    totalInstallments = totalInstallments,
                    installmentAmount = installmentAmount,
                    isHutangMode = isHutangMode,
                    existingCredits = existingCredits
                )
            }
        )
    }

    // =========================================================================
    // FITUR 2: Pembuat Pesan Penagihan WhatsApp Otomatis & Persuasif
    // =========================================================================
    suspend fun generateWhatsAppReminder(
        credit: CreditContract,
        storeName: String,
        tone: WhatsAppReminderTone
    ): BusinessAiResult<AiWhatsAppReminderDraft> {
        val urgency = credit.dueUrgency()
        val now = System.currentTimeMillis()
        val daysDiff = if (credit.nextDueDateMillis > 0L) {
            TimeUnit.MILLISECONDS.toDays(now - credit.nextDueDateMillis)
        } else 0L
        val statusContext = when {
            urgency == DueUrgency.OVERDUE && daysDiff > 0L -> "TERLAMBAT $daysDiff hari dari jatuh tempo ${FormatUtils.formatDate(credit.nextDueDateMillis)}"
            urgency == DueUrgency.DUE_TODAY -> "JATUH TEMPO HARI INI (${FormatUtils.formatDate(credit.nextDueDateMillis)})"
            else -> "Akan jatuh tempo pada ${FormatUtils.formatDate(credit.nextDueDateMillis)}"
        }
        val contractLabel = if (credit.isHutang()) "angsuran hutang" else "cicilan kredit"
        val dueAmount = credit.installmentAmount.coerceAtMost(credit.remainingBalance)

        val prompt = buildString {
            appendLine("Buatkan pesan penagihan WhatsApp dalam Bahasa Indonesia yang siap dikirim.")
            appendLine("- Gaya Bahasa: ${tone.labelId} (${tone.apiValue})")
            appendLine("- Nama Toko/Kreditur: ${storeName.ifBlank { "BukuKredit" }}")
            appendLine("- Nama Pelanggan: ${credit.customerName}")
            appendLine("- Jenis: $contractLabel (${credit.productName})")
            appendLine("- Status Jatuh Tempo: $statusContext")
            appendLine("- Nominal Tagihan Periode Ini: ${FormatUtils.formatRupiah(dueAmount)}")
            appendLine("- Sisa Total Tagihan: ${FormatUtils.formatRupiah(credit.remainingBalance)} (${credit.paidInstallments}/${credit.totalInstallments} terbayar)")
            appendLine("Pastikan pesan sopan, tidak mengintimidasi, menyebut nominal dengan jelas, dan mengajak konfirmasi pembayaran.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { whatsappPrimary }, FALLBACK_MODEL to { whatsappFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                AiWhatsAppReminderDraft(
                    toneLabel = json.optString("toneLabel", tone.labelId),
                    messageText = json.optString("messageText", ""),
                    followUpTip = json.optString("followUpTip", "")
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.generateWhatsAppReminder(credit, storeName, tone)
            }
        )
    }

    // =========================================================================
    // FITUR 3: Ringkasan Eksekutif & Prediksi Arus Kas (AI Financial Analyst)
    // =========================================================================
    suspend fun analyzeCashflowAndForecast(
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiCashflowAnalystReport> {
        val activeCredits = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
        val overdueCredits = activeCredits.filter { it.dueUrgency() == DueUrgency.OVERDUE }
        val dueTodayCredits = activeCredits.filter { it.dueUrgency() == DueUrgency.DUE_TODAY }
        val now = System.currentTimeMillis()
        val next7Ms = now + TimeUnit.DAYS.toMillis(7)
        val next30Ms = now + TimeUnit.DAYS.toMillis(30)
        val scheduled7Days = activeCredits
            .filter { it.nextDueDateMillis in now..next7Ms }
            .sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }
        val scheduled30Days = activeCredits
            .filter { it.nextDueDateMillis in now..next30Ms }
            .sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }
        val overdueSum = overdueCredits.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }

        val regionSummary = activeCredits
            .groupBy { it.regionCode.ifBlank { "TANPA_WILAYAH" } }
            .entries
            .take(8)
            .joinToString("; ") { (reg, list) ->
                val ov = list.count { it.dueUrgency() == DueUrgency.OVERDUE }
                val rem = list.sumOf { it.remainingBalance }
                "$reg: ${list.size} aktif ($ov telat, sisa Rp $rem)"
            }

        val last30Inflow = data.payments
            .filter { it.directionEnum() == CashDirection.IN && it.paidAtMillis >= now - TimeUnit.DAYS.toMillis(30) }
            .sumOf { it.amount }
        val last30Outflow = data.payments
            .filter { it.directionEnum() == CashDirection.OUT && it.paidAtMillis >= now - TimeUnit.DAYS.toMillis(30) }
            .sumOf { it.amount }

        val modeTitle = if (data.appMode == AppOperatingMode.HUTANG_PIUTANG) "Hutang Piutang" else "Kredit Barang"
        val prompt = buildString {
            appendLine("Analisis kesehatan keuangan & prediksi arus kas usaha $modeTitle berikut:")
            appendLine("- Nama Usaha: ${data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"}")
            appendLine("- Kontrak Aktif: ${activeCredits.size} | Lunas: ${data.paidOffCreditsCount} | Total Piutang Berjalan: Rp ${data.totalOutstandingReceivables}")
            appendLine("- Jatuh Tempo Hari Ini: ${dueTodayCredits.size} | Menunggak/Telat: ${overdueCredits.size} (tagihan tertunggak Rp $overdueSum)")
            appendLine("- Arus Kas Hari Ini: Masuk Rp ${data.todayInflow}, Keluar Rp ${data.todayOutflow}")
            appendLine("- Arus Kas 30 Hari Terakhir: Masuk Rp $last30Inflow, Keluar Rp $last30Outflow")
            appendLine("- Jadwal Tagihan 7 Hari ke Depan: Rp $scheduled7Days | 30 Hari ke Depan: Rp $scheduled30Days")
            appendLine("- Distribusi Wilayah: ${regionSummary.ifBlank { "Belum ada pembagian wilayah" }}")
            appendLine("- Setoran Harian Menunggu Verifikasi: ${data.pendingRemittancesCount}")
            appendLine("Berikan ringkasan eksekutif, prediksi realistis pemasukan 7 hari & 30 hari (memperhitungkan rasio keterlambatan), sorotan risiko utama, peluang cepat, dan 3-4 rekomendasi strategis.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { cashflowPrimary }, FALLBACK_MODEL to { cashflowFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                AiCashflowAnalystReport(
                    executiveSummary = json.optString("executiveSummary", ""),
                    forecast7DaysRupiah = json.optLong("forecast7DaysRupiah", scheduled7Days).coerceAtLeast(0L),
                    forecast30DaysRupiah = json.optLong("forecast30DaysRupiah", scheduled30Days).coerceAtLeast(0L),
                    forecastConfidence = json.optString("forecastConfidence", "SEDANG").uppercase(),
                    topRiskHighlight = json.optString("topRiskHighlight", ""),
                    topOpportunityHighlight = json.optString("topOpportunityHighlight", ""),
                    recommendations = json.optJSONArray("recommendations").toStringList()
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.analyzeCashflowAndForecast(data)
            }
        )
    }

    // =========================================================================
    // FITUR 4: Asisten Suara / Chat Input Cepat Kolektor Lapangan
    // =========================================================================
    suspend fun parseCollectorCommand(
        rawCommand: String,
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiCollectorCommandPlan> {
        val sampleCustomers = data.credits
            .filter { it.statusEnum() == CreditStatus.ACTIVE }
            .take(25)
            .joinToString(", ") { "${it.customerName} (cicilan Rp ${it.installmentAmount}, wilayah ${it.regionCode.ifBlank { "-" }})" }
        val sampleRegions = data.availableRegions.joinToString(", ") { "${it.name} (${it.effectiveCode()})" }

        val prompt = buildString {
            appendLine("Ubah perintah suara/teks kolektor lapangan berikut menjadi aksi terstruktur:")
            appendLine("Perintah pengguna: \"${rawCommand.trim()}\"")
            appendLine("Daftar contoh pelanggan aktif saat ini: ${sampleCustomers.ifBlank { "Belum ada" }}")
            appendLine("Daftar wilayah tersedia: ${sampleRegions.ifBlank { "Default" }}")
            appendLine("Aturan:")
            appendLine("- Jika menyebut catat bayar / bayar cicilan / terima uang -> intent = RECORD_PAYMENT, ekstrak nama pelanggan terdekat, nominal rupiah penuh (mis. '300 ribu' = 300000, '1,5 juta' = 1500000), dan metode (TUNAI/TRANSFER/QRIS).")
            appendLine("- Jika menanyakan siapa yang telat / nunggak / menunggak -> intent = LIST_OVERDUE (ekstrak wilayah jika disebut).")
            appendLine("- Jika menanyakan jatuh tempo hari ini -> intent = LIST_DUE_TODAY.")
            appendLine("- Jika menanyakan rute / urutan kunjungan / tagih siapa dulu -> intent = OPEN_ROUTE.")
            appendLine("- Jika menanyakan sisa tagihan / detail pelanggan tertentu -> intent = CHECK_CUSTOMER.")
            appendLine("- Selain itu -> intent = UNKNOWN dengan jawaban singkat membantu.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { commandPrimary }, FALLBACK_MODEL to { commandFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val rawMethod = json.optString("paymentMethod", "TUNAI")
                val method = PaymentMethod.entries.firstOrNull { it.name.equals(rawMethod, ignoreCase = true) }
                    ?: PaymentMethod.TUNAI
                AiCollectorCommandPlan(
                    intent = CollectorCommandIntent.fromRaw(json.optString("intent", "UNKNOWN")),
                    customerQuery = json.optString("customerQuery", "").trim(),
                    amountRupiah = json.optLong("amountRupiah", 0L).coerceAtLeast(0L),
                    paymentMethod = method,
                    regionQuery = json.optString("regionQuery", "").trim(),
                    assistantReply = json.optString("assistantReply", "Perintah diproses.")
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.parseCollectorCommand(rawCommand, data)
            }
        )
    }

    // =========================================================================
    // FITUR 5a: Verifikasi Foto KTP / Serah Terima (Gemini Multimodal Vision)
    // =========================================================================
    suspend fun verifyDocumentPhoto(
        bitmap: Bitmap,
        documentLabel: String
    ): BusinessAiResult<AiDocumentPhotoVerification> {
        val prompt = "Periksa kualitas visual foto dokumentasi \"$documentLabel\" untuk verifikasi transaksi kredit/hutang. " +
            "Evaluasi ketajaman (buram/tidak), pencahayaan/silau, apakah objek/wajah/dokumen terlihat utuh dan tidak terpotong, " +
            "serta apakah tampak seperti foto asli langsung (bukan layar buram atau gambar kosong). " +
            "Berikan skor 0-100, status kelayakan, daftar kendala jika ada, dan saran singkat dalam Bahasa Indonesia."

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { photoPrimary }, FALLBACK_MODEL to { photoFallback }),
            invokeModel = { model ->
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                ).text
            },
            parser = { json ->
                AiDocumentPhotoVerification(
                    qualityScore = json.optInt("qualityScore", 75).coerceIn(0, 100),
                    isAcceptable = json.optBoolean("isAcceptable", true),
                    clarityStatus = json.optString("clarityStatus", "CUKUP_JELAS").uppercase(),
                    detectedIssues = json.optJSONArray("detectedIssues").toStringList(),
                    recommendation = json.optString("recommendation", "")
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.verifyDocumentPhoto(bitmap, documentLabel)
            }
        )
    }

    // =========================================================================
    // FITUR 5b: Deteksi Anomali Setoran Harian & Duplikasi Data (AI Fraud Guard)
    // =========================================================================
    suspend fun auditFraudAndRemittances(
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiFraudAuditReport> {
        // Pre-compute factual anomaly telemetry locally so Gemini analyzes real numbers accurately
        val duplicatePhones = data.customers
            .map { it.phone.replace(Regex("[^0-9]"), "") }
            .filter { it.length >= 8 }
            .groupingBy { it }
            .eachCount()
            .filter { it.value > 1 }
        val duplicateKtps = data.customers
            .map { FormatUtils.normalizeKtp(it.ktpNumber) }
            .filter { it.length >= 8 }
            .groupingBy { it }
            .eachCount()
            .filter { it.value > 1 }
        val missingHandoverPhotos = data.credits.count { it.statusEnum() == CreditStatus.ACTIVE && it.handoverPhotoBase64.isBlank() }
        val missingCustomerSig = data.credits.count { it.statusEnum() == CreditStatus.ACTIVE && it.customerSignatureBase64.isBlank() }

        val remittancesWithDiff = data.dailyRemittances.filter { it.differenceAmount != 0L }
        val rejectedRemittances = data.dailyRemittances.filter { it.status == RemittanceStatus.REJECTED.name }
        val pendingRemittances = data.dailyRemittances.filter { it.status == RemittanceStatus.PENDING.name }
        val noProofRemittances = data.dailyRemittances.count { it.proofPhotoBase64.isBlank() }
        val diffDetails = remittancesWithDiff.take(6).joinToString("; ") {
            "${it.senderName}: setor Rp ${it.amountSubmitted} vs target Rp ${it.expectedCollectionAmount} (selisih Rp ${it.differenceAmount}, status ${it.status})"
        }

        val prompt = buildString {
            appendLine("Lakukan audit keamanan operasional, integritas dokumen, dan deteksi anomali setoran harian pada data BukuKredit:")
            appendLine("- Total Pelanggan: ${data.customers.size} | No HP Duplikat: ${duplicatePhones.size} nomor | NIK/KTP Duplikat di data pelanggan: ${duplicateKtps.size} NIK")
            appendLine("- Kontrak Aktif: ${data.activeCreditsCount} | Tanpa Foto Serah Terima: $missingHandoverPhotos | Tanpa TTD Pelanggan: $missingCustomerSig")
            appendLine("- Total Setoran Harian Tercatat: ${data.dailyRemittances.size} | Menunggu Verifikasi: ${pendingRemittances.size} | Ditolak: ${rejectedRemittances.size} | Tanpa Foto Bukti Setoran: $noProofRemittances")
            appendLine("- Setoran dengan Selisih Kas: ${remittancesWithDiff.size} kasus (${diffDetails.ifBlank { "Tidak ada selisih" }})")
            appendLine("- Kontrak Terlambat: ${data.overdueCount} | Total Piutang Aktif: Rp ${data.totalOutstandingReceivables}")
            appendLine("Berikan tingkat risiko keseluruhan (AMAN/WASPADA/TINGGI), skor keamanan 0-100, ringkasan 2 kalimat, dan daftar temuan konkret beserta langkah verifikasi.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { fraudPrimary }, FALLBACK_MODEL to { fraudFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val findingsArr = json.optJSONArray("findings")
                val findings = if (findingsArr != null) {
                    (0 until findingsArr.length()).mapNotNull { i ->
                        val obj = findingsArr.optJSONObject(i) ?: return@mapNotNull null
                        AiFraudFinding(
                            severity = obj.optString("severity", "RENDAH").uppercase(),
                            title = obj.optString("title", "Temuan Audit"),
                            detail = obj.optString("detail", ""),
                            actionTip = obj.optString("actionTip", "")
                        )
                    }
                } else emptyList()

                AiFraudAuditReport(
                    overallRiskLevel = json.optString("overallRiskLevel", "AMAN").uppercase(),
                    anomalyScore = json.optInt("anomalyScore", 85).coerceIn(0, 100),
                    summary = json.optString("summary", ""),
                    findings = findings
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.auditFraudAndRemittances(data)
            }
        )
    }

    // =========================================================================
    // FITUR 6: Rute & Prioritas Penagihan Harian Cerdas
    // =========================================================================
    suspend fun buildSmartCollectionRoute(
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiCollectionRoutePlan> {
        val now = System.currentTimeMillis()
        val customersById = data.customers.associateBy { it.id }
        val candidates = data.credits
            .filter { it.statusEnum() == CreditStatus.ACTIVE && it.remainingBalance > 0L }
            .sortedWith(
                compareBy<CreditContract>(
                    {
                        when (it.dueUrgency()) {
                            DueUrgency.OVERDUE -> 0
                            DueUrgency.DUE_TODAY -> 1
                            DueUrgency.DUE_SOON -> 2
                            else -> 3
                        }
                    },
                    { it.nextDueDateMillis }
                )
            )
            .take(15)

        if (candidates.isEmpty()) {
            return BusinessAiResult.Success(
                AiCollectionRoutePlan(
                    routeSummary = "Belum ada kontrak aktif dengan sisa tagihan yang perlu ditagih hari ini.",
                    estimatedCollectableRupiah = 0L,
                    stops = emptyList()
                ),
                PRIMARY_MODEL
            )
        }

        val listText = candidates.joinToString("\n") { c ->
            val addr = customersById[c.customerId]?.address?.ifBlank { "Alamat belum diisi" } ?: "Alamat belum diisi"
            val overdueDays = if (c.nextDueDateMillis > 0L && now > c.nextDueDateMillis) {
                TimeUnit.MILLISECONDS.toDays(now - c.nextDueDateMillis)
            } else 0L
            val dueNow = c.installmentAmount.coerceAtMost(c.remainingBalance)
            "- ID=${c.id} | Nama=${c.customerName} | Urgensi=${c.dueUrgency().name} (telat $overdueDays hr) | Tagihan=Rp $dueNow | Sisa=Rp ${c.remainingBalance} | Wilayah=${c.regionCode.ifBlank { "Umum" }} | Alamat=$addr"
        }

        val prompt = buildString {
            appendLine("Susun urutan rute & prioritas penagihan harian paling efektif untuk daftar tagihan aktif berikut:")
            appendLine(listText)
            appendLine("Aturan:")
            appendLine("- Prioritaskan kombinasi keterlambatan tertinggi, nominal tagihan signifikan, serta pengelompokan wilayah/alamat yang berdekatan agar kolektor hemat waktu & bensin.")
            appendLine("- Sertakan maksimal 10 kunjungan paling prioritas dengan `creditId` PERSIS sama dengan ID di atas.")
            appendLine("- Berikan ringkasan strategi, estimasi rupiah realistis tertagih hari ini, jam kunjungan ideal, dan tips pendekatan untuk tiap pelanggan.")
        }

        val validIds = candidates.map { it.id }.toSet()
        return executeStructured(
            models = listOf(PRIMARY_MODEL to { routePrimary }, FALLBACK_MODEL to { routeFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val stopsArr = json.optJSONArray("stops")
                val stops = if (stopsArr != null) {
                    (0 until stopsArr.length()).mapNotNull { i ->
                        val obj = stopsArr.optJSONObject(i) ?: return@mapNotNull null
                        val cid = obj.optString("creditId", "").trim()
                        if (cid !in validIds) return@mapNotNull null
                        AiCollectionRouteStop(
                            creditId = cid,
                            priorityRank = obj.optInt("priorityRank", i + 1),
                            priorityBadge = obj.optString("priorityBadge", "NORMAL").uppercase(),
                            reason = obj.optString("reason", ""),
                            suggestedVisitWindow = obj.optString("suggestedVisitWindow", "Pagi / Siang"),
                            approachTip = obj.optString("approachTip", "")
                        )
                    }.sortedBy { it.priorityRank }
                } else emptyList()

                AiCollectionRoutePlan(
                    routeSummary = json.optString("routeSummary", ""),
                    estimatedCollectableRupiah = json.optLong("estimatedCollectableRupiah", 0L).coerceAtLeast(0L),
                    stops = stops
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.buildSmartCollectionRoute(data)
            }
        )
    }
}
