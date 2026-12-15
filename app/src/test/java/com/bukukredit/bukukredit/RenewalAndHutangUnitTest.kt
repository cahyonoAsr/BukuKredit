package com.bukukredit.bukukredit

import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.CreditMarginBasis
import com.bukukredit.bukukredit.service.ThermalReceiptFormatter
import com.bukukredit.bukukredit.ui.screens.calculateCreditQuote
import com.bukukredit.bukukredit.ui.screens.calculateCreditQuoteFromPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RenewalAndHutangUnitTest {

    @Test
    fun contractTypeDistinguishesKreditAndHutang() {
        assertEquals(ContractType.KREDIT, ContractType.fromRaw(""))
        assertEquals(ContractType.KREDIT, ContractType.fromRaw("KREDIT"))
        assertEquals(ContractType.HUTANG, ContractType.fromRaw("HUTANG"))
        assertEquals(ContractType.HUTANG, ContractType.fromRaw("hutang"))

        val kredit = CreditContract(id = "k1", productName = "Kulkas 2 Pintu")
        val hutang = CreditContract(
            id = "h1",
            productId = ContractType.HUTANG_SYNTHETIC_PRODUCT_ID,
            productName = "Pinjaman Tunai Modal",
            contractType = ContractType.HUTANG.name
        )

        assertFalse(kredit.isHutang())
        assertTrue(hutang.isHutang())
        assertEquals(ContractType.KREDIT, kredit.contractTypeEnum())
        assertEquals(ContractType.HUTANG, hutang.contractTypeEnum())
    }

    @Test
    fun appOperatingModeAndLegacyInferenceWorkCorrectly() {
        assertEquals(AppOperatingMode.KREDIT, AppOperatingMode.fromRaw(""))
        assertEquals(AppOperatingMode.KREDIT, AppOperatingMode.fromRaw("KREDIT"))
        assertEquals(AppOperatingMode.HUTANG_PIUTANG, AppOperatingMode.fromRaw("HUTANG_PIUTANG"))
        assertEquals(AppOperatingMode.HUTANG_PIUTANG, AppOperatingMode.fromRaw("hutang_piutang"))

        // Legacy HUTANG contract with blank appMode automatically routes to HUTANG_PIUTANG mode
        val legacyHutang = CreditContract(
            id = "legacy_h",
            contractType = ContractType.HUTANG.name,
            appMode = ""
        )
        assertEquals(AppOperatingMode.HUTANG_PIUTANG, legacyHutang.appModeEnum())

        val legacyKredit = CreditContract(
            id = "legacy_k",
            contractType = ContractType.KREDIT.name,
            appMode = ""
        )
        assertEquals(AppOperatingMode.KREDIT, legacyKredit.appModeEnum())
    }

    @Test
    fun staffAllowedAppModeControlsSwitchingAndResolution() {
        assertEquals(StaffAllowedAppMode.KREDIT, StaffAllowedAppMode.fromRaw(""))
        assertEquals(StaffAllowedAppMode.HUTANG_PIUTANG, StaffAllowedAppMode.fromRaw("HUTANG_PIUTANG"))
        assertEquals(StaffAllowedAppMode.BOTH, StaffAllowedAppMode.fromRaw("BOTH"))

        // KREDIT-only staff cannot switch and always resolves to KREDIT
        assertFalse(StaffAllowedAppMode.KREDIT.canSwitchModes())
        assertEquals(AppOperatingMode.KREDIT, StaffAllowedAppMode.KREDIT.resolveMode(AppOperatingMode.HUTANG_PIUTANG))

        // HUTANG_PIUTANG-only staff cannot switch and always resolves to HUTANG_PIUTANG
        assertFalse(StaffAllowedAppMode.HUTANG_PIUTANG.canSwitchModes())
        assertEquals(AppOperatingMode.HUTANG_PIUTANG, StaffAllowedAppMode.HUTANG_PIUTANG.resolveMode(AppOperatingMode.KREDIT))

        // BOTH staff can switch freely
        assertTrue(StaffAllowedAppMode.BOTH.canSwitchModes())
        assertEquals(AppOperatingMode.KREDIT, StaffAllowedAppMode.BOTH.resolveMode(AppOperatingMode.KREDIT))
        assertEquals(AppOperatingMode.HUTANG_PIUTANG, StaffAllowedAppMode.BOTH.resolveMode(AppOperatingMode.HUTANG_PIUTANG))

        val staff = StaffAccount(id = "st1", username = "kolektor1", allowedAppMode = StaffAllowedAppMode.HUTANG_PIUTANG.name)
        assertEquals(StaffAllowedAppMode.HUTANG_PIUTANG, staff.allowedAppModeEnum())
    }

    @Test
    fun modeFilteringCompletelyIsolatesAllCoreCollections() {
        val customers = listOf(
            Customer(id = "c_k", name = "Pelanggan Kredit", appMode = AppOperatingMode.KREDIT.name),
            Customer(id = "c_h", name = "Debitur Hutang", appMode = AppOperatingMode.HUTANG_PIUTANG.name)
        )
        val products = listOf(
            ProductItem(id = "p_k", name = "TV LED", appMode = AppOperatingMode.KREDIT.name),
            ProductItem(id = "p_h", name = "Paket Pinjaman 1Jt", appMode = AppOperatingMode.HUTANG_PIUTANG.name)
        )
        val credits = listOf(
            CreditContract(id = "cr_k", customerName = "Pelanggan Kredit", contractType = ContractType.KREDIT.name, appMode = AppOperatingMode.KREDIT.name),
            CreditContract(id = "cr_h", customerName = "Debitur Hutang", contractType = ContractType.HUTANG.name, appMode = AppOperatingMode.HUTANG_PIUTANG.name)
        )
        val payments = listOf(
            CashflowEntry(id = "pay_k", receiptNumber = "BK-001", appMode = AppOperatingMode.KREDIT.name),
            CashflowEntry(id = "pay_h", receiptNumber = "HP-001", appMode = AppOperatingMode.HUTANG_PIUTANG.name)
        )

        assertEquals(listOf("c_k"), customers.filter { it.appModeEnum() == AppOperatingMode.KREDIT }.map { it.id })
        assertEquals(listOf("c_h"), customers.filter { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }.map { it.id })

        assertEquals(listOf("p_k"), products.filter { it.appModeEnum() == AppOperatingMode.KREDIT }.map { it.id })
        assertEquals(listOf("p_h"), products.filter { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }.map { it.id })

        assertEquals(listOf("cr_k"), credits.filter { it.appModeEnum() == AppOperatingMode.KREDIT }.map { it.id })
        assertEquals(listOf("cr_h"), credits.filter { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }.map { it.id })

        assertEquals(listOf("pay_k"), payments.filter { it.appModeEnum() == AppOperatingMode.KREDIT }.map { it.id })
        assertEquals(listOf("pay_h"), payments.filter { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }.map { it.id })
    }

    @Test
    fun superUserBillingConfigDetectsConfiguredPaymentInfo() {
        val empty = SuperUserBillingConfig()
        assertFalse(empty.hasPaymentDetails())

        val withBank = empty.copy(
            bankName = "BCA",
            accountNumber = "1234567890",
            accountHolderName = "Admin Utama"
        )
        assertTrue(withBank.hasPaymentDetails())

        val withOtherOnly = empty.copy(otherPaymentMethods = "DANA 081234567890")
        assertTrue(withOtherOnly.hasPaymentDetails())

        val withQrisOnly = empty.copy(qrisPhotoBase64 = "data_qris")
        assertTrue(withQrisOnly.hasPaymentDetails())
    }

    @Test
    fun superUserRenewalRequestStatusAndExpiryExtensionWorkCorrectly() {
        val req = SuperUserRenewalRequest(
            id = "ren_1",
            requesterUid = "uid_cabang",
            email = "cabang@gmail.com",
            displayName = "Cabang Bandung",
            requestedDays = 30,
            amountPaid = 75_000L,
            paymentMethod = "Transfer Bank",
            senderAccountName = "Asep",
            proofPhotoBase64 = "base64_proof",
            status = "PENDING"
        )
        assertEquals(SuperUserRequestStatus.PENDING, req.statusEnum())
        assertEquals(SuperUserRequestStatus.APPROVED, req.copy(status = "APPROVED").statusEnum())
        assertEquals(SuperUserRequestStatus.REJECTED, req.copy(status = "REJECTED").statusEnum())

        val now = 1_760_000_000_000L
        val expiredBefore = now - 5L * StaffAuthConstants.MILLIS_PER_DAY
        val renewedFromExpired = StaffAuthConstants.computeExtendedExpiryMillis(
            currentExpiresAtMillis = expiredBefore,
            addDays = req.requestedDays,
            nowMillis = now
        )
        assertEquals(now + 30L * StaffAuthConstants.MILLIS_PER_DAY, renewedFromExpired)

        val stillActive = now + 10L * StaffAuthConstants.MILLIS_PER_DAY
        val renewedFromActive = StaffAuthConstants.computeExtendedExpiryMillis(
            currentExpiresAtMillis = stillActive,
            addDays = req.requestedDays,
            nowMillis = now
        )
        assertEquals(stillActive + 30L * StaffAuthConstants.MILLIS_PER_DAY, renewedFromActive)
    }

    @Test
    fun dailyRentalPricing_computesLockedAmountAutomatically() {
        val cfg = SuperUserBillingConfig(dailyPriceRupiah = 2_500L)
        assertEquals(17_500L, cfg.computeRentalAmount(7))
        assertEquals(75_000L, cfg.computeRentalAmount(30))
        assertEquals(0L, cfg.computeRentalAmount(0))
        assertEquals(0L, SuperUserBillingConfig(dailyPriceRupiah = 0L).computeRentalAmount(30))
    }

    @Test
    fun finalDueDate_andReceiptNoteDisplay_replaceLegacyInstallmentNotes() {
        val firstDue = 1_760_000_000_000L
        val computedFinal = computeDefaultFinalDueDateMillis(firstDue, InstallmentFrequency.DAILY, 10L)
        assertEquals(firstDue + 9L * StaffAuthConstants.MILLIS_PER_DAY, computedFinal)

        val credit = CreditContract(
            id = "cr_final",
            customerName = "Rina",
            productName = "Blender",
            frequency = InstallmentFrequency.DAILY.name,
            totalInstallments = 10L,
            nextDueDateMillis = firstDue,
            finalDueDateMillis = computedFinal
        )
        assertEquals(computedFinal, credit.effectiveFinalDueDateMillis())

        // Legacy auto-note "Cicilan ke-2" must be suppressed and replaced with "Harus Lunas <date>"
        val legacyEntry = CashflowEntry(
            id = "p_1",
            creditId = "cr_final",
            entryType = "INSTALLMENT",
            notes = "Cicilan ke-2",
            finalDueDateMillis = computedFinal
        )
        val displayNote = ThermalReceiptFormatter.resolveReceiptNoteDisplay(legacyEntry, credit)
        assertEquals("Harus Lunas ${FormatUtils.formatDate(computedFinal)}", displayNote)
        assertFalse(displayNote.contains("Cicilan ke-2"))

        // Legacy Hutang auto-note "Angsuran hutang ke-3" is also suppressed
        val legacyHutangEntry = CashflowEntry(
            id = "p_2",
            creditId = "cr_final",
            entryType = "INSTALLMENT",
            notes = "Angsuran hutang ke-3",
            finalDueDateMillis = computedFinal
        )
        val displayHutangNote = ThermalReceiptFormatter.resolveReceiptNoteDisplay(legacyHutangEntry, credit)
        assertEquals("Harus Lunas ${FormatUtils.formatDate(computedFinal)}", displayHutangNote)
        assertFalse(displayHutangNote.contains("Angsuran hutang ke-3"))
    }

    @Test
    fun calculatorPerPeriodPercentages_computeDailyWeeklyMonthlyAccurately() {
        val prefs = CalculatorRatePreferences()
        assertEquals(0.5, prefs.rateFor(InstallmentFrequency.DAILY), 0.0001)
        assertEquals(6.5, prefs.rateFor(InstallmentFrequency.WEEKLY), 0.0001)
        assertEquals(16.0, prefs.rateFor(InstallmentFrequency.MONTHLY), 0.0001)

        // Harian: 0.5% per 1 hari * 30 hari = 15% total -> Rp 1.000.000 + 15% = Rp 1.150.000
        val dailyQuote = calculateCreditQuoteFromPreferences(
            cashPrice = 1_000_000L,
            downPayment = 0L,
            frequency = InstallmentFrequency.DAILY,
            tenor = 30,
            calculatorRates = prefs.copy(roundToThousand = false)
        )
        assertEquals(15.0, dailyQuote.marginPercent, 0.001)
        assertEquals(1_150_000L, dailyQuote.totalCreditPrice)

        // Mingguan: 6.5% per 7 hari * 4 minggu = 26% total -> Rp 1.000.000 + 26% = Rp 1.260.000
        val weeklyQuote = calculateCreditQuoteFromPreferences(
            cashPrice = 1_000_000L,
            downPayment = 0L,
            frequency = InstallmentFrequency.WEEKLY,
            tenor = 4,
            calculatorRates = prefs.copy(roundToThousand = false)
        )
        assertEquals(26.0, weeklyQuote.marginPercent, 0.001)
        assertEquals(1_260_000L, weeklyQuote.totalCreditPrice)

        // Bulanan: 16% per 30 hari * 3 bulan = 48% total -> Rp 1.000.000 + 48% = Rp 1.480.000
        val monthlyQuote = calculateCreditQuote(
            cashPrice = 1_000_000L,
            downPayment = 0L,
            ratePercentPerPeriod = 16.0,
            frequency = InstallmentFrequency.MONTHLY,
            tenor = 3,
            basis = CreditMarginBasis.FROM_CASH_PRICE,
            roundToThousand = false
        )
        assertEquals(48.0, monthlyQuote.marginPercent, 0.001)
        assertEquals(1_480_000L, monthlyQuote.totalCreditPrice)

        // Custom saved rate persists cleanly in preferences copy
        val updated = prefs.withRate(InstallmentFrequency.DAILY, 0.75)
        assertEquals(0.75, updated.rateFor(InstallmentFrequency.DAILY), 0.0001)
    }
}
