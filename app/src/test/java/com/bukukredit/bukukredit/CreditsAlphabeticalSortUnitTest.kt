package com.bukukredit.bukukredit

import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.ui.screens.CreditFilter
import com.bukukredit.bukukredit.ui.screens.filterCreditsByCategory
import com.bukukredit.bukukredit.ui.screens.isCreditPaidOff
import com.bukukredit.bukukredit.ui.screens.naturalAlphaCompare
import com.bukukredit.bukukredit.ui.screens.sortCreditsAlphabetically
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying natural alphabetical sorting (A-Z), deterministic tie-breaking,
 * and strict separation between Belum Lunas and Lunas filters for `CreditsScreen`.
 */
class CreditsAlphabeticalSortUnitTest {

    @Test
    fun naturalAlphaCompare_ordersLettersCaseInsensitively_andNumbersNumerically() {
        assertTrue(naturalAlphaCompare("Andi", "budi") < 0)
        assertTrue(naturalAlphaCompare("tes", "tes 2") < 0)
        assertTrue(naturalAlphaCompare("tes 2", "tes 10") < 0)
        assertTrue(naturalAlphaCompare("tes 02", "tes 2") == 0)
        assertTrue(naturalAlphaCompare("  Budi ", "budi") == 0)
        assertTrue(naturalAlphaCompare("Zainal", "Agus") > 0)
    }

    @Test
    fun sortCreditsAlphabetically_sortsByCustomerName_thenProductName_thenDueDate_thenId() {
        val list = listOf(
            CreditContract(id = "5", customerName = "tes 10", productName = "TV 32 inch", nextDueDateMillis = 100L),
            CreditContract(id = "4", customerName = "Zaki", productName = "Kulkas", nextDueDateMillis = 200L),
            CreditContract(id = "3", customerName = "budi", productName = "Mesin Cuci", nextDueDateMillis = 300L),
            CreditContract(id = "2", customerName = "Andi", productName = "TV", nextDueDateMillis = 500L),
            CreditContract(id = "1", customerName = "Andi", productName = "AC", nextDueDateMillis = 900L),
            CreditContract(id = "6", customerName = "tes 2", productName = "TV 32 inch", nextDueDateMillis = 150L),
            CreditContract(id = "7", customerName = "tes", productName = "TV 32 inch", nextDueDateMillis = 120L)
        )

        val sorted = sortCreditsAlphabetically(list)
        assertEquals(
            listOf("Andi|AC", "Andi|TV", "budi|Mesin Cuci", "tes|TV 32 inch", "tes 2|TV 32 inch", "tes 10|TV 32 inch", "Zaki|Kulkas"),
            sorted.map { "${it.customerName}|${it.productName}" }
        )
    }

    @Test
    fun sortCreditsAlphabetically_handlesEmptyAndSingleElementLists() {
        assertEquals(emptyList<CreditContract>(), sortCreditsAlphabetically(emptyList()))
        val single = listOf(CreditContract(id = "only", customerName = "Siti"))
        assertEquals(single, sortCreditsAlphabetically(single))
    }

    private fun sampleMixedCredits(nowMillis: Long): List<CreditContract> = listOf(
        CreditContract(
            id = "u_daily",
            customerName = "Cahtono",
            productName = "Emas",
            frequency = InstallmentFrequency.DAILY.name,
            remainingBalance = 182_000L,
            nextDueDateMillis = nowMillis - 86_400_000L,
            status = CreditStatus.ACTIVE.name
        ),
        CreditContract(
            id = "u_weekly",
            customerName = "cah",
            productName = "Elektronik Cahyono",
            frequency = InstallmentFrequency.WEEKLY.name,
            remainingBalance = 2_432_500L,
            nextDueDateMillis = nowMillis + 86_400_000L,
            status = CreditStatus.ACTIVE.name
        ),
        CreditContract(
            id = "u_monthly",
            customerName = "Budi",
            productName = "Kulkas",
            frequency = InstallmentFrequency.MONTHLY.name,
            remainingBalance = 900_000L,
            nextDueDateMillis = nowMillis + 20L * 86_400_000L,
            status = CreditStatus.ACTIVE.name
        ),
        CreditContract(
            id = "p_status",
            customerName = "Cahtono",
            productName = "Emas",
            frequency = InstallmentFrequency.DAILY.name,
            remainingBalance = 0L,
            nextDueDateMillis = 0L,
            status = CreditStatus.PAID_OFF.name
        ),
        CreditContract(
            id = "p_legacy_zero_balance",
            customerName = "Cahtono",
            productName = "Emas",
            frequency = InstallmentFrequency.WEEKLY.name,
            remainingBalance = 0L,
            nextDueDateMillis = nowMillis - 86_400_000L,
            status = CreditStatus.ACTIVE.name
        ),
        CreditContract(
            id = "p_status_nonzero",
            customerName = "Andi",
            productName = "TV",
            frequency = InstallmentFrequency.MONTHLY.name,
            remainingBalance = 50_000L,
            nextDueDateMillis = 0L,
            status = CreditStatus.PAID_OFF.name
        )
    )

