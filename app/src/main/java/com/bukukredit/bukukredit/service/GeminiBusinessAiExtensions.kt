package com.bukukredit.bukukredit.service

import android.graphics.Bitmap
import android.util.Log
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.WorkspaceRole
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

// 1. AI Vision KTP OCR
data class AiKtpOcrResult(
    val nik: String,
    val fullName: String,
    val address: String,
    val confidenceNote: String,
    val qualityWarning: String
)

// 2. AI Restrukturisasi Kredit Macet
data class AiRestructuringOption(
    val strategyCode: String, // PERPANJANG_TENOR, TURUNKAN_CICILAN, DISKON_PELUNASAN
    val optionTitle: String,
    val newRemainingInstallments: Long,
    val suggestedInstallmentRupiah: Long,
    val discountRupiah: Long,
    val cashflowImpactNote: String,
    val whatsappOfferText: String
)

data class AiRestructuringPlan(
    val riskSummary: String,
    val recommendedStrategy: String,
    val options: List<AiRestructuringOption>
)

// 3. AI Evaluasi Kinerja Kolektor & Wilayah
data class AiCollectorEvaluation(
    val collectorName: String,
    val score: Int,
    val statusBadge: String, // UNGGUL, STABIL, PERLU_BANTUAN
    val strengthNote: String,
    val improvementTip: String
)

data class AiRegionInsight(
    val regionName: String,
    val loadBadge: String, // OPTIMAL, PADAT, BERISIKO
    val summary: String,
    val actionTip: String
)

data class AiTeamRegionReport(
    val executiveSummary: String,
    val collectorEvaluations: List<AiCollectorEvaluation>,
    val regionInsights: List<AiRegionInsight>,
    val rebalancingActions: List<String>
)

// 4. AI Optimasi Harga & Margin Katalog
data class AiCatalogProductAdvice(
    val productName: String,
    val safetyBadge: String, // AMAN, WASPADA, BERISIKO
    val recommendedMinDpPercent: Int,
    val recommendedMarginPercent: Int,
    val safestFrequency: String, // HARIAN, MINGGUAN, BULANAN
    val rationale: String
)

data class AiCatalogPricingReport(
    val marketSummary: String,
    val productRecommendations: List<AiCatalogProductAdvice>,
    val pricingStrategyTips: List<String>
)

// 5. AI Pelanggan Loyal & Repeat Order
data class AiLoyaltyOpportunity(
    val customerId: String,
    val customerName: String,
    val loyaltyBadge: String, // VIP, LOYAL, HAMPIR_LUNAS
    val recommendedLimitRupiah: Long,
    val offerAngle: String,
    val whatsappOfferText: String
)

data class AiLoyaltyRepeatReport(
    val summary: String,
    val opportunities: List<AiLoyaltyOpportunity>
)

// 6. AI Penyusun Pasal Perjanjian Khusus
data class AiLegalClauseDraft(
    val clauseTitle: String,
    val clauseBody: String,
    val plainExplanation: String
)

/**
 * Ekstensi layanan AI Bisnis BukuKredit berbasis Firebase AI Logic (`Firebase.ai`)
 * untuk 6 kapabilitas lanjutan: Scan KTP Vision, Restrukturisasi Cicilan, Evaluasi Tim & Wilayah,
 * Optimasi Harga Katalog, Pelanggan Loyal & Repeat Order, serta Penyusun Pasal Perjanjian.
 */
object GeminiBusinessAiExtensions {
    private const val TAG = "GeminiBusinessAiExt"
    private const val PRIMARY_MODEL = "gemini-4-neon"
    private const val FALLBACK_MODEL = "gemini-4-hydrogen"
    private const val REQUEST_TIMEOUT_MS = 60_000L

    private val ktpOcrSchema = Schema.obj(
        properties = mapOf(
            "nik" to Schema.string("Nomor Induk Kependudukan (NIK) tepat 16 digit angka saja tanpa spasi, kosongkan jika tidak terbaca"),
            "fullName" to Schema.string("Nama lengkap sesuai KTP dalam format kapital rapi, kosongkan jika tidak terbaca"),
            "address" to Schema.string("Alamat lengkap sesuai KTP (termasuk RT/RW, Kelurahan, Kecamatan jika terbaca), kosongkan jika tidak terbaca"),
            "confidenceNote" to Schema.string("Catatan singkat tingkat keterbacaan KTP dalam Bahasa Indonesia"),
            "qualityWarning" to Schema.string("Peringatan singkat bila foto buram/terpotong/silau, atau string kosong jika sudah jelas")
        )
    )

