package com.bukukredit.bukukredit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.service.BluetoothPrinterManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BluetoothPrinterReceiptTest {

    @Test
    fun `esc pos and plain text receipts include billing details due date and remaining balance`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = BluetoothPrinterManager(context)

        val profile = UserProfile(
            userId = "u1",
            storeName = "Berkah Kredit Nusantara",
            storePhone = "081234567890",
            storeAddress = "Jl. Sudirman No. 45, Bandung"
        )
        val credit = CreditContract(
            id = "c1",
            customerId = "cust1",
            customerName = "Siti Aminah",
            customerPhone = "089999999",
            productId = "p1",
            productName = "Mesin Cuci Sharp 8Kg",
            totalPrice = 2_400_000L,
            downPayment = 400_000L,
            principalFinanced = 2_000_000L,
            frequency = "MONTHLY",
            totalInstallments = 10L,
            installmentAmount = 200_000L,
            paidInstallments = 2L,
            paidInstallmentsAmount = 400_000L,
            remainingBalance = 1_600_000L,
            nextDueDateMillis = 1_765_000_000_000L
        )
        val entry = CashflowEntry(
            id = "pay2",
            receiptNumber = "KW-20261120-01",
            entryType = "INSTALLMENT",
            direction = "IN",
            creditId = "c1",
            customerId = "cust1",
            customerName = "Siti Aminah",
            productName = "Mesin Cuci Sharp 8Kg",
            installmentNumber = 2L,
            totalInstallments = 10L,
            amount = 200_000L,
            remainingAfterPayment = 1_600_000L,
            paymentMethod = "TUNAI",
            paidAtMillis = 1_762_000_000_000L,
            nextDueDateMillis = 1_765_000_000_000L,
            recordedByName = "Andi Colektor"
        )

        val plain = manager.buildPlainTextReceipt(
            entry = entry,
            profile = profile,
            relatedCredit = credit,
            nextDueDateMillis = entry.nextDueDateMillis
        )
        assertTrue(plain.contains("DETAIL TAGIHAN KREDIT"))
        assertTrue(plain.contains("Total Kredit"))
        assertTrue(plain.contains("Uang Muka/DP"))
        assertTrue(plain.contains("Pokok Kredit"))
        assertTrue(plain.contains("Total Masuk"))
        assertTrue(plain.contains("SISA SALDO"))
        assertTrue(plain.contains("SISA CICILAN"))
        assertTrue(plain.contains("Tagihan Berikutnya"))
        assertTrue(plain.contains("Harus Lunas"))

        val escPos58 = manager.buildEscPosReceipt(
            entry = entry,
            profile = profile,
            relatedCredit = credit,
            nextDueDateMillis = entry.nextDueDateMillis,
            maxCols = 32
        )
        val text58 = escPos58.toString(Charsets.US_ASCII)
        assertTrue(text58.contains("DETAIL TAGIHAN"))
        assertTrue(text58.contains("DIBAYAR SKRG:"))
        assertTrue(text58.contains("SISA SALDO:"))
        assertTrue(text58.contains("SISA TENOR:"))
        assertTrue(text58.contains("Tagihan Berikutnya:"))
        assertTrue(text58.contains("Harus Lunas"))

        val escPos80 = manager.buildEscPosReceipt(
            entry = entry,
            profile = profile,
            relatedCredit = credit,
            nextDueDateMillis = entry.nextDueDateMillis,
            maxCols = 48
        )
        val text80 = escPos80.toString(Charsets.US_ASCII)
        assertTrue(text80.contains("================================================"))
        assertTrue(text80.contains("SISA SALDO:"))
    }
}
