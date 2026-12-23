package com.bukukredit.bukukredit.data.model

/**
 * Pure, fail-closed Multi-Tenant & Dynamic Multi-Regional (Custom Wilayah) Data Isolation Engine for BukuKredit.
 *
 * Isolation Guarantees:
 * - SUPER_USER: sees ALL customers, products, credits, payments, daily remittances, Users, and Kolektors
 *   across all regions (any custom Wilayah created by Super User & Belum Diatur).
 *   Supports optional filter: null (all), "SUPER_USER", "<userId>", "COLLECTOR:<collectorId>",
 *   or "REGION:<regionCode | UNASSIGNED>".
 * - USER: FAIL-CLOSED on [actorAccountId] and permitted region set [actorAllowedRegionCodes].
 *   - If assigned to 1 or more regions: sees ONLY data in those permitted regions (own records OR
 *     records allocated by Super User to those regions), NEVER sees records from unpermitted regions.
 *     If permitted 2+ regions, may optionally narrow view via "REGION:<permittedCode>".
 *   - If UNASSIGNED (empty): sees ONLY own records with empty regionCode (cannot see data already divided into any region).
 *   - Sees ONLY Kolektors under them (with overlapping/matching regions if regions are assigned).
 *   - Sees ONLY own daily remittances + daily remittances from their own Kolektors within permitted regions.
 * - COLEKTOR: FAIL-CLOSED on [actorAccountId], [parentAccountId], and effective permitted region set.
 *   - If assigned to 1 or more regions (or inherits parent User's regions when enabled): sees ONLY
 *     credits/customers/products in those exact regions (unassigned collector or explicitly assigned
 *     to this collector), NEVER sees records from unpermitted regions.
 *     If permitted 2+ regions, may optionally narrow view via "REGION:<permittedCode>".
 *   - Sees ONLY payments recorded by THIS collector and ONLY own daily remittances.
 *   - Sees ZERO staff accounts.
 */
object TenantIsolationEngine {

    const val COLLECTOR_FILTER_PREFIX = "COLLECTOR:"
    const val REGION_FILTER_PREFIX = "REGION:"
    const val UNASSIGNED_FILTER_TOKEN = "UNASSIGNED"

    data class ScopedTenantData(
        val customers: List<Customer>,
        val products: List<ProductItem>,
        val credits: List<CreditContract>,
        val payments: List<CashflowEntry>,
        val dailyRemittances: List<DailyRemittance> = emptyList(),
        val exposedAllStaffAccounts: List<StaffAccount>,
        val visibleStaffAccounts: List<StaffAccount>,
        val ownerNamesByAccountId: Map<String, String>,
        val parentUserDisplayName: String,
        val activeFilterId: String?,
        val activeRegionCode: String = RegionCatalog.UNASSIGNED_CODE,
        val activeAllowedRegionCodes: List<String> = emptyList()
    )

    fun collectorFilterKey(collectorId: String): String = "$COLLECTOR_FILTER_PREFIX$collectorId"

    fun regionFilterKey(regionCode: String): String {
        val norm = RegionCatalog.normalizeCode(regionCode)
        return if (norm.isEmpty()) {
            "$REGION_FILTER_PREFIX$UNASSIGNED_FILTER_TOKEN"
        } else {
            "$REGION_FILTER_PREFIX$norm"
        }
    }

    /**
     * Returns null when [filterId] is not a region filter; returns "" for UNASSIGNED;
     * returns the normalized regionCode string for a specific region.
     */
    fun parseRegionFilterCode(filterId: String?): String? {
        if (filterId.isNullOrBlank() || !filterId.startsWith(REGION_FILTER_PREFIX)) return null
        val raw = filterId.removePrefix(REGION_FILTER_PREFIX).trim()
        if (raw.isEmpty() || raw.equals(UNASSIGNED_FILTER_TOKEN, ignoreCase = true)) {
            return RegionCatalog.UNASSIGNED_CODE
        }
        return RegionCatalog.normalizeCode(raw)
    }

