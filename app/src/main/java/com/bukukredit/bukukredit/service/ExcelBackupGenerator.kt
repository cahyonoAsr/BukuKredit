package com.bukukredit.bukukredit.service

import android.util.Base64
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.UserProfile
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class BackupPhotoAsset(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class BackupBundle(
    val jsonContent: String,
    val excelBytes: ByteArray,
    val photos: List<BackupPhotoAsset>
)

object ExcelBackupGenerator {

    fun extractPhotoAssets(
        customers: List<Customer>,
        credits: List<CreditContract>,
        products: List<ProductItem> = emptyList()
    ): List<BackupPhotoAsset> {
        val assets = mutableListOf<BackupPhotoAsset>()
        val usedNames = mutableSetOf<String>()

        fun addAsset(baseName: String, base64: String) {
            if (base64.isBlank()) return
            val bytes = runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull() ?: return
            if (bytes.isEmpty()) return
            val isPng = bytes.size >= 4 &&
                bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte()
            val ext = if (isPng) "png" else "jpg"
            val mime = if (isPng) "image/png" else "image/jpeg"
            var candidate = "${baseName}.$ext"
            var counter = 2
            while (!usedNames.add(candidate.lowercase())) {
                candidate = "${baseName}_$counter.$ext"
                counter++
            }
            assets.add(
                BackupPhotoAsset(
                    fileName = candidate,
                    mimeType = mime,
                    bytes = bytes
                )
            )
        }

        customers.forEach { c ->
            val slug = sanitizeSlug(c.name).ifBlank { "pelanggan" }
            val shortId = sanitizeSlug(c.id).take(8).ifBlank { "id" }
            addAsset("pelanggan_${slug}_${shortId}_wajah", c.facePhotoBase64)
            addAsset("pelanggan_${slug}_${shortId}_ktp", c.ktpPhotoBase64)
            addAsset("pelanggan_${slug}_${shortId}_ttd", c.signatureBase64)
        }

        products.forEach { p ->
            val slug = sanitizeSlug(p.name).ifBlank { "barang" }
            val shortId = sanitizeSlug(p.id).take(8).ifBlank { "prod" }
            addAsset("barang_${slug}_${shortId}_foto", p.photoBase64)
        }

        credits.forEach { cr ->
            val slug = sanitizeSlug(cr.customerName).ifBlank { "pelanggan" }
            val shortId = sanitizeSlug(cr.id).take(8).ifBlank { "kredit" }
            addAsset("kredit_${slug}_${shortId}_foto_serah_terima", cr.handoverPhotoBase64)
            addAsset("kredit_${slug}_${shortId}_ttd_perjanjian", cr.customerSignatureBase64)
            addAsset("kredit_${slug}_${shortId}_ttd_pihak_pertama", cr.firstPartySignatureBase64)
            addAsset("kredit_${slug}_${shortId}_ttd_saksi_1", cr.witness1SignatureBase64)
            addAsset("kredit_${slug}_${shortId}_ttd_saksi_2", cr.witness2SignatureBase64)
        }

        return assets
    }

    fun customerPhotoFileName(customer: Customer, suffix: String): String {
        val raw = when (suffix) {
            "wajah" -> customer.facePhotoBase64
            "ktp" -> customer.ktpPhotoBase64
            else -> customer.signatureBase64
        }
        if (raw.isBlank()) return "-"
        val ext = guessExtension(raw)
        val slug = sanitizeSlug(customer.name).ifBlank { "pelanggan" }
        val shortId = sanitizeSlug(customer.id).take(8).ifBlank { "id" }
        return "pelanggan_${slug}_${shortId}_${suffix}.$ext"
    }

    fun creditSignatureFileName(credit: CreditContract): String {
        if (credit.customerSignatureBase64.isBlank()) return "-"
        val ext = guessExtension(credit.customerSignatureBase64)
        val slug = sanitizeSlug(credit.customerName).ifBlank { "pelanggan" }
        val shortId = sanitizeSlug(credit.id).take(8).ifBlank { "kredit" }
        return "kredit_${slug}_${shortId}_ttd_perjanjian.$ext"
    }

    private fun guessExtension(base64: String): String {
        val bytes = runCatching { Base64.decode(base64.take(24), Base64.DEFAULT) }.getOrNull()
        val isPng = bytes != null && bytes.size >= 4 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        return if (isPng) "png" else "jpg"
    }

    private fun sanitizeSlug(input: String): String {
        return input.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
    }

    fun buildWorkbookBytes(
        profile: UserProfile?,
        customers: List<Customer>,
        products: List<ProductItem>,
        credits: List<CreditContract>,
        payments: List<CashflowEntry>,
        photoFolderHint: String = "Folder Foto Terpisah"
    ): ByteArray {
        val nowMillis = System.currentTimeMillis()
        val activeCredits = credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
        val paidOffCredits = credits.filter { it.statusEnum() == CreditStatus.PAID_OFF }
        val totalPiutang = activeCredits.sumOf { it.remainingBalance }
        val totalKasMasuk = payments.filter { it.directionEnum() == CashDirection.IN }.sumOf { it.amount }
        val totalKasKeluar = payments.filter { it.directionEnum() == CashDirection.OUT }.sumOf { it.amount }

        val summaryRows = listOf(
            listOf(Cell.str("Laporan Backup Data BukuKredit")),
            listOf(Cell.str("Nama Usaha"), Cell.str(profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit")),
            listOf(Cell.str("No. Telepon / WA"), Cell.str(profile?.storePhone.orEmpty())),
            listOf(Cell.str("Alamat Usaha"), Cell.str(profile?.storeAddress.orEmpty())),
            listOf(Cell.str("Waktu Backup"), Cell.str(FormatUtils.formatDateTime(nowMillis))),
            listOf(Cell.str("Lokasi File Foto & TTD"), Cell.str(photoFolderHint)),
            listOf(Cell.str("")),
            listOf(Cell.header("Metrik Ringkasan"), Cell.header("Nilai")),
            listOf(Cell.str("Total Pelanggan"), Cell.num(customers.size.toLong())),
            listOf(Cell.str("Total Barang"), Cell.num(products.size.toLong())),
            listOf(Cell.str("Kontrak Kredit Aktif"), Cell.num(activeCredits.size.toLong())),
            listOf(Cell.str("Kontrak Kredit Lunas"), Cell.num(paidOffCredits.size.toLong())),
            listOf(Cell.str("Total Sisa Piutang Aktif (Rp)"), Cell.money(totalPiutang)),
            listOf(Cell.str("Total Kas Masuk (Rp)"), Cell.money(totalKasMasuk)),
            listOf(Cell.str("Total Kas Keluar (Rp)"), Cell.money(totalKasKeluar)),
            listOf(Cell.str("Arus Kas Bersih (Rp)"), Cell.money(totalKasMasuk - totalKasKeluar)),
            listOf(Cell.str("Total Riwayat Transaksi"), Cell.num(payments.size.toLong()))
        )

        val customerHeader = listOf(
            "ID Pelanggan",
            "Nama Pelanggan",
            "No. HP / WA",
            "Alamat",
            "Catatan",
            "File Foto Wajah",
            "File Foto KTP",
            "File TTD Profil"
        ).map(Cell::header)
        val customerRows = listOf(customerHeader) + customers.map { c ->
            listOf(
                Cell.str(c.id),
                Cell.str(c.name),
                Cell.str(c.phone),
                Cell.str(c.address),
                Cell.str(c.notes),
                Cell.str(customerPhotoFileName(c, "wajah")),
                Cell.str(customerPhotoFileName(c, "ktp")),
                Cell.str(customerPhotoFileName(c, "ttd"))
            )
        }

        val productHeader = listOf(
            "ID Barang",
            "Nama Barang",
            "Kategori",
            "Harga Cash (Rp)",
            "Harga Kredit (Rp)",
            "Stok"
        ).map(Cell::header)
        val productRows = listOf(productHeader) + products.map { p ->
            listOf(
                Cell.str(p.id),
                Cell.str(p.name),
                Cell.str(p.category),
                Cell.money(p.cashPrice),
                Cell.money(p.defaultCreditPrice),
                Cell.num(p.stock)
            )
        }

        val creditHeader = listOf(
            "ID Kontrak",
            "Pelanggan",
            "No. HP",
            "Barang Kredit",
            "Harga Kredit (Rp)",
            "Uang Muka / DP (Rp)",
            "Pokok Cicilan (Rp)",
            "Pola",
            "Tenor",
            "Angsuran / Periode (Rp)",
            "Cicilan Terbayar",
            "Sudah Dibayar (Rp)",
            "Sisa Tagihan (Rp)",
            "Tanggal Mulai",
            "Jatuh Tempo Berikutnya",
            "Status",
            "File TTD Perjanjian",
            "Waktu TTD Perjanjian",
            "Isi Perjanjian Kredit"
        ).map(Cell::header)
        val creditRows = listOf(creditHeader) + credits.map { cr ->
            listOf(
                Cell.str(cr.id),
                Cell.str(cr.customerName),
                Cell.str(cr.customerPhone),
                Cell.str(cr.productName),
                Cell.money(cr.totalPrice),
                Cell.money(cr.downPayment),
                Cell.money(cr.principalFinanced),
                Cell.str(cr.frequencyEnum().labelId),
                Cell.num(cr.totalInstallments),
                Cell.money(cr.installmentAmount),
                Cell.num(cr.paidInstallments),
                Cell.money(cr.paidInstallmentsAmount),
                Cell.money(cr.remainingBalance),
                Cell.str(if (cr.startDateMillis > 0L) FormatUtils.formatDate(cr.startDateMillis) else "-"),
                Cell.str(if (cr.nextDueDateMillis > 0L) FormatUtils.formatDate(cr.nextDueDateMillis) else "-"),
                Cell.str(cr.statusEnum().labelId),
                Cell.str(creditSignatureFileName(cr)),
                Cell.str(if (cr.agreementSignedAtMillis > 0L) FormatUtils.formatDateTime(cr.agreementSignedAtMillis) else "-"),
                Cell.str(cr.agreementText)
            )
        }

        val paymentHeader = listOf(
            "ID Transaksi",
            "No. Kwitansi",
            "Jenis",
            "Arah Kas",
            "Pelanggan",
            "Barang",
            "Cicilan Ke",
            "Total Tenor",
            "Nominal (Rp)",
            "Sisa Setelah Bayar (Rp)",
            "Metode",
            "Waktu Bayar",
            "Jatuh Tempo Berikutnya",
            "Dicatat Oleh",
            "Catatan"
        ).map(Cell::header)
        val paymentRows = listOf(paymentHeader) + payments.map { py ->
            listOf(
                Cell.str(py.id),
                Cell.str(py.receiptNumber),
                Cell.str(py.entryTypeEnum().labelId),
                Cell.str(if (py.directionEnum() == CashDirection.IN) "Masuk" else "Keluar"),
                Cell.str(py.customerName),
                Cell.str(py.productName),
                Cell.num(py.installmentNumber),
                Cell.num(py.totalInstallments),
                Cell.money(py.amount),
                Cell.money(py.remainingAfterPayment),
                Cell.str(py.paymentMethodEnum().labelId),
                Cell.str(if (py.paidAtMillis > 0L) FormatUtils.formatDateTime(py.paidAtMillis) else "-"),
                Cell.str(if (py.nextDueDateMillis > 0L) FormatUtils.formatDate(py.nextDueDateMillis) else "-"),
                Cell.str(py.recordedByName),
                Cell.str(py.notes)
            )
        }

        val sheets = listOf(
            SheetSpec("Ringkasan", summaryRows, listOf(30, 34)),
            SheetSpec("Pelanggan", customerRows, listOf(18, 24, 16, 28, 24, 30, 30, 30)),
            SheetSpec("Barang", productRows, listOf(18, 28, 16, 18, 18, 10)),
            SheetSpec(
                "Kredit",
                creditRows,
                listOf(18, 22, 16, 24, 18, 18, 18, 12, 10, 18, 14, 18, 18, 16, 18, 12, 32, 20, 48)
            ),
            SheetSpec(
                "Cicilan_Kas",
                paymentRows,
                listOf(18, 20, 18, 12, 22, 22, 12, 12, 18, 18, 14, 20, 18, 20, 28)
            )
        )

        return writeXlsxZip(sheets)
    }

    private data class SheetSpec(
        val name: String,
        val rows: List<List<Cell>>,
        val colWidths: List<Int>
    )

    private sealed interface Cell {
        data class Str(val value: String, val isHeader: Boolean = false) : Cell
        data class Num(val value: Long, val isMoney: Boolean = false) : Cell

        companion object {
            fun str(v: String) = Str(v, isHeader = false)
            fun header(v: String) = Str(v, isHeader = true)
            fun num(v: Long) = Num(v, isMoney = false)
            fun money(v: Long) = Num(v, isMoney = true)
        }
    }

    private fun writeXlsxZip(sheets: List<SheetSpec>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeZipEntry(zip, "_rels/.rels", buildRootRelsXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeZipEntry(zip, "xl/workbook.xml", buildWorkbookXml(sheets))
            writeZipEntry(zip, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { idx, sheet ->
                writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(sheet))
            }
        }
        return baos.toByteArray()
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("""</Types>""")
    }

    private fun buildRootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""</Relationships>""")
    }

    private fun buildWorkbookXml(sheets: List<SheetSpec>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<sheets>""")
        sheets.forEachIndexed { idx, sheet ->
            val safeName = escapeXml(sheet.name.take(31))
            append("""<sheet name="$safeName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("""</sheets>""")
        append("""</workbook>""")
    }

    private fun buildStylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
          <numFmts count="1">
            <numFmt numFmtId="164" formatCode="#,##0"/>
          </numFmts>
          <fonts count="2">
            <font><sz val="11"/><name val="Calibri"/></font>
            <font><b/><sz val="11"/><color rgb="FF064E3B"/><name val="Calibri"/></font>
          </fonts>
          <fills count="3">
            <fill><patternFill patternType="none"/></fill>
            <fill><patternFill patternType="gray125"/></fill>
            <fill><patternFill patternType="solid"><fgColor rgb="FFD1FAE5"/><bgColor indexed="64"/></patternFill></fill>
          </fills>
          <borders count="1">
            <border><left/><right/><top/><bottom/><diagonal/></border>
          </borders>
          <cellStyleXfs count="1">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
          </cellStyleXfs>
          <cellXfs count="3">
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
            <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
            <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
          </cellXfs>
        </styleSheet>
    """.trimIndent()

    private fun buildWorksheetXml(sheet: SheetSpec): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        if (sheet.colWidths.isNotEmpty()) {
            append("""<cols>""")
            sheet.colWidths.forEachIndexed { idx, w ->
                val colNum = idx + 1
                append("""<col min="$colNum" max="$colNum" width="$w" customWidth="1"/>""")
            }
            append("""</cols>""")
        }
        append("""<sheetData>""")
        sheet.rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colLetters(cIdx)}$rowNum"
                when (cell) {
                    is Cell.Str -> {
                        val styleAttr = if (cell.isHeader) """ s="1"""" else ""
                        val safeText = escapeXml(cell.value.take(32000))
                        append("""<c r="$ref" t="inlineStr"$styleAttr><is><t xml:space="preserve">$safeText</t></is></c>""")
                    }
                    is Cell.Num -> {
                        val styleAttr = if (cell.isMoney) """ s="2"""" else ""
                        append("""<c r="$ref"$styleAttr><v>${cell.value}</v></c>""")
                    }
                }
            }
            append("""</row>""")
        }
        append("""</sheetData>""")
        append("""</worksheet>""")
    }

    private fun colLetters(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    val code = ch.code
                    if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }
}
