package com.bukukredit.bukukredit.data.preferences

import androidx.compose.ui.text.font.FontFamily
import com.bukukredit.bukukredit.ui.theme.InterFontFamily
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.MontserratFontFamily
import com.bukukredit.bukukredit.ui.theme.OutfitFontFamily
import com.bukukredit.bukukredit.ui.theme.PlayfairFontFamily
import com.bukukredit.bukukredit.ui.theme.PlusJakartaFontFamily
import com.bukukredit.bukukredit.ui.theme.PoppinsFontFamily
import com.bukukredit.bukukredit.ui.theme.RobotoMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.SpaceGroteskFontFamily
import org.json.JSONObject

enum class ReceiptFontStyle(val labelId: String, val shortLabel: String) {
    MONOSPACE("JetBrains Mono (Struk)", "JetBrains"),
    ROBOTO_MONO("Roboto Mono", "Roboto Mono"),
    SANS("Plus Jakarta Sans", "Jakarta Sans"),
    INTER("Inter Modern", "Inter"),
    POPPINS("Poppins Halus", "Poppins"),
    MONTSERRAT("Montserrat Tegas", "Montserrat"),
    OUTFIT("Outfit Elegan", "Outfit"),
    SPACE_GROTESK("Space Grotesk", "Space"),
    SERIF("Playfair Serif", "Playfair");

    fun toFontFamily(): FontFamily = when (this) {
        MONOSPACE -> JetBrainsMonoFontFamily
        ROBOTO_MONO -> RobotoMonoFontFamily
        SANS -> PlusJakartaFontFamily
        INTER -> InterFontFamily
        POPPINS -> PoppinsFontFamily
        MONTSERRAT -> MontserratFontFamily
        OUTFIT -> OutfitFontFamily
        SPACE_GROTESK -> SpaceGroteskFontFamily
        SERIF -> PlayfairFontFamily
    }
}

enum class ReceiptPaperTheme(val labelId: String) {
    THERMAL_CREAM("Kertas Thermal Krem"),
    CLEAN_WHITE("Putih Bersih"),
    CLASSIC_BLUE("Klasik Biru"),
    DARK_SLATE("Gelap Elegan")
}

enum class ReceiptDividerStyle(val labelId: String) {
    DASHED("Putus-putus (- - -)"),
    SOLID("Garis Penuh (───)"),
    DOUBLE("Garis Ganda (═══)")
}

enum class ReceiptElementSection(val title: String) {
    HEADER("Header Usaha"),
    TRANSACTION("Info Transaksi"),
    BILLING("Detail Tagihan"),
    PAYMENT("Pembayaran & Sisa"),
    FOOTER("Catatan & Bawah")
}