    private val restructuringSchema = Schema.obj(
        properties = mapOf(
            "riskSummary" to Schema.string("Ringkasan kondisi keterlambatan dan sisa tagihan dalam 2 kalimat Bahasa Indonesia"),
            "recommendedStrategy" to Schema.string("Saran strategi terbaik di antara opsi yang ditawarkan"),
            "options" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "strategyCode" to Schema.enumeration(
                            listOf("PERPANJANG_TENOR", "TURUNKAN_CICILAN", "DISKON_PELUNASAN"),
                            "Kode jenis restrukturisasi"
                        ),
                        "optionTitle" to Schema.string("Judul opsi singkat (misal: Perpanjang Tenor +4x)"),
                        "newRemainingInstallments" to Schema.integer("Jumlah sisa angsuran baru (minimal 1)"),
                        "suggestedInstallmentRupiah" to Schema.integer("Nominal angsuran per periode dalam Rupiah"),
                        "discountRupiah" to Schema.integer("Nominal potongan/diskon dalam Rupiah (0 jika tidak ada)"),
                        "cashflowImpactNote" to Schema.string("Dampak opsi ini terhadap arus kas toko dalam 1 kalimat"),
                        "whatsappOfferText" to Schema.string("Draf pesan WhatsApp siap kirim kepada pelanggan untuk menawarkan opsi ini secara sopan dan persuasif")
                    )
                ),
                description = "2 hingga 3 opsi restrukturisasi konkret"
            )
        )
    )

    private val teamRegionSchema = Schema.obj(
        properties = mapOf(
            "executiveSummary" to Schema.string("Ringkasan evaluasi kinerja kolektor & beban wilayah 2-3 kalimat dalam Bahasa Indonesia"),
            "collectorEvaluations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "collectorName" to Schema.string("Nama kolektor"),
                        "score" to Schema.integer("Skor performa 0 sampai 100"),
                        "statusBadge" to Schema.enumeration(listOf("UNGGUL", "STABIL", "PERLU_BANTUAN"), "Status kinerja"),
                        "strengthNote" to Schema.string("Kekuatan singkat kolektor"),
                        "improvementTip" to Schema.string("Saran tindak lanjut singkat untuk kolektor")
                    )
                ),
                description = "Evaluasi kolektor"
            ),
            "regionInsights" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "regionName" to Schema.string("Nama wilayah"),
                        "loadBadge" to Schema.enumeration(listOf("OPTIMAL", "PADAT", "BERISIKO"), "Status beban wilayah"),
                        "summary" to Schema.string("Ringkasan kondisi tagihan di wilayah"),
                        "actionTip" to Schema.string("Saran operasional untuk wilayah ini")
                    )
                ),
                description = "Evaluasi wilayah"
            ),
            "rebalancingActions" to Schema.array(
                items = Schema.string("Langkah pemerataan beban konkret"),
                description = "2 hingga 4 langkah rekomendasi"
            )
        )
    )

    private val catalogPricingSchema = Schema.obj(
        properties = mapOf(
            "marketSummary" to Schema.string("Ringkasan performa katalog barang & kesehatan margin dalam 2-3 kalimat Bahasa Indonesia"),
            "productRecommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "productName" to Schema.string("Nama barang / paket pinjaman"),
                        "safetyBadge" to Schema.enumeration(listOf("AMAN", "WASPADA", "BERISIKO"), "Tingkat keamanan kredit produk"),
                        "recommendedMinDpPercent" to Schema.integer("Persentase DP minimal yang disarankan (0-50)"),
                        "recommendedMarginPercent" to Schema.integer("Persentase margin kredit yang disarankan (5-60)"),
                        "safestFrequency" to Schema.enumeration(listOf("HARIAN", "MINGGUAN", "BULANAN"), "Pola cicilan paling aman"),
                        "rationale" to Schema.string("Alasan bisnis singkat 1-2 kalimat")
                    )
                ),
                description = "Rekomendasi maksimal 8 produk utama"
            ),
            "pricingStrategyTips" to Schema.array(
                items = Schema.string("Tips penetapan harga/DP/margin"),
                description = "2 hingga 4 tips strategis"
            )
        )
    )

    private val loyaltyRepeatSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Ringkasan potensi omzet repeat order dari pelanggan loyal dalam 2 kalimat Bahasa Indonesia"),
            "opportunities" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "customerId" to Schema.string("ID pelanggan PERSIS seperti di daftar input"),
                        "customerName" to Schema.string("Nama pelanggan"),
                        "loyaltyBadge" to Schema.enumeration(listOf("VIP", "LOYAL", "HAMPIR_LUNAS"), "Segmen loyalitas"),
                        "recommendedLimitRupiah" to Schema.integer("Rekomendasi batas kredit / plafon baru dalam Rupiah"),
                        "offerAngle" to Schema.string("Alasan & sudut penawaran repeat order singkat"),
                        "whatsappOfferText" to Schema.string("Pesan WhatsApp ramah & personal untuk menawarkan kredit barang baru / repeat order tanpa markdown")
                    )
                ),
                description = "Maksimal 8 pelanggan terbaik untuk repeat order"
            )
        )
    )

    private val legalClauseSchema = Schema.obj(
        properties = mapOf(
            "clauseTitle" to Schema.string("Judul pasal (contoh: PASAL TAMBAHAN — KETENTUAN JAMINAN & PENARIKAN UNIT)"),
            "clauseBody" to Schema.string("Isi pasal resmi dalam Bahasa Indonesia hukum perdata yang rapi, jelas, dan adil bagi kedua pihak"),
            "plainExplanation" to Schema.string("Penjelasan singkat dengan bahasa sehari-hari agar mudah dipahami pelanggan")
        )
    )

    private fun buildJsonModel(modelName: String, schema: Schema, temperature: Float = 0.2f): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                this.temperature = temperature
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
            }
        )
    }

    private val ktpPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ktpOcrSchema, 0.1f) }
    private val ktpFallback by lazy { buildJsonModel(FALLBACK_MODEL, ktpOcrSchema, 0.1f) }

    private val restructuringPrimary by lazy { buildJsonModel(PRIMARY_MODEL, restructuringSchema, 0.25f) }
    private val restructuringFallback by lazy { buildJsonModel(FALLBACK_MODEL, restructuringSchema, 0.25f) }

    private val teamRegionPrimary by lazy { buildJsonModel(PRIMARY_MODEL, teamRegionSchema, 0.2f) }
    private val teamRegionFallback by lazy { buildJsonModel(FALLBACK_MODEL, teamRegionSchema, 0.2f) }

    private val catalogPricingPrimary by lazy { buildJsonModel(PRIMARY_MODEL, catalogPricingSchema, 0.2f) }
    private val catalogPricingFallback by lazy { buildJsonModel(FALLBACK_MODEL, catalogPricingSchema, 0.2f) }

    private val loyaltyPrimary by lazy { buildJsonModel(PRIMARY_MODEL, loyaltyRepeatSchema, 0.35f) }
    private val loyaltyFallback by lazy { buildJsonModel(FALLBACK_MODEL, loyaltyRepeatSchema, 0.35f) }

    private val legalClausePrimary by lazy { buildJsonModel(PRIMARY_MODEL, legalClauseSchema, 0.25f) }
    private val legalClauseFallback by lazy { buildJsonModel(FALLBACK_MODEL, legalClauseSchema, 0.25f) }

    private suspend fun <T> executeStructured(
        models: List<Pair<String, () -> GenerativeModel>>,
        invokeModel: suspend (GenerativeModel) -> String?,
        parser: (JSONObject) -> T,
        offlineFallback: (suspend () -> BusinessAiResult<T>)? = null
    ): BusinessAiResult<T> {
        if (offlineFallback != null && OfflineAiConnectivity.isOfflineNow()) {
            return offlineFallback()
        }
        var lastError = "Gagal menghubungi layanan Gemini AI."
        var lastThrowable: Throwable? = null
        for ((modelName, provider) in models) {
            try {
                val raw = withTimeout(REQUEST_TIMEOUT_MS) {
                    invokeModel(provider())
                }
                if (raw.isNullOrBlank()) {
                    lastError = "Model AI mengembalikan respons kosong."
                    continue
                }
                val parsed = parser(JSONObject(raw))
                return BusinessAiResult.Success(parsed, PRIMARY_MODEL)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timeout on $modelName", e)
                lastThrowable = e
                lastError = "Permintaan AI melebihi 60 detik. Periksa koneksi internet dan coba lagi."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error on $modelName", e)
                lastThrowable = e
                if (offlineFallback != null && OfflineAiConnectivity.isNetworkFailure(e)) {
                    break
                }
                val msg = e.localizedMessage.orEmpty()
                lastError = when {
                    msg.contains("403", ignoreCase = true) || msg.contains("App Check", ignoreCase = true) ->
                        "Akses Firebase AI Logic ditolak App Check (403). Pastikan koneksi & App Check aktif."
                    msg.contains("429", ignoreCase = true) || msg.contains("quota", ignoreCase = true) ->
                        "Kuota Gemini AI sedang padat. Tunggu sebentar lalu coba lagi."
                    msg.isNotBlank() -> msg
                    else -> "Gagal memproses analisa AI."
                }
                if (!msg.contains("not found", ignoreCase = true) && !msg.contains("404", ignoreCase = true)) {
                    delay(250L)
                }
            }
        }
        if (offlineFallback != null && OfflineAiConnectivity.isNetworkFailure(lastThrowable)) {
            return offlineFallback()
        }
        return BusinessAiResult.Error(lastError)
    }

    private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optString(i, "").trim().takeIf { it.isNotEmpty() }
        }
    }

    private fun downscaleForVision(bitmap: Bitmap, maxEdgePx: Int = 1280): Bitmap {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        if (maxDim <= maxEdgePx) return bitmap
        val scale = maxEdgePx.toFloat() / maxDim.toFloat()
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    /**
     * Fitur #1: Scan KTP Otomatis dengan Gemini Vision OCR.
     */
    suspend fun scanKtpWithGeminiVision(bitmap: Bitmap): BusinessAiResult<AiKtpOcrResult> {
        val prepared = downscaleForVision(bitmap)
        val inputContent = content {
            image(prepared)
            text(
                """
                Anda adalah sistem OCR KTP Indonesia yang sangat akurat untuk aplikasi BukuKredit.
                Bacalah foto KTP Indonesia ini dan ekstrak:
                1. NIK (tepat 16 digit angka saja, tanpa spasi/tanda baca). Jika ada digit ragu atau tidak terlihat, jangan mengarang.
                2. Nama Lengkap sesuai kolom "Nama" di KTP.
                3. Alamat lengkap sesuai kolom "Alamat", "RT/RW", "Kel/Desa", dan "Kecamatan" di KTP (gabungkan rapi dalam satu baris).
                4. Catatan keterbacaan singkat & peringatan kualitas bila foto buram/silau/bukan KTP.
                """.trimIndent()
            )
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { ktpPrimary }, FALLBACK_MODEL to { ktpFallback }),
            invokeModel = { model -> model.generateContent(inputContent).text },
            parser = { json ->
                AiKtpOcrResult(
                    nik = json.optString("nik", "").filter(Char::isDigit).take(16),
                    fullName = json.optString("fullName", "").trim(),
                    address = json.optString("address", "").trim(),
                    confidenceNote = json.optString("confidenceNote", "").trim(),
                    qualityWarning = json.optString("qualityWarning", "").trim()
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.scanKtpWithMlKitOffline(prepared)
            }
        )
    }

    /**
     * Fitur #2: AI Penyelamat Kredit Macet (Restrukturisasi Cicilan).
     */
    suspend fun generateRestructuringOptions(
        credit: CreditContract,
        storeName: String
    ): BusinessAiResult<AiRestructuringPlan> {
        val now = System.currentTimeMillis()
        val overdueDays = if (credit.nextDueDateMillis > 0L && now > credit.nextDueDateMillis) {
            TimeUnit.MILLISECONDS.toDays(now - credit.nextDueDateMillis)
        } else 0L
        val remainingInstallments = (credit.totalInstallments - credit.paidInstallments).coerceAtLeast(1L)
        val contractLabel = if (credit.isHutang()) "Hutang Piutang" else "Kredit Barang"

        val prompt = buildString {
            appendLine("Anda adalah konsultan restrukturisasi $contractLabel untuk usaha '${storeName.ifBlank { "BukuKredit" }}'.")
            appendLine("Data kontrak:")
            appendLine("- Pelanggan: ${credit.customerName}")
            appendLine("- Produk / Pinjaman: ${credit.productName}")
            appendLine("- Total Kontrak: Rp ${credit.totalPrice}, DP/Awal: Rp ${credit.downPayment}")
            appendLine("- Pola: ${credit.frequencyEnum().labelId} (${credit.paidInstallments}/${credit.totalInstallments} terbayar, sisa $remainingInstallments angsuran)")
            appendLine("- Nominal angsuran saat ini: Rp ${credit.installmentAmount}")
            appendLine("- Sisa tagihan saat ini: Rp ${credit.remainingBalance}")
            appendLine("- Status jatuh tempo: ${credit.dueUrgency().name} (terlambat $overdueDays hari)")
            appendLine("Tugas:")
            appendLine("Susun tepat 3 opsi penyelamatan kredit yang realistis dan menguntungkan kedua belah pihak:")
            appendLine("1) PERPANJANG_TENOR: tambah jumlah sisa angsuran agar cicilan per periode jauh lebih ringan tanpa mengurangi pokok sisa.")
            appendLine("2) TURUNKAN_CICILAN: turunkan nominal angsuran sekitar 20-35% dengan penyesuaian sisa tenor yang proporsional.")
            appendLine("3) DISKON_PELUNASAN: tawarkan potongan wajar (5-15%) jika pelanggan melunasi sekaligus dalam 1-2 pembayaran cepat.")
            appendLine("Pastikan angka rupiah realistis sesuai sisa tagihan Rp ${credit.remainingBalance} dan buat pesan WhatsApp siap kirim untuk masing-masing opsi.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { restructuringPrimary }, FALLBACK_MODEL to { restructuringFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val arr = json.optJSONArray("options")
                val options = if (arr != null) {
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        AiRestructuringOption(
                            strategyCode = o.optString("strategyCode", "PERPANJANG_TENOR").uppercase(),
                            optionTitle = o.optString("optionTitle", "Opsi Restrukturisasi"),
                            newRemainingInstallments = o.optLong("newRemainingInstallments", remainingInstallments).coerceAtLeast(1L),
                            suggestedInstallmentRupiah = o.optLong("suggestedInstallmentRupiah", credit.installmentAmount).coerceAtLeast(1000L),
                            discountRupiah = o.optLong("discountRupiah", 0L).coerceAtLeast(0L),
                            cashflowImpactNote = o.optString("cashflowImpactNote", ""),
                            whatsappOfferText = o.optString("whatsappOfferText", "")
                        )
                    }
                } else emptyList()
                AiRestructuringPlan(
                    riskSummary = json.optString("riskSummary", ""),
                    recommendedStrategy = json.optString("recommendedStrategy", ""),
                    options = options
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.generateRestructuringOptions(credit, storeName)
            }
        )
    }

    /**
     * Fitur #3: AI Evaluasi Kinerja Kolektor & Pembagian Wilayah.
     */
    suspend fun evaluateTeamAndRegions(data: LedgerWorkspaceData): BusinessAiResult<AiTeamRegionReport> {
        val collectors = data.allStaffAccounts.filter { it.roleEnum() == WorkspaceRole.COLEKTOR && it.active }
        val activeCredits = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }

        val collectorStatsText = if (collectors.isEmpty()) {
            "- Belum ada akun kolektor aktif terdaftar; seluruh kontrak saat ini dikelola langsung oleh pemilik/admin."
        } else {
            collectors.joinToString("\n") { col ->
                val assigned = data.credits.filter { it.assignedCollectorId == col.id }
                val active = assigned.filter { it.statusEnum() == CreditStatus.ACTIVE }
                val paidOff = assigned.count { it.statusEnum() == CreditStatus.PAID_OFF }
                val overdue = active.count { it.dueUrgency() == DueUrgency.OVERDUE }
                val portfolio = active.sumOf { it.remainingBalance }
                val colRemits = data.dailyRemittances.count { it.senderAccountId == col.id }
                "- Kolektor=${col.displayName.ifBlank { col.username }} | Aktif=${active.size} | Lunas=$paidOff | Menunggak=$overdue | SisaPiutang=Rp $portfolio | SetoranTercatat=$colRemits"
            }
        }

        val regionsByCode = data.availableRegions.associateBy { it.effectiveCode() }
        val groupedByRegion = activeCredits.groupBy { RegionCatalog.normalizeCode(it.regionCode) }
        val regionStatsText = if (groupedByRegion.isEmpty()) {
            "- Belum ada kontrak aktif pada wilayah mana pun."
        } else {
            groupedByRegion.entries.take(12).joinToString("\n") { (code, list) ->
                val regionLabel = regionsByCode[code]?.displayName()
                    ?: code.ifBlank { RegionCatalog.UNASSIGNED_LABEL }
                val overdue = list.count { it.dueUrgency() == DueUrgency.OVERDUE }
                val dueToday = list.count { it.dueUrgency() == DueUrgency.DUE_TODAY }
                val balance = list.sumOf { it.remainingBalance }
                "- Wilayah=$regionLabel | KontrakAktif=${list.size} | Menunggak=$overdue | JatuhTempoHariIni=$dueToday | TotalSisa=Rp $balance"
            }
        }

        val prompt = buildString {
            appendLine("Anda adalah manajer operasional kredit untuk toko '${data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"}'.")
            appendLine("Evaluasi kinerja kolektor dan distribusi beban wilayah berikut:")
            appendLine("Statistik Kolektor:")
            appendLine(collectorStatsText)
            appendLine("Statistik Wilayah:")
            appendLine(regionStatsText)
            val totalRemainingBalance = activeCredits.sumOf { it.remainingBalance }
            appendLine("Ringkasan total: ${activeCredits.size} kontrak aktif, ${data.overdueCount} menunggak, total sisa piutang Rp $totalRemainingBalance.")
            appendLine("Berikan skor kinerja tiap kolektor (jika belum ada kolektor, buat 1 evaluasi untuk 'Tim Pengelola Utama'), evaluasi beban tiap wilayah, dan 2-4 langkah konkret pemerataan kontrak atau prioritas dukungan.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { teamRegionPrimary }, FALLBACK_MODEL to { teamRegionFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val colArr = json.optJSONArray("collectorEvaluations")
                val colList = if (colArr != null) {
                    (0 until colArr.length()).mapNotNull { i ->
                        val o = colArr.optJSONObject(i) ?: return@mapNotNull null
                        AiCollectorEvaluation(
                            collectorName = o.optString("collectorName", "Tim"),
                            score = o.optInt("score", 75).coerceIn(0, 100),
                            statusBadge = o.optString("statusBadge", "STABIL").uppercase(),
                            strengthNote = o.optString("strengthNote", ""),
                            improvementTip = o.optString("improvementTip", "")
                        )
                    }
                } else emptyList()

                val regArr = json.optJSONArray("regionInsights")
                val regList = if (regArr != null) {
                    (0 until regArr.length()).mapNotNull { i ->
                        val o = regArr.optJSONObject(i) ?: return@mapNotNull null
                        AiRegionInsight(
                            regionName = o.optString("regionName", "Wilayah"),
                            loadBadge = o.optString("loadBadge", "OPTIMAL").uppercase(),
                            summary = o.optString("summary", ""),
                            actionTip = o.optString("actionTip", "")
                        )
                    }
                } else emptyList()

                AiTeamRegionReport(
                    executiveSummary = json.optString("executiveSummary", ""),
                    collectorEvaluations = colList,
                    regionInsights = regList,
                    rebalancingActions = jsonArrayToStrings(json.optJSONArray("rebalancingActions"))
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.evaluateTeamAndRegions(data)
            }
        )
    }

    /**
     * Fitur #4: AI Optimasi Harga, DP & Margin Katalog Produk.
     */
    suspend fun optimizeCatalogPricing(data: LedgerWorkspaceData): BusinessAiResult<AiCatalogPricingReport> {
        val isHutang = data.appMode == AppOperatingMode.HUTANG_PIUTANG
        val creditsByProdId = data.credits.groupBy { it.productId }
        val creditsByProdName = data.credits.groupBy { it.productName.trim().lowercase() }

        val productRows = data.products.take(12).joinToString("\n") { p ->
            val related = (creditsByProdId[p.id].orEmpty() + creditsByProdName[p.name.trim().lowercase()].orEmpty())
                .distinctBy { it.id }
            val paidOff = related.count { it.statusEnum() == CreditStatus.PAID_OFF }
            val overdue = related.count { it.statusEnum() == CreditStatus.ACTIVE && it.dueUrgency() == DueUrgency.OVERDUE }
            val avgDpPct = if (related.isNotEmpty()) {
                related.map { c -> if (c.totalPrice > 0L) (c.downPayment * 100 / c.totalPrice) else 0L }.average().toInt()
            } else 0
            "- Produk=${p.name} | Kategori=${p.category.ifBlank { "Umum" }} | Tunai=Rp ${p.cashPrice} | Kredit=Rp ${p.defaultCreditPrice} | Margin=${p.creditMarginPercent}% | Stok=${p.stock} | Transaksi=${related.size} (Lunas=$paidOff, Macet=$overdue, RataDP=$avgDpPct%)"
        }

        if (data.products.isEmpty()) {
            return BusinessAiResult.Success(
                AiCatalogPricingReport(
                    marketSummary = if (isHutang) {
                        "Belum ada paket pinjaman di katalog. Tambahkan minimal 1 paket agar AI dapat menganalisis margin dan tenor paling aman."
                    } else {
                        "Belum ada barang di katalog. Tambahkan minimal 1 barang agar AI dapat merekomendasikan DP, margin, dan pola cicilan optimal."
                    },
                    productRecommendations = emptyList(),
                    pricingStrategyTips = listOf("Tambahkan harga tunai/modal dan harga kredit di menu Katalog terlebih dahulu.")
                ),
                PRIMARY_MODEL
            )
        }

        val prompt = buildString {
            appendLine("Anda adalah analis penetapan harga & risiko produk untuk usaha ${if (isHutang) "pinjaman/hutang" else "kredit barang"} '${data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"}'.")
            appendLine("Berikut data katalog dan riwayat keterlambatan per produk:")
            appendLine(productRows)
            appendLine("Tugas:")
            appendLine("- Analisis produk mana yang sehat vs. berisiko macet berdasarkan rasio macet, harga, dan stok.")
            appendLine("- Untuk maksimal 8 produk paling penting, rekomendasikan DP minimal (%), margin kredit (%), dan pola cicilan paling aman (HARIAN/MINGGUAN/BULANAN).")
            appendLine("- Berikan 2-4 tips strategi harga & DP yang praktis untuk meningkatkan profit sekaligus menekan kredit macet.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { catalogPricingPrimary }, FALLBACK_MODEL to { catalogPricingFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val arr = json.optJSONArray("productRecommendations")
                val recs = if (arr != null) {
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        AiCatalogProductAdvice(
                            productName = o.optString("productName", "Produk"),
                            safetyBadge = o.optString("safetyBadge", "AMAN").uppercase(),
                            recommendedMinDpPercent = o.optInt("recommendedMinDpPercent", 15).coerceIn(0, 60),
                            recommendedMarginPercent = o.optInt("recommendedMarginPercent", 20).coerceIn(0, 100),
                            safestFrequency = o.optString("safestFrequency", "MINGGUAN").uppercase(),
                            rationale = o.optString("rationale", "")
                        )
                    }
                } else emptyList()

                AiCatalogPricingReport(
                    marketSummary = json.optString("marketSummary", ""),
                    productRecommendations = recs,
                    pricingStrategyTips = jsonArrayToStrings(json.optJSONArray("pricingStrategyTips"))
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.optimizeCatalogPricing(data)
            }
        )
    }

    /**
     * Fitur #5: AI Pelanggan Loyal & Penawaran Repeat Order.
     */
    suspend fun findLoyalRepeatCustomers(data: LedgerWorkspaceData): BusinessAiResult<AiLoyaltyRepeatReport> {
        val creditsByCust = data.credits.groupBy { it.customerId }
        val candidates = data.customers.mapNotNull { customer ->
            val list = creditsByCust[customer.id].orEmpty()
            if (list.isEmpty()) return@mapNotNull null
            val overdueCount = list.count { it.statusEnum() == CreditStatus.ACTIVE && it.dueUrgency() == DueUrgency.OVERDUE }
            if (overdueCount > 0) return@mapNotNull null // Fokus pelanggan lancar saja
            val paidOffCount = list.count { it.statusEnum() == CreditStatus.PAID_OFF }
            val totalPaidInstallments = list.sumOf { it.paidInstallments }
            val maxContractValue = list.maxOfOrNull { it.totalPrice } ?: 0L
            val activeList = list.filter { it.statusEnum() == CreditStatus.ACTIVE }
            val nearFinish = activeList.any { c ->
                c.totalInstallments > 0L && (c.paidInstallments.toDouble() / c.totalInstallments.toDouble()) >= 0.65
            }
            val scorePriority = paidOffCount * 100 + (if (nearFinish) 60 else 0) + totalPaidInstallments.toInt()
            Triple(customer, scorePriority, list)
        }.sortedByDescending { it.second }.take(10)

        if (candidates.isEmpty()) {
            return BusinessAiResult.Success(
                AiLoyaltyRepeatReport(
                    summary = "Belum ditemukan pelanggan dengan riwayat cicilan lancar atau hampir lunas untuk penawaran repeat order saat ini.",
                    opportunities = emptyList()
                ),
                PRIMARY_MODEL
            )
        }

        val topProductsText = data.products.take(6).joinToString(", ") { "${it.name} (${FormatUtils.formatRupiah(it.defaultCreditPrice)})" }
        val custRows = candidates.joinToString("\n") { (cust, _, list) ->
            val paidOff = list.count { it.statusEnum() == CreditStatus.PAID_OFF }
            val active = list.filter { it.statusEnum() == CreditStatus.ACTIVE }
            val maxVal = list.maxOfOrNull { it.totalPrice } ?: 0L
            val lastProduct = list.maxByOrNull { it.startDateMillis }?.productName.orEmpty()
            val activeProgress = active.firstOrNull()?.let { "${it.paidInstallments}/${it.totalInstallments} (sisa Rp ${it.remainingBalance})" } ?: "Tidak ada aktif"
            "- ID=${cust.id} | Nama=${cust.name} | HP=${cust.phone.ifBlank { "-" }} | KontrakLunas=$paidOff | KontrakAktif=$activeProgress | NilaiTertinggi=Rp $maxVal | ProdukTerakhir=$lastProduct"
        }

        val storeName = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
        val prompt = buildString {
            appendLine("Anda adalah spesialis retensi & repeat order untuk toko '$storeName'.")
            appendLine("Katalog produk populer saat ini: ${topProductsText.ifBlank { "Berbagai barang kredit / pinjaman" }}")
            appendLine("Daftar pelanggan dengan riwayat pembayaran lancar (0 tunggakan):")
            appendLine(custRows)
            appendLine("Tugas:")
            appendLine("- Pilih maksimal 8 pelanggan paling potensial untuk ditawari kredit baru / kenaikan limit.")
            appendLine("- Gunakan `customerId` PERSIS sama dengan ID pada daftar di atas.")
            appendLine("- Klasifikasikan ke VIP (sudah >=2 lunas atau nilai besar), LOYAL (lunas/lancar), atau HAMPIR_LUNAS (cicilan aktif tinggal sedikit).")
            appendLine("- Rekomendasikan limit plafon baru yang aman (+15% s/d +35% dari nilai tertinggi sebelumnya) dan buat draf pesan WhatsApp yang hangat, apresiatif, dan menarik tanpa memaksa.")
        }

        val validIds = candidates.map { it.first.id }.toSet()
        return executeStructured(
            models = listOf(PRIMARY_MODEL to { loyaltyPrimary }, FALLBACK_MODEL to { loyaltyFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                val arr = json.optJSONArray("opportunities")
                val list = if (arr != null) {
                    (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        val cid = o.optString("customerId", "").trim()
                        if (cid !in validIds) return@mapNotNull null
                        AiLoyaltyOpportunity(
                            customerId = cid,
                            customerName = o.optString("customerName", ""),
                            loyaltyBadge = o.optString("loyaltyBadge", "LOYAL").uppercase(),
                            recommendedLimitRupiah = o.optLong("recommendedLimitRupiah", 0L).coerceAtLeast(0L),
                            offerAngle = o.optString("offerAngle", ""),
                            whatsappOfferText = o.optString("whatsappOfferText", "")
                        )
                    }
                } else emptyList()

                AiLoyaltyRepeatReport(
                    summary = json.optString("summary", ""),
                    opportunities = list
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.findLoyalRepeatCustomers(data)
            }
        )
    }

    /**
     * Fitur #6: AI Penyusun Pasal Perjanjian Kredit/Hutang Khusus.
     */
    suspend fun draftCustomAgreementClause(
        requestTopic: String,
        isHutangMode: Boolean,
        existingAgreementExcerpt: String
    ): BusinessAiResult<AiLegalClauseDraft> {
        val cleanTopic = requestTopic.trim()
        if (cleanTopic.isBlank()) {
            return BusinessAiResult.Error("Tuliskan topik pasal yang ingin dibuat terlebih dahulu.")
        }
        val docType = if (isHutangMode) "Surat Perjanjian Hutang Piutang" else "Surat Perjanjian Jual Beli Kredit"
        val prompt = buildString {
            appendLine("Anda adalah asisten penyusun kontrak perdata Indonesia (berpedoman KUHPerdata) untuk $docType.")
            appendLine("Permintaan pasal tambahan dari pengguna: \"$cleanTopic\"")
            if (existingAgreementExcerpt.isNotBlank()) {
                appendLine("Cuplikan isi perjanjian yang sudah ada (agar selaras dan tidak bertentangan):")
                appendLine(existingAgreementExcerpt.take(900))
            }
            appendLine("Aturan:")
            appendLine("- Buat 1 pasal tambahan yang tegas, seimbang, adil, sah secara hukum perdata Indonesia, dan siap ditempel ke akhir surat perjanjian.")
            appendLine("- Gunakan istilah PIHAK PERTAMA dan PIHAK KEDUA yang konsisten.")
            appendLine("- Jangan pakai markdown (** atau #), gunakan teks polos terstruktur dengan ayat (1), (2), dst bila perlu.")
            appendLine("- Sertakan penjelasan sederhana 1-2 kalimat dalam `plainExplanation`.")
        }

        return executeStructured(
            models = listOf(PRIMARY_MODEL to { legalClausePrimary }, FALLBACK_MODEL to { legalClauseFallback }),
            invokeModel = { model -> model.generateContent(prompt).text },
            parser = { json ->
                AiLegalClauseDraft(
                    clauseTitle = json.optString("clauseTitle", "PASAL TAMBAHAN"),
                    clauseBody = json.optString("clauseBody", ""),
                    plainExplanation = json.optString("plainExplanation", "")
                )
            },
            offlineFallback = {
                OfflineBusinessAiEngine.draftCustomAgreementClause(cleanTopic, isHutangMode)
            }
        )
    }
}