    fun matchesOwner(recordOwnerId: String, targetOwnerId: String): Boolean {
        if (targetOwnerId.isBlank()) return false
        if (targetOwnerId == StaffAuthConstants.SUPER_USER_ACCOUNT_ID) {
            return recordOwnerId.isBlank() || recordOwnerId == StaffAuthConstants.SUPER_USER_ACCOUNT_ID
        }
        return recordOwnerId == targetOwnerId
    }

    fun matchesCollectorPayment(
        payment: CashflowEntry,
        collectorId: String,
        collectorDisplayName: String
    ): Boolean {
        if (collectorId.isBlank()) return false
        if (payment.recordedByAccountId.isNotBlank()) {
            return payment.recordedByAccountId == collectorId
        }
        return collectorDisplayName.isNotBlank() &&
            payment.recordedByName.equals(collectorDisplayName, ignoreCase = true)
    }

    private fun isVisibleToUserWithRegions(
        recordOwnerId: String,
        recordRegionRaw: String,
        myAccountId: String,
        myRegionCodes: Set<String>,
        strictRegionIsolation: Boolean = true,
        allowSharedUnassigned: Boolean = false
    ): Boolean {
        val recordCode = RegionCatalog.normalizeCode(recordRegionRaw)
        val isOwnOrSuperUser = matchesOwner(recordOwnerId, myAccountId) ||
            matchesOwner(recordOwnerId, StaffAuthConstants.SUPER_USER_ACCOUNT_ID)
        return if (myRegionCodes.isNotEmpty()) {
            val matchesMyRegion = recordCode in myRegionCodes && isOwnOrSuperUser
            val matchesSharedPool = recordCode.isEmpty() && isOwnOrSuperUser &&
                (!strictRegionIsolation || allowSharedUnassigned)
            matchesMyRegion || matchesSharedPool
        } else {
            // Unassigned User cannot view data that Super User has already divided into any region
            if (recordCode.isNotEmpty()) return false
            matchesOwner(recordOwnerId, myAccountId) ||
                (allowSharedUnassigned && matchesOwner(recordOwnerId, StaffAuthConstants.SUPER_USER_ACCOUNT_ID))
        }
    }

    private fun isVisibleToCollectorWithRegions(
        recordOwnerId: String,
        recordRegionRaw: String,
        parentId: String,
        effectiveRegionCodes: Set<String>,
        strictRegionIsolation: Boolean = true,
        allowSharedUnassigned: Boolean = false
    ): Boolean {
        val ownerMatches = matchesOwner(recordOwnerId, parentId) ||
            ((effectiveRegionCodes.isNotEmpty() || allowSharedUnassigned) &&
                matchesOwner(recordOwnerId, StaffAuthConstants.SUPER_USER_ACCOUNT_ID))
        if (!ownerMatches) return false
        val recordCode = RegionCatalog.normalizeCode(recordRegionRaw)
        return if (effectiveRegionCodes.isNotEmpty()) {
            recordCode in effectiveRegionCodes ||
                (recordCode.isEmpty() && (!strictRegionIsolation || allowSharedUnassigned))
        } else {
            recordCode.isEmpty()
        }
    }

