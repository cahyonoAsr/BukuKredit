package com.bukukredit.bukukredit

import android.util.Base64
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.service.ExcelBackupGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExcelBackupGeneratorTest {

    @Test
    fun `workbook builds valid xlsx zip and extracts separated png and jpg photos`() {
        val fakePngBytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02
        )
        val fakeJpgBytes = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x11, 0x22
        )
        val pngB64 = Base64.encodeToString(fakePngBytes, Base64.NO_WRAP)
        val jpgB64 = Base64.encodeToString(fakeJpgBytes, Base64.NO_WRAP)

        val profile = UserProfile(
            userId = "u1",
            storeName = "Toko Maju & Jaya",
            storePhone = "08123456789",
            storeAddress = "Jl. Merdeka <10>"
        )
        val customers = listOf(
            Customer(
                id = "cust123456",
                name = "Budi Santoso",
                phone = "081111111",
                address = "Bandung",
                facePhotoBase64 = jpgB64,
                ktpPhotoBase64 = jpgB64,
                signatureBase64 = pngB64
            )
        )
        val products = listOf(
            ProductItem(
                id = "prod1",
                name = "Kulkas 2 Pintu",
                category = "Elektronik",
                cashPrice = 3_000_000L,
                defaultCreditPrice = 3_900_000L,
                stock = 4L
            )
        )
        val credits = listOf(
            CreditContract(
                id = "cred987654",
                customerId = "cust123456",
                customerName = "Budi Santoso",
                customerPhone = "081111111",
                productId = "prod1",
                productName = "Kulkas 2 Pintu",
                totalPrice = 3_900_000L,
                downPayment = 400_000L,
                principalFinanced = 3_500_000L,
                frequency = "MONTHLY",
                totalInstallments = 10L,
                installmentAmount = 350_000L,
                remainingBalance = 3_500_000L,
                agreementText = "Perjanjian & ketentuan kredit <resmi>.",
                customerSignatureBase64 = pngB64,
                agreementSignedAtMillis = 1700000000000L
            )
        )
        val payments = listOf(
            CashflowEntry(
                id = "pay1",
                receiptNumber = "DP-1001",
                entryType = "DOWN_PAYMENT",
                direction = "IN",
                creditId = "cred987654",
                customerId = "cust123456",
                customerName = "Budi Santoso",
                productName = "Kulkas 2 Pintu",
                amount = 400_000L,
                remainingAfterPayment = 3_500_000L,
                paidAtMillis = 1700000000000L
            )
        )

        val photos = ExcelBackupGenerator.extractPhotoAssets(customers, credits)
        assertEquals(4, photos.size)
        assertTrue(photos.any { it.fileName.endsWith("_wajah.jpg") && it.mimeType == "image/jpeg" })
        assertTrue(photos.any { it.fileName.endsWith("_ktp.jpg") && it.mimeType == "image/jpeg" })
        assertTrue(photos.any { it.fileName.endsWith("_ttd.png") && it.mimeType == "image/png" })
        assertTrue(photos.any { it.fileName.endsWith("_ttd_perjanjian.png") && it.mimeType == "image/png" })

        val xlsxBytes = ExcelBackupGenerator.buildWorkbookBytes(
            profile = profile,
            customers = customers,
            products = products,
            credits = credits,
            payments = payments,
            photoFolderHint = "Pictures / Foto Buku Kredit"
        )
        assertTrue(xlsxBytes.isNotEmpty())

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes()
                entry = zip.nextEntry
            }
        }

        val expectedEntries = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/_rels/workbook.xml.rels",
            "xl/workbook.xml",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
            "xl/worksheets/sheet3.xml",
            "xl/worksheets/sheet4.xml",
            "xl/worksheets/sheet5.xml"
        )
        expectedEntries.forEach { key ->
            assertTrue("Missing zip entry $key", entries.containsKey(key))
        }

        val docBuilder = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder()
        entries.forEach { (_, xmlBytes) ->
            docBuilder.parse(ByteArrayInputStream(xmlBytes))
        }

        val customerXml = entries["xl/worksheets/sheet2.xml"]!!.toString(Charsets.UTF_8)
        assertTrue(customerXml.contains("pelanggan_budi_santoso_cust1234_wajah.jpg"))
        assertTrue(customerXml.contains("pelanggan_budi_santoso_cust1234_ktp.jpg"))
        val summaryXml = entries["xl/worksheets/sheet1.xml"]!!.toString(Charsets.UTF_8)
        assertTrue(summaryXml.contains("Toko Maju &amp; Jaya"))
        assertTrue(summaryXml.contains("Pictures / Foto Buku Kredit"))
    }
}
