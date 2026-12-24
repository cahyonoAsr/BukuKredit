package com.bukukredit.bukukredit

import com.bukukredit.bukukredit.data.model.BadDebtRegistryEngine
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.SharedBadDebtCustomer
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive JUnit4 QA suite for Global Shared Pelanggan Macet (v2.39.0):
 * - Positive, negative, and edge cases for Master-only deletion guard
 * - Strong identity matching (NIK / phone normalization, zero false positives on same name)
 * - Exact 90-day boundary auto-overdue detection and deduplication against global records
 */
class SharedBadDebtRegistryUnitTest {

    @Test
    fun deletePermission_strictlyAllowsOnlyMasterOwnerAsSuperUser() {
        // Positive: Master Owner acting as SUPER_USER (including uppercase/whitespace email normalization)
        assertTrue(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = StaffAuthConstants.SUPER_USER_ID,
                actorRole = WorkspaceRole.SUPER_USER
            )
        )
        assertTrue(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = "  SAPUTRAGADEL@GMAIL.COM ",
                actorRole = WorkspaceRole.SUPER_USER
            )
        )

        // Negative: Other Super Users, Users, and Kolektors MUST NEVER be allowed to delete
        assertFalse(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = "cabang.lain@gmail.com",
                actorRole = WorkspaceRole.SUPER_USER
            )
        )
        assertFalse(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = "kasir.toko@gmail.com",
                actorRole = WorkspaceRole.USER
            )
        )
        assertFalse(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = "kolektor.lapangan@gmail.com",
                actorRole = WorkspaceRole.COLEKTOR
            )
        )

        // Edge: Even Master email operating under downgraded USER or COLEKTOR role cannot delete; null/blank denied
        assertFalse(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = StaffAuthConstants.SUPER_USER_ID,
                actorRole = WorkspaceRole.USER
            )
        )
        assertFalse(
            BadDebtRegistryEngine.canDeleteRecord(
                actorGoogleEmail = StaffAuthConstants.SUPER_USER_ID,
                actorRole = WorkspaceRole.COLEKTOR
            )
        )
        assertFalse(BadDebtRegistryEngine.canDeleteRecord(null, WorkspaceRole.SUPER_USER))
        assertFalse(BadDebtRegistryEngine.canDeleteRecord("   ", WorkspaceRole.SUPER_USER))
    }

    @Test
    fun findMatch_normalizesNikAndPhone_andAvoidsFalseMatchesOnDuplicateNames() {
        val globalRecords = listOf(
            SharedBadDebtCustomer(
                id = "bd_1",
                customerName = "Budi Santoso",
                ktpNumber = "3201123456780001",
                ktpNormalized = "3201123456780001",
                phone = "0812-3456-7890",
                phoneNormalized = "081234567890",
                reportedByStoreName = "Toko Berkah"
            ),
            SharedBadDebtCustomer(
                id = "bd_2",
                customerName = "Rina Tanpa Identitas",
                ktpNumber = "",
                ktpNormalized = "",
                phone = "",
                phoneNormalized = ""
            )
        )

        // Positive: matches NIK regardless of dashes/spaces
        val byNik = BadDebtRegistryEngine.findMatch(
            records = globalRecords,
            customerName = "Nama Berbeda",
            ktpNumber = "3201-1234 5678-0001",
            phone = "089999999999"
        )
        assertNotNull(byNik)
        assertEquals("bd_1", byNik!!.id)

        // Positive: matches Indonesian phone across +62 / 62 / 08 formatting
        val byPhone = BadDebtRegistryEngine.findMatch(
            records = globalRecords,
            customerName = "Budi S.",
            ktpNumber = "",
            phone = "+62 812 3456 7890"
        )
        assertNotNull(byPhone)
        assertEquals("bd_1", byPhone!!.id)

        // Negative: same customer name with DIFFERENT NIK and phone MUST NOT false-match!
        val differentPersonSameName = BadDebtRegistryEngine.findMatch(
            records = globalRecords,
            customerName = "Budi Santoso",
            ktpNumber = "3201999988887777",
            phone = "085711112222"
        )
        assertNull(differentPersonSameName)

        // Edge: name-only fallback only triggers when BOTH query and stored record have neither NIK nor phone
        val byNameFallback = BadDebtRegistryEngine.findMatch(
            records = globalRecords,
            customerName = "  rina   tanpa identitas ",
            ktpNumber = "",
            phone = ""
        )
        assertNotNull(byNameFallback)
        assertEquals("bd_2", byNameFallback!!.id)

        assertNull(BadDebtRegistryEngine.findMatch(emptyList(), "Budi Santoso", "3201123456780001", "081234567890"))
    }

    @Test
    fun autoOverdue90DayDetection_respectsBoundary_excludesPaidOff_andSkipsAlreadyGlobal() {
        val dayMs = StaffAuthConstants.MILLIS_PER_DAY
        val now = 1_765_000_000_000L

        val cust90 = Customer(id = "c_90", name = "Andi 90 Hari", ktpNumber = "3201000000000090", phone = "081200000090")
        val cust91 = Customer(id = "c_91", name = "Dedi 91 Hari", ktpNumber = "3201000000000091", phone = "081200000091")
        val custPaid = Customer(id = "c_paid", name = "Sari Lunas", ktpNumber = "3201000000000095", phone = "081200000095")
        val custGlobal = Customer(id = "c_glob", name = "Eko Sudah Global", ktpNumber = "3201000000000099", phone = "081200000099")

        val creditExactly90 = CreditContract(
            id = "cr_90",
            customerId = cust90.id,
            customerName = cust90.name,
            customerKtpNumber = cust90.ktpNumber,
            customerPhone = cust90.phone,
            productName = "Kulkas 2 Pintu",
            status = CreditStatus.ACTIVE.name,
            remainingBalance = 1_200_000L,
            nextDueDateMillis = now - 90L * dayMs
        )
        val credit91 = CreditContract(
            id = "cr_91",
            customerId = cust91.id,
            customerName = cust91.name,
            customerKtpNumber = cust91.ktpNumber,
            customerPhone = cust91.phone,
            productName = "TV LED 43 Inch",
            status = CreditStatus.ACTIVE.name,
            contractType = ContractType.KREDIT.name,
            remainingBalance = 2_500_000L,
            nextDueDateMillis = now - 91L * dayMs
        )
        val credit91DuplicateContract = credit91.copy(id = "cr_91_b", nextDueDateMillis = now - 95L * dayMs)
        val creditPaidOff95 = CreditContract(
            id = "cr_paid",
            customerId = custPaid.id,
            customerName = custPaid.name,
            status = CreditStatus.PAID_OFF.name,
            remainingBalance = 0L,
            nextDueDateMillis = now - 95L * dayMs
        )
        val creditAlreadyGlobal = CreditContract(
            id = "cr_glob",
            customerId = custGlobal.id,
            customerName = custGlobal.name,
            customerKtpNumber = custGlobal.ktpNumber,
            customerPhone = custGlobal.phone,
            productName = "Pinjaman Modal",
            status = CreditStatus.ACTIVE.name,
            contractType = ContractType.HUTANG.name,
            remainingBalance = 3_000_000L,
            nextDueDateMillis = now - 110L * dayMs
        )

        // Exact boundary checks
        assertFalse("Exactly 90 days overdue must NOT trigger auto-macet (>90 days)", BadDebtRegistryEngine.isAutoOverdueMacet(creditExactly90, now))
        assertTrue("91 days overdue MUST trigger auto-macet", BadDebtRegistryEngine.isAutoOverdueMacet(credit91, now))
        assertFalse("Paid-off contract must NEVER trigger auto-macet", BadDebtRegistryEngine.isAutoOverdueMacet(creditPaidOff95, now))

        val sharedGlobal = listOf(
            SharedBadDebtCustomer(
                id = "bd_existing",
                customerName = custGlobal.name,
                ktpNumber = custGlobal.ktpNumber,
                ktpNormalized = custGlobal.ktpNumber,
                phone = custGlobal.phone
            )
        )

        val candidates = BadDebtRegistryEngine.detectUnreportedAutoOverdueCandidates(
            credits = listOf(creditExactly90, credit91, credit91DuplicateContract, creditPaidOff95, creditAlreadyGlobal),
            customers = listOf(cust90, cust91, custPaid, custGlobal),
            sharedRecords = sharedGlobal,
            nowMillis = now
        )

        // Only cust91 should appear (deduplicated once, picking the most overdue contract = 95 days)
        assertEquals(1, candidates.size)
        assertEquals("c_91", candidates.first().customerId)
        assertEquals(95, candidates.first().overdueDays)
        assertEquals(2_500_000L, candidates.first().outstandingAmount)
    }
}