    fun filterForRole(
        role: WorkspaceRole,
        actorAccountId: String,
        actorDisplayName: String,
        parentAccountId: String,
        requestedFilterId: String?,
        allStaffAccounts: List<StaffAccount>,
        allCustomers: List<Customer>,
        allProducts: List<ProductItem>,
        allCredits: List<CreditContract>,
        allPayments: List<CashflowEntry>,
        allDailyRemittances: List<DailyRemittance> = emptyList(),
        actorRegionCode: String = RegionCatalog.UNASSIGNED_CODE,
        actorAllowedRegionCodes: List<String> = emptyList(),
        strictRegionIsolation: Boolean = true,
        kolektorFollowsParentRegion: Boolean = true,
        allowSharedUnassignedProducts: Boolean = false
    ): ScopedTenantData {
        val cleanActorId = actorAccountId.trim()
        val cleanParentId = parentAccountId.trim()
        val cleanFilter = requestedFilterId?.trim()?.takeIf { it.isNotBlank() }
        val explicitActorRegions = RegionCatalog.normalizeCodeList(actorAllowedRegionCodes, actorRegionCode)

        return when (role) {
            WorkspaceRole.SUPER_USER -> filterForSuperUser(
                cleanFilter = cleanFilter,
                allStaffAccounts = allStaffAccounts,
                allCustomers = allCustomers,
                allProducts = allProducts,
                allCredits = allCredits,
                allPayments = allPayments,
                allDailyRemittances = allDailyRemittances,
                strictRegionIsolation = strictRegionIsolation,
                kolektorFollowsParentRegion = kolektorFollowsParentRegion,
                allowSharedUnassignedProducts = allowSharedUnassignedProducts
            )

            WorkspaceRole.USER -> {
                val ownAccount = allStaffAccounts.find { it.id == cleanActorId }
                val resolvedRegions = if (explicitActorRegions.isNotEmpty()) {
                    explicitActorRegions
                } else {
                    ownAccount?.effectiveAllowedRegionCodes().orEmpty()
                }
                filterForUser(
                    myAccountId = cleanActorId,
                    myDisplayName = actorDisplayName.trim(),
                    myRegionCodes = resolvedRegions,
                    cleanFilter = cleanFilter,
                    allStaffAccounts = allStaffAccounts,
                    allCustomers = allCustomers,
                    allProducts = allProducts,
                    allCredits = allCredits,
                    allPayments = allPayments,
                    allDailyRemittances = allDailyRemittances,
                    strictRegionIsolation = strictRegionIsolation,
                    allowSharedUnassignedProducts = allowSharedUnassignedProducts
                )
            }

            WorkspaceRole.COLEKTOR -> {
                val ownAccount = allStaffAccounts.find { it.id == cleanActorId }
                val parentAccount = allStaffAccounts.find { it.id == cleanParentId }
                val ownRegions = ownAccount?.effectiveAllowedRegionCodes().orEmpty()
                val parentRegions = parentAccount?.effectiveAllowedRegionCodes().orEmpty()
                val resolvedRegions = when {
                    explicitActorRegions.isNotEmpty() -> explicitActorRegions
                    ownRegions.isNotEmpty() -> ownRegions
                    kolektorFollowsParentRegion && parentRegions.isNotEmpty() -> parentRegions
                    else -> emptyList()
                }
                filterForCollector(
                    myCollectorId = cleanActorId,
                    myDisplayName = actorDisplayName.trim(),
                    parentId = cleanParentId,
                    effectiveRegionCodes = resolvedRegions,
                    cleanFilter = cleanFilter,
                    allStaffAccounts = allStaffAccounts,
                    allCustomers = allCustomers,
                    allProducts = allProducts,
                    allCredits = allCredits,
                    allPayments = allPayments,
                    allDailyRemittances = allDailyRemittances,
                    strictRegionIsolation = strictRegionIsolation,
                    allowSharedUnassignedProducts = allowSharedUnassignedProducts
                )
            }
        }
    }

