package com.bukukredit.bukukredit.service

import android.graphics.Bitmap
import android.graphics.Color
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Mesin AI Bisnis & Analitik Offline Lokal (100% berjalan di perangkat tanpa internet).
 * Menangani seluruh 13 fitur AI dari [GeminiBusinessAiService] dan [GeminiBusinessAiExtensions],
 * termasuk pemindaian KTP & verifikasi foto menggunakan Google ML Kit OCR on-device.
 */
object OfflineBusinessAiEngine {

    // =========================================================================
    // 1. AI Credit Risk Scoring (Offline)
    // =========================================================================
    fun evaluateCreditRisk(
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
        val dpRatioPct = if (totalPrice > 0L) ((downPayment * 100.0) / totalPrice).roundToInt() else 0

        var score = 68
        val factors = mutableListOf<String>()

        // Riwayat pembayaran
        if (paidOffHist >= 2) {
            score += 18
            factors += "Rekam jejak kuat: $paidOffHist kontrak sebelumnya sudah lunas."
        } else if (paidOffHist == 1) {
            score += 10
            factors += "Sudah memiliki 1 riwayat kontrak lunas di toko."
        } else if (customerHistory.isEmpty()) {
            score -= 4
            factors += "Pelanggan baru tanpa riwayat transaksi sebelumnya."
        }

        if (overdueHist > 0) {
            score -= (overdueHist * 18).coerceAtMost(40)
            factors += "Terdapat $overdueHist kontrak aktif yang sedang terlambat bayar."
        }
        if (activeHist >= 2) {
            score -= 10
            factors += "Masih memiliki $activeHist tanggungan aktif (sisa ${FormatUtils.formatRupiah(activeDebtSum)})."
        }

        // Rasio DP
        when {
            dpRatioPct >= 30 -> {
                score += 12
                factors += "DP/bayar awal sangat aman ($dpRatioPct%)."
            }
            dpRatioPct >= 15 -> {
                score += 5
                factors += "DP/bayar awal cukup memadai ($dpRatioPct%)."
            }
            dpRatioPct == 0 && totalPrice >= 1_000_000L -> {
                score -= 10
                factors += "Tanpa DP untuk nominal di atas Rp 1 juta meningkatkan risiko."
            }
        }

        // Kelengkapan KYC
        val hasKtp16 = customerKtpNumber.filter(Char::isDigit).length >= 16
        val hasKtpPhoto = customer?.ktpPhotoBase64?.isNotBlank() == true
        val hasFacePhoto = customer?.facePhotoBase64?.isNotBlank() == true
        val hasPhone = customer?.phone?.filter(Char::isDigit)?.length ?: 0 >= 9
        val kycPoints = listOf(hasKtp16, hasKtpPhoto, hasFacePhoto, hasPhone).count { it }
        if (kycPoints >= 3) {
            score += 6
            factors += "Identitas KYC pelanggan lengkap ($kycPoints/4 data utama terisi)."
        } else {
            score -= 8
            factors += "Data KYC belum lengkap ($kycPoints/4) — lengkapi NIK 16 digit, foto KTP, & nomor WA."
        }

        // Tenor panjang
        if (totalInstallments > 30 && frequency == InstallmentFrequency.MONTHLY) {
            score -= 6
        }

        val finalScore = score.coerceIn(15, 98)
        val riskLevel = when {
            finalScore >= 75 -> "RENDAH"
            finalScore >= 52 -> "SEDANG"
            else -> "TINGGI"
        }
        val recDpPct = when (riskLevel) {
            "RENDAH" -> if (dpRatioPct >= 10) dpRatioPct.coerceIn(10, 25) else 10
            "SEDANG" -> 20
            else -> 35
        }
        val recDpRp = OfflineAiConnectivity.roundToNearest((totalPrice * recDpPct) / 100L, 50_000L)
            .coerceAtMost(totalPrice)

        val typeLabel = if (isHutangMode) "pinjaman" else "kredit"
        val advice = when (riskLevel) {
            "RENDAH" -> "Layak Disetujui"
            "SEDANG" -> if (downPayment < recDpRp) {
                "Setujui dengan DP Minimal $recDpPct% (${FormatUtils.formatRupiah(recDpRp)})"
            } else {
                "Layak Disetujui dengan Pemantauan Jatuh Tempo"
            }
            else -> "Tinjau Ulang / Minta DP Minimal $recDpPct% & Jaminan Tambahan"
        }

        val summary = "Analisa AI Offline Lokal: Pengajuan $typeLabel ${itemName.ifBlank { "ini" }} " +
            "memiliki skor kelayakan $finalScore/100 (risiko $riskLevel). " +
            if (overdueHist > 0) {
                "Perlu kehati-hatian karena masih ada $overdueHist tunggakan aktif pada pelanggan ini."
            } else {
                "Dengan cicilan ${FormatUtils.formatRupiah(installmentAmount)}/${frequency.unitLabel}, disarankan DP minimal $recDpPct% agar arus kas tetap sehat."
            }

        return BusinessAiResult.Success(
            data = AiCreditRiskAssessment(
                riskLevel = riskLevel,
                score = finalScore,
                recommendedDpPercent = recDpPct,
                recommendedMinDpRupiah = recDpRp,
                summary = summary,
                keyFactors = factors.take(4),
                approvalAdvice = advice
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 2. AI WhatsApp Collection Reminder (Offline)
    // =========================================================================
    fun generateWhatsAppReminder(
        credit: CreditContract,
        storeName: String,
        tone: WhatsAppReminderTone
    ): BusinessAiResult<AiWhatsAppReminderDraft> {
        val urgency = credit.dueUrgency()
        val now = System.currentTimeMillis()
        val daysDiff = if (credit.nextDueDateMillis > 0L && now > credit.nextDueDateMillis) {
            TimeUnit.MILLISECONDS.toDays(now - credit.nextDueDateMillis)
        } else 0L
        val cleanStore = storeName.ifBlank { "BukuKredit" }
        val contractLabel = if (credit.isHutang()) "angsuran hutang" else "cicilan kredit"
        val dueAmount = credit.installmentAmount.coerceAtMost(credit.remainingBalance)
        val dueDateText = FormatUtils.formatDate(credit.nextDueDateMillis)

        val statusPhrase = when {
            urgency == DueUrgency.OVERDUE && daysDiff > 0L ->
                "telah melewati jatuh tempo $daysDiff hari ($dueDateText)"
            urgency == DueUrgency.DUE_TODAY ->
                "jatuh tempo hari ini ($dueDateText)"
            else ->
                "akan jatuh tempo pada $dueDateText"
        }

        val message = when (tone) {
            WhatsAppReminderTone.FRIENDLY -> buildString {
                appendLine("Halo Bapak/Ibu ${credit.customerName}, salam hangat dari $cleanStore.")
                appendLine()
                appendLine("Sekadar mengingatkan dengan ramah bahwa $contractLabel untuk ${credit.productName} $statusPhrase.")
                appendLine("• Tagihan periode ini: ${FormatUtils.formatRupiah(dueAmount)}")
                appendLine("• Sisa total tagihan: ${FormatUtils.formatRupiah(credit.remainingBalance)} (${credit.paidInstallments}/${credit.totalInstallments} terbayar)")
                appendLine()
                append("Mohon konfirmasinya jika sudah melakukan pembayaran ya. Terima kasih banyak atas kerja samanya.")
            }
            WhatsAppReminderTone.FIRM_POLITE -> buildString {
                appendLine("Yth. Bapak/Ibu ${credit.customerName},")
                appendLine()
                appendLine("Kami dari $cleanStore menginformasikan bahwa pembayaran $contractLabel (${credit.productName}) $statusPhrase.")
                appendLine("Rincian tagihan:")
                appendLine("- Nominal angsuran: ${FormatUtils.formatRupiah(dueAmount)}")
                appendLine("- Total sisa kewajiban: ${FormatUtils.formatRupiah(credit.remainingBalance)}")
                appendLine()
                append("Mohon kesediaannya untuk segera menyelesaikan pembayaran hari ini atau mengonfirmasi jadwal pasti pelunasan agar pencatatan tetap lancar. Terima kasih.")
            }
            WhatsAppReminderTone.PERSONAL -> buildString {
                appendLine("Assalamualaikum / Selamat siang Bapak/Ibu ${credit.customerName}, semoga sehat dan lancar selalu rezekinya.")
                appendLine()
                appendLine("Dari $cleanStore izin mengabari mengenai $contractLabel ${credit.productName} sebesar ${FormatUtils.formatRupiah(dueAmount)} yang $statusPhrase (sisa ${FormatUtils.formatRupiah(credit.remainingBalance)}).")
                appendLine()
                append("Jika sedang ada kendala atau ingin atur waktu kunjungan kolektor, kabari kami saja ya supaya bisa dibantu cari jalan terbaik bersama. Terima kasih.")
            }
        }

        val tip = when {
            urgency == DueUrgency.OVERDUE ->
                "Jika belum dibalas dalam 6 jam, hubungi via telepon singkat atau jadwalkan kunjungan lapangan."
            urgency == DueUrgency.DUE_TODAY ->
                "Kirim ulang pengingat ringan sore hari pukul 16:00 jika belum ada konfirmasi."
            else ->
                "Simpan catatan janji bayar pelanggan agar penagihan tepat waktu saat jatuh tempo."
        }

        return BusinessAiResult.Success(
            data = AiWhatsAppReminderDraft(
                toneLabel = "${tone.labelId} (Offline)",
                messageText = message.trim(),
                followUpTip = tip
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 3. AI Cashflow Analyst & Forecast (Offline)
    // =========================================================================
    fun analyzeCashflowAndForecast(data: LedgerWorkspaceData): BusinessAiResult<AiCashflowAnalystReport> {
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

        val last30Inflow = data.payments
            .filter { it.directionEnum() == CashDirection.IN && it.paidAtMillis >= now - TimeUnit.DAYS.toMillis(30) }
            .sumOf { it.amount }
        val last30Outflow = data.payments
            .filter { it.directionEnum() == CashDirection.OUT && it.paidAtMillis >= now - TimeUnit.DAYS.toMillis(30) }
            .sumOf { it.amount }

        val overdueRatio = if (activeCredits.isNotEmpty()) overdueCredits.size.toDouble() / activeCredits.size.toDouble() else 0.0
        val realizationFactor = (0.92 - (overdueRatio * 0.45)).coerceIn(0.45, 0.95)
        val forecast7 = OfflineAiConnectivity.roundToNearest(
            ((scheduled7Days + (overdueSum * 0.35)) * realizationFactor).toLong(),
            10_000L
        )
        val forecast30Base = maxOf(scheduled30Days, last30Inflow)
        val forecast30 = OfflineAiConnectivity.roundToNearest(
            ((forecast30Base * realizationFactor) + (overdueSum * 0.45)).toLong(),
            10_000L
        )

        val confidence = when {
            activeCredits.size >= 8 && last30Inflow > 0L -> "TINGGI"
            activeCredits.isNotEmpty() -> "SEDANG"
            else -> "RENDAH"
        }

        val worstRegion = activeCredits
            .groupBy { it.regionCode.ifBlank { "Umum" } }
            .maxByOrNull { (_, list) -> list.count { it.dueUrgency() == DueUrgency.OVERDUE } }

        val topRisk = if (overdueCredits.isNotEmpty()) {
            val regNote = worstRegion?.let { (code, list) ->
                val ov = list.count { it.dueUrgency() == DueUrgency.OVERDUE }
                if (ov > 0) " Wilayah terpadat tunggakan: $code ($ov kontrak)." else ""
            }.orEmpty()
            "Terdapat ${overdueCredits.size} kontrak menunggak dengan potensi tertunda ${FormatUtils.formatRupiah(overdueSum)}.$regNote"
        } else {
            "Tidak ada kontrak menunggak saat ini; pantau ${dueTodayCredits.size} kontrak jatuh tempo hari ini agar rasio lancar tetap 100%."
        }

        val topOpportunity = if (dueTodayCredits.isNotEmpty() || scheduled7Days > 0L) {
            "Potensi kas cepat 7 hari sebesar ${FormatUtils.formatRupiah(forecast7)} dari ${dueTodayCredits.size} jatuh tempo hari ini & jadwal mingguan."
        } else {
            "Arus kas 30 hari terakhir mencatat pemasukan ${FormatUtils.formatRupiah(last30Inflow)} vs pengeluaran ${FormatUtils.formatRupiah(last30Outflow)}."
        }

        val netCash30 = last30Inflow - last30Outflow
        val summary = "Analisa AI Offline Lokal: Total piutang aktif ${FormatUtils.formatRupiah(data.totalOutstandingReceivables)} " +
            "dari ${activeCredits.size} kontrak berjalan (${overdueCredits.size} menunggak). " +
            "Arus kas bersih 30 hari terakhir ${if (netCash30 >= 0L) "surplus" else "defisit"} ${FormatUtils.formatRupiah(abs(netCash30))} " +
            "dengan proyeksi penerimaan 30 hari ke depan sekitar ${FormatUtils.formatRupiah(forecast30)}."

        val recs = buildList {
            if (overdueCredits.isNotEmpty()) {
                add("Prioritaskan penagihan ${overdueCredits.size} kontrak menunggak (${FormatUtils.formatRupiah(overdueSum)}) dengan pesan WA pengingat & rute kunjungan.")
            }
            if (data.pendingRemittancesCount > 0) {
                add("Segera verifikasi ${data.pendingRemittancesCount} setoran harian kolektor yang menunggu agar saldo kas akurat.")
            }
            if (dueTodayCredits.isNotEmpty()) {
                add("Kirim pengingat pagi untuk ${dueTodayCredits.size} pelanggan yang jatuh tempo hari ini.")
            }
            add("Jaga rasio DP minimal 15–25% untuk kontrak baru agar perputaran modal 30 hari tetap positif.")
        }.take(4)

        return BusinessAiResult.Success(
            data = AiCashflowAnalystReport(
                executiveSummary = summary,
                forecast7DaysRupiah = forecast7,
                forecast30DaysRupiah = forecast30,
                forecastConfidence = confidence,
                topRiskHighlight = topRisk,
                topOpportunityHighlight = topOpportunity,
                recommendations = recs
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 4. AI Voice / Text Collector Command Parser (Offline NLP)
    // =========================================================================
    fun parseCollectorCommand(
        rawCommand: String,
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiCollectorCommandPlan> {
        val text = rawCommand.trim()
        val lower = text.lowercase(Locale.ROOT)
        val activeCredits = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }

        val amount = OfflineAiConnectivity.parseIndonesianRupiah(text)
        val method = when {
            lower.contains("qris") || lower.contains("scan") -> PaymentMethod.QRIS
            lower.contains("transfer") || lower.contains("tf") || lower.contains("bca") ||
                lower.contains("bri") || lower.contains("bni") || lower.contains("mandiri") ||
                lower.contains("dana") || lower.contains("ovo") || lower.contains("gopay") -> PaymentMethod.TRANSFER
            else -> PaymentMethod.TUNAI
        }

        // Cocokkan wilayah dari daftar availableRegions
        val matchedRegion = data.availableRegions.firstOrNull { reg ->
            lower.contains(reg.name.lowercase(Locale.ROOT)) ||
                lower.contains(reg.effectiveCode().lowercase(Locale.ROOT))
        }?.effectiveCode().orEmpty()

        // Cocokkan nama pelanggan terdekat dari kontrak aktif
        val matchedCredit = findBestMatchingCredit(lower, activeCredits)
        val customerQuery = matchedCredit?.customerName ?: extractCustomerHintFromCommand(text)

        val intent = when {
            lower.contains("rute") || lower.contains("urutan") || lower.contains("kunjung") ||
                lower.contains("tagih siapa dulu") -> CollectorCommandIntent.OPEN_ROUTE
            lower.contains("telat") || lower.contains("nunggak") || lower.contains("menunggak") ||
                lower.contains("macet") || lower.contains("overdue") -> CollectorCommandIntent.LIST_OVERDUE
            lower.contains("jatuh tempo") || lower.contains("hari ini") && lower.contains("tagih") ->
                CollectorCommandIntent.LIST_DUE_TODAY
            amount > 0L || lower.contains("bayar") || lower.contains("terima") ||
                lower.contains("setor") || lower.contains("catat") || lower.contains("lunas") ->
                CollectorCommandIntent.RECORD_PAYMENT
            lower.contains("sisa") || lower.contains("cek") || lower.contains("detail") ||
                matchedCredit != null -> CollectorCommandIntent.CHECK_CUSTOMER
            else -> CollectorCommandIntent.UNKNOWN
        }

        val effectiveAmount = if (intent == CollectorCommandIntent.RECORD_PAYMENT && amount == 0L && matchedCredit != null) {
            matchedCredit.installmentAmount.coerceAtMost(matchedCredit.remainingBalance)
        } else amount

        val reply = when (intent) {
            CollectorCommandIntent.RECORD_PAYMENT -> {
                val who = customerQuery.ifBlank { "pelanggan" }
                val amtStr = if (effectiveAmount > 0L) FormatUtils.formatRupiah(effectiveAmount) else "nominal cicilan"
                "AI Offline mengenali pencatatan bayar $who sebesar $amtStr (${method.name}). Silakan konfirmasi data di bawah."
            }
            CollectorCommandIntent.LIST_OVERDUE -> {
                val count = activeCredits.count {
                    it.dueUrgency() == DueUrgency.OVERDUE &&
                        (matchedRegion.isBlank() || it.regionCode.equals(matchedRegion, ignoreCase = true))
                }
                "Ditemukan $count kontrak menunggak${if (matchedRegion.isNotBlank()) " di wilayah $matchedRegion" else ""}."
            }
            CollectorCommandIntent.LIST_DUE_TODAY -> {
                val count = activeCredits.count { it.dueUrgency() == DueUrgency.DUE_TODAY }
                "Ada $count kontrak yang jatuh tempo hari ini."
            }
            CollectorCommandIntent.OPEN_ROUTE ->
                "Membuka penyusunan rute penagihan prioritas hari ini secara offline."
            CollectorCommandIntent.CHECK_CUSTOMER ->
                if (matchedCredit != null) {
                    "${matchedCredit.customerName} (${matchedCredit.productName}): sisa tagihan ${FormatUtils.formatRupiah(matchedCredit.remainingBalance)}."
                } else {
                    "Menampilkan pencarian data pelanggan \"$customerQuery\"."
                }
            CollectorCommandIntent.UNKNOWN ->
                "Coba ucapkan misal: \"Catat bayar Budi 300 ribu tunai\", \"Siapa yang telat?\", atau \"Susun rute tagih hari ini\"."
        }

        return BusinessAiResult.Success(
            data = AiCollectorCommandPlan(
                intent = intent,
                customerQuery = customerQuery,
                amountRupiah = effectiveAmount,
                paymentMethod = method,
                regionQuery = matchedRegion,
                assistantReply = reply
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 5a. AI Vision Photo Verification (Offline Bitmap CV + ML Kit OCR)
    // =========================================================================
    suspend fun verifyDocumentPhoto(
        bitmap: Bitmap,
        documentLabel: String
    ): BusinessAiResult<AiDocumentPhotoVerification> = withContext(Dispatchers.Default) {
        val w = bitmap.width
        val h = bitmap.height
        val sampleW = 120.coerceAtMost(w.coerceAtLeast(1))
        val sampleH = 120.coerceAtMost(h.coerceAtLeast(1))
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)

        var lumSum = 0.0
        var edgeSum = 0.0
        var count = 0
        var darkPixels = 0
        var brightPixels = 0

        val pixels = IntArray(sampleW * sampleH)
        scaled.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
        if (scaled !== bitmap) scaled.recycle()

        fun lumAt(x: Int, y: Int): Double {
            val c = pixels[y * sampleW + x]
            return 0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)
        }

        for (y in 0 until sampleH) {
            for (x in 0 until sampleW) {
                val l = lumAt(x, y)
                lumSum += l
                count++
                if (l < 35.0) darkPixels++
                if (l > 235.0) brightPixels++
                if (x + 1 < sampleW && y + 1 < sampleH) {
                    val gx = abs(lumAt(x + 1, y) - l)
                    val gy = abs(lumAt(x, y + 1) - l)
                    edgeSum += (gx + gy)
                }
            }
        }

        val avgLum = if (count > 0) lumSum / count else 128.0
        val avgEdge = if (count > 0) edgeSum / count else 20.0
        val darkRatio = if (count > 0) darkPixels.toDouble() / count else 0.0
        val brightRatio = if (count > 0) brightPixels.toDouble() / count else 0.0

        val issues = mutableListOf<String>()
        var score = 88

        if (minOf(w, h) < 360) {
            score -= 22
            issues += "Resolusi gambar terlalu kecil (${w}x${h} px)."
        }
        if (avgLum < 55.0 || darkRatio > 0.55) {
            score -= 20
            issues += "Pencahayaan terlalu gelap."
        } else if (avgLum > 225.0 || brightRatio > 0.50) {
            score -= 18
            issues += "Foto terlalu silau / overexposed."
        }
        if (avgEdge < 10.5) {
            score -= 26
            issues += "Detail gambar tampak buram atau kurang fokus."
        }

        val isKtpOrTextDoc = documentLabel.contains("ktp", ignoreCase = true) ||
            documentLabel.contains("nota", ignoreCase = true) ||
            documentLabel.contains("bukti", ignoreCase = true) ||
            documentLabel.contains("surat", ignoreCase = true)

        var usedMlKit = false
        if (isKtpOrTextDoc) {
            val ocr = MlKitDocumentScanner.scanFromBitmap(bitmap).getOrNull()
            if (ocr != null) {
                usedMlKit = true
                if (documentLabel.contains("ktp", ignoreCase = true)) {
                    if (ocr.detectedNik != null) {
                        score = (score + 8).coerceAtMost(98)
                    } else if (ocr.lineCount < 2) {
                        score -= 18
                        issues += "Teks KTP/NIK sulit terbaca jelas oleh pemindai offline."
                    }
                } else if (ocr.lineCount == 0) {
                    score -= 12
                    issues += "Teks dokumen tidak terdeteksi jelas pada foto."
                }
            }
        }

        val finalScore = score.coerceIn(15, 98)
        val clarityStatus = when {
            finalScore >= 80 && issues.isEmpty() -> "SANGAT_JELAS"
            finalScore >= 58 -> "CUKUP_JELAS"
            else -> "BURAM_PERLU_ULANG"
        }
        val isAcceptable = finalScore >= 58
        val recommendation = when {
            issues.isEmpty() -> "Foto $documentLabel tajam dan pencahayaan baik — layak disimpan sebagai bukti dokumentasi."
            isAcceptable -> "Foto cukup layak dipakai, namun hasil akan lebih baik jika diulang di tempat terang dan kamera stabil."
            else -> "Disarankan foto ulang $documentLabel di area terang, hindari silau, dan pastikan fokus tajam."
        }

        BusinessAiResult.Success(
            data = AiDocumentPhotoVerification(
                qualityScore = finalScore,
                isAcceptable = isAcceptable,
                clarityStatus = clarityStatus,
                detectedIssues = issues,
                recommendation = recommendation
            ),
            modelUsed = if (usedMlKit) OfflineAiConnectivity.OFFLINE_MLKIT_MODEL_LABEL else OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 5b. AI Fraud & Remittance Audit (Offline)
    // =========================================================================
    fun auditFraudAndRemittances(data: LedgerWorkspaceData): BusinessAiResult<AiFraudAuditReport> {
        val duplicatePhones = data.customers
            .map { it.phone.replace(Regex("[^0-9]"), "") }
            .filter { it.length >= 8 }
            .groupingBy { it }.eachCount().filter { it.value > 1 }
        val duplicateKtps = data.customers
            .map { FormatUtils.normalizeKtp(it.ktpNumber) }
            .filter { it.length >= 8 }
            .groupingBy { it }.eachCount().filter { it.value > 1 }
        val missingHandoverPhotos = data.credits.count { it.statusEnum() == CreditStatus.ACTIVE && it.handoverPhotoBase64.isBlank() }
        val missingCustomerSig = data.credits.count { it.statusEnum() == CreditStatus.ACTIVE && it.customerSignatureBase64.isBlank() }

        val remittancesWithDiff = data.dailyRemittances.filter { it.differenceAmount != 0L }
        val rejectedRemittances = data.dailyRemittances.filter { it.status == RemittanceStatus.REJECTED.name }
        val pendingRemittances = data.dailyRemittances.filter { it.status == RemittanceStatus.PENDING.name }
        val noProofRemittances = data.dailyRemittances.count { it.proofPhotoBase64.isBlank() }

        val findings = mutableListOf<AiFraudFinding>()
        var score = 100

        if (remittancesWithDiff.isNotEmpty()) {
            score -= (remittancesWithDiff.size * 12).coerceAtMost(32)
            val totalDiff = remittancesWithDiff.sumOf { abs(it.differenceAmount) }
            findings += AiFraudFinding(
                severity = "TINGGI",
                title = "Selisih Nominal Setoran Harian (${remittancesWithDiff.size} kasus)",
                detail = "Terdapat ${remittancesWithDiff.size} setoran dengan selisih kas total ${FormatUtils.formatRupiah(totalDiff)}.",
                actionTip = "Periksa ulang kwitansi kolektor dan konfirmasi penyebab selisih sebelum menyetujui."
            )
        }
        if (duplicateKtps.isNotEmpty() || duplicatePhones.isNotEmpty()) {
            score -= 16
            findings += AiFraudFinding(
                severity = "TINGGI",
                title = "Indikasi Duplikasi Identitas Pelanggan",
                detail = "Ditemukan ${duplicateKtps.size} NIK KTP duplikat dan ${duplicatePhones.size} nomor HP duplikat di database pelanggan.",
                actionTip = "Gabungkan atau verifikasi ulang profil pelanggan agar limit kredit tidak terpecah."
            )
        }
        if (pendingRemittances.isNotEmpty() || rejectedRemittances.isNotEmpty()) {
            score -= 10
            findings += AiFraudFinding(
                severity = "SEDANG",
                title = "Antrean & Penolakan Setoran Kolektor",
                detail = "${pendingRemittances.size} setoran menunggu verifikasi admin, ${rejectedRemittances.size} berstatus ditolak, dan $noProofRemittances tanpa foto bukti.",
                actionTip = "Wajibkan lampiran foto bukti serah uang/transfer pada setiap setoran harian."
            )
        }
        if (missingHandoverPhotos > 0 || missingCustomerSig > 0) {
            score -= 10
            findings += AiFraudFinding(
                severity = "SEDANG",
                title = "Kelengkapan Bukti Akad Kredit Aktif",
                detail = "$missingHandoverPhotos kontrak aktif belum memiliki foto serah terima dan $missingCustomerSig belum memiliki tanda tangan pelanggan.",
                actionTip = "Lengkapi dokumentasi tanda tangan & foto serah terima di Detail Cicilan untuk kekuatan hukum."
            )
        }
        if (findings.isEmpty()) {
            findings += AiFraudFinding(
                severity = "RENDAH",
                title = "Integritas Data & Setoran Bersih",
                detail = "Tidak ditemukan selisih setoran maupun duplikasi NIK/HP pada ${data.customers.size} pelanggan dan ${data.dailyRemittances.size} setoran.",
                actionTip = "Pertahankan verifikasi setoran harian dan kelengkapan bukti serah terima."
            )
        }

        val finalScore = score.coerceIn(25, 100)
        val riskLevel = when {
            finalScore >= 82 -> "AMAN"
            finalScore >= 58 -> "WASPADA"
            else -> "TINGGI"
        }
        val summary = "Audit AI Offline Lokal menilai integritas operasional pada skor $finalScore/100 ($riskLevel). " +
            "Ditemukan ${findings.count { it.severity != "RENDAH" }} area prioritas verifikasi dari ${data.activeCreditsCount} kontrak aktif dan ${data.dailyRemittances.size} catatan setoran."

        return BusinessAiResult.Success(
            data = AiFraudAuditReport(
                overallRiskLevel = riskLevel,
                anomalyScore = finalScore,
                summary = summary,
                findings = findings.take(5)
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 6. AI Smart Collection Route (Offline Priority + Region Clustering)
    // =========================================================================
    fun buildSmartCollectionRoute(data: LedgerWorkspaceData): BusinessAiResult<AiCollectionRoutePlan> {
        val now = System.currentTimeMillis()
        val customersById = data.customers.associateBy { it.id }
        val candidates = data.credits
            .filter { it.statusEnum() == CreditStatus.ACTIVE && it.remainingBalance > 0L }
            .sortedWith(
                compareByDescending<CreditContract> { c ->
                    val urgencyWeight = when (c.dueUrgency()) {
                        DueUrgency.OVERDUE -> 1_000_000L
                        DueUrgency.DUE_TODAY -> 500_000L
                        DueUrgency.DUE_SOON -> 200_000L
                        else -> 50_000L
                    }
                    val overdueDays = if (c.nextDueDateMillis > 0L && now > c.nextDueDateMillis) {
                        TimeUnit.MILLISECONDS.toDays(now - c.nextDueDateMillis)
                    } else 0L
                    urgencyWeight + (overdueDays * 25_000L) + c.installmentAmount.coerceAtMost(c.remainingBalance) / 100L
                }
            )
            .take(10)

        if (candidates.isEmpty()) {
            return BusinessAiResult.Success(
                data = AiCollectionRoutePlan(
                    routeSummary = "Belum ada kontrak aktif dengan sisa tagihan yang perlu ditagih hari ini.",
                    estimatedCollectableRupiah = 0L,
                    stops = emptyList()
                ),
                modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
            )
        }

        // Kelompokkan agar wilayah yang sama berdekatan setelah urutan prioritas utama
        val regionOrder = candidates.map { it.regionCode.ifBlank { "UMUM" } }.distinct()
        val ordered = candidates.sortedWith(
            compareBy<CreditContract>(
                {
                    when (it.dueUrgency()) {
                        DueUrgency.OVERDUE -> 0
                        DueUrgency.DUE_TODAY -> 1
                        else -> 2
                    }
                },
                { regionOrder.indexOf(it.regionCode.ifBlank { "UMUM" }) },
                { -it.installmentAmount.coerceAtMost(it.remainingBalance) }
            )
        )

        val windows = listOf("08:30–09:30", "09:30–10:30", "10:30–11:30", "13:00–14:00", "14:00–15:30", "15:30–17:00")
        var estTotal = 0L

        val stops = ordered.mapIndexed { idx, c ->
            val overdueDays = if (c.nextDueDateMillis > 0L && now > c.nextDueDateMillis) {
                TimeUnit.MILLISECONDS.toDays(now - c.nextDueDateMillis)
            } else 0L
            val dueNow = c.installmentAmount.coerceAtMost(c.remainingBalance)
            val badge = when {
                c.dueUrgency() == DueUrgency.OVERDUE && overdueDays >= 7L -> "KRITIS"
                c.dueUrgency() == DueUrgency.OVERDUE || c.dueUrgency() == DueUrgency.DUE_TODAY -> "TINGGI"
                else -> "NORMAL"
            }
            val prob = when (badge) {
                "KRITIS" -> 0.65
                "TINGGI" -> 0.85
                else -> 0.75
            }
            estTotal += (dueNow * prob).toLong()
            val addr = customersById[c.customerId]?.address?.take(45).orEmpty()
            val reg = c.regionCode.ifBlank { "Umum" }
            val reason = when (c.dueUrgency()) {
                DueUrgency.OVERDUE -> "Terlambat $overdueDays hari • Tagihan ${FormatUtils.formatRupiah(dueNow)} (Wilayah $reg)"
                DueUrgency.DUE_TODAY -> "Jatuh tempo hari ini • Tagihan ${FormatUtils.formatRupiah(dueNow)} (Wilayah $reg)"
                else -> "Jatuh tempo dekat • Wilayah $reg${if (addr.isNotBlank()) " ($addr)" else ""}"
            }
            val tip = when (badge) {
                "KRITIS" -> "Tanyakan kendala secara tenang, tawarkan cicilan sebagian atau opsi restrukturisasi jika perlu."
                "TINGGI" -> "Kirim pesan WA 30 menit sebelum tiba agar pelanggan menyiapkan uang tunai/transfer."
                else -> "Konfirmasi jadwal pembayaran lancar dan jaga hubungan baik untuk peluang repeat order."
            }
            AiCollectionRouteStop(
                creditId = c.id,
                priorityRank = idx + 1,
                priorityBadge = badge,
                reason = reason,
                suggestedVisitWindow = windows[idx % windows.size],
                approachTip = tip
            )
        }

        val overdueCnt = ordered.count { it.dueUrgency() == DueUrgency.OVERDUE }
        val summary = "Rute AI Offline Lokal menyusun ${stops.size} titik kunjungan prioritas ($overdueCnt menunggak) " +
            "yang dikelompokkan per wilayah agar hemat waktu, dengan estimasi tertagih ${FormatUtils.formatRupiah(OfflineAiConnectivity.roundToNearest(estTotal, 5_000L))}."

        return BusinessAiResult.Success(
            data = AiCollectionRoutePlan(
                routeSummary = summary,
                estimatedCollectableRupiah = OfflineAiConnectivity.roundToNearest(estTotal, 5_000L),
                stops = stops
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 7. AI Vision KTP OCR (100% On-Device Google ML Kit Offline)
    // =========================================================================
    suspend fun scanKtpWithMlKitOffline(bitmap: Bitmap): BusinessAiResult<AiKtpOcrResult> {
        val scan = MlKitDocumentScanner.scanFromBitmap(bitmap)
            .getOrElse { err ->
                return BusinessAiResult.Error("Gagal memindai KTP secara offline: ${err.localizedMessage ?: "coba foto ulang lebih jelas"}")
            }

        // Lengkapi alamat dengan RT/RW, Kel/Desa, Kecamatan bila terbaca di baris berikutnya
        val lines = scan.fullText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val enrichedAddress = buildString {
            val baseAddr = scan.detectedAddress.orEmpty()
            if (baseAddr.isNotBlank()) append(baseAddr)
            val extras = listOf("RT/RW", "KEL/DESA", "KECAMATAN")
            extras.forEach { label ->
                val matchLine = lines.firstOrNull { it.uppercase(Locale.ROOT).contains(label) }
                val value = matchLine?.substringAfter(":", "")?.trim().orEmpty()
                if (value.isNotBlank() && !this.toString().contains(value, ignoreCase = true)) {
                    if (isNotEmpty()) append(", ")
                    append(value)
                }
            }
        }

        val nik = scan.detectedNik.orEmpty()
        val name = scan.detectedName.orEmpty()
        val qualityWarn = when {
            nik.length < 16 && name.isBlank() -> "Foto KTP kurang jelas — pastikan seluruh kartu terlihat tajam dan tidak silau."
            nik.length < 16 -> "NIK 16 digit belum terbaca penuh oleh OCR offline, mohon periksa manual."
            else -> ""
        }
        val confidenceNote = "Dipindai langsung di HP (ML Kit Offline • ${scan.elapsedMs} md, ${scan.lineCount} baris teks)."

        return BusinessAiResult.Success(
            data = AiKtpOcrResult(
                nik = nik,
                fullName = name,
                address = enrichedAddress,
                confidenceNote = confidenceNote,
                qualityWarning = qualityWarn
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MLKIT_MODEL_LABEL
        )
    }

    // =========================================================================
    // 8. AI Restructuring Options (Offline Mathematical Optimizer)
    // =========================================================================
    fun generateRestructuringOptions(
        credit: CreditContract,
        storeName: String
    ): BusinessAiResult<AiRestructuringPlan> {
        val cleanStore = storeName.ifBlank { "BukuKredit" }
        val remaining = credit.remainingBalance.coerceAtLeast(1_000L)
        val remInstallments = (credit.totalInstallments - credit.paidInstallments).coerceAtLeast(1L)
        val unit = credit.frequencyEnum().unitLabel

        // Opsi 1: Perpanjang Tenor (+50%, minimal +2 angsuran)
        val extraTenor = maxOf(2L, ceil(remInstallments * 0.5).toLong())
        val opt1Tenor = remInstallments + extraTenor
        val opt1Installment = OfflineAiConnectivity.roundToNearest(ceil(remaining.toDouble() / opt1Tenor).toLong(), 5_000L)
            .coerceAtLeast(5_000L)

        // Opsi 2: Turunkan Cicilan 30%
        val targetLower = (credit.installmentAmount * 0.70).toLong().coerceAtLeast(5_000L)
        val opt2Installment = OfflineAiConnectivity.roundToNearest(targetLower, 5_000L).coerceAtLeast(5_000L)
        val opt2Tenor = ceil(remaining.toDouble() / opt2Installment.toDouble()).toLong().coerceAtLeast(remInstallments + 1L)

        // Opsi 3: Diskon Pelunasan Cepat 10%
        val discount = OfflineAiConnectivity.roundToNearest((remaining * 10L) / 100L, 5_000L)
        val netPayoff = (remaining - discount).coerceAtLeast(1_000L)

        val options = listOf(
            AiRestructuringOption(
                strategyCode = "PERPANJANG_TENOR",
                optionTitle = "Perpanjang Tenor +$extraTenor$unit",
                newRemainingInstallments = opt1Tenor,
                suggestedInstallmentRupiah = opt1Installment,
                discountRupiah = 0L,
                cashflowImpactNote = "Pokok sisa ${FormatUtils.formatRupiah(remaining)} tetap utuh 100% dengan cicilan lebih ringan.",
                whatsappOfferText = "Halo Bapak/Ibu ${credit.customerName}, dari $cleanStore. Untuk meringankan angsuran ${credit.productName}, kami bisa bantu perpanjang sisa tenor menjadi ${opt1Tenor}x dengan cicilan lebih ringan ${FormatUtils.formatRupiah(opt1Installment)}/$unit. Apakah opsi ini cocok untuk Bapak/Ibu?"
            ),
            AiRestructuringOption(
                strategyCode = "TURUNKAN_CICILAN",
                optionTitle = "Turunkan Cicilan ~30%",
                newRemainingInstallments = opt2Tenor,
                suggestedInstallmentRupiah = opt2Installment,
                discountRupiah = 0L,
                cashflowImpactNote = "Menjaga arus kas tetap mengalir lancar meski periode pelunasan bertambah menjadi ${opt2Tenor}x.",
                whatsappOfferText = "Halo Bapak/Ibu ${credit.customerName}, dari $cleanStore. Kami ingin menawarkan keringanan penurunan cicilan ${credit.productName} menjadi ${FormatUtils.formatRupiah(opt2Installment)}/$unit selama ${opt2Tenor}x agar pembayaran kembali lancar. Kabari kami ya jika berkenan."
            ),
            AiRestructuringOption(
                strategyCode = "DISKON_PELUNASAN",
                optionTitle = "Diskon Pelunasan Cepat 10%",
                newRemainingInstallments = 1L,
                suggestedInstallmentRupiah = netPayoff,
                discountRupiah = discount,
                cashflowImpactNote = "Mempercepat kas masuk sebesar ${FormatUtils.formatRupiah(netPayoff)} sekaligus menutup risiko macet.",
                whatsappOfferText = "Halo Bapak/Ibu ${credit.customerName}, dari $cleanStore. Khusus minggu ini kami berikan potongan pelunasan langsung ${FormatUtils.formatRupiah(discount)} untuk ${credit.productName}, sehingga cukup bayar ${FormatUtils.formatRupiah(netPayoff)} langsung LUNAS. Berminat mengambil program ini?"
            )
        )

        return BusinessAiResult.Success(
            data = AiRestructuringPlan(
                riskSummary = "Analisa Offline: Sisa tagihan ${credit.customerName} sebesar ${FormatUtils.formatRupiah(remaining)} ($remInstallments angsuran tersisa). Penyesuaian tenor atau diskon pelunasan cepat dapat mencegah kredit macet berkepanjangan.",
                recommendedStrategy = "Disarankan tawarkan Opsi 1 (Perpanjang Tenor) terlebih dahulu agar pokok piutang tetap utuh 100%.",
                options = options
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 9. AI Team & Region Evaluation (Offline)
    // =========================================================================
    fun evaluateTeamAndRegions(data: LedgerWorkspaceData): BusinessAiResult<AiTeamRegionReport> {
        val collectors = data.allStaffAccounts.filter { it.roleEnum() == WorkspaceRole.COLEKTOR && it.active }
        val activeCredits = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }

        val colEvals = if (collectors.isEmpty()) {
            val ovRatio = if (activeCredits.isNotEmpty()) data.overdueCount.toDouble() / activeCredits.size else 0.0
            val sc = (92 - (ovRatio * 55)).roundToInt().coerceIn(45, 98)
            listOf(
                AiCollectorEvaluation(
                    collectorName = "Tim Pengelola Utama",
                    score = sc,
                    statusBadge = if (sc >= 80) "UNGGUL" else if (sc >= 62) "STABIL" else "PERLU_BANTUAN",
                    strengthNote = "Mengelola ${activeCredits.size} kontrak aktif & ${data.paidOffCreditsCount} kontrak lunas.",
                    improvementTip = if (data.overdueCount > 0) "Fokuskan follow-up pada ${data.overdueCount} kontrak menunggak." else "Pertahankan disiplin jadwal penagihan."
                )
            )
        } else {
            collectors.map { col ->
                val assigned = data.credits.filter { it.assignedCollectorId == col.id }
                val active = assigned.filter { it.statusEnum() == CreditStatus.ACTIVE }
                val paidOff = assigned.count { it.statusEnum() == CreditStatus.PAID_OFF }
                val overdue = active.count { it.dueUrgency() == DueUrgency.OVERDUE }
                val ovRatio = if (active.isNotEmpty()) overdue.toDouble() / active.size else 0.0
                val sc = (85 + (paidOff * 2).coerceAtMost(12) - (ovRatio * 55).roundToInt()).coerceIn(35, 99)
                AiCollectorEvaluation(
                    collectorName = col.displayName.ifBlank { col.username },
                    score = sc,
                    statusBadge = when {
                        sc >= 82 -> "UNGGUL"
                        sc >= 62 -> "STABIL"
                        else -> "PERLU_BANTUAN"
                    },
                    strengthNote = "${active.size} kontrak aktif, $paidOff selesai lunas.",
                    improvementTip = if (overdue > 0) "Bantu penagihan $overdue kontrak telat agar rasio lancar meningkat." else "Siap menerima tambahan kontrak baru di wilayahnya."
                )
            }.sortedByDescending { it.score }
        }

        val regionsByCode = data.availableRegions.associateBy { it.effectiveCode() }
        val regInsights = activeCredits
            .groupBy { RegionCatalog.normalizeCode(it.regionCode) }
            .entries
            .take(10)
            .map { (code, list) ->
                val name = regionsByCode[code]?.displayName() ?: code.ifBlank { RegionCatalog.UNASSIGNED_LABEL }
                val overdue = list.count { it.dueUrgency() == DueUrgency.OVERDUE }
                val ovRatio = if (list.isNotEmpty()) overdue.toDouble() / list.size else 0.0
                val load = when {
                    ovRatio >= 0.30 || overdue >= 4 -> "BERISIKO"
                    list.size >= 15 -> "PADAT"
                    else -> "OPTIMAL"
                }
                AiRegionInsight(
                    regionName = name,
                    loadBadge = load,
                    summary = "${list.size} kontrak aktif ($overdue menunggak), sisa piutang ${FormatUtils.formatRupiah(list.sumOf { it.remainingBalance })}.",
                    actionTip = when (load) {
                        "BERISIKO" -> "Perketat DP untuk pengajuan baru di wilayah ini dan jadwalkan kunjungan khusus."
                        "PADAT" -> "Pertimbangkan pembagian sub-wilayah atau bantuan kolektor cadangan."
                        else -> "Wilayah sehat — cocok untuk ekspansi promosi pelanggan baru."
                    }
                )
            }

        val actions = buildList {
            val riskyRegs = regInsights.filter { it.loadBadge == "BERISIKO" }
            if (riskyRegs.isNotEmpty()) {
                add("Fokuskan supervisi pada wilayah berisiko: ${riskyRegs.joinToString { it.regionName }}.")
            }
            val needHelp = colEvals.filter { it.statusBadge == "PERLU_BANTUAN" }
            if (needHelp.isNotEmpty()) {
                add("Berikan pendampingan penagihan untuk ${needHelp.joinToString { it.collectorName }}.")
            }
            add("Lakukan rotasi atau pemerataan kontrak baru ke kolektor dengan rasio lancar tertinggi.")
        }

        return BusinessAiResult.Success(
            data = AiTeamRegionReport(
                executiveSummary = "Evaluasi AI Offline: ${activeCredits.size} kontrak aktif tersebar pada ${regInsights.size} wilayah dengan ${data.overdueCount} keterlambatan. Pemerataan beban kolektor dan prioritas wilayah berisiko akan mempercepat penagihan.",
                collectorEvaluations = colEvals,
                regionInsights = regInsights,
                rebalancingActions = actions
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 10. AI Catalog Pricing Optimizer (Offline)
    // =========================================================================
    fun optimizeCatalogPricing(data: LedgerWorkspaceData): BusinessAiResult<AiCatalogPricingReport> {
        val isHutang = data.appMode == AppOperatingMode.HUTANG_PIUTANG
        if (data.products.isEmpty()) {
            return BusinessAiResult.Success(
                data = AiCatalogPricingReport(
                    marketSummary = "Belum ada data katalog untuk dianalisa secara offline.",
                    productRecommendations = emptyList(),
                    pricingStrategyTips = listOf("Tambahkan produk/paket beserta harga modal & kredit di menu Katalog.")
                ),
                modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
            )
        }

        val creditsByProdId = data.credits.groupBy { it.productId }
        val creditsByProdName = data.credits.groupBy { it.productName.trim().lowercase(Locale.ROOT) }

        val recs = data.products.take(8).map { p ->
            val related = (creditsByProdId[p.id].orEmpty() + creditsByProdName[p.name.trim().lowercase(Locale.ROOT)].orEmpty())
                .distinctBy { it.id }
            val overdue = related.count { it.statusEnum() == CreditStatus.ACTIVE && it.dueUrgency() == DueUrgency.OVERDUE }
            val overdueRatio = if (related.isNotEmpty()) overdue.toDouble() / related.size else 0.0
            val price = if (p.defaultCreditPrice > 0L) p.defaultCreditPrice else p.cashPrice

            val safety = when {
                overdueRatio >= 0.30 || overdue >= 3 -> "BERISIKO"
                overdueRatio >= 0.15 || price >= 3_000_000L -> "WASPADA"
                else -> "AMAN"
            }
            val minDp = when (safety) {
                "BERISIKO" -> 30
                "WASPADA" -> 20
                else -> 15
            }
            val curMargin = p.creditMarginPercent.roundToInt().coerceIn(5, 60)
            val recMargin = when (safety) {
                "BERISIKO" -> maxOf(curMargin, 25).coerceAtMost(45)
                "WASPADA" -> maxOf(curMargin, 20).coerceAtMost(35)
                else -> if (curMargin < 15) 18 else curMargin
            }
            val freq = when {
                price <= 600_000L -> "HARIAN"
                price <= 2_500_000L -> "MINGGUAN"
                else -> "BULANAN"
            }
            AiCatalogProductAdvice(
                productName = p.name,
                safetyBadge = safety,
                recommendedMinDpPercent = minDp,
                recommendedMarginPercent = recMargin,
                safestFrequency = freq,
                rationale = if (related.isEmpty()) {
                    "Belum ada riwayat kredit; DP $minDp% & margin $recMargin% menjaga keamanan modal awal."
                } else {
                    "Dari ${related.size} transaksi ($overdue telat), pola $freq dengan DP minimal $minDp% paling aman."
                }
            )
        }

        return BusinessAiResult.Success(
            data = AiCatalogPricingReport(
                marketSummary = "Analisa Katalog Offline: Memeriksa ${data.products.size} ${if (isHutang) "paket pinjaman" else "produk katalog"}. Menyesuaikan DP minimal pada item bernilai tinggi akan menjaga rasio lancar tetap sehat.",
                productRecommendations = recs,
                pricingStrategyTips = listOf(
                    "Terapkan DP minimal 20–30% untuk barang elektronik atau nominal di atas Rp 2,5 juta.",
                    "Gunakan pola cicilan mingguan untuk nominal menengah agar arus kas berputar lebih cepat.",
                    "Berikan margin lebih kompetitif khusus pelanggan VIP/repeat order yang selalu bayar tepat waktu."
                )
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 11. AI Loyal Repeat Customers Finder (Offline)
    // =========================================================================
    fun findLoyalRepeatCustomers(data: LedgerWorkspaceData): BusinessAiResult<AiLoyaltyRepeatReport> {
        val storeName = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
        val creditsByCust = data.credits.groupBy { it.customerId }

        val opportunities = data.customers.mapNotNull { cust ->
            val list = creditsByCust[cust.id].orEmpty()
            if (list.isEmpty()) return@mapNotNull null
            val overdue = list.count { it.statusEnum() == CreditStatus.ACTIVE && it.dueUrgency() == DueUrgency.OVERDUE }
            if (overdue > 0) return@mapNotNull null

            val paidOff = list.count { it.statusEnum() == CreditStatus.PAID_OFF }
            val active = list.filter { it.statusEnum() == CreditStatus.ACTIVE }
            val maxVal = list.maxOfOrNull { it.totalPrice } ?: 500_000L
            val nearFinish = active.any { c ->
                c.totalInstallments > 0L && (c.paidInstallments.toDouble() / c.totalInstallments) >= 0.65
            }
            val badge = when {
                paidOff >= 2 -> "VIP"
                nearFinish && paidOff == 0 -> "HAMPIR_LUNAS"
                else -> "LOYAL"
            }
            val boost = when (badge) {
                "VIP" -> 1.30
                "LOYAL" -> 1.20
                else -> 1.15
            }
            val recLimit = OfflineAiConnectivity.roundToNearest((maxVal * boost).toLong(), 50_000L)
            val priority = paidOff * 100 + (if (nearFinish) 60 else 0) + list.sumOf { it.paidInstallments }.toInt()

            val angle = when (badge) {
                "VIP" -> "$paidOff kontrak lunas tanpa tunggakan — layak promo DP ringan & kenaikan limit."
                "HAMPIR_LUNAS" -> "Cicilan berjalan hampir selesai dengan rekam jejak lancar — tawarkan barang berikutnya."
                else -> "Pembayaran konsisten tanpa keterlambatan — potensial repeat order."
            }
            val waText = "Halo Bapak/Ibu ${cust.name}, terima kasih sudah menjadi pelanggan setia $storeName dengan riwayat pembayaran yang sangat lancar! " +
                "Khusus untuk Bapak/Ibu, kini tersedia fasilitas limit kredit hingga ${FormatUtils.formatRupiah(recLimit)} dengan proses cepat & syarat super mudah. " +
                "Kalau sedang butuh barang baru, kabari kami ya!"

            priority to AiLoyaltyOpportunity(
                customerId = cust.id,
                customerName = cust.name,
                loyaltyBadge = badge,
                recommendedLimitRupiah = recLimit,
                offerAngle = angle,
                whatsappOfferText = waText
            )
        }.sortedByDescending { it.first }.take(8).map { it.second }

        val summary = if (opportunities.isEmpty()) {
            "Analisa Offline: Belum ditemukan pelanggan dengan riwayat lancar atau hampir lunas untuk penawaran repeat order."
        } else {
            "Analisa Offline menemukan ${opportunities.size} pelanggan lancar (0 tunggakan) yang paling siap ditawari repeat order & kenaikan limit."
        }

        return BusinessAiResult.Success(
            data = AiLoyaltyRepeatReport(summary = summary, opportunities = opportunities),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 12. AI Custom Agreement Clause Drafter (Offline Legal Template Engine)
    // =========================================================================
    fun draftCustomAgreementClause(
        requestTopic: String,
        isHutangMode: Boolean
    ): BusinessAiResult<AiLegalClauseDraft> {
        val clean = requestTopic.trim()
        if (clean.isBlank()) {
            return BusinessAiResult.Error("Tuliskan topik pasal yang ingin dibuat terlebih dahulu.")
        }
        val lower = clean.lowercase(Locale.ROOT)
        val objek = if (isHutangMode) "dana pinjaman" else "objek barang kredit"

        val (title, body, explain) = when {
            lower.contains("denda") || lower.contains("telat") || lower.contains("terlambat") -> Triple(
                "PASAL TAMBAHAN — KETENTUAN KETERLAMBATAN & DENDA ANGSURAN",
                "(1) Apabila PIHAK KEDUA mengalami keterlambatan pembayaran angsuran melewati tanggal jatuh tempo yang disepakati, PIHAK KEDUA wajib memberitahukan alasan dan jadwal pembayaran pengganti kepada PIHAK PERTAMA selambat-lambatnya 2 (dua) hari kalender.\n" +
                    "(2) Terhadap keterlambatan yang melewati masa tenggang yang disepakati bersama, dapat dikenakan biaya administrasi keterlambatan secara wajar sesuai kesepakatan tertulis kedua belah pihak.\n" +
                    "(3) PIHAK PERTAMA dan PIHAK KEDUA sepakat mengutamakan musyawarah untuk penjadwalan ulang apabila terjadi kendala pembayaran yang sah.",
                "Pasal ini mengatur kewajiban kabar jika terlambat bayar, batas denda yang wajar, serta penyelesaian secara musyawarah."
            )
            lower.contains("tarik") || lower.contains("jaminan") || lower.contains("sita") || lower.contains("unit") -> Triple(
                "PASAL TAMBAHAN — PENGAWASAN JAMINAN & PENYELESAIAN WANPRESTASI",
                "(1) Selama kewajiban pembayaran belum lunas seluruhnya, PIHAK KEDUA wajib menjaga $objek dengan baik serta dilarang memindahtangankan, menggadaikan, atau menjual kepada pihak ketiga tanpa izin tertulis dari PIHAK PERTAMA.\n" +
                    "(2) Apabila PIHAK KEDUA menunggak berturut-turut dan tidak mengindahkan peringatan tertulis, kedua belah pihak sepakat melakukan penyelesaian musyawarah termasuk opsi penyerahan kembali objek jaminan secara sukarela sesuai ketentuan hukum perdata yang berlaku.\n" +
                    "(3) Setiap penyerahan kembali barang wajib dibuatkan berita acara serah terima yang ditandatangani kedua belah pihak dan saksi.",
                "Melindungi hak kedua pihak dengan melarang pengalihan barang sebelum lunas dan mengatur penyelesaian wanprestasi secara tertib dengan berita acara."
            )
            lower.contains("lunas") || lower.contains("cepat") || lower.contains("diskon") -> Triple(
                "PASAL TAMBAHAN — PELUNASAN DIPERCEPAT",
                "(1) PIHAK KEDUA berhak melunasi seluruh sisa kewajiban pembayaran lebih awal sebelum berakhirnya masa tenor yang diperjanjikan.\n" +
                    "(2) Atas pelunasan dipercepat tersebut, PIHAK PERTAMA dapat memberikan potongan biaya administrasi atau keringanan sesuai kebijakan yang disepakati kedua belah pihak pada saat pelunasan.\n" +
                    "(3) Setelah pelunasan diterima penuh, PIHAK PERTAMA wajib menerbitkan tanda bukti lunas resmi kepada PIHAK KEDUA.",
                "Memberikan hak kepada pelanggan untuk melunasi lebih cepat beserta bukti lunas resmi."
            )
            lower.contains("rusak") || lower.contains("hilang") || lower.contains("garansi") -> Triple(
                "PASAL TAMBAHAN — TANGGUNG JAWAB KERUSAKAN & KEHILANGAN",
                "(1) Terhitung sejak serah terima $objek ditandatangani, segala risiko kehilangan atau kerusakan akibat kelalaian penggunaan menjadi tanggung jawab PIHAK KEDUA dan tidak menghapus kewajiban angsuran.\n" +
                    "(2) Apabila terdapat garansi resmi pabrikan atau toko, klaim perbaikan mengikuti ketentuan kartu garansi yang berlaku dengan pendampingan bukti pembelian dari PIHAK PERTAMA.",
                "Menjelaskan tanggung jawab perawatan barang setelah serah terima dan hak klaim garansi resmi."
            )
            else -> Triple(
                "PASAL TAMBAHAN — ${clean.uppercase(Locale.ROOT).take(52)}",
                "(1) PIHAK PERTAMA dan PIHAK KEDUA secara sadar dan tanpa paksaan menyepakati ketentuan khusus mengenai: $clean.\n" +
                    "(2) Pelaksanaan ketentuan pada ayat (1) wajib dijalankan dengan itikad baik, transparan, dan saling menghormati hak serta kewajiban masing-masing pihak sebagaimana diatur dalam KUHPerdata.\n" +
                    "(3) Apabila timbul perbedaan penafsiran di kemudian hari, kedua belah pihak sepakat menyelesaikannya terlebih dahulu melalui musyawarah kekeluargaan dengan disaksikan para saksi.",
                "Pasal khusus mengenai \"$clean\" yang mengikat secara adil bagi kedua pihak sesuai prinsip musyawarah dan KUHPerdata."
            )
        }

        return BusinessAiResult.Success(
            data = AiLegalClauseDraft(
                clauseTitle = title,
                clauseBody = body,
                plainExplanation = "$explain (Disusun AI Offline Lokal)"
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // ---- Internal NLP helpers ----

    private fun findBestMatchingCredit(lowerCommand: String, activeCredits: List<CreditContract>): CreditContract? {
        if (activeCredits.isEmpty()) return null
        val cmdTokens = lowerCommand.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        var best: CreditContract? = null
        var bestScore = 0
        for (c in activeCredits) {
            val nameLower = c.customerName.trim().lowercase(Locale.ROOT)
            if (nameLower.length >= 3 && lowerCommand.contains(nameLower)) {
                return c
            }
            val nameTokens = nameLower.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
            val overlap = nameTokens.count { it in cmdTokens }
            if (overlap > bestScore) {
                bestScore = overlap
                best = c
            }
        }
        return if (bestScore > 0) best else null
    }

    private fun extractCustomerHintFromCommand(raw: String): String {
        val stopWords = setOf(
            "catat", "bayar", "cicilan", "angsuran", "terima", "uang", "setor", "tunai",
            "transfer", "qris", "rp", "ribu", "rb", "juta", "jt", "dari", "atas", "nama",
            "cek", "sisa", "tagihan", "pelanggan", "ibu", "bapak", "pak", "bu", "mas", "mbak"
        )
        val tokens = raw.split(Regex("\\s+"))
            .map { it.trim(',', '.', ':', ';', '!', '?') }
            .filter { token ->
                val l = token.lowercase(Locale.ROOT)
                token.length >= 2 && l !in stopWords && token.none { it.isDigit() }
            }
        return tokens.take(2).joinToString(" ")
    }
}
