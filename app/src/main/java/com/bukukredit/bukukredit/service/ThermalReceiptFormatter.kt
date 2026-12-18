package com.bukukredit.bukukredit.service

import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptElementId
import com.bukukredit.bukukredit.data.preferences.ReceiptElementSection
import java.io.ByteArrayOutputStream

data class ThermalFormatOptions(
    val paperWidth: PrinterPaperWidth = PrinterPaperWidth.MM_58,
    val autoCutPaper: Boolean = false,
    val copies: Int = 1,
    val receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences()
) {
    val clampedCopies: Int get() = copies.coerceIn(1, 2)
}

/**
 * Pure-Kotlin ESC/POS and plain-text receipt formatter for 58mm (32-col) and 80mm (48-col)
 * Bluetooth thermal printers. Supports both Kredit Barang and Hutang Piutang operating modes.
 */
object ThermalReceiptFormatter {

    // Standard ESC/POS command constants
    private val CMD_INIT = byteArrayOf(0x1B, 0x40)
    private val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val CMD_DOUBLE_HEIGHT_ON = byteArrayOf(0x1D, 0x21, 0x01)
    private val CMD_TEXT_NORMAL = byteArrayOf(0x1D, 0x21, 0x00)
    private val CMD_PARTIAL_CUT = byteArrayOf(0x1D, 0x56, 0x42, 0x00)

    private val LEGACY_AUTO_INSTALLMENT_NOTE_REGEX =
        Regex("^(Pelunasan\\s+)?(Cicilan|Angsuran\\s+hutang)\\s+ke-\\d+$", RegexOption.IGNORE_CASE)

    fun isHutangReceipt(entry: CashflowEntry, relatedCredit: CreditContract?): Boolean {
        return entry.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG ||
            entry.receiptNumber.startsWith("HP-", ignoreCase = true) ||
            relatedCredit?.isHutang() == true
    }

    /**
     * Resolves the receipt "Catatan" text:
     * - For credit / hutang receipts, displays "Harus Lunas: <tanggal jatuh tempo akhir>"
     *   (replacing legacy "(Cicilan ke-...)" / "(Angsuran hutang ke-...)" notes).
     * - Preserves any custom user note alongside Harus Lunas if present.
     * - For non-credit cashflow entries, returns entry.notes.
     */
    fun resolveReceiptNoteDisplay(
        entry: CashflowEntry,
        relatedCredit: CreditContract? = null
    ): String {
        val rawNotes = entry.notes.trim()
        if (entry.creditId.isBlank()) return rawNotes

        val resolvedFinalDueMillis = when {
            entry.finalDueDateMillis > 0L -> entry.finalDueDateMillis
            relatedCredit != null -> relatedCredit.effectiveFinalDueDateMillis()
            else -> 0L
        }
        val customNote = if (LEGACY_AUTO_INSTALLMENT_NOTE_REGEX.matches(rawNotes)) "" else rawNotes
        val parts = mutableListOf<String>()
        if (resolvedFinalDueMillis > 0L) {
            parts.add("Harus Lunas ${FormatUtils.formatDate(resolvedFinalDueMillis)}")
        }
        if (customNote.isNotBlank()) {
            parts.add(customNote)
        }
        return parts.joinToString(" • ")
    }

    fun sanitizeAscii(raw: String): String = raw
        .replace("\u00A0", " ")
        .replace("•", "-")
        .replace("—", "-")
        .replace("–", "-")
        .replace("“", "\"")
        .replace("”", "\"")
        .replace("‘", "'")
        .replace("’", "'")
        .map { if (it.code in 32..126) it else ' ' }
        .joinToString("")
        .trimEnd()

    fun wrapLines(raw: String, maxCols: Int): List<String> {
        val clean = sanitizeAscii(raw).trim()
        if (clean.isEmpty() || maxCols <= 0) return emptyList()
        val result = mutableListOf<String>()
        var start = 0
        while (start < clean.length) {
            val end = (start + maxCols).coerceAtMost(clean.length)
            if (end == clean.length) {
                result.add(clean.substring(start))
                break
            }
            val spaceIdx = clean.lastIndexOf(' ', end)
            val splitAt = if (spaceIdx > start) spaceIdx else end
            result.add(clean.substring(start, splitAt).trim())
            start = if (spaceIdx > start) splitAt + 1 else splitAt
        }
        return result
    }

