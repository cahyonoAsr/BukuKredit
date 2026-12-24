package com.bukukredit.bukukredit

import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.ui.screens.naturalAlphaCompare
import com.bukukredit.bukukredit.ui.screens.sortCreditsAlphabetically
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying natural alphabetical sorting (A-Z) and deterministic tie-breaking
 * for the Credits tab (`CreditsScreen`).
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
}
