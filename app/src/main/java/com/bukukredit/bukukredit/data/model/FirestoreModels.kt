package com.bukukredit.bukukredit.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class InstallmentFrequency(val labelId: String, val unitLabel: String) {
    DAILY("Harian", "Hari"),
    WEEKLY("Mingguan", "Minggu"),
    MONTHLY("Bulanan", "Bulan");

    companion object {
        fun fromRaw(raw: String): InstallmentFrequency =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class CreditStatus(val labelId: String) {
    ACTIVE("Berjalan"),
    PAID_OFF("Lunas");

    companion object {
        fun fromRaw(raw: String): CreditStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ContractType(val labelId: String, val shortLabel: String) {
    KREDIT("Kredit Barang", "Kredit"),
    HUTANG("Hutang / Pinjaman", "Hutang");

    companion object {
        const val HUTANG_SYNTHETIC_PRODUCT_ID = "HUTANG_TUNAI"

        fun fromRaw(raw: String): ContractType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: KREDIT
    }
}

enum class AppOperatingMode(val labelId: String, val shortLabel: String, val subtitle: String) {
    KREDIT("Mode Kredit Barang", "Mode Kredit", "Penjualan kredit barang, stok, cicilan & kwitansi"),
    HUTANG_PIUTANG("Mode Hutang Piutang", "Hutang Piutang", "Pinjaman tunai & angsuran harian, mingguan, bulanan");

    fun isHutangPiutang(): Boolean = this == HUTANG_PIUTANG

    companion object {
        fun fromRaw(raw: String): AppOperatingMode =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: KREDIT
    }
}

enum class StaffAllowedAppMode(val labelId: String, val shortLabel: String) {
    KREDIT("Mode Kredit Saja", "Kredit"),
    HUTANG_PIUTANG("Mode Hutang Piutang Saja", "Hutang Piutang"),
    BOTH("Kedua Mode (Bisa Beralih)", "Kredit & Hutang");

    fun canSwitchModes(): Boolean = this == BOTH

    fun resolveMode(preferred: AppOperatingMode): AppOperatingMode = when (this) {
        KREDIT -> AppOperatingMode.KREDIT
        HUTANG_PIUTANG -> AppOperatingMode.HUTANG_PIUTANG
        BOTH -> preferred
    }

    companion object {
        fun fromRaw(raw: String): StaffAllowedAppMode =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: KREDIT
    }
}

enum class EntryType(val labelId: String) {
    INSTALLMENT("Cicilan Kredit"),
    DOWN_PAYMENT("Uang Muka (DP)"),
    OTHER_INCOME("Pemasukan Lain"),
    EXPENSE("Pengeluaran");

    companion object {
        fun fromRaw(raw: String): EntryType =
            entries.firstOrNull { it.name == raw } ?: INSTALLMENT
    }
}

enum class CashDirection(val labelId: String) {
    IN("Masuk"),
    OUT("Keluar");

    companion object {
        fun fromRaw(raw: String): CashDirection =
            entries.firstOrNull { it.name == raw } ?: IN
    }
}

enum class PaymentMethod(val labelId: String) {
    TUNAI("Tunai"),
    TRANSFER("Transfer"),
    QRIS("QRIS");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: TUNAI
    }
}

enum class WorkRegion(val code: String, val labelId: String, val shortLabel: String) {
    UNASSIGNED("", "Belum Diatur", "Umum"),
    WILAYAH_1("WILAYAH_1", "Wilayah 1", "W1"),
    WILAYAH_2("WILAYAH_2", "Wilayah 2", "W2"),
    WILAYAH_3("WILAYAH_3", "Wilayah 3", "W3"),
    WILAYAH_4("WILAYAH_4", "Wilayah 4", "W4");

    fun isAssigned(): Boolean = this != UNASSIGNED

    companion object {
        val assignableRegions: List<WorkRegion> = listOf(WILAYAH_1, WILAYAH_2, WILAYAH_3, WILAYAH_4)

        fun fromRaw(raw: String): WorkRegion {
            val clean = raw.trim()
            return entries.firstOrNull {
                it.code.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
            } ?: UNASSIGNED
        }
    }
}

enum class RemittanceStatus(val labelId: String) {
    PENDING("Menunggu Verifikasi"),
    VERIFIED("Diterima"),
    REJECTED("Ditolak");

    companion object {
        fun fromRaw(raw: String): RemittanceStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PENDING
    }
}

enum class DueUrgency(val labelId: String) {
    OVERDUE("Terlambat"),
    DUE_TODAY("Jatuh Tempo Hari Ini"),
    DUE_SOON("Segera Jatuh Tempo"),
    UPCOMING("Terjadwal"),
    PAID_OFF("Lunas")
}

enum class WorkspaceRole(val labelId: String, val shortDesc: String) {
    SUPER_USER("Super User", "Kontrol penuh: lihat semua data, atur akses user/kolektor, identitas toko & backup"),
    USER("User", "Operasional cabang/agen: data terpisah, tambah kolektor sendiri, kredit & batal cicilan"),
    COLEKTOR("Kolektor", "Penagih lapangan: lihat jatuh tempo milik User, catat cicilan & cetak struk");

    val canManageTeam: Boolean get() = this == SUPER_USER
    val canDeleteData: Boolean get() = this == SUPER_USER
    val canManageStoreSettings: Boolean get() = this == SUPER_USER
    val canManageCatalogAndCredits: Boolean get() = this == SUPER_USER || this == USER
    val canRecordGeneralCashflow: Boolean get() = this == SUPER_USER || this == USER
    val canCancelInstallmentPayment: Boolean get() = this == SUPER_USER || this == USER
    val canCollectInstallments: Boolean get() = true

    companion object {
        fun fromRaw(raw: String): WorkspaceRole =
            entries.firstOrNull { it.name == raw } ?: COLEKTOR
    }
}

enum class InviteStatus(val labelId: String) {
    PENDING("Menunggu"),
    ACCEPTED("Bergabung"),
    REVOKED("Dicabut");

    companion object {
        fun fromRaw(raw: String): InviteStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

sealed interface SuperUserAccessStatus {
    data object MasterUnlimited : SuperUserAccessStatus
    data class ActiveLicensed(val license: SuperUserLicense, val remainingDays: Int) : SuperUserAccessStatus
    data object NotRegistered : SuperUserAccessStatus
    data class Inactive(val license: SuperUserLicense) : SuperUserAccessStatus
    data class Expired(val license: SuperUserLicense) : SuperUserAccessStatus
    data class Maintenance(val message: String) : SuperUserAccessStatus
}

object StaffAuthConstants {
    const val SUPER_USER_ACCOUNT_ID = "SUPER_USER"
    const val LOCAL_MASTER_UID = "local_master_saputragadel"
    const val SUPER_USER_ID = "saputragadel@gmail.com"
    const val SUPER_USER_CHAT_ALL = "ALL"
    const val AUTO_TRIAL_SUPER_USER_DAYS = 7
    const val MILLIS_PER_DAY = 86_400_000L

    fun isMasterGoogleAccount(email: String?): Boolean {
        return !email.isNullOrBlank() && email.trim().equals(SUPER_USER_ID, ignoreCase = true)
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun licenseDocumentIdForEmail(email: String): String =
        sha256(email.trim().lowercase())

    fun computeExtendedExpiryMillis(
        currentExpiresAtMillis: Long,
        addDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeDays = addDays.coerceIn(1, 3650)
        val baseMillis = if (currentExpiresAtMillis > nowMillis) currentExpiresAtMillis else nowMillis
        return baseMillis + safeDays.toLong() * MILLIS_PER_DAY
    }

    /**
     * Synthesizes an automatic 7-day active Super User license from a self-registration request
     * when Master Owner has not yet issued an explicit override license or blocked the registrant.
     */
    fun buildAutoTrialLicenseFromRequest(
        request: SuperUserRegistrationRequest,
        nowMillis: Long = System.currentTimeMillis()
    ): SuperUserLicense {
        val createdMillis = request.createdAt?.toDate()?.time?.takeIf { it > 0L } ?: nowMillis
        val trialDays = AUTO_TRIAL_SUPER_USER_DAYS
        val expiresAt = createdMillis + trialDays.toLong() * MILLIS_PER_DAY
        val isRejected = request.statusEnum() == SuperUserRequestStatus.REJECTED
        return SuperUserLicense(
            id = licenseDocumentIdForEmail(request.email),
            email = request.email.trim().lowercase(),
            displayName = request.displayName.trim().ifBlank { request.email.substringBefore("@") },
            passwordHash = request.passwordHash,
            phone = request.whatsappNumber.trim(),
            notes = if (isRejected) "Diblokir oleh Super User Utama" else "Otomatis aktif $trialDays hari (Pendaftaran Super User)",
            durationDays = trialDays,
            expiresAtMillis = expiresAt,
            active = !isRejected,
            managedByEmail = SUPER_USER_ID,
            allowedAppMode = StaffAllowedAppMode.BOTH.name,
            maxStaffAccounts = 0,
            canExportBackup = true,
            canUseCalculator = true,
            suspendReason = if (isRejected) "Pendaftaran / akses diblokir oleh Super User Utama" else "",
            adminTag = "AUTO-7H"
        )
    }

    fun resolveEffectiveSuperUserLicense(
        ownLicense: SuperUserLicense?,
        ownLatestRequest: SuperUserRegistrationRequest?,
        nowMillis: Long = System.currentTimeMillis()
    ): SuperUserLicense? {
        if (ownLicense != null) return ownLicense
        val req = ownLatestRequest ?: return null
        return buildAutoTrialLicenseFromRequest(req, nowMillis)
    }

    fun evaluateSuperUserAccess(
        activeGoogleEmail: String?,
        ownLicense: SuperUserLicense?,
        nowMillis: Long = System.currentTimeMillis(),
        billingConfig: SuperUserBillingConfig? = null,
        ownLatestRequest: SuperUserRegistrationRequest? = null
    ): SuperUserAccessStatus {
        if (isMasterGoogleAccount(activeGoogleEmail)) {
            return SuperUserAccessStatus.MasterUnlimited
        }
        if (billingConfig?.maintenanceMode == true) {
            return SuperUserAccessStatus.Maintenance(
                message = billingConfig.maintenanceMessage.trim().ifEmpty {
                    "Sistem sedang dalam mode pemeliharaan oleh Super Admin. Silakan coba beberapa saat lagi."
                }
            )
        }
        val effectiveLicense = resolveEffectiveSuperUserLicense(
            ownLicense = ownLicense,
            ownLatestRequest = ownLatestRequest,
            nowMillis = nowMillis
        ) ?: return SuperUserAccessStatus.NotRegistered
        if (!effectiveLicense.active) return SuperUserAccessStatus.Inactive(effectiveLicense)
        if (effectiveLicense.isExpired(nowMillis)) return SuperUserAccessStatus.Expired(effectiveLicense)
        return SuperUserAccessStatus.ActiveLicensed(
            license = effectiveLicense,
            remainingDays = effectiveLicense.remainingDaysCeil(nowMillis)
        )
    }

    fun verifySuperUser(
        inputId: String,
        inputPassword: String,
        customPasswordHash: String?,
        activeGoogleEmail: String? = null,
        licensePasswordHash: String? = null
    ): Boolean {
        val cleanInputId = inputId.trim()
        if (cleanInputId.isEmpty() || inputPassword.isEmpty()) return false
        val cleanGoogleEmail = activeGoogleEmail?.trim().orEmpty()
        val idMatchesMaster = cleanInputId.equals(SUPER_USER_ID, ignoreCase = true)
        val idMatchesActiveGoogle = cleanGoogleEmail.isNotEmpty() && cleanInputId.equals(cleanGoogleEmail, ignoreCase = true)
        if (!idMatchesMaster && !idMatchesActiveGoogle) return false
        val validCustomHash = customPasswordHash?.takeIf { it.length >= 16 }
        val validLicenseHash = licensePasswordHash?.takeIf { it.length >= 16 }
        if (validCustomHash != null) {
            return com.bukukredit.bukukredit.util.MasterSecurityManager.verifySecret(inputPassword, validCustomHash)
        }
        if (validLicenseHash != null) {
            return com.bukukredit.bukukredit.util.MasterSecurityManager.verifySecret(inputPassword, validLicenseHash)
        }
        return false
    }
}

data class EffectivePermissions(
    val canCreateCustomer: Boolean = true,
    val canEditCustomer: Boolean = true,
    val canCreateProduct: Boolean = true,
    val canCreateCredit: Boolean = true,
    val canEditAgreement: Boolean = true,
    val canCancelPayment: Boolean = true,
    val canViewReports: Boolean = true,
    val canExportBackup: Boolean = true,
    val canUseCalculator: Boolean = true,
    val canAddCollector: Boolean = true,
    val canManageAllAccounts: Boolean = true,
    val canManageStoreSettings: Boolean = true,
    val canDeleteRecords: Boolean = true
) {
    companion object {
        fun forSuperUser(license: SuperUserLicense? = null) = EffectivePermissions(
            canExportBackup = license?.canExportBackup ?: true,
            canUseCalculator = license?.canUseCalculator ?: true
        )

        fun fromStaffAccount(account: StaffAccount): EffectivePermissions {
            val isUser = account.roleEnum() == WorkspaceRole.USER
            return EffectivePermissions(
                canCreateCustomer = isUser && account.canCreateCustomer,
                canEditCustomer = isUser && account.canEditCustomer,
                canCreateProduct = isUser && account.canCreateProduct,
                canCreateCredit = isUser && account.canCreateCredit,
                canEditAgreement = isUser && account.canEditAgreement,
                canCancelPayment = isUser && account.canCancelPayment,
                canViewReports = account.canViewReports,
                canExportBackup = isUser && account.canExportBackup,
                canAddCollector = isUser && account.canAddCollector,
                canManageAllAccounts = false,
                canManageStoreSettings = false,
                canDeleteRecords = false
            )
        }

        fun forCollectorDefault() = EffectivePermissions(
            canCreateCustomer = false,
            canEditCustomer = false,
            canCreateProduct = false,
            canCreateCredit = false,
            canEditAgreement = false,
            canCancelPayment = false,
            canViewReports = true,
            canExportBackup = false,
            canAddCollector = false,
            canManageAllAccounts = false,
            canManageStoreSettings = false,
            canDeleteRecords = false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val storeName: String = "Usaha Kredit Saya",
    val storePhone: String = "",
    val storeAddress: String = "",
    val storeLogoBase64: String = "",
    val receiptFooterNote: String = "Simpan kwitansi ini sebagai bukti sah",
    val agreementTemplate: String = "",
    val firstPartySignatureBase64: String = "",
    val defaultWitness1Name: String = "",
    val defaultWitness1SignatureBase64: String = "",
    val defaultWitness2Name: String = "",
    val defaultWitness2SignatureBase64: String = "",
    val superUserPasswordHash: String = "",
    val superUserPhone: String = "",
    val superUserKtpNumber: String = "",
    val superUserAddress: String = "",
    val superUserFacePhotoBase64: String = "",
    val superUserKtpPhotoBase64: String = "",
    val activeWorkspaceId: String = "",
    val activePortalStoreCode: String = "",
    val customRegionsInitialized: Boolean = false,
    val defaultRegionCodeForNewData: String = "",
    val kolektorFollowsParentRegion: Boolean = true,
    val allowSharedUnassignedProducts: Boolean = false,
    val strictRegionIsolation: Boolean = true,
    val autoBackupEnabled: Boolean = false,
    val reminderEnabled: Boolean = true,
    val lastBackupAtMillis: Long = 0L,
    val lastBackupFileName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val googleEmail: String = "",
    val passwordHash: String = "",
    val displayName: String = "",
    val role: String = WorkspaceRole.USER.name,
    val parentAccountId: String = StaffAuthConstants.SUPER_USER_ACCOUNT_ID,
    val phone: String = "",
    val ktpNumber: String = "",
    val address: String = "",
    val facePhotoBase64: String = "",
    val ktpPhotoBase64: String = "",
    val active: Boolean = true,
    val canCreateCustomer: Boolean = true,
    val canEditCustomer: Boolean = true,
    val canCreateProduct: Boolean = true,
    val canCreateCredit: Boolean = true,
    val canEditAgreement: Boolean = true,
    val canCancelPayment: Boolean = true,
    val canViewReports: Boolean = true,
    val canExportBackup: Boolean = false,
    val canAddCollector: Boolean = true,
    val allowedAppMode: String = StaffAllowedAppMode.KREDIT.name,
    val regionCode: String = "",
    val allowedRegionCodes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): WorkspaceRole = WorkspaceRole.fromRaw(role)
    fun allowedAppModeEnum(): StaffAllowedAppMode = StaffAllowedAppMode.fromRaw(allowedAppMode)
    fun regionEnum(): WorkRegion = WorkRegion.fromRaw(regionCode)

    /**
     * Returns all distinct normalized region codes permitted for this staff account,
     * keeping backward compatibility with legacy single-region `regionCode`.
     */
    fun effectiveAllowedRegionCodes(): List<String> =
        RegionCatalog.normalizeCodeList(allowedRegionCodes, regionCode)

    /**
     * Returns true if this staff account has access to [rawCode] (or matches Unassigned when both are empty).
     */
    fun hasRegionAccess(rawCode: String?): Boolean {
        val norm = RegionCatalog.normalizeCode(rawCode)
        val allowed = effectiveAllowedRegionCodes()
        return if (norm.isEmpty()) {
            allowed.isEmpty()
        } else {
            allowed.any { it.equals(norm, ignoreCase = true) }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SuperUserLicense(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val passwordHash: String = "",
    val phone: String = "",
    val notes: String = "",
    val durationDays: Int = 30,
    val expiresAtMillis: Long = 0L,
    val active: Boolean = true,
    val managedByEmail: String = StaffAuthConstants.SUPER_USER_ID,
    val allowedAppMode: String = StaffAllowedAppMode.BOTH.name,
    val maxStaffAccounts: Int = 0,
    val canExportBackup: Boolean = true,
    val canUseCalculator: Boolean = true,
    val suspendReason: String = "",
    val adminTag: String = "",
    val allowedAiFeatures: List<String> = emptyList(),
    val firebaseAppCheckDebugToken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasFirebaseAppCheckToken(): Boolean = firebaseAppCheckDebugToken.trim().isNotEmpty()

    fun allowedAppModeEnum(): StaffAllowedAppMode =
        StaffAllowedAppMode.entries.firstOrNull { it.name.equals(allowedAppMode.trim(), ignoreCase = true) }
            ?: StaffAllowedAppMode.BOTH

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis <= nowMillis

    fun isUsable(nowMillis: Long = System.currentTimeMillis()): Boolean =
        active && expiresAtMillis > nowMillis

    fun remainingDaysCeil(nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = expiresAtMillis - nowMillis
        if (diff <= 0L) return 0
        return kotlin.math.ceil(diff.toDouble() / StaffAuthConstants.MILLIS_PER_DAY.toDouble())
            .toInt()
            .coerceAtLeast(1)
    }
}

enum class SuperUserRequestStatus(val labelId: String) {
    PENDING("Menunggu Persetujuan"),
    APPROVED("Diterima"),
    REJECTED("Ditolak");

    companion object {
        fun fromRaw(raw: String): SuperUserRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class SuperUserRegistrationRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val passwordHash: String = "",
    val requestedDays: Int = 30,
    val whatsappNumber: String = "",
    val status: String = SuperUserRequestStatus.PENDING.name,
    val reviewedByEmail: String = "",
    val reviewedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): SuperUserRequestStatus = SuperUserRequestStatus.fromRaw(status)
}

enum class ChatMediaType(val labelId: String) {
    NONE("Teks"),
    IMAGE("Foto"),
    VIDEO("Video");

    companion object {
        fun fromRaw(raw: String): ChatMediaType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class SuperUserChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderEmail: String = "",
    val senderName: String = "",
    val targetEmail: String = StaffAuthConstants.SUPER_USER_CHAT_ALL,
    val targetName: String = "Semua Super User",
    val visibleToEmails: List<String> = emptyList(),
    val messageText: String = "",
    val mediaType: String = ChatMediaType.NONE.name,
    val mediaBase64: String = "",
    val videoThumbBase64: String = "",
    val mediaFileName: String = "",
    val mediaDurationMs: Long = 0L,
    val readByEmails: List<String> = emptyList(),
    val readAtMillis: Long = 0L,
    val isAutoReply: Boolean = false,
    val sentAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): ChatMediaType = ChatMediaType.fromRaw(mediaType)

    fun hasMedia(): Boolean =
        mediaTypeEnum() != ChatMediaType.NONE && mediaBase64.isNotBlank()

    fun previewText(): String {
        val text = messageText.trim()
        return when (mediaTypeEnum()) {
            ChatMediaType.IMAGE -> if (text.isNotEmpty()) "[Foto] $text" else "[Foto]"
            ChatMediaType.VIDEO -> if (text.isNotEmpty()) "[Video] $text" else "[Video]"
            ChatMediaType.NONE -> text
        }
    }

    fun isBroadcastMessage(): Boolean =
        targetEmail.equals(StaffAuthConstants.SUPER_USER_CHAT_ALL, ignoreCase = true)

    fun isFromMaster(): Boolean =
        StaffAuthConstants.isMasterGoogleAccount(senderEmail)

    fun isReadBy(email: String): Boolean {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return false
        return readByEmails.any { it.trim().equals(clean, ignoreCase = true) }
    }

    fun recipientReadCount(): Int {
        val sender = senderEmail.trim().lowercase()
        return readByEmails.count {
            val clean = it.trim().lowercase()
            clean.isNotEmpty() && clean != sender
        }
    }

    fun isReadByRecipient(): Boolean = recipientReadCount() > 0

    fun belongsToThreadWith(branchEmail: String): Boolean {
        val clean = branchEmail.trim().lowercase()
        if (clean.isEmpty()) return false
        return targetEmail.equals(clean, ignoreCase = true) ||
            senderEmail.equals(clean, ignoreCase = true)
    }

    fun effectiveTimestampMillis(): Long =
        if (sentAtMillis > 0L) sentAtMillis else (createdAt?.toDate()?.time ?: 0L)
}

@Keep
@IgnoreExtraProperties
data class SuperUserBillingConfig(
    @DocumentId val id: String = "default",
    val bankName: String = "",
    val accountNumber: String = "",
    val accountHolderName: String = "",
    val otherPaymentMethods: String = "",
    val priceNote: String = "",
    val dailyPriceRupiah: Long = 0L,
    val whatsappContact: String = "",
    val qrisPhotoBase64: String = "",
    val managedByEmail: String = StaffAuthConstants.SUPER_USER_ID,
    val allowNewRegistrations: Boolean = true,
    val defaultTrialDays: Int = 30,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val globalAnnouncement: String = "",
    val expiryWarningDays: Int = 3,
    val autoReplyEnabled: Boolean = false,
    val autoReplyMessage: String = DEFAULT_MASTER_AUTO_REPLY,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_MASTER_AUTO_REPLY =
            "Halo, Admin Utama sedang tidak membuka aplikasi saat ini. Pesan Anda sudah kami terima dan akan segera dibalas. Terima kasih."
    }

    fun hasPaymentDetails(): Boolean =
        accountNumber.isNotBlank() || otherPaymentMethods.isNotBlank() || qrisPhotoBase64.isNotBlank() || dailyPriceRupiah > 0L

    fun computeRentalAmount(days: Int): Long =
        dailyPriceRupiah.coerceAtLeast(0L) * days.coerceIn(0, 3650).toLong()
}

@Keep
@IgnoreExtraProperties
data class SuperUserRenewalRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val requestedDays: Int = 30,
    val amountPaid: Long = 0L,
    val paymentMethod: String = "Transfer Bank",
    val senderAccountName: String = "",
    val notes: String = "",
    val proofPhotoBase64: String = "",
    val status: String = SuperUserRequestStatus.PENDING.name,
    val reviewedByEmail: String = "",
    val reviewedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): SuperUserRequestStatus = SuperUserRequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AppUpdateRelease(
    @DocumentId val id: String = "",
    val versionName: String = "",
    val versionCode: Int = 1,
    val apkFileName: String = "",
    val apkFileSizeBytes: Long = 0L,
    val downloadUrl: String = "",
    val releaseNotes: String = "",
    val mandatory: Boolean = false,
    val active: Boolean = true,
    val publishedByEmail: String = StaffAuthConstants.SUPER_USER_ID,
    val publishedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePublishedMillis(): Long =
        if (publishedAtMillis > 0L) publishedAtMillis else (createdAt?.toDate()?.time ?: 0L)

    fun formattedFileSize(): String {
        val bytes = apkFileSizeBytes.coerceAtLeast(0L)
        if (bytes <= 0L) return "-"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun isNewerThan(installedVersionCode: Int, installedVersionName: String): Boolean {
        if (versionCode > installedVersionCode) return true
        if (versionCode == installedVersionCode &&
            versionName.isNotBlank() &&
            installedVersionName.isNotBlank() &&
            !versionName.trim().equals(installedVersionName.trim(), ignoreCase = true)
        ) {
            return true
        }
        return false
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceMember(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val memberUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = WorkspaceRole.COLEKTOR.name,
    val inviteId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): WorkspaceRole = WorkspaceRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class WorkspaceInvite(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val workspaceName: String = "",
    val invitedByUid: String = "",
    val invitedByEmail: String = "",
    val adminUids: List<String> = emptyList(),
    val targetEmail: String = "",
    val targetName: String = "",
    val role: String = WorkspaceRole.COLEKTOR.name,
    val status: String = InviteStatus.PENDING.name,
    val acceptedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): WorkspaceRole = WorkspaceRole.fromRaw(role)
    fun statusEnum(): InviteStatus = InviteStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class JoinedWorkspace(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workspaceId: String = "",
    val workspaceName: String = "",
    val role: String = WorkspaceRole.COLEKTOR.name,
    val inviteId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): WorkspaceRole = WorkspaceRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerAccountId: String = "",
    val appMode: String = AppOperatingMode.KREDIT.name,
    val regionCode: String = "",
    val name: String = "",
    val ktpNumber: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val facePhotoBase64: String = "",
    val ktpPhotoBase64: String = "",
    val signatureBase64: String = "",
    val googleEmail: String = "",
    val googleUid: String = "",
    val creditLimitRupiah: Long = 0L,
    val onlinePortalEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appModeEnum(): AppOperatingMode = AppOperatingMode.fromRaw(appMode)
    fun regionEnum(): WorkRegion = WorkRegion.fromRaw(regionCode)
    fun kycCount(): Int = listOf(facePhotoBase64, ktpPhotoBase64, signatureBase64).count { it.isNotBlank() }
    fun hasCompleteKyc(): Boolean = facePhotoBase64.isNotBlank() && ktpPhotoBase64.isNotBlank() && signatureBase64.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerAccountId: String = "",
    val appMode: String = AppOperatingMode.KREDIT.name,
    val regionCode: String = "",
    val name: String = "",
    val category: String = "Umum",
    val cashPrice: Long = 0L,
    val creditMarginPercent: Double = 20.0,
    val defaultCreditPrice: Long = 0L,
    val stock: Long = 0L,
    val photoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appModeEnum(): AppOperatingMode = AppOperatingMode.fromRaw(appMode)
    fun regionEnum(): WorkRegion = WorkRegion.fromRaw(regionCode)
}

@Keep
@IgnoreExtraProperties
data class CreditContract(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerAccountId: String = "",
    val assignedCollectorId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerKtpNumber: String = "",
    val customerGoogleEmail: String = "",
    val customerGoogleUid: String = "",
    val productId: String = "",
    val productName: String = "",
    val contractType: String = ContractType.KREDIT.name,
    val appMode: String = "",
    val regionCode: String = "",
    val totalPrice: Long = 0L,
    val downPayment: Long = 0L,
    val principalFinanced: Long = 0L,
    val frequency: String = InstallmentFrequency.MONTHLY.name,
    val totalInstallments: Long = 1L,
    val installmentAmount: Long = 0L,
    val paidInstallments: Long = 0L,
    val paidInstallmentsAmount: Long = 0L,
    val remainingBalance: Long = 0L,
    val startDateMillis: Long = 0L,
    val nextDueDateMillis: Long = 0L,
    val finalDueDateMillis: Long = 0L,
    val status: String = CreditStatus.ACTIVE.name,
    val handoverPhotoBase64: String = "",
    val agreementTemplateId: String = "FIDUSIA_KUHPERDATA",
    val agreementText: String = "",
    val customerSignatureBase64: String = "",
    val firstPartySignatureBase64: String = "",
    val witness1Name: String = "",
    val witness1SignatureBase64: String = "",
    val witness2Name: String = "",
    val witness2SignatureBase64: String = "",
    val agreementSignedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun contractTypeEnum(): ContractType = ContractType.fromRaw(contractType)
    fun isHutang(): Boolean = contractTypeEnum() == ContractType.HUTANG
    fun appModeEnum(): AppOperatingMode = when {
        appMode.isNotBlank() -> AppOperatingMode.fromRaw(appMode)
        isHutang() -> AppOperatingMode.HUTANG_PIUTANG
        else -> AppOperatingMode.KREDIT
    }
    fun regionEnum(): WorkRegion = WorkRegion.fromRaw(regionCode)
    fun frequencyEnum(): InstallmentFrequency = InstallmentFrequency.fromRaw(frequency)
    fun statusEnum(): CreditStatus = CreditStatus.fromRaw(status)

    fun dueUrgency(nowMillis: Long = System.currentTimeMillis()): DueUrgency {
        if (statusEnum() == CreditStatus.PAID_OFF || remainingBalance <= 0L) return DueUrgency.PAID_OFF
        val todayStart = startOfDayMillis(nowMillis)
        val todayEnd = endOfDayMillis(nowMillis)
        val threeDaysEnd = todayEnd + 3L * 24L * 60L * 60L * 1000L
        return when {
            nextDueDateMillis < todayStart -> DueUrgency.OVERDUE
            nextDueDateMillis <= todayEnd -> DueUrgency.DUE_TODAY
            nextDueDateMillis <= threeDaysEnd -> DueUrgency.DUE_SOON
            else -> DueUrgency.UPCOMING
        }
    }

    fun progressFraction(): Float {
        if (principalFinanced <= 0L) return 1f
        return (paidInstallmentsAmount.toFloat() / principalFinanced.toFloat()).coerceIn(0f, 1f)
    }

    fun effectiveFinalDueDateMillis(): Long {
        if (finalDueDateMillis > 0L) return finalDueDateMillis
        val anchor = if (nextDueDateMillis > 0L) nextDueDateMillis else startDateMillis
        if (anchor <= 0L) return 0L
        val steps = if (paidInstallments == 0L && nextDueDateMillis > 0L) {
            (totalInstallments - 1L).coerceAtLeast(0L)
        } else {
            ((totalInstallments - paidInstallments).coerceAtLeast(1L) - 1L).coerceAtLeast(0L)
        }
        return if (steps <= 0L) anchor else computeNextDueDateMillis(anchor, frequencyEnum(), steps.toInt())
    }
}

@Keep
@IgnoreExtraProperties
data class CashflowEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerAccountId: String = "",
    val appMode: String = AppOperatingMode.KREDIT.name,
    val regionCode: String = "",
    val receiptNumber: String = "",
    val entryType: String = EntryType.INSTALLMENT.name,
    val direction: String = CashDirection.IN.name,
    val creditId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerGoogleEmail: String = "",
    val customerGoogleUid: String = "",
    val productName: String = "",
    val installmentNumber: Long = 0L,
    val totalInstallments: Long = 0L,
    val amount: Long = 0L,
    val remainingAfterPayment: Long = 0L,
    val paymentMethod: String = PaymentMethod.TUNAI.name,
    val notes: String = "",
    val paidAtMillis: Long = 0L,
    val nextDueDateMillis: Long = 0L,
    val finalDueDateMillis: Long = 0L,
    val recordedByUid: String = "",
    val recordedByAccountId: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appModeEnum(): AppOperatingMode = AppOperatingMode.fromRaw(appMode)
    fun regionEnum(): WorkRegion = WorkRegion.fromRaw(regionCode)
    fun entryTypeEnum(): EntryType = EntryType.fromRaw(entryType)
    fun directionEnum(): CashDirection = CashDirection.fromRaw(direction)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class DailyRemittance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerAccountId: String = "",
    val appMode: String = AppOperatingMode.KREDIT.name,
    val regionCode: String = "",
    val senderAccountId: String = "",
    val senderName: String = "",
    val senderRole: String = WorkspaceRole.COLEKTOR.name,
    val remittanceDateMillis: Long = 0L,
    val submittedAtMillis: Long = 0L,
    val expectedCollectionAmount: Long = 0L,
    val amountSubmitted: Long = 0L,
    val differenceAmount: Long = 0L,
    val paymentMethod: String = PaymentMethod.TUNAI.name,
    val notes: String = "",
    val proofPhotoBase64: String = "",
    val status: String = RemittanceStatus.PENDING.name,
    val verifiedByName: String = "",
    val verifiedAtMillis: Long = 0L,
    val rejectionNote: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appModeEnum(): AppOperatingMode = AppOperatingMode.fromRaw(appMode)
    fun regionEnum(): WorkRegion = WorkRegion.fromRaw(regionCode)
    fun senderRoleEnum(): WorkspaceRole = WorkspaceRole.fromRaw(senderRole)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun statusEnum(): RemittanceStatus = RemittanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class RegionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val name: String = "",
    val shortLabel: String = "",
    val description: String = "",
    val colorIndex: Int = 0,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveCode(): String = RegionCatalog.normalizeCode(code.ifBlank { id })
    fun displayName(): String = name.trim().ifBlank { effectiveCode().ifBlank { RegionCatalog.UNASSIGNED_LABEL } }
    fun displayShortLabel(): String = shortLabel.trim().ifBlank {
        RegionCatalog.suggestShortLabel(displayName())
    }
}

object RegionCatalog {
    const val UNASSIGNED_CODE = ""
    const val UNASSIGNED_LABEL = "Belum Diatur"
    const val UNASSIGNED_SHORT_LABEL = "Umum"

    val defaultRegions: List<RegionItem> = listOf(
        RegionItem(
            id = "WILAYAH_1",
            code = "WILAYAH_1",
            name = "Wilayah 1",
            shortLabel = "W1",
            description = "",
            colorIndex = 0,
            sortOrder = 0
        ),
        RegionItem(
            id = "WILAYAH_2",
            code = "WILAYAH_2",
            name = "Wilayah 2",
            shortLabel = "W2",
            description = "",
            colorIndex = 1,
            sortOrder = 1
        ),
        RegionItem(
            id = "WILAYAH_3",
            code = "WILAYAH_3",
            name = "Wilayah 3",
            shortLabel = "W3",
            description = "",
            colorIndex = 2,
            sortOrder = 2
        ),
        RegionItem(
            id = "WILAYAH_4",
            code = "WILAYAH_4",
            name = "Wilayah 4",
            shortLabel = "W4",
            description = "",
            colorIndex = 3,
            sortOrder = 3
        )
    )

    fun normalizeCode(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals("UNASSIGNED", ignoreCase = true)) return UNASSIGNED_CODE
        val cleaned = trimmed.replace(Regex("[^A-Za-z0-9_\\-]"), "_").trim('_').take(64)
        return cleaned.uppercase(Locale.US)
    }

    fun normalizeCodeList(rawCodes: List<String>, fallbackCode: String = UNASSIGNED_CODE): List<String> {
        val list = LinkedHashSet<String>()
        rawCodes.forEach { raw ->
            val norm = normalizeCode(raw)
            if (norm.isNotEmpty()) list.add(norm)
        }
        val fallbackNorm = normalizeCode(fallbackCode)
        if (fallbackNorm.isNotEmpty() && list.isEmpty()) {
            list.add(fallbackNorm)
        }
        return list.take(30)
    }

    fun isAssigned(raw: String?): Boolean = normalizeCode(raw).isNotEmpty()

    fun generateCodeFromName(name: String, existingCodes: Set<String>): String {
        val normalizedExisting = existingCodes.map { normalizeCode(it) }.toSet()
        val slug = name.trim()
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "WILAYAH" }
        var candidate = slug
        var suffix = 2
        while (candidate in normalizedExisting || candidate == "UNASSIGNED") {
            candidate = "${slug.take(36)}_$suffix"
            suffix++
        }
        return candidate
    }

    fun suggestShortLabel(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return "WIL"
        if (words.size >= 2) {
            val first = words[0].first().uppercaseChar()
            val second = words[1]
            if (second.all { it.isDigit() }) {
                return "$first${second.take(4)}"
            }
            return (first.toString() + second.take(2).uppercase(Locale.US)).take(6)
        }
        return words[0].take(4).uppercase(Locale.US)
    }

    fun resolveRegions(storedRegions: List<RegionItem>, initialized: Boolean): List<RegionItem> {
        val sorted = storedRegions
            .filter { it.effectiveCode().isNotEmpty() }
            .sortedWith(compareBy<RegionItem> { it.sortOrder }.thenBy { it.displayName().lowercase(Locale.US) })
        return if (sorted.isNotEmpty() || initialized) sorted else defaultRegions
    }

    fun findByCode(regions: List<RegionItem>, rawCode: String?): RegionItem? {
        val code = normalizeCode(rawCode)
        if (code.isEmpty()) return null
        return regions.firstOrNull { it.effectiveCode().equals(code, ignoreCase = true) }
    }

    fun labelForCode(regions: List<RegionItem>, rawCode: String?): String {
        val code = normalizeCode(rawCode)
        if (code.isEmpty()) return UNASSIGNED_LABEL
        return findByCode(regions, code)?.displayName()
            ?: WorkRegion.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.labelId
            ?: code.replace('_', ' ').lowercase(Locale.US)
                .replaceFirstChar { it.titlecase(Locale.US) }
    }

    fun shortLabelForCode(regions: List<RegionItem>, rawCode: String?): String {
        val code = normalizeCode(rawCode)
        if (code.isEmpty()) return UNASSIGNED_SHORT_LABEL
        return findByCode(regions, code)?.displayShortLabel()
            ?: WorkRegion.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.shortLabel
            ?: suggestShortLabel(labelForCode(regions, code))
    }

    fun colorIndexForCode(regions: List<RegionItem>, rawCode: String?): Int {
        val code = normalizeCode(rawCode)
        if (code.isEmpty()) return -1
        findByCode(regions, code)?.let { return it.colorIndex.coerceIn(0, 7) }
        return when (code) {
            "WILAYAH_1" -> 0
            "WILAYAH_2" -> 1
            "WILAYAH_3" -> 2
            "WILAYAH_4" -> 3
            else -> (code.hashCode().let { if (it < 0) -it else it }) % 8
        }
    }
}

object FormatUtils {
    private val indoLocale = Locale.forLanguageTag("id-ID")

    private val currencyFormatLocal = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(indoLocale).apply {
            maximumFractionDigits = 0
            isGroupingUsed = true
        }
    }
    private val dateFormatLocal = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", indoLocale)
    }
    private val dateTimeFormatLocal = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy, HH:mm", indoLocale)
    }
    private val monthYearFormatLocal = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", indoLocale)
    }
    private val shortMonthFormatLocal = ThreadLocal.withInitial {
        SimpleDateFormat("MMM", indoLocale)
    }
    private val receiptStampFormatLocal = ThreadLocal.withInitial {
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    }

    fun formatRupiah(amount: Long): String {
        val prefix = if (amount < 0L) "-Rp " else "Rp "
        val formatter = currencyFormatLocal.get() ?: NumberFormat.getNumberInstance(indoLocale)
        return prefix + formatter.format(kotlin.math.abs(amount))
    }

    fun formatShortRupiah(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0L) "-" else ""
        return when {
            abs >= 1_000_000_000L -> "${sign}Rp ${String.format(Locale.US, "%.1fM", abs / 1_000_000_000.0)}"
            abs >= 1_000_000L -> "${sign}Rp ${String.format(Locale.US, "%.1fJt", abs / 1_000_000.0)}"
            abs >= 1_000L -> "${sign}Rp ${abs / 1_000}Rb"
            else -> "${sign}Rp $abs"
        }
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "-"
        val sdf = dateFormatLocal.get() ?: SimpleDateFormat("dd MMM yyyy", indoLocale)
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "-"
        val sdf = dateTimeFormatLocal.get() ?: SimpleDateFormat("dd MMM yyyy, HH:mm", indoLocale)
        return sdf.format(Date(millis))
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = monthYearFormatLocal.get() ?: SimpleDateFormat("MMMM yyyy", indoLocale)
        return sdf.format(cal.time)
    }

    fun formatShortMonth(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = shortMonthFormatLocal.get() ?: SimpleDateFormat("MMM", indoLocale)
        return sdf.format(cal.time)
    }

    fun generateReceiptNumber(prefix: String = "KW"): String {
        val sdf = receiptStampFormatLocal.get() ?: SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        val stamp = sdf.format(Date())
        val suffix = (100..999).random()
        return "$prefix-$stamp-$suffix"
    }

    fun normalizeKtp(raw: String): String = raw.filter { it.isDigit() }
}

fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun endOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun computeNextDueDateMillis(currentDueMillis: Long, frequency: InstallmentFrequency, steps: Int = 1): Long {
    return Calendar.getInstance().apply {
        timeInMillis = currentDueMillis
        when (frequency) {
            InstallmentFrequency.DAILY -> add(Calendar.DAY_OF_YEAR, steps)
            InstallmentFrequency.WEEKLY -> add(Calendar.WEEK_OF_YEAR, steps)
            InstallmentFrequency.MONTHLY -> add(Calendar.MONTH, steps)
        }
    }.timeInMillis
}

fun computeDefaultFinalDueDateMillis(
    firstDueDateMillis: Long,
    frequency: InstallmentFrequency,
    totalInstallments: Long
): Long {
    if (firstDueDateMillis <= 0L) return 0L
    val steps = (totalInstallments - 1L).coerceAtLeast(0L).toInt()
    return if (steps <= 0) firstDueDateMillis else computeNextDueDateMillis(firstDueDateMillis, frequency, steps)
}

enum class ScheduleItemStatus(val labelId: String) {
    PAID("Lunas"),
    NEXT_DUE("Berikutnya"),
    UPCOMING("Terjadwal")
}

data class InstallmentScheduleItem(
    val installmentNumber: Long,
    val dueDateMillis: Long,
    val amount: Long,
    val status: ScheduleItemStatus
)

fun generateInstallmentSchedule(
    anchorDueDateMillis: Long,
    frequency: InstallmentFrequency,
    totalInstallments: Long,
    principalFinanced: Long,
    installmentAmount: Long,
    paidInstallments: Long = 0L,
    isPaidOff: Boolean = false
): List<InstallmentScheduleItem> {
    if (totalInstallments <= 0L || anchorDueDateMillis <= 0L) return emptyList()
    val safePaid = paidInstallments.coerceIn(0L, totalInstallments)
    val anchorIndex = if (isPaidOff) {
        safePaid.coerceAtLeast(1L)
    } else {
        (safePaid + 1L).coerceAtMost(totalInstallments)
    }

    var remaining = principalFinanced.coerceAtLeast(0L)
    val perInstallment = installmentAmount.coerceAtLeast(0L)
    val items = ArrayList<InstallmentScheduleItem>(totalInstallments.toInt().coerceAtMost(3650))

    for (i in 1L..totalInstallments) {
        val amount = when {
            remaining <= 0L -> 0L
            i == totalInstallments -> remaining
            else -> perInstallment.coerceAtMost(remaining)
        }
        remaining = (remaining - amount).coerceAtLeast(0L)

        val stepOffset = (i - anchorIndex).toInt()
        val dueDateMillis = if (stepOffset == 0) {
            anchorDueDateMillis
        } else {
            computeNextDueDateMillis(anchorDueDateMillis, frequency, stepOffset)
        }

        val status = when {
            isPaidOff || i <= safePaid -> ScheduleItemStatus.PAID
            i == safePaid + 1L -> ScheduleItemStatus.NEXT_DUE
            else -> ScheduleItemStatus.UPCOMING
        }

        items.add(
            InstallmentScheduleItem(
                installmentNumber = i,
                dueDateMillis = dueDateMillis,
                amount = amount,
                status = status
            )
        )
    }
    return items
}

/**
 * Global shared bad-debt customer record stored in top-level Firestore collection
 * `sharedBadDebtCustomers/{recordId}`.
 * - Readable by ALL authenticated Super Users, Users, and Kolektors across all workspaces.
 * - Reportable (create) by any authenticated Super User, User, or Kolektor.
 * - Deletable / editable STRICTLY ONLY by Super User Utama (`saputragadel@gmail.com`).
 */
@Keep
@IgnoreExtraProperties
data class SharedBadDebtCustomer(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val ktpNumber: String = "",
    val ktpNormalized: String = "",
    val phone: String = "",
    val phoneNormalized: String = "",
    val address: String = "",
    val facePhotoBase64: String = "",
    val ktpPhotoBase64: String = "",
    val productOrLoanInfo: String = "",
    val outstandingAmount: Long = 0L,
    val overdueDays: Int = 0,
    val reason: String = "",
    val sourceType: String = "MANUAL",
    val contractMode: String = "KREDIT",
    val reportedByUid: String = "",
    val reportedByEmail: String = "",
    val reportedByName: String = "",
    val reportedByRole: String = WorkspaceRole.SUPER_USER.name,
    val reportedByStoreName: String = "",
    val reportedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveReportedAtMillis(): Long =
        reportedAtMillis.takeIf { it > 0L } ?: createdAt?.toDate()?.time ?: 0L

    fun reporterRoleLabel(): String = when (reportedByRole.uppercase()) {
        WorkspaceRole.SUPER_USER.name -> "Super User"
        WorkspaceRole.USER.name -> "User"
        WorkspaceRole.COLEKTOR.name -> "Kolektor"
        else -> reportedByRole.ifBlank { "Petugas" }
    }
}

data class AutoOverdueBadDebtCandidate(
    val creditId: String,
    val customerId: String,
    val customerName: String,
    val ktpNumber: String,
    val phone: String,
    val address: String,
    val facePhotoBase64: String,
    val ktpPhotoBase64: String,
    val productOrLoanInfo: String,
    val outstandingAmount: Long,
    val overdueDays: Int,
    val contractMode: String
)

object BadDebtRegistryEngine {
    const val AUTO_MACET_OVERDUE_DAYS = 90

    /**
     * Strictly enforces that ONLY Super User Utama (`saputragadel@gmail.com`) acting as SUPER_USER
     * is permitted to delete (or edit) shared bad-debt customer records.
     */
    fun canDeleteRecord(
        actorGoogleEmail: String?,
        actorRole: WorkspaceRole
    ): Boolean {
        return actorRole == WorkspaceRole.SUPER_USER &&
            StaffAuthConstants.isMasterGoogleAccount(actorGoogleEmail)
    }

    fun computeOverdueDays(
        credit: CreditContract,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (credit.statusEnum() != CreditStatus.ACTIVE) return 0
        if (credit.remainingBalance <= 0L || credit.nextDueDateMillis <= 0L) return 0
        val diff = nowMillis - credit.nextDueDateMillis
        if (diff <= 0L) return 0
        return (diff / StaffAuthConstants.MILLIS_PER_DAY).toInt()
    }

    fun isAutoOverdueMacet(
        credit: CreditContract,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = computeOverdueDays(credit, nowMillis) > AUTO_MACET_OVERDUE_DAYS

    /**
     * Finds a matching record in [records] using strong identity keys first (normalized 16-digit NIK
     * or normalized phone number). Never false-matches two distinct people who happen to share a name
     * when their NIK or phone numbers differ.
     */
    fun findMatch(
        records: List<SharedBadDebtCustomer>,
        customerName: String = "",
        ktpNumber: String = "",
        phone: String = ""
    ): SharedBadDebtCustomer? {
        if (records.isEmpty()) return null
        val targetNik = CustomerIdentityValidator.normalizeNik(ktpNumber)
        val targetPhone = CustomerIdentityValidator.normalizePhone(phone)
        val targetName = CustomerIdentityValidator.normalizeName(customerName)

        if (targetNik.length >= 8) {
            records.firstOrNull { rec ->
                val recNik = rec.ktpNormalized.ifBlank { CustomerIdentityValidator.normalizeNik(rec.ktpNumber) }
                recNik.length >= 8 && recNik == targetNik
            }?.let { return it }
        }

        if (targetPhone.length >= 8) {
            records.firstOrNull { rec ->
                val recPhone = rec.phoneNormalized.ifBlank { CustomerIdentityValidator.normalizePhone(rec.phone) }
                recPhone.length >= 8 && recPhone == targetPhone
            }?.let { return it }
        }

        // Only match by exact normalized name if BOTH sides lack NIK and phone identifiers
        if (targetNik.isEmpty() && targetPhone.isEmpty() && targetName.length >= 3) {
            records.firstOrNull { rec ->
                val recNik = rec.ktpNormalized.ifBlank { CustomerIdentityValidator.normalizeNik(rec.ktpNumber) }
                val recPhone = rec.phoneNormalized.ifBlank { CustomerIdentityValidator.normalizePhone(rec.phone) }
                recNik.isEmpty() && recPhone.isEmpty() &&
                    CustomerIdentityValidator.normalizeName(rec.customerName) == targetName
            }?.let { return it }
        }
        return null
    }

    /**
     * Detects active local contracts overdue > 90 days that have not yet been published
     * to the global shared bad-debt list, deduplicated per customer.
     */
    fun detectUnreportedAutoOverdueCandidates(
        credits: List<CreditContract>,
        customers: List<Customer>,
        sharedRecords: List<SharedBadDebtCustomer>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AutoOverdueBadDebtCandidate> {
        if (credits.isEmpty()) return emptyList()
        val customersById = customers.associateBy { it.id }
        val seenKeys = HashSet<String>()
        val results = ArrayList<AutoOverdueBadDebtCandidate>()
        credits
            .asSequence()
            .filter { isAutoOverdueMacet(it, nowMillis) }
            .sortedByDescending { computeOverdueDays(it, nowMillis) }
            .forEach { credit ->
                val customer = customersById[credit.customerId]
                val ktp = credit.customerKtpNumber.ifBlank { customer?.ktpNumber.orEmpty() }
                val phone = credit.customerPhone.ifBlank { customer?.phone.orEmpty() }
                val name = credit.customerName.ifBlank { customer?.name.orEmpty() }
                val alreadyGlobal = findMatch(
                    records = sharedRecords,
                    customerName = name,
                    ktpNumber = ktp,
                    phone = phone
                ) != null
                if (!alreadyGlobal) {
                    val dedupKey = CustomerIdentityValidator.normalizeNik(ktp).takeIf { it.length >= 8 }
                        ?: CustomerIdentityValidator.normalizePhone(phone).takeIf { it.length >= 8 }
                        ?: credit.customerId.ifBlank { credit.id }
                    if (seenKeys.add(dedupKey)) {
                        results.add(
                            AutoOverdueBadDebtCandidate(
                                creditId = credit.id,
                                customerId = credit.customerId,
                                customerName = name,
                                ktpNumber = ktp,
                                phone = phone,
                                address = customer?.address.orEmpty(),
                                facePhotoBase64 = customer?.facePhotoBase64.orEmpty(),
                                ktpPhotoBase64 = customer?.ktpPhotoBase64.orEmpty(),
                                productOrLoanInfo = credit.productName,
                                outstandingAmount = credit.remainingBalance,
                                overdueDays = computeOverdueDays(credit, nowMillis),
                                contractMode = credit.contractTypeEnum().name
                            )
                        )
                    }
                }
            }
        return results
    }
}

