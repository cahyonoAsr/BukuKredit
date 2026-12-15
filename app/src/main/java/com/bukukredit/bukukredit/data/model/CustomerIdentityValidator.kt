package com.bukukredit.bukukredit.data.model

import java.util.Locale

enum class RegisteredIdentityRole(
    val roleLabel: String,
    val isStaffOrAdminRole: Boolean,
    val priority: Int
) {
    SUPER_USER_UTAMA("Super User Utama", isStaffOrAdminRole = true, priority = 1),
    SUPER_USER("Super User", isStaffOrAdminRole = true, priority = 2),
    USER("User", isStaffOrAdminRole = true, priority = 3),
    KOLEKTOR("Kolektor", isStaffOrAdminRole = true, priority = 4),
    PELANGGAN_DAN_DEBITUR("Pelanggan & Debitur", isStaffOrAdminRole = false, priority = 5),
    PELANGGAN("Pelanggan", isStaffOrAdminRole = false, priority = 6),
    DEBITUR("Debitur", isStaffOrAdminRole = false, priority = 7)
}

enum class ConflictIdentityField(val labelId: String) {
    NAME("Nama"),
    NIK("NIK / Nomor KTP"),
    PHONE("Nomor HP"),
    EMAIL("Email")
}

data class RegisteredIdentityEntry(
    val recordId: String = "",
    val role: RegisteredIdentityRole,
    val displayName: String = "",
    val secondaryName: String = "",
    val ktpNumber: String = "",
    val phone: String = "",
    val secondaryPhone: String = "",
    val email: String = "",
    val googleUid: String = "",
    val customerAppMode: AppOperatingMode? = null
) {
    val normalizedName: String = CustomerIdentityValidator.normalizeName(displayName)
    val normalizedSecondaryName: String = CustomerIdentityValidator.normalizeName(secondaryName)
    val normalizedNik: String = CustomerIdentityValidator.normalizeNik(ktpNumber)
    val normalizedPhone: String = CustomerIdentityValidator.normalizePhone(phone)
    val normalizedSecondaryPhone: String = CustomerIdentityValidator.normalizePhone(secondaryPhone)
    val normalizedEmail: String = CustomerIdentityValidator.normalizeEmail(email)
}

data class IdentityFieldConflict(
    val field: ConflictIdentityField,
    val inputValue: String,
    val matchedRole: RegisteredIdentityRole,
    val matchedHolderName: String,
    val shortNotification: String,
    val fullNotification: String
)

data class CustomerIdentityValidationResult(
    val nameConflict: IdentityFieldConflict? = null,
    val nikConflict: IdentityFieldConflict? = null,
    val phoneConflict: IdentityFieldConflict? = null,
    val emailConflict: IdentityFieldConflict? = null
) {
    val allConflicts: List<IdentityFieldConflict>
        get() = listOfNotNull(nameConflict, nikConflict, phoneConflict, emailConflict)

    val hasConflict: Boolean
        get() = allConflicts.isNotEmpty()

    val primaryConflict: IdentityFieldConflict?
        get() = allConflicts.minByOrNull { it.matchedRole.priority } ?: allConflicts.firstOrNull()

    fun summaryNotificationMessage(): String {
        val list = allConflicts
        if (list.isEmpty()) return ""
        if (list.size == 1) return list.first().fullNotification
        return buildString {
            append("Pemberitahuan Pendaftaran Ditolak:\n")
            list.forEachIndexed { idx, conflict ->
                if (idx > 0) append("\n")
                append("• ${conflict.fullNotification}")
            }
        }
    }
}

object CustomerIdentityValidator {

    fun normalizeName(raw: String?): String {
        val cleaned = raw?.trim()?.replace(Regex("\\s+"), " ")?.lowercase(Locale.ROOT).orEmpty()
        return if (cleaned.length >= 2) cleaned else ""
    }

    fun normalizeNik(raw: String?): String {
        val digits = raw?.filter { it.isDigit() }.orEmpty()
        return if (digits.length >= 8) digits else ""
    }

    fun normalizePhone(raw: String?): String {
        val digits = raw?.filter { it.isDigit() }.orEmpty()
        if (digits.length < 6) return ""
        return when {
            digits.startsWith("62") && digits.length >= 9 -> "0" + digits.removePrefix("62")
            digits.startsWith("8") && digits.length >= 8 -> "0$digits"
            else -> digits
        }
    }

    fun normalizeEmail(raw: String?): String {
        val cleaned = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return if (cleaned.length >= 3 && cleaned.contains("@")) cleaned else ""
    }