    private fun filterForSuperUser(
        cleanFilter: String?,
        allStaffAccounts: List<StaffAccount>,
        allCustomers: List<Customer>,
        allProducts: List<ProductItem>,
        allCredits: List<CreditContract>,
        allPayments: List<CashflowEntry>,
        allDailyRemittances: List<DailyRemittance>,
        strictRegionIsolation: Boolean = true,
        kolektorFollowsParentRegion: Boolean = true,
        allowSharedUnassignedProducts: Boolean = false
    ): ScopedTenantData {
        val ownerMap = buildMap {
            put(StaffAuthConstants.SUPER_USER_ACCOUNT_ID, "Super User")
            put("", "Super User")
            allStaffAccounts.forEach { acc ->
                put(acc.id, acc.displayName.ifBlank { acc.username })
            }
        }

        if (cleanFilter == null) {
            return ScopedTenantData(
                customers = allCustomers,
                products = allProducts,
                credits = allCredits,
                payments = allPayments,
                dailyRemittances = allDailyRemittances,
                exposedAllStaffAccounts = allStaffAccounts,
                visibleStaffAccounts = allStaffAccounts,
                ownerNamesByAccountId = ownerMap,
                parentUserDisplayName = "",
                activeFilterId = null,
                activeRegionCode = RegionCatalog.UNASSIGNED_CODE,
                activeAllowedRegionCodes = emptyList()
            )
        }

        // Dynamic Region filter for Super User (any custom Wilayah or Belum Diatur)
        val regionFilterCode = parseRegionFilterCode(cleanFilter)
        if (regionFilterCode != null) {
            return ScopedTenantData(
                customers = allCustomers.filter { RegionCatalog.normalizeCode(it.regionCode) == regionFilterCode },
                products = allProducts.filter { RegionCatalog.normalizeCode(it.regionCode) == regionFilterCode },
                credits = allCredits.filter { RegionCatalog.normalizeCode(it.regionCode) == regionFilterCode },
                payments = allPayments.filter { RegionCatalog.normalizeCode(it.regionCode) == regionFilterCode },
                dailyRemittances = allDailyRemittances.filter { RegionCatalog.normalizeCode(it.regionCode) == regionFilterCode },
                exposedAllStaffAccounts = allStaffAccounts,
                visibleStaffAccounts = allStaffAccounts.filter { it.hasRegionAccess(regionFilterCode) },
                ownerNamesByAccountId = ownerMap,
                parentUserDisplayName = "",
                activeFilterId = cleanFilter,
                activeRegionCode = regionFilterCode,
                activeAllowedRegionCodes = if (regionFilterCode.isNotEmpty()) listOf(regionFilterCode) else emptyList()
            )
        }

        if (cleanFilter.startsWith(COLLECTOR_FILTER_PREFIX)) {
            val colId = cleanFilter.removePrefix(COLLECTOR_FILTER_PREFIX).trim()
            val colAcc = allStaffAccounts.find {
                it.id == colId && it.roleEnum() == WorkspaceRole.COLEKTOR
            }
            if (colAcc == null) {
                return ScopedTenantData(
                    customers = allCustomers,
                    products = allProducts,
                    credits = allCredits,
                    payments = allPayments,
                    dailyRemittances = allDailyRemittances,
                    exposedAllStaffAccounts = allStaffAccounts,
                    visibleStaffAccounts = allStaffAccounts,
                    ownerNamesByAccountId = ownerMap,
                    parentUserDisplayName = "",
                    activeFilterId = null,
                    activeRegionCode = RegionCatalog.UNASSIGNED_CODE,
                    activeAllowedRegionCodes = emptyList()
                )
            }
            val parentId = colAcc.parentAccountId.ifBlank { StaffAuthConstants.SUPER_USER_ACCOUNT_ID }
            val parentRegions = allStaffAccounts.find { it.id == parentId }?.effectiveAllowedRegionCodes().orEmpty()
            val colRegions = colAcc.effectiveAllowedRegionCodes()
            val effectiveRegions = when {
                colRegions.isNotEmpty() -> colRegions
                kolektorFollowsParentRegion -> parentRegions
                else -> emptyList()
            }
            val effectiveRegionSet = effectiveRegions.toSet()

            val parentCredits = allCredits.filter {
                isVisibleToCollectorWithRegions(
                    it.ownerAccountId, it.regionCode, parentId, effectiveRegionSet,
                    strictRegionIsolation = strictRegionIsolation
                )
            }
            val scopedCredits = parentCredits.filter {
                it.assignedCollectorId.isBlank() || it.assignedCollectorId == colAcc.id
            }
            val scopedCustomers = filterCustomersForCollectorScope(
                parentCustomers = allCustomers.filter {
                    isVisibleToCollectorWithRegions(
                        it.ownerAccountId, it.regionCode, parentId, effectiveRegionSet,
                        strictRegionIsolation = strictRegionIsolation
                    )
                },
                parentCredits = parentCredits,
                collectorCredits = scopedCredits
            )
            val scopedProducts = allProducts.filter {
                isVisibleToCollectorWithRegions(
                    it.ownerAccountId, it.regionCode, parentId, effectiveRegionSet,
                    strictRegionIsolation = strictRegionIsolation,
                    allowSharedUnassigned = allowSharedUnassignedProducts
                )
            }
            val scopedPayments = allPayments.filter {
                matchesCollectorPayment(it, colAcc.id, colAcc.displayName) &&
                    (effectiveRegionSet.isEmpty() || RegionCatalog.normalizeCode(it.regionCode) in effectiveRegionSet)
            }
            val scopedRemittances = allDailyRemittances.filter { it.senderAccountId == colAcc.id }
            return ScopedTenantData(
                customers = scopedCustomers,
                products = scopedProducts,
                credits = scopedCredits,
                payments = scopedPayments,
                dailyRemittances = scopedRemittances,
                exposedAllStaffAccounts = allStaffAccounts,
                visibleStaffAccounts = allStaffAccounts,
                ownerNamesByAccountId = ownerMap,
                parentUserDisplayName = "",
                activeFilterId = cleanFilter,
                activeRegionCode = effectiveRegions.firstOrNull().orEmpty(),
                activeAllowedRegionCodes = effectiveRegions
            )
        }

        // Filter by specific User or Super User account ID
        val selectedUser = allStaffAccounts.find { it.id == cleanFilter }
        val selectedUserRegions = selectedUser?.effectiveAllowedRegionCodes().orEmpty()
        val selectedUserRegionSet = selectedUserRegions.toSet()
        return ScopedTenantData(
            customers = allCustomers.filter {
                if (selectedUser != null && selectedUserRegionSet.isNotEmpty()) {
                    isVisibleToUserWithRegions(it.ownerAccountId, it.regionCode, cleanFilter, selectedUserRegionSet)
                } else {
                    matchesOwner(it.ownerAccountId, cleanFilter)
                }
            },
            products = allProducts.filter {
                if (selectedUser != null && selectedUserRegionSet.isNotEmpty()) {
                    isVisibleToUserWithRegions(
                        it.ownerAccountId, it.regionCode, cleanFilter, selectedUserRegionSet,
                        allowSharedUnassigned = allowSharedUnassignedProducts
                    )
                } else {
                    matchesOwner(it.ownerAccountId, cleanFilter)
                }
            },
            credits = allCredits.filter {
                if (selectedUser != null && selectedUserRegionSet.isNotEmpty()) {
                    isVisibleToUserWithRegions(it.ownerAccountId, it.regionCode, cleanFilter, selectedUserRegionSet)
                } else {
                    matchesOwner(it.ownerAccountId, cleanFilter)
                }
            },
            payments = allPayments.filter {
                if (selectedUser != null && selectedUserRegionSet.isNotEmpty()) {
                    isVisibleToUserWithRegions(it.ownerAccountId, it.regionCode, cleanFilter, selectedUserRegionSet)
                } else {
                    matchesOwner(it.ownerAccountId, cleanFilter)
                }
            },
            dailyRemittances = allDailyRemittances.filter {
                it.senderAccountId == cleanFilter || matchesOwner(it.ownerAccountId, cleanFilter)
            },
            exposedAllStaffAccounts = allStaffAccounts,
            visibleStaffAccounts = allStaffAccounts,
            ownerNamesByAccountId = ownerMap,
            parentUserDisplayName = "",
            activeFilterId = cleanFilter,
            activeRegionCode = selectedUserRegions.firstOrNull().orEmpty(),
            activeAllowedRegionCodes = selectedUserRegions
        )
    }