    @Test
    fun isCreditPaidOff_matchesStatusOrNonPositiveBalance() {
        val now = 1_700_000_000_000L
        val mixed = sampleMixedCredits(now).associateBy { it.id }
        assertFalse(isCreditPaidOff(mixed.getValue("u_daily")))
        assertFalse(isCreditPaidOff(mixed.getValue("u_weekly")))
        assertFalse(isCreditPaidOff(mixed.getValue("u_monthly")))
        assertTrue(isCreditPaidOff(mixed.getValue("p_status")))
        assertTrue(isCreditPaidOff(mixed.getValue("p_legacy_zero_balance")))
        assertTrue(isCreditPaidOff(mixed.getValue("p_status_nonzero")))
    }

    @Test
    fun filterCreditsByCategory_strictlyPartitionsBelumLunasAndLunas() {
        val now = 1_700_000_000_000L
        val all = sampleMixedCredits(now)

        val belumLunas = filterCreditsByCategory(all, CreditFilter.ALL, nowMillis = now)
        val lunas = filterCreditsByCategory(all, CreditFilter.PAID_OFF, nowMillis = now)

        assertEquals(listOf("Budi", "cah", "Cahtono"), belumLunas.map { it.customerName })
        assertEquals(setOf("u_daily", "u_weekly", "u_monthly"), belumLunas.map { it.id }.toSet())
        assertEquals(setOf("p_status", "p_legacy_zero_balance", "p_status_nonzero"), lunas.map { it.id }.toSet())
        assertTrue(belumLunas.map { it.id }.intersect(lunas.map { it.id }.toSet()).isEmpty())
        assertEquals(all.size, belumLunas.size + lunas.size)
    }

    @Test
    fun filterCreditsByCategory_frequencyAndDueAndSearchExcludeOppositeCategory() {
        val now = 1_700_000_000_000L
        val all = sampleMixedCredits(now)

        assertEquals(listOf("u_daily"), filterCreditsByCategory(all, CreditFilter.DAILY, nowMillis = now).map { it.id })
        assertEquals(listOf("u_weekly"), filterCreditsByCategory(all, CreditFilter.WEEKLY, nowMillis = now).map { it.id })
        assertEquals(listOf("u_monthly"), filterCreditsByCategory(all, CreditFilter.MONTHLY, nowMillis = now).map { it.id })
        assertEquals(setOf("u_daily", "u_weekly"), filterCreditsByCategory(all, CreditFilter.DUE, nowMillis = now).map { it.id }.toSet())

        // Searching "Cahtono" returns only unpaid Cahtono in Belum Lunas and only paid-off Cahtono in Lunas
        val searchUnpaid = filterCreditsByCategory(all, CreditFilter.ALL, query = "cahtono", nowMillis = now)
        val searchPaid = filterCreditsByCategory(all, CreditFilter.PAID_OFF, query = "cahtono", nowMillis = now)
        assertEquals(listOf("u_daily"), searchUnpaid.map { it.id })
        assertEquals(setOf("p_status", "p_legacy_zero_balance"), searchPaid.map { it.id }.toSet())
    }
}
