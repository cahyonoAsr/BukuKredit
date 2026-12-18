package com.bukukredit.bukukredit.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.UserProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class AgreementTemplatePreset(
    val id: String,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val recommendedForHutang: Boolean = false,
    val isNewTemplate: Boolean = false
)

data class GeneratedAgreementPdf(
    val file: File,
    val fileName: String,
    val pdfBytes: ByteArray,
    val savedToDownloadsName: String?
)

/**
 * Generator Auto-PDF Perjanjian Kredit Barang & Hutang Piutang + Katalog 10 Template Hukum.
 *
 * - Mendukung penuh Mode Kredit Barang & Mode Hutang Piutang.
 * - Menggunakan Android native `PdfDocument` (0 library tambahan, ringan untuk HP RAM 2 GB).
 * - Semua bitmap (logo, foto penerimaan barang/dana, 4 tanda tangan) di-decode terukur &
 *   langsung di-recycle setelah digambar ke halaman PDF agar memori tidak melonjak.
 */
object CreditAgreementPdfGenerator {

    private const val SHARED_PDF_DIR = "shared_agreements"
    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in PostScript points
    private const val MARGIN_H = 38f
    private const val MARGIN_TOP = 38f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2f)

    // 5 Template Inti + 5 Template Tambahan Baru = 10 Template lengkap untuk Kredit & Hutang Piutang
    val TEMPLATES: List<AgreementTemplatePreset> = listOf(
        // --- 5 TEMPLATE INTI ---
        AgreementTemplatePreset(
            id = "FIDUSIA_KUHPERDATA",
            title = "Perjanjian Kredit Fidusia (KUHPerdata)",
            shortLabel = "Fidusia Resmi",
            subtitle = "Standar hukum UU Fidusia & Pasal 1338 KUHPerdata",
            recommendedForHutang = false,
            isNewTemplate = false
        ),
        AgreementTemplatePreset(
            id = "PENGAKUAN_HUTANG_MATERAI",
            title = "Surat Pengakuan Hutang Bermaterai",
            shortLabel = "Pengakuan Hutang",
            subtitle = "Resmi Pasal 1754 KUHPerdata untuk hutang piutang",
            recommendedForHutang = true,
            isNewTemplate = false
        ),
        AgreementTemplatePreset(
            id = "SEWA_BELI_CICILAN",
            title = "Perjanjian Sewa Beli & Cicilan",
            shortLabel = "Sewa Beli",
            subtitle = "Hak milik beralih penuh setelah seluruh cicilan lunas",
            recommendedForHutang = false,
            isNewTemplate = false
        ),
        AgreementTemplatePreset(
            id = "KREDIT_RINGKAS_HARIAN",
            title = "Perjanjian Ringkas Harian / Mingguan",
            shortLabel = "Ringkas Harian",
            subtitle = "Lugas & cepat dibaca untuk tagihan kolektor lapangan",
            recommendedForHutang = true,
            isNewTemplate = false
        ),
        AgreementTemplatePreset(
            id = "SYARIAH_MURABAHAH",
            title = "Akad Murabahah / Tanpa Denda Berbunga",
            shortLabel = "Akad Syariah",
            subtitle = "Harga/margin transparan disepakati di awal, tanpa riba",
            recommendedForHutang = false,
            isNewTemplate = false
        ),

        // --- 5 TEMPLATE BARU TAMBAHAN ---
        AgreementTemplatePreset(
            id = "KREDIT_ELEKTRONIK_GADGET",
            title = "Perjanjian Kredit HP, Elektronik & Perabotan",
            shortLabel = "HP & Elektronik",
            subtitle = "Klausul garansi unit, larangan gadai/jual sebelum lunas",
            recommendedForHutang = false,
            isNewTemplate = true
        ),
        AgreementTemplatePreset(
            id = "KREDIT_KENDARAAN_BPKB",
            title = "Perjanjian Kredit Kendaraan & Jaminan BPKB",
            shortLabel = "Kendaraan & BPKB",
            subtitle = "Klausul pemeliharaan unit & penyimpanan BPKB hingga lunas",
            recommendedForHutang = false,
            isNewTemplate = true
        ),
        AgreementTemplatePreset(
            id = "HUTANG_MODAL_USAHA_UMKM",
            title = "Perjanjian Pinjaman Modal Usaha / UMKM",
            shortLabel = "Modal Usaha UMKM",
            subtitle = "Khusus pembiayaan modal kerja & angsuran hasil usaha",
            recommendedForHutang = true,
            isNewTemplate = true
        ),
        AgreementTemplatePreset(
            id = "HUTANG_JAMINAN_AGUNAN",
            title = "Perjanjian Hutang Piutang Dengan Agunan",
            shortLabel = "Hutang + Agunan",
            subtitle = "Dilengkapi klausul barang/surat jaminan & hak eksekusi",
            recommendedForHutang = true,
            isNewTemplate = true
        ),
        AgreementTemplatePreset(
            id = "PERJANJIAN_KELUARGA_PENJAMIN",
            title = "Perjanjian Kekeluargaan Dengan Saksi Penjamin",
            shortLabel = "Saksi & Penjamin",
            subtitle = "Kesepakatan kekeluargaan dengan 2 saksi penjamin aktif",
            recommendedForHutang = true,
            isNewTemplate = true
        )
    )

    fun defaultTemplateIdFor(isHutang: Boolean): String =
        if (isHutang) "PENGAKUAN_HUTANG_MATERAI" else "FIDUSIA_KUHPERDATA"

    fun orderedTemplatesFor(isHutang: Boolean): List<AgreementTemplatePreset> {
        return if (isHutang) {
            TEMPLATES.sortedByDescending { it.recommendedForHutang }
        } else {
            TEMPLATES.sortedBy { it.recommendedForHutang }
        }
    }

    fun findTemplate(templateId: String?): AgreementTemplatePreset {
        val clean = templateId?.trim().orEmpty()
        return TEMPLATES.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: TEMPLATES.first()
    }

    fun buildAgreementText(
        templateId: String,
        isHutang: Boolean,
        storeName: String,
        storeAddress: String,
        storePhone: String,
        customerName: String,
        customerKtp: String,
        customerPhone: String,
        customerAddress: String,
        itemName: String,
        totalPrice: Long,
        downPayment: Long,
        principal: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        installmentAmount: Long,
        startDateMillis: Long,
        firstDueDateMillis: Long,
        finalDueDateMillis: Long,
        witness1Name: String = "",
        witness2Name: String = "",
        customStoreTemplate: String = ""
    ): String {
        val safeStore = storeName.trim().ifBlank { "Pihak Toko / Kreditur" }
        val safeStoreAddr = storeAddress.trim().ifBlank { "-" }
        val safeStorePhone = storePhone.trim().ifBlank { "-" }
        val safeCust = customerName.trim().ifBlank { "Pelanggan / Debitur" }
        val safeKtp = customerKtp.trim().ifBlank { "-" }
        val safeCustPhone = customerPhone.trim().ifBlank { "-" }
        val safeCustAddr = customerAddress.trim().ifBlank { "-" }
        val safeItem = itemName.trim().ifBlank { if (isHutang) "Pinjaman Tunai" else "Barang Kredit" }
        val startDate = FormatUtils.formatDate(startDateMillis)
        val firstDue = FormatUtils.formatDate(firstDueDateMillis)
        val finalDue = FormatUtils.formatDate(finalDueDateMillis)
        val totalRp = FormatUtils.formatRupiah(totalPrice)
        val dpRp = FormatUtils.formatRupiah(downPayment)
        val principalRp = FormatUtils.formatRupiah(principal)
        val instRp = FormatUtils.formatRupiah(installmentAmount)
        val freqLabel = frequency.labelId
        val unitLabel = frequency.unitLabel
        val w1 = witness1Name.trim().ifBlank { "Saksi I" }
        val w2 = witness2Name.trim().ifBlank { "Saksi II" }

        if (templateId == "CUSTOM_STORE" && customStoreTemplate.isNotBlank()) {
            return customStoreTemplate
                .replace("{TOKO}", safeStore)
                .replace("{PELANGGAN}", safeCust)
                .replace("{NIK}", safeKtp)
                .replace("{BARANG}", safeItem)
                .replace("{TOTAL}", totalRp)
                .replace("{DP}", dpRp)
                .replace("{POKOK}", principalRp)
                .replace("{CICILAN}", instRp)
                .replace("{TENOR}", "${totalInstallments}x $freqLabel")
                .replace("{TANGGAL}", startDate)
                .replace("{JATUH_TEMPO_AKHIR}", finalDue)
        }

        val roleFirst = if (isHutang) "PIHAK PERTAMA (Pemberi Pinjaman / Kreditur)" else "PIHAK PERTAMA (Penjual / Kreditur)"
        val roleSecond = if (isHutang) "PIHAK KEDUA (Penerima Pinjaman / Debitur)" else "PIHAK KEDUA (Pembeli / Debitur)"
        val objectTitle = if (isHutang) "Pinjaman / Hutang" else "Barang Kredit"
        val dpLabel = if (isHutang) "Bayar Awal / Potongan" else "Uang Muka (DP)"

        val headerIntro = buildString {
            appendLine("Pada hari ini, tanggal $startDate, yang bertanda tangan di bawah ini:")
            appendLine("1. $safeStore (Alamat: $safeStoreAddr, Telp: $safeStorePhone), selanjutnya disebut $roleFirst.")
            appendLine("2. $safeCust (NIK: $safeKtp, Telp: $safeCustPhone, Alamat: $safeCustAddr), selanjutnya disebut $roleSecond.")
            appendLine()
            appendLine("RINCIAN KESEPAKATAN:")
            appendLine("• Objek $objectTitle: $safeItem")
            appendLine("• Total Nilai: $totalRp | $dpLabel: $dpRp | Pokok Tagihan: $principalRp")
            appendLine("• Jadwal Angsuran: ${totalInstallments}x ($freqLabel) sebesar $instRp / $unitLabel")
            appendLine("• Angsuran Pertama: $firstDue | Jatuh Tempo Lunas: $finalDue")
            appendLine()
        }

        val clauses = when (templateId) {
            "PENGAKUAN_HUTANG_MATERAI" -> buildString {
                appendLine("PASAL 1 — PENGAKUAN HUTANG")
                appendLine("PIHAK KEDUA secara sadar dan tanpa paksaan mengakui telah menerima dana/fasilitas \"$safeItem\" senilai $totalRp dari PIHAK PERTAMA (sesuai Pasal 1754 KUHPerdata) dengan sisa kewajiban pokok sebesar $principalRp.")
                appendLine()
                appendLine("PASAL 2 — KEWAJIBAN PEMBAYARAN")
                appendLine("PIHAK KEDUA wajib mengembalikan kewajiban tersebut secara tertib sejumlah $instRp setiap $unitLabel selama $totalInstallments kali angsuran, dimulai $firstDue dan wajib lunas selambat-lambatnya pada tanggal $finalDue.")
                appendLine()
                appendLine("PASAL 3 — WANPRESTASI & PENYELESAIAN")
                appendLine("Apabila PIHAK KEDUA menunggak lebih dari 3 (tiga) periode berturut-turut tanpa konfirmasi resmi, PIHAK PERTAMA berhak menagih pelunasan seketika atau menyelesaikan secara musyawarah/hukum yang berlaku dengan bukti surat ini beserta saksi-saksi ($w1 & $w2).")
            }

            "SEWA_BELI_CICILAN" -> buildString {
                appendLine("PASAL 1 — STATUS KEPEMILIKAN SEWA BELI")
                appendLine("Selama masa angsuran berlangsung hingga lunas 100%, hak kepemilikan atas \"$safeItem\" tetap berada pada PIHAK PERTAMA, sedangkan PIHAK KEDUA berhak menggunakan dan merawatnya dengan baik.")
                appendLine()
                appendLine("PASAL 2 — PEMBAYARAN & PERALIHAN HAK")
                appendLine("PIHAK KEDUA wajib membayar cicilan sebesar $instRp per $unitLabel sebanyak $totalInstallments kali (lunas maksimal $finalDue). Setelah seluruh kewajiban dilunasi, hak milik sah beralih sepenuhnya kepada PIHAK KEDUA.")
                appendLine()
                appendLine("PASAL 3 — LARANGAN PEMINDAHTANGANAN")
                appendLine("Sebelum lunas, PIHAK KEDUA dilarang menjual, menggadaikan, menyewakan, atau memindahtangankan objek perjanjian kepada pihak ketiga. Pelanggaran memberi hak penuh kepada PIHAK PERTAMA untuk menarik kembali objek perjanjian.")
            }

            "KREDIT_RINGKAS_HARIAN" -> buildString {
                appendLine("KESEPAKATAN RINGKAS:")
                appendLine("1. PIHAK KEDUA telah menerima \"$safeItem\" dalam kondisi lengkap & baik pada tanggal $startDate sebagaimana dibuktikan foto serah terima terlampir.")
                appendLine("2. PIHAK KEDUA sanggup membayar angsuran $freqLabel sebesar $instRp setiap $unitLabel (${totalInstallments}x) kepada PIHAK PERTAMA atau kolektor resmi yang ditugaskan hingga lunas pada $finalDue.")
                appendLine("3. Setiap pembayaran wajib dibuktikan dengan kwitansi resmi dari BukuKredit (cetak thermal atau digital). Apabila terlambat bayar, PIHAK KEDUA wajib memberi kabar terlebih dahulu kepada PIHAK PERTAMA.")
                appendLine("4. Surat ini ditandatangani secara sadar di hadapan saksi ($w1 & $w2) sebagai bukti sah kedua belah pihak.")
            }

            "SYARIAH_MURABAHAH" -> buildString {
                appendLine("PASAL 1 — AKAD TRANSPARAN (MURABAHAH / QARDH)")
                appendLine("Kedua belah pihak menyepakati nilai total \"$safeItem\" sebesar $totalRp secara terbuka di awal akad tanpa tambahan bunga berbunga (tanpa riba) di kemudian hari, dengan $dpLabel $dpRp dan sisa pokok $principalRp.")
                appendLine()
                appendLine("PASAL 2 — AMANAH ANGSURAN")
                appendLine("PIHAK KEDUA berjanji menunaikan amanah pembayaran sebesar $instRp setiap $unitLabel sebanyak $totalInstallments kali hingga jatuh tempo akhir $finalDue. Pembayaran dipercepat diperbolehkan tanpa penalti.")
                appendLine()
                appendLine("PASAL 3 — MUSYAWARAH & KEADILAN")
                appendLine("Apabila PIHAK KEDUA mengalami kesulitan bayar yang sah, wajib segera bermusyawarah dengan PIHAK PERTAMA bersama saksi ($w1 & $w2) untuk mencari jalan keluar terbaik yang adil bagi kedua belah pihak.")
            }

            // === 5 TEMPLATE BARU TAMBAHAN ===
            "KREDIT_ELEKTRONIK_GADGET" -> buildString {
                appendLine("PASAL 1 — PENYERAHAN & KONDISI UNIT ELEKTRONIK")
                appendLine("PIHAK KEDUA menyatakan telah memeriksa dan menerima unit \"$safeItem\" dalam keadaan berfungsi normal, lengkap dengan kelengkapannya pada tanggal $startDate (sesuai foto penerimaan terlampir).")
                appendLine()
                appendLine("PASAL 2 — LARANGAN GADAI, JUAL & PINDAH TANGAN")
                appendLine("Selama angsuran $instRp/$unitLabel (${totalInstallments}x, lunas $finalDue) belum lunas, unit dilarang keras dijual, digadaikan, dibongkar tanpa izin, atau dipindahtangankan. Kerusakan akibat kelalaian pemakaian menjadi tanggung jawab PIHAK KEDUA.")
                appendLine()
                appendLine("PASAL 3 — HAK PENARIKAN UNIT")
                appendLine("Apabila PIHAK KEDUA menunggak angsuran melampaui batas toleransi tanpa itikad baik, PIHAK KEDUA bersedia menyerahkan kembali unit kepada PIHAK PERTAMA secara sukarela tanpa tuntutan hukum apa pun.")
            }

            "KREDIT_KENDARAAN_BPKB" -> buildString {
                appendLine("PASAL 1 — SERAH TERIMA UNIT & DOKUMEN KENDARAAN")
                appendLine("PIHAK PERTAMA menyerahkan unit \"$safeItem\" kepada PIHAK KEDUA untuk digunakan sebagaimana mestinya, sementara dokumen kepemilikan asli (BPKB/Faktur) disimpan oleh PIHAK PERTAMA sebagai jaminan hingga lunas.")
                appendLine()
                appendLine("PASAL 2 — PERAWATAN, PAJAK & ANGSURAN")
                appendLine("PIHAK KEDUA wajib merawat kendaraan, menanggung pajak/STNK tahunan, serta membayar cicilan $instRp per $unitLabel (${totalInstallments}x) sampai jatuh tempo lunas $finalDue.")
                appendLine()
                appendLine("PASAL 3 — LARANGAN OVER KREDIT & PENARIKAN")
                appendLine("PIHAK KEDUA dilarang melakukan over kredit, menggadaikan, atau mengalihkan kendaraan tanpa persetujuan tertulis PIHAK PERTAMA. Jika terjadi gagal bayar, PIHAK PERTAMA berhak mengamankan unit bersama saksi ($w1 & $w2).")
            }

            "HUTANG_MODAL_USAHA_UMKM" -> buildString {
                appendLine("PASAL 1 — PENCAIRAN DANA MODAL USAHA")
                appendLine("PIHAK PERTAMA menyalurkan pembiayaan modal usaha \"$safeItem\" kepada PIHAK KEDUA senilai $totalRp (sisa pokok $principalRp) pada tanggal $startDate sebagaimana dibuktikan foto serah terima dana terlampir.")
                appendLine()
                appendLine("PASAL 2 — KOMITMEN PENGEMBALIAN DARI HASIL USAHA")
                appendLine("PIHAK KEDUA berkomitmen menyisihkan hasil usaha secara disiplin untuk membayar angsuran $freqLabel sebesar $instRp setiap $unitLabel (${totalInstallments}x) dimulai $firstDue hingga lunas maksimal $finalDue.")
                appendLine()
                appendLine("PASAL 3 — KETERBUKAAN & TANGGUNG JAWAB PRIBADI")
                appendLine("Risiko usaha sepenuhnya menjadi tanggung jawab PIHAK KEDUA dan tidak menghapuskan kewajiban pelunasan hutang. Bila usaha mengalami kendala, PIHAK KEDUA wajib melaporkan secara jujur kepada PIHAK PERTAMA.")
            }

            "HUTANG_JAMINAN_AGUNAN" -> buildString {
                appendLine("PASAL 1 — PENYERAHAN PINJAMAN & AGUNAN")
                appendLine("PIHAK KEDUA mengakui berhutang kepada PIHAK PERTAMA sebesar $totalRp (pokok angsuran $principalRp) atas \"$safeItem\" dan menjaminkan barang/dokumen agunan yang telah disepakati kedua belah pihak serta disaksikan oleh $w1 dan $w2.")
                appendLine()
                appendLine("PASAL 2 — JADWAL PELUNASAN & PENGEMBALIAN AGUNAN")
                appendLine("PIHAK KEDUA wajib mengangsur $instRp setiap $unitLabel (${totalInstallments}x) sampai lunas pada $finalDue. Agunan akan dikembalikan utuh kepada PIHAK KEDUA segera setelah seluruh kewajiban dinyatakan lunas.")
                appendLine()
                appendLine("PASAL 3 — HAK EKSEKUSI AGUNAN SAAT WANPRESTASI")
                appendLine("Apabila melewati jatuh tempo akhir $finalDue kewajiban belum dilunasi setelah diberikan peringatan wajar, PIHAK KEDUA memberi kuasa penuh kepada PIHAK PERTAMA untuk menjual/mencairkan agunan guna melunasi sisa hutang.")
            }

            "PERJANJIAN_KELUARGA_PENJAMIN" -> buildString {
                appendLine("PASAL 1 — KESEPAKATAN KEKELUARGAAN")
                appendLine("Dengan penuh itikad baik, PIHAK PERTAMA memberikan fasilitas \"$safeItem\" senilai $totalRp ($dpLabel $dpRp, pokok $principalRp) kepada PIHAK KEDUA untuk diangsur sebesar $instRp per $unitLabel (${totalInstallments}x) hingga lunas pada $finalDue.")
                appendLine()
                appendLine("PASAL 2 — PERAN SAKSI & PENJAMIN")
                appendLine("Perjanjian ini diketahui dan disaksikan langsung oleh $w1 dan $w2 yang ikut memastikan kebenaran identitas PIHAK KEDUA serta bersedia membantu komunikasi/penagihan secara kekeluargaan apabila terjadi keterlambatan pembayaran.")
                appendLine()
                appendLine("PASAL 3 — PENYELESAIAN MUSYAWARAH")
                appendLine("Segala persoalan yang timbul akan diselesaikan terlebih dahulu melalui musyawarah mufakat bersama para saksi, dengan tetap menjunjung tinggi tanggung jawab pelunasan penuh dari PIHAK KEDUA.")
            }

            else -> buildString { // FIDUSIA_KUHPERDATA
                appendLine("PASAL 1 — OBJEK & NILAI PERJANJIAN")
                appendLine("PIHAK PERTAMA menyerahkan \"$safeItem\" kepada PIHAK KEDUA dengan harga kesepakatan $totalRp, $dpLabel $dpRp, dan sisa pokok pembiayaan $principalRp (mengikat sebagai undang-undang bagi kedua pihak sesuai Pasal 1338 KUHPerdata).")
                appendLine()
                appendLine("PASAL 2 — JADWAL ANGSURAN & PELUNASAN")
                appendLine("PIHAK KEDUA wajib membayar angsuran $freqLabel sebesar $instRp setiap $unitLabel selama $totalInstallments kali, dimulai $firstDue dan harus lunas selambat-lambatnya tanggal $finalDue.")
                appendLine()
                appendLine("PASAL 3 — JAMINAN FIDUSIA & LARANGAN PINDAH TANGAN")
                appendLine("Selama kewajiban belum lunas, objek perjanjian menjadi jaminan fidusia PIHAK PERTAMA (UU No. 42 Tahun 1999). PIHAK KEDUA dilarang menjual, menggadaikan, atau mengalihkan barang tanpa izin tertulis PIHAK PERTAMA.")
                appendLine()
                appendLine("PASAL 4 — WANPRESTASI & PENYELESAIAN")
                appendLine("Apabila PIHAK KEDUA lalai membayar angsuran berturut-turut, PIHAK PERTAMA berhak melakukan penagihan langsung maupun penarikan/penyelesaian jaminan sesuai ketentuan hukum yang berlaku di hadapan saksi ($w1 & $w2).")
            }
        }

        return headerIntro + clauses.trimEnd()
    }

    fun buildSafePdfFileName(credit: CreditContract): String {
        val prefix = if (credit.isHutang()) "Perjanjian_Hutang" else "Perjanjian_Kredit"
        val safeName = credit.customerName
            .trim()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "Pelanggan" }
        val shortId = credit.id.takeLast(6).ifBlank { (System.currentTimeMillis() % 100000).toString() }
        return "${prefix}_${safeName}_$shortId.pdf"
    }

    /**
     * Membuat file PDF Perjanjian lengkap (kop toko, rincian kontrak, pasal perjanjian,
     * foto serah terima barang/dana, tanda tangan Pihak I, Pihak II, Saksi I, & Saksi II)
     * dan menyimpannya ke cache `shared_agreements/` + salinan MediaStore Downloads (Android 10+).
     */
    fun generateAndSavePdf(
        context: Context,
        credit: CreditContract,
        storeProfile: UserProfile?,
        customerAddress: String = "",
        customerFallbackSignatureBase64: String = "",
        customerFacePhotoBase64: String = "",
        customerKtpPhotoBase64: String = ""
    ): Result<GeneratedAgreementPdf> = runCatching {
        val appCtx = context.applicationContext
        val pdfBytes = renderAgreementPdfBytes(
            credit = credit,
            storeProfile = storeProfile,
            customerAddress = customerAddress,
            customerFallbackSignatureBase64 = customerFallbackSignatureBase64,
            customerFacePhotoBase64 = customerFacePhotoBase64,
            customerKtpPhotoBase64 = customerKtpPhotoBase64
        )
        val dir = File(appCtx.cacheDir, SHARED_PDF_DIR).apply {
            if (!exists()) mkdirs()
        }
        pruneOldCachedPdfs(dir, keepMax = 5)
        val fileName = buildSafePdfFileName(credit)
        val outFile = File(dir, fileName)
        val canonicalDir = dir.canonicalPath
        val canonicalOut = outFile.canonicalPath
        require(canonicalOut.startsWith(canonicalDir + File.separator)) {
            "Lokasi penyimpanan PDF tidak valid."
        }
        FileOutputStream(outFile).use { fos ->
            fos.write(pdfBytes)
            fos.flush()
        }
        val savedDownloadsName = saveCopyToMediaStoreDownloads(appCtx, pdfBytes, fileName)
        GeneratedAgreementPdf(
            file = outFile,
            fileName = fileName,
            pdfBytes = pdfBytes,
            savedToDownloadsName = savedDownloadsName
        )
    }

    /**
     * Menghapus file PDF perjanjian sementara di cache yang lebih lama dari [maxAgeHours] jam
     * demi menjaga privasi data KTP/foto pelanggan dan mencegah penumpukan penyimpanan.
     */
    fun clearExpiredCachedPdfs(context: Context, maxAgeHours: Int = 6): Int {
        val dir = File(context.applicationContext.cacheDir, SHARED_PDF_DIR)
        if (!dir.exists() || !dir.isDirectory) return 0
        val cutoff = System.currentTimeMillis() - maxAgeHours.coerceAtLeast(1) * 3_600_000L
        var removed = 0
        runCatching {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.endsWith(".pdf", ignoreCase = true) && file.lastModified() in 1L..cutoff) {
                    if (file.delete()) removed++
                }
            }
        }
        return removed
    }

    fun openPdfInViewer(context: Context, pdfFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            clipData = ClipData.newRawUri("PDF Perjanjian", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Buka PDF Perjanjian").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun sharePdf(context: Context, pdfFile: File, credit: CreditContract): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val docLabel = if (credit.isHutang()) "Perjanjian Hutang Piutang" else "Perjanjian Kredit"
        val caption = "$docLabel — ${credit.customerName} (${credit.productName}) • Total ${FormatUtils.formatRupiah(credit.totalPrice)}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$docLabel - ${credit.customerName}")
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri(docLabel, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan PDF Perjanjian").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderAgreementPdfBytes(
        credit: CreditContract,
        storeProfile: UserProfile?,
        customerAddress: String,
        customerFallbackSignatureBase64: String,
        customerFacePhotoBase64: String,
        customerKtpPhotoBase64: String
    ): ByteArray {
        val isHutang = credit.isHutang()
        val storeName = storeProfile?.storeName?.trim().orEmpty().ifBlank { "BukuKredit" }
        val storePhone = storeProfile?.storePhone?.trim().orEmpty()
        val storeAddress = storeProfile?.storeAddress?.trim().orEmpty()
        val templatePreset = findTemplate(credit.agreementTemplateId)

        val effectiveFirstPartySig = credit.firstPartySignatureBase64.ifBlank {
            storeProfile?.firstPartySignatureBase64.orEmpty()
        }
        val effectiveCustomerSig = credit.customerSignatureBase64.ifBlank { customerFallbackSignatureBase64 }
        val effectiveW1Name = credit.witness1Name.ifBlank { storeProfile?.defaultWitness1Name.orEmpty().trim() }
        val effectiveW1Sig = credit.witness1SignatureBase64.ifBlank { storeProfile?.defaultWitness1SignatureBase64.orEmpty() }
        val effectiveW2Name = credit.witness2Name.ifBlank { storeProfile?.defaultWitness2Name.orEmpty().trim() }
        val effectiveW2Sig = credit.witness2SignatureBase64.ifBlank { storeProfile?.defaultWitness2SignatureBase64.orEmpty() }

        val resolvedText = credit.agreementText.trim().ifBlank {
            buildAgreementText(
                templateId = credit.agreementTemplateId.ifBlank { defaultTemplateIdFor(isHutang) },
                isHutang = isHutang,
                storeName = storeName,
                storeAddress = storeAddress,
                storePhone = storePhone,
                customerName = credit.customerName,
                customerKtp = credit.customerKtpNumber,
                customerPhone = credit.customerPhone,
                customerAddress = customerAddress,
                itemName = credit.productName,
                totalPrice = credit.totalPrice,
                downPayment = credit.downPayment,
                principal = credit.principalFinanced,
                frequency = credit.frequencyEnum(),
                totalInstallments = credit.totalInstallments,
                installmentAmount = credit.installmentAmount,
                startDateMillis = credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                firstDueDateMillis = credit.nextDueDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                finalDueDateMillis = credit.effectiveFinalDueDateMillis(),
                witness1Name = effectiveW1Name,
                witness2Name = effectiveW2Name
            )
        }

        val doc = PdfDocument()
        try {
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            var canvas = page.canvas
            var y = MARGIN_TOP

            fun startNewPage() {
                drawPageFooter(canvas, pageNum, storeName)
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN_TOP
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                }
            }

            // Paints
            val brandColor = if (isHutang) Color.rgb(122, 62, 16) else Color.rgb(13, 92, 70)
            val darkInk = Color.rgb(22, 27, 34)
            val mutedInk = Color.rgb(90, 100, 112)
            val borderGray = Color.rgb(210, 216, 222)
            val boxBg = Color.rgb(246, 248, 250)

            val storeTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brandColor
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9.2f
            }
            val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val docSubTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9f
                textAlign = Paint.Align.CENTER
            }
            val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brandColor
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9f
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 9.5f
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brandColor
                strokeWidth = 1.6f
            }
            val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderGray
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }
            val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = boxBg
                style = Paint.Style.FILL
            }

            // 1. Store Header + Logo
            val logoBmp = decodeBoundedBitmap(storeProfile?.storeLogoBase64.orEmpty(), maxDimPx = 140)
            var textStartX = MARGIN_H
            if (logoBmp != null) {
                try {
                    val logoSize = 42f
                    val dst = RectF(MARGIN_H, y, MARGIN_H + logoSize, y + logoSize)
                    canvas.drawBitmap(logoBmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    textStartX = MARGIN_H + logoSize + 10f
                } finally {
                    if (!logoBmp.isRecycled) logoBmp.recycle()
                }
            }
            canvas.drawText(storeName.uppercase(Locale.ROOT), textStartX, y + 15f, storeTitlePaint)
            val contactLine = listOf(storeAddress, storePhone).filter { it.isNotBlank() }.joinToString(" • ")
            if (contactLine.isNotBlank()) {
                canvas.drawText(contactLine.take(92), textStartX, y + 29f, subHeaderPaint)
            }
            val signedAt = credit.agreementSignedAtMillis.takeIf { it > 0L }
                ?: credit.startDateMillis.takeIf { it > 0L }
                ?: System.currentTimeMillis()
            canvas.drawText(
                "No. Kontrak: ${credit.id.takeLast(8).uppercase(Locale.ROOT).ifBlank { "BARU" }} • Tanggal: ${FormatUtils.formatDate(signedAt)}",
                textStartX,
                y + 41f,
                subHeaderPaint
            )
            y += 50f
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, linePaint)
            y += 18f

            // 2. Document Title
            val mainHeading = if (isHutang) {
                "SURAT PERJANJIAN HUTANG PIUTANG"
            } else {
                "SURAT PERJANJIAN KREDIT BARANG"
            }
            canvas.drawText(mainHeading, PAGE_WIDTH / 2f, y, docTitlePaint)
            y += 14f
            canvas.drawText(
                "Template: ${templatePreset.title}",
                PAGE_WIDTH / 2f,
                y,
                docSubTitlePaint
            )
            y += 14f

            // 3. Summary Box
            val summaryHeight = 104f
            ensureSpace(summaryHeight + 12f)
            val summaryRect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + summaryHeight)
            canvas.drawRoundRect(summaryRect, 6f, 6f, boxFillPaint)
            canvas.drawRoundRect(summaryRect, 6f, 6f, thinBorderPaint)

            val colLeftX = MARGIN_H + 10f
            val colRightX = MARGIN_H + (CONTENT_WIDTH / 2f) + 8f
            var sy = y + 16f

            canvas.drawText(if (isHutang) "Debitur / Peminjam:" else "Pelanggan / Pembeli:", colLeftX, sy, labelPaint)
            canvas.drawText(if (isHutang) "Objek Pinjaman:" else "Barang Kredit:", colRightX, sy, labelPaint)
            sy += 12f
            canvas.drawText(credit.customerName.take(34), colLeftX, sy, valuePaint)
            canvas.drawText(credit.productName.take(34), colRightX, sy, valuePaint)
            sy += 14f

            canvas.drawText("NIK (KTP): ${credit.customerKtpNumber.ifBlank { "-" }}", colLeftX, sy, labelPaint)
            canvas.drawText(
                "${if (isHutang) "Total Hutang" else "Harga Kredit"}: ${FormatUtils.formatRupiah(credit.totalPrice)}",
                colRightX,
                sy,
                valuePaint
            )
            sy += 13f

            canvas.drawText("No. HP: ${credit.customerPhone.ifBlank { "-" }}", colLeftX, sy, labelPaint)
            canvas.drawText(
                "${if (isHutang) "Bayar Awal" else "Uang Muka (DP)"}: ${FormatUtils.formatRupiah(credit.downPayment)} • Pokok: ${FormatUtils.formatRupiah(credit.principalFinanced)}",
                colRightX,
                sy,
                labelPaint
            )
            sy += 13f

            canvas.drawText(
                "Angsuran: ${credit.totalInstallments}x (${credit.frequencyEnum().labelId}) @ ${FormatUtils.formatRupiah(credit.installmentAmount)}",
                colLeftX,
                sy,
                valuePaint
            )
            sy += 13f

            val finalDueStr = credit.effectiveFinalDueDateMillis().takeIf { it > 0L }
                ?.let { FormatUtils.formatDate(it) } ?: "-"
            canvas.drawText(
                "Mulai: ${FormatUtils.formatDate(credit.startDateMillis)}  •  Jatuh Tempo Akhir (Lunas): $finalDueStr",
                colLeftX,
                sy,
                labelPaint
            )
            y += summaryHeight + 16f

            // 4. Agreement Clauses (paginated paragraph by paragraph so long templates never clip)
            ensureSpace(24f)
            canvas.drawText("ISI KESEPAKATAN & PASAL PERJANJIAN", MARGIN_H, y, sectionTitlePaint)
            y += 12f

            val paragraphs = resolvedText.split("\n")
            val widthInt = CONTENT_WIDTH.toInt()
            for (para in paragraphs) {
                if (para.isBlank()) {
                    y += 6f
                    continue
                }
                val isClauseHeading = para.startsWith("PASAL ", ignoreCase = true) ||
                    para.startsWith("RINCIAN ", ignoreCase = true) ||
                    para.startsWith("KESEPAKATAN ", ignoreCase = true)
                bodyTextPaint.typeface = if (isClauseHeading) {
                    Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                } else {
                    Typeface.DEFAULT
                }
                val layout = buildStaticLayout(para, bodyTextPaint, widthInt)
                if (y + layout.height > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                }
                canvas.save()
                canvas.translate(MARGIN_H, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 3f
            }
            bodyTextPaint.typeface = Typeface.DEFAULT
            y += 12f

            // 5A. Customer Identity Photos (Foto Pelanggan & Foto KTP Pelanggan otomatis dari Data Pelanggan)
            val faceBmp = decodeBoundedBitmap(customerFacePhotoBase64, maxDimPx = 360)
            val ktpBmp = decodeBoundedBitmap(customerKtpPhotoBase64, maxDimPx = 420)
            if (faceBmp != null || ktpBmp != null) {
                try {
                    val kycSectionHeight = 154f
                    ensureSpace(kycSectionHeight)
                    canvas.drawText(
                        "LAMPIRAN IDENTITAS PELANGGAN (FOTO PELANGGAN & FOTO KTP)",
                        MARGIN_H,
                        y,
                        sectionTitlePaint
                    )
                    y += 9f

                    val gapKyc = 12f
                    val kycCardW = (CONTENT_WIDTH - gapKyc) / 2f
                    val kycCardH = 132f
                    val captionPaint = Paint(labelPaint).apply {
                        textAlign = Paint.Align.CENTER
                        textSize = 8.2f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val emptyPhotoPaint = Paint(labelPaint).apply {
                        textAlign = Paint.Align.CENTER
                        textSize = 8f
                        color = Color.rgb(155, 162, 172)
                    }

                    // Left Box: Foto Pelanggan
                    val faceBox = RectF(MARGIN_H, y, MARGIN_H + kycCardW, y + kycCardH)
                    canvas.drawRoundRect(faceBox, 6f, 6f, boxFillPaint)
                    canvas.drawRoundRect(faceBox, 6f, 6f, thinBorderPaint)
                    canvas.drawText("FOTO PELANGGAN", faceBox.centerX(), faceBox.top + 13f, captionPaint)
                    val faceImgArea = RectF(faceBox.left + 8f, faceBox.top + 18f, faceBox.right - 8f, faceBox.bottom - 8f)
                    if (faceBmp != null) {
                        drawBitmapFitCenter(canvas, faceBmp, faceImgArea)
                    } else {
                        canvas.drawText("(Tidak tersedia)", faceImgArea.centerX(), faceImgArea.centerY() + 3f, emptyPhotoPaint)
                    }

                    // Right Box: Foto KTP Pelanggan
                    val ktpBox = RectF(MARGIN_H + kycCardW + gapKyc, y, PAGE_WIDTH - MARGIN_H, y + kycCardH)
                    canvas.drawRoundRect(ktpBox, 6f, 6f, boxFillPaint)
                    canvas.drawRoundRect(ktpBox, 6f, 6f, thinBorderPaint)
                    canvas.drawText("FOTO KTP PELANGGAN", ktpBox.centerX(), ktpBox.top + 13f, captionPaint)
                    val ktpImgArea = RectF(ktpBox.left + 8f, ktpBox.top + 18f, ktpBox.right - 8f, ktpBox.bottom - 8f)
                    if (ktpBmp != null) {
                        drawBitmapFitCenter(canvas, ktpBmp, ktpImgArea)
                    } else {
                        canvas.drawText("(Tidak tersedia)", ktpImgArea.centerX(), ktpImgArea.centerY() + 3f, emptyPhotoPaint)
                    }

                    y += kycCardH + 14f
                } finally {
                    if (faceBmp != null && !faceBmp.isRecycled) faceBmp.recycle()
                    if (ktpBmp != null && !ktpBmp.isRecycled) ktpBmp.recycle()
                }
            }

            // 5B. Handover Photo ("Foto Serah Terima Barang / Serah Terima Dana")
            val handoverBmp = decodeBoundedBitmap(credit.handoverPhotoBase64, maxDimPx = 420)
            if (handoverBmp != null) {
                try {
                    val photoSectionHeight = 166f
                    ensureSpace(photoSectionHeight)
                    canvas.drawText(
                        if (isHutang) "BUKTI FOTO SERAH TERIMA DANA HUTANG" else "BUKTI FOTO PENERIMAAN / SERAH TERIMA BARANG",
                        MARGIN_H,
                        y,
                        sectionTitlePaint
                    )
                    y += 8f
                    val boxRect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 144f)
                    canvas.drawRoundRect(boxRect, 6f, 6f, boxFillPaint)
                    canvas.drawRoundRect(boxRect, 6f, 6f, thinBorderPaint)
                    drawBitmapFitCenter(canvas, handoverBmp, RectF(boxRect.left + 8f, boxRect.top + 8f, boxRect.right - 8f, boxRect.bottom - 8f))
                    y += 156f
                } finally {
                    if (!handoverBmp.isRecycled) handoverBmp.recycle()
                }
            }

            // 6. 4-Party Signatures Grid (Pihak Pertama, Pihak Kedua, Saksi I, Saksi II)
            val hasWitnesses = effectiveW1Name.isNotBlank() || effectiveW1Sig.isNotBlank() ||
                effectiveW2Name.isNotBlank() || effectiveW2Sig.isNotBlank()
            val sigSectionHeight = if (hasWitnesses) 220f else 118f
            ensureSpace(sigSectionHeight)

            canvas.drawText("TANDA TANGAN PARA PIHAK & SAKSI-SAKSI", MARGIN_H, y, sectionTitlePaint)
            y += 10f

            val gap = 12f
            val cardW = (CONTENT_WIDTH - gap) / 2f
            val cardH = 92f

            // Row 1: Pihak Pertama & Pihak Kedua
            drawSignatureBox(
                canvas = canvas,
                rect = RectF(MARGIN_H, y, MARGIN_H + cardW, y + cardH),
                roleLabel = if (isHutang) "PIHAK PERTAMA (Pemberi Pinjaman)" else "PIHAK PERTAMA (Toko / Penjual)",
                personName = storeName,
                signatureBase64 = effectiveFirstPartySig,
                boxFillPaint = boxFillPaint,
                borderPaint = thinBorderPaint,
                labelPaint = labelPaint,
                namePaint = valuePaint
            )
            drawSignatureBox(
                canvas = canvas,
                rect = RectF(MARGIN_H + cardW + gap, y, PAGE_WIDTH - MARGIN_H, y + cardH),
                roleLabel = if (isHutang) "PIHAK KEDUA (Penerima / Debitur)" else "PIHAK KEDUA (Pelanggan / Pembeli)",
                personName = credit.customerName,
                signatureBase64 = effectiveCustomerSig,
                boxFillPaint = boxFillPaint,
                borderPaint = thinBorderPaint,
                labelPaint = labelPaint,
                namePaint = valuePaint
            )
            y += cardH + 10f

            // Row 2: Saksi I & Saksi II (always rendered when present or as formal witness lines)
            drawSignatureBox(
                canvas = canvas,
                rect = RectF(MARGIN_H, y, MARGIN_H + cardW, y + cardH),
                roleLabel = "SAKSI I",
                personName = effectiveW1Name.ifBlank { "( ................................ )" },
                signatureBase64 = effectiveW1Sig,
                boxFillPaint = boxFillPaint,
                borderPaint = thinBorderPaint,
                labelPaint = labelPaint,
                namePaint = valuePaint
            )
            drawSignatureBox(
                canvas = canvas,
                rect = RectF(MARGIN_H + cardW + gap, y, PAGE_WIDTH - MARGIN_H, y + cardH),
                roleLabel = "SAKSI II",
                personName = effectiveW2Name.ifBlank { "( ................................ )" },
                signatureBase64 = effectiveW2Sig,
                boxFillPaint = boxFillPaint,
                borderPaint = thinBorderPaint,
                labelPaint = labelPaint,
                namePaint = valuePaint
            )

            drawPageFooter(canvas, pageNum, storeName)
            doc.finishPage(page)

            val baos = ByteArrayOutputStream()
            doc.writeTo(baos)
            return baos.toByteArray()
        } finally {
            doc.close()
        }
    }

    private fun drawSignatureBox(
        canvas: Canvas,
        rect: RectF,
        roleLabel: String,
        personName: String,
        signatureBase64: String,
        boxFillPaint: Paint,
        borderPaint: Paint,
        labelPaint: Paint,
        namePaint: Paint
    ) {
        canvas.drawRoundRect(rect, 5f, 5f, boxFillPaint)
        canvas.drawRoundRect(rect, 5f, 5f, borderPaint)

        val roleCentered = Paint(labelPaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 8f
        }
        val nameCentered = Paint(namePaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 8.8f
        }
        val cx = rect.centerX()
        canvas.drawText(roleLabel, cx, rect.top + 13f, roleCentered)

        val sigArea = RectF(rect.left + 10f, rect.top + 17f, rect.right - 10f, rect.bottom - 20f)
        val sigBmp = decodeBoundedBitmap(signatureBase64, maxDimPx = 280)
        if (sigBmp != null) {
            try {
                drawBitmapFitCenter(canvas, sigBmp, sigArea)
            } finally {
                if (!sigBmp.isRecycled) sigBmp.recycle()
            }
        } else {
            val placeholder = Paint(labelPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 8f
                color = Color.rgb(160, 168, 178)
            }
            canvas.drawText("(Belum ditandatangani)", cx, sigArea.centerY() + 3f, placeholder)
        }
        canvas.drawLine(rect.left + 18f, rect.bottom - 17f, rect.right - 18f, rect.bottom - 17f, borderPaint)
        canvas.drawText(personName.take(32), cx, rect.bottom - 6f, nameCentered)
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, storeName: String) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(130, 138, 148)
            textSize = 8f
        }
        val footerY = PAGE_HEIGHT - 18f
        canvas.drawText("Dokumen resmi dibuat otomatis oleh BukuKredit • $storeName", MARGIN_H, footerY, footerPaint)
        val rightPaint = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Halaman $pageNumber", PAGE_WIDTH - MARGIN_H, footerY, rightPaint)
    }

    private fun drawBitmapFitCenter(canvas: Canvas, bmp: Bitmap, dstBounds: RectF) {
        if (bmp.width <= 0 || bmp.height <= 0) return
        val scale = minOf(dstBounds.width() / bmp.width.toFloat(), dstBounds.height() / bmp.height.toFloat())
        val w = bmp.width * scale
        val h = bmp.height * scale
        val left = dstBounds.centerX() - (w / 2f)
        val top = dstBounds.centerY() - (h / 2f)
        val target = RectF(left, top, left + w, top + h)
        canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), target, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun decodeBoundedBitmap(rawBase64: String, maxDimPx: Int): Bitmap? {
        if (rawBase64.isBlank()) return null
        return runCatching {
            val cleaned = rawBase64.substringAfter("base64,", rawBase64).trim()
            // Guard against oversized/corrupted payloads on 2 GB RAM devices (~480 KB decoded max)
            if (cleaned.isEmpty() || cleaned.length > 650_000) return null
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            val safeTarget = maxDimPx.coerceIn(96, 640)
            while (longest / sample > safeTarget * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inMutable = false
                inPreferredConfig = Bitmap.Config.RGB_565 // 50% less RAM for 2 GB devices
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun buildStaticLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2.5f, 1.0f)
                .setIncludePad(false)
                .build()
        } else {
            StaticLayout(text, paint, widthPx, Layout.Alignment.ALIGN_NORMAL, 1.0f, 2.5f, false)
        }
    }

    private fun pruneOldCachedPdfs(dir: File, keepMax: Int) {
        runCatching {
            val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".pdf", true) }
                ?.sortedByDescending { it.lastModified() }
                ?: return
            if (files.size > keepMax) {
                files.drop(keepMax).forEach { runCatching { it.delete() } }
            }
        }
    }

    private fun saveCopyToMediaStoreDownloads(
        context: Context,
        pdfBytes: ByteArray,
        fileName: String
    ): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BukuKredit")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = runCatching { resolver.insert(collection, values) }.getOrNull() ?: return null
        return try {
            val stream = resolver.openOutputStream(uri)
                ?: throw IllegalStateException("Gagal membuka output MediaStore")
            stream.use { out ->
                out.write(pdfBytes)
                out.flush()
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            fileName
        } catch (_: Throwable) {
            // Hapus entri pending yang gagal agar tidak meninggalkan file rusak 0-byte di Downloads
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }
}