enum class ReceiptElementId(
    val label: String,
    val hutangLabel: String,
    val samplePreview: String,
    val section: ReceiptElementSection,
    val defaultSizeDeltaSp: Float = 0f
) {
    STORE_NAME(
        label = "Nama Usaha / Judul Kwitansi",
        hutangLabel = "Nama Usaha / Judul Kwitansi",
        samplePreview = "KREDIT BARANG",
        section = ReceiptElementSection.HEADER,
        defaultSizeDeltaSp = 3.5f
    ),
    STORE_PHONE(
        label = "Telepon Toko",
        hutangLabel = "Telepon Toko",
        samplePreview = "Telp: 085947662011",
        section = ReceiptElementSection.HEADER,
        defaultSizeDeltaSp = -1.5f
    ),
    STORE_ADDRESS(
        label = "Alamat Toko",
        hutangLabel = "Alamat Toko",
        samplePreview = "Indramayu",
        section = ReceiptElementSection.HEADER,
        defaultSizeDeltaSp = -1.5f
    ),
    RECEIPT_NUMBER(
        label = "No. Struk",
        hutangLabel = "No. Struk",
        samplePreview = "KW-20261124-193057-409",
        section = ReceiptElementSection.TRANSACTION
    ),
    DATE(
        label = "Tanggal",
        hutangLabel = "Tanggal",
        samplePreview = "24 Nov 2026, 19:30",
        section = ReceiptElementSection.TRANSACTION
    ),
    ENTRY_TYPE(
        label = "Jenis",
        hutangLabel = "Jenis",
        samplePreview = "Cicilan Kredit",
        section = ReceiptElementSection.TRANSACTION
    ),
    CUSTOMER(
        label = "Pelanggan",
        hutangLabel = "Debitur",
        samplePreview = "Nama Pelanggan",
        section = ReceiptElementSection.TRANSACTION
    ),
    ITEM_NAME(
        label = "Barang/Ket",
        hutangLabel = "Pinjaman",
        samplePreview = "Nama Barang / Keterangan",
        section = ReceiptElementSection.TRANSACTION
    ),
    INSTALLMENT_PROGRESS(
        label = "Angsuran (Ke-)",
        hutangLabel = "Angsuran (Ke-)",
        samplePreview = "Ke-5 / 150",
        section = ReceiptElementSection.TRANSACTION
    ),
    PAYMENT_METHOD(
        label = "Metode",
        hutangLabel = "Metode",
        samplePreview = "Tunai",
        section = ReceiptElementSection.TRANSACTION
    ),
    OFFICER(
        label = "Petugas",
        hutangLabel = "Petugas",
        samplePreview = "Nama Petugas",
        section = ReceiptElementSection.TRANSACTION
    ),
    BILLING_HEADER(
        label = "Judul Detail Tagihan",
        hutangLabel = "Judul Detail Tagihan",
        samplePreview = "DETAIL TAGIHAN KREDIT",
        section = ReceiptElementSection.BILLING,
        defaultSizeDeltaSp = -1.5f
    ),
    TOTAL_CREDIT(
        label = "Total Kredit",
        hutangLabel = "Total Pinjaman",
        samplePreview = "Rp 5.000.000",
        section = ReceiptElementSection.BILLING
    ),
    DOWN_PAYMENT(
        label = "Uang Muka / DP",
        hutangLabel = "Bayar Awal",
        samplePreview = "Rp 500.000",
        section = ReceiptElementSection.BILLING
    ),
    PRINCIPAL(
        label = "Pokok Kredit",
        hutangLabel = "Pokok Piutang",
        samplePreview = "Rp 5.000.000",
        section = ReceiptElementSection.BILLING
    ),
    INSTALLMENT_AMOUNT(
        label = "Angsuran (/Periode)",
        hutangLabel = "Angsuran (/Periode)",
        samplePreview = "Rp 35.000 / Hari",
        section = ReceiptElementSection.BILLING
    ),
    TOTAL_PAID(
        label = "Total Masuk",
        hutangLabel = "Total Masuk",
        samplePreview = "Rp 175.000",
        section = ReceiptElementSection.BILLING
    ),
    PAID_AMOUNT(
        label = "DIBAYAR",
        hutangLabel = "DIBAYAR",
        samplePreview = "DIBAYAR • Rp 35.000",
        section = ReceiptElementSection.PAYMENT,
        defaultSizeDeltaSp = 3.5f
    ),
    REMAINING_BALANCE(
        label = "Sisa Saldo",
        hutangLabel = "Sisa Hutang",
        samplePreview = "Rp 4.825.000",
        section = ReceiptElementSection.PAYMENT,
        defaultSizeDeltaSp = 0.5f
    ),
    REMAINING_INSTALLMENTS(
        label = "Sisa Cicilan",
        hutangLabel = "Sisa Angsuran",
        samplePreview = "145x lagi",
        section = ReceiptElementSection.PAYMENT
    ),
    NEXT_DUE_DATE(
        label = "Tagihan Berikutnya",
        hutangLabel = "Tagihan Berikutnya",
        samplePreview = "28 Apr 2027",
        section = ReceiptElementSection.PAYMENT
    ),
    NOTES(
        label = "Catatan / Harus Lunas",
        hutangLabel = "Catatan / Harus Lunas",
        samplePreview = "Catatan: Harus Lunas 19 Sep 2027",
        section = ReceiptElementSection.FOOTER,
        defaultSizeDeltaSp = -1.5f
    ),
    FOOTER_NOTE(
        label = "Catatan Bawah (Footer)",
        hutangLabel = "Catatan Bawah (Footer)",
        samplePreview = "Simpan Kwitansi Digital Ini Sebagai Bukti Yang Sah",
        section = ReceiptElementSection.FOOTER,
        defaultSizeDeltaSp = -1.5f
    );

    fun displayLabel(isHutangMode: Boolean): String = if (isHutangMode) hutangLabel else label
}

data class ReceiptElementStyle(
    val visible: Boolean = true,
    val fontSizeSp: Float? = null,
    val fontStyle: ReceiptFontStyle? = null
)

