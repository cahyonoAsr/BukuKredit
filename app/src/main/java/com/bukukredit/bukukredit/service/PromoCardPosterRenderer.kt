package com.bukukredit.bukukredit.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

enum class PromoCardLayoutStyle(
    val labelId: String,
    val defaultPrimaryHex: String,
    val defaultAccentHex: String,
    val defaultSecondaryHex: String
) {
    LUXURY_GRADIENT(
        labelId = "Elegan Gradasi",
        defaultPrimaryHex = "#0D5C46",
        defaultAccentHex = "#EAB308",
        defaultSecondaryHex = "#0B2922"
    ),
    EDITORIAL_LIGHT(
        labelId = "Katalog Bersih",
        defaultPrimaryHex = "#1E3A8A",
        defaultAccentHex = "#F97316",
        defaultSecondaryHex = "#F8FAFC"
    ),
    BOLD_SPLIT_BANNER(
        labelId = "Flash Sale Dinamis",
        defaultPrimaryHex = "#B91C1C",
        defaultAccentHex = "#FACC15",
        defaultSecondaryHex = "#1E1B4B"
    ),
    MIDNIGHT_NEON_GLASS(
        labelId = "Gelap Kaca Modern",
        defaultPrimaryHex = "#0F172A",
        defaultAccentHex = "#22D3EE",
        defaultSecondaryHex = "#7C3AED"
    ),
    WARM_MAGAZINE_SHOWCASE(
        labelId = "Sorotan Galeri",
        defaultPrimaryHex = "#9A3412",
        defaultAccentHex = "#F59E0B",
        defaultSecondaryHex = "#FFFBEB"
    )
}

data class AiPromoCardDesign(
    val designId: String,
    val designTitle: String,
    val layoutStyle: PromoCardLayoutStyle,
    val primaryHex: String,
    val accentHex: String,
    val secondaryHex: String,
    val badgeText: String,
    val headline: String,
    val subheadline: String,
    val callToAction: String,
    val captionForWa: String,
    val designPromptUsed: String
)

data class RenderedPromoCard(
    val design: AiPromoCardDesign,
    val bitmap: Bitmap,
    val uri: Uri
)

/**
 * High-definition (1080x1350) Android Canvas renderer for AI-designed WhatsApp Status promo posters.
 * Supports 5 distinct visual layouts and embeds real product photos + store logo.
 */
object PromoCardPosterRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    suspend fun renderAllDesigns(
        context: Context,
        storeName: String,
        storePhone: String,
        storeLogoBase64: String,
        products: List<ProductItem>,
        productPhotoOverrides: Map<String, String>,
        designs: List<AiPromoCardDesign>
    ): List<RenderedPromoCard> = withContext(Dispatchers.IO) {
        val promoDir = File(context.cacheDir, "promo_cards").apply { mkdirs() }
        // Clean older cached PNGs so storage remains lean while preserving current batch
        runCatching {
            val oldFiles = promoDir.listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
            oldFiles.drop(15).forEach { it.delete() }
        }

        val shownProducts = products.take(3)
        val logoBitmap = decodeBase64Bitmap(storeLogoBase64)
        val productBitmaps = shownProducts.associate { prod ->
            val raw = productPhotoOverrides[prod.id].orEmpty().ifBlank { prod.photoBase64 }
            prod.id to decodeBase64Bitmap(raw)
        }
        val batchTimestamp = System.currentTimeMillis()

        try {
            coroutineScope {
                designs.mapIndexed { index, design ->
                    async(Dispatchers.IO) {
                        val bmp = renderSingleDesignBitmap(
                            storeName = storeName,
                            storePhone = storePhone,
                            logoBitmap = logoBitmap,
                            products = shownProducts,
                            productBitmaps = productBitmaps,
                            design = design
                        )
                        val outFile = File(promoDir, "promo_wa_${batchTimestamp}_${index + 1}.png")
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
                        }
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            outFile
                        )
                        RenderedPromoCard(design = design, bitmap = bmp, uri = uri)
                    }
                }.awaitAll()
            }
        } finally {
            logoBitmap?.recycle()
            productBitmaps.values.forEach { it?.recycle() }
        }
    }

    private fun renderSingleDesignBitmap(
        storeName: String,
        storePhone: String,
        logoBitmap: Bitmap?,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        design: AiPromoCardDesign
    ): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val primary = parseHexColor(design.primaryHex, design.layoutStyle.defaultPrimaryHex)
        val accent = parseHexColor(design.accentHex, design.layoutStyle.defaultAccentHex)
        val secondary = parseHexColor(design.secondaryHex, design.layoutStyle.defaultSecondaryHex)

        when (design.layoutStyle) {
            PromoCardLayoutStyle.LUXURY_GRADIENT -> drawLuxuryGradientPoster(
                canvas, storeName, storePhone, logoBitmap, products, productBitmaps, design, primary, accent, secondary
            )
            PromoCardLayoutStyle.EDITORIAL_LIGHT -> drawEditorialLightPoster(
                canvas, storeName, storePhone, logoBitmap, products, productBitmaps, design, primary, accent, secondary
            )
            PromoCardLayoutStyle.BOLD_SPLIT_BANNER -> drawBoldSplitBannerPoster(
                canvas, storeName, storePhone, logoBitmap, products, productBitmaps, design, primary, accent, secondary
            )
            PromoCardLayoutStyle.MIDNIGHT_NEON_GLASS -> drawMidnightNeonGlassPoster(
                canvas, storeName, storePhone, logoBitmap, products, productBitmaps, design, primary, accent, secondary
            )
            PromoCardLayoutStyle.WARM_MAGAZINE_SHOWCASE -> drawWarmMagazineShowcasePoster(
                canvas, storeName, storePhone, logoBitmap, products, productBitmaps, design, primary, accent, secondary
            )
        }
        return bmp
    }

    // ==================== LAYOUT 1: LUXURY GRADIENT ====================

    private fun drawLuxuryGradientPoster(
        canvas: Canvas,
        storeName: String,
        storePhone: String,
        logoBitmap: Bitmap?,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        design: AiPromoCardDesign,
        primary: Int,
        accent: Int,
        secondary: Int
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(primary, darkenColor(primary, 0.62f), darkenColor(secondary, 0.55f)),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Gold ornamental frame & bokeh orbs
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(36, 255, 255, 255) }
        canvas.drawCircle(WIDTH - 80f, 120f, 230f, orbPaint)
        canvas.drawCircle(90f, HEIGHT - 150f, 260f, orbPaint)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(95, AndroidColor.red(accent), AndroidColor.green(accent), AndroidColor.blue(accent))
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(28f, 28f, WIDTH - 28f, HEIGHT - 28f), 40f, 40f, framePaint)

        // Header: Badge pill + Store Logo & Name
        drawHeaderRow(
            canvas = canvas,
            badgeText = design.badgeText,
            storeName = storeName,
            logoBitmap = logoBitmap,
            badgeBgColor = accent,
            badgeTextColor = bestTextColorOn(accent),
            storeTextColor = AndroidColor.WHITE,
            topY = 66f
        )

        // Headline & Subheadline
        var cursorY = drawHeadlineBlock(
            canvas = canvas,
            headline = design.headline,
            subheadline = design.subheadline,
            startY = 166f,
            headlineColor = AndroidColor.WHITE,
            subColor = AndroidColor.argb(230, 241, 245, 249),
            headlineSize = 62f,
            subSize = 31f
        )
        cursorY += 32f

        // Product Showcase Cards with Photos
        drawProductCardsArea(
            canvas = canvas,
            products = products,
            productBitmaps = productBitmaps,
            topY = cursorY,
            bottomLimitY = HEIGHT - 206f,
            cardBgColor = AndroidColor.argb(248, 255, 255, 255),
            cardBorderColor = AndroidColor.argb(90, AndroidColor.red(accent), AndroidColor.green(accent), AndroidColor.blue(accent)),
            titleColor = AndroidColor.parseColor("#0F172A"),
            metaColor = AndroidColor.parseColor("#475569"),
            priceColor = primary,
            accentColor = accent,
            isDarkCard = false
        )

        drawFooterCtaBar(
            canvas = canvas,
            ctaText = design.callToAction,
            storeName = storeName,
            storePhone = storePhone,
            bgColor = accent,
            textColor = bestTextColorOn(accent)
        )
    }

    // ==================== LAYOUT 2: EDITORIAL LIGHT ====================

    private fun drawEditorialLightPoster(
        canvas: Canvas,
        storeName: String,
        storePhone: String,
        logoBitmap: Bitmap?,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        design: AiPromoCardDesign,
        primary: Int,
        accent: Int,
        secondary: Int
    ) {
        val softLightBg = lightenToSurface(secondary, 0.94f)
        canvas.drawColor(softLightBg)

        // Top bold editorial header band
        val headerHeight = 368f
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), headerHeight,
                intArrayOf(primary, darkenColor(primary, 0.78f)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, -40f, WIDTH.toFloat(), headerHeight), 54f, 54f, headerPaint)

        // Decorative accent corner strip
        val accentStripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(RectF(66f, headerHeight - 12f, 280f, headerHeight + 10f), 11f, 11f, accentStripPaint)

        drawHeaderRow(
            canvas = canvas,
            badgeText = design.badgeText,
            storeName = storeName,
            logoBitmap = logoBitmap,
            badgeBgColor = accent,
            badgeTextColor = bestTextColorOn(accent),
            storeTextColor = AndroidColor.WHITE,
            topY = 56f
        )

        drawHeadlineBlock(
            canvas = canvas,
            headline = design.headline,
            subheadline = design.subheadline,
            startY = 148f,
            headlineColor = AndroidColor.WHITE,
            subColor = AndroidColor.argb(232, 241, 245, 249),
            headlineSize = 56f,
            subSize = 28f
        )

        drawProductCardsArea(
            canvas = canvas,
            products = products,
            productBitmaps = productBitmaps,
            topY = headerHeight + 36f,
            bottomLimitY = HEIGHT - 204f,
            cardBgColor = AndroidColor.WHITE,
            cardBorderColor = AndroidColor.parseColor("#CBD5E1"),
            titleColor = AndroidColor.parseColor("#0F172A"),
            metaColor = AndroidColor.parseColor("#475569"),
            priceColor = primary,
            accentColor = accent,
            isDarkCard = false
        )

        drawFooterCtaBar(
            canvas = canvas,
            ctaText = design.callToAction,
            storeName = storeName,
            storePhone = storePhone,
            bgColor = primary,
            textColor = AndroidColor.WHITE
        )
    }

    // ==================== LAYOUT 3: BOLD SPLIT BANNER (FLASH SALE) ====================

    private fun drawBoldSplitBannerPoster(
        canvas: Canvas,
        storeName: String,
        storePhone: String,
        logoBitmap: Bitmap?,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        design: AiPromoCardDesign,
        primary: Int,
        accent: Int,
        secondary: Int
    ) {
        // Deep energetic backdrop
        val baseDark = darkenColor(secondary, 0.42f)
        canvas.drawColor(baseDark)

        // Angled vibrant slash banner on top
        val slashPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(WIDTH.toFloat(), 0f)
            lineTo(WIDTH.toFloat(), 340f)
            lineTo(0f, 430f)
            close()
        }
        val slashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), 430f,
                intArrayOf(primary, darkenColor(primary, 0.72f)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(slashPath, slashPaint)

        // Vibrant yellow/accent diagonal highlight stripe
        val stripePath = Path().apply {
            moveTo(0f, 424f)
            lineTo(WIDTH.toFloat(), 334f)
            lineTo(WIDTH.toFloat(), 356f)
            lineTo(0f, 446f)
            close()
        }
        canvas.drawPath(stripePath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })

        drawHeaderRow(
            canvas = canvas,
            badgeText = design.badgeText,
            storeName = storeName,
            logoBitmap = logoBitmap,
            badgeBgColor = accent,
            badgeTextColor = bestTextColorOn(accent),
            storeTextColor = AndroidColor.WHITE,
            topY = 58f
        )

        drawHeadlineBlock(
            canvas = canvas,
            headline = design.headline,
            subheadline = design.subheadline,
            startY = 152f,
            headlineColor = AndroidColor.WHITE,
            subColor = AndroidColor.argb(238, 254, 249, 195),
            headlineSize = 62f,
            subSize = 30f
        )

        drawProductCardsArea(
            canvas = canvas,
            products = products,
            productBitmaps = productBitmaps,
            topY = 460f,
            bottomLimitY = HEIGHT - 204f,
            cardBgColor = AndroidColor.WHITE,
            cardBorderColor = accent,
            titleColor = AndroidColor.parseColor("#111827"),
            metaColor = AndroidColor.parseColor("#4B5563"),
            priceColor = primary,
            accentColor = accent,
            isDarkCard = false
        )

        drawFooterCtaBar(
            canvas = canvas,
            ctaText = design.callToAction,
            storeName = storeName,
            storePhone = storePhone,
            bgColor = accent,
            textColor = bestTextColorOn(accent)
        )
    }

    // ==================== LAYOUT 4: MIDNIGHT NEON GLASS ====================

    private fun drawMidnightNeonGlassPoster(
        canvas: Canvas,
        storeName: String,
        storePhone: String,
        logoBitmap: Bitmap?,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        design: AiPromoCardDesign,
        primary: Int,
        accent: Int,
        secondary: Int
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    AndroidColor.parseColor("#090D1A"),
                    darkenColor(primary, 0.45f),
                    darkenColor(secondary, 0.35f)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Glowing neon ambient spheres
        val glow1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(58, AndroidColor.red(accent), AndroidColor.green(accent), AndroidColor.blue(accent))
        }
        val glow2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(54, AndroidColor.red(secondary), AndroidColor.green(secondary), AndroidColor.blue(secondary))
        }
        canvas.drawCircle(160f, 160f, 260f, glow1)
        canvas.drawCircle(WIDTH - 120f, HEIGHT - 320f, 300f, glow2)

        drawHeaderRow(
            canvas = canvas,
            badgeText = design.badgeText,
            storeName = storeName,
            logoBitmap = logoBitmap,
            badgeBgColor = accent,
            badgeTextColor = bestTextColorOn(accent),
            storeTextColor = AndroidColor.WHITE,
            topY = 64f
        )

        var cursorY = drawHeadlineBlock(
            canvas = canvas,
            headline = design.headline,
            subheadline = design.subheadline,
            startY = 166f,
            headlineColor = AndroidColor.WHITE,
            subColor = AndroidColor.argb(225, 203, 213, 225),
            headlineSize = 60f,
            subSize = 30f
        )
        cursorY += 32f

        // Frosted Glass Cards
        drawProductCardsArea(
            canvas = canvas,
            products = products,
            productBitmaps = productBitmaps,
            topY = cursorY,
            bottomLimitY = HEIGHT - 204f,
            cardBgColor = AndroidColor.argb(38, 255, 255, 255),
            cardBorderColor = AndroidColor.argb(150, AndroidColor.red(accent), AndroidColor.green(accent), AndroidColor.blue(accent)),
            titleColor = AndroidColor.WHITE,
            metaColor = AndroidColor.parseColor("#CBD5E1"),
            priceColor = accent,
            accentColor = accent,
            isDarkCard = true
        )

        drawFooterCtaBar(
            canvas = canvas,
            ctaText = design.callToAction,
            storeName = storeName,
            storePhone = storePhone,
            bgColor = accent,
            textColor = bestTextColorOn(accent)
        )
    }

    // ==================== LAYOUT 5: WARM MAGAZINE SHOWCASE (TOP PHOTO GALLERY) ====================

    private fun drawWarmMagazineShowcasePoster(
        canvas: Canvas,
        storeName: String,
        storePhone: String,
        logoBitmap: Bitmap?,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        design: AiPromoCardDesign,
        primary: Int,
        accent: Int,
        secondary: Int
    ) {
        val creamBg = lightenToSurface(secondary, 0.93f)
        canvas.drawColor(creamBg)

        // Subtle warm top arch tint
        val topWash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(28, AndroidColor.red(primary), AndroidColor.green(primary), AndroidColor.blue(primary))
        }
        canvas.drawCircle(WIDTH / 2f, -120f, 640f, topWash)

        drawHeaderRow(
            canvas = canvas,
            badgeText = design.badgeText,
            storeName = storeName,
            logoBitmap = logoBitmap,
            badgeBgColor = primary,
            badgeTextColor = AndroidColor.WHITE,
            storeTextColor = AndroidColor.parseColor("#1E293B"),
            topY = 58f
        )

        var cursorY = drawHeadlineBlock(
            canvas = canvas,
            headline = design.headline,
            subheadline = design.subheadline,
            startY = 152f,
            headlineColor = AndroidColor.parseColor("#0F172A"),
            subColor = AndroidColor.parseColor("#475569"),
            headlineSize = 58f,
            subSize = 29f
        )
        cursorY += 26f

        // Top Big Visual Product Photo Showcase Row (1 big hero OR 2-3 side-by-side framed photos!)
        val galleryHeight = if (products.size == 1) 430f else 330f
        val gap = 22f
        val innerWidth = WIDTH - 128f
        val count = products.size.coerceAtLeast(1)
        val tileW = (innerWidth - gap * (count - 1)) / count.toFloat()

        products.forEachIndexed { idx, prod ->
            val left = 64f + idx * (tileW + gap)
            val rect = RectF(left, cursorY, left + tileW, cursorY + galleryHeight)
            // Card shadow/border
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(rect, 30f, 30f, borderPaint)
            val photoRect = RectF(rect.left + 8f, rect.top + 8f, rect.right - 8f, rect.bottom - 8f)
            drawRoundedProductPhoto(
                canvas = canvas,
                bitmap = productBitmaps[prod.id],
                rect = photoRect,
                cornerRadius = 24f,
                fallbackPrimary = primary,
                fallbackAccent = accent,
                productName = prod.name,
                category = prod.category
            )
            // Floating price tag pill at bottom-left of photo
            val creditTotal = if (prod.defaultCreditPrice > 0L) prod.defaultCreditPrice else prod.cashPrice
            val estInstallment = (creditTotal / 6L).coerceAtLeast(1000L)
            val tagText = FormatUtils.formatRupiah(estInstallment) + "/bln"
            val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bestTextColorOn(accent)
                textSize = if (count == 3) 22f else 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textW = tagPaint.measureText(tagText)
            val pillRect = RectF(
                photoRect.left + 12f,
                photoRect.bottom - 56f,
                (photoRect.left + 12f + textW + 28f).coerceAtMost(photoRect.right - 12f),
                photoRect.bottom - 12f
            )
            canvas.drawRoundRect(pillRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            canvas.drawText(tagText, pillRect.left + 14f, pillRect.bottom - 14f, tagPaint)
        }

        cursorY += galleryHeight + 24f

        // Structured Price List Card below the photo gallery
        val listBottom = HEIGHT - 204f
        val listRect = RectF(64f, cursorY, WIDTH - 64f, listBottom)
        canvas.drawRoundRect(listRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE })
        canvas.drawRoundRect(
            listRect,
            30f,
            30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(60, AndroidColor.red(primary), AndroidColor.green(primary), AndroidColor.blue(primary))
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )

        val rowSpace = ((listRect.height() - 36f) / products.size.coerceAtLeast(1)).coerceIn(88f, 165f)
        val rowTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0F172A")
            textSize = 33f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#64748B")
            textSize = 24f
        }
        val rowPricePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E2E8F0")
            strokeWidth = 2f
        }

        products.forEachIndexed { idx, prod ->
            val rowTop = listRect.top + 18f + idx * rowSpace
            val centerY = rowTop + rowSpace / 2f
            val creditTotal = if (prod.defaultCreditPrice > 0L) prod.defaultCreditPrice else prod.cashPrice
            val estCicilan = (creditTotal / 6L).coerceAtLeast(1000L)

            canvas.drawText(prod.name.take(26), listRect.left + 30f, centerY - 6f, rowTitlePaint)
            canvas.drawText(
                "${prod.category.ifBlank { "Katalog" }} • Tunai ${FormatUtils.formatRupiah(prod.cashPrice)}",
                listRect.left + 30f,
                centerY + 28f,
                rowMetaPaint
            )
            canvas.drawText(
                "Kredit ${FormatUtils.formatRupiah(creditTotal)}",
                listRect.right - 30f,
                centerY - 6f,
                rowPricePaint
            )
            val estRightPaint = TextPaint(rowMetaPaint).apply {
                textAlign = Paint.Align.RIGHT
                color = darkenColor(accent, 0.72f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                "Mulai ${FormatUtils.formatRupiah(estCicilan)}/cicilan",
                listRect.right - 30f,
                centerY + 28f,
                estRightPaint
            )

            if (idx < products.lastIndex) {
                canvas.drawLine(
                    listRect.left + 28f,
                    rowTop + rowSpace,
                    listRect.right - 28f,
                    rowTop + rowSpace,
                    dividerPaint
                )
            }
        }

        drawFooterCtaBar(
            canvas = canvas,
            ctaText = design.callToAction,
            storeName = storeName,
            storePhone = storePhone,
            bgColor = primary,
            textColor = AndroidColor.WHITE
        )
    }

    // ==================== SHARED HIGH-CRAFT DRAWING BUILDING BLOCKS ====================

    private fun drawHeaderRow(
        canvas: Canvas,
        badgeText: String,
        storeName: String,
        logoBitmap: Bitmap?,
        badgeBgColor: Int,
        badgeTextColor: Int,
        storeTextColor: Int,
        topY: Float
    ) {
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeTextColor
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cleanBadge = badgeText.ifBlank { "PROMO SPESIAL" }.uppercase(Locale.ROOT).take(26)
        val badgeWidth = (badgeTextPaint.measureText(cleanBadge) + 56f).coerceIn(220f, 520f)
        val badgeRect = RectF(64f, topY, 64f + badgeWidth, topY + 60f)
        canvas.drawRoundRect(badgeRect, 30f, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBgColor })
        canvas.drawText(cleanBadge, badgeRect.left + 28f, badgeRect.top + 39f, badgeTextPaint)

        // Store logo + Store Name on top-right
        val rightEdge = WIDTH - 64f
        var storeTextRight = rightEdge
        if (logoBitmap != null) {
            val logoSize = 60f
            val logoRect = RectF(rightEdge - logoSize, topY, rightEdge, topY + logoSize)
            drawRoundedBitmapCenterCrop(canvas, logoBitmap, logoRect, 16f)
            storeTextRight = logoRect.left - 16f
        }
        val storePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = storeTextColor
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(storeName.ifBlank { "BUKUKREDIT" }.uppercase(Locale.ROOT).take(20), storeTextRight, topY + 41f, storePaint)
    }

    private fun drawHeadlineBlock(
        canvas: Canvas,
        headline: String,
        subheadline: String,
        startY: Float,
        headlineColor: Int,
        subColor: Int,
        headlineSize: Float,
        subSize: Float
    ): Float {
        val maxTextWidth = WIDTH - 128
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headlineColor
            textSize = headlineSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headlineLayout = StaticLayout.Builder.obtain(
            headline, 0, headline.length, headlinePaint, maxTextWidth
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(2).build()
        canvas.save()
        canvas.translate(64f, startY)
        headlineLayout.draw(canvas)
        canvas.restore()

        val subY = startY + headlineLayout.height + 16f
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = subSize
        }
        val subLayout = StaticLayout.Builder.obtain(
            subheadline, 0, subheadline.length, subPaint, maxTextWidth
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(2).build()
        canvas.save()
        canvas.translate(64f, subY)
        subLayout.draw(canvas)
        canvas.restore()

        return subY + subLayout.height
    }

    private fun drawProductCardsArea(
        canvas: Canvas,
        products: List<ProductItem>,
        productBitmaps: Map<String, Bitmap?>,
        topY: Float,
        bottomLimitY: Float,
        cardBgColor: Int,
        cardBorderColor: Int,
        titleColor: Int,
        metaColor: Int,
        priceColor: Int,
        accentColor: Int,
        isDarkCard: Boolean
    ) {
        if (products.isEmpty()) return
        val availableH = (bottomLimitY - topY).coerceAtLeast(220f)
        val count = products.size

        // Special Hero Spotlight Layout when only 1 product is chosen
        if (count == 1) {
            val prod = products.first()
            val cardRect = RectF(64f, topY, WIDTH - 64f, (topY + availableH).coerceAtMost(bottomLimitY))
            canvas.drawRoundRect(cardRect, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBgColor })
            canvas.drawRoundRect(
                cardRect, 34f, 34f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cardBorderColor
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
            )

            // Large centered hero product photo on top portion of the card
            val photoH = (cardRect.height() * 0.58f).coerceIn(220f, 410f)
            val photoRect = RectF(cardRect.left + 26f, cardRect.top + 26f, cardRect.right - 26f, cardRect.top + 26f + photoH)
            drawRoundedProductPhoto(
                canvas = canvas,
                bitmap = productBitmaps[prod.id],
                rect = photoRect,
                cornerRadius = 26f,
                fallbackPrimary = priceColor,
                fallbackAccent = accentColor,
                productName = prod.name,
                category = prod.category
            )

            val infoTop = photoRect.bottom + 28f
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = titleColor
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = metaColor
                textSize = 28f
            }
            val pricePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = priceColor
                textSize = 48f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val creditTotal = if (prod.defaultCreditPrice > 0L) prod.defaultCreditPrice else prod.cashPrice
            val estPerMonth = (creditTotal / 6L).coerceAtLeast(1000L)

            canvas.drawText(prod.name.take(30), cardRect.left + 32f, infoTop + 34f, titlePaint)
            canvas.drawText(
                "Kategori: ${prod.category.ifBlank { "Pilihan" }}  •  Tunai ${FormatUtils.formatRupiah(prod.cashPrice)}",
                cardRect.left + 32f,
                infoTop + 76f,
                metaPaint
            )
            canvas.drawText(
                "Mulai ${FormatUtils.formatRupiah(estPerMonth)} / cicilan",
                cardRect.left + 32f,
                cardRect.bottom - 34f,
                pricePaint
            )
            val rightPaint = TextPaint(metaPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(
                "Kredit ${FormatUtils.formatRupiah(creditTotal)}",
                cardRect.right - 32f,
                cardRect.bottom - 36f,
                rightPaint
            )
            return
        }

        // 2 or 3 product cards — each card features a prominent square product photo on the left!
        val spacing = 22f
        val cardH = ((availableH - spacing * (count - 1)) / count.toFloat()).coerceIn(176f, 276f)
        val totalBlockH = cardH * count + spacing * (count - 1)
        var cardTop = topY + ((availableH - totalBlockH) / 2f).coerceAtLeast(0f)

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBgColor }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val prodTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = if (count == 2) 38f else 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val prodMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = metaColor
            textSize = if (count == 2) 26f else 23f
        }
        val prodPricePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = priceColor
            textSize = if (count == 2) 40f else 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        products.forEach { prod ->
            val rect = RectF(64f, cardTop, WIDTH - 64f, cardTop + cardH)
            canvas.drawRoundRect(rect, 30f, 30f, cardBgPaint)
            canvas.drawRoundRect(rect, 30f, 30f, cardBorderPaint)

            // Product photo thumbnail on the left inside the card
            val photoPad = 16f
            val photoSide = (cardH - photoPad * 2f).coerceIn(138f, 224f)
            val photoRect = RectF(
                rect.left + photoPad,
                rect.top + photoPad,
                rect.left + photoPad + photoSide,
                rect.top + photoPad + photoSide
            )
            drawRoundedProductPhoto(
                canvas = canvas,
                bitmap = productBitmaps[prod.id],
                rect = photoRect,
                cornerRadius = 22f,
                fallbackPrimary = if (isDarkCard) accentColor else priceColor,
                fallbackAccent = accentColor,
                productName = prod.name,
                category = prod.category
            )

            // Text area to the right of the product photo
            val textLeft = photoRect.right + 24f
            val creditTotal = if (prod.defaultCreditPrice > 0L) prod.defaultCreditPrice else prod.cashPrice
            val estPerMonth = (creditTotal / 6L).coerceAtLeast(1000L)

            canvas.drawText(prod.name.take(24), textLeft, rect.top + (if (count == 2) 64f else 54f), prodTitlePaint)
            canvas.drawText(
                "${prod.category.ifBlank { "Pilihan" }} • Tunai ${FormatUtils.formatRupiah(prod.cashPrice)}",
                textLeft,
                rect.top + (if (count == 2) 106f else 90f),
                prodMetaPaint
            )

            // Installment highlight
            canvas.drawText(
                "Mulai ${FormatUtils.formatRupiah(estPerMonth)} / bln",
                textLeft,
                rect.bottom - (if (count == 2) 56f else 48f),
                prodPricePaint
            )
            canvas.drawText(
                "Total Kredit ${FormatUtils.formatRupiah(creditTotal)}",
                textLeft,
                rect.bottom - 20f,
                prodMetaPaint
            )

            cardTop += cardH + spacing
        }
    }

    private fun drawRoundedProductPhoto(
        canvas: Canvas,
        bitmap: Bitmap?,
        rect: RectF,
        cornerRadius: Float,
        fallbackPrimary: Int,
        fallbackAccent: Int,
        productName: String,
        category: String
    ) {
        if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
            drawRoundedBitmapCenterCrop(canvas, bitmap, rect, cornerRadius)
            // Subtle crisp border around photo
            canvas.drawRoundRect(
                rect,
                cornerRadius,
                cornerRadius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(45, 15, 23, 42)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
            )
        } else {
            // Styled product emblem placeholder when product has no photo yet
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(
                        AndroidColor.argb(48, AndroidColor.red(fallbackPrimary), AndroidColor.green(fallbackPrimary), AndroidColor.blue(fallbackPrimary)),
                        AndroidColor.argb(38, AndroidColor.red(fallbackAccent), AndroidColor.green(fallbackAccent), AndroidColor.blue(fallbackAccent))
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)
            val initial = productName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
            val initialPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fallbackPrimary
                textSize = (rect.height() * 0.34f).coerceIn(40f, 84f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fallbackPrimary
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val cx = rect.centerX()
            val cy = rect.centerY()
            canvas.drawText(initial, cx, cy + 8f, initialPaint)
            canvas.drawText(category.ifBlank { "BARANG" }.uppercase(Locale.ROOT).take(12), cx, rect.bottom - 20f, labelPaint)
        }
    }

    private fun drawRoundedBitmapCenterCrop(
        canvas: Canvas,
        bitmap: Bitmap,
        destRect: RectF,
        cornerRadius: Float
    ) {
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(destRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val dw = destRect.width()
        val dh = destRect.height()
        val scale = maxOf(dw / bw, dh / bh)
        val srcW = dw / scale
        val srcH = dh / scale
        val srcLeft = ((bw - srcW) / 2f).toInt().coerceAtLeast(0)
        val srcTop = ((bh - srcH) / 2f).toInt().coerceAtLeast(0)
        val srcRect = Rect(
            srcLeft,
            srcTop,
            (srcLeft + srcW.toInt()).coerceAtMost(bitmap.width),
            (srcTop + srcH.toInt()).coerceAtMost(bitmap.height)
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, srcRect, destRect, paint)
        canvas.restore()
    }

    private fun drawFooterCtaBar(
        canvas: Canvas,
        ctaText: String,
        storeName: String,
        storePhone: String,
        bgColor: Int,
        textColor: Int
    ) {
        val footerTop = HEIGHT - 180f
        val footerRect = RectF(64f, footerTop, WIDTH - 64f, HEIGHT - 56f)
        canvas.drawRoundRect(footerRect, 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })

        val ctaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(ctaText.ifBlank { "Chat WhatsApp Sekarang!" }.take(34), WIDTH / 2f, footerTop + 56f, ctaPaint)

        val contactLine = if (storePhone.isNotBlank()) {
            "WhatsApp / Info: $storePhone • $storeName"
        } else {
            storeName.ifBlank { "Hubungi Toko Kami Sekarang" }
        }
        val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(232, AndroidColor.red(textColor), AndroidColor.green(textColor), AndroidColor.blue(textColor))
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(contactLine.take(48), WIDTH / 2f, footerTop + 98f, contactPaint)
    }

    private fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun parseHexColor(rawHex: String, fallbackHex: String): Int {
        val cleaned = rawHex.trim().let { if (it.startsWith("#")) it else "#$it" }
        return runCatching { AndroidColor.parseColor(cleaned) }
            .getOrElse { AndroidColor.parseColor(fallbackHex) }
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (AndroidColor.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(color) * factor).toInt().coerceIn(0, 255)
        return AndroidColor.rgb(r, g, b)
    }

    private fun lightenToSurface(color: Int, blendWhite: Float): Int {
        val r = (AndroidColor.red(color) * (1f - blendWhite) + 255f * blendWhite).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(color) * (1f - blendWhite) + 255f * blendWhite).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(color) * (1f - blendWhite) + 255f * blendWhite).toInt().coerceIn(0, 255)
        return AndroidColor.rgb(r, g, b)
    }

    private fun bestTextColorOn(bgColor: Int): Int {
        val luminance = (0.299 * AndroidColor.red(bgColor) +
            0.587 * AndroidColor.green(bgColor) +
            0.114 * AndroidColor.blue(bgColor)) / 255.0
        return if (luminance > 0.62) AndroidColor.parseColor("#0F172A") else AndroidColor.WHITE
    }
}