    /**
     * Builds the unifiedworkspace directory of registered identities for:
     * - Tahap 2: Super User Utama, Super User, User, Kolektor
     * - Tahap 1: Pelanggan & Debitur (including CustomerPortalAccount records)
     */
    fun buildRegisteredIdentityDirectory(
        workspaceProfile: UserProfile?,
        personalProfile: UserProfile?,
        activeGoogleEmail: String,
        isMasterGoogleOwner: Boolean,
        currentRole: WorkspaceRole,
        superUserLicenses: List<SuperUserLicense>,
        ownSuperUserLicense: SuperUserLicense?,
        superUserRequests: List<SuperUserRegistrationRequest>,
        billingConfig: SuperUserBillingConfig?,
        staffAccounts: List<StaffAccount>,
        members: List<WorkspaceMember>,
        invites: List<WorkspaceInvite>,
        allCustomers: List<Customer>,
        portalAccounts: List<CustomerPortalAccount> = emptyList()
    ): List<RegisteredIdentityEntry> {
        val entries = ArrayList<RegisteredIdentityEntry>()

        // 1. Super User Utama (Master Owner: saputragadel@gmail.com)
        val masterEmail = StaffAuthConstants.SUPER_USER_ID
        val isWorkspaceProfileMaster = StaffAuthConstants.isMasterGoogleAccount(workspaceProfile?.email)
        val isPersonalProfileMaster = StaffAuthConstants.isMasterGoogleAccount(personalProfile?.email)
        val masterProfile = when {
            isWorkspaceProfileMaster -> workspaceProfile
            isPersonalProfileMaster -> personalProfile
            else -> null
        }
        entries.add(
            RegisteredIdentityEntry(
                recordId = "master_super_user_utama",
                role = RegisteredIdentityRole.SUPER_USER_UTAMA,
                displayName = masterProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Super User Utama",
                ktpNumber = masterProfile?.superUserKtpNumber.orEmpty(),
                phone = masterProfile?.superUserPhone?.ifBlank { billingConfig?.whatsappContact.orEmpty() }.orEmpty(),
                secondaryPhone = masterProfile?.storePhone?.ifBlank { billingConfig?.whatsappContact.orEmpty() }.orEmpty(),
                email = masterEmail
            )
        )

        // 2. Workspace Owner Super User Profile (if not Master Owner)
        if (workspaceProfile != null && !isWorkspaceProfileMaster) {
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "workspace_owner_${workspaceProfile.id.ifBlank { workspaceProfile.userId }}",
                    role = RegisteredIdentityRole.SUPER_USER,
                    displayName = workspaceProfile.displayName,
                    ktpNumber = workspaceProfile.superUserKtpNumber,
                    phone = workspaceProfile.superUserPhone,
                    secondaryPhone = workspaceProfile.storePhone,
                    email = workspaceProfile.email
                )
            )
        }

        // 3. Personal Profile if current role is SUPER_USER (and not already covered)
        if (personalProfile != null && currentRole == WorkspaceRole.SUPER_USER && !isPersonalProfileMaster) {
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "personal_su_${personalProfile.id.ifBlank { personalProfile.userId }}",
                    role = RegisteredIdentityRole.SUPER_USER,
                    displayName = personalProfile.displayName,
                    ktpNumber = personalProfile.superUserKtpNumber,
                    phone = personalProfile.superUserPhone,
                    secondaryPhone = personalProfile.storePhone,
                    email = personalProfile.email.ifBlank { activeGoogleEmail }
                )
            )
        } else if (currentRole == WorkspaceRole.SUPER_USER && activeGoogleEmail.isNotBlank()) {
            val roleForActive = if (StaffAuthConstants.isMasterGoogleAccount(activeGoogleEmail)) {
                RegisteredIdentityRole.SUPER_USER_UTAMA
            } else {
                RegisteredIdentityRole.SUPER_USER
            }
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "active_su_email",
                    role = roleForActive,
                    displayName = personalProfile?.displayName.orEmpty(),
                    phone = personalProfile?.superUserPhone.orEmpty(),
                    email = activeGoogleEmail
                )
            )
        }

        // 4. Super User Licenses (Master list + Own license)
        val combinedLicenses = buildList {
            addAll(superUserLicenses)
            if (ownSuperUserLicense != null) add(ownSuperUserLicense)
        }
        combinedLicenses.forEach { lic ->
            val role = if (StaffAuthConstants.isMasterGoogleAccount(lic.email)) {
                RegisteredIdentityRole.SUPER_USER_UTAMA
            } else {
                RegisteredIdentityRole.SUPER_USER
            }
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "su_license_${lic.id.ifBlank { lic.email }}",
                    role = role,
                    displayName = lic.displayName,
                    phone = lic.phone,
                    email = lic.email
                )
            )
        }

        // 5. Approved / Pending Super User Registration Requests
        superUserRequests
            .filter { it.statusEnum() != SuperUserRequestStatus.REJECTED }
            .forEach { req ->
                val role = if (StaffAuthConstants.isMasterGoogleAccount(req.email)) {
                    RegisteredIdentityRole.SUPER_USER_UTAMA
                } else {
                    RegisteredIdentityRole.SUPER_USER
                }
                entries.add(
                    RegisteredIdentityEntry(
                        recordId = "su_req_${req.id.ifBlank { req.email }}",
                        role = role,
                        displayName = req.displayName,
                        phone = req.whatsappNumber,
                        email = req.email
                    )
                )
            }

        // 6. Staff Accounts (User & Kolektor)
        staffAccounts.forEach { staff ->
            val role = when (staff.roleEnum()) {
                WorkspaceRole.SUPER_USER -> RegisteredIdentityRole.SUPER_USER
                WorkspaceRole.USER -> RegisteredIdentityRole.USER
                WorkspaceRole.COLEKTOR -> RegisteredIdentityRole.KOLEKTOR
            }
            val staffEmail = staff.googleEmail.ifBlank {
                if (staff.username.contains("@")) staff.username else ""
            }
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "staff_${staff.id}",
                    role = role,
                    displayName = staff.displayName,
                    secondaryName = staff.username,
                    ktpNumber = staff.ktpNumber,
                    phone = staff.phone,
                    email = staffEmail
                )
            )
        }

        // 7. Workspace Members (Super User, User, Kolektor)
        members.filter { it.active }.forEach { member ->
            val role = when {
                StaffAuthConstants.isMasterGoogleAccount(member.email) -> RegisteredIdentityRole.SUPER_USER_UTAMA
                member.roleEnum() == WorkspaceRole.SUPER_USER -> RegisteredIdentityRole.SUPER_USER
                member.roleEnum() == WorkspaceRole.USER -> RegisteredIdentityRole.USER
                else -> RegisteredIdentityRole.KOLEKTOR
            }
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "member_${member.id.ifBlank { member.memberUid }}",
                    role = role,
                    displayName = member.displayName,
                    email = member.email
                )
            )
        }

        // 8. Non-revoked Workspace Invites (Super User, User, Kolektor)
        invites.filter { it.statusEnum() != InviteStatus.REVOKED }.forEach { invite ->
            val role = when {
                StaffAuthConstants.isMasterGoogleAccount(invite.targetEmail) -> RegisteredIdentityRole.SUPER_USER_UTAMA
                invite.roleEnum() == WorkspaceRole.SUPER_USER -> RegisteredIdentityRole.SUPER_USER
                invite.roleEnum() == WorkspaceRole.USER -> RegisteredIdentityRole.USER
                else -> RegisteredIdentityRole.KOLEKTOR
            }
            entries.add(
                RegisteredIdentityEntry(
                    recordId = "invite_${invite.id}",
                    role = role,
                    displayName = invite.targetName,
                    email = invite.targetEmail
                )
            )
        }

        // 9. Tahap 1: Registered Customers & Debiturs (across KREDIT and HUTANG_PIUTANG)
        val modesByNik = HashMap<String, MutableSet<AppOperatingMode>>()
        val modesByEmail = HashMap<String, MutableSet<AppOperatingMode>>()
        val modesByName = HashMap<String, MutableSet<AppOperatingMode>>()
        val modesByPhone = HashMap<String, MutableSet<AppOperatingMode>>()

        allCustomers.forEach { c ->
            val mode = c.appModeEnum()
            val nNik = normalizeNik(c.ktpNumber)
            val nEmail = normalizeEmail(c.googleEmail)
            val nName = normalizeName(c.name)
            val nPhone = normalizePhone(c.phone)
            if (nNik.isNotEmpty()) modesByNik.getOrPut(nNik) { mutableSetOf() }.add(mode)
            if (nEmail.isNotEmpty()) modesByEmail.getOrPut(nEmail) { mutableSetOf() }.add(mode)
            if (nName.isNotEmpty()) modesByName.getOrPut(nName) { mutableSetOf() }.add(mode)
            if (nPhone.isNotEmpty()) modesByPhone.getOrPut(nPhone) { mutableSetOf() }.add(mode)
        }

        allCustomers.forEach { c ->
            val mode = c.appModeEnum()
            val nNik = normalizeNik(c.ktpNumber)
            val nEmail = normalizeEmail(c.googleEmail)
            val nName = normalizeName(c.name)
            val nPhone = normalizePhone(c.phone)
            val modesForCustomer = mutableSetOf(mode).apply {
                if (nNik.isNotEmpty()) addAll(modesByNik[nNik].orEmpty())
                if (nEmail.isNotEmpty()) addAll(modesByEmail[nEmail].orEmpty())
                if (nName.isNotEmpty() && nPhone.isNotEmpty() && modesByName[nName] == modesByPhone[nPhone]) {
                    addAll(modesByName[nName].orEmpty())
                }
            }
            val customerRole = when {
                modesForCustomer.contains(AppOperatingMode.KREDIT) &&
                    modesForCustomer.contains(AppOperatingMode.HUTANG_PIUTANG) ->
                    RegisteredIdentityRole.PELANGGAN_DAN_DEBITUR
                mode == AppOperatingMode.HUTANG_PIUTANG ->
                    RegisteredIdentityRole.DEBITUR
                else ->
                    RegisteredIdentityRole.PELANGGAN
            }
            entries.add(
                RegisteredIdentityEntry(
                    recordId = c.id,
                    role = customerRole,
                    displayName = c.name,
                    ktpNumber = c.ktpNumber,
                    phone = c.phone,
                    email = c.googleEmail,
                    googleUid = c.googleUid,
                    customerAppMode = mode
                )
            )
        }

        // 10. Active Customer Portal Accounts
        portalAccounts
            .filter { it.portalStatusEnum() != CustomerPortalStatus.REMOVED }
            .forEach { acc ->
                entries.add(
                    RegisteredIdentityEntry(
                        recordId = "portal_acc_${acc.uid}",
                        role = RegisteredIdentityRole.PELANGGAN_DAN_DEBITUR,
                        displayName = acc.name,
                        ktpNumber = acc.ktpNumber,
                        phone = acc.phone,
                        email = acc.email,
                        googleUid = acc.uid
                    )
                )
            }

        return entries
    }

    /**
     * Checks whether [candidate] represents the same customer record (or its auto-synced
     * opposite-mode/portal counterpart) currently being edited via [editingCustomer].
     *
     * When adding a new customer ([editingCustomer] == null), this always returns false.
     * For staff/admin roles (Tahap 2), this always returns false.
     */
    fun isSameCustomerEntity(
        candidate: RegisteredIdentityEntry,
        editingCustomer: Customer?
    ): Boolean {
        if (editingCustomer == null) return false
        if (candidate.role.isStaffOrAdminRole) return false
        if (editingCustomer.id.isNotBlank() && candidate.recordId == editingCustomer.id) return true

        val editingUid = editingCustomer.googleUid.trim().ifBlank {
            when {
                editingCustomer.id.startsWith("portal_kredit_") ->
                    editingCustomer.id.removePrefix("portal_kredit_").trim()
                editingCustomer.id.startsWith("portal_hutang_") ->
                    editingCustomer.id.removePrefix("portal_hutang_").trim()
                else -> ""
            }
        }
        if (editingUid.isNotBlank()) {
            if (candidate.googleUid == editingUid) return true
            if (candidate.recordId == "portal_kredit_$editingUid" ||
                candidate.recordId == "portal_hutang_$editingUid" ||
                candidate.recordId == "portal_acc_$editingUid"
            ) {
                return true
            }
        }

        val editEmail = normalizeEmail(editingCustomer.googleEmail)
        val editNik = normalizeNik(editingCustomer.ktpNumber)
        val editName = normalizeName(editingCustomer.name)
        val editPhone = normalizePhone(editingCustomer.phone)

        // Portal account belonging to the customer being edited
        if (candidate.recordId.startsWith("portal_acc_")) {
            if (editEmail.isNotEmpty() && candidate.normalizedEmail == editEmail) return true
            if (editNik.isNotEmpty() && candidate.normalizedNik == editNik) return true
        }

        // Counterpart record in the opposite mode (KREDIT <-> HUTANG_PIUTANG)
        val isOppositeMode = candidate.customerAppMode != null &&
            candidate.customerAppMode != editingCustomer.appModeEnum()
        if (isOppositeMode) {
            if (editEmail.isNotEmpty() && candidate.normalizedEmail == editEmail) return true
            if (editNik.isNotEmpty() && candidate.normalizedNik == editNik) return true
            if (editName.isNotEmpty() &&
                editPhone.isNotEmpty() &&
                candidate.normalizedName == editName &&
                candidate.normalizedPhone == editPhone
            ) {
                return true
            }
        }

        return false
    }

    /**
     * Validates customer form inputs (Nama, NIK, Nomor HP, Email) against all registered
     * identities for both Tahap 1 (Pelanggan / Debitur) and Tahap 2 (Super User Utama,
     * Super User, User, Kolektor).
     */
    fun validateCustomerInput(
        name: String,
        ktpNumber: String,
        phone: String,
        email: String,
        registeredIdentities: List<RegisteredIdentityEntry>,
        editingCustomer: Customer? = null
    ): CustomerIdentityValidationResult {
        val normName = normalizeName(name)
        val normNik = normalizeNik(ktpNumber)
        val normPhone = normalizePhone(phone)
        val normEmail = normalizeEmail(email)
        val normNameAsEmail = normalizeEmail(name)

        val activeCandidates = registeredIdentities
            .filterNot { isSameCustomerEntity(it, editingCustomer) }
            .sortedBy { it.role.priority }

        val nameConflict = if (normName.isNotEmpty()) {
            val matched = activeCandidates.firstOrNull { entry ->
                (entry.normalizedName.isNotEmpty() && entry.normalizedName == normName) ||
                    (entry.normalizedSecondaryName.isNotEmpty() && entry.normalizedSecondaryName == normName) ||
                    (normNameAsEmail.isNotEmpty() && entry.normalizedEmail == normNameAsEmail)
            }
            matched?.let { buildConflict(ConflictIdentityField.NAME, name.trim(), it) }
        } else null

        val nikConflict = if (normNik.isNotEmpty()) {
            val matched = activeCandidates.firstOrNull { entry ->
                entry.normalizedNik.isNotEmpty() && entry.normalizedNik == normNik
            }
            matched?.let { buildConflict(ConflictIdentityField.NIK, normNik, it) }
        } else null

        val phoneConflict = if (normPhone.isNotEmpty()) {
            val matched = activeCandidates.firstOrNull { entry ->
                (entry.normalizedPhone.isNotEmpty() && entry.normalizedPhone == normPhone) ||
                    (entry.normalizedSecondaryPhone.isNotEmpty() && entry.normalizedSecondaryPhone == normPhone)
            }
            matched?.let { buildConflict(ConflictIdentityField.PHONE, phone.trim(), it) }
        } else null

        val emailConflict = if (normEmail.isNotEmpty()) {
            val matched = activeCandidates.firstOrNull { entry ->
                entry.normalizedEmail.isNotEmpty() && entry.normalizedEmail == normEmail
            }
            matched?.let { buildConflict(ConflictIdentityField.EMAIL, email.trim(), it) }
        } else null

        return CustomerIdentityValidationResult(
            nameConflict = nameConflict,
            nikConflict = nikConflict,
            phoneConflict = phoneConflict,
            emailConflict = emailConflict
        )
    }

    private fun buildConflict(
        field: ConflictIdentityField,
        rawInputValue: String,
        matched: RegisteredIdentityEntry
    ): IdentityFieldConflict {
        val roleLabel = when (matched.role) {
            RegisteredIdentityRole.DEBITUR -> "Pelanggan (Debitur)"
            else -> matched.role.roleLabel
        }
        val holder = matched.displayName.trim()
            .ifBlank { matched.secondaryName.trim() }
            .ifBlank { matched.email.trim() }
        val holderSuffix = if (holder.isNotBlank() && !holder.equals(rawInputValue, ignoreCase = true)) {
            " ($holder)"
        } else ""

        val shortText = if (matched.role.isStaffOrAdminRole) {
            "Tidak diperbolehkan: ${field.labelId} sudah terdaftar sebagai $roleLabel$holderSuffix."
        } else {
            "Tidak diperbolehkan sama: ${field.labelId} sudah mendaftar sebagai $roleLabel$holderSuffix."
        }

        val fullText = if (matched.role.isStaffOrAdminRole) {
            "${field.labelId} \"$rawInputValue\" tidak diperbolehkan karena sudah terdaftar sebagai $roleLabel$holderSuffix."
        } else {
            "${field.labelId} \"$rawInputValue\" tidak diperbolehkan sama karena sudah mendaftar sebagai $roleLabel$holderSuffix."
        }

        return IdentityFieldConflict(
            field = field,
            inputValue = rawInputValue,
            matchedRole = matched.role,
            matchedHolderName = holder,
            shortNotification = shortText,
            fullNotification = fullText
        )
    }
}
