package com.bukukredit.bukukredit.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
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
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptFontStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptPaperTheme
import com.bukukredit.bukukredit.data.preferences.ThemePackage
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

// #1: AI Desainer Tema & Gaya Otomatis
data class AiThemeDesignProposal(
    val designName: String,
    val designSummary: String,
    val appliedAppearance: AppAppearancePreferences,
    val highlights: List<String>
)

// #2: AI Penyesuai Kenyamanan Mata & Lingkungan
enum class EyeComfortMode(val labelId: String, val subtitle: String) {
    OUTDOOR_SUNLIGHT(
        "Mode Terik Lapangan",
        "Kontras tinggi, mode terang bersih, tombol besar agar jelas di bawah sinar matahari."
    ),
    NIGHT_COMFORT(
        "Mode Nyaman Malam",
        "Gelap lembut (Biru Malam/AMOLED) agar mata tidak silau saat rekap malam hari."
    ),
    LARGE_TEXT_SIMPLE(
        "Mode Huruf Besar & Sederhana",
        "Huruf diperbesar 118%, tombol ekstra besar, jarak lega untuk pengguna senior."
    ),
    STANDARD(
        "Mode Standar Seimbang",
        "Pengaturan standar rapi dan modern untuk pemakaian kantor harian."
    )
}

data class AiComfortRecommendation(
    val recommendedMode: EyeComfortMode,
    val explanation: String,
    val appliedAppearance: AppAppearancePreferences
)

// #3: AI Pemandu Pengguna Baru & Penjelas Fitur
data class AiUserGuideAnswer(
    val title: String,
    val simpleExplanation: String,
    val steps: List<String>,
    val suggestedActionKey: String,
    val suggestedActionLabel: String
)

// #4: AI Penata Gaya Kwitansi & Nota Digital
data class AiReceiptStyleProposal(
    val styleName: String,
    val rationale: String,
    val suggestedFooterNote: String,
    val appliedPrefs: ReceiptDisplayPreferences
)

// #5: AI Foto Nota / Catatan Kertas ke Formulir
data class AiPhotoNoteExtraction(
    val entryType: EntryType,
    val title: String,
    val amountRupiah: Long,
    val paymentMethod: PaymentMethod,
    val notes: String,
    val confidenceSummary: String
)

// #6: AI Perapi Data Otomatis 1 Ketukan
data class AiCustomerCleanupItem(
    val customerId: String,
    val originalName: String,
    val cleanedName: String,
    val originalPhone: String,
    val cleanedPhone: String,
    val originalAddress: String,
    val cleanedAddress: String,
    val reason: String
)

data class AiProductCleanupItem(
    val productId: String,
    val originalName: String,
    val cleanedName: String,
    val originalCategory: String,
    val cleanedCategory: String,
    val reason: String
)

data class AiCreditCleanupItem(
    val creditId: String,
    val originalCustomerName: String,
    val cleanedCustomerName: String,
    val originalCustomerPhone: String,
    val cleanedCustomerPhone: String,
    val originalCustomerKtp: String,
    val cleanedCustomerKtp: String,
    val originalProductName: String,
    val cleanedProductName: String,
    val originalWitness1Name: String,
    val cleanedWitness1Name: String,
    val originalWitness2Name: String,
    val cleanedWitness2Name: String,
    val statusLabel: String,
    val reason: String
)

data class AiDataCleanupReport(
    val summary: String,
    val customerFixes: List<AiCustomerCleanupItem>,
    val productFixes: List<AiProductCleanupItem>,
    val creditFixes: List<AiCreditCleanupItem> = emptyList()
)

// #7: AI Pelengkap Katalog Otomatis
data class AiProductFormatSuggestion(
    val cleanName: String,
    val suggestedCategory: String,
    val recommendedMarginPercent: Double,
    val recommendedCreditPrice: Long,
    val marketingHook: String
)

// #8: AI Ringkasan Suara Harian (Audio Briefing)
data class AiDailyBriefingScript(
    val headline: String,
    val spokenScript: String,
    val bulletHighlights: List<String>
)

// #9: AI Ringkasan Chat & Balasan Cepat 1 Ketukan
data class AiChatAssistResult(
    val summaryBullets: List<String>,
    val quickReplies: List<String>
)

// #11: AI Kalender Visual Jatuh Tempo (Smart Heat Calendar)
data class AiDueDateInsight(
    val priorityLabel: String,
    val summary: String,
    val actionTips: List<String>
)

// #12: AI Tempel Pesan WA Jadi Transaksi (Paste-to-Record)
data class AiParsedWaPayment(
    val matchedCreditId: String,
    val matchedCustomerName: String,
    val amountRupiah: Long,
    val paymentMethod: PaymentMethod,
    val notes: String,
    val confidenceNote: String
)

// #14: AI Kartu Promo Katalog Siap Share (Status WA)
data class AiPromoCardCopy(
    val badgeText: String,
    val headline: String,
    val subheadline: String,
    val callToAction: String,
    val captionForWa: String
)

/**
 * Mesin AI Tampilan, Kenyamanan, & Produktivitas Harian BukuKredit (Firebase AI Logic).
 * Menggunakan `gemini-4-neon` (dengan failover otomatis `gemini-4-hydrogen`),
 * aman tanpa API key klien (diamankan App Check).
 */
object GeminiUxStudioAiService {
    private const val TAG = "GeminiUxStudioAiService"
    private const val FAST_MODEL = "gemini-4-neon"
    private const val PRO_FLASH_MODEL = "gemini-4-hydrogen"
    private const val PRIMARY_MODEL = FAST_MODEL
    private const val FALLBACK_MODEL = PRO_FLASH_MODEL
    private const val PRIMARY_TIMEOUT_MS = 28_000L
    private const val FALLBACK_TIMEOUT_MS = 40_000L

    private val uxSystemInstruction = content {
        text(
            "Anda adalah Desainer UI/UX & Asisten Produktivitas AI (Gemini 4 Neon) untuk aplikasi BukuKredit Indonesia. " +
                "Selalu gunakan Bahasa Indonesia yang ramah, ringkas, mudah dipahami pemilik toko maupun kolektor lapangan. " +
                "Jangan pernah mengarang ID data, nominal, atau fitur yang tidak diberikan pada konteks."
        )
    }

    private fun buildJsonModel(
        modelName: String,
        schema: Schema,
        temperatureValue: Float = 0.30f
    ): GenerativeModel = Firebase.ai.generativeModel(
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
        systemInstruction = uxSystemInstruction
    )

    private fun isTransientError(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase(Locale.ROOT)
        return msg.contains("timeout") ||
            msg.contains("timed out") ||
            msg.contains("unavailable") ||
            msg.contains("overloaded") ||
            msg.contains("503") ||
            msg.contains("500") ||
            msg.contains("429") ||
            msg.contains("quota") ||
            msg.contains("resource exhausted") ||
            msg.contains("network")
    }

    private fun isAliasResolutionError(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase(Locale.ROOT)
        return msg.contains("not found") ||
            msg.contains("404") ||
            msg.contains("is not supported") ||
            msg.contains("invalid argument")
    }