    private fun filterForUser(
        myAccountId: String,
        myDisplayName: String,
        myRegionCodes: List<String>,
        cleanFilter: String?,
        allStaffAccounts: List<StaffAccount>,
        allCustomers: List<Customer>,
        allProducts: List<ProductItem>,
        allCredits: List<CreditContract>,
        allPayments: List<CashflowEntry>,
        allDailyRemittances: List<DailyRemittance>,
        strictRegionIsolation: Boolean = true,
        allowSharedUnassignedProducts: Boolean = false
    ): ScopedTenantData {
        // FAIL-CLOSED: if user account ID is missing, return ZERO records
        if (myAccountId.isBlank()) {
            return emptyScopedData()
        }

        val myRegionSet = myRegionCodes.toSet()
        val myPrimaryRegion = myRegionCodes.firstOrNull().orEmpty()

        val myCollectors = allStaffAccounts.filter {
            val colCodes = it.effectiveAllowedRegionCodes()
            it.roleEnum() == WorkspaceRole.COLEKTOR &&
                it.parentAccountId == myAccountId &&
                (myRegionSet.isEmpty() || colCodes.isEmpty() || colCodes.any { code -> code in myRegionSet })
        }
        val myCollectorIds = myCollectors.map { it.id }.toSet()
        val myOwnerMap = buildMap {
            put(myAccountId, myDisplayName.ifBlank { "Saya" })
            myCollectors.forEach { col ->
                put(col.id, col.displayName.ifBlank { col.username })
            }
        }

        // If User has 2+ permitted regions and selected a specific REGION: filter within their permitted list
        val requestedRegionCode = parseRegionFilterCode(cleanFilter)
        val effectiveFilterRegionSet = if (
            requestedRegionCode != null &&
            requestedRegionCode.isNotEmpty() &&
            requestedRegionCode in myRegionSet
        ) {
            setOf(requestedRegionCode)
        } else {
            myRegionSet
        }
        val activeRegionFilterApplied = effectiveFilterRegionSet.size == 1 &&
            myRegionSet.size > 1 &&
            requestedRegionCode != null &&
            requestedRegionCode in myRegionSet

        val myCustomers = allCustomers.filter {
            isVisibleToUserWithRegions(
                it.ownerAccountId, it.regionCode, myAccountId, effectiveFilterRegionSet,
                strictRegionIsolation = strictRegionIsolation
            )
        }
        val myProducts = allProducts.filter {
            isVisibleToUserWithRegions(
                it.ownerAccountId, it.regionCode, myAccountId, effectiveFilterRegionSet,
                strictRegionIsolation = strictRegionIsolation,
                allowSharedUnassigned = allowSharedUnassignedProducts
            )
        }
        val myCredits = allCredits.filter {
            isVisibleToUserWithRegions(
                it.ownerAccountId, it.regionCode, myAccountId, effectiveFilterRegionSet,
                strictRegionIsolation = strictRegionIsolation
            )
        }
        val myPayments = allPayments.filter {
            isVisibleToUserWithRegions(
                it.ownerAccountId, it.regionCode, myAccountId, effectiveFilterRegionSet,
                strictRegionIsolation = strictRegionIsolation
            )
        }
        // User sees ONLY own remittances (and remittances submitted by their own Kolektors)
        val myRemittances = allDailyRemittances.filter { rem ->
            val remCode = RegionCatalog.normalizeCode(rem.regionCode)
            (rem.senderAccountId == myAccountId || rem.senderAccountId in myCollectorIds) &&
                (effectiveFilterRegionSet.isEmpty() || remCode.isEmpty() || remCode in effectiveFilterRegionSet)
        }

        // Allow User to optionally filter their own view by ONE of THEIR OWN Kolektors
        if (cleanFilter != null && cleanFilter.startsWith(COLLECTOR_FILTER_PREFIX)) {
            val colId = cleanFilter.removePrefix(COLLECTOR_FILTER_PREFIX).trim()
            val ownedCollector = myCollectors.find { it.id == colId }
            if (ownedCollector != null) {
                val colCredits = myCredits.filter {
                    it.assignedCollectorId.isBlank() || it.assignedCollectorId == ownedCollector.id
                }
                val colCustomers = filterCustomersForCollectorScope(
                    parentCustomers = myCustomers,
                    parentCredits = myCredits,
                    collectorCredits = colCredits
                )
                val colPayments = myPayments.filter {
                    matchesCollectorPayment(it, ownedCollector.id, ownedCollector.displayName)
                }
                val colRemittances = myRemittances.filter { it.senderAccountId == ownedCollector.id }
                return ScopedTenantData(
                    customers = colCustomers,
                    products = myProducts,
                    credits = colCredits,
                    payments = colPayments,
                    dailyRemittances = colRemittances,
                    exposedAllStaffAccounts = emptyList(),
                    visibleStaffAccounts = myCollectors,
                    ownerNamesByAccountId = myOwnerMap,
                    parentUserDisplayName = "",
                    activeFilterId = cleanFilter,
                    activeRegionCode = myPrimaryRegion,
                    activeAllowedRegionCodes = myRegionCodes
                )
            }
        }

        return ScopedTenantData(
            customers = myCustomers,
            products = myProducts,
            credits = myCredits,
            payments = myPayments,
            dailyRemittances = myRemittances,
            exposedAllStaffAccounts = emptyList(),
            visibleStaffAccounts = myCollectors,
            ownerNamesByAccountId = myOwnerMap,
            parentUserDisplayName = "",
            activeFilterId = if (activeRegionFilterApplied) cleanFilter else null,
            activeRegionCode = if (activeRegionFilterApplied) requestedRegionCode.orEmpty() else myPrimaryRegion,
            activeAllowedRegionCodes = myRegionCodes
        )
    }

