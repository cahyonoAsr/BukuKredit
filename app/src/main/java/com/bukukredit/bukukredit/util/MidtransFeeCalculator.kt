package com.bukukredit.bukukredit.util

import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.MidtransChannel
import com.bukukredit.bukukredit.data.model.PaymentMethod

data class MidtransGrossUpBreakdown(
    val netAmount: Long,
    val baseFeeAmount: Long,
    val vatAmount: Long,
    val totalFeeAmount: Long,
    val grossAmount: Long,
    val formulaLabel: String,
    val feeDetailLabel: String
) {
    val hasFee: Boolean get() = totalFeeAmount > 0L
}

/**
 * Official Midtrans Indonesia gross-up fee calculator so the merchant receives the exact [netAmount].
 *
 * Official Midtrans pricing reference (midtrans.com):
 * - Virtual Account (BCA, BNI, BRI, Permata, Mandiri Bill): Rp 4.000 flat + PPN 11% (Rp 440) = Rp 4.440
 *   Gross-Up Formula: Gross = Net + 4.440
 * - QRIS: 0.7% MDR (inclusive of PPN)
 *   Reverse Gross-Up Formula: Gross = ceil(Net / (1 - 0.007)) = ceil(Net / 0.993)
 * - GoPay (fallback only): 2.0% MDR (inclusive of PPN)
 *   Reverse Gross-Up Formula: Gross = ceil(Net / (1 - 0.02)) = ceil(Net / 0.98)
 * - Tunai (Cash): Rp 0 (no gross-up applied)
 */
object MidtransFeeCalculator {
    const val VA_BASE_FEE_RP: Long = 4_000L
    const val VAT_PERCENT: Int = 11
    const val VA_VAT_RP: Long = 440L
    const val VA_TOTAL_FEE_RP: Long = VA_BASE_FEE_RP + VA_VAT_RP // 4.440

    const val QRIS_MDR_PER_MILLE: Long = 7L // 0.7% (7 / 1000)
    const val GOPAY_MDR_PERCENT: Long = 2L  // 2.0% (2 / 100)

    private val INTERNAL_META_REGEX = Regex("\\s*\\[NET:(\\d+)\\|FEE:(\\d+)]")

    fun calculate(
        netAmount: Long,
        paymentMethod: PaymentMethod,
        channel: MidtransChannel,
        isGopayFallback: Boolean = false
    ): MidtransGrossUpBreakdown {
        val safeNet = netAmount.coerceAtLeast(0L)
        if (safeNet == 0L || paymentMethod == PaymentMethod.TUNAI) {
            return MidtransGrossUpBreakdown(
                netAmount = safeNet,
                baseFeeAmount = 0L,
                vatAmount = 0L,
                totalFeeAmount = 0L,
                grossAmount = safeNet,
                formulaLabel = "Tunai • Tanpa biaya admin",
                feeDetailLabel = "Rp 0"
            )
        }

        val isQris = paymentMethod == PaymentMethod.QRIS || channel == MidtransChannel.QRIS
        if (isQris) {
            return if (isGopayFallback) {
                // Reverse gross-up 2% MDR (PPN inclusive): ceil(Net / 0.98)
                var gross = (safeNet * 100L + 97L) / 98L
                while (gross - ((gross * GOPAY_MDR_PERCENT + 99L) / 100L) < safeNet) {
                    gross++
                }
                val fee = (gross - safeNet).coerceAtLeast(0L)
                MidtransGrossUpBreakdown(
                    netAmount = safeNet,
                    baseFeeAmount = fee,
                    vatAmount = 0L,
                    totalFeeAmount = fee,
                    grossAmount = gross,
                    formulaLabel = "Gross-Up GoPay 2% (termasuk PPN): Net ÷ 0,98",
                    feeDetailLabel = "MDR GoPay 2% (inc. PPN)"
                )
            } else {
                // Reverse gross-up 0.7% MDR (PPN inclusive): ceil(Net / (1 - 0.007)) = ceil(Net / 0.993)
                var gross = (safeNet * 1_000L + 992L) / 993L
                while (gross - ((gross * QRIS_MDR_PER_MILLE + 999L) / 1_000L) < safeNet) {
                    gross++
                }
                val fee = (gross - safeNet).coerceAtLeast(0L)
                MidtransGrossUpBreakdown(
                    netAmount = safeNet,
                    baseFeeAmount = fee,
                    vatAmount = 0L,
                    totalFeeAmount = fee,
                    grossAmount = gross,
                    formulaLabel = "Gross-Up QRIS 0,7% (termasuk PPN): Net ÷ 0,993",
                    feeDetailLabel = "MDR QRIS 0,7% (inc. PPN)"
                )
            }
        }

        // Virtual Account (BCA / BNI / BRI / Permata / Mandiri Bill): Rp 4.000 + PPN 11% (Rp 440) = Rp 4.440
        val gross = safeNet + VA_TOTAL_FEE_RP
        return MidtransGrossUpBreakdown(
            netAmount = safeNet,
            baseFeeAmount = VA_BASE_FEE_RP,
            vatAmount = VA_VAT_RP,
            totalFeeAmount = VA_TOTAL_FEE_RP,
            grossAmount = gross,
            formulaLabel = "Gross-Up VA: Net + Rp 4.000 + PPN 11% (Rp 440)",
            feeDetailLabel = "VA Rp 4.000 + PPN 11% (Rp 440)"
        )
    }

    /**
     * Embeds `[NET:<net>|FEE:<fee>]` inside `notes` (within 200-char Firestore limit)
     * so deployed Firestore rules remain 100% compatible without extra document fields.
     */
    fun appendGrossUpMetadata(userNotes: String, netAmount: Long, feeAmount: Long): String {
        val clean = stripInternalTags(userNotes)
        if (netAmount <= 0L || feeAmount <= 0L) return clean.take(200)
        val tag = "[NET:$netAmount|FEE:$feeAmount]"
        val maxPrefix = (200 - tag.length - 1).coerceAtLeast(0)
        return if (clean.isEmpty()) {
            tag.take(200)
        } else {
            "${clean.take(maxPrefix)} $tag".trim().take(200)
        }
    }

    fun extractNetAmount(notes: String, grossAmount: Long): Long {
        val match = INTERNAL_META_REGEX.find(notes)
        val parsedNet = match?.groupValues?.getOrNull(1)?.toLongOrNull()
        if (parsedNet != null && parsedNet in 1L..grossAmount) {
            return parsedNet
        }
        return grossAmount.coerceAtLeast(0L)
    }

    fun stripInternalTags(notes: String): String {
        return notes.replace(INTERNAL_META_REGEX, "").trim()
    }

    fun formatReceiptSettlementNote(
        userNotes: String,
        channelLabel: String,
        netAmount: Long,
        adminFeeAmount: Long
    ): String {
        val clean = stripInternalTags(userNotes)
        val feeSuffix = if (adminFeeAmount > 0L) {
            "Bersih ${FormatUtils.formatRupiah(netAmount)} + Admin Midtrans ${FormatUtils.formatRupiah(adminFeeAmount)}"
        } else {
            "Midtrans $channelLabel"
        }
        return if (clean.isBlank()) {
            "Midtrans $channelLabel • $feeSuffix".take(200)
        } else {
            "$clean ($feeSuffix)".take(200)
        }
    }
}
