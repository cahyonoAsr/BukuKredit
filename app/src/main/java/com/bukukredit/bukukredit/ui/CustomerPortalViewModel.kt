package com.bukukredit.bukukredit.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bukukredit.bukukredit.data.firebase.CustomerPortalRepository
import com.bukukredit.bukukredit.data.firebase.LinkedCustomersSnapshot
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.CustomerLimitSummary
import com.bukukredit.bukukredit.data.model.CustomerPortalAccount
import com.bukukredit.bukukredit.data.model.CustomerPortalStatus
import com.bukukredit.bukukredit.data.model.CustomerProfileChangeRequest
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.OnlineApplicationStatus
import com.bukukredit.bukukredit.data.model.OnlineCreditApplication
import com.bukukredit.bukukredit.data.model.OnlineStoreDirectoryEntry
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CustomerPortalUiState(
    val isLoading: Boolean = true,
    val googleUid: String = "",
    val googleEmail: String = "",
    val account: CustomerPortalAccount? = null,
    val publishedStores: List<OnlineStoreDirectoryEntry> = emptyList(),
    val connectedStore: OnlineStoreDirectoryEntry? = null,
    val linkedCustomer: Customer? = null,
    val storeProducts: List<ProductItem> = emptyList(),
    val storeRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    val contracts: List<CreditContract> = emptyList(),
    val payments: List<CashflowEntry> = emptyList(),
    val applications: List<OnlineCreditApplication> = emptyList(),
    val profileChangeRequests: List<CustomerProfileChangeRequest> = emptyList(),
    val limitSummary: CustomerLimitSummary = CustomerLimitSummary(),
    val isBusy: Boolean = false,
    val isAccountRemovedFromStoreData: Boolean = false,
    val removedCustomerName: String = "",
    val removedStoreName: String = "",
    val isOperatorPreview: Boolean = false,
    val isPreviewCustomerOnline: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerPortalViewModel(
    private val repository: CustomerPortalRepository,
    private val googleUid: String,
    private val googleEmail: String,
    private val previewWorkspaceId: String = "",
    private val previewCustomer: Customer? = null
) : ViewModel() {

    private val isOperatorPreviewMode = previewWorkspaceId.isNotBlank() && previewCustomer != null
    private val emailLower = googleEmail.trim().lowercase()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    fun postMessage(msg: String) {
        _message.value = msg
    }

    private val _lastKnownActiveAccount = MutableStateFlow<CustomerPortalAccount?>(null)

    private val storesFlow = repository.observePublishedStores().onStart { emit(emptyList()) }
    private val accountFlow = if (isOperatorPreviewMode) {
        flowOf<CustomerPortalAccount?>(null)
    } else {
        repository.observeCustomerPortalAccount(googleUid).onEach { acc ->
            if (acc != null && acc.portalStatusEnum() != CustomerPortalStatus.REMOVED) {
                _lastKnownActiveAccount.value = acc
            }
        }
    }
    private val _selectedRegistrationStoreId = MutableStateFlow("")

    fun selectRegistrationStore(workspaceId: String) {
        if (_selectedRegistrationStoreId.value != workspaceId) {
            _selectedRegistrationStoreId.value = workspaceId
        }
    }

    val registrationStoreRegions: StateFlow<List<RegionItem>> = _selectedRegistrationStoreId
        .flatMapLatest { wsId ->
            if (wsId.isBlank()) flowOf(RegionCatalog.defaultRegions)
            else repository.observeStoreRegions(wsId).onStart { emit(RegionCatalog.defaultRegions) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0L),
            initialValue = RegionCatalog.defaultRegions
        )

    private val workspaceDataFlow = accountFlow.flatMapLatest { acc ->
        val wsId = acc?.workspaceId.orEmpty()
        if (wsId.isBlank() || acc?.portalStatusEnum() == CustomerPortalStatus.REMOVED) {
            flowOf(WorkspacePortalBundle())
        } else {
            val coreFlow = combine(
                repository.observeStoreCatalogProducts(wsId).onStart { emit(emptyList()) },
                repository.observeLinkedCustomerRecordsWithMeta(wsId, emailLower)
                    .onStart { emit(LinkedCustomersSnapshot(emptyList(), isServerConfirmed = false)) },
                repository.observeCustomerContracts(wsId, emailLower).onStart { emit(emptyList()) },
                repository.observeCustomerPayments(wsId, emailLower).onStart { emit(emptyList()) },
                repository.observeCustomerApplications(wsId, googleUid).onStart { emit(emptyList()) }
            ) { products, customerSnap, contracts, payments, apps ->
                val customers = customerSnap.customers
                WorkspacePortalBundle(
                    products = products,
                    linkedCustomer = customers.firstOrNull { it.id == acc?.linkedCustomerId } ?: customers.firstOrNull(),
                    linkedCustomers = customers,
                    linkedCustomersServerConfirmed = customerSnap.isServerConfirmed,
                    contracts = contracts,
                    payments = payments,
                    applications = apps
                )
            }
            combine(
                coreFlow,
                repository.observeStoreRegions(wsId).onStart { emit(RegionCatalog.defaultRegions) },
                repository.observeCustomerProfileChangeRequests(wsId, googleUid).onStart { emit(emptyList()) }
            ) { bundle, regions, changeRequests ->
                bundle.copy(
                    regions = regions,
                    profileChangeRequests = changeRequests
                )
            }
        }
    }

    private val operatorPreviewUiStateFlow = if (!isOperatorPreviewMode || previewCustomer == null) {
        flowOf<CustomerPortalUiState?>(null)
    } else {
        val wsId = previewWorkspaceId
        val partA = combine(
            storesFlow,
            repository.observeWorkspacePortalAccounts(wsId).onStart { emit(emptyList()) },
            repository.observeWorkspaceCustomersAllModes(wsId).onStart { emit(emptyList()) },
            repository.observeStoreCatalogProducts(wsId).onStart { emit(emptyList()) },
            repository.observeStoreRegions(wsId).onStart { emit(RegionCatalog.defaultRegions) }
        ) { stores, portalAccounts, allCustomers, products, regions ->
            OperatorPreviewPartA(stores, portalAccounts, allCustomers, products, regions)
        }
        val partB = combine(
            repository.observeWorkspaceContractsAllModes(wsId).onStart { emit(emptyList()) },
            repository.observeWorkspacePaymentsAllModes(wsId).onStart { emit(emptyList()) },
            repository.observeWorkspaceOnlineApplications(wsId).onStart { emit(emptyList()) },
            repository.observeWorkspaceProfileChangeRequests(wsId).onStart { emit(emptyList()) },
            _isBusy
        ) { contracts, payments, apps, changeRequests, busy ->
            OperatorPreviewPartB(contracts, payments, apps, changeRequests, busy)
        }
        combine(partA, partB) { a, b ->
            val targetEmail = previewCustomer.googleEmail.trim().lowercase()
            val targetUid = previewCustomer.googleUid.trim().ifBlank {
                when {
                    previewCustomer.id.startsWith("portal_kredit_") -> previewCustomer.id.removePrefix("portal_kredit_").trim()
                    previewCustomer.id.startsWith("portal_hutang_") -> previewCustomer.id.removePrefix("portal_hutang_").trim()
                    else -> ""
                }
            }
            val targetKtp = com.bukukredit.bukukredit.data.model.FormatUtils.normalizeKtp(previewCustomer.ktpNumber)

            val matchedCustomers = a.allCustomers.filter { c ->
                c.id == previewCustomer.id ||
                    (targetUid.isNotBlank() && (c.googleUid == targetUid || c.id == "portal_kredit_$targetUid" || c.id == "portal_hutang_$targetUid")) ||
                    (targetEmail.isNotBlank() && c.googleEmail.equals(targetEmail, ignoreCase = true)) ||
                    (targetKtp.length >= 8 && com.bukukredit.bukukredit.data.model.FormatUtils.normalizeKtp(c.ktpNumber) == targetKtp)
            }.ifEmpty { listOf(previewCustomer) }

            val liveCustomer = matchedCustomers.firstOrNull { it.id == previewCustomer.id } ?: matchedCustomers.first()
            val matchedCustomerIds = matchedCustomers.map { it.id }.toSet()
            val allMatchedEmails = (matchedCustomers.map { it.googleEmail.trim().lowercase() } + targetEmail)
                .filter { it.isNotBlank() }.toSet()
            val allMatchedUids = (matchedCustomers.map { it.googleUid.trim() } + targetUid)
                .filter { it.isNotBlank() }.toSet()

            val matchedPortalAccount = a.portalAccounts.firstOrNull { acc ->
                acc.portalStatusEnum() != CustomerPortalStatus.REMOVED && (
                    acc.uid in allMatchedUids ||
                        (acc.linkedCustomerId.isNotBlank() && acc.linkedCustomerId in matchedCustomerIds) ||
                        (acc.email.isNotBlank() && acc.email.trim().lowercase() in allMatchedEmails)
                    )
            }
            val effectiveUids = buildSet {
                addAll(allMatchedUids)
                matchedPortalAccount?.uid?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            val effectiveEmails = buildSet {
                addAll(allMatchedEmails)
                matchedPortalAccount?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let { add(it) }
            }

            val isOnlineRegistered = matchedPortalAccount != null ||
                (liveCustomer.googleEmail.isNotBlank() && liveCustomer.onlinePortalEnabled)

            val connectedStore = a.stores.firstOrNull { it.workspaceId == wsId }
            val resolvedAccount = (matchedPortalAccount ?: CustomerPortalAccount(
                uid = effectiveUids.firstOrNull().orEmpty().ifBlank { "offline_${liveCustomer.id}" },
                email = effectiveEmails.firstOrNull().orEmpty(),
                workspaceId = wsId,
                storeCode = connectedStore?.storeCode.orEmpty(),
                storeName = connectedStore?.storeName.orEmpty().ifBlank { "Toko Aktif" },
                linkedCustomerId = liveCustomer.id,
                name = liveCustomer.name,
                ktpNumber = liveCustomer.ktpNumber,
                phone = liveCustomer.phone,
                address = liveCustomer.address,
                regionCode = liveCustomer.regionCode,
                notes = liveCustomer.notes,
                facePhotoBase64 = liveCustomer.facePhotoBase64,
                ktpPhotoBase64 = liveCustomer.ktpPhotoBase64,
                signatureBase64 = liveCustomer.signatureBase64,
                creditLimitRupiah = liveCustomer.creditLimitRupiah,
                portalStatus = CustomerPortalStatus.ACTIVE.name
            )).let { base ->
                val liveCode = connectedStore?.storeCode?.takeIf { it.isNotBlank() }
                val liveName = connectedStore?.storeName?.takeIf { it.isNotBlank() }
                base.copy(
                    storeCode = liveCode ?: base.storeCode,
                    storeName = liveName ?: base.storeName
                )
            }

            val customerContracts = b.contracts.filter { c ->
                c.customerId in matchedCustomerIds ||
                    (c.customerGoogleEmail.isNotBlank() && c.customerGoogleEmail.trim().lowercase() in effectiveEmails) ||
                    (c.customerGoogleUid.isNotBlank() && c.customerGoogleUid in effectiveUids)
            }
            val customerContractIds = customerContracts.map { it.id }.toSet()
            val customerPayments = b.payments.filter { p ->
                p.customerId in matchedCustomerIds ||
                    p.creditId in customerContractIds ||
                    (p.customerGoogleEmail.isNotBlank() && p.customerGoogleEmail.trim().lowercase() in effectiveEmails) ||
                    (p.customerGoogleUid.isNotBlank() && p.customerGoogleUid in effectiveUids)
            }
            val customerApplications = b.applications.filter { app ->
                (app.applicantUid.isNotBlank() && app.applicantUid in effectiveUids) ||
                    (app.applicantEmail.isNotBlank() && app.applicantEmail.trim().lowercase() in effectiveEmails) ||
                    (app.linkedCustomerId.isNotBlank() && app.linkedCustomerId in matchedCustomerIds)
            }
            val customerProfileRequests = b.profileChangeRequests.filter { req ->
                (req.customerUid.isNotBlank() && req.customerUid in effectiveUids) ||
                    (req.customerEmail.isNotBlank() && req.customerEmail.trim().lowercase() in effectiveEmails)
            }

            val maxLinkedLimit = matchedCustomers.maxOfOrNull { it.creditLimitRupiah } ?: 0L
            val effectiveTotalLimit = when {
                maxLinkedLimit > 0L -> maxLinkedLimit
                (matchedPortalAccount?.creditLimitRupiah ?: 0L) > 0L -> matchedPortalAccount!!.creditLimitRupiah
                isOnlineRegistered -> connectedStore?.defaultCustomerLimitRupiah ?: 0L
                else -> 0L
            }
            val activeContracts = customerContracts.filter { it.statusEnum() == CreditStatus.ACTIVE }
            val paidOffCount = customerContracts.count { it.statusEnum() == CreditStatus.PAID_OFF }
            val usedLimit = activeContracts.sumOf { it.remainingBalance.coerceAtLeast(0L) }
            val pendingApps = customerApplications.filter { it.statusEnum() == OnlineApplicationStatus.PENDING }
            val pendingRequested = pendingApps.sumOf { it.principalFinanced.coerceAtLeast(0L) }
            val availableLimit = (effectiveTotalLimit - usedLimit - pendingRequested).coerceAtLeast(0L)
            val totalPaid = customerPayments.sumOf { it.amount.coerceAtLeast(0L) }
            val nearestDue = activeContracts
                .map { it.nextDueDateMillis }
                .filter { it > 0L }
                .minOrNull() ?: 0L
            val overdueCount = activeContracts.count { it.dueUrgency() == DueUrgency.OVERDUE }

            CustomerPortalUiState(
                isLoading = false,
                googleUid = resolvedAccount.uid,
                googleEmail = resolvedAccount.email,
                account = resolvedAccount,
                publishedStores = a.stores,
                connectedStore = connectedStore,
                linkedCustomer = liveCustomer,
                storeProducts = a.products,
                storeRegions = a.regions,
                contracts = customerContracts,
                payments = customerPayments,
                applications = customerApplications,
                profileChangeRequests = customerProfileRequests,
                limitSummary = CustomerLimitSummary(
                    totalLimitRupiah = effectiveTotalLimit,
                    usedLimitRupiah = usedLimit,
                    pendingRequestedRupiah = pendingRequested,
                    availableLimitRupiah = availableLimit,
                    activeContractsCount = activeContracts.size,
                    paidOffContractsCount = paidOffCount,
                    totalRemainingBillsRupiah = usedLimit,
                    totalPaidRupiah = totalPaid,
                    nearestDueDateMillis = nearestDue,
                    overdueCount = overdueCount,
                    pendingApplicationsCount = pendingApps.size
                ),
                isBusy = b.busy,
                isAccountRemovedFromStoreData = false,
                isOperatorPreview = true,
                isPreviewCustomerOnline = isOnlineRegistered
            )
        }
    }

    val uiState: StateFlow<CustomerPortalUiState> = if (isOperatorPreviewMode) {
        operatorPreviewUiStateFlow.flatMapLatest { state ->
            flowOf(
                state ?: CustomerPortalUiState(
                    isLoading = true,
                    googleUid = googleUid,
                    googleEmail = previewCustomer?.googleEmail.orEmpty(),
                    isOperatorPreview = true
                )
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0L),
            initialValue = CustomerPortalUiState(
                isLoading = true,
                googleUid = googleUid,
                googleEmail = previewCustomer?.googleEmail.orEmpty(),
                isOperatorPreview = true
            )
        )
    } else {
        combine(
            accountFlow,
            storesFlow,
            workspaceDataFlow,
            _isBusy,
            _lastKnownActiveAccount
        ) { account, stores, bundle, busy, lastKnownActive ->
            val connectedStore = account?.let { acc ->
                stores.firstOrNull { it.workspaceId == acc.workspaceId }
            }
            val markedRemoved = account?.portalStatusEnum() == CustomerPortalStatus.REMOVED
            val hardDeletedWhileActive = lastKnownActive != null && account == null && !busy
            val customerRecordDeletedOnServer = account != null &&
                !busy &&
                bundle.linkedCustomersServerConfirmed &&
                bundle.linkedCustomers.isEmpty()
            val isRemoved = markedRemoved || hardDeletedWhileActive || customerRecordDeletedOnServer
            val noticeSourceAccount = account ?: lastKnownActive

            val maxLinkedCustomerLimit = bundle.linkedCustomers.maxOfOrNull { it.creditLimitRupiah } ?: 0L
            val effectiveTotalLimit = when {
                maxLinkedCustomerLimit > 0L -> maxLinkedCustomerLimit
                (bundle.linkedCustomer?.creditLimitRupiah ?: 0L) > 0L -> bundle.linkedCustomer!!.creditLimitRupiah
                (account?.creditLimitRupiah ?: 0L) > 0L -> account!!.creditLimitRupiah
                account != null -> connectedStore?.defaultCustomerLimitRupiah ?: 0L
                else -> 0L
            }
            val activeContracts = bundle.contracts.filter { it.statusEnum() == CreditStatus.ACTIVE }
            val paidOffCount = bundle.contracts.count { it.statusEnum() == CreditStatus.PAID_OFF }
            val usedLimit = activeContracts.sumOf { it.remainingBalance.coerceAtLeast(0L) }
            val pendingApps = bundle.applications.filter { it.statusEnum() == OnlineApplicationStatus.PENDING }
            val pendingRequested = pendingApps.sumOf { it.principalFinanced.coerceAtLeast(0L) }
            val availableLimit = (effectiveTotalLimit - usedLimit - pendingRequested).coerceAtLeast(0L)
            val totalPaid = bundle.payments.sumOf { it.amount.coerceAtLeast(0L) }
            val nearestDue = activeContracts
                .map { it.nextDueDateMillis }
                .filter { it > 0L }
                .minOrNull() ?: 0L
            val overdueCount = activeContracts.count { it.dueUrgency() == DueUrgency.OVERDUE }

            val effectiveAccount = account?.let { acc ->
                val liveCode = connectedStore?.storeCode?.takeIf { it.isNotBlank() }
                val liveName = connectedStore?.storeName?.takeIf { it.isNotBlank() }
                acc.copy(
                    storeCode = liveCode ?: acc.storeCode,
                    storeName = liveName ?: acc.storeName
                )
            }

            CustomerPortalUiState(
                isLoading = false,
                googleUid = googleUid,
                googleEmail = emailLower,
                account = effectiveAccount,
                publishedStores = stores,
                connectedStore = connectedStore,
                linkedCustomer = bundle.linkedCustomer,
                storeProducts = bundle.products,
                storeRegions = bundle.regions,
                contracts = bundle.contracts,
                payments = bundle.payments,
                applications = bundle.applications,
                profileChangeRequests = bundle.profileChangeRequests,
                limitSummary = CustomerLimitSummary(
                    totalLimitRupiah = effectiveTotalLimit,
                    usedLimitRupiah = usedLimit,
                    pendingRequestedRupiah = pendingRequested,
                    availableLimitRupiah = availableLimit,
                    activeContractsCount = activeContracts.size,
                    paidOffContractsCount = paidOffCount,
                    totalRemainingBillsRupiah = usedLimit,
                    totalPaidRupiah = totalPaid,
                    nearestDueDateMillis = nearestDue,
                    overdueCount = overdueCount,
                    pendingApplicationsCount = pendingApps.size
                ),
                isBusy = busy,
                isAccountRemovedFromStoreData = isRemoved,
                removedCustomerName = noticeSourceAccount?.name.orEmpty(),
                removedStoreName = connectedStore?.storeName ?: noticeSourceAccount?.storeName.orEmpty(),
                isOperatorPreview = false,
                isPreviewCustomerOnline = true
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(0L),
            initialValue = CustomerPortalUiState(
                isLoading = true,
                googleUid = googleUid,
                googleEmail = emailLower
            )
        )
    }

    fun registerAccount(
        store: OnlineStoreDirectoryEntry,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.registerCustomerPortalAccount(
                store = store,
                name = name,
                ktpNumber = ktpNumber,
                phone = phone,
                address = address,
                regionCode = regionCode,
                notes = notes,
                facePhotoBase64 = facePhotoBase64,
                ktpPhotoBase64 = ktpPhotoBase64,
                signatureBase64 = signatureBase64
            )
            _isBusy.value = false
            res.onSuccess {
                val msg = "Pendaftaran berhasil! Data Anda otomatis tercatat di Mode Kredit & Hutang Piutang."
                _message.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mendaftar portal online"
                _message.value = msg
                onResult(false, msg)
            }
        }
    }

    fun updateProfile(
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        if (isOperatorPreviewMode) {
            val msg = "Gunakan tombol Edit di Data Pelanggan untuk mengubah biodata pelanggan ini."
            _message.value = msg
            onResult(false, msg)
            return
        }
        val currentAcc = uiState.value.account
        if (currentAcc == null) {
            val msg = "Akun pelanggan belum tersedia."
            _message.value = msg
            onResult(false, msg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitProfileChangeRequest(
                currentAccount = currentAcc,
                newName = name,
                newKtpNumber = ktpNumber,
                newPhone = phone,
                newAddress = address,
                newRegionCode = regionCode,
                newNotes = notes,
                newFacePhotoBase64 = facePhotoBase64,
                newKtpPhotoBase64 = ktpPhotoBase64,
                newSignatureBase64 = signatureBase64
            )
            _isBusy.value = false
            res.onSuccess {
                val msg = "Pengajuan perubahan biodata dikirim ke ${currentAcc.storeName}. Menunggu persetujuan toko."
                _message.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mengajukan perubahan biodata"
                _message.value = msg
                onResult(false, msg)
            }
        }
    }

    fun cancelProfileChangeRequest(requestId: String) {
        val wsId = uiState.value.account?.workspaceId.orEmpty().ifBlank { previewWorkspaceId }
        if (wsId.isBlank() || requestId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelProfileChangeRequest(wsId, requestId)
            _isBusy.value = false
            res.onSuccess { _message.value = "Pengajuan perubahan biodata dibatalkan" }
                .onFailure { err ->
                    _message.value = err.localizedMessage ?: "Gagal membatalkan pengajuan perubahan biodata"
                }
        }
    }

    fun deleteProfileChangeRequest(requestId: String) {
        val wsId = uiState.value.account?.workspaceId.orEmpty().ifBlank { previewWorkspaceId }
        if (wsId.isBlank() || requestId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteProfileChangeRequest(wsId, requestId)
            _isBusy.value = false
            res.onSuccess { _message.value = "Riwayat perubahan biodata dihapus" }
                .onFailure { err ->
                    _message.value = err.localizedMessage ?: "Gagal menghapus riwayat perubahan biodata"
                }
        }
    }

    fun switchStore(targetStore: OnlineStoreDirectoryEntry, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (isOperatorPreviewMode) {
            val msg = "Mode pratinjau petugas: perpindahan toko hanya dapat dilakukan oleh akun pelanggan."
            _message.value = msg
            onResult(false, msg)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.switchCustomerStore(targetStore)
            _isBusy.value = false
            res.onSuccess {
                val msg = "Berhasil terhubung ke toko ${targetStore.storeName}"
                _message.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mengganti toko"
                _message.value = msg
                onResult(false, msg)
            }
        }
    }

    fun submitApplication(
        contractType: ContractType,
        productId: String,
        productName: String,
        requestedPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        estimatedInstallmentAmount: Long? = null,
        purposeNote: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (isOperatorPreviewMode) {
            val msg = "Mode pratinjau petugas: pengajuan baru dikirim langsung dari akun Google pelanggan."
            _message.value = msg
            onResult(false, msg)
            return
        }
        val current = uiState.value
        val acc = current.account
        if (acc == null) {
            onResult(false, "Akun pelanggan belum terdaftar.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitOnlineApplication(
                account = acc,
                contractType = contractType,
                productId = productId,
                productName = productName,
                requestedPrice = requestedPrice,
                downPayment = downPayment,
                frequency = frequency,
                totalInstallments = totalInstallments,
                purposeNote = purposeNote,
                signatureBase64 = signatureBase64,
                availableLimitRupiah = current.limitSummary.availableLimitRupiah,
                estimatedInstallmentAmountOverride = estimatedInstallmentAmount
            )
            _isBusy.value = false
            res.onSuccess {
                val label = if (contractType == ContractType.HUTANG) "Pinjaman / Hutang" else "Kredit Barang"
                val msg = "Pengajuan $label berhasil dikirim ke ${acc.storeName}! Menunggu verifikasi."
                _message.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mengirim pengajuan online"
                _message.value = msg
                onResult(false, msg)
            }
        }
    }

    fun cancelApplication(applicationId: String) {
        val wsId = uiState.value.account?.workspaceId.orEmpty().ifBlank { previewWorkspaceId }
        if (wsId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelOnlineApplication(wsId, applicationId)
            _isBusy.value = false
            res.onSuccess { _message.value = "Pengajuan dibatalkan" }
                .onFailure { err -> _message.value = err.localizedMessage ?: "Gagal membatalkan pengajuan" }
        }
    }

    fun deleteApplication(applicationId: String) {
        val wsId = uiState.value.account?.workspaceId.orEmpty().ifBlank { previewWorkspaceId }
        if (wsId.isBlank() || applicationId.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteOnlineApplication(wsId, applicationId)
            _isBusy.value = false
            res.onSuccess { _message.value = "Riwayat pengajuan dihapus" }
                .onFailure { err -> _message.value = err.localizedMessage ?: "Gagal menghapus riwayat pengajuan" }
        }
    }

    private data class WorkspacePortalBundle(
        val products: List<ProductItem> = emptyList(),
        val regions: List<RegionItem> = RegionCatalog.defaultRegions,
        val linkedCustomer: Customer? = null,
        val linkedCustomers: List<Customer> = emptyList(),
        val linkedCustomersServerConfirmed: Boolean = false,
        val contracts: List<CreditContract> = emptyList(),
        val payments: List<CashflowEntry> = emptyList(),
        val applications: List<OnlineCreditApplication> = emptyList(),
        val profileChangeRequests: List<CustomerProfileChangeRequest> = emptyList()
    )

    private data class OperatorPreviewPartA(
        val stores: List<OnlineStoreDirectoryEntry>,
        val portalAccounts: List<CustomerPortalAccount>,
        val allCustomers: List<Customer>,
        val products: List<ProductItem>,
        val regions: List<RegionItem>
    )

    private data class OperatorPreviewPartB(
        val contracts: List<CreditContract>,
        val payments: List<CashflowEntry>,
        val applications: List<OnlineCreditApplication>,
        val profileChangeRequests: List<CustomerProfileChangeRequest>,
        val busy: Boolean
    )

    class Factory(
        private val repository: CustomerPortalRepository,
        private val googleUid: String,
        private val googleEmail: String,
        private val previewWorkspaceId: String = "",
        private val previewCustomer: Customer? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerPortalViewModel(
                repository = repository,
                googleUid = googleUid,
                googleEmail = googleEmail,
                previewWorkspaceId = previewWorkspaceId,
                previewCustomer = previewCustomer
            ) as T
        }
    }
}