    private fun filterForCollector(
        myCollectorId: String,
        myDisplayName: String,
        parentId: String,
        effectiveRegionCodes: List<String>,
        cleanFilter: String?,
        allStaffAccounts: List<StaffAccount>,
        allCustomers: List<Customer>,
        allProducts: List<ProductItem>,
        allCredits: List<CreditContract>,
        allPayments: List<CashflowEntry>,
        allDailyRemittances: List<DailyRemittance>,
        strictRegionIsolation: Boolean = true,
        allowSharedUnassignedProducts: Boolean = false
    ): ScopedTenantData {
        // FAIL-CLOSED: collector MUST have both their own ID and a valid parent User ID
        if (myCollectorId.isBlank() || parentId.isBlank()) {
            return emptyScopedData()
        }

        val effectiveRegionSet = effectiveRegionCodes.toSet()
        val primaryRegion = effectiveRegionCodes.firstOrNull().orEmpty()

        // If Kolektor has 2+ permitted regions and selected a specific REGION: filter within their permitted list
        val requestedRegionCode = parseRegionFilterCode(cleanFilter)
        val appliedRegionSet = if (
            requestedRegionCode != null &&
            requestedRegionCode.isNotEmpty() &&
            requestedRegionCode in effectiveRegionSet
        ) {
            setOf(requestedRegionCode)
        } else {
            effectiveRegionSet
        }
        val activeRegionFilterApplied = appliedRegionSet.size == 1 &&
            effectiveRegionSet.size > 1 &&
            requestedRegionCode != null &&
            requestedRegionCode in effectiveRegionSet

        val parentName = if (parentId == StaffAuthConstants.SUPER_USER_ACCOUNT_ID) {
            "Super User"
        } else {
            allStaffAccounts.find { it.id == parentId }?.let {
                it.displayName.ifBlank { it.username }
            } ?: "User Induk"
        }

        val parentCustomers = allCustomers.filter {
            isVisibleToCollectorWithRegions(
                it.ownerAccountId, it.regionCode, parentId, appliedRegionSet,
                strictRegionIsolation = strictRegionIsolation
            )
        }
        val parentProducts = allProducts.filter {
            isVisibleToCollectorWithRegions(
                it.ownerAccountId, it.regionCode, parentId, appliedRegionSet,
                strictRegionIsolation = strictRegionIsolation,
                allowSharedUnassigned = allowSharedUnassignedProducts
            )
        }
        val parentCredits = allCredits.filter {
            isVisibleToCollectorWithRegions(
                it.ownerAccountId, it.regionCode, parentId, appliedRegionSet,
                strictRegionIsolation = strictRegionIsolation
            )
        }
        val parentPayments = allPayments.filter {
            isVisibleToCollectorWithRegions(
                it.ownerAccountId, it.regionCode, parentId, appliedRegionSet,
                strictRegionIsolation = strictRegionIsolation
            )
        }

        // Collector sees only credits unassigned (shared under parent/region) OR explicitly assigned to this collector
        val myCredits = parentCredits.filter {
            it.assignedCollectorId.isBlank() || it.assignedCollectorId == myCollectorId
        }
        val myCustomers = filterCustomersForCollectorScope(
            parentCustomers = parentCustomers,
            parentCredits = parentCredits,
            collectorCredits = myCredits
        )
        // Collector sees ONLY their own collected payments (strict isolation from other collectors)
        val myPayments = parentPayments.filter {
            matchesCollectorPayment(it, myCollectorId, myDisplayName)
        }
        // Collector sees ONLY their own daily remittances
        val myRemittances = allDailyRemittances.filter { rem ->
            val remCode = RegionCatalog.normalizeCode(rem.regionCode)
            rem.senderAccountId == myCollectorId &&
                (appliedRegionSet.isEmpty() || remCode.isEmpty() || remCode in appliedRegionSet)
        }

        return ScopedTenantData(
            customers = myCustomers,
            products = parentProducts,
            credits = myCredits,
            payments = myPayments,
            dailyRemittances = myRemittances,
            exposedAllStaffAccounts = emptyList(),
            visibleStaffAccounts = emptyList(),
            ownerNamesByAccountId = mapOf(myCollectorId to myDisplayName.ifBlank { "Kolektor" }),
            parentUserDisplayName = parentName,
            activeFilterId = if (activeRegionFilterApplied) cleanFilter else null,
            activeRegionCode = if (activeRegionFilterApplied) requestedRegionCode.orEmpty() else primaryRegion,
            activeAllowedRegionCodes = effectiveRegionCodes
        )
    }

    private fun filterCustomersForCollectorScope(
        parentCustomers: List<Customer>,
        parentCredits: List<CreditContract>,
        collectorCredits: List<CreditContract>
    ): List<Customer> {
        val customersWithAnyParentCredit = parentCredits.map { it.customerId }.toSet()
        val customersVisibleInCollectorCredits = collectorCredits.map { it.customerId }.toSet()
        return parentCustomers.filter { customer ->
            customer.id !in customersWithAnyParentCredit || customer.id in customersVisibleInCollectorCredits
        }
    }

    private fun emptyScopedData(): ScopedTenantData = ScopedTenantData(
        customers = emptyList(),
        products = emptyList(),
        credits = emptyList(),
        payments = emptyList(),
        dailyRemittances = emptyList(),
        exposedAllStaffAccounts = emptyList(),
        visibleStaffAccounts = emptyList(),
        ownerNamesByAccountId = emptyMap(),
        parentUserDisplayName = "",
        activeFilterId = null,
        activeRegionCode = RegionCatalog.UNASSIGNED_CODE,
        activeAllowedRegionCodes = emptyList()
    )
}
