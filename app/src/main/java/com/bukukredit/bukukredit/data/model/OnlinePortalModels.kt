package com.bukukredit.bukukredit.data.model

import androidx.annotation.Keep
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.CreditMarginBasis
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OnlineApplicationStatus(val labelId: String) {
    PENDING("Menunggu Verifikasi"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak"),
    CANCELLED("Dibatalkan");

    companion object {
        fun fromRaw(raw: String?): OnlineApplicationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class CustomerPortalStatus(val labelId: String) {
    ACTIVE("Aktif"),
    PENDING_REVIEW("Menunggu Verifikasi"),
    SUSPENDED("Ditangguhkan"),
    REMOVED("Dihapus dari Data Pelanggan");

    companion object {
        fun fromRaw(raw: String?): CustomerPortalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

/**
 * Public store catalog listing published by a Super User so customers can discover or join
 * the store by store code and submit online credit / cash loan applications.
 * Contains NO customer PII.
 */
@Keep
@IgnoreExtraProperties
data class OnlineStoreDirectoryEntry(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val storeCode: String = "",
    val storeName: String = "",
    val storePhone: String = "",
    val storeAddress: String = "",
    val storeDescription: String = "",
    val storeLogoBase64: String = "",
    val acceptingOnlineApplications: Boolean = true,
    val allowCreditOnline: Boolean = true,
    val allowLoanOnline: Boolean = true,
    val defaultCustomerLimitRupiah: Long = 3_000_000L,
    val maxTenorInstallments: Long = 24L,
    val loanAdminMarginPercent: Double = 15.0,
    val calcDailyPercentPerDay: Double? = null,
    val calcWeeklyPercentPer7Days: Double? = null,
    val calcMonthlyPercentPer30Days: Double? = null,
    val calcMarginBasis: String? = null,
    val calcRoundToThousand: Boolean? = null,
    val agreementNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasSyncedCalculatorRates(): Boolean =
        calcDailyPercentPerDay != null ||
            calcWeeklyPercentPer7Days != null ||
            calcMonthlyPercentPer30Days != null ||
            !calcMarginBasis.isNullOrBlank() ||
            calcRoundToThousand != null

    fun resolveCalculatorRates(
        fallback: CalculatorRatePreferences = CalculatorRatePreferences()
    ): CalculatorRatePreferences {
        if (!hasSyncedCalculatorRates()) return fallback
        return CalculatorRatePreferences(
            dailyPercentPerDay = (calcDailyPercentPerDay ?: fallback.dailyPercentPerDay).coerceIn(0.0, 500.0),
            weeklyPercentPer7Days = (calcWeeklyPercentPer7Days ?: fallback.weeklyPercentPer7Days).coerceIn(0.0, 500.0),
            monthlyPercentPer30Days = (calcMonthlyPercentPer30Days ?: fallback.monthlyPercentPer30Days).coerceIn(0.0, 500.0),
            selectedFrequency = fallback.selectedFrequency,
            marginBasis = runCatching {
                CreditMarginBasis.valueOf(calcMarginBasis.orEmpty())
            }.getOrDefault(fallback.marginBasis),
            roundToThousand = calcRoundToThousand ?: fallback.roundToThousand
        )
    }
}

/**
 * Customer online portal account keyed by Firebase Auth UID (Google Sign-In).
 * Stores KYC & store link; creditLimitRupiah and portalStatus are governed by the store workspace.
 */
@Keep
@IgnoreExtraProperties
data class CustomerPortalAccount(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val workspaceId: String = "",
    val storeCode: String = "",
    val storeName: String = "",
    val linkedCustomerId: String = "",
    val name: String = "",
    val ktpNumber: String = "",
    val phone: String = "",
    val address: String = "",
    val regionCode: String = "",
    val notes: String = "",
    val facePhotoBase64: String = "",
    val ktpPhotoBase64: String = "",
    val signatureBase64: String = "",
    val creditLimitRupiah: Long = 0L,
    val portalStatus: String = CustomerPortalStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun portalStatusEnum(): CustomerPortalStatus = CustomerPortalStatus.fromRaw(portalStatus)
    fun hasCompleteKyc(): Boolean =
        ktpNumber.filter(Char::isDigit).length >= 8 &&
            facePhotoBase64.isNotBlank() &&
            ktpPhotoBase64.isNotBlank() &&
            signatureBase64.isNotBlank()

    fun kycCompletedSteps(): Int {
        var count = 0
        if (name.isNotBlank() && phone.isNotBlank() && address.isNotBlank()) count++
        if (ktpNumber.filter(Char::isDigit).length >= 8) count++
        if (facePhotoBase64.isNotBlank()) count++
        if (ktpPhotoBase64.isNotBlank()) count++
        if (signatureBase64.isNotBlank()) count++
        return count
    }
}

/**
 * Online credit (barang) or cash loan (hutang piutang) application submitted by a customer
 * under /users/{workspaceId}/onlineApplications/{applicationId}.
 */
@Keep
@IgnoreExtraProperties
data class OnlineCreditApplication(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val applicantUid: String = "",
    val applicantEmail: String = "",
    val linkedCustomerId: String = "",
    val applicantName: String = "",
    val applicantKtpNumber: String = "",
    val applicantPhone: String = "",
    val applicantAddress: String = "",
    val applicantFacePhotoBase64: String = "",
    val applicantKtpPhotoBase64: String = "",
    val applicantSignatureBase64: String = "",
    val contractType: String = ContractType.KREDIT.name,
    val productId: String = "",
    val productName: String = "",
    val requestedPrice: Long = 0L,
    val downPayment: Long = 0L,
    val principalFinanced: Long = 0L,
    val frequency: String = InstallmentFrequency.MONTHLY.name,
    val totalInstallments: Long = 6L,
    val estimatedInstallmentAmount: Long = 0L,
    val purposeNote: String = "",
    val agreementAccepted: Boolean = true,
    val status: String = OnlineApplicationStatus.PENDING.name,
    val reviewNote: String = "",
    val reviewedByName: String = "",
    val reviewedAtMillis: Long = 0L,
    val approvedCreditId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): OnlineApplicationStatus = OnlineApplicationStatus.fromRaw(status)
    fun contractTypeEnum(): ContractType = ContractType.fromRaw(contractType)
    fun frequencyEnum(): InstallmentFrequency = InstallmentFrequency.fromRaw(frequency)
    fun isHutang(): Boolean = contractTypeEnum() == ContractType.HUTANG
}

enum class ProfileChangeRequestStatus(val labelId: String) {
    PENDING("Menunggu Persetujuan"),
    APPROVED("Disetujui"),
    REJECTED("Tidak Disetujui"),
    CANCELLED("Dibatalkan");

    companion object {
        fun fromRaw(raw: String?): ProfileChangeRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

/**
 * Immutable biodata & KYC change request submitted by a portal customer under
 * /users/{workspaceId}/profileChangeRequests/{requestId}.
 * Direct editing of submitted values is strictly forbidden; store operators can only approve
 * (applying exact requested biodata to portal account & KREDIT/HUTANG_PIUTANG customer records)
 * or reject.
 */
@Keep
@IgnoreExtraProperties
data class CustomerProfileChangeRequest(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val customerUid: String = "",
    val customerEmail: String = "",
    val oldName: String = "",
    val oldKtpNumber: String = "",
    val oldPhone: String = "",
    val oldAddress: String = "",
    val oldRegionCode: String = "",
    val oldNotes: String = "",
    val oldFacePhotoChanged: Boolean = false,
    val oldKtpPhotoChanged: Boolean = false,
    val oldSignatureChanged: Boolean = false,
    val newName: String = "",
    val newKtpNumber: String = "",
    val newPhone: String = "",
    val newAddress: String = "",
    val newRegionCode: String = "",
    val newNotes: String = "",
    val newFacePhotoBase64: String = "",
    val newKtpPhotoBase64: String = "",
    val newSignatureBase64: String = "",
    val changeSummary: String = "",
    val status: String = ProfileChangeRequestStatus.PENDING.name,
    val reviewNote: String = "",
    val reviewedByName: String = "",
    val reviewedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): ProfileChangeRequestStatus = ProfileChangeRequestStatus.fromRaw(status)
}

/**
 * Computed limit & billing summary displayed in the Customer Online Portal.
 */
data class CustomerLimitSummary(
    val totalLimitRupiah: Long = 0L,
    val usedLimitRupiah: Long = 0L,
    val pendingRequestedRupiah: Long = 0L,
    val availableLimitRupiah: Long = 0L,
    val activeContractsCount: Int = 0,
    val paidOffContractsCount: Int = 0,
    val totalRemainingBillsRupiah: Long = 0L,
    val totalPaidRupiah: Long = 0L,
    val nearestDueDateMillis: Long = 0L,
    val overdueCount: Int = 0,
    val pendingApplicationsCount: Int = 0
) {
    val utilizationFraction: Float
        get() = if (totalLimitRupiah <= 0L) 0f
        else (usedLimitRupiah.toFloat() / totalLimitRupiah.toFloat()).coerceIn(0f, 1f)
}

object OnlineStoreCodeUtils {
    fun generateDefaultCode(storeName: String, workspaceId: String): String {
        val letters = storeName.uppercase().filter { it in 'A'..'Z' }.take(4).ifEmpty { "TOKO" }
        val suffix = workspaceId.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(4).ifEmpty { "0001" }
        return "BK-$letters$suffix"
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(" ", "").filter { it in 'A'..'Z' || it in '0'..'9' || it == '-' }.take(24)
}
