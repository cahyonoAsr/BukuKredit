package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.UserProfile
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Generates legally formatted multi-page A4 PDF documents for signed credit agreements,
 * including business logo, full agreement clauses, handover photo, First Party signature,
 * Customer signature, and Witness 1 & Witness 2 signatures.
 */
object CreditAgreementPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 42f
    private const val MARGIN_V = 42f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_H * 2).toInt()

    fun buildSuggestedFileName(credit: CreditContract): String {
        val slug = credit.customerName.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "pelanggan" }
        val shortId = credit.id.take(6).ifBlank { (1000..9999).random().toString() }
        return "Perjanjian_Kredit_${slug}_${shortId}.pdf"
    }

    fun generatePdfBytes(
        credit: CreditContract,
        profile: UserProfile?,
        resolvedAgreementText: String,
        customerFacePhotoBase64: String = "",
        customerKtpPhotoBase64: String = ""
    ): ByteArray {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN_V

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_V) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN_V
            }
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5C46")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#444444")
            textSize = 9.5f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1E1C")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1E1C")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#333333")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val smallCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D5C46")
            strokeWidth = 1.5f
        }
        val boxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCCCCC")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        val logoBitmap = decodeBitmap(profile?.storeLogoBase64.orEmpty())
        val customerFaceBitmap = decodeBitmap(customerFacePhotoBase64)
        val customerKtpBitmap = decodeBitmap(customerKtpPhotoBase64)
        val handoverBitmap = decodeBitmap(credit.handoverPhotoBase64)
        val firstPartySig = decodeBitmap(
            profile?.firstPartySignatureBase64?.takeIf { it.isNotBlank() }
                ?: credit.firstPartySignatureBase64
        )
        val customerSig = decodeBitmap(credit.customerSignatureBase64)
        var w1Sig: Bitmap? = null
        var w2Sig: Bitmap? = null

        try {
            // 1. Header with optional Store Logo
            val storeName = profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
            var textStartX = MARGIN_H
            var headerBottomY = y
            if (logoBitmap != null) {
                val logoSize = 48
                drawBitmapFit(canvas, logoBitmap, MARGIN_H, y, logoSize.toFloat(), logoSize.toFloat())
                textStartX = MARGIN_H + logoSize + 12f
                headerBottomY = y + logoSize
            }

            canvas.drawText(storeName.uppercase(), textStartX, y + 16f, titlePaint)
            var infoY = y + 30f
            val storePhone = profile?.storePhone?.trim().orEmpty()
            if (storePhone.isNotEmpty()) {
                canvas.drawText("Telp / WA: $storePhone", textStartX, infoY, subPaint)
                infoY += 13f
            }
            val storeAddress = profile?.storeAddress?.trim().orEmpty()
            if (storeAddress.isNotEmpty()) {
                canvas.drawText(storeAddress.take(90), textStartX, infoY, subPaint)
                infoY += 13f
            }
            y = maxOf(headerBottomY, infoY) + 8f
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, dividerPaint)
            y += 18f

            // 2. Contract Reference Box
            val refLine = "No. Kontrak: ${credit.id.take(12).ifBlank { "-" }}   |   No. KTP: ${credit.customerKtpNumber.ifBlank { "-" }}   |   Tanggal: ${FormatUtils.formatDate(credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis())}"
            canvas.drawText(refLine, MARGIN_H, y, subPaint)
            y += 16f

            // 3. Body Agreement Clauses (paginated line-by-line)
            val paragraphs = resolvedAgreementText.split("\n")
            for (paragraph in paragraphs) {
                if (paragraph.isBlank()) {
                    y += 8f
                    continue
                }
                val layout = StaticLayout.Builder.obtain(
                    paragraph,
                    0,
                    paragraph.length,
                    bodyTextPaint,
                    CONTENT_WIDTH
                )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2.5f, 1.0f)
                    .build()
                ensureSpace(layout.height + 6f)
                canvas.save()
                canvas.translate(MARGIN_H, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 5f
            }

            // 4. Lampiran Identitas Pelanggan (Foto Pelanggan & Foto KTP langsung dari Data Pelanggan)
            if (customerFaceBitmap != null || customerKtpBitmap != null) {
                ensureSpace(172f)
                y += 10f
                canvas.drawText("Lampiran Identitas Pelanggan (Data Pelanggan):", MARGIN_H, y, headingPaint)
                y += 12f
                val photoGap = 18f
                val photoColW = (CONTENT_WIDTH - photoGap) / 2f
                val photoBoxH = 122f
                val faceBoxX = MARGIN_H
                val ktpBoxX = MARGIN_H + photoColW + photoGap

                // Foto Pelanggan box
                canvas.drawText("FOTO PELANGGAN", faceBoxX + photoColW / 2f, y + 9f, labelPaint)
                val boxTop = y + 14f
                canvas.drawRect(faceBoxX, boxTop, faceBoxX + photoColW, boxTop + photoBoxH, boxBorderPaint)
                if (customerFaceBitmap != null) {
                    drawBitmapFit(canvas, customerFaceBitmap, faceBoxX + 4f, boxTop + 4f, photoColW - 8f, photoBoxH - 8f)
                } else {
                    canvas.drawText("Foto wajah belum tersedia", faceBoxX + photoColW / 2f, boxTop + photoBoxH / 2f, smallCenterPaint)
                }

                // Foto KTP box
                canvas.drawText("FOTO KTP", ktpBoxX + photoColW / 2f, y + 9f, labelPaint)
                canvas.drawRect(ktpBoxX, boxTop, ktpBoxX + photoColW, boxTop + photoBoxH, boxBorderPaint)
                if (customerKtpBitmap != null) {
                    drawBitmapFit(canvas, customerKtpBitmap, ktpBoxX + 4f, boxTop + 4f, photoColW - 8f, photoBoxH - 8f)
                } else {
                    canvas.drawText("Foto KTP belum tersedia", ktpBoxX + photoColW / 2f, boxTop + photoBoxH / 2f, smallCenterPaint)
                }
                y = boxTop + photoBoxH + 14f
            }

            // 5. Optional Handover Photo (Pelanggan dengan Barang)
            if (handoverBitmap != null) {
                ensureSpace(150f)
                y += 10f
                canvas.drawText("Dokumentasi Serah Terima Barang dengan Pelanggan:", MARGIN_H, y, headingPaint)
                y += 10f
                val imgW = 190f
                val imgH = 120f
                canvas.drawRect(MARGIN_H, y, MARGIN_H + imgW, y + imgH, boxBorderPaint)
                drawBitmapFit(canvas, handoverBitmap, MARGIN_H + 3f, y + 3f, imgW - 6f, imgH - 6f)
                y += imgH + 14f
            }

            // 6. Signatures Grid (Pihak Pertama, Pihak Kedua / Pelanggan, Saksi 1, Saksi 2)
            val resolvedW1Name = credit.witness1Name.ifBlank { profile?.defaultWitness1Name.orEmpty().trim() }
            val resolvedW1SigRaw = credit.witness1SignatureBase64.ifBlank { profile?.defaultWitness1SignatureBase64.orEmpty() }
            val resolvedW2Name = credit.witness2Name.ifBlank { profile?.defaultWitness2Name.orEmpty().trim() }
            val resolvedW2SigRaw = credit.witness2SignatureBase64.ifBlank { profile?.defaultWitness2SignatureBase64.orEmpty() }

            val hasWitnesses = resolvedW1Name.isNotBlank() ||
                resolvedW1SigRaw.isNotBlank() ||
                resolvedW2Name.isNotBlank() ||
                resolvedW2SigRaw.isNotBlank()

            val sigRowsNeeded = if (hasWitnesses) 235f else 125f
            ensureSpace(sigRowsNeeded)
            y += 14f
            val signedTimeLabel = if (credit.agreementSignedAtMillis > 0L) {
                "Ditandatangani secara digital pada ${FormatUtils.formatDateTime(credit.agreementSignedAtMillis)}"
            } else {
                "Tanggal Akad: ${FormatUtils.formatDate(credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis())}"
            }
            canvas.drawText(signedTimeLabel, MARGIN_H, y, subPaint)
            y += 16f

            val colW = (CONTENT_WIDTH - 24f) / 2f
            val leftX = MARGIN_H
            val rightX = MARGIN_H + colW + 24f

            drawSignatureSlot(
                canvas = canvas,
                x = leftX,
                y = y,
                width = colW,
                roleLabel = "PIHAK PERTAMA (KREDITUR)",
                nameLabel = storeName,
                signature = firstPartySig,
                labelPaint = labelPaint,
                smallCenterPaint = smallCenterPaint,
                boxBorderPaint = boxBorderPaint
            )
            drawSignatureSlot(
                canvas = canvas,
                x = rightX,
                y = y,
                width = colW,
                roleLabel = "PIHAK KEDUA (PELANGGAN)",
                nameLabel = credit.customerName.ifBlank { "Pelanggan" },
                signature = customerSig,
                labelPaint = labelPaint,
                smallCenterPaint = smallCenterPaint,
                boxBorderPaint = boxBorderPaint
            )
            y += 108f

            if (hasWitnesses) {
                w1Sig = decodeBitmap(resolvedW1SigRaw)
                w2Sig = decodeBitmap(resolvedW2SigRaw)
                drawSignatureSlot(
                    canvas = canvas,
                    x = leftX,
                    y = y,
                    width = colW,
                    roleLabel = "SAKSI I",
                    nameLabel = resolvedW1Name.ifBlank { "(..................................)" },
                    signature = w1Sig,
                    labelPaint = labelPaint,
                    smallCenterPaint = smallCenterPaint,
                    boxBorderPaint = boxBorderPaint
                )
                drawSignatureSlot(
                    canvas = canvas,
                    x = rightX,
                    y = y,
                    width = colW,
                    roleLabel = "SAKSI II",
                    nameLabel = resolvedW2Name.ifBlank { "(..................................)" },
                    signature = w2Sig,
                    labelPaint = labelPaint,
                    smallCenterPaint = smallCenterPaint,
                    boxBorderPaint = boxBorderPaint
                )
                y += 108f
            }

            // Footer
            val footerText = profile?.receiptFooterNote?.takeIf { it.isNotBlank() }
                ?: "Dokumen perjanjian kredit sah — disimpan oleh $storeName"
            canvas.drawText(footerText, PAGE_WIDTH / 2f, PAGE_HEIGHT - 22f, smallCenterPaint)

            doc.finishPage(page)

            val baos = ByteArrayOutputStream()
            doc.writeTo(baos)
            return baos.toByteArray()
        } finally {
            runCatching { doc.close() }
            logoBitmap?.recycle()
            customerFaceBitmap?.recycle()
            customerKtpBitmap?.recycle()
            handoverBitmap?.recycle()
            firstPartySig?.recycle()
            customerSig?.recycle()
            w1Sig?.recycle()
            w2Sig?.recycle()
        }
    }

    fun sharePdf(context: Context, fileName: String, pdfBytes: ByteArray): Result<Unit> {
        return try {
            val dir = File(context.cacheDir, "shared_agreements").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeBytes(pdfBytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, fileName.removeSuffix(".pdf"))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Perjanjian Kredit (PDF)"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun drawSignatureSlot(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        roleLabel: String,
        nameLabel: String,
        signature: Bitmap?,
        labelPaint: Paint,
        smallCenterPaint: Paint,
        boxBorderPaint: Paint
    ) {
        val centerX = x + width / 2f
        canvas.drawText(roleLabel, centerX, y + 10f, labelPaint)
        val boxTop = y + 16f
        val boxHeight = 64f
        canvas.drawRect(x, boxTop, x + width, boxTop + boxHeight, boxBorderPaint)
        if (signature != null) {
            drawBitmapFit(canvas, signature, x + 6f, boxTop + 4f, width - 12f, boxHeight - 8f)
        }
        canvas.drawText(nameLabel.take(36), centerX, boxTop + boxHeight + 14f, smallCenterPaint)
    }

    private fun decodeBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun drawBitmapFit(canvas: Canvas, bmp: Bitmap, left: Float, top: Float, maxW: Float, maxH: Float) {
        if (bmp.width <= 0 || bmp.height <= 0) return
        val scale = minOf(maxW / bmp.width.toFloat(), maxH / bmp.height.toFloat())
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val dx = left + (maxW - drawW) / 2f
        val dy = top + (maxH - drawH) / 2f
        val dest = Rect(dx.toInt(), dy.toInt(), (dx + drawW).toInt(), (dy + drawH).toInt())
        canvas.drawBitmap(bmp, null, dest, null)
    }
}
