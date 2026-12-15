package com.bukukredit.bukukredit

import android.bluetooth.BluetoothClass
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import com.bukukredit.bukukredit.service.BluetoothThermalPrinterService
import com.bukukredit.bukukredit.service.DiscoveredBluetoothDevice
import com.bukukredit.bukukredit.service.PrinterPaperWidth
import com.bukukredit.bukukredit.service.ThermalFormatOptions
import com.bukukredit.bukukredit.service.ThermalReceiptFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothThermalPrinterTest {

    private val sampleProfile = UserProfile(
        storeName = "Toko Berkah Jaya",
        storePhone = "081234567890",
        storeAddress = "Jl. Merdeka No. 10, Bandung",
        receiptFooterNote = "Terima kasih sudah membayar tepat waktu."
    )

    private val kreditContract = CreditContract(
        id = "cr-1",
        customerName = "Budi Santoso",
        productName = "Kulkas 2 Pintu Sharp",
        totalPrice = 3_600_000L,
        downPayment = 600_000L,
        principalFinanced = 3_000_000L,
        installmentAmount = 300_000L,
        totalInstallments = 10L,
        frequency = InstallmentFrequency.MONTHLY.name,
        remainingBalance = 2_400_000L,
        contractType = ContractType.KREDIT.name,
        appMode = AppOperatingMode.KREDIT.name
    )

    private val kreditEntry = CashflowEntry(
        id = "cf-1",
        receiptNumber = "KW-20260401-001",
        creditId = "cr-1",
        customerName = "Budi Santoso",
        productName = "Kulkas 2 Pintu Sharp",
        entryType = EntryType.INSTALLMENT.name,
        amount = 300_000L,
        remainingAfterPayment = 2_400_000L,
        installmentNumber = 2L,
        totalInstallments = 10L,
        paymentMethod = PaymentMethod.TUNAI.name,
        recordedByName = "Andi Kolektor",
        notes = "Bayar lunas tepat waktu",
        paidAtMillis = 1_775_000_000_000L,
        nextDueDateMillis = 1_777_600_000_000L,
        appMode = AppOperatingMode.KREDIT.name
    )

    private val hutangContract = CreditContract(
        id = "hp-1",
        customerName = "Siti Aminah",
        productName = "Pinjaman Modal Warung",
        totalPrice = 1_200_000L,
        downPayment = 0L,
        principalFinanced = 1_200_000L,
        installmentAmount = 100_000L,
        totalInstallments = 12L,
        frequency = InstallmentFrequency.WEEKLY.name,
        remainingBalance = 900_000L,
        contractType = ContractType.HUTANG.name,
        appMode = AppOperatingMode.HUTANG_PIUTANG.name
    )

    private val hutangEntry = CashflowEntry(
        id = "cf-2",
        receiptNumber = "HP-20260401-002",
        creditId = "hp-1",
        customerName = "Siti Aminah",
        productName = "Pinjaman Modal Warung",
        entryType = EntryType.INSTALLMENT.name,
        amount = 100_000L,
        remainingAfterPayment = 900_000L,
        installmentNumber = 3L,
        totalInstallments = 12L,
        paymentMethod = PaymentMethod.TRANSFER.name,
        recordedByName = "Super User",
        paidAtMillis = 1_775_000_000_000L,
        nextDueDateMillis = 1_775_600_000_000L,
        appMode = AppOperatingMode.HUTANG_PIUTANG.name
    )

    @Test
    fun escPosReceipt_startsWithInitCommand_andFormatsKredit58mm() {
        val bytes = ThermalReceiptFormatter.buildEscPosReceipt(
            entry = kreditEntry,
            profile = sampleProfile,
            relatedCredit = kreditContract,
            options = ThermalFormatOptions(
                paperWidth = PrinterPaperWidth.MM_58,
                autoCutPaper = false,
                copies = 1
            )
        )
        // Starts with ESC @ (0x1B 0x40)
        assertTrue(bytes.size > 40)
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])

        val text = String(bytes, Charsets.US_ASCII)
        assertTrue(text.contains("TOKO BERKAH JAYA"))
        assertTrue(text.contains("KW-20260401-001"))
        assertTrue(text.contains("Pelanggan:"))
        assertTrue(text.contains("Budi Santoso"))
        assertTrue(text.contains("DETAIL TAGIHAN KREDIT"))
        assertTrue(text.contains("SISA SALDO:"))
        assertTrue(text.contains("8x lagi"))
        // Should NOT contain partial cut command GS V 66 0 when autoCutPaper = false
        assertFalse(containsSequence(bytes, byteArrayOf(0x1D, 0x56, 0x42, 0x00)))
    }

    @Test
    fun escPosReceipt_hutangMode_usesDebiturAndHutangLabels_andSupportsAutoCutAndCopies() {
        val bytes = ThermalReceiptFormatter.buildEscPosReceipt(
            entry = hutangEntry,
            profile = sampleProfile,
            relatedCredit = hutangContract,
            options = ThermalFormatOptions(
                paperWidth = PrinterPaperWidth.MM_80,
                autoCutPaper = true,
                copies = 2
            )
        )
        val text = String(bytes, Charsets.US_ASCII)
        assertTrue(text.contains("KWITANSI HUTANG PIUTANG"))
        assertTrue(text.contains("Debitur:"))
        assertTrue(text.contains("Siti Aminah"))
        assertTrue(text.contains("DETAIL TAGIHAN HUTANG"))
        assertTrue(text.contains("SISA HUTANG:"))
        assertTrue(text.contains("[SALINAN PELANGGAN 1/2]"))
        assertTrue(text.contains("[ARSIP USAHA 2/2]"))
        // Partial cut command GS V 66 0 must be appended when autoCutPaper = true
        assertTrue(containsSequence(bytes, byteArrayOf(0x1D, 0x56, 0x42, 0x00)))
    }

    @Test
    fun escPosReceipt_respectsReceiptDisplayPreferences() {
        val minimalPrefs = ReceiptDisplayPreferences(
            showStoreContact = false,
            showReceiptNumber = false,
            showCustomerName = false,
            showOfficerName = false,
            showBillingDetail = false,
            showRemainingBalance = false,
            showDueDate = false,
            showNotes = false,
            showFooterNote = false,
            dividerStyle = ReceiptDividerStyle.SOLID
        )
        val bytes = ThermalReceiptFormatter.buildEscPosReceipt(
            entry = kreditEntry,
            profile = sampleProfile,
            relatedCredit = kreditContract,
            options = ThermalFormatOptions(receiptPrefs = minimalPrefs)
        )
        val text = String(bytes, Charsets.US_ASCII)
        assertFalse(text.contains("081234567890"))
        assertFalse(text.contains("KW-20260401-001"))
        assertFalse(text.contains("Andi Kolektor"))
        assertFalse(text.contains("DETAIL TAGIHAN KREDIT"))
        assertFalse(text.contains("SISA SALDO:"))
        assertFalse(text.contains("Terima Kasih"))
        assertTrue(text.contains("____"))
    }

    @Test
    fun plainTextReceipt_andTestPage_formatCleanly() {
        val plain = ThermalReceiptFormatter.buildPlainTextReceipt(
            entry = hutangEntry,
            profile = sampleProfile,
            relatedCredit = hutangContract
        )
        assertTrue(plain.contains("DETAIL TAGIHAN HUTANG PIUTANG"))
        assertTrue(plain.contains("SISA HUTANG"))

        val testBytes = ThermalReceiptFormatter.buildEscPosTestPage(
            profile = sampleProfile,
            options = ThermalFormatOptions(
                paperWidth = PrinterPaperWidth.MM_80,
                autoCutPaper = true,
                copies = 2
            ),
            timestampMillis = 1_775_000_000_000L
        )
        val testText = String(testBytes, Charsets.US_ASCII)
        assertTrue(testText.contains("TES PRINTER THERMAL BLUETOOTH"))
        assertTrue(testText.contains("80mm (48 kol)"))
        assertTrue(testText.contains("Auto-Cut Aktif"))
        assertTrue(containsSequence(testBytes, byteArrayOf(0x1D, 0x56, 0x42, 0x00)))
    }

    @Test
    fun columnWrappingAndSanitization_fitWithinMaxCols() {
        val wrapped = ThermalReceiptFormatter.wrapLines(
            "Barang: Kulkas 2 Pintu Sharp Inverter Hemat Listrik Warna Hitam",
            maxCols = 32
        )
        assertTrue(wrapped.size >= 2)
        assertTrue(wrapped.all { it.length <= 32 })

        val twoCol = ThermalReceiptFormatter.formatTwoColumn("No. Struk:", "KW-20260401-001", 32)
        assertEquals(1, twoCol.size)
        assertEquals(32, twoCol.first().length)
    }

    @Test
    fun thermalPrinterDetection_andDeviceSorting_prioritizesPrintersAndBonded() {
        assertTrue(BluetoothThermalPrinterService.isLikelyThermalPrinter("RPP02N", null))
        assertTrue(BluetoothThermalPrinterService.isLikelyThermalPrinter("XPrinter XP-58IIH", null))
        assertTrue(
            BluetoothThermalPrinterService.isLikelyThermalPrinter(
                "UnknownBT",
                BluetoothClass.Device.Major.IMAGING
            )
        )
        assertFalse(BluetoothThermalPrinterService.isLikelyThermalPrinter("Galaxy Buds Pro", null))

        val list = listOf(
            DiscoveredBluetoothDevice("Speaker BT", "AA:BB:CC:00:00:01", isBonded = true, isLikelyPrinter = false, rssi = -50),
            DiscoveredBluetoothDevice("MPT-II Thermal", "AA:BB:CC:00:00:02", isBonded = false, isLikelyPrinter = true, rssi = -65),
            DiscoveredBluetoothDevice("RPP02N", "AA:BB:CC:00:00:03", isBonded = true, isLikelyPrinter = true, rssi = null),
            DiscoveredBluetoothDevice("Headset", "AA:BB:CC:00:00:04", isBonded = false, isLikelyPrinter = false, rssi = -40)
        )
        val sorted = BluetoothThermalPrinterService.sortDevices(list)
        assertEquals("RPP02N", sorted[0].name)
        assertEquals("MPT-II Thermal", sorted[1].name)
        assertEquals("Speaker BT", sorted[2].name)
        assertEquals("Headset", sorted[3].name)
    }

    @Test
    fun printerManager_formatsCreditAndDebtReceiptStrings_andConvertsToEscPosBytes() {
        val kreditStr = com.bukukredit.bukukredit.service.PrinterManager.formatTransactionReceiptString(
            entry = kreditEntry,
            profile = sampleProfile,
            relatedCredit = kreditContract,
            paperWidth = PrinterPaperWidth.MM_58
        )
        assertTrue(kreditStr.contains("KWITANSI KREDIT"))
        assertTrue(kreditStr.contains("DETAIL TAGIHAN KREDIT"))
        assertTrue(kreditStr.contains("Pelanggan:"))
        assertTrue(kreditStr.contains("SISA SALDO:"))
        assertTrue(kreditStr.lines().all { it.length <= 32 })

        val debtStr = com.bukukredit.bukukredit.service.PrinterManager.formatTransactionReceiptString(
            entry = hutangEntry,
            profile = sampleProfile,
            relatedCredit = hutangContract,
            paperWidth = PrinterPaperWidth.MM_80
        )
        assertTrue(debtStr.contains("KWITANSI HUTANG PIUTANG"))
        assertTrue(debtStr.contains("DETAIL TAGIHAN HUTANG"))
        assertTrue(debtStr.contains("Debitur:"))
        assertTrue(debtStr.contains("SISA HUTANG:"))
        assertTrue(debtStr.lines().all { it.length <= 48 })

        val escBytes = com.bukukredit.bukukredit.service.PrinterManager.formatReceiptStringToEscPosBytes(
            receiptText = debtStr,
            autoCutPaper = true,
            feedLines = 4
        )
        assertEquals(0x1B.toByte(), escBytes[0])
        assertEquals(0x40.toByte(), escBytes[1])
        assertTrue(String(escBytes, Charsets.US_ASCII).contains("KWITANSI HUTANG PIUTANG"))
        assertTrue(containsSequence(escBytes, byteArrayOf(0x1D, 0x56, 0x42, 0x00)))
    }

    private fun containsSequence(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }
}
