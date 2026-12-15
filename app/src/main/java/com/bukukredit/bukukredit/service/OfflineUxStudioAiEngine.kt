package com.bukukredit.bukukredit.service

import android.graphics.Bitmap
import android.graphics.Color
import com.bukukredit.bukukredit.data.model.AiAccessPreset
import com.bukukredit.bukukredit.data.model.AiFeatureCategory
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppColorPalette
import com.bukukredit.bukukredit.data.preferences.AppFontChoice
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.BlurStylePreset
import com.bukukredit.bukukredit.data.preferences.ButtonSizePreset
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.CornerStylePreset
import com.bukukredit.bukukredit.data.preferences.LayoutDensityPreset
import com.bukukredit.bukukredit.data.preferences.NavBarStylePreset
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptFontStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptPaperTheme
import com.bukukredit.bukukredit.data.preferences.ThemePackage
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Mesin AI Offline Lokal untuk seluruh fitur UX Studio, Guardian Diagnostik,
 * AI Studio Izin Akses Super User, dan Optimasi Performa Perangkat.
 * Berjalan 100% di HP tanpa internet (termasuk Google ML Kit OCR untuk foto nota).
 */
object OfflineUxStudioAiEngine {

    // =========================================================================
    // 1. AI Theme Designer & Full Theme Package Generator (Offline + Logo Hue)
    // =========================================================================
    fun designThemeFromPromptOrLogo(
        promptText: String,
        storeLogoBitmap: Bitmap?,
        storeName: String,
        currentAppearance: AppAppearancePreferences
    ): BusinessAiResult<AiThemeDesignProposal> {
        val lower = promptText.lowercase(Locale.ROOT)
        val paletteFromLogo = storeLogoBitmap?.let { detectPaletteFromLogoBitmap(it) }
        val palette = detectPaletteFromPrompt(lower) ?: paletteFromLogo ?: currentAppearance.colorPalette
        val themeMode = detectThemeModeFromPrompt(lower)
        val font = detectFontFromPrompt(lower)
        val card = detectCardStyleFromPrompt(lower, themeMode)
        val nav = detectNavBarFromPrompt(lower, themeMode)
        val corner = when {
            lower.contains("bulat") || lower.contains("kapsul") || lower.contains("lembut") -> CornerStylePreset.PILL
            lower.contains("kotak") || lower.contains("tegas") || lower.contains("tajam") -> CornerStylePreset.SHARP
            else -> CornerStylePreset.ROUNDED
        }
        val density = when {
            lower.contains("padat") || lower.contains("ringkas") -> LayoutDensityPreset.COMPACT
            lower.contains("lega") || lower.contains("besar") || lower.contains("senior") -> LayoutDensityPreset.SPACIOUS
            else -> LayoutDensityPreset.COMFORTABLE
        }
        val btnSize = when {
            lower.contains("besar") || lower.contains("lapangan") || lower.contains("senior") -> ButtonSizePreset.LARGE
            lower.contains("kecil") || lower.contains("padat") -> ButtonSizePreset.COMPACT
            else -> ButtonSizePreset.NORMAL
        }
        val contrast = if (lower.contains("terang") || lower.contains("lapangan") || lower.contains("kontras")) 0.52f else 0.32f

        val applied = currentAppearance.copy(
            themeMode = themeMode,
            colorPalette = palette,
            fontChoice = font,
            cardStyle = card,
            navBarStyle = nav,
            cornerStyle = corner,
            layoutDensity = density,
            buttonSize = btnSize,
            contrastBoost = contrast
        )

        val designName = "${palette.labelId} • ${themeMode.labelId}"
        val logoNote = if (storeLogoBitmap != null) " dan menyelaraskan warna dominan logo toko" else ""
        return BusinessAiResult.Success(
            data = AiThemeDesignProposal(
                designName = designName,
                designSummary = "AI Offline Lokal menyusun tema ${palette.labelId} (${themeMode.labelId}) untuk ${storeName.ifBlank { "toko Anda" }}$logoNote.",
                appliedAppearance = applied,
                highlights = listOf(
                    "Palet utama: ${palette.labelId}",
                    "Mode layar: ${themeMode.labelId} dengan huruf ${font.labelId}",
                    "Gaya kartu ${card.labelId} & navigasi ${nav.labelId}"
                )
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    fun generateFullThemePackageFromPrompt(
        promptText: String,
        baseAppearance: AppAppearancePreferences,
        baseSound: AppSoundPreferences
    ): BusinessAiResult<ThemePackage> {
        val clean = promptText.trim()
        if (clean.isBlank()) {
            return BusinessAiResult.Error("Tulis dulu prompt gaya paket tema yang Anda inginkan.")
        }
        val lower = clean.lowercase(Locale.ROOT)
        val themeMode = detectThemeModeFromPrompt(lower)
        val palette = detectPaletteFromPrompt(lower) ?: AppColorPalette.EMERALD
        val blurPreset = when {
            lower.contains("solid") || lower.contains("bersih") || lower.contains("hemat") -> BlurStylePreset.OFF
            lower.contains("ios") || lower.contains("iphone") -> BlurStylePreset.IPHONE_IOS_BLUR
            lower.contains("neon") || lower.contains("cyber") -> BlurStylePreset.NEON_GLASS
            lower.contains("aurora") -> BlurStylePreset.LIQUID_AURORA
            lower.contains("kaca") || lower.contains("glass") || lower.contains("blur") -> BlurStylePreset.CRYSTAL_GLASS
            else -> BlurStylePreset.OFF
        }
        val font = detectFontFromPrompt(lower)
        val card = detectCardStyleFromPrompt(lower, themeMode)
        val nav = detectNavBarFromPrompt(lower, themeMode)
        val corner = if (lower.contains("tegas") || lower.contains("kotak")) CornerStylePreset.SHARP else CornerStylePreset.ROUNDED

        val withBlur = if (blurPreset != BlurStylePreset.OFF) {
            baseAppearance.copy(themeMode = themeMode).applyBlurPreset(blurPreset)
        } else {
            baseAppearance.applyBlurPreset(BlurStylePreset.OFF)
        }
        val finalAppearance = withBlur.copy(
            themeMode = themeMode,
            colorPalette = palette,
            fontChoice = font,
            cardStyle = card,
            navBarStyle = nav,
            cornerStyle = corner,
            layoutDensity = LayoutDensityPreset.COMFORTABLE,
            buttonSize = ButtonSizePreset.NORMAL,
            contrastBoost = 0.34f,
            followSystemAutoTheme = false
        )

        val isDark = themeMode in setOf(
            AppThemeMode.DARK, AppThemeMode.MIDNIGHT, AppThemeMode.FOREST,
            AppThemeMode.AMOLED, AppThemeMode.NEON_CYBER, AppThemeMode.GLASS_DARK, AppThemeMode.AURORA_GLASS
        )
        val previewSurfaceHex = when (themeMode) {
            AppThemeMode.AMOLED -> 0xFF000000L
            AppThemeMode.MIDNIGHT -> 0xFF0B1324L
            AppThemeMode.FOREST -> 0xFF0B1C16L
            AppThemeMode.NEON_CYBER -> 0xFF0F1024L
            AppThemeMode.DARK, AppThemeMode.GLASS_DARK, AppThemeMode.AURORA_GLASS -> 0xFF141923L
            AppThemeMode.SEPIA -> 0xFFFBF5E8L
            else -> 0xFFF7FBF9L
        }

        val pkg = ThemePackage(
            id = "ai_offline_theme_${System.currentTimeMillis()}",
            name = "${palette.labelId} (${themeMode.labelId})",
            description = "Paket tema offline dari prompt: $clean",
            author = "AI Offline Lokal",
            version = "1.0",
            isBuiltIn = false,
            previewPrimaryHex = palette.primaryHex,
            previewSurfaceHex = previewSurfaceHex,
            previewIsDark = isDark,
            appearance = finalAppearance,
            sound = baseSound
        )
        return BusinessAiResult.Success(pkg, OfflineAiConnectivity.OFFLINE_MODEL_LABEL)
    }

    // =========================================================================
    // 2. AI Eye Comfort Recommendation (Offline)
    // =========================================================================
    fun recommendComfortMode(
        userSituation: String,
        currentAppearance: AppAppearancePreferences
    ): BusinessAiResult<AiComfortRecommendation> {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val lower = userSituation.lowercase(Locale.ROOT)
        val mode = when {
            lower.contains("besar") || lower.contains("kecil") || lower.contains("tua") ||
                lower.contains("senior") || lower.contains("rabun") || lower.contains("jelas") ->
                EyeComfortMode.LARGE_TEXT_SIMPLE
            lower.contains("lapangan") || lower.contains("matahari") || lower.contains("terik") ||
                lower.contains("luar") || lower.contains("siang") ->
                EyeComfortMode.OUTDOOR_SUNLIGHT
            lower.contains("malam") || lower.contains("gelap") || lower.contains("silau") ||
                lower.contains("redup") || lower.contains("lelah") ->
                EyeComfortMode.NIGHT_COMFORT
            hour >= 19 || hour < 6 -> EyeComfortMode.NIGHT_COMFORT
            hour in 10..15 -> EyeComfortMode.OUTDOOR_SUNLIGHT
            else -> EyeComfortMode.STANDARD
        }

        val reason = "AI Offline memilih ${mode.labelId} (pukul $hour:00): ${mode.subtitle}"
        return BusinessAiResult.Success(
            data = AiComfortRecommendation(
                recommendedMode = mode,
                explanation = reason,
                appliedAppearance = GeminiUxStudioAiService.buildComfortPreset(mode, currentAppearance)
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 3. AI New User Guide (Offline Knowledge Base)
    // =========================================================================
    fun answerNewUserGuide(
        question: String,
        isHutangMode: Boolean
    ): BusinessAiResult<AiUserGuideAnswer> {
        val q = question.lowercase(Locale.ROOT)
        val txWord = if (isHutangMode) "Hutang" else "Kredit"

        val answer = when {
            q.contains("catat") || q.contains("tambah") && (q.contains("kredit") || q.contains("hutang") || q.contains("baru")) ->
                AiUserGuideAnswer(
                    title = "Cara Mencatat $txWord Baru",
                    simpleExplanation = "Anda dapat mencatat transaksi $txWord baru secara lengkap (termasuk DP, cicilan, tanda tangan pelanggan, dan saksi) walau sedang offline.",
                    steps = listOf(
                        "Buka tab $txWord di menu bawah lalu ketuk tombol Tambah (+).",
                        "Pilih pelanggan (tanda tangan pelanggan otomatis terisi) dan pilih barang/paket.",
                        "Isi harga, DP, tenor, dan pola cicilan (Harian/Mingguan/Bulanan).",
                        "Periksa saksi I & II (otomatis terisi dari menu Akun) lalu ketuk Simpan."
                    ),
                    suggestedActionKey = "NEW_CREDIT",
                    suggestedActionLabel = "Buat $txWord Baru"
                )
            q.contains("bayar") || q.contains("cicilan") || q.contains("angsuran") || q.contains("lunas") ->
                AiUserGuideAnswer(
                    title = "Cara Mencatat Pembayaran Cicilan",
                    simpleExplanation = "Pembayaran cicilan langsung mengurangi sisa tagihan dan membuat kwitansi siap cetak/share WhatsApp.",
                    steps = listOf(
                        "Buka tab $txWord lalu ketuk kartu kontrak pelanggan yang ingin dibayar.",
                        "Ketuk tombol Bayar Cicilan di halaman Detail Cicilan.",
                        "Masukkan nominal pembayaran & metode bayar (Tunai/Transfer/QRIS).",
                        "Simpan — lalu Anda bisa langsung bagikan atau cetak kwitansi Bluetooth."
                    ),
                    suggestedActionKey = "CREDITS",
                    suggestedActionLabel = "Buka Daftar $txWord"
                )
            q.contains("ktp") || q.contains("pelanggan") || q.contains("barang") || q.contains("katalog") || q.contains("promo") ->
                AiUserGuideAnswer(
                    title = "Kelola Pelanggan, Katalog & Promo WA",
                    simpleExplanation = "Semua data pelanggan (termasuk scan KTP ML Kit offline & tanda tangan) serta katalog barang tersimpan di menu Data.",
                    steps = listOf(
                        "Buka tab Data di bilah navigasi bawah.",
                        "Pilih tab Pelanggan untuk menambah pelanggan baru atau scan KTP otomatis.",
                        "Pilih tab Katalog untuk menambah barang lengkap dengan foto produknya.",
                        "Gunakan Studio AI -> Promo WA untuk membuat 5 desain kartu promo otomatis."
                    ),
                    suggestedActionKey = "CATALOG",
                    suggestedActionLabel = "Buka Data & Katalog"
                )
            q.contains("kwitansi") || q.contains("struk") || q.contains("print") || q.contains("cetak") ->
                AiUserGuideAnswer(
                    title = "Atur Gaya Kwitansi & Cetak Thermal",
                    simpleExplanation = "Anda bisa mengubah gaya kertas, huruf, logo toko, dan mencetak langsung ke printer Bluetooth thermal.",
                    steps = listOf(
                        "Buka Studio AI -> tab Kwitansi untuk menata tampilan struk digital.",
                        "Buka menu Akun -> Printer Bluetooth untuk menghubungkan printer thermal 58mm/80mm.",
                        "Di Detail Cicilan atau riwayat bayar, ketuk Cetak atau Bagikan WA."
                    ),
                    suggestedActionKey = "RECEIPT_STYLE",
                    suggestedActionLabel = "Atur Gaya Kwitansi"
                )
            q.contains("setoran") || q.contains("kolektor") ->
                AiUserGuideAnswer(
                    title = "Cara Setoran Harian Kolektor",
                    simpleExplanation = "Fitur Setoran Harian memudahkan kolektor melaporkan uang tagihan kepada pemilik toko dengan bukti foto.",
                    steps = listOf(
                        "Buka menu Beranda lalu pilih kartu Setoran Harian.",
                        "Periksa total tagihan yang terkumpul hari ini.",
                        "Masukkan nominal yang disetorkan, lampirkan foto bukti, lalu kirim.",
                        "Pemilik toko dapat memverifikasi dan menyetujui setoran secara transparan."
                    ),
                    suggestedActionKey = "REMITTANCE",
                    suggestedActionLabel = "Buka Setoran Harian"
                )
            q.contains("laporan") || q.contains("kas") || q.contains("excel") || q.contains("nota") ->
                AiUserGuideAnswer(
                    title = "Laporan Arus Kas & Foto Nota",
                    simpleExplanation = "Pantau pemasukan, pengeluaran operasional, prediksi kas AI, serta ekspor Excel/PDF dari menu Laporan.",
                    steps = listOf(
                        "Buka tab Laporan di menu bawah.",
                        "Gunakan tombol Foto Nota AI untuk memindai bon kertas langsung jadi transaksi (bisa offline via ML Kit).",
                        "Ketuk tombol Ekspor untuk menyimpan laporan Excel atau PDF."
                    ),
                    suggestedActionKey = "REPORTS",
                    suggestedActionLabel = "Buka Laporan"
                )
            else ->
                AiUserGuideAnswer(
                    title = "Panduan Cepat BukuKredit (Mode Offline)",
                    simpleExplanation = "BukuKredit tetap bisa dipakai penuh walau tanpa internet — data tersimpan di HP dan otomatis sinkron saat kembali online.",
                    steps = listOf(
                        "Tab Beranda: lihat ringkasan piutang, jatuh tempo, dan tombol cepat AI.",
                        "Tab $txWord: buat akad baru, catat pembayaran cicilan, dan cetak kwitansi/perjanjian.",
                        "Tab Data: kelola pelanggan, katalog barang, foto produk, dan kartu promo WA.",
                        "Tab Akun: atur nama toko, tanda tangan saksi 1 & 2, tema, dan cadangan data."
                    ),
                    suggestedActionKey = "SETTINGS",
                    suggestedActionLabel = "Buka Pengaturan"
                )
        }

        return BusinessAiResult.Success(answer, OfflineAiConnectivity.OFFLINE_MODEL_LABEL)
    }

    // =========================================================================
    // 4. AI Receipt Style Designer (Offline)
    // =========================================================================
    fun designReceiptStyle(
        vibePrompt: String,
        storeName: String,
        currentPrefs: ReceiptDisplayPreferences
    ): BusinessAiResult<AiReceiptStyleProposal> {
        val lower = vibePrompt.lowercase(Locale.ROOT)
        val paper = when {
            lower.contains("gelap") || lower.contains("dark") || lower.contains("mewah") -> ReceiptPaperTheme.DARK_SLATE
            lower.contains("biru") || lower.contains("resmi") || lower.contains("klasik") -> ReceiptPaperTheme.CLASSIC_BLUE
            lower.contains("putih") || lower.contains("bersih") || lower.contains("minimalis") -> ReceiptPaperTheme.CLEAN_WHITE
            else -> ReceiptPaperTheme.THERMAL_CREAM
        }
        val font = when {
            lower.contains("mewah") || lower.contains("elegan") || lower.contains("klasik") -> ReceiptFontStyle.SERIF
            lower.contains("modern") || lower.contains("bersih") -> ReceiptFontStyle.INTER
            lower.contains("tegas") -> ReceiptFontStyle.MONTSERRAT
            else -> ReceiptFontStyle.MONOSPACE
        }
        val divider = when {
            lower.contains("mewah") || lower.contains("resmi") -> ReceiptDividerStyle.DOUBLE
            lower.contains("minimalis") || lower.contains("modern") -> ReceiptDividerStyle.SOLID
            else -> ReceiptDividerStyle.DASHED
        }
        val compact = lower.contains("hemat") || lower.contains("ringkas") || lower.contains("padat")
        val updated = currentPrefs.copy(
            paperTheme = paper,
            fontStyle = font,
            dividerStyle = divider,
            fontSizeSp = if (compact) 12.0f else 13.5f,
            showLogo = true,
            showStoreContact = !compact,
            showBillingDetail = true,
            showRemainingBalance = true,
            showDueDate = true,
            showOfficerName = !compact,
            showFooterNote = true
        )
        return BusinessAiResult.Success(
            data = AiReceiptStyleProposal(
                styleName = "${paper.labelId} • ${font.shortLabel}",
                rationale = "AI Offline menyesuaikan tata letak kwitansi agar jelas dibaca di WhatsApp maupun printer thermal.",
                suggestedFooterNote = "Terima kasih telah bertransaksi di ${storeName.ifBlank { "toko kami" }}. Simpan kwitansi ini sebagai bukti pembayaran yang sah.",
                appliedPrefs = updated
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 5. AI Photo Note to Form (100% On-Device ML Kit OCR Offline)
    // =========================================================================
    suspend fun parsePaperNotePhotoOffline(
        photoBitmap: Bitmap,
        isHutangMode: Boolean
    ): BusinessAiResult<AiPhotoNoteExtraction> {
        val scan = MlKitDocumentScanner.scanFromBitmap(photoBitmap)
            .getOrElse { err ->
                return BusinessAiResult.Error("Gagal membaca foto nota secara offline: ${err.localizedMessage ?: "foto kurang jelas"}")
            }
        val text = scan.fullText
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val lower = text.lowercase(Locale.ROOT)

        // Prioritaskan nominal pada baris yang memuat kata Total / Jumlah / Bayar
        val totalLineAmount = lines
            .filter { l ->
                val ll = l.lowercase(Locale.ROOT)
                ll.contains("total") || ll.contains("jumlah") || ll.contains("bayar") || ll.contains("grand")
            }
            .map { OfflineAiConnectivity.parseIndonesianRupiah(it) }
            .filter { it > 0L }
            .maxOrNull()

        val amount = totalLineAmount
            ?: scan.detectedAmountRupiah
            ?: OfflineAiConnectivity.parseIndonesianRupiah(text)

        val isIncome = lower.contains("pemasukan") || lower.contains("terima") ||
            lower.contains("pendapatan") || lower.contains("setoran masuk") || lower.contains("penjualan tunai")
        val entryType = if (isIncome) EntryType.OTHER_INCOME else EntryType.EXPENSE

        val method = when {
            lower.contains("qris") -> PaymentMethod.QRIS
            lower.contains("transfer") || lower.contains("bca") || lower.contains("bri") ||
                lower.contains("mandiri") || lower.contains("bni") -> PaymentMethod.TRANSFER
            else -> PaymentMethod.TUNAI
        }

        val candidateTitle = lines.firstOrNull { line ->
            line.length in 4..42 && line.any { it.isLetter() } &&
                !line.lowercase(Locale.ROOT).startsWith("tgl") &&
                !line.lowercase(Locale.ROOT).startsWith("no")
        } ?: if (isIncome) "Pemasukan dari Foto Nota" else if (isHutangMode) "Biaya Operasional (Nota)" else "Belanja / Biaya dari Nota"

        val notePreview = lines.take(4).joinToString(" | ").take(180)
        val confidence = if (amount > 0L) {
            "Dipindai ML Kit Offline (${scan.elapsedMs} md • ${scan.lineCount} baris). Mohon periksa kembali nominal sebelum disimpan."
        } else {
            "Teks terbaca ML Kit Offline (${scan.lineCount} baris), tetapi nominal belum terdeteksi — silakan isi manual."
        }

        return BusinessAiResult.Success(
            data = AiPhotoNoteExtraction(
                entryType = entryType,
                title = candidateTitle,
                amountRupiah = amount,
                paymentMethod = method,
                notes = notePreview.ifBlank { "Dicatat dari foto nota (ML Kit Offline)" },
                confidenceSummary = confidence
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MLKIT_MODEL_LABEL
        )
    }

    // =========================================================================
    // 6. AI Product Catalog Formatter (Offline)
    // =========================================================================
    fun formatProductCatalogDraft(
        rawName: String,
        cashPrice: Long,
        defaultMarginPercent: Double,
        isHutangMode: Boolean
    ): BusinessAiResult<AiProductFormatSuggestion> {
        val cleanedInput = rawName.trim()
        if (cleanedInput.isBlank()) {
            return BusinessAiResult.Error("Ketik dulu nama singkat barang/paket.")
        }
        val keepUpper = setOf("TV", "AC", "HP", "LED", "LCD", "HD", "FHD", "UHD", "4K", "RAM", "GB", "TB", "USB", "PC", "DVD", "GPS")
        val cleanName = cleanedInput.replace(Regex("\\s+"), " ").split(' ').joinToString(" ") { token ->
            val u = token.uppercase(Locale.ROOT)
            when {
                u in keepUpper -> u
                u == "INC" || u == "INCH" -> "Inch"
                u == "JT" -> "Juta"
                else -> token.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
        }
        val lower = cleanName.lowercase(Locale.ROOT)
        val category = if (isHutangMode) {
            when {
                lower.contains("harian") -> "Harian"
                lower.contains("bulanan") -> "Bulanan"
                else -> "Mingguan"
            }
        } else {
            when {
                lower.contains("hp") || lower.contains("handphone") || lower.contains("samsung") ||
                    lower.contains("xiaomi") || lower.contains("oppo") || lower.contains("vivo") ||
                    lower.contains("iphone") || lower.contains("realme") -> "Gadget & HP"
                lower.contains("tv") || lower.contains("kulkas") || lower.contains("mesin cuci") ||
                    lower.contains("ac") || lower.contains("kipas") || lower.contains("speaker") ||
                    lower.contains("magic") || lower.contains("blender") -> "Elektronik"
                lower.contains("sofa") || lower.contains("lemari") || lower.contains("kasur") ||
                    lower.contains("meja") || lower.contains("kursi") || lower.contains("springbed") -> "Furniture"
                lower.contains("emas") || lower.contains("cincin") || lower.contains("kalung") ||
                    lower.contains("gelang") -> "Perhiasan & Emas"
                lower.contains("motor") || lower.contains("sepeda") || lower.contains("ban") -> "Otomotif"
                else -> "Kebutuhan Rumah"
            }
        }
        val margin = defaultMarginPercent.coerceIn(10.0, 45.0)
        val creditPrice = if (cashPrice > 0L) {
            OfflineAiConnectivity.roundToNearest((cashPrice * (1.0 + margin / 100.0)).toLong(), 5_000L)
        } else 0L

        val hook = if (isHutangMode) {
            "Proses cepat & syarat ringan untuk $cleanName — angsuran fleksibel!"
        } else {
            "Bawa pulang $cleanName hari ini dengan cicilan ringan & proses mudah!"
        }

        return BusinessAiResult.Success(
            data = AiProductFormatSuggestion(
                cleanName = cleanName,
                suggestedCategory = category,
                recommendedMarginPercent = margin,
                recommendedCreditPrice = creditPrice,
                marketingHook = hook
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 7. AI Daily Audio Briefing (Offline TTS-Ready Script)
    // =========================================================================
    fun generateDailyAudioBriefing(data: LedgerWorkspaceData): BusinessAiResult<AiDailyBriefingScript> {
        val activeCredits = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
        val overdue = activeCredits.filter { it.dueUrgency() == DueUrgency.OVERDUE }
        val dueToday = activeCredits.filter { it.dueUrgency() == DueUrgency.DUE_TODAY }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val todayIn = data.payments
            .filter { it.paidAtMillis >= cal.timeInMillis && it.directionEnum() == CashDirection.IN }
            .sumOf { it.amount }
        val pendingRemit = data.dailyRemittances.count { it.statusEnum() == RemittanceStatus.PENDING }
        val store = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 19 -> "Selamat sore"
            else -> "Selamat malam"
        }

        val spoken = "$greeting tim $store. Hari ini pemasukan tercatat ${FormatUtils.formatRupiah(todayIn)} " +
            "dari ${activeCredits.size} kontrak aktif dengan total piutang ${FormatUtils.formatRupiah(data.totalOutstandingReceivables)}. " +
            "Ada ${dueToday.size} tagihan jatuh tempo hari ini dan ${overdue.size} kontrak menunggak yang perlu diprioritaskan. " +
            (if (pendingRemit > 0) "Terdapat $pendingRemit setoran harian menunggu verifikasi. " else "") +
            "Semangat bertugas hari ini."

        val bullets = buildList {
            add("Pemasukan hari ini: ${FormatUtils.formatRupiah(todayIn)}")
            add("Jatuh tempo hari ini: ${dueToday.size} kontrak | Menunggak: ${overdue.size} kontrak")
            add("Total piutang aktif: ${FormatUtils.formatRupiah(data.totalOutstandingReceivables)} (${activeCredits.size} kontrak)")
            if (pendingRemit > 0) add("Setoran menunggu verifikasi: $pendingRemit laporan")
        }

        return BusinessAiResult.Success(
            data = AiDailyBriefingScript(
                headline = "Ringkasan Harian $store (Offline)",
                spokenScript = spoken,
                bulletHighlights = bullets
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 8. AI Chat Summary & Smart Quick Replies (Offline)
    // =========================================================================
    fun summarizeChatAndSuggestReplies(
        messages: List<SuperUserChatMessage>,
        isMaster: Boolean
    ): BusinessAiResult<AiChatAssistResult> {
        val recent = messages.takeLast(14)
        if (recent.isEmpty()) {
            return BusinessAiResult.Error("Belum ada pesan percakapan untuk diringkas.")
        }
        val last = recent.last()
        val lastText = last.previewText()
        val lastLower = lastText.lowercase(Locale.ROOT)
        val senders = recent.map { it.senderName.ifBlank { it.senderEmail }.ifBlank { "Pengguna" } }.distinct()

        val bullets = listOf(
            "Total ${recent.size} pesan terbaru melibatkan ${senders.joinToString(", ")}.",
            "Pesan terakhir dari ${last.senderName.ifBlank { "pengguna" }}: \"${lastText.take(90)}\"."
        )
        val replies = when {
            lastLower.contains("terima kasih") || lastLower.contains("makasih") -> listOf(
                "Sama-sama, kabari kapan saja jika ada yang perlu dibantu lagi ya!",
                "Siap, terima kasih kembali. Semoga usahanya makin lancar!",
                "Baik, senang bisa membantu."
            )
            lastLower.contains("error") || lastLower.contains("kendala") || lastLower.contains("tidak bisa") -> listOf(
                "Baik, terima kasih laporannya. Akan segera kami cek dan tindak lanjuti ya.",
                "Boleh kirimkan tangkapan layar atau detail langkah saat kendala muncul?",
                "Siap, coba pastikan aplikasi sudah di versi terbaru lalu kami bantu cek."
            )
            lastLower.contains("lisensi") || lastLower.contains("aktif") || lastLower.contains("fitur") -> listOf(
                "Baik, izin akses & status lisensi segera kami periksa dan sesuaikan.",
                "Siap, fitur sudah kami aktifkan — silakan tutup lalu buka ulang aplikasi.",
                "Terima kasih konfirmasinya, mohon tunggu sebentar sedang kami proses."
            )
            isMaster -> listOf(
                "Siap, pesan sudah diterima. Akan segera kami proses ya.",
                "Baik, terima kasih informasinya. Kabari jika masih ada kendala.",
                "Oke, sudah kami catat dan koordinasikan."
            )
            else -> listOf(
                "Siap Admin, terima kasih arahannya!",
                "Baik, segera saya cek dan laksanakan.",
                "Terima kasih, sudah jelas dan sangat membantu."
            )
        }

        return BusinessAiResult.Success(
            data = AiChatAssistResult(summaryBullets = bullets, quickReplies = replies),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 9. AI Due Date Heat Calendar Insight (Offline)
    // =========================================================================
    fun analyzeDueDateInsight(
        dateLabel: String,
        contractsOnDate: List<CreditContract>
    ): BusinessAiResult<AiDueDateInsight> {
        val total = contractsOnDate.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }
        val overdueCnt = contractsOnDate.count { it.dueUrgency() == DueUrgency.OVERDUE }
        val priority = when {
            contractsOnDate.isEmpty() -> "KOSONG"
            overdueCnt >= 3 || contractsOnDate.size >= 8 -> "SANGAT PADAT"
            contractsOnDate.size >= 4 || overdueCnt > 0 -> "PADAT"
            else -> "RINGAN"
        }
        val summary = if (contractsOnDate.isEmpty()) {
            "Tidak ada jadwal jatuh tempo pada $dateLabel. Waktu ideal untuk follow-up tunggakan lama atau promosi katalog."
        } else {
            "Pada $dateLabel terdapat ${contractsOnDate.size} tagihan senilai ${FormatUtils.formatRupiah(total)} ($overdueCnt sudah lewat jatuh tempo)."
        }
        val tips = if (contractsOnDate.isEmpty()) {
            listOf(
                "Manfaatkan hari tenang ini untuk menagih pelanggan yang menunggak sebelumnya.",
                "Bagikan 5 desain kartu promo Status WA untuk menarik pelanggan baru."
            )
        } else {
            listOf(
                "Kirim pengingat WhatsApp H-1 atau pagi hari pukul 08:00 kepada ${contractsOnDate.size} pelanggan.",
                "Dahulukan kunjungan pada nominal tagihan terbesar atau yang sudah melewati jatuh tempo.",
                "Catat pembayaran langsung di tempat agar laporan arus kas harian selalu akurat."
            )
        }
        return BusinessAiResult.Success(
            data = AiDueDateInsight(priorityLabel = priority, summary = summary, actionTips = tips),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 10. AI Paste WhatsApp Message to Payment (Offline NLP Matcher)
    // =========================================================================
    fun parseWhatsAppMessageToPayment(
        rawMessage: String,
        activeCredits: List<CreditContract>
    ): BusinessAiResult<AiParsedWaPayment> {
        val trimmed = rawMessage.trim()
        if (trimmed.isBlank()) {
            return BusinessAiResult.Error("Tempel dulu teks pesan WhatsApp dari pelanggan atau kolektor.")
        }
        if (activeCredits.isEmpty()) {
            return BusinessAiResult.Error("Tidak ada kontrak kredit/hutang aktif untuk dicocokkan.")
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        val amount = OfflineAiConnectivity.parseIndonesianRupiah(trimmed)
        val method = when {
            lower.contains("qris") -> PaymentMethod.QRIS
            lower.contains("tunai") || lower.contains("cash") || lower.contains("titip") -> PaymentMethod.TUNAI
            else -> PaymentMethod.TRANSFER
        }

        // Cocokkan nama pelanggan atau nama barang pada kontrak aktif
        val msgTokens = lower.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        var bestContract: CreditContract? = null
        var bestScore = 0
        for (c in activeCredits) {
            var score = 0
            val custLower = c.customerName.trim().lowercase(Locale.ROOT)
            val prodLower = c.productName.trim().lowercase(Locale.ROOT)
            if (custLower.length >= 3 && lower.contains(custLower)) score += 10
            val custTokens = custLower.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
            score += custTokens.count { it in msgTokens } * 4
            if (prodLower.length >= 3 && lower.contains(prodLower)) score += 3
            if (amount > 0L && abs(c.installmentAmount - amount) <= 5_000L) score += 2
            if (score > bestScore) {
                bestScore = score
                bestContract = c
            }
        }

        val finalAmount = if (amount > 0L) amount else (bestContract?.let { it.installmentAmount.coerceAtMost(it.remainingBalance) } ?: 0L)
        val confidenceNote = if (bestContract != null) {
            "Dicocokkan AI Offline dengan ${bestContract.customerName} (${bestContract.productName}). Periksa nominal sebelum simpan."
        } else {
            "Nominal terbaca AI Offline (${FormatUtils.formatRupiah(finalAmount)}), silakan pilih pelanggan yang sesuai."
        }

        return BusinessAiResult.Success(
            data = AiParsedWaPayment(
                matchedCreditId = bestContract?.id.orEmpty(),
                matchedCustomerName = bestContract?.customerName.orEmpty(),
                amountRupiah = finalAmount,
                paymentMethod = method,
                notes = "Dari pesan WA: ${trimmed.take(80)}",
                confidenceNote = confidenceNote
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 11. AI App Intelligence Maintenance Report & Care Assistant (Offline)
    // =========================================================================
    fun buildOfflineMaintenanceReport(
        snapshot: AppIntelligenceSnapshot,
        digest: TelemetryPrivacySafeDigest,
        selfHealResult: SelfHealCheckResult?
    ): AiMaintenanceReport {
        val score = snapshot.healthScore.coerceIn(40, 100)
        val status = when {
            score >= 85 -> "Optimal"
            score >= 70 -> "Perlu Optimasi Ringan"
            else -> "Perlu Perhatian"
        }
        val batteryMode = when {
            snapshot.batteryLevelPercent <= 20 || snapshot.isOsPowerSave -> AdaptiveBatteryProfile.DEEP_ECO
            snapshot.batteryLevelPercent <= 45 || snapshot.quietHoursNow -> AdaptiveBatteryProfile.SMART_ECO
            snapshot.isCharging -> AdaptiveBatteryProfile.PERFORMANCE
            else -> AdaptiveBatteryProfile.BALANCED
        }
        val reduceEffects = snapshot.smoothnessScore < 85 || snapshot.jankEventsSession >= 5 || snapshot.memoryTelemetry.heapUsagePercent >= 78

        val summary = "Diagnostik AI Offline: Kesehatan aplikasi berada di skor $score/100 ($status) dengan " +
            "baterai ${snapshot.batteryLevelPercent}% dan ${digest.creditsCount} kontrak tercatat. " +
            if (digest.pendingSyncWrites > 0) {
                "Terdapat ${digest.pendingSyncWrites} antrean data lokal yang aman di HP dan akan tersinkron otomatis saat kembali online."
            } else {
                "Seluruh penyimpanan lokal & perlindungan stabilitas berjalan normal tanpa kendala."
            }

        val bugAction = if (selfHealResult != null && selfHealResult.repairedIssuesCount > 0) {
            "Self-Heal memperbaiki ${selfHealResult.repairedIssuesCount} kendala lokal (${selfHealResult.summary})."
        } else {
            "Pelindung stabilitas aktif (total ${snapshot.autoFixesTotal} auto-fix & ${snapshot.bugsBlockedTotal} bug dicegah)."
        }

        val antiLag = if (reduceEffects) {
            "Terdeteksi beban render (${snapshot.jankEventsSession} jank / heap ${snapshot.memoryTelemetry.heapUsagePercent}%) — disarankan matikan blur berat agar tetap mulus 60fps."
        } else {
            "Kelancaran UI terjaga baik (skor ${snapshot.smoothnessScore}/100, memori ${snapshot.memoryTelemetry.heapUsagePercent}%)."
        }

        val batteryAdvice = "Direkomendasikan profil ${batteryMode.labelId} (${batteryMode.descriptionId})."
        val securityNote = "Kebijakan ${snapshot.securityReport.policyVersion} aktif — PIN=${if (snapshot.securityReport.masterPinConfigured) "Aktif" else "Belum disetel"}, Anti-Screenshot=${if (snapshot.securityReport.creditAntiScreenshotEnabled) "Aktif" else "Nonaktif"}."

        val actions = buildList {
            if (reduceEffects) add("Aktifkan pengurangan efek blur/shimmer untuk kelancaran maksimal.")
            if (digest.pendingSyncWrites > 0) add("Saat terhubung internet, tekan Sinkronkan untuk mengirim ${digest.pendingSyncWrites} data offline.")
            if (!snapshot.securityReport.masterPinConfigured) add("Aktifkan PIN Keamanan di menu Akun untuk melindungi data transaksi.")
            add("Lakukan cadangan berkala (Excel/SD Card) agar data usaha selalu aman.")
        }.take(4)

        val narrative = buildString {
            appendLine("Ringkasan: $summary")
            appendLine("• Self-Heal & Bug: $bugAction")
            appendLine("• Kelancaran 60fps: $antiLag")
            appendLine("• Hemat Baterai: $batteryAdvice")
            appendLine("• Keamanan: $securityNote")
            appendLine("Prioritas:")
            actions.forEachIndexed { idx, act -> appendLine("${idx + 1}. $act") }
        }.trim()

        return AiMaintenanceReport(
            overallStatus = status,
            aiHealthScore = score,
            summary = summary,
            bugAndSelfHealAction = bugAction,
            antiLagAction = antiLag,
            batteryPatternAdvice = batteryAdvice,
            securityPolicyUpdateNote = securityNote,
            recommendedBatteryProfile = batteryMode,
            recommendReduceHeavyEffects = reduceEffects,
            priorityActions = actions,
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL,
            streamedNarrative = narrative
        )
    }

    fun buildOfflineCareAssistantReply(
        userQuestion: String,
        snapshot: AppIntelligenceSnapshot,
        appearance: AppAppearancePreferences
    ): String {
        val q = userQuestion.lowercase(Locale.ROOT)
        return when {
            q.contains("lag") || q.contains("lemot") || q.contains("lambat") || q.contains("patah") || q.contains("macet") ->
                "[AI Offline] Skor kelancaran saat ini ${snapshot.smoothnessScore}/100 (memori ${snapshot.memoryTelemetry.heapUsagePercent}%). " +
                    "Agar HP makin ngebut, buka Pengaturan -> Tampilan lalu matikan efek Blur (saat ini: ${appearance.blurPreset.labelId}) dan aktifkan preset Responsif Instan."
            q.contains("baterai") || q.contains("boros") || q.contains("panas") ->
                "[AI Offline] Baterai saat ini ${snapshot.batteryLevelPercent}% dengan profil ${snapshot.activeBatteryProfile.labelId}. " +
                    "Aktifkan Mode Gelap/AMOLED, kurangi blur/shimmer, dan pakai profil Hemat Pintar AI agar baterai lebih awet saat bertugas di lapangan."
            q.contains("offline") || q.contains("sinkron") || q.contains("internet") ->
                "[AI Offline] Semua pencatatan kredit, pembayaran, kwitansi, dan fitur AI offline tetap berjalan normal di HP tanpa internet. " +
                    "Begitu sinyal kembali aktif, data di memori HP akan otomatis tersinkron ke cloud."
            q.contains("aman") || q.contains("pin") || q.contains("keamanan") || q.contains("screenshot") ->
                "[AI Offline] Skor keamanan saat ini ${snapshot.securityScore}/100 (${snapshot.securityReport.integrityStatus}). " +
                    "Pastikan PIN Kunci Aplikasi aktif dan aktifkan Anti-Screenshot Kredit di Pengaturan Keamanan untuk mencegah kebocoran data pelanggan."
            else ->
                "[AI Offline] Kesehatan aplikasi saat ini ${snapshot.healthScore}/100, keamanan ${snapshot.securityScore}/100, dan kelancaran ${snapshot.smoothnessScore}/100. " +
                    "Anda dapat menanyakan cara mengatasi lag, hemat baterai, sinkronisasi offline, atau pengamanan akun."
        }
    }

    // =========================================================================
    // 12. AI Access Permission Planner for Super Admin (Offline NLP)
    // =========================================================================
    fun planFeatureAccessOffline(
        adminPrompt: String,
        targetLicense: SuperUserLicense?,
        isBulkAllActive: Boolean,
        currentSelectedIds: Set<String>
    ): BusinessAiResult<AiAccessPlanProposal> {
        val lower = adminPrompt.trim().lowercase(Locale.ROOT)
        val totalCount = AiManagedFeature.entries.size
        val targetLabel = if (isBulkAllActive || targetLicense == null) "semua Super User aktif" else targetLicense.displayName.ifBlank { targetLicense.email }

        // Preset penuh
        if (lower.contains("buka semua") || lower.contains("aktifkan semua") || lower.contains("full vip") || lower.contains("semua fitur")) {
            return BusinessAiResult.Success(
                AiAccessPlanProposal(
                    planTitle = "Paket Full VIP ($totalCount/$totalCount)",
                    explanation = "AI Offline mengaktifkan seluruh $totalCount fitur AI untuk $targetLabel agar semua kemampuan bisnis, otomatisasi, studio tampilan, keamanan, dan performa terbuka penuh.",
                    recommendedFeatureIds = AiAccessPreset.FULL_VIP.featureIdList(),
                    cautionNote = "Anda tetap bisa mematikan fitur tertentu kapan saja lewat sakelar di bawah."
                ),
                OfflineAiConnectivity.OFFLINE_MODEL_LABEL
            )
        }
        if (lower.contains("tutup semua") || lower.contains("matikan semua") || lower.contains("sembunyikan semua") || lower.contains("kunci semua") || lower.contains("terkunci")) {
            return BusinessAiResult.Success(
                AiAccessPlanProposal(
                    planTitle = "Kunci Semua Fitur AI (0/$totalCount)",
                    explanation = "AI Offline menyembunyikan seluruh $totalCount fitur AI baru untuk $targetLabel sesuai permintaan Anda.",
                    recommendedFeatureIds = emptyList(),
                    cautionNote = "Fitur inti pencatatan kredit & kwitansi tetap berjalan normal."
                ),
                OfflineAiConnectivity.OFFLINE_MODEL_LABEL
            )
        }
        if (lower.contains("bisnis pro") || lower.contains("paket bisnis") || lower.contains("operasional")) {
            return BusinessAiResult.Success(
                AiAccessPlanProposal(
                    planTitle = "Paket Bisnis Pro (${AiAccessPreset.BUSINESS_PRO.features.size}/$totalCount)",
                    explanation = "AI Offline memilih ${AiAccessPreset.BUSINESS_PRO.features.size} fitur inti operasional, penagihan, scan KTP, dan otomatisasi form untuk $targetLabel.",
                    recommendedFeatureIds = AiAccessPreset.BUSINESS_PRO.featureIdList(),
                    cautionNote = "Fitur lanjutan seperti Audit Fraud & Studio Tampilan tetap disembunyikan."
                ),
                OfflineAiConnectivity.OFFLINE_MODEL_LABEL
            )
        }
        if (lower.contains("harian") || lower.contains("starter") || lower.contains("hemat") || lower.contains("dasar") || lower.contains("pemula")) {
            return BusinessAiResult.Success(
                AiAccessPlanProposal(
                    planTitle = "Paket Harian Hemat (${AiAccessPreset.STARTER.features.size}/$totalCount)",
                    explanation = "AI Offline memilih ${AiAccessPreset.STARTER.features.size} fitur harian paling praktis (Tagih WA, Privasi, Kalender, Tempel WA, Suara & Form Bertahap) untuk $targetLabel.",
                    recommendedFeatureIds = AiAccessPreset.STARTER.featureIdList(),
                    cautionNote = "Cocok untuk pemakaian ringan tanpa membebani pengguna baru."
                ),
                OfflineAiConnectivity.OFFLINE_MODEL_LABEL
            )
        }

        // Incremental add/remove or keyword match
        val isRemove = lower.contains("matikan") || lower.contains("sembunyikan") || lower.contains("tutup") || lower.contains("hapus") || lower.contains("nonaktif")
        val isOnly = lower.contains("hanya") || lower.contains("cuma") || lower.contains("khusus")

        val matched = AiManagedFeature.entries.filter { f ->
            val keywords = buildList {
                add(f.id.lowercase(Locale.ROOT))
                add(f.shortTitle.lowercase(Locale.ROOT))
                add(f.category.titleId.lowercase(Locale.ROOT))
                when (f) {
                    AiManagedFeature.AI_BUSINESS_HUB -> addAll(listOf("pusat ai", "suara kolektor", "rute"))
                    AiManagedFeature.AI_CREDIT_RISK -> addAll(listOf("risiko", "skor kredit", "kelayakan"))
                    AiManagedFeature.AI_WHATSAPP_COLLECT -> addAll(listOf("tagih wa", "restruktur", "pesan wa"))
                    AiManagedFeature.AI_CASHFLOW_FRAUD -> addAll(listOf("prediksi kas", "arus kas", "fraud", "audit"))
                    AiManagedFeature.AI_LOYALTY_PRICING -> addAll(listOf("loyal", "repeat", "harga katalog"))
                    AiManagedFeature.AI_PHOTO_NOTE_TO_FORM -> addAll(listOf("foto nota", "bon", "nota"))
                    AiManagedFeature.AI_KTP_VISION_OCR -> addAll(listOf("ktp", "scan ktp", "ocr"))
                    AiManagedFeature.AI_DOC_PHOTO_VERIFY -> addAll(listOf("verifikasi foto", "serah terima"))
                    AiManagedFeature.AI_AGREEMENT_CLAUSE -> addAll(listOf("pasal", "perjanjian", "akad"))
                    AiManagedFeature.AI_PRODUCT_FORMATTER -> addAll(listOf("rapikan produk", "format produk"))
                    AiManagedFeature.AI_GUIDED_CREDIT_FORM -> addAll(listOf("bertahap", "guided"))
                    AiManagedFeature.AI_AUDIO_BRIEFING -> addAll(listOf("suara", "audio", "briefing"))
                    AiManagedFeature.AI_HEAT_CALENDAR -> addAll(listOf("kalender", "jatuh tempo"))
                    AiManagedFeature.AI_PASTE_WA_TRANSACTION -> addAll(listOf("tempel wa", "paste wa"))
                    AiManagedFeature.AI_PRIVACY_SHIELD -> addAll(listOf("privasi", "samarkan"))
                    AiManagedFeature.AI_CHAT_SMART_REPLY -> addAll(listOf("chat", "balasan cepat"))
                    AiManagedFeature.AI_THEME_PACKAGE_CREATOR -> addAll(listOf("paket tema", "tema prompt"))
                    AiManagedFeature.AI_UX_STUDIO_HUB -> addAll(listOf("studio", "promo wa", "perapi data", "kwitansi", "panduan", "kenyamanan mata"))
                    AiManagedFeature.AI_PERFORMANCE_BATTERY -> addAll(listOf("performa", "baterai", "fps", "animasi"))
                    AiManagedFeature.AI_INTELLIGENCE_GUARDIAN -> addAll(listOf("kecerdasan", "self-healing", "self healing", "keamanan", "guardian", "app check", "pin transaksi", "anti-screenshot"))
                }
            }
            keywords.any { kw -> kw.length >= 3 && lower.contains(kw) }
        }

        val resultSet = when {
            matched.isEmpty() -> AiAccessPreset.STARTER.features.map { it.id }.toMutableSet()
            isOnly -> matched.map { it.id }.toMutableSet()
            isRemove -> currentSelectedIds.toMutableSet().apply { removeAll(matched.map { it.id }.toSet()) }
            else -> currentSelectedIds.toMutableSet().apply { addAll(matched.map { it.id }) }
        }

        val sanitized = AiManagedFeature.sanitizeIds(resultSet)
        val title = if (isRemove) "Penonaktifan Fitur Terpilih" else if (isOnly) "Paket Khusus Terpilih" else "Penambahan Izin Fitur AI"
        return BusinessAiResult.Success(
            data = AiAccessPlanProposal(
                planTitle = "$title (${sanitized.size}/$totalCount)",
                explanation = "AI Offline menyesuaikan daftar izin menjadi ${sanitized.size} fitur aktif untuk $targetLabel berdasarkan perintah Anda.",
                recommendedFeatureIds = sanitized,
                cautionNote = "Tinjau daftar centang di bawah lalu tekan Simpan Izin untuk menerapkan."
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // =========================================================================
    // 13. AI Adaptive Performance Auto-Tuner (Offline Device Telemetry)
    // =========================================================================
    fun buildOfflinePerformanceTuningPlan(
        snap: PerformanceAiSnapshot,
        currentAppearance: AppAppearancePreferences
    ): BusinessAiResult<AiPerformanceTuningPlan> {
        val isHot = snap.thermalLevel == ThermalGuardLevel.HOT || snap.thermalLevel == ThermalGuardLevel.CRITICAL
        val isJanky = snap.jankPercent >= 12
        val isMemTight = snap.heapUsagePercent >= 74 || snap.isLowRamDevice
        val isLowBat = (!snap.isCharging && snap.batteryPercent <= 25) || snap.isPowerSaveMode

        val smoothness = when {
            isHot || isLowBat -> AnimationSmoothnessPreset.BATTERY_SAVER
            isJanky || isMemTight -> AnimationSmoothnessPreset.SNAPPY
            snap.displayRefreshRateHz >= 90 && snap.batteryPercent >= 50 -> AnimationSmoothnessPreset.ULTRA_SILK
            else -> AnimationSmoothnessPreset.BALANCED
        }
        val disableBlur = isHot || isJanky || isMemTight || isLowBat
        val disableAmbient = isHot || isLowBat || snap.jankPercent >= 18
        val enableHighHz = snap.displayRefreshRateHz >= 90 && !isHot && !isLowBat && !isJanky
        val photoTier = when {
            isMemTight -> PhotoMemoryTier.MEMORY_SAVER
            snap.totalRamMb >= 6000 && !isHot -> PhotoMemoryTier.HIGH_QUALITY
            else -> PhotoMemoryTier.BALANCED
        }
        val pollSec = when {
            isLowBat || snap.networkPowerTier == NetworkPowerTier.CELLULAR_CONSTRAINED -> 150
            isHot -> 120
            else -> 75
        }

        val highlights = buildList {
            add("Preset animasi optimal: ${smoothness.labelId} (layar ${snap.displayRefreshRateHz}Hz, terukur ${snap.liveFps} fps).")
            if (disableBlur) add("Efek blur berat dimatikan untuk menurunkan beban GPU & panas (${"%.1f".format(snap.batteryTempCelsius)}°C).")
            add("Profil memori foto: ${photoTier.labelId} (heap saat ini ${snap.heapUsagePercent}%).")
            add("Interval sinkronisasi latar disarankan setiap $pollSec detik.")
        }

        val diagnosis = "Analisa AI Offline (Skor ${snap.healthScore}/100): Layar berjalan ${snap.liveFps} fps dengan suhu " +
            "${"%.1f".format(snap.batteryTempCelsius)}°C dan memori ${snap.heapUsagePercent}%. " +
            if (disableBlur) {
                "Meringankan efek visual akan menjaga guliran tetap halus serta menghemat daya baterai."
            } else {
                "Perangkat sangat sehat dan siap memakai animasi ${smoothness.labelId} (saat ini ${currentAppearance.smoothnessPreset.labelId})."
            }

        return BusinessAiResult.Success(
            data = AiPerformanceTuningPlan(
                healthScore = snap.healthScore,
                diagnosisSummary = diagnosis,
                recommendedSmoothness = smoothness,
                disableHeavyBlur = disableBlur,
                disableAmbientMotion = disableAmbient,
                enableHighRefreshRate = enableHighHz,
                recommendedPhotoTier = photoTier,
                recommendedPollIntervalSec = pollSec,
                actionHighlights = highlights
            ),
            modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL
        )
    }

    // ---- Internal Visual & Hue Helpers ----

    private fun detectThemeModeFromPrompt(lower: String): AppThemeMode = when {
        lower.contains("amoled") || lower.contains("hitam pekat") -> AppThemeMode.AMOLED
        lower.contains("neon") || lower.contains("cyber") -> AppThemeMode.NEON_CYBER
        lower.contains("aurora") -> AppThemeMode.AURORA_GLASS
        lower.contains("kaca gelap") || lower.contains("glass dark") -> AppThemeMode.GLASS_DARK
        lower.contains("kaca") || lower.contains("glass") || lower.contains("transparan") -> AppThemeMode.GLASS_LIGHT
        lower.contains("hutan") || lower.contains("forest") -> AppThemeMode.FOREST
        lower.contains("malam") || lower.contains("midnight") -> AppThemeMode.MIDNIGHT
        lower.contains("gelap") || lower.contains("dark") -> AppThemeMode.DARK
        lower.contains("sepia") || lower.contains("kertas") || lower.contains("vintage") -> AppThemeMode.SEPIA
        else -> AppThemeMode.LIGHT
    }

    private fun detectPaletteFromPrompt(lower: String): AppColorPalette? = when {
        lower.contains("emas") || lower.contains("gold") || lower.contains("mewah") -> AppColorPalette.GOLD
        lower.contains("biru") || lower.contains("ocean") || lower.contains("laut") -> AppColorPalette.OCEAN
        lower.contains("indigo") || lower.contains("royal") -> AppColorPalette.INDIGO
        lower.contains("merah") || lower.contains("marun") || lower.contains("crimson") -> AppColorPalette.CRIMSON
        lower.contains("pink") || lower.contains("mawar") || lower.contains("rose") -> AppColorPalette.ROSE
        lower.contains("oranye") || lower.contains("senja") || lower.contains("sunset") -> AppColorPalette.SUNSET
        lower.contains("toska") || lower.contains("teal") -> AppColorPalette.TEAL
        lower.contains("mint") -> AppColorPalette.MINT
        lower.contains("ungu") || lower.contains("violet") || lower.contains("lilac") -> AppColorPalette.VIOLET
        lower.contains("kopi") || lower.contains("coklat") || lower.contains("coffee") -> AppColorPalette.COFFEE
        lower.contains("abu") || lower.contains("minimalis") || lower.contains("grafit") -> AppColorPalette.SLATE
        lower.contains("hijau") || lower.contains("zamrud") || lower.contains("emerald") -> AppColorPalette.EMERALD
        else -> null
    }

    private fun detectFontFromPrompt(lower: String): AppFontChoice = when {
        lower.contains("klasik") || lower.contains("mewah") || lower.contains("serif") -> AppFontChoice.PLAYFAIR
        lower.contains("tegas") || lower.contains("bold") -> AppFontChoice.MONTSERRAT
        lower.contains("bulat") || lower.contains("ramah") -> AppFontChoice.POPPINS
        lower.contains("tech") || lower.contains("cyber") || lower.contains("futuristik") -> AppFontChoice.SPACE_GROTESK
        lower.contains("modern") || lower.contains("bersih") -> AppFontChoice.INTER
        else -> AppFontChoice.OUTFIT_JAKARTA
    }

    private fun detectCardStyleFromPrompt(lower: String, mode: AppThemeMode): CardStylePreset = when {
        mode == AppThemeMode.NEON_CYBER || lower.contains("neon") -> CardStylePreset.NEON_CARD
        mode in setOf(AppThemeMode.GLASS, AppThemeMode.GLASS_LIGHT, AppThemeMode.GLASS_DARK, AppThemeMode.AURORA_GLASS) -> CardStylePreset.GLASS
        lower.contains("datar") || lower.contains("flat") -> CardStylePreset.FLAT
        lower.contains("bayangan") || lower.contains("elegan") -> CardStylePreset.ELEVATED
        else -> CardStylePreset.OUTLINED
    }

    private fun detectNavBarFromPrompt(lower: String, mode: AppThemeMode): NavBarStylePreset = when {
        mode == AppThemeMode.NEON_CYBER -> NavBarStylePreset.NEON_FLOATING
        mode in setOf(AppThemeMode.GLASS, AppThemeMode.GLASS_LIGHT, AppThemeMode.GLASS_DARK, AppThemeMode.AURORA_GLASS) -> NavBarStylePreset.GLASS_DOCK
        lower.contains("standar") || lower.contains("sederhana") -> NavBarStylePreset.STANDARD
        else -> NavBarStylePreset.FLOATING_PILL
    }

    private fun detectPaletteFromLogoBitmap(bitmap: Bitmap): AppColorPalette? {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var cnt = 0L
        val hsv = FloatArray(3)
        for (y in 0 until 24) {
            for (x in 0 until 24) {
                val px = scaled.getPixel(x, y)
                if (Color.alpha(px) < 120) continue
                Color.colorToHSV(px, hsv)
                if (hsv[1] < 0.18f || hsv[2] < 0.12f || hsv[2] > 0.96f) continue
                rSum += Color.red(px); gSum += Color.green(px); bSum += Color.blue(px); cnt++
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        if (cnt == 0L) return null
        val avgColor = Color.rgb((rSum / cnt).toInt(), (gSum / cnt).toInt(), (bSum / cnt).toInt())
        Color.colorToHSV(avgColor, hsv)
        val hue = hsv[0]
        return when {
            hue < 18f || hue >= 340f -> AppColorPalette.CRIMSON
            hue < 42f -> AppColorPalette.SUNSET
            hue < 68f -> AppColorPalette.GOLD
            hue < 155f -> AppColorPalette.EMERALD
            hue < 192f -> AppColorPalette.TEAL
            hue < 235f -> AppColorPalette.OCEAN
            hue < 268f -> AppColorPalette.INDIGO
            hue < 305f -> AppColorPalette.VIOLET
            else -> AppColorPalette.ROSE
        }
    }
}