    private suspend fun executeJsonPrompt(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String,
        attachedBitmap: Bitmap? = null
    ): BusinessAiResult<JSONObject> {
        if (OfflineAiConnectivity.isOfflineNow()) {
            return BusinessAiResult.Error("OFFLINE_NETWORK_UNAVAILABLE")
        }
        val attempts = listOf(
            Triple(PRIMARY_MODEL, primary, PRIMARY_TIMEOUT_MS),
            Triple(FALLBACK_MODEL, fallback, FALLBACK_TIMEOUT_MS)
        )
        var lastError: Throwable? = null
        for ((index, triple) in attempts.withIndex()) {
            val (modelLabel, model, timeoutMs) = triple
            try {
                val rawText = withTimeout(timeoutMs) {
                    val response = if (attachedBitmap != null) {
                        model.generateContent(
                            content {
                                image(attachedBitmap)
                                text(promptText)
                            }
                        )
                    } else {
                        model.generateContent(promptText)
                    }
                    response.text?.trim().orEmpty()
                }
                if (rawText.isBlank()) {
                    throw IllegalStateException("Respons AI kosong.")
                }
                val stripped = rawText
                    .removePrefix("```json")
                    .removePrefix("```JSON")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val firstBrace = stripped.indexOf('{')
                val lastBrace = stripped.lastIndexOf('}')
                val cleanJson = if (firstBrace >= 0 && lastBrace > firstBrace) {
                    stripped.substring(firstBrace, lastBrace + 1)
                } else {
                    stripped
                }
                val parsed = JSONObject(cleanJson)
                return BusinessAiResult.Success(parsed, PRIMARY_MODEL)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = e
                    Log.w(TAG, "Timeout (${timeoutMs}ms) pada model $modelLabel", e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Gagal memanggil $modelLabel: ${e.message}")
                if (OfflineAiConnectivity.isNetworkFailure(e)) {
                    return BusinessAiResult.Error("OFFLINE_NETWORK_UNAVAILABLE")
                }
                if (index == 0 && isTransientError(e) && !isAliasResolutionError(e)) {
                    delay(350L)
                }
            }
        }
        if (OfflineAiConnectivity.isNetworkFailure(lastError)) {
            return BusinessAiResult.Error("OFFLINE_NETWORK_UNAVAILABLE")
        }
        val reason = lastError?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Layanan AI sedang sibuk atau koneksi internet tidak stabil."
        return BusinessAiResult.Error("Gagal memproses AI: $reason")
    }

    private fun isOfflineErrorResult(res: BusinessAiResult.Error): Boolean =
        res.message == "OFFLINE_NETWORK_UNAVAILABLE" || OfflineAiConnectivity.isOfflineNow()

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotBlank()) add(item)
            }
        }
    }

    // ========================== SCHEMAS ==========================

    private val themeDesignSchema = Schema.obj(
        properties = mapOf(
            "designName" to Schema.string("Nama konsep tema singkat 2-4 kata"),
            "designSummary" to Schema.string("Penjelasan singkat alasan pemilihan warna & gaya (1-2 kalimat)"),
            "themeMode" to Schema.enumeration(
                listOf("LIGHT", "SEPIA", "DARK", "MIDNIGHT", "FOREST", "AMOLED", "GLASS_LIGHT", "GLASS_DARK"),
                "Mode latar tema"
            ),
            "colorPalette" to Schema.enumeration(
                listOf(
                    "EMERALD", "OCEAN", "INDIGO", "CRIMSON", "ROSE", "SUNSET", "AMBER",
                    "GOLD", "TEAL", "MINT", "VIOLET", "COFFEE", "SLATE", "IOS_BLUE",
                    "ONE_UI_BLUE", "HYPER_ORANGE", "PIXEL_CLAY", "CRYSTAL_AQUA"
                ),
                "Palet warna utama"
            ),
            "fontChoice" to Schema.enumeration(
                listOf("OUTFIT_JAKARTA", "INTER", "POPPINS", "MONTSERRAT", "SPACE_GROTESK", "PLAYFAIR"),
                "Pilihan jenis huruf"
            ),
            "cardStyle" to Schema.enumeration(
                listOf("ELEVATED", "OUTLINED", "GLASS", "FROSTED_GLASS", "GRADIENT_GLASS", "FLAT"),
                "Gaya kartu UI"
            ),
            "navBarStyle" to Schema.enumeration(
                listOf("STANDARD", "FLOATING_PILL", "GLASS_DOCK", "ROUNDED_TOP", "COMPACT_ICONS"),
                "Gaya bilah navigasi bawah"
            ),
            "cornerStyle" to Schema.enumeration(listOf("SHARP", "ROUNDED", "PILL"), "Kelengkungan sudut"),
            "layoutDensity" to Schema.enumeration(listOf("COMPACT", "COMFORTABLE", "SPACIOUS"), "Kepadatan tata letak"),
            "buttonSize" to Schema.enumeration(listOf("COMPACT", "NORMAL", "LARGE", "EXTRA_LARGE"), "Ukuran tombol"),
            "contrastBoost" to Schema.double("Penguat kontras antara 0.15 sampai 0.70"),
            "highlights" to Schema.array(Schema.string("1 poin keunggulan tema"), "2-3 poin singkat")
        )
    )

    private val themePackageSchema = Schema.obj(
        properties = mapOf(
            "packageName" to Schema.string("Nama paket tema kreatif 2-4 kata dalam Bahasa Indonesia"),
            "description" to Schema.string("Deskripsi singkat gaya paket tema 1-2 kalimat"),
            "themeMode" to Schema.enumeration(
                listOf("LIGHT", "SEPIA", "DARK", "MIDNIGHT", "FOREST", "AMOLED", "NEON_CYBER", "GLASS_LIGHT", "GLASS_DARK", "AURORA_GLASS"),
                "Mode latar tema"
            ),
            "colorPalette" to Schema.enumeration(
                listOf(
                    "EMERALD", "OCEAN", "INDIGO", "CRIMSON", "ROSE", "SUNSET", "AMBER",
                    "GOLD", "TEAL", "MINT", "VIOLET", "COFFEE", "SLATE", "IOS_BLUE",
                    "ONE_UI_BLUE", "HYPER_ORANGE", "PIXEL_CLAY", "CRYSTAL_AQUA",
                    "MIST_LILAC", "LEAF_GREEN", "LIQUID_CRYSTAL", "MOUNTAIN_SPRING"
                ),
                "Palet warna utama paket tema"
            ),
            "blurPreset" to Schema.enumeration(
                listOf(
                    "OFF", "WINDOWS_11_MICA", "IPHONE_IOS_BLUR", "HARMONY_OS_BLUR",
                    "SOFT_FROST", "CRYSTAL_GLASS", "LIQUID_AURORA", "GOLDEN_MIST",
                    "SAPPHIRE_FROST", "SMOKED_GLASS", "NEON_GLASS"
                ),
                "Preset efek kaca & blur"
            ),
            "fontChoice" to Schema.enumeration(
                listOf("OUTFIT_JAKARTA", "INTER", "POPPINS", "MONTSERRAT", "SPACE_GROTESK", "PLAYFAIR"),
                "Jenis huruf utama"
            ),
            "cardStyle" to Schema.enumeration(
                listOf("ELEVATED", "OUTLINED", "GLASS", "FROSTED_GLASS", "NEON_CARD", "GRADIENT_GLASS", "FLAT"),
                "Gaya kartu UI"
            ),
            "navBarStyle" to Schema.enumeration(
                listOf("STANDARD", "FLOATING_PILL", "GLASS_DOCK", "NEON_FLOATING", "ROUNDED_TOP", "COMPACT_ICONS"),
                "Gaya navigasi bawah"
            ),
            "cornerStyle" to Schema.enumeration(listOf("SHARP", "ROUNDED", "PILL"), "Kelengkungan sudut"),
            "layoutDensity" to Schema.enumeration(listOf("COMPACT", "COMFORTABLE", "SPACIOUS"), "Kepadatan tata letak"),
            "buttonSize" to Schema.enumeration(listOf("COMPACT", "NORMAL", "LARGE", "EXTRA_LARGE"), "Ukuran tombol"),
            "contrastBoost" to Schema.double("Penguat kontras teks antara 0.18 sampai 0.65")
        )
    )

    private val comfortSchema = Schema.obj(
        properties = mapOf(
            "mode" to Schema.enumeration(
                listOf("OUTDOOR_SUNLIGHT", "NIGHT_COMFORT", "LARGE_TEXT_SIMPLE", "STANDARD"),
                "Mode kenyamanan mata terbaik"
            ),
            "explanation" to Schema.string("Penjelasan 1-2 kalimat kenapa mode ini paling nyaman untuk kondisi pengguna")
        )
    )

    private val userGuideSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Judul panduan singkat"),
            "simpleExplanation" to Schema.string("Penjelasan bahasa sederhana tanpa istilah teknis (1-2 kalimat)"),
            "steps" to Schema.array(Schema.string("Langkah singkat bernomor"), "3-5 langkah praktis"),
            "suggestedActionKey" to Schema.enumeration(
                listOf("NEW_CREDIT", "CREDITS", "REPORTS", "CATALOG", "REMITTANCE", "RECEIPT_STYLE", "SETTINGS", "NONE"),
                "Menu yang paling relevan dibuka"
            ),
            "suggestedActionLabel" to Schema.string("Label tombol pintas singkat misal Buka Menu Kredit")
        )
    )

    private val receiptStyleSchema = Schema.obj(
        properties = mapOf(
            "styleName" to Schema.string("Nama gaya kwitansi misal Elegan Profesional"),
            "rationale" to Schema.string("Alasan pemilihan gaya kwitansi 1-2 kalimat"),
            "paperTheme" to Schema.enumeration(
                listOf("THERMAL_CREAM", "CLEAN_WHITE", "CLASSIC_BLUE", "DARK_SLATE"),
                "Tema kertas kwitansi"
            ),
            "fontStyle" to Schema.enumeration(
                listOf("MONOSPACE", "ROBOTO_MONO", "SANS", "INTER", "POPPINS", "MONTSERRAT", "OUTFIT", "SERIF"),
                "Gaya huruf kwitansi"
            ),
            "dividerStyle" to Schema.enumeration(listOf("DASHED", "SOLID", "DOUBLE"), "Gaya garis pemisah"),
            "fontSizeSp" to Schema.double("Ukuran font struk antara 11.5 sampai 15.5"),
            "showLogo" to Schema.boolean("Tampilkan logo toko"),
            "showStoreContact" to Schema.boolean("Tampilkan alamat & nomor HP toko"),
            "showBillingDetail" to Schema.boolean("Tampilkan rincian total & DP"),
            "showRemainingBalance" to Schema.boolean("Tampilkan sisa tagihan"),
            "showDueDate" to Schema.boolean("Tampilkan jatuh tempo berikutnya"),
            "showOfficerName" to Schema.boolean("Tampilkan nama petugas/kolektor"),
            "suggestedFooterNote" to Schema.string("Saran kalimat penutup kwitansi yang sopan & meyakinkan")
        )
    )

    private val photoNoteSchema = Schema.obj(
        properties = mapOf(
            "entryType" to Schema.enumeration(listOf("EXPENSE", "OTHER_INCOME"), "EXPENSE untuk pengeluaran/belanja/biaya, OTHER_INCOME untuk pemasukan lain"),
            "title" to Schema.string("Judul transaksi singkat & rapi"),
            "amountRupiah" to Schema.integer("Total nominal rupiah bulat tanpa titik"),
            "paymentMethod" to Schema.enumeration(listOf("TUNAI", "TRANSFER", "QRIS"), "Metode pembayaran"),
            "notes" to Schema.string("Ringkasan rincian item atau catatan dari foto nota"),
            "confidenceSummary" to Schema.string("Keterangan singkat hasil pembacaan foto nota")
        )
    )

    private val dataCleanupSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Ringkasan temuan kerapian data 1-2 kalimat"),
            "customerFixes" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "customerId" to Schema.string("ID pelanggan persis dari input"),
                        "cleanedName" to Schema.string("Nama rapi dengan huruf kapital awal kata"),
                        "cleanedPhone" to Schema.string("Nomor HP rapi format 08... atau 628... tanpa spasi/strip aneh"),
                        "cleanedAddress" to Schema.string("Alamat rapi & jelas"),
                        "reason" to Schema.string("Alasan singkat perbaikan")
                    )
                ),
                "Daftar pelanggan yang benar-benar perlu dirapikan (maks 8)"
            ),
            "productFixes" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "productId" to Schema.string("ID produk persis dari input"),
                        "cleanedName" to Schema.string("Nama produk rapi & profesional"),
                        "cleanedCategory" to Schema.string("Kategori standar yang rapi"),
                        "reason" to Schema.string("Alasan singkat perbaikan")
                    )
                ),
                "Daftar produk yang benar-benar perlu dirapikan (maks 8)"
            ),
            "creditFixes" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "creditId" to Schema.string("Kode kontrak persis seperti K1, K2 dari input"),
                        "cleanedCustomerName" to Schema.string("Nama pelanggan/debitur rapi huruf kapital awal kata"),
                        "cleanedCustomerPhone" to Schema.string("Nomor HP rapi format 08... tanpa spasi/strip"),
                        "cleanedProductName" to Schema.string("Nama barang/paket pinjaman rapi & profesional"),
                        "cleanedWitness1Name" to Schema.string("Nama saksi 1 rapi atau kosong jika tidak ada"),
                        "cleanedWitness2Name" to Schema.string("Nama saksi 2 rapi atau kosong jika tidak ada"),
                        "reason" to Schema.string("Alasan singkat perbaikan data kontrak kredit")
                    )
                ),
                "Daftar kontrak kredit/hutang yang perlu dirapikan (maks 12)"
            )
        )
    )

    private val productFormatterSchema = Schema.obj(
        properties = mapOf(
            "cleanName" to Schema.string("Nama barang/paket rapi, jelas, dan menarik untuk katalog"),
            "suggestedCategory" to Schema.string("Kategori paling cocok misal Elektronik, Perabot, Kendaraan, Gadget, Fashion, Harian/Mingguan/Bulanan"),
            "recommendedMarginPercent" to Schema.double("Persentase margin/jasa wajar antara 10 sampai 45"),
            "recommendedCreditPrice" to Schema.integer("Rekomendasi harga kredit/total pengembalian bulat rupiah"),
            "marketingHook" to Schema.string("Kalimat promosi singkat 1 baris untuk menjelaskan ke pelanggan")
        )
    )

    private val dailyBriefingSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string("Judul singkat briefing hari ini"),
            "spokenScript" to Schema.string("Naskah suara Bahasa Indonesia natural berdurasi 15-25 detik (maksimal 65 kata), tanpa simbol aneh atau markdown, siap dibacakan TTS"),
            "bulletHighlights" to Schema.array(Schema.string("1 poin angka/prioritas penting"), "3 poin singkat")
        )
    )

    private val chatAssistSchema = Schema.obj(
        properties = mapOf(
            "summaryBullets" to Schema.array(Schema.string("1 poin inti percakapan terbaru"), "2-3 poin singkat"),
            "quickReplies" to Schema.array(Schema.string("1 pilihan balasan cepat sopan & siap kirim"), "Tepat 3 pilihan balasan")
        )
    )

    private val dueDateInsightSchema = Schema.obj(
        properties = mapOf(
            "priorityLabel" to Schema.enumeration(listOf("AMAN", "PADAT", "KRITIS"), "Status kepadatan tanggal"),
            "summary" to Schema.string("Analisa singkat beban penagihan tanggal ini (1-2 kalimat)"),
            "actionTips" to Schema.array(Schema.string("1 tips penagihan praktis"), "2-3 tips konkret")
        )
    )

    private val pasteWaPaymentSchema = Schema.obj(
        properties = mapOf(
            "matchedCreditId" to Schema.string("ID kontrak aktif yang paling cocok dari daftar, atau kosong jika tidak cocok"),
            "matchedCustomerName" to Schema.string("Nama pelanggan/debitur yang terdeteksi dari pesan"),
            "amountRupiah" to Schema.integer("Nominal pembayaran bulat dalam rupiah"),
            "paymentMethod" to Schema.enumeration(listOf("TUNAI", "TRANSFER", "QRIS"), "Metode pembayaran"),
            "notes" to Schema.string("Catatan singkat dari pesan WA misal Transfer BCA a.n Budi"),
            "confidenceNote" to Schema.string("Penjelasan singkat tingkat kecocokan data")
        )
    )

    private val promoCardCopySchema = Schema.obj(
        properties = mapOf(
            "badgeText" to Schema.string("Label stiker pendek 2-3 kata misal PROMO CICILAN RINGAN"),
            "headline" to Schema.string("Judul promo utama maksimal 6 kata yang menarik perhatian"),
            "subheadline" to Schema.string("Subjudul singkat 1 kalimat menonjolkan cicilan ringan & proses cepat"),
            "callToAction" to Schema.string("Ajakan aksi singkat misal Hubungi WA Sekarang!"),
            "captionForWa" to Schema.string("Caption WhatsApp Status siap tempel dalam Bahasa Indonesia yang persuasif")
        )
    )

    private val promoCardDesignsSchema = Schema.obj(
        properties = mapOf(
            "designs" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "designTitle" to Schema.string("Nama konsep desain singkat 2-4 kata misal Elegan Emerald Gold"),
                        "layoutStyle" to Schema.enumeration(
                            listOf(
                                "LUXURY_GRADIENT",
                                "EDITORIAL_LIGHT",
                                "BOLD_SPLIT_BANNER",
                                "MIDNIGHT_NEON_GLASS",
                                "WARM_MAGAZINE_SHOWCASE"
                            ),
                            "Jenis tata letak poster (masing-masing dari 5 desain harus memakai layoutStyle berbeda)"
                        ),
                        "primaryHex" to Schema.string("Warna utama format hex 6 digit misal #0D5C46"),
                        "accentHex" to Schema.string("Warna aksen kontras format hex 6 digit misal #F59E0B"),
                        "secondaryHex" to Schema.string("Warna pendukung latar format hex 6 digit misal #0F172A"),
                        "badgeText" to Schema.string("Label stiker pendek 2-3 kata huruf kapital"),
                        "headline" to Schema.string("Judul promo punchy maksimal 6 kata yang berbeda untuk tiap desain"),
                        "subheadline" to Schema.string("Subjudul 1 kalimat singkat & jelas"),
                        "callToAction" to Schema.string("Ajakan aksi singkat misal Chat WA Sekarang!"),
                        "captionForWa" to Schema.string("Caption WhatsApp Status Bahasa Indonesia siap pakai"),
                        "designPromptUsed" to Schema.string("Prompt pembuatan desain lengkap 1-2 kalimat dalam Bahasa Indonesia yang menjelaskan gaya visual, warna, foto produk, dan nuansa desain ini")
                    )
                ),
                "Tepat 5 variasi desain kartu promo Status WA yang berbeda gaya, warna, dan copywriting"
            )
        )
    )

    // Lazy models (fast primary + pro-flash fallback for snappy UX)
    private val themePrimary by lazy { buildJsonModel(PRIMARY_MODEL, themeDesignSchema, 0.45f) }
    private val themeFallback by lazy { buildJsonModel(FALLBACK_MODEL, themeDesignSchema, 0.45f) }

    private val themePkgPrimary by lazy { buildJsonModel(PRIMARY_MODEL, themePackageSchema, 0.55f) }
    private val themePkgFallback by lazy { buildJsonModel(FALLBACK_MODEL, themePackageSchema, 0.55f) }

    private val comfortPrimary by lazy { buildJsonModel(PRIMARY_MODEL, comfortSchema, 0.25f) }
    private val comfortFallback by lazy { buildJsonModel(FALLBACK_MODEL, comfortSchema, 0.25f) }

    private val guidePrimary by lazy { buildJsonModel(PRIMARY_MODEL, userGuideSchema, 0.30f) }
    private val guideFallback by lazy { buildJsonModel(FALLBACK_MODEL, userGuideSchema, 0.30f) }

    private val receiptPrimary by lazy { buildJsonModel(PRIMARY_MODEL, receiptStyleSchema, 0.35f) }
    private val receiptFallback by lazy { buildJsonModel(FALLBACK_MODEL, receiptStyleSchema, 0.35f) }

    private val photoNotePrimary by lazy { buildJsonModel(PRIMARY_MODEL, photoNoteSchema, 0.15f) }
    private val photoNoteFallback by lazy { buildJsonModel(FALLBACK_MODEL, photoNoteSchema, 0.15f) }

    private val cleanupPrimary by lazy { buildJsonModel(PRIMARY_MODEL, dataCleanupSchema, 0.15f) }
    private val cleanupFallback by lazy { buildJsonModel(FALLBACK_MODEL, dataCleanupSchema, 0.15f) }

    private val productFmtPrimary by lazy { buildJsonModel(PRIMARY_MODEL, productFormatterSchema, 0.25f) }
    private val productFmtFallback by lazy { buildJsonModel(FALLBACK_MODEL, productFormatterSchema, 0.25f) }

    private val briefingPrimary by lazy { buildJsonModel(PRIMARY_MODEL, dailyBriefingSchema, 0.35f) }
    private val briefingFallback by lazy { buildJsonModel(FALLBACK_MODEL, dailyBriefingSchema, 0.35f) }

    private val chatAssistPrimary by lazy { buildJsonModel(PRIMARY_MODEL, chatAssistSchema, 0.40f) }
    private val chatAssistFallback by lazy { buildJsonModel(FALLBACK_MODEL, chatAssistSchema, 0.40f) }

    private val dueInsightPrimary by lazy { buildJsonModel(PRIMARY_MODEL, dueDateInsightSchema, 0.25f) }
    private val dueInsightFallback by lazy { buildJsonModel(FALLBACK_MODEL, dueDateInsightSchema, 0.25f) }

    private val pasteWaPrimary by lazy { buildJsonModel(PRIMARY_MODEL, pasteWaPaymentSchema, 0.15f) }
    private val pasteWaFallback by lazy { buildJsonModel(FALLBACK_MODEL, pasteWaPaymentSchema, 0.15f) }

    private val promoPrimary by lazy { buildJsonModel(PRIMARY_MODEL, promoCardCopySchema, 0.60f) }
    private val promoFallback by lazy { buildJsonModel(FALLBACK_MODEL, promoCardCopySchema, 0.60f) }

    private val promoMultiPrimary by lazy { buildJsonModel(PRIMARY_MODEL, promoCardDesignsSchema, 0.72f) }
    private val promoMultiFallback by lazy { buildJsonModel(FALLBACK_MODEL, promoCardDesignsSchema, 0.72f) }

    // ========================== #1: AI THEME DESIGNER ==========================

    suspend fun designThemeFromPromptOrLogo(
        promptText: String,
        storeLogoBitmap: Bitmap?,
        storeName: String,
        currentAppearance: AppAppearancePreferences
    ): BusinessAiResult<AiThemeDesignProposal> {
        val cleanPrompt = promptText.trim().ifBlank {
            "Rancang tema toko profesional, bersih, elegan, dan mudah dibaca untuk usaha $storeName."
        }
        val prompt = buildString {
            appendLine("Rancang konfigurasi tampilan aplikasi BukuKredit sesuai keinginan pengguna.")
            appendLine("Nama toko: ${storeName.ifBlank { "Usaha Kredit" }}")
            appendLine("Permintaan gaya pengguna: $cleanPrompt")
            if (storeLogoBitmap != null) {
                appendLine("Logo toko terlampir pada gambar. Cocokkan palet warna utama agar selaras dengan warna dominan logo toko.")
            }
            appendLine("Pastikan kontras teks selalu tinggi dan nyaman dipakai untuk mencatat transaksi kredit setiap hari.")
        }
        return when (val res = executeJsonPrompt(themePrimary, themeFallback, prompt, storeLogoBitmap)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.designThemeFromPromptOrLogo(cleanPrompt, storeLogoBitmap, storeName, currentAppearance)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                val themeMode = enumValueOr(j.optString("themeMode"), currentAppearance.themeMode)
                val palette = enumValueOr(j.optString("colorPalette"), currentAppearance.colorPalette)
                val font = enumValueOr(j.optString("fontChoice"), currentAppearance.fontChoice)
                val card = enumValueOr(j.optString("cardStyle"), currentAppearance.cardStyle)
                val nav = enumValueOr(j.optString("navBarStyle"), currentAppearance.navBarStyle)
                val corner = enumValueOr(j.optString("cornerStyle"), currentAppearance.cornerStyle)
                val density = enumValueOr(j.optString("layoutDensity"), currentAppearance.layoutDensity)
                val btnSize = enumValueOr(j.optString("buttonSize"), currentAppearance.buttonSize)
                val contrast = j.optDouble("contrastBoost", 0.30).toFloat().coerceIn(0.15f, 0.70f)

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
                BusinessAiResult.Success(
                    data = AiThemeDesignProposal(
                        designName = j.optString("designName", "Tema Kustom AI"),
                        designSummary = j.optString("designSummary", "Tema disesuaikan dengan identitas usaha Anda."),
                        appliedAppearance = applied,
                        highlights = j.optJSONArray("highlights").toStringList()
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    /**
     * Membuat 1 Paket Tema lengkap (`ThemePackage`) langsung dari prompt pengguna
     * untuk disimpan ke daftar Paket Tema & langsung diterapkan.
     */
    suspend fun generateFullThemePackageFromPrompt(
        promptText: String,
        baseAppearance: AppAppearancePreferences,
        baseSound: AppSoundPreferences
    ): BusinessAiResult<ThemePackage> {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isBlank()) {
            return BusinessAiResult.Error("Tulis dulu prompt gaya paket tema yang Anda inginkan.")
        }
        val prompt = buildString {
            appendLine("Buat 1 Paket Tema lengkap untuk aplikasi BukuKredit berdasarkan permintaan pengguna berikut:")
            appendLine("Prompt pengguna: \"$cleanPrompt\"")
            appendLine("Pilih kombinasi mode latar, palet warna, efek kaca/blur (pilih OFF jika pengguna ingin bersih/solid), jenis huruf, gaya kartu, navigasi bawah, sudut, dan kontras yang harmonis serta enak dibaca.")
        }
        return when (val res = executeJsonPrompt(themePkgPrimary, themePkgFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.generateFullThemePackageFromPrompt(cleanPrompt, baseAppearance, baseSound)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                val themeMode = enumValueOr(j.optString("themeMode"), AppThemeMode.LIGHT)
                val palette = enumValueOr(j.optString("colorPalette"), AppColorPalette.EMERALD)
                val blurPreset = enumValueOr(j.optString("blurPreset"), BlurStylePreset.OFF)
                val font = enumValueOr(j.optString("fontChoice"), AppFontChoice.INTER)
                val card = enumValueOr(j.optString("cardStyle"), CardStylePreset.OUTLINED)
                val nav = enumValueOr(j.optString("navBarStyle"), NavBarStylePreset.FLOATING_PILL)
                val corner = enumValueOr(j.optString("cornerStyle"), CornerStylePreset.ROUNDED)
                val density = enumValueOr(j.optString("layoutDensity"), LayoutDensityPreset.COMFORTABLE)
                val btnSize = enumValueOr(j.optString("buttonSize"), ButtonSizePreset.NORMAL)
                val contrast = j.optDouble("contrastBoost", 0.30).toFloat().coerceIn(0.18f, 0.65f)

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
                    layoutDensity = density,
                    buttonSize = btnSize,
                    contrastBoost = contrast,
                    followSystemAutoTheme = false
                )

                val isDark = themeMode == AppThemeMode.DARK ||
                    themeMode == AppThemeMode.MIDNIGHT ||
                    themeMode == AppThemeMode.FOREST ||
                    themeMode == AppThemeMode.AMOLED ||
                    themeMode == AppThemeMode.NEON_CYBER ||
                    themeMode == AppThemeMode.GLASS_DARK ||
                    themeMode == AppThemeMode.AURORA_GLASS

                val previewSurfaceHex = when (themeMode) {
                    AppThemeMode.AMOLED -> 0xFF000000L
                    AppThemeMode.MIDNIGHT -> 0xFF0B1324L
                    AppThemeMode.FOREST -> 0xFF0B1C16L
                    AppThemeMode.NEON_CYBER -> 0xFF0F1024L
                    AppThemeMode.DARK, AppThemeMode.GLASS_DARK, AppThemeMode.AURORA_GLASS -> 0xFF141923L
                    AppThemeMode.SEPIA -> 0xFFFBF5E8L
                    else -> 0xFFF7FBF9L
                }

                val pkgName = j.optString("packageName", "Tema AI Kustom").trim().ifBlank { "Tema AI Kustom" }
                val pkgDesc = j.optString("description", "Paket tema buatan AI dari prompt: $cleanPrompt")
                    .trim()
                    .ifBlank { "Paket tema buatan AI dari prompt: $cleanPrompt" }

                val themePkg = ThemePackage(
                    id = "ai_theme_${System.currentTimeMillis()}",
                    name = pkgName,
                    description = pkgDesc,
                    author = "AI Generator",
                    version = "1.0",
                    isBuiltIn = false,
                    previewPrimaryHex = palette.primaryHex,
                    previewSurfaceHex = previewSurfaceHex,
                    previewIsDark = isDark,
                    appearance = finalAppearance,
                    sound = baseSound
                )
                BusinessAiResult.Success(themePkg, res.modelUsed)
            }
        }
    }

    // ========================== #2: AI EYE COMFORT & ENVIRONMENT ==========================

    fun buildComfortPreset(
        mode: EyeComfortMode,
        currentAppearance: AppAppearancePreferences
    ): AppAppearancePreferences = when (mode) {
        EyeComfortMode.OUTDOOR_SUNLIGHT -> currentAppearance.copy(
            themeMode = AppThemeMode.LIGHT,
            cardStyle = CardStylePreset.OUTLINED,
            contrastBoost = 0.65f,
            fontScale = 1.08f,
            buttonSize = ButtonSizePreset.LARGE,
            layoutDensity = LayoutDensityPreset.COMFORTABLE,
            blurCardsEnabled = false
        )
        EyeComfortMode.NIGHT_COMFORT -> currentAppearance.copy(
            themeMode = AppThemeMode.MIDNIGHT,
            cardStyle = CardStylePreset.ELEVATED,
            contrastBoost = 0.28f,
            fontScale = 1.03f,
            buttonSize = ButtonSizePreset.NORMAL,
            layoutDensity = LayoutDensityPreset.COMFORTABLE
        )
        EyeComfortMode.LARGE_TEXT_SIMPLE -> currentAppearance.copy(
            themeMode = AppThemeMode.LIGHT,
            cardStyle = CardStylePreset.OUTLINED,
            contrastBoost = 0.55f,
            fontScale = 1.18f,
            buttonSize = ButtonSizePreset.EXTRA_LARGE,
            layoutDensity = LayoutDensityPreset.SPACIOUS,
            cornerStyle = CornerStylePreset.ROUNDED,
            blurCardsEnabled = false
        )
        EyeComfortMode.STANDARD -> currentAppearance.copy(
            themeMode = AppThemeMode.LIGHT,
            cardStyle = CardStylePreset.OUTLINED,
            contrastBoost = 0.25f,
            fontScale = 1.0f,
            buttonSize = ButtonSizePreset.NORMAL,
            layoutDensity = LayoutDensityPreset.COMFORTABLE
        )
    }

    suspend fun recommendComfortModeWithGemini(
        userSituation: String,
        currentAppearance: AppAppearancePreferences
    ): BusinessAiResult<AiComfortRecommendation> {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val prompt = buildString {
            appendLine("Pilih 1 mode kenyamanan mata terbaik untuk pengguna aplikasi BukuKredit.")
            appendLine("Jam lokal perangkat sekarang: $hour:00")
            appendLine("Kondisi/keluhan pengguna: ${userSituation.ifBlank { "Pemakaian rutin sesuai jam sekarang" }}")
            appendLine("Pilihan mode: OUTDOOR_SUNLIGHT (terik matahari/lapangan), NIGHT_COMFORT (malam/ruangan redup), LARGE_TEXT_SIMPLE (huruf besar/pengguna senior/mudah dibaca), STANDARD (kantor biasa).")
        }
        return when (val res = executeJsonPrompt(comfortPrimary, comfortFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.recommendComfortMode(userSituation, currentAppearance)
            } else res
            is BusinessAiResult.Success -> {
                val mode = enumValueOr(res.data.optString("mode"), EyeComfortMode.STANDARD)
                BusinessAiResult.Success(
                    data = AiComfortRecommendation(
                        recommendedMode = mode,
                        explanation = res.data.optString("explanation", mode.subtitle),
                        appliedAppearance = buildComfortPreset(mode, currentAppearance)
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #3: AI NEW USER GUIDE ==========================

    suspend fun answerNewUserGuide(
        question: String,
        roleLabel: String,
        isHutangMode: Boolean
    ): BusinessAiResult<AiUserGuideAnswer> {
        val modeWord = if (isHutangMode) "Hutang Piutang" else "Kredit Barang"
        val prompt = buildString {
            appendLine("Pengguna baru aplikasi BukuKredit (Peran: $roleLabel, Mode: $modeWord) bertanya:")
            appendLine("\"$question\"")
            appendLine("Menu yang tersedia di BukuKredit:")
            appendLine("- Beranda: ringkasan piutang, jatuh tempo, Setoran Harian, Pusat AI Bisnis, Mode Privasi, Ringkasan Suara, Kalender Jatuh Tempo, Tempel WA.")
            appendLine("- Kredit/Hutang: tambah transaksi baru (bisa Mode Bertahap 3 Langkah), catat bayar cicilan, cetak/share kwitansi, perjanjian hukum.")
            appendLine("- Katalog: data pelanggan/debitur (Scan KTP AI) & barang/paket (Format Katalog AI & Kartu Promo WA).")
            appendLine("- Laporan: arus kas harian/bulanan, Foto Nota ke Laporan (AI), Prediksi Kas, Audit Fraud, Ekspor Excel/PDF.")
            appendLine("- Pengaturan: tema & kenyamanan mata, kwitansi digital, printer Bluetooth, staf/kolektor, pembagian wilayah, cadangan data.")
            appendLine("Jawab dengan bahasa sehari-hari yang sangat sederhana dan langsung bisa dipraktikkan.")
        }
        return when (val res = executeJsonPrompt(guidePrimary, guideFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.answerNewUserGuide(question, isHutangMode)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                BusinessAiResult.Success(
                    data = AiUserGuideAnswer(
                        title = j.optString("title", "Panduan BukuKredit"),
                        simpleExplanation = j.optString("simpleExplanation", ""),
                        steps = j.optJSONArray("steps").toStringList(),
                        suggestedActionKey = j.optString("suggestedActionKey", "NONE"),
                        suggestedActionLabel = j.optString("suggestedActionLabel", "Buka Menu")
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #4: AI RECEIPT STYLIST ==========================

    suspend fun designReceiptStyle(
        vibePrompt: String,
        storeName: String,
        currentPrefs: ReceiptDisplayPreferences
    ): BusinessAiResult<AiReceiptStyleProposal> {
        val prompt = buildString {
            appendLine("Rancang tata letak dan gaya kwitansi digital profesional untuk usaha \"$storeName\".")
            appendLine("Permintaan gaya pengguna: ${vibePrompt.ifBlank { "Rapi, profesional, mudah dibaca di WhatsApp maupun cetak thermal" }}")
            appendLine("Berikan tema kertas, jenis huruf, garis pemisah, ukuran huruf, elemen penting, dan kalimat footer yang meyakinkan.")
        }
        return when (val res = executeJsonPrompt(receiptPrimary, receiptFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.designReceiptStyle(vibePrompt, storeName, currentPrefs)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                val updated = currentPrefs.copy(
                    paperTheme = enumValueOr(j.optString("paperTheme"), currentPrefs.paperTheme),
                    fontStyle = enumValueOr(j.optString("fontStyle"), currentPrefs.fontStyle),
                    dividerStyle = enumValueOr(j.optString("dividerStyle"), currentPrefs.dividerStyle),
                    fontSizeSp = j.optDouble("fontSizeSp", currentPrefs.fontSizeSp.toDouble()).toFloat().coerceIn(11.5f, 15.5f),
                    showLogo = j.optBoolean("showLogo", true),
                    showStoreContact = j.optBoolean("showStoreContact", true),
                    showBillingDetail = j.optBoolean("showBillingDetail", true),
                    showRemainingBalance = j.optBoolean("showRemainingBalance", true),
                    showDueDate = j.optBoolean("showDueDate", true),
                    showOfficerName = j.optBoolean("showOfficerName", true),
                    showFooterNote = true
                )
                BusinessAiResult.Success(
                    data = AiReceiptStyleProposal(
                        styleName = j.optString("styleName", "Kwitansi Profesional AI"),
                        rationale = j.optString("rationale", "Tata letak kwitansi dioptimalkan agar rapi dan jelas."),
                        suggestedFooterNote = j.optString(
                            "suggestedFooterNote",
                            "Terima kasih atas pembayaran Anda. Simpan kwitansi ini sebagai bukti sah."
                        ),
                        appliedPrefs = updated
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #5: AI PHOTO-TO-FORM ==========================

    suspend fun parsePaperNotePhotoToForm(
        photoBitmap: Bitmap,
        isHutangMode: Boolean
    ): BusinessAiResult<AiPhotoNoteExtraction> {
        val prompt = buildString {
            appendLine("Baca foto nota belanja, bon kertas, atau catatan transaksi tulisan tangan ini untuk dicatat ke Laporan Arus Kas BukuKredit.")
            appendLine("Mode aplikasi: ${if (isHutangMode) "Hutang Piutang" else "Kredit Barang"}.")
            appendLine("Ekstrak jenis transaksi (EXPENSE untuk pengeluaran/belanja/operasional, OTHER_INCOME untuk pemasukan lain), judul transaksi singkat, total rupiah bulat, metode pembayaran (CASH/TRANSFER/QRIS), dan ringkasan catatan.")
        }
        return when (val res = executeJsonPrompt(photoNotePrimary, photoNoteFallback, prompt, photoBitmap)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.parsePaperNotePhotoOffline(photoBitmap, isHutangMode)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                val typeRaw = j.optString("entryType", "EXPENSE")
                val entryType = if (typeRaw.equals("OTHER_INCOME", ignoreCase = true)) {
                    EntryType.OTHER_INCOME
                } else {
                    EntryType.EXPENSE
                }
                val methodRaw = j.optString("paymentMethod", "TUNAI")
                val method = if (methodRaw.equals("CASH", ignoreCase = true)) {
                    PaymentMethod.TUNAI
                } else {
                    enumValueOr(methodRaw, PaymentMethod.TUNAI)
                }
                BusinessAiResult.Success(
                    data = AiPhotoNoteExtraction(
                        entryType = entryType,
                        title = j.optString("title", "Catatan dari Foto Nota").ifBlank { "Catatan dari Foto Nota" },
                        amountRupiah = j.optLong("amountRupiah", 0L).coerceAtLeast(0L),
                        paymentMethod = method,
                        notes = j.optString("notes", ""),
                        confidenceSummary = j.optString("confidenceSummary", "Hasil pembacaan otomatis dari foto nota.")
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #6: AI SMART DATA CLEANER ==========================

    private fun normalizeIndonesianPersonName(raw: String): String {
        val collapsed = raw.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isBlank()) return collapsed
        val hasMixedCase = collapsed.any { it.isUpperCase() } && collapsed.any { it.isLowerCase() }
        if (hasMixedCase && collapsed == raw.trim() && !collapsed.contains("  ")) {
            // Check if any word starts with lowercase letter (e.g. "Budi santoso")
            val words = collapsed.split(' ')
            val allStartProper = words.all { w ->
                w.isEmpty() || !w[0].isLetter() || w[0].isUpperCase()
            }
            if (allStartProper) return collapsed
        }
        val uppercaseTokens = setOf("HJ", "H", "DR", "DRS", "ST", "SE", "SH", "SP", "PT", "CV", "UD", "TB")
        return collapsed.split(' ').joinToString(" ") { token ->
            val stripped = token.trimEnd('.')
            val upper = stripped.uppercase(Locale.ROOT)
            when {
                token.isBlank() -> ""
                upper in uppercaseTokens && token.length <= 4 ->
                    if (token.endsWith('.')) "$upper." else upper
                else -> token.lowercase(Locale.ROOT).replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                }
            }
        }
    }

    private fun normalizeIndonesianPhone(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.length < 8) return trimmed
        return when {
            digitsOnly.startsWith("620") && digitsOnly.length >= 11 -> "0" + digitsOnly.drop(3)
            digitsOnly.startsWith("628") && digitsOnly.length in 10..15 -> "0" + digitsOnly.drop(2)
            digitsOnly.startsWith("8") && digitsOnly.length in 9..13 -> "0$digitsOnly"
            else -> digitsOnly
        }
    }

    private fun normalizeIndonesianAddress(raw: String): String {
        val collapsed = raw.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isBlank()) return ""
        val isAllLowerOrAllUpper = collapsed.none { it.isUpperCase() } || collapsed.none { it.isLowerCase() }
        var result = if (isAllLowerOrAllUpper) {
            collapsed.split(' ').joinToString(" ") { word ->
                val clean = word.lowercase(Locale.ROOT)
                when (clean) {
                    "rt", "rw", "rt.", "rw.", "dk", "dki" -> clean.uppercase(Locale.ROOT)
                    "jl", "jl." -> "Jl."
                    "gg", "gg." -> "Gg."
                    "no", "no." -> "No."
                    "kec", "kec." -> "Kec."
                    "kab", "kab." -> "Kab."
                    "ds", "ds." -> "Ds."
                    "kel", "kel." -> "Kel."
                    "kp", "kp." -> "Kp."
                    "blok" -> "Blok"
                    else -> clean.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                    }
                }
            }
        } else {
            collapsed
        }
        result = result
            .replace(Regex("\\b(rt|rw)\\s*0?(\\d{1,3})\\b", RegexOption.IGNORE_CASE)) { m ->
                "${m.groupValues[1].uppercase(Locale.ROOT)} ${m.groupValues[2].padStart(2, '0')}"
            }
        return result
    }

    private fun normalizeCatalogTitle(raw: String): String {
        val collapsed = raw.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isBlank()) return ""
        val allLowerOrUpper = collapsed.none { it.isUpperCase() } || collapsed.none { it.isLowerCase() }
        if (!allLowerOrUpper && collapsed == raw.trim()) return collapsed
        val keepUpper = setOf("TV", "AC", "HP", "LED", "LCD", "HD", "FHD", "UHD", "4K", "RAM", "GB", "TB", "USB", "BT", "PC", "DVD", "GPS", "WA")
        return collapsed.split(' ').joinToString(" ") { token ->
            val upper = token.uppercase(Locale.ROOT)
            if (upper in keepUpper) upper
            else token.lowercase(Locale.ROOT).replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        }
    }

    private fun buildLocalCustomerCleanup(c: Customer): AiCustomerCleanupItem? {
        val cleanName = normalizeIndonesianPersonName(c.name).ifBlank { c.name }
        val cleanPhone = normalizeIndonesianPhone(c.phone).ifBlank { c.phone }
        val cleanAddr = normalizeIndonesianAddress(c.address).ifBlank { c.address }
        val reasons = mutableListOf<String>()
        if (cleanName != c.name) reasons += "Merapikan huruf kapital & spasi nama"
        if (cleanPhone != c.phone) reasons += "Menyeragamkan format nomor HP/WA (08...)"
        if (cleanAddr != c.address) reasons += "Merapikan penulisan alamat"
        if (reasons.isEmpty()) return null
        return AiCustomerCleanupItem(
            customerId = c.id,
            originalName = c.name,
            cleanedName = cleanName,
            originalPhone = c.phone,
            cleanedPhone = cleanPhone,
            originalAddress = c.address,
            cleanedAddress = cleanAddr,
            reason = reasons.joinToString(", ")
        )
    }

    private fun buildLocalProductCleanup(p: ProductItem, isHutangMode: Boolean): AiProductCleanupItem? {
        val cleanName = normalizeCatalogTitle(p.name).ifBlank { p.name }
        val defaultCat = if (isHutangMode) "Pinjaman Tunai" else "Umum"
        val cleanCat = normalizeCatalogTitle(p.category).ifBlank { defaultCat }
        val reasons = mutableListOf<String>()
        if (cleanName != p.name) reasons += "Merapikan penulisan nama produk"
        if (cleanCat != p.category) reasons += if (p.category.isBlank()) "Melengkapi kategori kosong" else "Menyeragamkan penulisan kategori"
        if (reasons.isEmpty()) return null
        return AiProductCleanupItem(
            productId = p.id,
            originalName = p.name,
            cleanedName = cleanName,
            originalCategory = p.category,
            cleanedCategory = cleanCat,
            reason = reasons.joinToString(", ")
        )
    }

    private fun buildLocalCreditCleanup(
        c: CreditContract,
        cleanedCustomersById: Map<String, AiCustomerCleanupItem>,
        cleanedProductsById: Map<String, AiProductCleanupItem>,
        customersById: Map<String, Customer>
    ): AiCreditCleanupItem? {
        val linkedCustFix = cleanedCustomersById[c.customerId]
        val linkedCust = customersById[c.customerId]
        val linkedProdFix = cleanedProductsById[c.productId]

        val baseCustName = normalizeIndonesianPersonName(c.customerName).ifBlank { c.customerName }
        val cleanCustName = linkedCustFix?.cleanedName?.ifBlank { baseCustName } ?: baseCustName

        val rawPhone = c.customerPhone.ifBlank { linkedCust?.phone.orEmpty() }
        val basePhone = normalizeIndonesianPhone(rawPhone).ifBlank { c.customerPhone }
        val cleanPhone = linkedCustFix?.cleanedPhone?.ifBlank { basePhone } ?: basePhone

        val rawKtp = c.customerKtpNumber.ifBlank { linkedCust?.ktpNumber.orEmpty() }
        val cleanKtp = if (rawKtp.isBlank()) "" else FormatUtils.normalizeKtp(rawKtp)

        val baseProdName = normalizeCatalogTitle(c.productName).ifBlank { c.productName }
        val cleanProdName = linkedProdFix?.cleanedName?.ifBlank { baseProdName } ?: baseProdName

        val cleanWitness1 = if (c.witness1Name.isBlank()) "" else normalizeIndonesianPersonName(c.witness1Name)
        val cleanWitness2 = if (c.witness2Name.isBlank()) "" else normalizeIndonesianPersonName(c.witness2Name)

        val reasons = mutableListOf<String>()
        if (cleanCustName != c.customerName) reasons += "Merapikan nama pelanggan di kontrak"
        if (cleanPhone != c.customerPhone) reasons += if (c.customerPhone.isBlank()) "Melengkapi nomor HP dari data pelanggan" else "Menyeragamkan nomor HP kontrak"
        if (cleanKtp != c.customerKtpNumber) reasons += if (c.customerKtpNumber.isBlank()) "Melengkapi NIK dari data pelanggan" else "Merapikan format NIK"
        if (cleanProdName != c.productName) reasons += "Merapikan nama barang/paket kontrak"
        if (cleanWitness1 != c.witness1Name || cleanWitness2 != c.witness2Name) reasons += "Merapikan penulisan nama saksi"
        if (reasons.isEmpty()) return null

        val statusLabel = if (c.statusEnum() == CreditStatus.PAID_OFF) "Lunas" else "Aktif"
        return AiCreditCleanupItem(
            creditId = c.id,
            originalCustomerName = c.customerName,
            cleanedCustomerName = cleanCustName,
            originalCustomerPhone = c.customerPhone,
            cleanedCustomerPhone = cleanPhone,
            originalCustomerKtp = c.customerKtpNumber,
            cleanedCustomerKtp = cleanKtp,
            originalProductName = c.productName,
            cleanedProductName = cleanProdName,
            originalWitness1Name = c.witness1Name,
            cleanedWitness1Name = cleanWitness1,
            originalWitness2Name = c.witness2Name,
            cleanedWitness2Name = cleanWitness2,
            statusLabel = statusLabel,
            reason = reasons.joinToString(", ")
        )
    }

    suspend fun auditAndCleanWorkspaceData(
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiDataCleanupReport> {
        val customerSample = data.customers.take(40)
        val productSample = data.products.take(40)
        val creditSample = data.credits.take(45)
        if (customerSample.isEmpty() && productSample.isEmpty() && creditSample.isEmpty()) {
            return BusinessAiResult.Error("Belum ada data pelanggan, katalog, atau kontrak kredit untuk dirapikan.")
        }
        val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG

        // Short stable aliases (C1, P1, K1...) so Gemini never mangles Firestore IDs
        val customerByAlias = linkedMapOf<String, Customer>()
        val customerById = customerSample.associateBy { it.id }
        val allCustomersById = data.customers.associateBy { it.id }
        val customerByLowerName = customerSample.associateBy { it.name.trim().lowercase(Locale.ROOT) }
        customerSample.forEachIndexed { idx, c -> customerByAlias["C${idx + 1}"] = c }

        val productByAlias = linkedMapOf<String, ProductItem>()
        val productById = productSample.associateBy { it.id }
        val productByLowerName = productSample.associateBy { it.name.trim().lowercase(Locale.ROOT) }
        productSample.forEachIndexed { idx, p -> productByAlias["P${idx + 1}"] = p }

        val creditByAlias = linkedMapOf<String, CreditContract>()
        val creditById = creditSample.associateBy { it.id }
        creditSample.forEachIndexed { idx, k -> creditByAlias["K${idx + 1}"] = k }

        // Deterministic baseline fixes (customers, products, AND credit contracts)
        val mergedCustFixes = linkedMapOf<String, AiCustomerCleanupItem>()
        customerSample.forEach { c ->
            buildLocalCustomerCleanup(c)?.let { mergedCustFixes[c.id] = it }
        }
        val mergedProdFixes = linkedMapOf<String, AiProductCleanupItem>()
        productSample.forEach { p ->
            buildLocalProductCleanup(p, isHutangMode)?.let { mergedProdFixes[p.id] = it }
        }
        val mergedCreditFixes = linkedMapOf<String, AiCreditCleanupItem>()
        creditSample.forEach { k ->
            buildLocalCreditCleanup(k, mergedCustFixes, mergedProdFixes, allCustomersById)?.let {
                mergedCreditFixes[k.id] = it
            }
        }

        val prompt = buildString {
            appendLine("Periksa daftar pelanggan, produk katalog, dan kontrak kredit/hutang di bawah ini. Temukan HANYA data yang berantakan (huruf kecil semua/CAPS LOCK berantakan, spasi ganda, format nomor HP aneh, singkatan alamat tidak rapi, nama barang/kategori atau nama saksi pada kontrak kredit tidak seragam).")
            appendLine("Gunakan kode singkat persis seperti C1, P1, K1 pada field customerId/productId/creditId. Jangan pernah mengosongkan nomor HP, alamat, atau nama yang sebelumnya terisi.")
            if (customerByAlias.isNotEmpty()) {
                appendLine("PELANGGAN:")
                customerByAlias.forEach { (alias, c) ->
                    appendLine("$alias | nama=${c.name} | hp=${c.phone} | alamat=${c.address}")
                }
            }
            if (productByAlias.isNotEmpty()) {
                appendLine("PRODUK:")
                productByAlias.forEach { (alias, p) ->
                    appendLine("$alias | nama=${p.name} | kategori=${p.category}")
                }
            }
            if (creditByAlias.isNotEmpty()) {
                appendLine("KONTRAK KREDIT:")
                creditByAlias.forEach { (alias, k) ->
                    appendLine("$alias | pelanggan=${k.customerName} | hp=${k.customerPhone} | barang=${k.productName} | saksi1=${k.witness1Name} | saksi2=${k.witness2Name}")
                }
            }
        }

        val aiRes = executeJsonPrompt(cleanupPrimary, cleanupFallback, prompt)
        var aiSummary = ""
        var modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL

        if (aiRes is BusinessAiResult.Success) {
            modelUsed = aiRes.modelUsed
            val j = aiRes.data
            aiSummary = j.optString("summary", "").trim()

            val custArr = j.optJSONArray("customerFixes")
            if (custArr != null) {
                for (i in 0 until custArr.length()) {
                    val item = custArr.optJSONObject(i) ?: continue
                    val rawKey = item.optString("customerId").trim()
                        .removePrefix("id=")
                        .removePrefix("ID=")
                        .trim()
                    val orig = customerByAlias[rawKey.uppercase(Locale.ROOT)]
                        ?: customerById[rawKey]
                        ?: customerByLowerName[rawKey.lowercase(Locale.ROOT)]
                        ?: continue
                    val rawCleanName = item.optString("cleanedName", "").trim().ifBlank { orig.name }
                    val rawCleanPhone = item.optString("cleanedPhone", "").trim().let {
                        if (it.isBlank()) orig.phone else normalizeIndonesianPhone(it).ifBlank { it }
                    }
                    val rawCleanAddr = item.optString("cleanedAddress", "").trim().ifBlank { orig.address }
                    if (rawCleanName != orig.name || rawCleanPhone != orig.phone || rawCleanAddr != orig.address) {
                        mergedCustFixes[orig.id] = AiCustomerCleanupItem(
                            customerId = orig.id,
                            originalName = orig.name,
                            cleanedName = rawCleanName,
                            originalPhone = orig.phone,
                            cleanedPhone = rawCleanPhone,
                            originalAddress = orig.address,
                            cleanedAddress = rawCleanAddr,
                            reason = item.optString("reason", "Perapian AI untuk nama, nomor HP & alamat").ifBlank {
                                "Perapian AI untuk nama, nomor HP & alamat"
                            }
                        )
                    }
                }
            }

            val prodArr = j.optJSONArray("productFixes")
            if (prodArr != null) {
                for (i in 0 until prodArr.length()) {
                    val item = prodArr.optJSONObject(i) ?: continue
                    val rawKey = item.optString("productId").trim()
                        .removePrefix("id=")
                        .removePrefix("ID=")
                        .trim()
                    val orig = productByAlias[rawKey.uppercase(Locale.ROOT)]
                        ?: productById[rawKey]
                        ?: productByLowerName[rawKey.lowercase(Locale.ROOT)]
                        ?: continue
                    val rawCleanName = item.optString("cleanedName", "").trim().ifBlank { orig.name }
                    val rawCleanCat = item.optString("cleanedCategory", "").trim().ifBlank { orig.category }
                    if (rawCleanName != orig.name || rawCleanCat != orig.category) {
                        mergedProdFixes[orig.id] = AiProductCleanupItem(
                            productId = orig.id,
                            originalName = orig.name,
                            cleanedName = rawCleanName,
                            originalCategory = orig.category,
                            cleanedCategory = rawCleanCat,
                            reason = item.optString("reason", "Perapian penamaan & kategori katalog AI").ifBlank {
                                "Perapian penamaan & kategori katalog AI"
                            }
                        )
                    }
                }
            }

            val creditArr = j.optJSONArray("creditFixes")
            if (creditArr != null) {
                for (i in 0 until creditArr.length()) {
                    val item = creditArr.optJSONObject(i) ?: continue
                    val rawKey = item.optString("creditId").trim()
                        .removePrefix("id=")
                        .removePrefix("ID=")
                        .trim()
                    val orig = creditByAlias[rawKey.uppercase(Locale.ROOT)]
                        ?: creditById[rawKey]
                        ?: continue
                    val existingLocal = mergedCreditFixes[orig.id]
                    val rawCleanCust = item.optString("cleanedCustomerName", "").trim()
                        .ifBlank { existingLocal?.cleanedCustomerName ?: orig.customerName }
                    val rawCleanPhone = item.optString("cleanedCustomerPhone", "").trim().let {
                        if (it.isBlank()) (existingLocal?.cleanedCustomerPhone ?: orig.customerPhone)
                        else normalizeIndonesianPhone(it).ifBlank { it }
                    }
                    val rawCleanKtp = existingLocal?.cleanedCustomerKtp ?: FormatUtils.normalizeKtp(orig.customerKtpNumber)
                    val rawCleanProd = item.optString("cleanedProductName", "").trim()
                        .ifBlank { existingLocal?.cleanedProductName ?: orig.productName }
                    val rawCleanW1 = item.optString("cleanedWitness1Name", "").trim()
                        .ifBlank { existingLocal?.cleanedWitness1Name ?: orig.witness1Name }
                    val rawCleanW2 = item.optString("cleanedWitness2Name", "").trim()
                        .ifBlank { existingLocal?.cleanedWitness2Name ?: orig.witness2Name }

                    if (
                        rawCleanCust != orig.customerName ||
                        rawCleanPhone != orig.customerPhone ||
                        rawCleanKtp != orig.customerKtpNumber ||
                        rawCleanProd != orig.productName ||
                        rawCleanW1 != orig.witness1Name ||
                        rawCleanW2 != orig.witness2Name
                    ) {
                        mergedCreditFixes[orig.id] = AiCreditCleanupItem(
                            creditId = orig.id,
                            originalCustomerName = orig.customerName,
                            cleanedCustomerName = rawCleanCust,
                            originalCustomerPhone = orig.customerPhone,
                            cleanedCustomerPhone = rawCleanPhone,
                            originalCustomerKtp = orig.customerKtpNumber,
                            cleanedCustomerKtp = rawCleanKtp,
                            originalProductName = orig.productName,
                            cleanedProductName = rawCleanProd,
                            originalWitness1Name = orig.witness1Name,
                            cleanedWitness1Name = rawCleanW1,
                            originalWitness2Name = orig.witness2Name,
                            cleanedWitness2Name = rawCleanW2,
                            statusLabel = if (orig.statusEnum() == CreditStatus.PAID_OFF) "Lunas" else "Aktif",
                            reason = item.optString("reason", existingLocal?.reason ?: "Perapian data kontrak kredit AI")
                                .ifBlank { existingLocal?.reason ?: "Perapian data kontrak kredit AI" }
                        )
                    }
                }
            }
        } else if (mergedCustFixes.isEmpty() && mergedProdFixes.isEmpty() && mergedCreditFixes.isEmpty()) {
            return BusinessAiResult.Success(
                data = AiDataCleanupReport(
                    summary = "Pemindaian cepat selesai: ${customerSample.size} pelanggan, ${productSample.size} produk & ${creditSample.size} kontrak kredit sudah tampak rapi.",
                    customerFixes = emptyList(),
                    productFixes = emptyList(),
                    creditFixes = emptyList()
                ),
                modelUsed = modelUsed
            )
        }

        val finalCustFixes = mergedCustFixes.values.toList()
        val finalProdFixes = mergedProdFixes.values.toList()
        val finalCreditFixes = mergedCreditFixes.values.toList()
        val totalFixes = finalCustFixes.size + finalProdFixes.size + finalCreditFixes.size
        val finalSummary = when {
            totalFixes == 0 ->
                aiSummary.ifBlank {
                    "Semua ${customerSample.size} pelanggan, ${productSample.size} produk & ${creditSample.size} kontrak kredit sudah terlihat rapi & seragam."
                }
            aiSummary.isNotBlank() && aiRes is BusinessAiResult.Success ->
                "$aiSummary (${finalCustFixes.size} pelanggan, ${finalProdFixes.size} produk & ${finalCreditFixes.size} kontrak kredit siap dirapikan)"
            else ->
                "Ditemukan ${finalCustFixes.size} pelanggan, ${finalProdFixes.size} produk, dan ${finalCreditFixes.size} kontrak kredit yang bisa dirapikan dalam 1 ketukan."
        }

        return BusinessAiResult.Success(
            data = AiDataCleanupReport(
                summary = finalSummary,
                customerFixes = finalCustFixes,
                productFixes = finalProdFixes,
                creditFixes = finalCreditFixes
            ),
            modelUsed = modelUsed
        )
    }

    // ========================== #7: AI SMART PRODUCT FORMATTER ==========================

    suspend fun formatProductCatalogDraft(
        rawName: String,
        cashPrice: Long,
        defaultMarginPercent: Double,
        isHutangMode: Boolean
    ): BusinessAiResult<AiProductFormatSuggestion> {
        val cleanedInput = rawName.trim()
        if (cleanedInput.isBlank()) {
            return BusinessAiResult.Error("Ketik dulu nama singkat barang/paket, misalnya \"tv 32 inc\" atau \"pinjam 1jt\".")
        }
        val prompt = buildString {
            appendLine("Lengkapi dan rapikan entri katalog ${if (isHutangMode) "Paket Pinjaman" else "Barang Kredit"} berikut:")
            appendLine("Input singkat pengguna: \"$cleanedInput\"")
            appendLine("Harga modal/pokok saat ini: ${if (cashPrice > 0L) FormatUtils.formatRupiah(cashPrice) else "belum diisi"}")
            appendLine("Margin default toko: $defaultMarginPercent%")
            appendLine("Rapikan nama produk agar enak dibaca di katalog & kwitansi, pilihkan kategori paling tepat, sarankan margin wajar, dan hitung harga kredit bulat.")
        }
        return when (val res = executeJsonPrompt(productFmtPrimary, productFmtFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.formatProductCatalogDraft(cleanedInput, cashPrice, defaultMarginPercent, isHutangMode)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                val margin = j.optDouble("recommendedMarginPercent", defaultMarginPercent).coerceIn(5.0, 60.0)
                val suggestedCredit = j.optLong("recommendedCreditPrice", 0L).let { aiVal ->
                    if (aiVal > 0L) aiVal
                    else if (cashPrice > 0L) (cashPrice * (1.0 + margin / 100.0)).toLong()
                    else 0L
                }
                BusinessAiResult.Success(
                    data = AiProductFormatSuggestion(
                        cleanName = j.optString("cleanName", cleanedInput).ifBlank { cleanedInput },
                        suggestedCategory = j.optString(
                            "suggestedCategory",
                            if (isHutangMode) "Mingguan" else "Elektronik"
                        ),
                        recommendedMarginPercent = margin,
                        recommendedCreditPrice = suggestedCredit,
                        marketingHook = j.optString("marketingHook", "")
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #8: AI DAILY AUDIO BRIEFING ==========================

    suspend fun generateDailyAudioBriefing(
        data: LedgerWorkspaceData
    ): BusinessAiResult<AiDailyBriefingScript> {
        val activeCredits = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
        val overdue = activeCredits.filter { it.dueUrgency() == DueUrgency.OVERDUE }
        val dueToday = activeCredits.filter { it.dueUrgency() == DueUrgency.DUE_TODAY }
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val todayIn = data.payments
            .filter { it.paidAtMillis >= todayStart && it.directionEnum() == CashDirection.IN }
            .sumOf { it.amount }
        val pendingRemittances = data.dailyRemittances.count { it.statusEnum() == RemittanceStatus.PENDING }
        val storeName = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"

        val prompt = buildString {
            appendLine("Buatkan naskah ringkasan suara harian (Audio Briefing) untuk pemilik/petugas $storeName.")
            appendLine("Data nyata hari ini:")
            appendLine("- Pemasukan masuk hari ini: ${FormatUtils.formatRupiah(todayIn)}")
            appendLine("- Kontrak aktif: ${activeCredits.size}, Total sisa piutang: ${FormatUtils.formatRupiah(data.totalOutstandingReceivables)}")
            appendLine("- Jatuh tempo hari ini: ${dueToday.size} kontrak (total angsuran ${FormatUtils.formatRupiah(dueToday.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) })})")
            appendLine("- Menunggak / lewat jatuh tempo: ${overdue.size} kontrak (total angsuran tertunggak ${FormatUtils.formatRupiah(overdue.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) })})")
            appendLine("- Setoran harian menunggu verifikasi: $pendingRemittances")
            appendLine("Buat naskah suara (spokenScript) yang hangat, singkat (maks 65 kata), natural untuk dibacakan suara Indonesia tanpa simbol bintang/markdown.")
        }
        return when (val res = executeJsonPrompt(briefingPrimary, briefingFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.generateDailyAudioBriefing(data)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                BusinessAiResult.Success(
                    data = AiDailyBriefingScript(
                        headline = j.optString("headline", "Ringkasan Bisnis Hari Ini"),
                        spokenScript = j.optString("spokenScript", "").replace("*", "").trim(),
                        bulletHighlights = j.optJSONArray("bulletHighlights").toStringList()
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #9: AI CHAT SUMMARY & SMART REPLY ==========================

    suspend fun summarizeChatAndSuggestReplies(
        messages: List<SuperUserChatMessage>,
        isMaster: Boolean
    ): BusinessAiResult<AiChatAssistResult> {
        val recent = messages.takeLast(14)
        if (recent.isEmpty()) {
            return BusinessAiResult.Error("Belum ada pesan percakapan untuk diringkas.")
        }
        val prompt = buildString {
            appendLine("Ringkas percakapan tim BukuKredit berikut dan berikan 3 balasan cepat sopan (1 ketukan) untuk ${if (isMaster) "Admin Utama" else "Super User"}.")
            appendLine("PERCAKAPAN TERBARU:")
            recent.forEach { m ->
                val who = m.senderName.ifBlank { m.senderEmail }.ifBlank { "Pengguna" }
                appendLine("- $who: ${m.previewText()}")
            }
        }
        return when (val res = executeJsonPrompt(chatAssistPrimary, chatAssistFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.summarizeChatAndSuggestReplies(messages, isMaster)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                BusinessAiResult.Success(
                    data = AiChatAssistResult(
                        summaryBullets = j.optJSONArray("summaryBullets").toStringList(),
                        quickReplies = j.optJSONArray("quickReplies").toStringList().take(3)
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #11: AI SMART HEAT CALENDAR INSIGHT ==========================

    suspend fun analyzeDueDateInsight(
        dateLabel: String,
        contractsOnDate: List<CreditContract>
    ): BusinessAiResult<AiDueDateInsight> {
        val totalCollectable = contractsOnDate.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }
        val overdueCount = contractsOnDate.count { it.dueUrgency() == DueUrgency.OVERDUE }
        val prompt = buildString {
            appendLine("Analisa beban penagihan jatuh tempo pada tanggal $dateLabel:")
            appendLine("- Jumlah tagihan pada tanggal ini: ${contractsOnDate.size}")
            appendLine("- Total potensi tagihan: ${FormatUtils.formatRupiah(totalCollectable)}")
            appendLine("- Yang sudah lewat jatuh tempo: $overdueCount")
            contractsOnDate.take(10).forEach { c ->
                appendLine("  * ${c.customerName} (${c.productName}) - tagihan ${FormatUtils.formatRupiah(c.installmentAmount.coerceAtMost(c.remainingBalance))} - status ${c.dueUrgency().name}")
            }
            appendLine("Berikan ringkasan singkat dan 2-3 langkah strategis penagihan untuk tanggal ini.")
        }
        return when (val res = executeJsonPrompt(dueInsightPrimary, dueInsightFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.analyzeDueDateInsight(dateLabel, contractsOnDate)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                BusinessAiResult.Success(
                    data = AiDueDateInsight(
                        priorityLabel = j.optString("priorityLabel", "PADAT"),
                        summary = j.optString("summary", ""),
                        actionTips = j.optJSONArray("actionTips").toStringList()
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #12: AI PASTE WA TO TRANSACTION ==========================

    suspend fun parseWhatsAppMessageToPayment(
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
        val prompt = buildString {
            appendLine("Ekstrak data pembayaran cicilan dari pesan WhatsApp berikut dan cocokkan dengan daftar kontrak aktif.")
            appendLine("PESAN WA:")
            appendLine("\"$trimmed\"")
            appendLine("DAFTAR KONTRAK AKTIF:")
            activeCredits.take(45).forEach { c ->
                appendLine("- creditId=${c.id} | nama=${c.customerName} | barang=${c.productName} | cicilan=${c.installmentAmount} | sisa=${c.remainingBalance}")
            }
            appendLine("Cocokkan creditId yang paling akurat (atau kosongkan jika tidak yakin), hitung nominal rupiah (misal 250rb = 250000, 1,5jt = 1500000), dan tentukan metode bayar (CASH/TRANSFER/QRIS).")
        }
        return when (val res = executeJsonPrompt(pasteWaPrimary, pasteWaFallback, prompt)) {
            is BusinessAiResult.Error -> if (isOfflineErrorResult(res)) {
                OfflineUxStudioAiEngine.parseWhatsAppMessageToPayment(trimmed, activeCredits)
            } else res
            is BusinessAiResult.Success -> {
                val j = res.data
                val matchedId = j.optString("matchedCreditId", "").trim()
                val matchedContract = activeCredits.firstOrNull { it.id == matchedId }
                val amount = j.optLong("amountRupiah", 0L).coerceAtLeast(0L)
                BusinessAiResult.Success(
                    data = AiParsedWaPayment(
                        matchedCreditId = matchedContract?.id.orEmpty(),
                        matchedCustomerName = matchedContract?.customerName
                            ?: j.optString("matchedCustomerName", ""),
                        amountRupiah = if (amount > 0L) amount else (matchedContract?.let { it.installmentAmount.coerceAtMost(it.remainingBalance) } ?: 0L),
                        paymentMethod = enumValueOr(j.optString("paymentMethod"), PaymentMethod.TRANSFER),
                        notes = j.optString("notes", "Dicatat dari pesan WA"),
                        confidenceNote = j.optString("confidenceNote", "Berhasil membaca pesan WA.")
                    ),
                    modelUsed = res.modelUsed
                )
            }
        }
    }

    // ========================== #14: AI PROMO CARD FOR WA STATUS ==========================

    /**
     * Menghasilkan minimal 5 variasi desain kartu promo Status WA berbeda menggunakan Gemini AI
     * berdasarkan produk pilihan dan prompt desain pengguna.
     */
    suspend fun generateCatalogPromoDesigns(
        products: List<ProductItem>,
        storeName: String,
        userDesignPrompt: String,
        isHutangMode: Boolean
    ): BusinessAiResult<List<AiPromoCardDesign>> {
        if (products.isEmpty()) {
            return BusinessAiResult.Error("Pilih minimal 1 produk/paket dari katalog.")
        }
        val cleanStore = storeName.ifBlank { "Toko Kredit" }
        val cleanPrompt = userDesignPrompt.trim().ifBlank {
            "Buat 5 desain kartu promo Status WA profesional, modern, mencolok, dan menarik pembeli dengan foto produk yang jelas."
        }
        val selectedList = products.take(3)
        val prompt = buildString {
            appendLine("Anda adalah Desainer Grafis Promo Media Sosial & Copywriter UMKM Indonesia.")
            appendLine("Buat TEPAT 5 variasi desain kartu promo Status WhatsApp yang BERBEDA-BEDA untuk toko \"$cleanStore\".")
            appendLine("Mode usaha: ${if (isHutangMode) "Paket Pinjaman / Dana Cepat" else "Kredit Barang Cicilan Ringan"}.")
            appendLine("Arahan / Prompt Desain dari Pengguna: \"$cleanPrompt\"")
            appendLine("Daftar produk yang tampil beserta gambar barangnya pada poster:")
            selectedList.forEach { p ->
                val creditPrice = if (p.defaultCreditPrice > 0L) p.defaultCreditPrice else p.cashPrice
                appendLine("- ${p.name} (Kategori: ${p.category.ifBlank { "Pilihan" }}, Tunai: ${FormatUtils.formatRupiah(p.cashPrice)}, Kredit: ${FormatUtils.formatRupiah(creditPrice)})")
            }
            appendLine("ATURAN WAJIB:")
            appendLine("1. Kembalikan tepat 5 objek dalam array 'designs', masing-masing memakai 1 layoutStyle berbeda dari: LUXURY_GRADIENT, EDITORIAL_LIGHT, BOLD_SPLIT_BANNER, MIDNIGHT_NEON_GLASS, WARM_MAGAZINE_SHOWCASE.")
            appendLine("2. Setiap desain harus memiliki kombinasi warna hex (primaryHex, accentHex, secondaryHex), headline, badgeText, subheadline, dan captionForWa yang unik dan sesuai arahan prompt pengguna.")
            appendLine("3. Isi 'designPromptUsed' dengan kalimat prompt desain yang jelas & siap dipakai ulang (menjelaskan konsep visual, komposisi foto barang, warna, dan gaya promosi).")
        }

        val fallbackTemplates = buildDefaultFivePromoDesigns(
            products = selectedList,
            storeName = cleanStore,
            userDesignPrompt = cleanPrompt,
            isHutangMode = isHutangMode
        )

        return when (val res = executeJsonPrompt(promoMultiPrimary, promoMultiFallback, prompt)) {
            is BusinessAiResult.Error -> {
                BusinessAiResult.Success(data = fallbackTemplates, modelUsed = OfflineAiConnectivity.OFFLINE_MODEL_LABEL)
            }
            is BusinessAiResult.Success -> {
                val arr = res.data.optJSONArray("designs")
                val parsed = mutableListOf<AiPromoCardDesign>()
                val usedLayouts = mutableSetOf<PromoCardLayoutStyle>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val requestedLayout = enumValueOr(
                            item.optString("layoutStyle"),
                            PromoCardLayoutStyle.entries[i % PromoCardLayoutStyle.entries.size]
                        )
                        val finalLayout = if (requestedLayout !in usedLayouts) {
                            requestedLayout
                        } else {
                            PromoCardLayoutStyle.entries.firstOrNull { it !in usedLayouts } ?: requestedLayout
                        }
                        usedLayouts.add(finalLayout)
                        val fb = fallbackTemplates.firstOrNull { it.layoutStyle == finalLayout }
                            ?: fallbackTemplates[i % fallbackTemplates.size]
                        parsed.add(
                            AiPromoCardDesign(
                                designId = "promo_design_${i + 1}_${finalLayout.name}",
                                designTitle = item.optString("designTitle").trim().ifBlank { fb.designTitle },
                                layoutStyle = finalLayout,
                                primaryHex = item.optString("primaryHex").trim().ifBlank { fb.primaryHex },
                                accentHex = item.optString("accentHex").trim().ifBlank { fb.accentHex },
                                secondaryHex = item.optString("secondaryHex").trim().ifBlank { fb.secondaryHex },
                                badgeText = item.optString("badgeText").trim().ifBlank { fb.badgeText }.uppercase(Locale.ROOT),
                                headline = item.optString("headline").trim().ifBlank { fb.headline },
                                subheadline = item.optString("subheadline").trim().ifBlank { fb.subheadline },
                                callToAction = item.optString("callToAction").trim().ifBlank { fb.callToAction },
                                captionForWa = item.optString("captionForWa").trim().ifBlank { fb.captionForWa },
                                designPromptUsed = item.optString("designPromptUsed").trim().ifBlank { fb.designPromptUsed }
                            )
                        )
                    }
                }
                // Guarantee at least 5 distinct designs covering all 5 layout styles
                val remaining = fallbackTemplates.filter { it.layoutStyle !in usedLayouts }
                remaining.forEach { fb ->
                    if (parsed.size < 5) {
                        parsed.add(fb)
                    }
                }
                val finalDesigns = parsed.take(5).ifEmpty { fallbackTemplates }
                BusinessAiResult.Success(data = finalDesigns, modelUsed = res.modelUsed)
            }
        }
    }

    private fun buildDefaultFivePromoDesigns(
        products: List<ProductItem>,
        storeName: String,
        userDesignPrompt: String,
        isHutangMode: Boolean
    ): List<AiPromoCardDesign> {
        val productNames = products.joinToString(", ") { it.name }
        val productLines = products.joinToString("\n") { p ->
            val creditPrice = if (p.defaultCreditPrice > 0L) p.defaultCreditPrice else p.cashPrice
            "• ${p.name} — Kredit ${FormatUtils.formatRupiah(creditPrice)}"
        }
        val modeLabel = if (isHutangMode) "Dana Cepat" else "Cicilan Ringan"
        return listOf(
            AiPromoCardDesign(
                designId = "promo_design_1_luxury",
                designTitle = "1. Elegan Emerald Gold",
                layoutStyle = PromoCardLayoutStyle.LUXURY_GRADIENT,
                primaryHex = "#0D5C46",
                accentHex = "#EAB308",
                secondaryHex = "#0B2922",
                badgeText = "PROMO $modeLabel".uppercase(Locale.ROOT),
                headline = if (isHutangMode) "Solusi Dana Cepat & Aman!" else "Cicilan Ringan, Langsung Bawa Pulang!",
                subheadline = "Tersedia $productNames dengan proses cepat di $storeName.",
                callToAction = "Chat WhatsApp Sekarang!",
                captionForWa = "Promo Elegan $storeName:\n$productLines\n\nProses mudah & angsuran ringan. Balas status ini untuk info lengkap!",
                designPromptUsed = "Poster promo Status WA bergaya elegan gradasi hijau zamrud dan aksen emas mewah, menampilkan foto barang $productNames dalam bingkai kartu putih bersih. Arahan: $userDesignPrompt"
            ),
            AiPromoCardDesign(
                designId = "promo_design_2_editorial",
                designTitle = "2. Katalog Minimalis Bersih",
                layoutStyle = PromoCardLayoutStyle.EDITORIAL_LIGHT,
                primaryHex = "#1E3A8A",
                accentHex = "#F97316",
                secondaryHex = "#F8FAFC",
                badgeText = "KATALOG PILIHAN",
                headline = "Harga Jelas, Angsuran Terjangkau!",
                subheadline = "Pilih produk favorit Anda dengan rincian cicilan transparan di $storeName.",
                callToAction = "Tanya Rincian Cicilan",
                captionForWa = "Katalog terbaru $storeName siap kirim!\n$productLines\n\nMinat salah satunya? Langsung chat WA kami ya!",
                designPromptUsed = "Desain katalog bersih latar terang modern dengan header biru navy, aksen oranye cerah, dan tata letak foto barang $productNames yang rapi serta mudah dibaca. Arahan: $userDesignPrompt"
            ),
            AiPromoCardDesign(
                designId = "promo_design_3_flash",
                designTitle = "3. Flash Sale Dinamis",
                layoutStyle = PromoCardLayoutStyle.BOLD_SPLIT_BANNER,
                primaryHex = "#B91C1C",
                accentHex = "#FACC15",
                secondaryHex = "#1E1B4B",
                badgeText = "FLASH SALE TERBATAS",
                headline = "Promo Spesial Minggu Ini!",
                subheadline = "Jangan sampai kehabisan stok $productNames dengan DP super hemat.",
                callToAction = "Amankan Unit Hari Ini!",
                captionForWa = "FLASH SALE $storeName! Stok terbatas:\n$productLines\n\nSiapa cepat dia dapat, langsung balas status WA ini!",
                designPromptUsed = "Poster promo Flash Sale energik dengan banner diagonal merah menyala dan kuning kontras tinggi, menonjolkan foto produk $productNames agar mencolok di Status WA. Arahan: $userDesignPrompt"
            ),
            AiPromoCardDesign(
                designId = "promo_design_4_neon",
                designTitle = "4. Gelap Kaca Modern",
                layoutStyle = PromoCardLayoutStyle.MIDNIGHT_NEON_GLASS,
                primaryHex = "#0F172A",
                accentHex = "#22D3EE",
                secondaryHex = "#7C3AED",
                badgeText = "BEST SELLER",
                headline = "Tampil Modern, Bayar Santai!",
                subheadline = "Kualitas terbaik $productNames kini makin mudah dimiliki lewat $storeName.",
                callToAction = "Konsultasi Gratis via WA",
                captionForWa = "Produk favorit banyak dicari di $storeName:\n$productLines\n\nBisa atur cicilan harian, mingguan, atau bulanan. Yuk chat sekarang!",
                designPromptUsed = "Desain modern gelap midnight dengan efek kartu kaca transparan, sorotan neon cyan-ungu, dan frame foto produk $productNames yang tajam dan premium. Arahan: $userDesignPrompt"
            ),
            AiPromoCardDesign(
                designId = "promo_design_5_gallery",
                designTitle = "5. Sorotan Galeri Hangat",
                layoutStyle = PromoCardLayoutStyle.WARM_MAGAZINE_SHOWCASE,
                primaryHex = "#9A3412",
                accentHex = "#F59E0B",
                secondaryHex = "#FFFBEB",
                badgeText = "REKOMENDASI TOKO",
                headline = "Pilihan Favorit Keluarga!",
                subheadline = "Foto asli barang ready stock di $storeName, siap antar ke rumah Anda.",
                callToAction = "Pesan Sekarang via WA!",
                captionForWa = "Ready stock pilihan terbaik dari $storeName:\n$productLines\n\nBarang asli berkualitas, syarat mudah. Hubungi kami sekarang!",
                designPromptUsed = "Desain gaya majalah galeri bernuansa hangat krem dan terakota dengan sorotan foto barang $productNames berukuran besar di atas serta daftar harga cicilan terstruktur di bawah. Arahan: $userDesignPrompt"
            )
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOr(raw: String, fallback: T): T {
        val key = raw.trim()
        return enumValues<T>().firstOrNull { it.name.equals(key, ignoreCase = true) } ?: fallback
    }
}