data class ReceiptDisplayPreferences(
    val showLogo: Boolean = true,
    val showStoreContact: Boolean = true,
    val showReceiptNumber: Boolean = true,
    val showCustomerName: Boolean = true,
    val showBillingDetail: Boolean = true,
    val showRemainingBalance: Boolean = true,
    val showDueDate: Boolean = true,
    val showOfficerName: Boolean = true,
    val showNotes: Boolean = true,
    val showFooterNote: Boolean = true,
    val fontSizeSp: Float = 13f,
    val fontStyle: ReceiptFontStyle = ReceiptFontStyle.MONOSPACE,
    val paperTheme: ReceiptPaperTheme = ReceiptPaperTheme.THERMAL_CREAM,
    val dividerStyle: ReceiptDividerStyle = ReceiptDividerStyle.DASHED,
    val elementStyles: Map<ReceiptElementId, ReceiptElementStyle> = emptyMap()
) {
    fun legacyVisibleFallback(id: ReceiptElementId): Boolean = when (id) {
        ReceiptElementId.STORE_PHONE,
        ReceiptElementId.STORE_ADDRESS -> showStoreContact
        ReceiptElementId.RECEIPT_NUMBER -> showReceiptNumber
        ReceiptElementId.CUSTOMER -> showCustomerName
        ReceiptElementId.OFFICER -> showOfficerName
        ReceiptElementId.BILLING_HEADER,
        ReceiptElementId.TOTAL_CREDIT,
        ReceiptElementId.DOWN_PAYMENT,
        ReceiptElementId.PRINCIPAL,
        ReceiptElementId.INSTALLMENT_AMOUNT,
        ReceiptElementId.TOTAL_PAID -> showBillingDetail
        ReceiptElementId.REMAINING_BALANCE,
        ReceiptElementId.REMAINING_INSTALLMENTS -> showRemainingBalance
        ReceiptElementId.NEXT_DUE_DATE -> showDueDate
        ReceiptElementId.NOTES -> showNotes
        ReceiptElementId.FOOTER_NOTE -> showFooterNote
        else -> true
    }

    fun styleFor(id: ReceiptElementId): ReceiptElementStyle {
        val existing = elementStyles[id]
        return existing ?: ReceiptElementStyle(visible = legacyVisibleFallback(id))
    }

    fun isElementVisible(id: ReceiptElementId): Boolean {
        return elementStyles[id]?.visible ?: legacyVisibleFallback(id)
    }

    fun defaultFontSizeSpFor(id: ReceiptElementId): Float {
        return (fontSizeSp + id.defaultSizeDeltaSp).coerceIn(MIN_ELEMENT_FONT_SP, MAX_ELEMENT_FONT_SP)
    }

    fun resolvedFontSizeSp(id: ReceiptElementId): Float {
        return (elementStyles[id]?.fontSizeSp ?: defaultFontSizeSpFor(id))
            .coerceIn(MIN_ELEMENT_FONT_SP, MAX_ELEMENT_FONT_SP)
    }

    fun resolvedFontStyle(id: ReceiptElementId): ReceiptFontStyle {
        return elementStyles[id]?.fontStyle ?: fontStyle
    }

    fun hasCustomStyle(id: ReceiptElementId): Boolean {
        val st = elementStyles[id] ?: return false
        return st.fontSizeSp != null || st.fontStyle != null
    }

    fun hasAnyVisibleInSection(section: ReceiptElementSection): Boolean {
        if (section == ReceiptElementSection.HEADER && showLogo) return true
        return ReceiptElementId.entries.any { it.section == section && isElementVisible(it) }
    }

    fun withElementUpdated(
        id: ReceiptElementId,
        transform: (ReceiptElementStyle) -> ReceiptElementStyle
    ): ReceiptDisplayPreferences {
        val currentStyle = styleFor(id)
        val updatedStyle = transform(currentStyle).let { st ->
            st.copy(
                fontSizeSp = st.fontSizeSp?.coerceIn(MIN_ELEMENT_FONT_SP, MAX_ELEMENT_FONT_SP)
            )
        }
        val nextMap = elementStyles.toMutableMap()
        nextMap[id] = updatedStyle
        return syncLegacyFlags(copy(elementStyles = nextMap))
    }

    fun withElementVisible(id: ReceiptElementId, visible: Boolean): ReceiptDisplayPreferences {
        return withElementUpdated(id) { it.copy(visible = visible) }
    }

    fun withElementFontSize(id: ReceiptElementId, sizeSp: Float?): ReceiptDisplayPreferences {
        return withElementUpdated(id) { it.copy(fontSizeSp = sizeSp) }
    }

    fun withElementFontStyle(id: ReceiptElementId, style: ReceiptFontStyle?): ReceiptDisplayPreferences {
        return withElementUpdated(id) { it.copy(fontStyle = style) }
    }

    fun withAllElementsVisible(visible: Boolean): ReceiptDisplayPreferences {
        val nextMap = ReceiptElementId.entries.associateWith { id ->
            styleFor(id).copy(visible = visible)
        }
        return syncLegacyFlags(copy(showLogo = visible, elementStyles = nextMap))
    }

    fun withAllCustomFontsCleared(globalStyle: ReceiptFontStyle = fontStyle): ReceiptDisplayPreferences {
        val nextMap = elementStyles.mapValues { (_, st) -> st.copy(fontStyle = null) }
        return copy(fontStyle = globalStyle, elementStyles = nextMap)
    }

    fun withAllCustomSizesCleared(globalBaseSp: Float = fontSizeSp): ReceiptDisplayPreferences {
        val nextMap = elementStyles.mapValues { (_, st) -> st.copy(fontSizeSp = null) }
        return copy(fontSizeSp = globalBaseSp.coerceIn(MIN_GLOBAL_FONT_SP, MAX_GLOBAL_FONT_SP), elementStyles = nextMap)
    }

    private fun syncLegacyFlags(prefs: ReceiptDisplayPreferences): ReceiptDisplayPreferences {
        return prefs.copy(
            showStoreContact = prefs.isElementVisible(ReceiptElementId.STORE_PHONE) ||
                prefs.isElementVisible(ReceiptElementId.STORE_ADDRESS),
            showReceiptNumber = prefs.isElementVisible(ReceiptElementId.RECEIPT_NUMBER),
            showCustomerName = prefs.isElementVisible(ReceiptElementId.CUSTOMER),
            showOfficerName = prefs.isElementVisible(ReceiptElementId.OFFICER),
            showBillingDetail = prefs.hasAnyVisibleInSection(ReceiptElementSection.BILLING),
            showRemainingBalance = prefs.isElementVisible(ReceiptElementId.REMAINING_BALANCE) ||
                prefs.isElementVisible(ReceiptElementId.REMAINING_INSTALLMENTS),
            showDueDate = prefs.isElementVisible(ReceiptElementId.NEXT_DUE_DATE),
            showNotes = prefs.isElementVisible(ReceiptElementId.NOTES),
            showFooterNote = prefs.isElementVisible(ReceiptElementId.FOOTER_NOTE)
        )
    }

    companion object {
        const val MIN_GLOBAL_FONT_SP = 10f
        const val MAX_GLOBAL_FONT_SP = 22f
        const val MIN_ELEMENT_FONT_SP = 8f
        const val MAX_ELEMENT_FONT_SP = 26f

        fun encodeElementStylesJson(styles: Map<ReceiptElementId, ReceiptElementStyle>): String {
            if (styles.isEmpty()) return ""
            val root = JSONObject()
            styles.forEach { (id, st) ->
                val obj = JSONObject()
                obj.put("v", st.visible)
                if (st.fontSizeSp != null) {
                    obj.put("s", st.fontSizeSp.toDouble())
                }
                if (st.fontStyle != null) {
                    obj.put("f", st.fontStyle.name)
                }
                root.put(id.name, obj)
            }
            return root.toString()
        }

        fun decodeElementStylesJson(raw: String?): Map<ReceiptElementId, ReceiptElementStyle> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val root = JSONObject(raw)
                val map = LinkedHashMap<ReceiptElementId, ReceiptElementStyle>()
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val elementId = runCatching { ReceiptElementId.valueOf(key) }.getOrNull() ?: continue
                    val obj = root.optJSONObject(key) ?: continue
                    val visible = obj.optBoolean("v", true)
                    val sizeSp = if (obj.has("s") && !obj.isNull("s")) {
                        obj.optDouble("s", Double.NaN).takeIf { !it.isNaN() }?.toFloat()
                            ?.coerceIn(MIN_ELEMENT_FONT_SP, MAX_ELEMENT_FONT_SP)
                    } else null
                    val fontStyle = if (obj.has("f") && !obj.isNull("f")) {
                        runCatching { ReceiptFontStyle.valueOf(obj.optString("f")) }.getOrNull()
                    } else null
                    map[elementId] = ReceiptElementStyle(
                        visible = visible,
                        fontSizeSp = sizeSp,
                        fontStyle = fontStyle
                    )
                }
                map
            }.getOrDefault(emptyMap())
        }
    }
}