    fun formatTwoColumn(left: String, right: String, maxCols: Int): List<String> {
        val l = sanitizeAscii(left)
        val r = sanitizeAscii(right)
        return if (l.length + 1 + r.length <= maxCols) {
            val spaces = (maxCols - l.length - r.length).coerceAtLeast(1)
            listOf(l + " ".repeat(spaces) + r)
        } else {
            val pad = (maxCols - r.length).coerceAtLeast(0)
            listOf(l.take(maxCols), " ".repeat(pad) + r.take(maxCols))
        }
    }

    fun buildPlainTextReceipt(
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract? = null,
        nextDueDateMillis: Long = entry.nextDueDateMillis,
        receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences()
    ): String {
        val isHutang = isHutangReceipt(entry, relatedCredit)
        val storeName = profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
        val storePhone = profile?.storePhone.orEmpty()
        val storeAddr = profile?.storeAddress.orEmpty()
        val dividerChar = when (receiptPrefs.dividerStyle) {
            ReceiptDividerStyle.DASHED -> "-"
            ReceiptDividerStyle.SOLID -> "_"
            ReceiptDividerStyle.DOUBLE -> "="
        }
        val divider = dividerChar.repeat(32)
        val doubleDivider = "=".repeat(32)

        val sb = StringBuilder()
        val hasHeader = receiptPrefs.isElementVisible(ReceiptElementId.STORE_NAME) ||
            (receiptPrefs.isElementVisible(ReceiptElementId.STORE_PHONE) && storePhone.isNotBlank()) ||
            (receiptPrefs.isElementVisible(ReceiptElementId.STORE_ADDRESS) && storeAddr.isNotBlank())
        if (hasHeader) {
            sb.appendLine(doubleDivider)
            if (receiptPrefs.isElementVisible(ReceiptElementId.STORE_NAME)) {
                sb.appendLine(storeName.uppercase())
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.STORE_PHONE) && storePhone.isNotBlank()) {
                sb.appendLine("Telp: $storePhone")
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.STORE_ADDRESS) && storeAddr.isNotBlank()) {
                sb.appendLine(storeAddr)
            }
            sb.appendLine(doubleDivider)
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.RECEIPT_NUMBER)) {
            sb.appendLine("No. Kwitansi : ${entry.receiptNumber}")
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.DATE)) {
            sb.appendLine("Tanggal      : ${FormatUtils.formatDateTime(entry.paidAtMillis)}")
        }
        val entryKindLabel = when {
            isHutang && entry.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
            isHutang && entry.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal"
            else -> entry.entryTypeEnum().labelId
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.ENTRY_TYPE)) {
            sb.appendLine("Jenis        : $entryKindLabel")
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.CUSTOMER) && entry.customerName.isNotBlank()) {
            sb.appendLine("${if (isHutang) "Debitur     " else "Pelanggan   "} : ${entry.customerName}")
            if (entry.customerPaymentCode.isNotBlank()) {
                sb.appendLine("Kode Bayar   : ${entry.customerPaymentCode}")
            }
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.ITEM_NAME) && entry.productName.isNotBlank()) {
            sb.appendLine("${if (isHutang) "Pinjaman    " else "Barang/Ket  "} : ${entry.productName}")
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.INSTALLMENT_PROGRESS) &&
            entry.entryTypeEnum() == EntryType.INSTALLMENT &&
            entry.totalInstallments > 0
        ) {
            sb.appendLine(
                "${if (isHutang) "Angsuran Ke " else "Cicilan Ke  "} : ${entry.installmentNumber} / ${entry.totalInstallments}"
            )
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.PAYMENT_METHOD)) {
            sb.appendLine("Metode       : ${entry.paymentMethodEnum().labelId}")
            if (entry.midtransOrderId.isNotBlank()) {
                sb.appendLine("Ref. Midtrans: ${entry.midtransOrderId}")
            }
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.OFFICER) && entry.recordedByName.isNotBlank()) {
            sb.appendLine("Petugas      : ${entry.recordedByName}")
        }

        val hasAnyBillingVisible = entry.creditId.isNotBlank() && relatedCredit != null &&
            receiptPrefs.hasAnyVisibleInSection(ReceiptElementSection.BILLING)
        if (hasAnyBillingVisible && relatedCredit != null) {
            val totalPaidToHere = (relatedCredit.totalPrice - entry.remainingAfterPayment)
                .coerceIn(0L, relatedCredit.totalPrice)
            sb.appendLine(divider)
            if (receiptPrefs.isElementVisible(ReceiptElementId.BILLING_HEADER)) {
                sb.appendLine(if (isHutang) "DETAIL TAGIHAN HUTANG PIUTANG" else "DETAIL TAGIHAN KREDIT")
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.TOTAL_CREDIT)) {
                sb.appendLine(
                    "${if (isHutang) "Total Pinjam" else "Total Kredit"} : ${FormatUtils.formatRupiah(relatedCredit.totalPrice)}"
                )
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.DOWN_PAYMENT) && relatedCredit.downPayment > 0L) {
                sb.appendLine(
                    "${if (isHutang) "Bayar Awal  " else "Uang Muka/DP"} : ${FormatUtils.formatRupiah(relatedCredit.downPayment)}"
                )
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.PRINCIPAL)) {
                sb.appendLine(
                    "${if (isHutang) "Pokok Piutng" else "Pokok Kredit"} : ${FormatUtils.formatRupiah(relatedCredit.principalFinanced)}"
                )
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.INSTALLMENT_AMOUNT)) {
                sb.appendLine(
                    "Angsuran     : ${FormatUtils.formatRupiah(relatedCredit.installmentAmount)} / ${relatedCredit.frequencyEnum().unitLabel}"
                )
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.TOTAL_PAID)) {
                sb.appendLine("Total Masuk  : ${FormatUtils.formatRupiah(totalPaidToHere)}")
            }
        }

        val hasPaymentSection = receiptPrefs.isElementVisible(ReceiptElementId.PAID_AMOUNT) ||
            (entry.creditId.isNotBlank() && (
                receiptPrefs.isElementVisible(ReceiptElementId.REMAINING_BALANCE) ||
                    receiptPrefs.isElementVisible(ReceiptElementId.REMAINING_INSTALLMENTS) ||
                    receiptPrefs.isElementVisible(ReceiptElementId.NEXT_DUE_DATE)
                ))
        if (hasPaymentSection) {
            sb.appendLine(divider)
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.PAID_AMOUNT)) {
            sb.appendLine("DIBAYAR SKRG : ${FormatUtils.formatRupiah(entry.amount)}")
        }
        if (entry.creditId.isNotBlank()) {
            val isPaidOff = entry.remainingAfterPayment == 0L
            if (receiptPrefs.isElementVisible(ReceiptElementId.REMAINING_BALANCE)) {
                val statusText = if (isPaidOff) "LUNAS (Rp 0)" else FormatUtils.formatRupiah(entry.remainingAfterPayment)
                sb.appendLine("${if (isHutang) "SISA HUTANG " else "SISA SALDO  "} : $statusText")
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.REMAINING_INSTALLMENTS) &&
                entry.entryTypeEnum() == EntryType.INSTALLMENT &&
                entry.totalInstallments > 0
            ) {
                val remainingCount = (entry.totalInstallments - entry.installmentNumber).coerceAtLeast(0L)
                sb.appendLine(
                    "${if (isHutang) "SISA ANGSUR " else "SISA CICILAN"} : ${if (isPaidOff) "0x (Lunas)" else "${remainingCount}x lagi"}"
                )
            }
            if (receiptPrefs.isElementVisible(ReceiptElementId.NEXT_DUE_DATE)) {
                val dueText = when {
                    isPaidOff -> "Lunas"
                    nextDueDateMillis > 0L -> FormatUtils.formatDate(nextDueDateMillis)
                    else -> "-"
                }
                sb.appendLine("Tagihan Berikutnya : $dueText")
            }
        }
        val resolvedNote = resolveReceiptNoteDisplay(entry, relatedCredit)
        if (receiptPrefs.isElementVisible(ReceiptElementId.NOTES) && resolvedNote.isNotBlank()) {
            sb.appendLine("Catatan      : $resolvedNote")
        }
        if (receiptPrefs.isElementVisible(ReceiptElementId.FOOTER_NOTE)) {
            val footerNote = profile?.receiptFooterNote?.takeIf { it.isNotBlank() }
                ?: "Simpan kwitansi digital ini sebagai bukti yang sah"
            sb.appendLine(doubleDivider)
            sb.appendLine("Terima kasih atas kepercayaan Anda")
            sb.appendLine(footerNote)
        }
        return sb.toString()
    }

    fun buildEscPosReceipt(
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract? = null,
        nextDueDateMillis: Long = entry.nextDueDateMillis,
        options: ThermalFormatOptions = ThermalFormatOptions()
    ): ByteArray {
        val totalCopies = options.clampedCopies
        val out = ByteArrayOutputStream()
        for (copyIndex in 1..totalCopies) {
            val copyBadge = if (totalCopies > 1) {
                if (copyIndex == 1) "[SALINAN PELANGGAN 1/2]" else "[ARSIP USAHA 2/2]"
            } else {
                null
            }
            out.write(
                buildSingleEscPosCopy(
                    entry = entry,
                    profile = profile,
                    relatedCredit = relatedCredit,
                    nextDueDateMillis = nextDueDateMillis,
                    options = options,
                    copyBadge = copyBadge
                )
            )
        }
        return out.toByteArray()
    }

    private fun buildSingleEscPosCopy(
        entry: CashflowEntry,
        profile: UserProfile?,
        relatedCredit: CreditContract?,
        nextDueDateMillis: Long,
        options: ThermalFormatOptions,
        copyBadge: String?
    ): ByteArray {
        val maxCols = options.paperWidth.columns
        val prefs = options.receiptPrefs
        val isHutang = isHutangReceipt(entry, relatedCredit)
        val out = ByteArrayOutputStream()

        fun raw(bytes: ByteArray) = out.write(bytes)
        fun feed(lines: Int) {
            out.write(0x1B)
            out.write(0x64)
            out.write(lines.coerceIn(1, 8))
        }
        fun line(text: String) {
            out.write((sanitizeAscii(text) + "\n").toByteArray(Charsets.US_ASCII))
        }
        fun wrapped(text: String) {
            wrapLines(text, maxCols).forEach { line(it) }
        }
        fun twoCol(left: String, right: String) {
            formatTwoColumn(left, right, maxCols).forEach { line(it) }
        }

        val dividerChar = when (prefs.dividerStyle) {
            ReceiptDividerStyle.DASHED -> "-"
            ReceiptDividerStyle.SOLID -> "_"
            ReceiptDividerStyle.DOUBLE -> "="
        }
        val divider = dividerChar.repeat(maxCols)
        val doubleDivider = "=".repeat(maxCols)
        val storeName = profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
        val storePhone = profile?.storePhone.orEmpty()
        val storeAddr = profile?.storeAddress.orEmpty()

        // Initialize printer hardware
        raw(CMD_INIT)

        // Centered Store Header with double-height bold title
        raw(CMD_ALIGN_CENTER)
        val hasEscHeader = prefs.isElementVisible(ReceiptElementId.STORE_NAME) ||
            (prefs.isElementVisible(ReceiptElementId.STORE_PHONE) && storePhone.isNotBlank()) ||
            (prefs.isElementVisible(ReceiptElementId.STORE_ADDRESS) && storeAddr.isNotBlank())
        if (prefs.isElementVisible(ReceiptElementId.STORE_NAME)) {
            raw(CMD_BOLD_ON)
            raw(CMD_DOUBLE_HEIGHT_ON)
            wrapped(storeName.uppercase())
            raw(CMD_TEXT_NORMAL)
            raw(CMD_BOLD_OFF)
        }
        if (prefs.isElementVisible(ReceiptElementId.STORE_PHONE) && storePhone.isNotBlank()) {
            wrapped("Telp: $storePhone")
        }
        if (prefs.isElementVisible(ReceiptElementId.STORE_ADDRESS) && storeAddr.isNotBlank()) {
            wrapped(storeAddr)
        }
        if (isHutang && prefs.isElementVisible(ReceiptElementId.STORE_NAME)) {
            line("KWITANSI HUTANG PIUTANG")
        }
        if (hasEscHeader) {
            line(doubleDivider)
        }

        // Transaction Info
        raw(CMD_ALIGN_LEFT)
        if (prefs.isElementVisible(ReceiptElementId.RECEIPT_NUMBER)) {
            twoCol("No. Struk:", entry.receiptNumber)
        }
        if (prefs.isElementVisible(ReceiptElementId.DATE)) {
            twoCol("Tanggal:", FormatUtils.formatDateTime(entry.paidAtMillis))
        }
        val entryKindLabel = when {
            isHutang && entry.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
            isHutang && entry.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal"
            else -> entry.entryTypeEnum().labelId
        }
        if (prefs.isElementVisible(ReceiptElementId.ENTRY_TYPE)) {
            twoCol("Jenis:", entryKindLabel)
        }
        if (prefs.isElementVisible(ReceiptElementId.CUSTOMER) && entry.customerName.isNotBlank()) {
            twoCol(if (isHutang) "Debitur:" else "Pelanggan:", entry.customerName)
            if (entry.customerPaymentCode.isNotBlank()) {
                twoCol("Kode Bayar:", entry.customerPaymentCode)
            }
        }
        if (prefs.isElementVisible(ReceiptElementId.ITEM_NAME) && entry.productName.isNotBlank()) {
            wrapped("${if (isHutang) "Pinjaman" else "Barang"}: ${entry.productName}")
        }
        if (prefs.isElementVisible(ReceiptElementId.INSTALLMENT_PROGRESS) &&
            entry.entryTypeEnum() == EntryType.INSTALLMENT &&
            entry.totalInstallments > 0
        ) {
            twoCol(
                if (isHutang) "Angsuran:" else "Cicilan:",
                "Ke-${entry.installmentNumber} / ${entry.totalInstallments}"
            )
        }
        if (prefs.isElementVisible(ReceiptElementId.PAYMENT_METHOD)) {
            twoCol("Metode:", entry.paymentMethodEnum().labelId)
            if (entry.midtransOrderId.isNotBlank()) {
                wrapped("Ref Midtrans: ${entry.midtransOrderId}")
            }
        }
        if (prefs.isElementVisible(ReceiptElementId.OFFICER) && entry.recordedByName.isNotBlank()) {
            twoCol("Petugas:", entry.recordedByName)
        }

        // Billing Summary from Contract
        if (prefs.hasAnyVisibleInSection(ReceiptElementSection.BILLING) &&
            entry.creditId.isNotBlank() &&
            relatedCredit != null
        ) {
            val totalPaidToHere = (relatedCredit.totalPrice - entry.remainingAfterPayment)
                .coerceIn(0L, relatedCredit.totalPrice)
            line(divider)
            if (prefs.isElementVisible(ReceiptElementId.BILLING_HEADER)) {
                raw(CMD_BOLD_ON)
                line(if (isHutang) "DETAIL TAGIHAN HUTANG" else "DETAIL TAGIHAN KREDIT")
                raw(CMD_BOLD_OFF)
            }
            if (prefs.isElementVisible(ReceiptElementId.TOTAL_CREDIT)) {
                twoCol(
                    if (isHutang) "Total Pinjam:" else "Total Kredit:",
                    FormatUtils.formatRupiah(relatedCredit.totalPrice)
                )
            }
            if (prefs.isElementVisible(ReceiptElementId.DOWN_PAYMENT) && relatedCredit.downPayment > 0L) {
                twoCol(
                    if (isHutang) "Bayar Awal:" else "Uang Muka/DP:",
                    FormatUtils.formatRupiah(relatedCredit.downPayment)
                )
            }
            if (prefs.isElementVisible(ReceiptElementId.PRINCIPAL)) {
                twoCol(
                    if (isHutang) "Pokok Piutang:" else "Pokok Kredit:",
                    FormatUtils.formatRupiah(relatedCredit.principalFinanced)
                )
            }
            if (prefs.isElementVisible(ReceiptElementId.INSTALLMENT_AMOUNT)) {
                twoCol(
                    "Angsuran:",
                    "${FormatUtils.formatRupiah(relatedCredit.installmentAmount)}/${relatedCredit.frequencyEnum().unitLabel}"
                )
            }
            if (prefs.isElementVisible(ReceiptElementId.TOTAL_PAID)) {
                twoCol("Total Masuk:", FormatUtils.formatRupiah(totalPaidToHere))
            }
        }

        val hasEscPayment = prefs.isElementVisible(ReceiptElementId.PAID_AMOUNT) ||
            (entry.creditId.isNotBlank() && (
                prefs.isElementVisible(ReceiptElementId.REMAINING_BALANCE) ||
                    prefs.isElementVisible(ReceiptElementId.REMAINING_INSTALLMENTS) ||
                    prefs.isElementVisible(ReceiptElementId.NEXT_DUE_DATE)
                ))
        if (hasEscPayment) {
            line(divider)
        }
        // Highlighted Payment, Balance & Due Date
        raw(CMD_BOLD_ON)
        if (prefs.isElementVisible(ReceiptElementId.PAID_AMOUNT)) {
            raw(CMD_DOUBLE_HEIGHT_ON)
            twoCol("DIBAYAR:", FormatUtils.formatRupiah(entry.amount))
            raw(CMD_TEXT_NORMAL)
        }

        if (entry.creditId.isNotBlank()) {
            val isPaidOff = entry.remainingAfterPayment == 0L
            if (prefs.isElementVisible(ReceiptElementId.REMAINING_BALANCE)) {
                val rem = if (isPaidOff) "LUNAS (Rp 0)" else FormatUtils.formatRupiah(entry.remainingAfterPayment)
                twoCol(if (isHutang) "SISA HUTANG:" else "SISA SALDO:", rem)
            }
            if (prefs.isElementVisible(ReceiptElementId.REMAINING_INSTALLMENTS) &&
                entry.entryTypeEnum() == EntryType.INSTALLMENT &&
                entry.totalInstallments > 0
            ) {
                val remainingCount = (entry.totalInstallments - entry.installmentNumber).coerceAtLeast(0L)
                twoCol(
                    if (isHutang) "SISA ANGSUR:" else "SISA TENOR:",
                    if (isPaidOff) "0x (Lunas)" else "${remainingCount}x lagi"
                )
            }
            if (prefs.isElementVisible(ReceiptElementId.NEXT_DUE_DATE)) {
                val dueText = when {
                    isPaidOff -> "Lunas"
                    nextDueDateMillis > 0L -> FormatUtils.formatDate(nextDueDateMillis)
                    else -> "-"
                }
                twoCol("Tagihan Berikutnya:", dueText)
            }
        }
        raw(CMD_BOLD_OFF)

        val resolvedNoteEsc = resolveReceiptNoteDisplay(entry, relatedCredit)
        if (prefs.isElementVisible(ReceiptElementId.NOTES) && resolvedNoteEsc.isNotBlank()) {
            line(divider)
            wrapped("Catatan: $resolvedNoteEsc")
        }
        line(doubleDivider)

        // Footer
        raw(CMD_ALIGN_CENTER)
        if (prefs.isElementVisible(ReceiptElementId.FOOTER_NOTE)) {
            val footerNote = profile?.receiptFooterNote?.takeIf { it.isNotBlank() }
                ?: "Simpan kwitansi digital ini sebagai bukti yang sah"
            line("Terima Kasih")
            wrapped(footerNote)
        }
        if (!copyBadge.isNullOrBlank()) {
            line(copyBadge)
        }

        feed(4)
        if (options.autoCutPaper) {
            raw(CMD_PARTIAL_CUT)
        }
        return out.toByteArray()
    }

    fun buildEscPosTestPage(
        profile: UserProfile?,
        options: ThermalFormatOptions = ThermalFormatOptions(),
        timestampMillis: Long = System.currentTimeMillis()
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val cols = options.paperWidth.columns
        val divider = "-".repeat(cols)
        val storeName = sanitizeAscii(profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit").uppercase()

        fun raw(bytes: ByteArray) = out.write(bytes)
        fun line(s: String) = out.write((sanitizeAscii(s) + "\n").toByteArray(Charsets.US_ASCII))

        raw(CMD_INIT)
        raw(CMD_ALIGN_CENTER)
        raw(CMD_BOLD_ON)
        raw(CMD_DOUBLE_HEIGHT_ON)
        line(storeName.take(cols))
        raw(CMD_TEXT_NORMAL)
        raw(CMD_BOLD_OFF)
        line("TES PRINTER THERMAL BLUETOOTH")
        line(divider)
        raw(CMD_ALIGN_LEFT)
        formatTwoColumn("Status:", "Terhubung OK", cols).forEach { line(it) }
        formatTwoColumn("Kertas:", options.paperWidth.label, cols).forEach { line(it) }
        formatTwoColumn("Potong:", if (options.autoCutPaper) "Auto-Cut Aktif" else "Manual Sobek", cols).forEach { line(it) }
        formatTwoColumn("Salinan:", "${options.clampedCopies}x", cols).forEach { line(it) }
        formatTwoColumn("Waktu:", FormatUtils.formatDateTime(timestampMillis), cols).forEach { line(it) }
        line(divider)
        raw(CMD_ALIGN_CENTER)
        line("Siap mencetak struk pembayaran")
        out.write(0x1B)
        out.write(0x64)
        out.write(4)
        if (options.autoCutPaper) {
            raw(CMD_PARTIAL_CUT)
        }
        return out.toByteArray()
    }
}
