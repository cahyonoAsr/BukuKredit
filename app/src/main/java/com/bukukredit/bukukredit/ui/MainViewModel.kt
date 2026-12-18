package com.bukukredit.bukukredit.ui

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bukukredit.bukukredit.data.firebase.BukuKreditRepository
import com.bukukredit.bukukredit.data.firebase.LocalFirstDeltaSyncEngine
import com.bukukredit.bukukredit.data.firebase.NetworkSyncMonitor
import com.bukukredit.bukukredit.data.firebase.SyncConnectionState
import com.bukukredit.bukukredit.data.firebase.SyncStatusInfo
import com.bukukredit.bukukredit.data.firebase.WorkspaceAccessRepository
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ChatMediaType
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidator
import com.bukukredit.bukukredit.data.model.RegisteredIdentityEntry
import com.bukukredit.bukukredit.data.model.DailyRemittance
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.EffectivePermissions
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.InviteStatus
import com.bukukredit.bukukredit.data.model.JoinedWorkspace
import com.bukukredit.bukukredit.data.model.MidtransChannel
import com.bukukredit.bukukredit.data.model.MidtransTransaction
import com.bukukredit.bukukredit.data.model.MidtransTransactionStatus
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserAccessStatus
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.TenantIsolationEngine
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.WorkspaceInvite
import com.bukukredit.bukukredit.data.model.WorkspaceMember
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.model.endOfDayMillis
import com.bukukredit.bukukredit.data.model.startOfDayMillis
import com.bukukredit.bukukredit.data.preferences.AppCustomizationStore
import com.bukukredit.bukukredit.data.preferences.StaffSessionPreferences
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.MidtransChargeRequest
import com.bukukredit.bukukredit.service.MidtransPaymentService
import com.bukukredit.bukukredit.service.SelfHealCheckResult
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.util.CustomerPaymentCodeUtils
import com.bukukredit.bukukredit.util.MidtransFeeCalculator
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Immutable
data class MonthlyChartPoint(
    val year: Int,
    val monthZeroBased: Int,
    val label: String,
    val inflow: Long,
    val outflow: Long
)

@Immutable
data class LedgerWorkspaceData(
    val profile: UserProfile?,
    val personalProfile: UserProfile?,
    val currentUserId: String,
    val activeWorkspaceId: String,
    val currentRole: WorkspaceRole,
    val staffSession: StaffSessionPreferences,
    val activeStaffAccount: StaffAccount?,
    val isMasterGoogleOwner: Boolean,
    val isSuperAdminModeActive: Boolean = false,
    val superUserLicenses: List<SuperUserLicense>,
    val ownSuperUserLicense: SuperUserLicense?,
    val pendingSuperUserRequests: List<SuperUserRegistrationRequest>,
    val allSuperUserRequests: List<SuperUserRegistrationRequest> = emptyList(),
    val ownLatestSuperUserRequest: SuperUserRegistrationRequest?,
    val superUserChats: List<SuperUserChatMessage>,
    val superUserBillingConfig: SuperUserBillingConfig?,
    val pendingSuperUserRenewals: List<SuperUserRenewalRequest>,
    val allSuperUserRenewals: List<SuperUserRenewalRequest> = emptyList(),
    val ownSuperUserRenewals: List<SuperUserRenewalRequest>,
    val appUpdateReleases: List<AppUpdateRelease> = emptyList(),
    val permissions: EffectivePermissions,
    val allStaffAccounts: List<StaffAccount>,
    val visibleStaffAccounts: List<StaffAccount>,
    val registeredStaffCount: Int,
    val ownerNamesByAccountId: Map<String, String>,
    val parentUserDisplayName: String,
    val superUserFilterAccountId: String?,
    val syncState: SyncConnectionState,
    val syncStatus: SyncStatusInfo,
    val members: List<WorkspaceMember>,
    val joinedWorkspaces: List<JoinedWorkspace>,
    val pendingInvites: List<WorkspaceInvite>,
    val sentInvites: List<WorkspaceInvite>,
    val existingCreditKtpSet: Set<String>,
    val existingHutangKtpSet: Set<String>,
    val customers: List<Customer>,
    val products: List<ProductItem>,
    val credits: List<CreditContract>,
    val payments: List<CashflowEntry>,
    val dailyRemittances: List<DailyRemittance> = emptyList(),
    val midtransTransactions: List<MidtransTransaction> = emptyList(),
    val canUseMidtrans: Boolean = false,
    val availableRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    val activeRegionCode: String = RegionCatalog.UNASSIGNED_CODE,
    val activeAllowedRegionCodes: List<String> = emptyList(),
    val permittedRegionsForActor: List<RegionItem> = RegionCatalog.defaultRegions,
    val canChooseUnassignedRegion: Boolean = true,
    val defaultRegionCodeForNewEntry: String = RegionCatalog.UNASSIGNED_CODE,
    val regionCustomerCounts: Map<String, Int> = emptyMap(),
    val regionCreditCounts: Map<String, Int> = emptyMap(),
    val regionStaffCounts: Map<String, Int> = emptyMap(),
    val allWorkspaceCustomersForSuperUser: List<Customer> = emptyList(),
    val allWorkspaceProductsForSuperUser: List<ProductItem> = emptyList(),
    val allWorkspaceCreditsForSuperUser: List<CreditContract> = emptyList(),
    val todayActorCollectionAmount: Long = 0L,
    val todayActorVerifiedRemittance: Long = 0L,
    val todayActorPendingRemittance: Long = 0L,
    val todayActorRemainingRemittance: Long = 0L,
    val pendingRemittancesCount: Int = 0,
    val totalOutstandingReceivables: Long,
    val activeCreditsCount: Int,
    val paidOffCreditsCount: Int,
    val todayInflow: Long,
    val todayOutflow: Long,
    val monthInflow: Long,
    val monthOutflow: Long,
    val dueReminders: List<CreditContract>,
    val overdueCount: Int,
    val dueTodayCount: Int,
    val monthlyChart: List<MonthlyChartPoint>,
    val appMode: AppOperatingMode = AppOperatingMode.KREDIT,
    val canSwitchAppMode: Boolean = true,
    val staffAllowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.BOTH,
    val dailyActiveCount: Int = 0,
    val weeklyActiveCount: Int = 0,
    val monthlyActiveCount: Int = 0,
    val registeredLoginRole: WorkspaceRole = WorkspaceRole.SUPER_USER,
    val linkedStaffUsernameHint: String = "",
    val isLinkingGoogleInvite: Boolean = false,
    val registeredIdentities: List<RegisteredIdentityEntry> = emptyList()
) {
    val latestActiveAppUpdate: AppUpdateRelease?
        get() = appUpdateReleases.firstOrNull { it.active }
}

private data class LedgerCoreStreams(
    val profile: UserProfile?,
    val customers: List<Customer>,
    val products: List<ProductItem>,
    val credits: List<CreditContract>,
    val payments: List<CashflowEntry>,
    val dailyRemittances: List<DailyRemittance> = emptyList(),
    val regions: List<RegionItem> = emptyList(),
    val midtransTransactions: List<MidtransTransaction> = emptyList()
)

private data class TeamMetaStreams(
    val personalProfile: UserProfile?,
    val joinedWorkspaces: List<JoinedWorkspace>,
    val pendingInvites: List<WorkspaceInvite>,
    val members: List<WorkspaceMember>,
    val sentInvites: List<WorkspaceInvite>,
    val staffAccounts: List<StaffAccount>,
    val superUserLicenses: List<SuperUserLicense> = emptyList(),
    val ownSuperUserLicense: SuperUserLicense? = null,
    val pendingSuperUserRequests: List<SuperUserRegistrationRequest> = emptyList(),
    val allSuperUserRequests: List<SuperUserRegistrationRequest> = emptyList(),
    val ownLatestSuperUserRequest: SuperUserRegistrationRequest? = null,
    val superUserChats: List<SuperUserChatMessage> = emptyList(),
    val superUserBillingConfig: SuperUserBillingConfig? = null,
    val pendingSuperUserRenewals: List<SuperUserRenewalRequest> = emptyList(),
    val allSuperUserRenewals: List<SuperUserRenewalRequest> = emptyList(),
    val ownSuperUserRenewals: List<SuperUserRenewalRequest> = emptyList(),
    val appUpdateReleases: List<AppUpdateRelease> = emptyList(),
    val isOwnLicenseExpiredNow: Boolean = false
)

data class MidtransPaymentAlertEvent(
    val orderId: String,
    val title: String,
    val body: String,
    val subText: String = "Pembayaran Midtrans"
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(
    private val repository: BukuKreditRepository,
    private val accessRepository: WorkspaceAccessRepository,
    private val customizationStore: AppCustomizationStore,
    private val networkMonitor: NetworkSyncMonitor,
    private val currentUserId: String,
    private val currentUserEmail: String = ""
) : ViewModel() {

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _selectedReceipt = MutableStateFlow<CashflowEntry?>(null)
    val selectedReceipt: StateFlow<CashflowEntry?> = _selectedReceipt.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _localBackupTriggerCount = MutableStateFlow(0)
    val localBackupTriggerCount: StateFlow<Int> = _localBackupTriggerCount.asStateFlow()

    private val _lastCreatedCreditForPdf = MutableStateFlow<CreditContract?>(null)
    val lastCreatedCreditForPdf: StateFlow<CreditContract?> = _lastCreatedCreditForPdf.asStateFlow()

    private val _superUserFilterAccountId = MutableStateFlow<String?>(null)
    val superUserFilterAccountId: StateFlow<String?> = _superUserFilterAccountId.asStateFlow()

    private val _manualOfflineMode = MutableStateFlow(
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.isManualOffline()
    )
    val manualOfflineMode: StateFlow<Boolean> = _manualOfflineMode.asStateFlow()
    private val _isSyncingNow = MutableStateFlow(false)
    private val _lastSyncedAtMillis = MutableStateFlow(0L)
    private val _expiryRefreshTrigger = MutableStateFlow(0L)
    private var networkToggleJob: kotlinx.coroutines.Job? = null
    private var syncJob: kotlinx.coroutines.Job? = null
    private val midtransSettleInFlight = Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    private val lastNotifiedMidtransState = ConcurrentHashMap<String, String>()

    fun refreshExpiryCheck() {
        if (!isMasterGoogleOwner) {
            _expiryRefreshTrigger.value = System.currentTimeMillis()
        }
    }

    private val isMasterGoogleOwner: Boolean =
        StaffAuthConstants.isMasterGoogleAccount(currentUserEmail)

    // Private unfiltered caches used ONLY for login verification, username uniqueness, and global 1-KTP-1-Kredit checks.
    // Never exposed to non-Super User UI state to prevent cross-tenant data leakage.
    @Volatile
    private var latestAllStaffAccounts: List<StaffAccount> = emptyList()
    @Volatile
    private var latestAllCustomers: List<Customer> = emptyList()
    @Volatile
    private var latestAllProducts: List<ProductItem> = emptyList()
    @Volatile
    private var latestAllCredits: List<CreditContract> = emptyList()
    @Volatile
    private var latestAllPayments: List<CashflowEntry> = emptyList()
    @Volatile
    private var latestAllRemittances: List<DailyRemittance> = emptyList()
    @Volatile
    private var latestStoredRegions: List<RegionItem> = emptyList()
    @Volatile
    private var latestRegisteredIdentities: List<RegisteredIdentityEntry> = emptyList()

    private val _soundEvents = MutableSharedFlow<SoundEvent>(extraBufferCapacity = 16)
    val soundEvents: SharedFlow<SoundEvent> = _soundEvents.asSharedFlow()

    private val _midtransPaymentAlerts = MutableSharedFlow<MidtransPaymentAlertEvent>(extraBufferCapacity = 16)
    val midtransPaymentAlerts: SharedFlow<MidtransPaymentAlertEvent> = _midtransPaymentAlerts.asSharedFlow()

    fun emitSound(event: SoundEvent) {
        _soundEvents.tryEmit(event)
    }

    val masterSecurityState: StateFlow<MasterSecurityPreferences> = customizationStore.masterSecurityFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MasterSecurityPreferences()
        )

    val staffSessionState: StateFlow<StaffSessionPreferences> = customizationStore.staffSessionFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StaffSessionPreferences()
        )

    // Shared upstream listeners: avoid opening duplicate Firestore snapshot listeners when collected in multiple flows
    private val personalProfileFlow = repository.observeProfile(currentUserId)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)
    // Secondary streams emit non-blocking empty defaults via onStart so initial dashboard load
    // renders immediately from core local cache while cloud streams sync asynchronously in background.
    private val joinedWorkspacesFlow = accessRepository.observeJoinedWorkspaces(currentUserId).onStart { emit(emptyList()) }
    private val pendingInvitesFlow = accessRepository.observePendingInvitesForCurrentUser()
        .onStart { emit(emptyList()) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)
    private val allSuperUserLicensesFlow = accessRepository.observeAllSuperUserLicenses(isMasterGoogleOwner).onStart { emit(emptyList()) }
    private val ownSuperUserLicenseFlow = accessRepository.observeOwnSuperUserLicense(currentUserEmail).onStart { emit(null) }
    private val allSuperUserRequestsFlow = accessRepository.observeAllSuperUserRequests(isMasterGoogleOwner).onStart { emit(emptyList()) }
    private val ownSuperUserRequestsFlow = accessRepository.observeOwnSuperUserRequests(currentUserId, isMasterGoogleOwner).onStart { emit(emptyList()) }
    private val superUserChatsFlow = accessRepository.observeSuperUserChats(isMasterGoogleOwner, currentUserEmail).onStart { emit(emptyList()) }
    private val superUserBillingConfigFlow = accessRepository.observeSuperUserBillingConfig().onStart { emit(null) }
    private val allSuperUserRenewalsFlow = accessRepository.observeAllSuperUserRenewals(isMasterGoogleOwner).onStart { emit(emptyList()) }
    private val ownSuperUserRenewalsFlow = accessRepository.observeOwnSuperUserRenewals(currentUserId, isMasterGoogleOwner).onStart { emit(emptyList()) }
    private val appUpdateReleasesFlow = accessRepository.observeAppUpdateReleases().onStart { emit(emptyList()) }

    @Volatile
    private var lastObservedOnlineState: Boolean = networkMonitor.checkCurrentlyOnline()

    // Single shared ConnectivityManager callback (automatically released 5s after app backgrounds)
    private val onlineFlow: StateFlow<Boolean> = networkMonitor.observeOnlineState()
        .onEach { isOnlineNow ->
            val wasOffline = !lastObservedOnlineState
            lastObservedOnlineState = isOnlineNow
            val pendingNow = currentSuccessData()?.syncStatus?.pendingWritesCount ?: 0
            if (isOnlineNow && !_manualOfflineMode.value && (wasOffline || pendingNow > 0)) {
                if (!_isSyncingNow.value) {
                    syncJob?.cancel()
                    syncJob = viewModelScope.launch(Dispatchers.IO) {
                        _isSyncingNow.value = true
                        try {
                            val hadPending = (currentSuccessData()?.syncStatus?.pendingWritesCount ?: 0) > 0
                            repository.syncPendingWritesNow(activeWorkspaceId()).onSuccess {
                                _lastSyncedAtMillis.value = System.currentTimeMillis()
                                if (hadPending) {
                                    _snackbarMessage.value = "Koneksi kembali online — data offline otomatis tersinkron ke cloud!"
                                }
                            }
                        } finally {
                            _isSyncingNow.value = false
                        }
                    }
                }
            } else if (isOnlineNow && _lastSyncedAtMillis.value == 0L && !_manualOfflineMode.value) {
                _lastSyncedAtMillis.value = System.currentTimeMillis()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = lastObservedOnlineState
        )

    private val autoAcceptedInviteIds: MutableSet<String> =
        Collections.newSetFromMap(ConcurrentHashMap())

    init {
        viewModelScope.launch {
            com.bukukredit.bukukredit.service.OfflineAiConnectivity.manualOfflineFlow.collect { isOffline ->
                if (_manualOfflineMode.value != isOffline) {
                    _manualOfflineMode.value = isOffline
                }
            }
        }
        viewModelScope.launch {
            com.bukukredit.bukukredit.service.OfflineAiConnectivity.quotaExhaustedFlow.collect { exhausted ->
                if (exhausted) {
                    _manualOfflineMode.value = true
                    repository.setManualOfflineMode(true)
                    _snackbarMessage.value =
                        "Kuota baca harian Cloud penuh — otomatis beralih ke Mode Offline Lokal (semua data & fitur aman di HP)."
                }
            }
        }
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId)
            // Automatically connect Google accounts registered as User or Kolektor by a Super User
            if (!isMasterGoogleOwner) {
                pendingInvitesFlow.collect { invites ->
                    val targetInvite = invites.firstOrNull { invite ->
                        invite.id.isNotBlank() &&
                            invite.statusEnum() == InviteStatus.PENDING &&
                            (invite.roleEnum() == WorkspaceRole.USER || invite.roleEnum() == WorkspaceRole.COLEKTOR) &&
                            invite.id !in autoAcceptedInviteIds
                    }
                    if (targetInvite != null) {
                        autoAcceptedInviteIds.add(targetInvite.id)
                        val accepted = accessRepository.acceptInvite(targetInvite)
                        if (accepted.isFailure) {
                            autoAcceptedInviteIds.remove(targetInvite.id)
                        }
                    }
                }
            }
        }
    }

    private val resolvedWorkspaceAndRoleFlow = personalProfileFlow
        .map { profile ->
            profile?.activeWorkspaceId?.takeIf { it.isNotBlank() } ?: currentUserId
        }
        .onStart {
            val cachedWsId = LocalFirstDeltaSyncEngine.getLastResolvedWorkspaceId(currentUserId)
            if (cachedWsId.isNotBlank()) {
                emit(cachedWsId)
            }
        }
        .distinctUntilChanged()
        .flatMapLatest { requestedWorkspaceId ->
            if (requestedWorkspaceId == currentUserId) {
                flowOf(currentUserId to WorkspaceRole.SUPER_USER)
            } else {
                accessRepository.observeSelfMembership(requestedWorkspaceId, currentUserId)
                    .map { member ->
                        if (member != null && member.active) {
                            requestedWorkspaceId to member.roleEnum()
                        } else {
                            viewModelScope.launch {
                                accessRepository.setActiveWorkspace(currentUserId, currentUserId)
                            }
                            _snackbarMessage.value = "Akses toko kolaborasi tidak aktif; kembali ke toko pribadi."
                            currentUserId to WorkspaceRole.SUPER_USER
                        }
                    }
            }
        }
        .distinctUntilChanged()
        .onEach { (resolvedWorkspaceId, _) ->
            LocalFirstDeltaSyncEngine.saveLastResolvedWorkspaceId(currentUserId, resolvedWorkspaceId)
        }

    val workspaceState: StateFlow<UiState<LedgerWorkspaceData>> = resolvedWorkspaceAndRoleFlow
        .flatMapLatest { (workspaceId, googleWorkspaceRole) ->
            val workspaceProfileFlow = repository.observeProfile(workspaceId)
            val midtransTxFlow = workspaceProfileFlow
                .map { prof ->
                    (isMasterGoogleOwner && workspaceId == currentUserId) ||
                        StaffAuthConstants.isMasterGoogleAccount(prof?.email)
                }
                .distinctUntilChanged()
                .flatMapLatest { isMasterWs ->
                    if (isMasterWs) {
                        repository.observeMidtransTransactions(workspaceId).onStart { emit(emptyList()) }
                    } else {
                        flowOf(emptyList())
                    }
                }
            val coreFlow = combine(
                workspaceProfileFlow,
                repository.observeCustomers(workspaceId),
                repository.observeProducts(workspaceId),
                repository.observeCredits(workspaceId),
                repository.observePayments(workspaceId)
            ) { profile, customers, products, credits, payments ->
                LedgerCoreStreams(profile, customers, products, credits, payments)
            }.combine(repository.observeDailyRemittances(workspaceId).onStart { emit(emptyList()) }) { core, remittances ->
                core.copy(dailyRemittances = remittances)
            }.combine(repository.observeRegions(workspaceId).onStart { emit(emptyList()) }) { core, regions ->
                core.copy(regions = regions)
            }.combine(midtransTxFlow) { core, midtrans ->
                core.copy(midtransTransactions = midtrans)
            }.distinctUntilChanged()

            // Smart deadline-based expiry check: sleeps until exact license expiry deadline
            // (zero 30-second polling wakeups & automatically cancelled 5s after backgrounding)
            val ownLicenseWithExpiryFlow = combine(
                ownSuperUserLicenseFlow,
                _expiryRefreshTrigger
            ) { ownLic, _ -> ownLic }
                .flatMapLatest { ownLic ->
                    flow {
                        if (isMasterGoogleOwner || ownLic == null || ownLic.expiresAtMillis <= 0L) {
                            emit(ownLic to false)
                            return@flow
                        }
                        while (true) {
                            val now = System.currentTimeMillis()
                            val remaining = ownLic.expiresAtMillis - now
                            if (remaining <= 0L) {
                                emit(ownLic to true)
                                break
                            }
                            emit(ownLic to false)
                            // Wake cleanly right at deadline (capped at 30 min chunks to handle clock changes)
                            val sleepMs = (remaining + 250L).coerceAtMost(30L * 60L * 1000L)
                            delay(sleepMs)
                        }
                    }
                }
                .distinctUntilChanged()

            // Super User Chat (#7) dihapus untuk HP 2 GB — nonaktifkan listener Firestore superUserChats sepenuhnya
            val canObserveSuperUserStreams = isMasterGoogleOwner || googleWorkspaceRole == WorkspaceRole.SUPER_USER
            val activeSuperUserChatsFlow = flowOf(emptyList<SuperUserChatMessage>())
            val activeBillingConfigFlow = if (canObserveSuperUserStreams) superUserBillingConfigFlow else flowOf(null)
            val activeAllRenewalsFlow = if (isMasterGoogleOwner) allSuperUserRenewalsFlow else flowOf(emptyList())
            val activeOwnRenewalsFlow = if (canObserveSuperUserStreams) ownSuperUserRenewalsFlow else flowOf(emptyList())
            val activeAllLicensesFlow = if (isMasterGoogleOwner) allSuperUserLicensesFlow else flowOf(emptyList())
            val activeAllRequestsFlow = if (isMasterGoogleOwner) allSuperUserRequestsFlow else flowOf(emptyList())

            val teamFlow = combine(
                personalProfileFlow,
                joinedWorkspacesFlow,
                pendingInvitesFlow,
                accessRepository.observeWorkspaceMembers(workspaceId, googleWorkspaceRole.canManageTeam).onStart { emit(emptyList()) },
                accessRepository.observeSentInvites(workspaceId, googleWorkspaceRole.canManageTeam).onStart { emit(emptyList()) }
            ) { personalProfile, joined, pending, members, sent ->
                TeamMetaStreams(personalProfile, joined, pending, members, sent, emptyList())
            }.combine(repository.observeStaffAccounts(workspaceId).onStart { emit(emptyList()) }) { teamMeta, staffAccounts ->
                teamMeta.copy(staffAccounts = staffAccounts)
            }.combine(
                combine(
                    activeAllLicensesFlow,
                    ownLicenseWithExpiryFlow,
                    activeAllRequestsFlow,
                    ownSuperUserRequestsFlow
                ) { allLic, (ownLic, expiredNow), allReqs, ownReqs ->
                    val pendingReqs = allReqs.filter { it.statusEnum() == SuperUserRequestStatus.PENDING }
                    SuperUserLicenseBundle(allLic, ownLic, pendingReqs, allReqs, ownReqs.firstOrNull(), expiredNow)
                }
            ) { teamMeta, bundle ->
                teamMeta.copy(
                    superUserLicenses = bundle.allLicenses,
                    ownSuperUserLicense = bundle.ownLicense,
                    pendingSuperUserRequests = bundle.pendingRequests,
                    allSuperUserRequests = bundle.allRequests,
                    ownLatestSuperUserRequest = bundle.ownLatestRequest,
                    isOwnLicenseExpiredNow = bundle.isOwnLicenseExpiredNow
                )
            }.combine(activeSuperUserChatsFlow) { teamMeta, chats ->
                teamMeta.copy(superUserChats = chats)
            }.combine(
                combine(
                    activeBillingConfigFlow,
                    activeAllRenewalsFlow,
                    activeOwnRenewalsFlow
                ) { billingConfig, allRenewals, ownRenewals ->
                    SuperUserBillingBundle(
                        billingConfig = billingConfig,
                        pendingRenewals = allRenewals.filter { it.statusEnum() == SuperUserRequestStatus.PENDING },
                        allRenewals = allRenewals,
                        ownRenewals = ownRenewals
                    )
                }
            ) { teamMeta, billing ->
                teamMeta.copy(
                    superUserBillingConfig = billing.billingConfig,
                    pendingSuperUserRenewals = billing.pendingRenewals,
                    allSuperUserRenewals = billing.allRenewals,
                    ownSuperUserRenewals = billing.ownRenewals
                )
            }.combine(appUpdateReleasesFlow) { teamMeta, releases ->
                teamMeta.copy(appUpdateReleases = releases)
            }.conflate().distinctUntilChanged()

            var previousPendingCount = 0
            val syncStatusFlow = combine(
                onlineFlow,
                _manualOfflineMode,
                repository.observePendingSyncDetails(workspaceId),
                _lastSyncedAtMillis,
                _isSyncingNow
            ) { isNetworkOnline, manualOffline, pending, lastSynced, isSyncing ->
                val effectivelyOffline = manualOffline || !isNetworkOnline
                val connState = when {
                    effectivelyOffline -> SyncConnectionState.OFFLINE_LOCAL
                    isSyncing || pending.totalPending > 0 -> SyncConnectionState.SYNCING
                    else -> SyncConnectionState.ONLINE_SYNCED
                }
                val resolvedLastSynced = if (!effectivelyOffline && pending.totalPending == 0 && (lastSynced == 0L || previousPendingCount > 0)) {
                    val now = System.currentTimeMillis()
                    _lastSyncedAtMillis.value = now
                    now
                } else {
                    lastSynced
                }
                previousPendingCount = pending.totalPending
                SyncStatusInfo(
                    connectionState = connState,
                    isNetworkOnline = isNetworkOnline,
                    isManualOfflineMode = manualOffline,
                    isSyncing = isSyncing && !effectivelyOffline,
                    pendingWritesCount = pending.totalPending,
                    pendingSummary = pending.summary,
                    lastSyncedAtMillis = resolvedLastSynced
                )
            }.distinctUntilChanged()

            val sessionAndModeFlow = combine(
                staffSessionState,
                customizationStore.selectedAppModeFlow,
                customizationStore.superAdminModeActiveFlow
            ) { staffSession, preferredMode, superAdminModePref ->
                Triple(staffSession, preferredMode, superAdminModePref)
            }.distinctUntilChanged()

            combine(
                coreFlow,
                teamFlow,
                sessionAndModeFlow,
                _superUserFilterAccountId,
                syncStatusFlow
            ) { core, team, (staffSession, preferredMode, superAdminModePref), suFilter, syncStatus ->
                buildWorkspaceData(
                    workspaceId = workspaceId,
                    googleWorkspaceRole = googleWorkspaceRole,
                    core = core,
                    team = team,
                    staffSession = staffSession,
                    preferredAppMode = preferredMode,
                    superAdminModePref = superAdminModePref,
                    suFilterAccountId = suFilter,
                    syncStatus = syncStatus
                )
            }
        }
        .conflate()
        .distinctUntilChanged()
        .map<LedgerWorkspaceData, UiState<LedgerWorkspaceData>> { UiState.Success(it) }
        .flowOn(Dispatchers.Default)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Recovering workspace state from local cache after error", rootError)
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(rootError)) {
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted()
                _manualOfflineMode.value = true
                runCatching { repository.setManualOfflineMode(true) }
            }
            val fallbackWsId = LocalFirstDeltaSyncEngine.getLastResolvedWorkspaceId(currentUserId)
                .ifBlank { currentUserId }
            val fallbackCore = LedgerCoreStreams(
                profile = LocalFirstDeltaSyncEngine.getCachedProfile(fallbackWsId),
                customers = LocalFirstDeltaSyncEngine.getCachedCustomers(fallbackWsId).orEmpty(),
                products = LocalFirstDeltaSyncEngine.getCachedProducts(fallbackWsId).orEmpty(),
                credits = LocalFirstDeltaSyncEngine.getCachedCredits(fallbackWsId).orEmpty(),
                payments = LocalFirstDeltaSyncEngine.getCachedPayments(fallbackWsId).orEmpty(),
                dailyRemittances = LocalFirstDeltaSyncEngine.getCachedRemittances(fallbackWsId).orEmpty(),
                regions = LocalFirstDeltaSyncEngine.getCachedRegions(fallbackWsId).orEmpty(),
                midtransTransactions = LocalFirstDeltaSyncEngine.getCachedMidtransTransactions(fallbackWsId).orEmpty()
            )
            val fallbackTeam = TeamMetaStreams(
                personalProfile = LocalFirstDeltaSyncEngine.getCachedProfile(currentUserId),
                joinedWorkspaces = emptyList(),
                pendingInvites = emptyList(),
                members = emptyList(),
                sentInvites = emptyList(),
                staffAccounts = LocalFirstDeltaSyncEngine.getCachedStaffAccounts(fallbackWsId).orEmpty()
            )
            val fallbackData = buildWorkspaceData(
                workspaceId = fallbackWsId,
                googleWorkspaceRole = WorkspaceRole.SUPER_USER,
                core = fallbackCore,
                team = fallbackTeam,
                staffSession = staffSessionState.value,
                preferredAppMode = AppOperatingMode.KREDIT,
                superAdminModePref = false,
                suFilterAccountId = _superUserFilterAccountId.value,
                syncStatus = SyncStatusInfo(
                    connectionState = SyncConnectionState.OFFLINE_LOCAL,
                    isNetworkOnline = networkMonitor.checkCurrentlyOnline(),
                    isManualOfflineMode = true,
                    pendingWritesCount = 0,
                    pendingSummary = "",
                    lastSyncedAtMillis = _lastSyncedAtMillis.value
                )
            )
            _snackbarMessage.value =
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.formatFriendlyErrorMessage(rootError.localizedMessage)
            emit(UiState.Success(fallbackData))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun currentSuccessData(): LedgerWorkspaceData? =
        (workspaceState.value as? UiState.Success)?.data

    private fun activeWorkspaceId(): String =
        currentSuccessData()?.activeWorkspaceId ?: currentUserId

    private fun currentRole(): WorkspaceRole =
        currentSuccessData()?.currentRole ?: WorkspaceRole.COLEKTOR

    private fun currentPermissions(): EffectivePermissions =
        currentSuccessData()?.permissions ?: EffectivePermissions.forCollectorDefault()

    private fun currentTenantOwnerId(): String {
        val data = currentSuccessData() ?: return StaffAuthConstants.SUPER_USER_ACCOUNT_ID
        return when (data.currentRole) {
            WorkspaceRole.SUPER_USER -> StaffAuthConstants.SUPER_USER_ACCOUNT_ID
            WorkspaceRole.USER -> data.staffSession.staffAccountId.ifBlank { StaffAuthConstants.SUPER_USER_ACCOUNT_ID }
            WorkspaceRole.COLEKTOR -> (data.activeStaffAccount?.parentAccountId ?: data.staffSession.parentAccountId)
                .ifBlank { StaffAuthConstants.SUPER_USER_ACCOUNT_ID }
        }
    }

    private fun currentActorAccountId(): String {
        val data = currentSuccessData() ?: return StaffAuthConstants.SUPER_USER_ACCOUNT_ID
        return when (data.currentRole) {
            WorkspaceRole.SUPER_USER -> StaffAuthConstants.SUPER_USER_ACCOUNT_ID
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR ->
                data.activeStaffAccount?.id?.ifBlank { data.staffSession.staffAccountId }
                    ?: data.staffSession.staffAccountId
        }
    }

    private fun currentActorDisplayName(): String {
        val data = currentSuccessData() ?: return "Petugas"
        return data.staffSession.displayName.ifBlank {
            data.activeStaffAccount?.displayName ?: data.profile?.displayName ?: "Petugas"
        }
    }

    private fun currentAppMode(): AppOperatingMode =
        currentSuccessData()?.appMode ?: AppOperatingMode.KREDIT

    private fun currentActorRegionCode(): String {
        val data = currentSuccessData() ?: return RegionCatalog.UNASSIGNED_CODE
        return when (data.currentRole) {
            WorkspaceRole.SUPER_USER -> TenantIsolationEngine.parseRegionFilterCode(data.superUserFilterAccountId)
                ?: RegionCatalog.normalizeCode(data.profile?.defaultRegionCodeForNewData)
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR ->
                data.activeRegionCode.ifBlank { data.activeAllowedRegionCodes.firstOrNull().orEmpty() }
        }
    }

    private fun resolvePermittedRegionForWrite(
        requestedRegionCode: String?,
        fallbackRegionCode: String = RegionCatalog.UNASSIGNED_CODE
    ): String {
        val data = currentSuccessData() ?: return RegionCatalog.UNASSIGNED_CODE
        if (data.currentRole == WorkspaceRole.SUPER_USER) {
            return if (requestedRegionCode != null) {
                RegionCatalog.normalizeCode(requestedRegionCode)
            } else {
                RegionCatalog.normalizeCode(fallbackRegionCode).ifBlank { currentActorRegionCode() }
            }
        }
        val allowed = data.activeAllowedRegionCodes
        if (allowed.isEmpty()) return RegionCatalog.UNASSIGNED_CODE
        val reqNorm = RegionCatalog.normalizeCode(requestedRegionCode)
        if (reqNorm.isNotEmpty() && allowed.any { it.equals(reqNorm, ignoreCase = true) }) {
            return reqNorm
        }
        val fbNorm = RegionCatalog.normalizeCode(fallbackRegionCode)
        if (fbNorm.isNotEmpty() && allowed.any { it.equals(fbNorm, ignoreCase = true) }) {
            return fbNorm
        }
        return data.activeRegionCode.takeIf { code ->
            code.isNotEmpty() && allowed.any { it.equals(code, ignoreCase = true) }
        } ?: allowed.first()
    }

    fun setAppOperatingMode(mode: AppOperatingMode) {
        val data = currentSuccessData() ?: return
        if (!data.canSwitchAppMode) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Mode aplikasi akun ini diatur oleh Super User (${data.staffAllowedAppMode.labelId})."
            return
        }
        viewModelScope.launch {
            customizationStore.saveAppOperatingMode(mode)
            _superUserFilterAccountId.value = null
            emitSound(SoundEvent.MODE_SWITCH)
            if (isMasterGoogleOwner && data.currentRole == WorkspaceRole.SUPER_USER) {
                customizationStore.appendMasterAuditEvent(
                    action = "Ganti Mode Aplikasi",
                    detail = "Beralih ke ${mode.labelId}"
                )
            }
            _snackbarMessage.value = if (mode == AppOperatingMode.HUTANG_PIUTANG) {
                "Beralih ke Mode Hutang Piutang — seluruh data terpisah dari Mode Kredit"
            } else {
                "Beralih ke Mode Kredit Barang — seluruh data terpisah dari Mode Hutang Piutang"
            }
        }
    }

    fun setSuperAdminMode(active: Boolean) {
        val data = currentSuccessData() ?: return
        if (!isMasterGoogleOwner || data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            return
        }
        viewModelScope.launch {
            customizationStore.saveSuperAdminModeActive(active)
            emitSound(SoundEvent.MODE_SWITCH)
            customizationStore.appendMasterAuditEvent(
                action = if (active) "Masuk Mode Super Admin" else "Keluar Mode Super Admin",
                detail = if (active) "Membuka pusat kendali eksklusif Super User" else "Kembali ke ${data.appMode.labelId}"
            )
            _snackbarMessage.value = if (active) {
                "Mode Super Admin aktif — pusat kendali seluruh Super User"
            } else {
                "Kembali ke ${data.appMode.labelId}"
            }
        }
    }

    private fun buildWorkspaceData(
        workspaceId: String,
        googleWorkspaceRole: WorkspaceRole,
        core: LedgerCoreStreams,
        team: TeamMetaStreams,
        staffSession: StaffSessionPreferences,
        preferredAppMode: AppOperatingMode,
        superAdminModePref: Boolean,
        suFilterAccountId: String?,
        syncStatus: SyncStatusInfo
    ): LedgerWorkspaceData {
        val nowCheckMillis = System.currentTimeMillis()
        // Strictly bind stored staff session to the active Google account's Firebase UID.
        // Switching to another Google account always invalidates any previous session and forces Role/Super User login.
        // Also immediately revoke active non-master Super User sessions when their licensed days expire or maintenance is active.
        val uidBoundSession = if (staffSession.isLoggedIn && staffSession.firebaseUid == currentUserId) {
            staffSession
        } else {
            StaffSessionPreferences(isLoggedIn = false, firebaseUid = "")
        }
        val effectiveStaffSession = if (
            uidBoundSession.isLoggedIn &&
            uidBoundSession.role == WorkspaceRole.SUPER_USER &&
            !isMasterGoogleOwner
        ) {
            val accessStatus = StaffAuthConstants.evaluateSuperUserAccess(
                activeGoogleEmail = currentUserEmail.ifBlank { core.profile?.email.orEmpty() },
                ownLicense = team.ownSuperUserLicense,
                nowMillis = nowCheckMillis,
                billingConfig = team.superUserBillingConfig
            )
            if (accessStatus is SuperUserAccessStatus.ActiveLicensed) {
                uidBoundSession
            } else {
                StaffSessionPreferences(isLoggedIn = false, firebaseUid = "")
            }
        } else {
            uidBoundSession
        }

        // Resolve effective role, active staff account, and tenant isolation scope
        val matchedStaff = if (effectiveStaffSession.isLoggedIn && effectiveStaffSession.role != WorkspaceRole.SUPER_USER) {
            team.staffAccounts.find { it.id == effectiveStaffSession.staffAccountId }
        } else null

        val effectiveRole = if (effectiveStaffSession.isLoggedIn) {
            when {
                effectiveStaffSession.role == WorkspaceRole.SUPER_USER -> WorkspaceRole.SUPER_USER
                matchedStaff != null && matchedStaff.active -> matchedStaff.roleEnum()
                else -> effectiveStaffSession.role
            }
        } else {
            googleWorkspaceRole
        }

        val permissions = when {
            effectiveRole == WorkspaceRole.SUPER_USER -> EffectivePermissions.forSuperUser(
                license = if (!isMasterGoogleOwner) team.ownSuperUserLicense else null
            )
            matchedStaff != null -> EffectivePermissions.fromStaffAccount(matchedStaff)
            effectiveRole == WorkspaceRole.COLEKTOR -> EffectivePermissions.forCollectorDefault()
            else -> EffectivePermissions(
                canManageAllAccounts = false,
                canManageStoreSettings = false,
                canDeleteRecords = false
            )
        }

        // Keep private caches fresh for internal auth/uniqueness checks & Super User region sync
        latestAllStaffAccounts = team.staffAccounts
        latestAllCustomers = core.customers
        latestAllProducts = core.products
        latestAllCredits = core.credits
        latestAllPayments = core.payments
        latestAllRemittances = core.dailyRemittances
        latestStoredRegions = core.regions

        val availableRegions = RegionCatalog.resolveRegions(
            storedRegions = core.regions,
            initialized = core.profile?.customRegionsInitialized == true
        )

        val resolvedActorId = when (effectiveRole) {
            WorkspaceRole.SUPER_USER -> StaffAuthConstants.SUPER_USER_ACCOUNT_ID
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR ->
                matchedStaff?.id?.ifBlank { effectiveStaffSession.staffAccountId } ?: effectiveStaffSession.staffAccountId
        }
        val resolvedParentId = when (effectiveRole) {
            WorkspaceRole.SUPER_USER -> ""
            WorkspaceRole.USER -> resolvedActorId
            WorkspaceRole.COLEKTOR ->
                matchedStaff?.parentAccountId?.ifBlank { effectiveStaffSession.parentAccountId } ?: effectiveStaffSession.parentAccountId
        }
        val resolvedActorName = matchedStaff?.displayName?.ifBlank { effectiveStaffSession.displayName }
            ?: effectiveStaffSession.displayName
        val resolvedActorRegionCode = RegionCatalog.normalizeCode(matchedStaff?.regionCode)
        val resolvedActorAllowedRegions = matchedStaff?.effectiveAllowedRegionCodes().orEmpty()

        // Resolve active operating mode (Kredit vs Hutang Piutang) per role & Super Admin license restriction
        val staffAllowedMode = when {
            effectiveRole == WorkspaceRole.SUPER_USER && isMasterGoogleOwner -> StaffAllowedAppMode.BOTH
            effectiveRole == WorkspaceRole.SUPER_USER ->
                team.ownSuperUserLicense?.allowedAppModeEnum() ?: StaffAllowedAppMode.BOTH
            matchedStaff != null -> matchedStaff.allowedAppModeEnum()
            else -> StaffAllowedAppMode.KREDIT
        }
        val activeAppMode = staffAllowedMode.resolveMode(preferredAppMode)
        val canSwitchAppMode = staffAllowedMode.canSwitchModes()
        val effectiveSuperAdminMode = isMasterGoogleOwner &&
            effectiveRole == WorkspaceRole.SUPER_USER &&
            superAdminModePref

        // Strictly separate all business collections between Mode Kredit & Mode Hutang Piutang
        val modeCustomers = core.customers.filter { it.appModeEnum() == activeAppMode }
        val modeProducts = core.products.filter { it.appModeEnum() == activeAppMode }
        val modeCredits = core.credits.filter { it.appModeEnum() == activeAppMode }
        val modePayments = core.payments.filter { it.appModeEnum() == activeAppMode }
        val modeRemittances = core.dailyRemittances.filter { it.appModeEnum() == activeAppMode }

        // Fail-Closed Strict Multi-Tenant & Dynamic Regional (Wilayah) Data Isolation:
        val strictIsolation = core.profile?.strictRegionIsolation ?: true
        val kolektorFollowsParent = core.profile?.kolektorFollowsParentRegion ?: true
        val sharedUnassignedProducts = core.profile?.allowSharedUnassignedProducts ?: false
        val scoped = TenantIsolationEngine.filterForRole(
            role = effectiveRole,
            actorAccountId = resolvedActorId,
            actorDisplayName = resolvedActorName,
            parentAccountId = resolvedParentId,
            requestedFilterId = suFilterAccountId,
            allStaffAccounts = team.staffAccounts,
            allCustomers = modeCustomers,
            allProducts = modeProducts,
            allCredits = modeCredits,
            allPayments = modePayments,
            allDailyRemittances = modeRemittances,
            actorRegionCode = resolvedActorRegionCode,
            actorAllowedRegionCodes = resolvedActorAllowedRegions,
            strictRegionIsolation = strictIsolation,
            kolektorFollowsParentRegion = kolektorFollowsParent,
            allowSharedUnassignedProducts = sharedUnassignedProducts
        )

        val isWorkspaceOwnedByMaster = (isMasterGoogleOwner && workspaceId == currentUserId) ||
            StaffAuthConstants.isMasterGoogleAccount(core.profile?.email)
        val canUseMidtrans = isWorkspaceOwnedByMaster &&
            (isMasterGoogleOwner || effectiveRole == WorkspaceRole.USER || effectiveRole == WorkspaceRole.COLEKTOR)
        val scopedCustomers = scoped.customers
        val scopedProducts = scoped.products
        val scopedCredits = scoped.credits
        val scopedPayments = scoped.payments
        val scopedRemittances = scoped.dailyRemittances
        val scopedCreditIds = scopedCredits.mapTo(HashSet(scopedCredits.size)) { it.id }
        val scopedMidtrans = if (canUseMidtrans) {
            core.midtransTransactions.filter { tx ->
                tx.appModeEnum() == activeAppMode && tx.creditId in scopedCreditIds
            }
        } else {
            emptyList()
        }
        val visibleStaff = scoped.visibleStaffAccounts

        // Expose ONLY normalized KTP strings scoped per mode/contractType without cross-tenant leakage
        val existingKtpSet = core.credits
            .filter { it.appModeEnum() == AppOperatingMode.KREDIT }
            .map { FormatUtils.normalizeKtp(it.customerKtpNumber) }
            .filter { it.length >= 8 }
            .toSet()
        val existingHutangKtpSet = core.credits
            .filter { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }
            .map { FormatUtils.normalizeKtp(it.customerKtpNumber) }
            .filter { it.length >= 8 }
            .toSet()

        val now = System.currentTimeMillis()
        val todayStart = startOfDayMillis(now)
        val todayEnd = endOfDayMillis(now)

        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val curYear = cal.get(Calendar.YEAR)
        val curMonth = cal.get(Calendar.MONTH)
        val monthStart = Calendar.getInstance().apply {
            set(curYear, curMonth, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthEnd = Calendar.getInstance().apply {
            set(curYear, curMonth, getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val activeCredits = scopedCredits.filter { it.statusEnum() == CreditStatus.ACTIVE }
        val totalOutstanding = activeCredits.sumOf { it.remainingBalance }
        val paidOffCount = scopedCredits.count { it.statusEnum() == CreditStatus.PAID_OFF }
        val dailyActiveCount = activeCredits.count { it.frequencyEnum() == InstallmentFrequency.DAILY }
        val weeklyActiveCount = activeCredits.count { it.frequencyEnum() == InstallmentFrequency.WEEKLY }
        val monthlyActiveCount = activeCredits.count { it.frequencyEnum() == InstallmentFrequency.MONTHLY }

        val todayPayments = scopedPayments.filter { it.paidAtMillis in todayStart..todayEnd }
        val todayIn = todayPayments.filter { it.directionEnum() == CashDirection.IN }.sumOf { it.amount }
        val todayOut = todayPayments.filter { it.directionEnum() == CashDirection.OUT }.sumOf { it.amount }

        val monthPayments = scopedPayments.filter { it.paidAtMillis in monthStart..monthEnd }
        val monthIn = monthPayments.filter { it.directionEnum() == CashDirection.IN }.sumOf { it.amount }
        val monthOut = monthPayments.filter { it.directionEnum() == CashDirection.OUT }.sumOf { it.amount }

        val reminders = activeCredits.filter {
            val urgency = it.dueUrgency(now)
            urgency == DueUrgency.OVERDUE || urgency == DueUrgency.DUE_TODAY || urgency == DueUrgency.DUE_SOON
        }.sortedBy { it.nextDueDateMillis }

        val overdueCount = activeCredits.count { it.dueUrgency(now) == DueUrgency.OVERDUE }
        val dueTodayCount = activeCredits.count { it.dueUrgency(now) == DueUrgency.DUE_TODAY }

        val chartPoints = (5 downTo 0).map { monthsBack ->
            val mCal = Calendar.getInstance().apply {
                set(curYear, curMonth, 1, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, -monthsBack)
            }
            val y = mCal.get(Calendar.YEAR)
            val m = mCal.get(Calendar.MONTH)
            val start = mCal.timeInMillis
            val end = Calendar.getInstance().apply {
                set(y, m, getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
            val mEntries = scopedPayments.filter { it.paidAtMillis in start..end }
            MonthlyChartPoint(
                year = y,
                monthZeroBased = m,
                label = FormatUtils.formatShortMonth(y, m),
                inflow = mEntries.filter { it.directionEnum() == CashDirection.IN }.sumOf { it.amount },
                outflow = mEntries.filter { it.directionEnum() == CashDirection.OUT }.sumOf { it.amount }
            )
        }

        // Compute daily remittance summary metrics (for User/Kolektor submission & Super User verification)
        val todayActorCollections = when (effectiveRole) {
            WorkspaceRole.SUPER_USER -> todayPayments
                .filter { it.directionEnum() == CashDirection.IN }
                .sumOf { it.amount }
            WorkspaceRole.USER -> todayPayments
                .filter { it.directionEnum() == CashDirection.IN }
                .sumOf { it.amount }
            WorkspaceRole.COLEKTOR -> todayPayments
                .filter { it.directionEnum() == CashDirection.IN }
                .sumOf { it.amount }
        }
        val ownTodayRemittances = scopedRemittances.filter { rem ->
            val inToday = rem.remittanceDateMillis in todayStart..todayEnd ||
                rem.submittedAtMillis in todayStart..todayEnd
            if (!inToday) false
            else if (effectiveRole == WorkspaceRole.SUPER_USER) true
            else rem.senderAccountId == resolvedActorId
        }
        val todayVerifiedRemit = ownTodayRemittances
            .filter { it.statusEnum() == RemittanceStatus.VERIFIED }
            .sumOf { it.amountSubmitted }
        val todayPendingRemit = ownTodayRemittances
            .filter { it.statusEnum() == RemittanceStatus.PENDING }
            .sumOf { it.amountSubmitted }
        val todayRemainingRemit = (todayActorCollections - todayVerifiedRemit - todayPendingRemit).coerceAtLeast(0L)
        val pendingRemitCount = scopedRemittances.count { it.statusEnum() == RemittanceStatus.PENDING }

        val regionCustCounts = if (effectiveRole == WorkspaceRole.SUPER_USER) {
            modeCustomers.groupingBy { RegionCatalog.normalizeCode(it.regionCode) }.eachCount()
        } else emptyMap()
        val regionCredCounts = if (effectiveRole == WorkspaceRole.SUPER_USER) {
            modeCredits.groupingBy { RegionCatalog.normalizeCode(it.regionCode) }.eachCount()
        } else emptyMap()
        val regionStaffCounts = if (effectiveRole == WorkspaceRole.SUPER_USER) {
            buildMap<String, Int> {
                team.staffAccounts.forEach { st ->
                    val codes = st.effectiveAllowedRegionCodes()
                    if (codes.isEmpty()) {
                        put(RegionCatalog.UNASSIGNED_CODE, (get(RegionCatalog.UNASSIGNED_CODE) ?: 0) + 1)
                    } else {
                        codes.forEach { code ->
                            put(code, (get(code) ?: 0) + 1)
                        }
                    }
                }
            }
        } else emptyMap()

        val permittedRegionsForActor = when (effectiveRole) {
            WorkspaceRole.SUPER_USER -> availableRegions
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR -> {
                val allowedSet = scoped.activeAllowedRegionCodes.map { it.uppercase() }.toSet()
                if (allowedSet.isEmpty()) emptyList()
                else availableRegions.filter { it.effectiveCode().uppercase() in allowedSet }
            }
        }
        val canChooseUnassignedRegion = when (effectiveRole) {
            WorkspaceRole.SUPER_USER -> true
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR -> scoped.activeAllowedRegionCodes.isEmpty()
        }
        val defaultRegionForNewEntry = when (effectiveRole) {
            WorkspaceRole.SUPER_USER -> TenantIsolationEngine.parseRegionFilterCode(scoped.activeFilterId)
                ?: RegionCatalog.normalizeCode(core.profile?.defaultRegionCodeForNewData)
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR ->
                scoped.activeRegionCode.ifBlank { scoped.activeAllowedRegionCodes.firstOrNull().orEmpty() }
        }

        val activeGoogleEmailNorm = currentUserEmail
            .ifBlank { team.personalProfile?.email.orEmpty() }
            .trim()
            .lowercase()
        val linkedStaffByGoogleEmail = if (activeGoogleEmailNorm.isNotBlank()) {
            team.staffAccounts.firstOrNull {
                it.googleEmail.isNotBlank() && it.googleEmail.equals(activeGoogleEmailNorm, ignoreCase = true)
            }
        } else null
        val pendingStaffInvite = team.pendingInvites.firstOrNull {
            it.statusEnum() == InviteStatus.PENDING &&
                (it.roleEnum() == WorkspaceRole.USER || it.roleEnum() == WorkspaceRole.COLEKTOR)
        }
        val registeredLoginRole = when {
            isMasterGoogleOwner -> WorkspaceRole.SUPER_USER
            linkedStaffByGoogleEmail != null -> linkedStaffByGoogleEmail.roleEnum()
            googleWorkspaceRole == WorkspaceRole.USER || googleWorkspaceRole == WorkspaceRole.COLEKTOR -> googleWorkspaceRole
            pendingStaffInvite != null -> pendingStaffInvite.roleEnum()
            else -> WorkspaceRole.SUPER_USER
        }
        val linkedStaffUsernameHint = when (registeredLoginRole) {
            WorkspaceRole.SUPER_USER -> activeGoogleEmailNorm
            WorkspaceRole.USER, WorkspaceRole.COLEKTOR -> linkedStaffByGoogleEmail?.username.orEmpty()
        }
        val isLinkingGoogleInvite = !isMasterGoogleOwner &&
            pendingStaffInvite != null &&
            workspaceId == currentUserId

        val registeredIdentities = CustomerIdentityValidator.buildRegisteredIdentityDirectory(
            workspaceProfile = core.profile,
            personalProfile = team.personalProfile,
            activeGoogleEmail = activeGoogleEmailNorm,
            isMasterGoogleOwner = isMasterGoogleOwner,
            currentRole = effectiveRole,
            superUserLicenses = team.superUserLicenses,
            ownSuperUserLicense = team.ownSuperUserLicense,
            superUserRequests = buildList {
                addAll(team.allSuperUserRequests)
                addAll(team.pendingSuperUserRequests)
                team.ownLatestSuperUserRequest?.let { add(it) }
            },
            billingConfig = team.superUserBillingConfig,
            staffAccounts = team.staffAccounts,
            members = team.members,
            invites = team.sentInvites + team.pendingInvites,
            allCustomers = core.customers
        )
        latestRegisteredIdentities = registeredIdentities

        return LedgerWorkspaceData(
            profile = core.profile,
            personalProfile = team.personalProfile,
            currentUserId = currentUserId,
            activeWorkspaceId = workspaceId,
            currentRole = effectiveRole,
            staffSession = effectiveStaffSession,
            activeStaffAccount = matchedStaff,
            isMasterGoogleOwner = isMasterGoogleOwner,
            isSuperAdminModeActive = effectiveSuperAdminMode,
            superUserLicenses = if (isMasterGoogleOwner) team.superUserLicenses else emptyList(),
            ownSuperUserLicense = team.ownSuperUserLicense,
            pendingSuperUserRequests = if (isMasterGoogleOwner) team.pendingSuperUserRequests else emptyList(),
            allSuperUserRequests = if (isMasterGoogleOwner) team.allSuperUserRequests else emptyList(),
            ownLatestSuperUserRequest = team.ownLatestSuperUserRequest,
            superUserChats = if (effectiveRole == WorkspaceRole.SUPER_USER) team.superUserChats else emptyList(),
            superUserBillingConfig = team.superUserBillingConfig,
            pendingSuperUserRenewals = if (isMasterGoogleOwner) team.pendingSuperUserRenewals else emptyList(),
            allSuperUserRenewals = if (isMasterGoogleOwner) team.allSuperUserRenewals else emptyList(),
            ownSuperUserRenewals = if (!isMasterGoogleOwner) team.ownSuperUserRenewals else emptyList(),
            appUpdateReleases = team.appUpdateReleases,
            permissions = permissions,
            allStaffAccounts = scoped.exposedAllStaffAccounts,
            visibleStaffAccounts = visibleStaff,
            registeredStaffCount = team.staffAccounts.size,
            ownerNamesByAccountId = scoped.ownerNamesByAccountId,
            parentUserDisplayName = scoped.parentUserDisplayName,
            superUserFilterAccountId = scoped.activeFilterId,
            syncState = syncStatus.connectionState,
            syncStatus = syncStatus,
            members = team.members,
            joinedWorkspaces = team.joinedWorkspaces,
            pendingInvites = team.pendingInvites,
            sentInvites = team.sentInvites,
            existingCreditKtpSet = existingKtpSet,
            existingHutangKtpSet = existingHutangKtpSet,
            customers = scopedCustomers,
            products = scopedProducts,
            credits = scopedCredits,
            payments = scopedPayments,
            dailyRemittances = scopedRemittances,
            midtransTransactions = scopedMidtrans,
            canUseMidtrans = canUseMidtrans,
            availableRegions = availableRegions,
            activeRegionCode = scoped.activeRegionCode,
            activeAllowedRegionCodes = scoped.activeAllowedRegionCodes,
            permittedRegionsForActor = permittedRegionsForActor,
            canChooseUnassignedRegion = canChooseUnassignedRegion,
            defaultRegionCodeForNewEntry = defaultRegionForNewEntry,
            regionCustomerCounts = regionCustCounts,
            regionCreditCounts = regionCredCounts,
            regionStaffCounts = regionStaffCounts,
            allWorkspaceCustomersForSuperUser = if (effectiveRole == WorkspaceRole.SUPER_USER) modeCustomers else emptyList(),
            allWorkspaceProductsForSuperUser = if (effectiveRole == WorkspaceRole.SUPER_USER) modeProducts else emptyList(),
            allWorkspaceCreditsForSuperUser = if (effectiveRole == WorkspaceRole.SUPER_USER) modeCredits else emptyList(),
            todayActorCollectionAmount = todayActorCollections,
            todayActorVerifiedRemittance = todayVerifiedRemit,
            todayActorPendingRemittance = todayPendingRemit,
            todayActorRemainingRemittance = todayRemainingRemit,
            pendingRemittancesCount = pendingRemitCount,
            totalOutstandingReceivables = totalOutstanding,
            activeCreditsCount = activeCredits.size,
            paidOffCreditsCount = paidOffCount,
            todayInflow = todayIn,
            todayOutflow = todayOut,
            monthInflow = monthIn,
            monthOutflow = monthOut,
            dueReminders = reminders,
            overdueCount = overdueCount,
            dueTodayCount = dueTodayCount,
            monthlyChart = chartPoints,
            appMode = activeAppMode,
            canSwitchAppMode = canSwitchAppMode,
            staffAllowedAppMode = staffAllowedMode,
            dailyActiveCount = dailyActiveCount,
            weeklyActiveCount = weeklyActiveCount,
            monthlyActiveCount = monthlyActiveCount,
            registeredLoginRole = registeredLoginRole,
            linkedStaffUsernameHint = linkedStaffUsernameHint,
            isLinkingGoogleInvite = isLinkingGoogleInvite,
            registeredIdentities = registeredIdentities
        )
    }

    fun loginWithRole(
        role: WorkspaceRole,
        inputId: String,
        inputPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val data = currentSuccessData()
        val cleanId = inputId.trim()
        if (cleanId.isEmpty() || inputPassword.isEmpty()) {
            onResult(false, "User ID dan Password wajib diisi.")
            return
        }

        when (role) {
            WorkspaceRole.SUPER_USER -> {
                val activeGoogleEmail = currentUserEmail.ifBlank { data?.profile?.email.orEmpty() }.trim()
                val nowMillis = System.currentTimeMillis()

                // Brute-force lockout shield for Master Super User account
                if (isMasterGoogleOwner) {
                    val sec = masterSecurityState.value
                    if (sec.isCurrentlyLockedOut(nowMillis)) {
                        val remainSec = sec.remainingLockoutSeconds(nowMillis)
                        emitSound(SoundEvent.WARNING_ERROR)
                        onResult(false, "Keamanan aktif: terlalu banyak percobaan salah. Coba lagi dalam $remainSec detik.")
                        return
                    }
                }

                val accessStatus = StaffAuthConstants.evaluateSuperUserAccess(
                    activeGoogleEmail = activeGoogleEmail,
                    ownLicense = data?.ownSuperUserLicense,
                    nowMillis = nowMillis,
                    billingConfig = data?.superUserBillingConfig
                )
                when (accessStatus) {
                    is SuperUserAccessStatus.Maintenance -> {
                        emitSound(SoundEvent.WARNING_ERROR)
                        onResult(false, accessStatus.message)
                        return
                    }
                    is SuperUserAccessStatus.NotRegistered -> {
                        emitSound(SoundEvent.WARNING_ERROR)
                        onResult(
                            false,
                            "Akun Google ini belum terdaftar sebagai Super User aktif. Hubungi admin utama (${StaffAuthConstants.SUPER_USER_ID}) untuk menambahkan akun & waktu aktif."
                        )
                        return
                    }
                    is SuperUserAccessStatus.Inactive -> {
                        emitSound(SoundEvent.WARNING_ERROR)
                        val customReason = accessStatus.license.suspendReason.trim()
                        onResult(
                            false,
                            if (customReason.isNotEmpty()) {
                                "Akses Super User dinonaktifkan: $customReason"
                            } else {
                                "Akses Super User untuk akun ini sedang dinonaktifkan oleh admin utama."
                            }
                        )
                        return
                    }
                    is SuperUserAccessStatus.Expired -> {
                        emitSound(SoundEvent.WARNING_ERROR)
                        onResult(
                            false,
                            "Waktu penggunaan Super User telah habis pada ${FormatUtils.formatDateTime(accessStatus.license.expiresAtMillis)}. Akun tidak dapat login kembali sebelum waktunya ditambahkan oleh admin utama."
                        )
                        return
                    }
                    is SuperUserAccessStatus.MasterUnlimited,
                    is SuperUserAccessStatus.ActiveLicensed -> Unit
                }

                val customHash = data?.profile?.superUserPasswordHash?.takeIf { it.isNotBlank() }
                val licenseHash = (accessStatus as? SuperUserAccessStatus.ActiveLicensed)
                    ?.license?.passwordHash?.takeIf { it.isNotBlank() }

                viewModelScope.launch {
                    val verified = withContext(Dispatchers.Default) {
                        if (isMasterGoogleOwner) {
                            val idValid = cleanId.equals(StaffAuthConstants.SUPER_USER_ID, ignoreCase = true) ||
                                (activeGoogleEmail.isNotEmpty() && cleanId.equals(activeGoogleEmail, ignoreCase = true))
                            idValid && MasterSecurityManager.verifyMasterPassword(
                                inputPassword = inputPassword,
                                localCustomHash = masterSecurityState.value.customMasterPasswordHash,
                                cloudCustomHash = customHash
                            )
                        } else {
                            StaffAuthConstants.verifySuperUser(cleanId, inputPassword, customHash, activeGoogleEmail, licenseHash)
                        }
                    }

                    if (verified) {
                        val licensedName = (accessStatus as? SuperUserAccessStatus.ActiveLicensed)
                            ?.license?.displayName?.takeIf { it.isNotBlank() }
                        val resolvedDisplayName = data?.profile?.displayName
                            ?.takeIf { it.isNotBlank() }
                            ?: licensedName
                            ?: activeGoogleEmail.substringBefore("@").takeIf { it.isNotBlank() }
                            ?: "Super User"
                        if (isMasterGoogleOwner) {
                            customizationStore.resetMasterLoginFailures("Berhasil masuk via ID $cleanId")
                        }
                        customizationStore.saveStaffSession(
                            StaffSessionPreferences(
                                isLoggedIn = true,
                                firebaseUid = currentUserId,
                                role = WorkspaceRole.SUPER_USER,
                                staffAccountId = StaffAuthConstants.SUPER_USER_ACCOUNT_ID,
                                username = cleanId.lowercase(),
                                displayName = resolvedDisplayName,
                                parentAccountId = ""
                            )
                        )
                        _superUserFilterAccountId.value = null
                        emitSound(SoundEvent.RECORD_SAVED)
                        onResult(true, "Berhasil masuk sebagai Super User")
                    } else {
                        emitSound(SoundEvent.WARNING_ERROR)
                        if (isMasterGoogleOwner) {
                            val (attempts, lockUntil) = customizationStore.recordMasterLoginFailure("Sandi salah pada ID $cleanId")
                            val lockSec = if (lockUntil > System.currentTimeMillis()) {
                                ((lockUntil - System.currentTimeMillis() + 999L) / 1000L).toInt()
                            } else 0
                            val msg = if (lockSec > 0) {
                                "Sandi salah ($attempts kali). Login dikunci sementara selama $lockSec detik."
                            } else {
                                val left = (MasterSecurityManager.MAX_FAILED_ATTEMPTS - attempts).coerceAtLeast(1)
                                "ID atau Password Super User tidak cocok. Sisa $left percobaan sebelum kunci otomatis."
                            }
                            onResult(false, msg)
                        } else {
                            onResult(false, "ID atau Password Super User tidak cocok.")
                        }
                    }
                }
            }

            WorkspaceRole.USER, WorkspaceRole.COLEKTOR -> {
                val activeEmailNorm = currentUserEmail.trim().lowercase()
                if (data != null && data.registeredLoginRole != role) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    onResult(
                        false,
                        "Akun Google ini terdaftar khusus sebagai ${data.registeredLoginRole.labelId}."
                    )
                    return
                }
                val accounts = latestAllStaffAccounts
                val match = accounts.firstOrNull {
                    it.roleEnum() == role &&
                        (it.username.equals(cleanId, ignoreCase = true) ||
                            (it.googleEmail.isNotBlank() && it.googleEmail.equals(cleanId, ignoreCase = true)))
                }
                if (match == null) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    onResult(false, "Akun ${role.labelId} dengan ID \"$cleanId\" tidak ditemukan.")
                    return
                }
                if (match.googleEmail.isNotBlank() && activeEmailNorm.isNotBlank() &&
                    !match.googleEmail.equals(activeEmailNorm, ignoreCase = true)
                ) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    onResult(
                        false,
                        "Akun ini terdaftar khusus untuk email Google ${match.googleEmail}. Silakan login dengan akun Google tersebut."
                    )
                    return
                }
                if (!match.active) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    onResult(false, "Akun ini sedang dinonaktifkan oleh pengelola.")
                    return
                }
                if (StaffAuthConstants.sha256(inputPassword) != match.passwordHash) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    onResult(false, "Password salah. Periksa kembali sandi Anda.")
                    return
                }
                viewModelScope.launch {
                    customizationStore.saveStaffSession(
                        StaffSessionPreferences(
                            isLoggedIn = true,
                            firebaseUid = currentUserId,
                            role = role,
                            staffAccountId = match.id,
                            username = match.username,
                            displayName = match.displayName,
                            parentAccountId = if (role == WorkspaceRole.USER) match.id else match.parentAccountId
                        )
                    )
                    _superUserFilterAccountId.value = null
                    emitSound(SoundEvent.RECORD_SAVED)
                    onResult(true, "Selamat datang, ${match.displayName} (${role.labelId})")
                }
            }
        }
    }

    fun logoutStaffSession() {
        viewModelScope.launch {
            _superUserFilterAccountId.value = null
            customizationStore.clearStaffSession()
        }
    }

    fun setSuperUserTenantFilter(accountIdOrNull: String?) {
        val data = currentSuccessData()
        val role = data?.currentRole ?: currentRole()
        when (role) {
            WorkspaceRole.SUPER_USER -> {
                _superUserFilterAccountId.value = accountIdOrNull
            }
            WorkspaceRole.USER -> {
                // User can clear filter (null), filter by one of THEIR OWN Kolektors,
                // or filter by one of THEIR OWN permitted regions when assigned 2+ regions
                if (accountIdOrNull == null) {
                    _superUserFilterAccountId.value = null
                } else if (accountIdOrNull.startsWith(TenantIsolationEngine.COLLECTOR_FILTER_PREFIX)) {
                    val colId = accountIdOrNull.removePrefix(TenantIsolationEngine.COLLECTOR_FILTER_PREFIX)
                    val ownsCollector = data?.visibleStaffAccounts?.any { it.id == colId } == true
                    if (ownsCollector) {
                        _superUserFilterAccountId.value = accountIdOrNull
                    }
                } else if (accountIdOrNull.startsWith(TenantIsolationEngine.REGION_FILTER_PREFIX)) {
                    val regCode = TenantIsolationEngine.parseRegionFilterCode(accountIdOrNull)
                    val allowed = data?.activeAllowedRegionCodes.orEmpty()
                    if (!regCode.isNullOrEmpty() && allowed.any { it.equals(regCode, ignoreCase = true) }) {
                        _superUserFilterAccountId.value = accountIdOrNull
                    }
                }
            }
            WorkspaceRole.COLEKTOR -> {
                if (accountIdOrNull == null) {
                    _superUserFilterAccountId.value = null
                } else if (accountIdOrNull.startsWith(TenantIsolationEngine.REGION_FILTER_PREFIX)) {
                    val regCode = TenantIsolationEngine.parseRegionFilterCode(accountIdOrNull)
                    val allowed = data?.activeAllowedRegionCodes.orEmpty()
                    if (!regCode.isNullOrEmpty() && allowed.any { it.equals(regCode, ignoreCase = true) }) {
                        _superUserFilterAccountId.value = accountIdOrNull
                    }
                }
            }
        }
    }

    fun clearLastCreatedCreditForPdf() {
        _lastCreatedCreditForPdf.value = null
    }

    fun openReceipt(entry: CashflowEntry) {
        _selectedReceipt.value = entry
    }

    fun closeReceipt() {
        _selectedReceipt.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun toggleManualOfflineMode(offline: Boolean) {
        // 0ms synchronous state flip on caller thread — never wait for coroutine dispatch or gRPC socket teardown
        _manualOfflineMode.value = offline
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.setManualOffline(offline)
        emitSound(SoundEvent.MODE_SWITCH)
        syncJob?.cancel()
        networkToggleJob?.cancel()
        _isSyncingNow.value = false

        val hasInternet = networkMonitor.checkCurrentlyOnline()
        val pendingBefore = currentSuccessData()?.syncStatus?.pendingWritesCount ?: 0
        _snackbarMessage.value = when {
            offline -> "Mode Offline diaktifkan — data & fitur AI berjalan lokal di HP dan otomatis sinkron saat kembali online."
            !hasInternet -> "Mode Offline Manual dimatikan — menunggu koneksi internet untuk menyinkronkan ke cloud."
            pendingBefore > 0 -> "Mode Online aktif — menyinkronkan $pendingBefore data lokal ke cloud..."
            else -> "Mode Online aktif — memeriksa sinkronisasi cloud..."
        }

        networkToggleJob = viewModelScope.launch(Dispatchers.IO) {
            repository.setManualOfflineMode(offline)
            if (!offline) {
                if (!networkMonitor.checkCurrentlyOnline()) {
                    return@launch
                }
                _isSyncingNow.value = true
                try {
                    repository.syncPendingWritesNow(activeWorkspaceId())
                        .onSuccess {
                            _lastSyncedAtMillis.value = System.currentTimeMillis()
                            _snackbarMessage.value = if (pendingBefore > 0) {
                                "$pendingBefore data offline berhasil tersinkron ke cloud!"
                            } else {
                                "Mode Online aktif — semua data tersinkron dengan cloud!"
                            }
                        }
                        .onFailure { err ->
                            if (!_manualOfflineMode.value) {
                                _snackbarMessage.value = err.localizedMessage
                                    ?: "Sinkronisasi akan dilanjutkan otomatis saat koneksi stabil."
                            }
                        }
                } finally {
                    _isSyncingNow.value = false
                }
            }
        }
    }

    fun syncNow() {
        if (_isSyncingNow.value) {
            _snackbarMessage.value = "Sinkronisasi sedang berjalan, mohon tunggu sebentar..."
            return
        }
        if (_manualOfflineMode.value) {
            _snackbarMessage.value = "Matikan Mode Offline Manual untuk menyinkronkan ke cloud."
            return
        }
        if (!networkMonitor.checkCurrentlyOnline()) {
            _snackbarMessage.value = "Belum ada koneksi internet. Data lokal aman & akan otomatis sinkron saat online."
            return
        }
        syncJob?.cancel()
        syncJob = viewModelScope.launch(Dispatchers.IO) {
            val pending = currentSuccessData()?.syncStatus?.pendingWritesCount ?: 0
            _isSyncingNow.value = true
            try {
                repository.syncPendingWritesNow(activeWorkspaceId())
                    .onSuccess {
                        _lastSyncedAtMillis.value = System.currentTimeMillis()
                        triggerAutoBackupIfEnabled()
                        _snackbarMessage.value = if (pending > 0) {
                            "$pending data offline berhasil disinkronkan ke cloud!"
                        } else {
                            "Semua data sudah tersinkron dengan cloud"
                        }
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.localizedMessage
                            ?: "Sinkronisasi akan dilanjutkan otomatis saat koneksi stabil"
                    }
            } finally {
                _isSyncingNow.value = false
            }
        }
    }

    fun forceUnstickMutation(reason: String) {
        if (_isMutating.value) {
            _isMutating.value = false
            AppIntelligenceGuardian.recordStuckOperationRecovered(reason)
            _snackbarMessage.value = "Proses macet dipulihkan otomatis agar aplikasi tetap lancar."
        }
    }

    fun runLocalSelfHealPass(): SelfHealCheckResult {
        val stuckCleared = _isMutating.value || _isSyncingNow.value
        if (_isMutating.value) _isMutating.value = false
        if (_isSyncingNow.value) {
            syncJob?.cancel()
            _isSyncingNow.value = false
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.setManualOfflineMode(_manualOfflineMode.value)
                repository.reconcilePendingWritesFromCache(activeWorkspaceId())
            }
        }
        return SelfHealCheckResult(
            repairedIssuesCount = if (stuckCleared) 1 else 0,
            stuckStateCleared = stuckCleared,
            summary = if (stuckCleared) "Proses macet dipulihkan." else "Aplikasi dalam kondisi ringan & sehat."
        )
    }

    private fun triggerAutoBackupIfEnabled() {
        val data = currentSuccessData() ?: return
        if (data.permissions.canExportBackup) {
            _localBackupTriggerCount.value += 1
        }
    }

    fun saveDirectStaffAccount(
        accountId: String?,
        username: String,
        googleEmail: String = "",
        passwordPlain: String,
        existingPasswordHash: String,
        displayName: String,
        role: WorkspaceRole,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        active: Boolean,
        canCreateCustomer: Boolean,
        canEditCustomer: Boolean,
        canCreateProduct: Boolean,
        canCreateCredit: Boolean,
        canEditAgreement: Boolean,
        canCancelPayment: Boolean,
        canViewReports: Boolean,
        canExportBackup: Boolean,
        canAddCollector: Boolean,
        allowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.KREDIT,
        parentOverride: String? = null,
        regionCode: String = RegionCatalog.UNASSIGNED_CODE,
        allowedRegionCodes: List<String> = emptyList(),
        syncExistingDataToRegion: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        val myRole = data.currentRole
        val canProceed = when {
            myRole == WorkspaceRole.SUPER_USER -> true
            myRole == WorkspaceRole.USER && role == WorkspaceRole.COLEKTOR && data.permissions.canAddCollector -> true
            else -> false
        }
        if (!canProceed) {
            _snackbarMessage.value = "Anda tidak memiliki izin menambahkan akun ${role.labelId}."
            return
        }

        // Enforce Super Admin maxStaffAccounts quota for non-master Super Users when creating a new staff account
        if (accountId == null && !isMasterGoogleOwner) {
            val staffQuota = data.ownSuperUserLicense?.maxStaffAccounts ?: 0
            if (staffQuota > 0 && latestAllStaffAccounts.size >= staffQuota) {
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = "Kuota akun staf ($staffQuota akun) sudah penuh. Hubungi Super Admin untuk menambah kuota."
                return
            }
        }

        // When a User edits an existing staff account, strictly verify it is THEIR OWN Kolektor
        if (myRole == WorkspaceRole.USER && !accountId.isNullOrBlank()) {
            val target = latestAllStaffAccounts.find { it.id == accountId }
            if (target == null || target.roleEnum() != WorkspaceRole.COLEKTOR || target.parentAccountId != data.staffSession.staffAccountId) {
                _snackbarMessage.value = "Anda hanya dapat mengubah akun kolektor milik Anda sendiri."
                return
            }
        }

        // Check duplicate username across all workspace accounts (without exposing other accounts to UI)
        val cleanUser = username.trim()
        val cleanGoogleEmail = googleEmail.trim().lowercase().take(120)
        val duplicate = latestAllStaffAccounts.any {
            it.id != accountId && it.username.equals(cleanUser, ignoreCase = true)
        }
        val reservedGoogleEmail = currentUserEmail.ifBlank { data.profile?.email.orEmpty() }.trim()
        if (duplicate ||
            cleanUser.equals(StaffAuthConstants.SUPER_USER_ID, ignoreCase = true) ||
            (reservedGoogleEmail.isNotEmpty() && cleanUser.equals(reservedGoogleEmail, ignoreCase = true))
        ) {
            _snackbarMessage.value = "User ID \"$cleanUser\" sudah digunakan akun lain."
            return
        }

        // Validate Google email binding for Super User-created User & Kolektor accounts
        if (myRole == WorkspaceRole.SUPER_USER) {
            if (cleanGoogleEmail.isEmpty() || !cleanGoogleEmail.contains("@") || !cleanGoogleEmail.contains(".")) {
                _snackbarMessage.value = "Email Google akun ${role.labelId} wajib diisi dengan format email yang valid."
                return
            }
            if (reservedGoogleEmail.isNotEmpty() && cleanGoogleEmail.equals(reservedGoogleEmail, ignoreCase = true)) {
                _snackbarMessage.value = "Email Google tidak boleh sama dengan email Super User Anda sendiri."
                return
            }
            val duplicateEmail = latestAllStaffAccounts.any {
                it.id != accountId && it.googleEmail.isNotBlank() && it.googleEmail.equals(cleanGoogleEmail, ignoreCase = true)
            }
            if (duplicateEmail) {
                _snackbarMessage.value = "Email Google \"$cleanGoogleEmail\" sudah terdaftar pada akun lain."
                return
            }
        } else if (cleanGoogleEmail.isNotEmpty()) {
            if (!cleanGoogleEmail.contains("@") || !cleanGoogleEmail.contains(".")) {
                _snackbarMessage.value = "Format email Google tidak valid."
                return
            }
            val duplicateEmail = latestAllStaffAccounts.any {
                it.id != accountId && it.googleEmail.isNotBlank() && it.googleEmail.equals(cleanGoogleEmail, ignoreCase = true)
            }
            if (duplicateEmail) {
                _snackbarMessage.value = "Email Google \"$cleanGoogleEmail\" sudah terdaftar pada akun lain."
                return
            }
        }

        val resolvedParent = when {
            role == WorkspaceRole.USER -> StaffAuthConstants.SUPER_USER_ACCOUNT_ID
            myRole == WorkspaceRole.USER -> data.staffSession.staffAccountId
            !parentOverride.isNullOrBlank() -> parentOverride
            else -> StaffAuthConstants.SUPER_USER_ACCOUNT_ID
        }
        val resolvedAllowedMode = if (myRole == WorkspaceRole.SUPER_USER) {
            val superUserLimit = if (!isMasterGoogleOwner) {
                data.ownSuperUserLicense?.allowedAppModeEnum() ?: StaffAllowedAppMode.BOTH
            } else {
                StaffAllowedAppMode.BOTH
            }
            if (superUserLimit == StaffAllowedAppMode.BOTH) allowedAppMode else superUserLimit
        } else {
            data.activeStaffAccount?.allowedAppModeEnum() ?: StaffAllowedAppMode.KREDIT
        }
        // Only Super User can assign Wilayah (single or multiple); when a User adds a Kolektor, inherit the User's own permitted Wilayah
        val resolvedAllowedRegions = if (myRole == WorkspaceRole.SUPER_USER) {
            RegionCatalog.normalizeCodeList(allowedRegionCodes, regionCode)
        } else {
            data.activeAllowedRegionCodes
        }
        val resolvedRegionCode = resolvedAllowedRegions.firstOrNull().orEmpty()

        val wsId = activeWorkspaceId()
        val storeName = data.profile?.storeName?.ifBlank { "Usaha Kredit" } ?: "Usaha Kredit"
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveStaffAccount(
                workspaceId = wsId,
                accountId = accountId,
                username = cleanUser,
                passwordPlainOrEmpty = passwordPlain,
                existingPasswordHash = existingPasswordHash,
                displayName = displayName,
                role = role,
                parentAccountId = resolvedParent,
                phone = phone,
                ktpNumber = ktpNumber,
                address = address,
                facePhotoBase64 = facePhotoBase64,
                ktpPhotoBase64 = ktpPhotoBase64,
                active = active,
                canCreateCustomer = if (role == WorkspaceRole.COLEKTOR) false else canCreateCustomer,
                canEditCustomer = if (role == WorkspaceRole.COLEKTOR) false else canEditCustomer,
                canCreateProduct = if (role == WorkspaceRole.COLEKTOR) false else canCreateProduct,
                canCreateCredit = if (role == WorkspaceRole.COLEKTOR) false else canCreateCredit,
                canEditAgreement = if (role == WorkspaceRole.COLEKTOR) false else canEditAgreement,
                canCancelPayment = if (role == WorkspaceRole.COLEKTOR) false else canCancelPayment,
                canViewReports = canViewReports,
                canExportBackup = if (role == WorkspaceRole.COLEKTOR) false else canExportBackup,
                canAddCollector = if (role == WorkspaceRole.COLEKTOR) false else canAddCollector,
                allowedAppMode = resolvedAllowedMode,
                regionCode = resolvedRegionCode,
                allowedRegionCodes = resolvedAllowedRegions,
                googleEmail = cleanGoogleEmail
            )
            // Link the registered Google email to this Super User workspace automatically via workspaceInvites / members
            if (res.isSuccess && myRole == WorkspaceRole.SUPER_USER && cleanGoogleEmail.isNotBlank()) {
                val existingMember = data.members.firstOrNull {
                    it.email.equals(cleanGoogleEmail, ignoreCase = true)
                }
                if (existingMember != null) {
                    if (existingMember.roleEnum() != role) {
                        accessRepository.updateMemberRole(wsId, existingMember.memberUid, role)
                    }
                    if (existingMember.active != active) {
                        accessRepository.toggleMemberActive(wsId, existingMember.memberUid, active)
                    }
                } else {
                    val existingPendingInvite = data.sentInvites.firstOrNull {
                        it.targetEmail.equals(cleanGoogleEmail, ignoreCase = true) &&
                            it.statusEnum() == InviteStatus.PENDING
                    }
                    if (existingPendingInvite == null) {
                        accessRepository.inviteMember(
                            workspaceId = wsId,
                            workspaceName = storeName,
                            targetEmail = cleanGoogleEmail,
                            targetName = displayName,
                            role = role
                        )
                    } else if (existingPendingInvite.roleEnum() != role) {
                        accessRepository.revokeInvite(existingPendingInvite.id)
                        accessRepository.inviteMember(
                            workspaceId = wsId,
                            workspaceName = storeName,
                            targetEmail = cleanGoogleEmail,
                            targetName = displayName,
                            role = role
                        )
                    }
                }
            }
            // When Super User updates an existing User/Kolektor's regions and syncExistingDataToRegion is enabled,
            // move any owned records outside their newly permitted regions to their primary Wilayah.
            if (res.isSuccess && myRole == WorkspaceRole.SUPER_USER && !accountId.isNullOrBlank() && syncExistingDataToRegion) {
                val allowedSet = resolvedAllowedRegions.toSet()
                val needsMove: (String) -> Boolean = { raw ->
                    val norm = RegionCatalog.normalizeCode(raw)
                    if (allowedSet.isEmpty()) norm.isNotEmpty() else norm !in allowedSet
                }
                val ownedCustIds = latestAllCustomers
                    .filter { it.ownerAccountId == accountId && needsMove(it.regionCode) }
                    .map { it.id }
                val ownedProdIds = latestAllProducts
                    .filter { it.ownerAccountId == accountId && needsMove(it.regionCode) }
                    .map { it.id }
                val ownedCredIds = latestAllCredits
                    .filter { (it.ownerAccountId == accountId || it.assignedCollectorId == accountId) && needsMove(it.regionCode) }
                    .map { it.id }
                val ownedPayIds = latestAllPayments
                    .filter { (it.ownerAccountId == accountId || it.recordedByAccountId == accountId) && needsMove(it.regionCode) }
                    .map { it.id }
                val ownedRemitIds = latestAllRemittances
                    .filter { it.senderAccountId == accountId && needsMove(it.regionCode) }
                    .map { it.id }
                if (ownedCustIds.isNotEmpty() || ownedProdIds.isNotEmpty() || ownedCredIds.isNotEmpty() || ownedPayIds.isNotEmpty() || ownedRemitIds.isNotEmpty()) {
                    repository.assignRecordsToRegion(
                        workspaceId = wsId,
                        regionCode = resolvedRegionCode,
                        customerIds = ownedCustIds,
                        productIds = ownedProdIds,
                        creditIds = ownedCredIds,
                        paymentIds = ownedPayIds,
                        remittanceIds = ownedRemitIds
                    )
                }
            }
            _isMutating.value = false
            res.onSuccess {
                val regionSuffix = if (resolvedAllowedRegions.isNotEmpty()) {
                    val labels = resolvedAllowedRegions.joinToString(", ") { code ->
                        RegionCatalog.shortLabelForCode(data.availableRegions, code)
                    }
                    " • $labels"
                } else ""
                val emailSuffix = if (cleanGoogleEmail.isNotBlank()) " • $cleanGoogleEmail" else ""
                _snackbarMessage.value = if (accountId == null) {
                    "Akun ${role.labelId} \"$displayName\" berhasil didaftarkan ($emailSuffix${if (regionSuffix.isNotEmpty()) regionSuffix else ""})".replace("($emailSuffix", "(${cleanGoogleEmail.ifBlank { resolvedAllowedMode.shortLabel }}")
                } else {
                    "Data, email Google & akses akun \"$displayName\" diperbarui$regionSuffix"
                }
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan akun staf"
            }
        }
    }

    fun deleteDirectStaffAccount(accountId: String) {
        val data = currentSuccessData() ?: return
        val myRole = data.currentRole
        val allowed = when {
            myRole == WorkspaceRole.SUPER_USER -> true
            myRole == WorkspaceRole.USER && data.permissions.canAddCollector -> {
                val target = latestAllStaffAccounts.find { it.id == accountId }
                target != null &&
                    target.roleEnum() == WorkspaceRole.COLEKTOR &&
                    target.parentAccountId == data.staffSession.staffAccountId
            }
            else -> false
        }
        if (!allowed) {
            _snackbarMessage.value = "Anda hanya dapat menghapus akun kolektor milik Anda sendiri."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteStaffAccount(wsId, accountId)
            _isMutating.value = false
            res.onSuccess {
                if (_superUserFilterAccountId.value == TenantIsolationEngine.collectorFilterKey(accountId) ||
                    _superUserFilterAccountId.value == accountId
                ) {
                    _superUserFilterAccountId.value = null
                }
                _snackbarMessage.value = "Akun staf dihapus"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus akun"
            }
        }
    }

    fun editOwnAccountProfile(
        displayName: String,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        newPasswordPlain: String?,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            if (data.currentRole == WorkspaceRole.SUPER_USER) {
                val res = repository.updateSuperUserAccountProfile(
                    workspaceId = wsId,
                    phone = phone,
                    ktpNumber = ktpNumber,
                    address = address,
                    facePhotoBase64 = facePhotoBase64,
                    ktpPhotoBase64 = ktpPhotoBase64,
                    newPasswordPlain = newPasswordPlain
                )
                _isMutating.value = false
                res.onSuccess {
                    _snackbarMessage.value = "Profil akun Super User berhasil diperbarui"
                    onDone()
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui akun"
                }
            } else {
                val staff = data.activeStaffAccount
                if (staff == null) {
                    _isMutating.value = false
                    _snackbarMessage.value = "Data akun aktif tidak ditemukan."
                    return@launch
                }
                val res = repository.saveStaffAccount(
                    workspaceId = wsId,
                    accountId = staff.id,
                    username = staff.username,
                    passwordPlainOrEmpty = newPasswordPlain.orEmpty(),
                    existingPasswordHash = staff.passwordHash,
                    displayName = displayName.ifBlank { staff.displayName },
                    role = staff.roleEnum(),
                    parentAccountId = staff.parentAccountId,
                    phone = phone,
                    ktpNumber = ktpNumber,
                    address = address,
                    facePhotoBase64 = facePhotoBase64,
                    ktpPhotoBase64 = ktpPhotoBase64,
                    active = staff.active,
                    canCreateCustomer = staff.canCreateCustomer,
                    canEditCustomer = staff.canEditCustomer,
                    canCreateProduct = staff.canCreateProduct,
                    canCreateCredit = staff.canCreateCredit,
                    canEditAgreement = staff.canEditAgreement,
                    canCancelPayment = staff.canCancelPayment,
                    canViewReports = staff.canViewReports,
                    canExportBackup = staff.canExportBackup,
                    canAddCollector = staff.canAddCollector,
                    allowedAppMode = staff.allowedAppModeEnum(),
                    regionCode = staff.regionCode,
                    allowedRegionCodes = staff.effectiveAllowedRegionCodes(),
                    googleEmail = staff.googleEmail
                )
                _isMutating.value = false
                res.onSuccess {
                    customizationStore.saveStaffSession(
                        data.staffSession.copy(
                            firebaseUid = currentUserId,
                            displayName = displayName.ifBlank { staff.displayName }
                        )
                    )
                    _snackbarMessage.value = "Profil akun Anda berhasil diperbarui"
                    onDone()
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui profil akun"
                }
            }
        }
    }

    fun switchWorkspace(targetWorkspaceId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.setActiveWorkspace(currentUserId, targetWorkspaceId)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = if (targetWorkspaceId == currentUserId) {
                    "Beralih ke toko pribadi"
                } else {
                    "Beralih ruang kerja toko"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal berpindah toko"
            }
        }
    }

    fun inviteMember(email: String, name: String, role: WorkspaceRole, onDone: () -> Unit = {}) {
        if (!currentRole().canManageTeam) {
            _snackbarMessage.value = "Hanya Super User yang dapat mengundang anggota."
            return
        }
        val data = currentSuccessData() ?: return
        val storeName = data.profile?.storeName?.ifBlank { "Toko BukuKredit" } ?: "Toko BukuKredit"
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.inviteMember(data.activeWorkspaceId, storeName, email, name, role)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Undangan ${role.labelId} dikirim ke $email"
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengirim undangan"
            }
        }
    }

    fun acceptInvite(invite: WorkspaceInvite) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.acceptInvite(invite)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Bergabung ke ${invite.workspaceName} sebagai ${invite.roleEnum().labelId}"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menerima undangan"
            }
        }
    }

    fun revokeInvite(inviteId: String) {
        if (!currentRole().canManageTeam) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.revokeInvite(inviteId)
            _isMutating.value = false
            res.onSuccess { _snackbarMessage.value = "Undangan dicabut" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Gagal mencabut undangan" }
        }
    }

    fun updateMemberRole(memberUid: String, role: WorkspaceRole) {
        if (!currentRole().canManageTeam) return
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.updateMemberRole(wsId, memberUid, role)
            _isMutating.value = false
            res.onSuccess { _snackbarMessage.value = "Peran anggota diubah menjadi ${role.labelId}" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Gagal mengubah peran" }
        }
    }

    fun toggleMemberActive(memberUid: String, active: Boolean) {
        if (!currentRole().canManageTeam) return
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.toggleMemberActive(wsId, memberUid, active)
            _isMutating.value = false
            res.onSuccess { _snackbarMessage.value = if (active) "Akses anggota diaktifkan" else "Akses anggota dinonaktifkan" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Gagal mengubah status" }
        }
    }

    fun removeMember(memberUid: String) {
        if (!currentRole().canManageTeam) return
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.removeMember(wsId, memberUid)
            _isMutating.value = false
            res.onSuccess { _snackbarMessage.value = "Akses anggota dihapus" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus anggota" }
        }
    }

    fun leaveWorkspace(workspaceId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.leaveWorkspace(currentUserId, workspaceId)
            _isMutating.value = false
            res.onSuccess { _snackbarMessage.value = "Keluar dari toko kolaborasi" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Gagal keluar dari toko" }
        }
    }

    fun saveCustomer(
        customerId: String?,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        notes: String,
        facePhotoBase64: String = "",
        ktpPhotoBase64: String = "",
        signatureBase64: String = "",
        regionCode: String? = null,
        onSaved: (String) -> Unit = {}
    ) {
        val activeMode = currentAppMode()
        val personWord = if (activeMode == AppOperatingMode.HUTANG_PIUTANG) "debitur" else "pelanggan"
        val perms = currentPermissions()
        val allowed = if (customerId == null) perms.canCreateCustomer else perms.canEditCustomer
        if (!allowed) {
            _snackbarMessage.value = "Akun Anda tidak memiliki izin menyimpan data $personWord."
            return
        }
        val wsId = activeWorkspaceId()
        val ownerId = currentTenantOwnerId()
        val existingCustomer = if (!customerId.isNullOrBlank()) {
            latestAllCustomers.find { it.id == customerId }
        } else null
        val resolvedRegionCode = resolvePermittedRegionForWrite(
            requestedRegionCode = regionCode,
            fallbackRegionCode = existingCustomer?.regionCode.orEmpty()
        )
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeName = if (strictSanitize) InputSanitizer.sanitizeText(name, maxLength = 120) else name.trim()
        val safeKtp = if (strictSanitize) InputSanitizer.sanitizeNik(ktpNumber) else ktpNumber.trim()
        val safePhone = if (strictSanitize) InputSanitizer.sanitizePhone(phone) else phone.trim()
        val safeAddress = if (strictSanitize) InputSanitizer.sanitizeText(address, maxLength = 300, allowNewlines = true) else address.trim()
        val safeNotes = if (strictSanitize) InputSanitizer.sanitizeText(notes, maxLength = 500, allowNewlines = true) else notes.trim()
        if (safeName.isBlank()) {
            _snackbarMessage.value = "Nama $personWord tidak boleh kosong."
            return
        }
        val identityValidation = CustomerIdentityValidator.validateCustomerInput(
            name = safeName,
            ktpNumber = safeKtp,
            phone = safePhone,
            email = "",
            registeredIdentities = latestRegisteredIdentities,
            editingCustomer = existingCustomer
        )
        if (identityValidation.hasConflict) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = identityValidation.summaryNotificationMessage()
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveCustomer(
                workspaceId = wsId,
                ownerAccountId = ownerId,
                customerId = customerId,
                name = safeName,
                ktpNumber = safeKtp,
                phone = safePhone,
                address = safeAddress,
                notes = safeNotes,
                facePhotoBase64 = facePhotoBase64,
                ktpPhotoBase64 = ktpPhotoBase64,
                signatureBase64 = signatureBase64,
                appMode = activeMode,
                regionCode = resolvedRegionCode,
                updateRegionCode = regionCode != null
            )
            _isMutating.value = false
            res.onSuccess { id ->
                _snackbarMessage.value = if (customerId == null) {
                    if (activeMode == AppOperatingMode.HUTANG_PIUTANG) "Debitur ditambahkan" else "Pelanggan ditambahkan"
                } else {
                    if (activeMode == AppOperatingMode.HUTANG_PIUTANG) "Data debitur diperbarui" else "Data pelanggan diperbarui"
                }
                emitSound(SoundEvent.RECORD_SAVED)
                triggerAutoBackupIfEnabled()
                onSaved(id)
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan $personWord"
            }
        }
    }

    fun deleteCustomer(customerId: String) {
        if (!currentPermissions().canDeleteRecords) {
            _snackbarMessage.value = "Hanya Super User yang dapat menghapus pelanggan."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteCustomer(wsId, customerId)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Data pelanggan beserta seluruh riwayat kredit & pembayaran dihapus"
                triggerAutoBackupIfEnabled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus pelanggan"
            }
        }
    }

    fun saveProduct(
        productId: String?,
        name: String,
        category: String,
        cashPrice: Long,
        creditMarginPercent: Double,
        defaultCreditPrice: Long,
        stock: Long,
        photoBase64: String = "",
        onSaved: (String) -> Unit = {}
    ) {
        val activeMode = currentAppMode()
        val itemWord = if (activeMode == AppOperatingMode.HUTANG_PIUTANG) "paket pinjaman" else "barang"
        if (!currentPermissions().canCreateProduct) {
            _snackbarMessage.value = "Akun Anda tidak memiliki izin mengubah $itemWord."
            return
        }
        val wsId = activeWorkspaceId()
        val ownerId = currentTenantOwnerId()
        val actorRegionCode = currentActorRegionCode()
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeName = if (strictSanitize) InputSanitizer.sanitizeText(name, maxLength = 120) else name.trim()
        val safeCategory = if (strictSanitize) InputSanitizer.sanitizeText(category, maxLength = 80) else category.trim()
        if (safeName.isBlank()) {
            _snackbarMessage.value = "Nama $itemWord tidak boleh kosong."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveProduct(
                workspaceId = wsId,
                ownerAccountId = ownerId,
                productId = productId,
                name = safeName,
                category = safeCategory,
                cashPrice = cashPrice.coerceAtLeast(0L),
                creditMarginPercent = creditMarginPercent.coerceIn(0.0, 500.0),
                defaultCreditPrice = defaultCreditPrice.coerceAtLeast(0L),
                stock = stock.coerceAtLeast(0L),
                photoBase64 = photoBase64,
                appMode = activeMode,
                regionCode = actorRegionCode
            )
            _isMutating.value = false
            res.onSuccess { id ->
                _snackbarMessage.value = if (productId == null) {
                    if (activeMode == AppOperatingMode.HUTANG_PIUTANG) "Paket pinjaman ditambahkan" else "Barang ditambahkan"
                } else {
                    if (activeMode == AppOperatingMode.HUTANG_PIUTANG) "Paket pinjaman diperbarui" else "Data barang diperbarui"
                }
                emitSound(SoundEvent.RECORD_SAVED)
                triggerAutoBackupIfEnabled()
                onSaved(id)
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan $itemWord"
            }
        }
    }

    fun deleteProduct(productId: String) {
        if (!currentPermissions().canDeleteRecords) {
            _snackbarMessage.value = "Hanya Super User yang dapat menghapus barang."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteProduct(wsId, productId)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Barang dihapus"
                triggerAutoBackupIfEnabled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus barang"
            }
        }
    }

    fun createCreditContract(
        customer: Customer,
        customerKtpNumber: String,
        product: ProductItem,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        startDateMillis: Long,
        dpMethod: PaymentMethod,
        firstDueDateMillis: Long? = null,
        finalDueDateMillis: Long? = null,
        customInstallmentAmount: Long? = null,
        handoverPhotoBase64: String = "",
        agreementTemplateId: String = "FIDUSIA_KUHPERDATA",
        agreementText: String = "",
        customerSignatureBase64: String = "",
        firstPartySignatureBase64: String = "",
        witness1Name: String = "",
        witness1SignatureBase64: String = "",
        witness2Name: String = "",
        witness2SignatureBase64: String = "",
        assignedCollectorId: String = "",
        contractType: ContractType = ContractType.KREDIT,
        regionCode: String? = null,
        onCreated: (CreditContract) -> Unit = {}
    ) {
        val activeMode = currentAppMode()
        val effectiveType = if (activeMode == AppOperatingMode.HUTANG_PIUTANG) ContractType.HUTANG else ContractType.KREDIT
        val isHutang = effectiveType == ContractType.HUTANG
        val typeWord = if (isHutang) "hutang" else "kredit"
        if (!currentPermissions().canCreateCredit) {
            _snackbarMessage.value = "Akun Anda tidak dapat membuat kontrak $typeWord baru."
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val resolvedKtpInput = customerKtpNumber.trim().ifBlank { customer.ktpNumber.trim() }
        val normalizedKtp = FormatUtils.normalizeKtp(
            if (strictSanitize) InputSanitizer.sanitizeNik(resolvedKtpInput) else resolvedKtpInput
        )
        if (normalizedKtp.length < 8) {
            _snackbarMessage.value = "Nomor KTP wajib diisi (minimal 8 digit)."
            return
        }
        AppIntelligenceGuardian.validateTransactionAmount("kontrak $typeWord", totalPrice)?.let { errMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = errMsg
            return
        }
        if (downPayment < 0L || downPayment > totalPrice) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Uang muka (DP) tidak boleh negatif atau melebihi total harga."
            return
        }
        AppIntelligenceGuardian.checkAndRecordTransactionFingerprint(
            actionLabel = "Kontrak $typeWord",
            fingerprintKey = "credit:${customer.id}:$normalizedKtp:${product.id}:$totalPrice:$downPayment"
        )?.let { dupMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = dupMsg
            return
        }
        // HARD RULE: Setiap satu Nomor KTP hanya bisa mengajukan SATU KALI di dalam mode yang sedang aktif
        val alreadyExists = latestAllCredits.any { existing ->
            existing.appModeEnum() == activeMode &&
                FormatUtils.normalizeKtp(existing.customerKtpNumber) == normalizedKtp
        }
        if (alreadyExists) {
            _snackbarMessage.value = "Pengajuan ditolak: Nomor KTP $normalizedKtp sudah pernah mengajukan $typeWord di mode ini (1 KTP hanya 1 kali $typeWord)."
            return
        }

        val safeAgreementText = if (strictSanitize) {
            InputSanitizer.sanitizeText(agreementText, maxLength = 8_000, allowNewlines = true)
        } else {
            agreementText.trim()
        }
        val safeWitness1 = if (strictSanitize) InputSanitizer.sanitizeText(witness1Name, maxLength = 100) else witness1Name.trim()
        val safeWitness2 = if (strictSanitize) InputSanitizer.sanitizeText(witness2Name, maxLength = 100) else witness2Name.trim()

        val wsId = activeWorkspaceId()
        val ownerId = currentTenantOwnerId()
        val actorId = currentActorAccountId()
        val actorName = currentActorDisplayName()
        // Ensure non-Super User can only assign to their own Kolektor
        val validAssignedCollector = if (assignedCollectorId.isBlank()) {
            ""
        } else if (currentRole() == WorkspaceRole.SUPER_USER) {
            assignedCollectorId.trim()
        } else {
            val isOwnCollector = currentSuccessData()?.visibleStaffAccounts?.any {
                it.id == assignedCollectorId && it.roleEnum() == WorkspaceRole.COLEKTOR
            } == true
            if (isOwnCollector) assignedCollectorId.trim() else ""
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.createCreditContract(
                userId = wsId,
                ownerAccountId = ownerId,
                assignedCollectorId = validAssignedCollector,
                recordedByAccountId = actorId,
                customer = customer,
                customerKtpNumber = normalizedKtp,
                product = product,
                totalPrice = totalPrice,
                downPayment = downPayment,
                frequency = frequency,
                totalInstallments = totalInstallments,
                startDateMillis = startDateMillis,
                dpMethod = dpMethod,
                firstDueDateMillis = firstDueDateMillis,
                finalDueDateMillis = finalDueDateMillis,
                customInstallmentAmount = customInstallmentAmount,
                handoverPhotoBase64 = handoverPhotoBase64,
                agreementTemplateId = agreementTemplateId,
                agreementText = safeAgreementText,
                customerSignatureBase64 = customerSignatureBase64.ifBlank { customer.signatureBase64 },
                firstPartySignatureBase64 = firstPartySignatureBase64.ifBlank {
                    currentSuccessData()?.profile?.firstPartySignatureBase64.orEmpty()
                },
                witness1Name = safeWitness1.ifBlank {
                    currentSuccessData()?.profile?.defaultWitness1Name.orEmpty().trim()
                },
                witness1SignatureBase64 = witness1SignatureBase64.ifBlank {
                    currentSuccessData()?.profile?.defaultWitness1SignatureBase64.orEmpty()
                },
                witness2Name = safeWitness2.ifBlank {
                    currentSuccessData()?.profile?.defaultWitness2Name.orEmpty().trim()
                },
                witness2SignatureBase64 = witness2SignatureBase64.ifBlank {
                    currentSuccessData()?.profile?.defaultWitness2SignatureBase64.orEmpty()
                },
                actorNameOverride = actorName,
                contractType = effectiveType,
                appMode = activeMode,
                regionCode = resolvePermittedRegionForWrite(
                    requestedRegionCode = regionCode,
                    fallbackRegionCode = customer.regionCode
                )
            )
            _isMutating.value = false
            res.onSuccess { created ->
                _snackbarMessage.value = if (isHutang) {
                    "Kontrak, perjanjian & PDF hutang piutang berhasil disimpan"
                } else {
                    "Kontrak, perjanjian & PDF kredit berhasil disimpan"
                }
                _lastCreatedCreditForPdf.value = created.contract
                emitSound(SoundEvent.RECORD_SAVED)
                triggerAutoBackupIfEnabled()
                if (created.dpReceipt != null) {
                    _selectedReceipt.value = created.dpReceipt
                }
                onCreated(created.contract)
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mencatat $typeWord"
            }
        }
    }

    fun updateCreditAgreement(
        creditId: String,
        agreementText: String,
        customerSignatureBase64: String? = null,
        firstPartySignatureBase64: String? = null,
        witness1Name: String? = null,
        witness1SignatureBase64: String? = null,
        witness2Name: String? = null,
        witness2SignatureBase64: String? = null
    ) {
        if (!currentPermissions().canEditAgreement) {
            _snackbarMessage.value = "Akun Anda tidak memiliki izin mengubah perjanjian kredit."
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeAgreementText = if (strictSanitize) {
            InputSanitizer.sanitizeText(agreementText, maxLength = 8_000, allowNewlines = true)
        } else {
            agreementText.trim()
        }
        val safeWitness1 = witness1Name?.let {
            if (strictSanitize) InputSanitizer.sanitizeText(it, maxLength = 100) else it.trim()
        }
        val safeWitness2 = witness2Name?.let {
            if (strictSanitize) InputSanitizer.sanitizeText(it, maxLength = 100) else it.trim()
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateCreditAgreement(
                userId = wsId,
                creditId = creditId,
                agreementText = safeAgreementText,
                customerSignatureBase64 = customerSignatureBase64,
                firstPartySignatureBase64 = firstPartySignatureBase64,
                witness1Name = safeWitness1,
                witness1SignatureBase64 = witness1SignatureBase64,
                witness2Name = safeWitness2,
                witness2SignatureBase64 = witness2SignatureBase64
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Perjanjian kredit berhasil diperbarui"
                triggerAutoBackupIfEnabled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui perjanjian kredit"
            }
        }
    }

    fun resolveCustomerPaymentCodeFor(
        customerId: String,
        mode: AppOperatingMode = currentAppMode()
    ): String {
        val cust = latestAllCustomers.firstOrNull { it.id == customerId }
        return CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
            workspaceId = activeWorkspaceId(),
            customerId = customerId,
            appMode = mode,
            existingCode = cust?.paymentCode.orEmpty()
        )
    }

    fun recordInstallmentPayment(
        credit: CreditContract,
        amountPaid: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        midtransOrderId: String = "",
        onPaid: (CashflowEntry) -> Unit = {}
    ) {
        AppIntelligenceGuardian.validateTransactionAmount(
            actionLabel = "pembayaran cicilan",
            amount = amountPaid,
            maxReferenceAmount = credit.remainingBalance.takeIf { it > 0L }
        )?.let { errMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = errMsg
            return
        }
        AppIntelligenceGuardian.checkAndRecordTransactionFingerprint(
            actionLabel = "Bayar Cicilan",
            fingerprintKey = "pay:${credit.id}:$amountPaid:${paymentMethod.name}"
        )?.let { dupMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = dupMsg
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeNotes = if (strictSanitize) InputSanitizer.sanitizeText(notes, maxLength = 400, allowNewlines = true) else notes.trim()
        val wsId = activeWorkspaceId()
        val ownerId = credit.ownerAccountId.ifBlank { currentTenantOwnerId() }
        val actorId = currentActorAccountId()
        val actorName = currentActorDisplayName()
        val customerPayCode = if (currentSuccessData()?.canUseMidtrans == true) {
            resolveCustomerPaymentCodeFor(credit.customerId, credit.appModeEnum())
        } else {
            ""
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.recordInstallmentPayment(
                userId = wsId,
                ownerAccountId = ownerId,
                recordedByAccountId = actorId,
                credit = credit,
                amountPaid = amountPaid,
                paymentMethod = paymentMethod,
                notes = safeNotes,
                actorNameOverride = actorName,
                customerPaymentCode = customerPayCode,
                midtransOrderId = midtransOrderId
            )
            _isMutating.value = false
            res.onSuccess { receipt ->
                _snackbarMessage.value = when {
                    receipt.remainingAfterPayment == 0L && credit.isHutang() -> "Pembayaran dicatat — Hutang LUNAS!"
                    receipt.remainingAfterPayment == 0L -> "Pembayaran dicatat — Kredit LUNAS!"
                    credit.isHutang() -> "Pembayaran angsuran hutang berhasil dicatat"
                    else -> "Pembayaran cicilan berhasil dicatat"
                }
                _selectedReceipt.value = receipt
                emitSound(
                    if (receipt.remainingAfterPayment == 0L) SoundEvent.PAID_OFF_LUNAS
                    else SoundEvent.PAYMENT_SUCCESS
                )
                triggerAutoBackupIfEnabled()
                onPaid(receipt)
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mencatat pembayaran"
            }
        }
    }

    fun createMidtransInstallmentCharge(
        credit: CreditContract,
        amountPaid: Long,
        paymentMethod: PaymentMethod,
        channel: MidtransChannel,
        notes: String,
        onCreated: (MidtransTransaction) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val data = currentSuccessData()
        if (data?.canUseMidtrans != true) {
            val msg = "Fitur Midtrans hanya aktif untuk akun Super User Utama serta User dan Kolektor terkait."
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = msg
            onError(msg)
            return
        }
        if (paymentMethod == PaymentMethod.TUNAI) {
            onError("Pilih metode Transfer, VA, atau QR / QRIS untuk pembayaran Midtrans.")
            return
        }
        AppIntelligenceGuardian.validateTransactionAmount(
            actionLabel = "tagihan Midtrans",
            amount = amountPaid,
            maxReferenceAmount = credit.remainingBalance.takeIf { it > 0L }
        )?.let { errMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = errMsg
            onError(errMsg)
            return
        }
        if (amountPaid < 1000L) {
            val msg = "Nominal pembayaran Midtrans minimal Rp 1.000."
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = msg
            onError(msg)
            return
        }
        val isOnlineNow = (data?.syncStatus?.let { !it.isManualOfflineMode && it.isNetworkOnline } != false) &&
            networkMonitor.checkCurrentlyOnline()
        if (!isOnlineNow) {
            val msg = "Sedang offline — hubungkan internet untuk membuat kode bayar Midtrans, atau klik 'Catat Manual & Cetak Struk'."
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = msg
            onError(msg)
            return
        }
        MidtransPaymentService.configurationWarningMessage()?.let { msg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = msg
            onError(msg)
            return
        }

        val wsId = activeWorkspaceId()
        val creditMode = credit.appModeEnum()
        val customer = latestAllCustomers.firstOrNull { it.id == credit.customerId }
        val isolatedPayCode = CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
            workspaceId = wsId,
            customerId = credit.customerId,
            appMode = creditMode,
            existingCode = customer?.paymentCode.orEmpty()
        )
        val ownerId = credit.ownerAccountId.ifBlank { currentTenantOwnerId() }
        val actorId = currentActorAccountId()
        val actorName = currentActorDisplayName()
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeNotes = if (strictSanitize) InputSanitizer.sanitizeText(notes, maxLength = 200, allowNewlines = false) else notes.trim()
        val effectiveChannel = if (paymentMethod == PaymentMethod.QRIS) MidtransChannel.QRIS else channel
        val grossUpBreakdown = MidtransFeeCalculator.calculate(
            netAmount = amountPaid,
            paymentMethod = paymentMethod,
            channel = effectiveChannel
        )

        viewModelScope.launch {
            _isMutating.value = true
            if (customer != null && currentRole() != WorkspaceRole.COLEKTOR) {
                repository.ensureCustomerFixedPaymentCodesIfMissing(wsId, customer)
            }
            val chargeRes = MidtransPaymentService.createCharge(
                MidtransChargeRequest(
                    workspaceId = wsId,
                    ownerAccountId = ownerId,
                    appMode = creditMode,
                    regionCode = credit.regionCode,
                    customerId = credit.customerId,
                    customerName = credit.customerName,
                    customerPhone = credit.customerPhone.ifBlank { customer?.phone.orEmpty() },
                    customerPaymentCode = isolatedPayCode,
                    creditId = credit.id,
                    productName = credit.productName,
                    paymentMethod = paymentMethod,
                    channel = effectiveChannel,
                    grossAmount = grossUpBreakdown.grossAmount,
                    netAmount = amountPaid,
                    notes = safeNotes,
                    createdByUid = currentUserId,
                    createdByAccountId = actorId,
                    createdByName = actorName
                )
            )
            chargeRes.onSuccess { tx ->
                val saveRes = repository.saveMidtransTransaction(tx)
                if (saveRes.isSuccess &&
                    customer != null &&
                    currentRole() != WorkspaceRole.COLEKTOR &&
                    CustomerPaymentCodeUtils.hasRealMidtransVa(tx.vaNumber)
                ) {
                    repository.lockCustomerRealMidtransVaIfPlaceholder(
                        workspaceId = wsId,
                        customer = customer,
                        realVaNumber = tx.vaNumber,
                        channelCode = tx.channel
                    )
                }
                _isMutating.value = false
                if (saveRes.isSuccess) {
                    emitSound(SoundEvent.RECORD_SAVED)
                    val envTag = if (MidtransPaymentService.isProduction()) "Midtrans Live" else "Midtrans Sandbox"
                    val actualChannel = tx.channelEnum()
                    val fallbackNote = if (actualChannel != effectiveChannel) " (auto ${actualChannel.label})" else ""
                    val netVal = tx.resolvedNetAmount()
                    val feeVal = tx.resolvedAdminFeeAmount()
                    _snackbarMessage.value = if (feeVal > 0L) {
                        "${actualChannel.label}$fallbackNote ($envTag) • Total bayar ${FormatUtils.formatRupiah(tx.grossAmount)} (Terima bersih ${FormatUtils.formatRupiah(netVal)})"
                    } else {
                        "${actualChannel.label}$fallbackNote ($envTag) dibuat untuk ${credit.customerName} ($isolatedPayCode)"
                    }
                    onCreated(tx)
                } else {
                    val err = saveRes.exceptionOrNull()?.localizedMessage ?: "Gagal menyimpan transaksi Midtrans"
                    _snackbarMessage.value = err
                    onError(err)
                }
            }.onFailure { err ->
                _isMutating.value = false
                emitSound(SoundEvent.WARNING_ERROR)
                val msg = err.localizedMessage ?: "Gagal terhubung ke Midtrans"
                _snackbarMessage.value = msg
                onError(msg)
            }
        }
    }

    fun refreshMidtransPaymentStatus(
        tx: MidtransTransaction,
        credit: CreditContract,
        silentIfPending: Boolean = false,
        forceNotification: Boolean = false,
        onSettled: (CashflowEntry) -> Unit = {},
        onUpdated: (MidtransTransactionStatus, String) -> Unit = { _, _ -> }
    ) {
        if (tx.orderId.isBlank()) return
        val data = currentSuccessData()
        if (data?.canUseMidtrans != true) {
            if (!silentIfPending) {
                _snackbarMessage.value = "Fitur Midtrans hanya aktif untuk akun Super User Utama serta User dan Kolektor terkait."
            }
            onUpdated(tx.statusEnum(), "Tidak diizinkan")
            return
        }
        val isOnlineNow = (data?.syncStatus?.let { !it.isManualOfflineMode && it.isNetworkOnline } != false) &&
            networkMonitor.checkCurrentlyOnline()
        if (!isOnlineNow) {
            if (!silentIfPending) {
                _snackbarMessage.value = "Perangkat sedang offline — tidak dapat memeriksa status Midtrans."
            }
            onUpdated(tx.statusEnum(), "Offline")
            return
        }
        if (!MidtransPaymentService.isConfigured()) {
            if (!silentIfPending) {
                _snackbarMessage.value = "Kunci Midtrans belum diatur di panel Secrets AI Studio."
            }
            onUpdated(tx.statusEnum(), "Kunci belum diatur")
            return
        }
        val wsId = activeWorkspaceId()
        val ownerId = credit.ownerAccountId.ifBlank { currentTenantOwnerId() }
        val actorId = currentActorAccountId()
        val actorName = currentActorDisplayName()

        viewModelScope.launch {
            if (!silentIfPending) _isMutating.value = true
            val statusRes = MidtransPaymentService.checkTransactionStatus(tx.orderId)
            statusRes.onSuccess { check ->
                if (check.orderId.isNotBlank() && check.orderId != tx.orderId) {
                    if (!silentIfPending) _isMutating.value = false
                    onUpdated(tx.statusEnum(), "Order ID tidak cocok")
                    return@onSuccess
                }
                if (check.grossAmount > 0L && check.grossAmount != tx.grossAmount) {
                    if (!silentIfPending) _isMutating.value = false
                    onUpdated(tx.statusEnum(), "Nominal transaksi tidak cocok")
                    return@onSuccess
                }

                if (check.status.isPaid()) {
                    if (!midtransSettleInFlight.add(tx.orderId)) {
                        if (!silentIfPending) _isMutating.value = false
                        return@onSuccess
                    }
                    try {
                        val settleRes = repository.markMidtransSettledAndRecordInstallment(
                            userId = wsId,
                            ownerAccountId = ownerId,
                            tx = tx,
                            credit = credit,
                            finalStatus = check.status,
                            midtransTransactionId = check.transactionId,
                            recordedByAccountId = actorId,
                            actorNameOverride = actorName
                        )
                        if (!silentIfPending) _isMutating.value = false
                        settleRes.onSuccess { receipt ->
                            val isLunas = receipt.remainingAfterPayment == 0L
                            _snackbarMessage.value = when {
                                isLunas && credit.isHutang() ->
                                    "Pembayaran Midtrans masuk — Hutang LUNAS!"
                                isLunas ->
                                    "Pembayaran Midtrans masuk — Kredit LUNAS!"
                                else ->
                                    "Pembayaran Midtrans diterima (${tx.customerPaymentCode})"
                            }
                            emitMidtransNotificationOnce(
                                orderId = tx.orderId,
                                statusKey = check.status.name,
                                force = forceNotification,
                                title = if (isLunas) {
                                    "Pembayaran Midtrans Berhasil • LUNAS!"
                                } else {
                                    "Pembayaran Midtrans Berhasil!"
                                },
                                body = if (tx.resolvedAdminFeeAmount() > 0L) {
                                    "${tx.customerName} (${tx.customerPaymentCode}) membayar ${FormatUtils.formatRupiah(tx.grossAmount)} • Anda menerima bersih ${FormatUtils.formatRupiah(tx.resolvedNetAmount())} (${credit.productName})."
                                } else {
                                    "${tx.customerName} (${tx.customerPaymentCode}) membayar ${FormatUtils.formatRupiah(tx.grossAmount)} • ${credit.productName} (${tx.orderId})."
                                },
                                subText = "Midtrans Berhasil"
                            )
                            _selectedReceipt.value = receipt
                            emitSound(
                                if (isLunas) SoundEvent.PAID_OFF_LUNAS
                                else SoundEvent.PAYMENT_SUCCESS
                            )
                            triggerAutoBackupIfEnabled()
                            onUpdated(check.status, "Lunas tercatat")
                            onSettled(receipt)
                        }.onFailure { err ->
                            emitSound(SoundEvent.WARNING_ERROR)
                            val msg = err.localizedMessage ?: "Gagal mencatat pelunasan Midtrans"
                            _snackbarMessage.value = msg
                            onUpdated(check.status, msg)
                        }
                    } finally {
                        midtransSettleInFlight.remove(tx.orderId)
                    }
                } else {
                    repository.updateMidtransTransactionStatus(
                        workspaceId = wsId,
                        orderId = tx.orderId,
                        status = check.status,
                        midtransTransactionId = check.transactionId,
                        vaNumber = check.vaNumber,
                        billerCode = check.billerCode,
                        billKey = check.billKey,
                        qrString = check.qrString,
                        qrUrl = check.qrUrl,
                        expiryMillis = check.expiryMillis
                    )
                    if (currentRole() != WorkspaceRole.COLEKTOR &&
                        CustomerPaymentCodeUtils.hasRealMidtransVa(check.vaNumber)
                    ) {
                        val linkedCust = latestAllCustomers.firstOrNull { it.id == credit.customerId }
                        if (linkedCust != null) {
                            repository.lockCustomerRealMidtransVaIfPlaceholder(
                                workspaceId = wsId,
                                customer = linkedCust,
                                realVaNumber = check.vaNumber,
                                channelCode = check.actualChannel?.code ?: tx.channel
                            )
                        }
                    }
                    if (!silentIfPending) _isMutating.value = false
                    val statusMsg = when (check.status) {
                        MidtransTransactionStatus.PENDING -> "Masih menunggu pembayaran dari pelanggan."
                        MidtransTransactionStatus.EXPIRE -> "Kode bayar telah kedaluwarsa. Silakan buat ulang."
                        MidtransTransactionStatus.CANCEL -> "Transaksi Midtrans dibatalkan."
                        MidtransTransactionStatus.DENY,
                        MidtransTransactionStatus.FAILURE -> "Pembayaran ditolak / gagal."
                        else -> check.status.labelId
                    }
                    if (!silentIfPending || check.status.isTerminalFailure()) {
                        _snackbarMessage.value = statusMsg
                    }
                    if (check.status.isTerminalFailure()) {
                        emitSound(SoundEvent.WARNING_ERROR)
                        emitMidtransNotificationOnce(
                            orderId = tx.orderId,
                            statusKey = check.status.name,
                            force = forceNotification,
                            title = "Pembayaran Midtrans ${check.status.labelId}",
                            body = "${tx.customerName} (${tx.customerPaymentCode}) • ${FormatUtils.formatRupiah(tx.grossAmount)}: $statusMsg (${tx.orderId}).",
                            subText = "Midtrans Gagal"
                        )
                    } else if (forceNotification) {
                        emitMidtransNotificationOnce(
                            orderId = tx.orderId,
                            statusKey = check.status.name,
                            force = true,
                            title = "Pembayaran Midtrans Menunggu",
                            body = "${tx.customerName} (${tx.customerPaymentCode}) • ${FormatUtils.formatRupiah(tx.grossAmount)}: $statusMsg (${tx.orderId}).",
                            subText = "Midtrans Menunggu"
                        )
                    }
                    onUpdated(check.status, statusMsg)
                }
            }.onFailure { err ->
                if (!silentIfPending) _isMutating.value = false
                val msg = err.localizedMessage ?: "Gagal mengecek status Midtrans"
                if (!silentIfPending) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    _snackbarMessage.value = msg
                }
                if (forceNotification) {
                    emitMidtransNotificationOnce(
                        orderId = tx.orderId,
                        statusKey = "CHECK_ERR",
                        force = true,
                        title = "Status Midtrans Perlu Dicek",
                        body = "${tx.customerName} (${tx.customerPaymentCode}): $msg",
                        subText = "Midtrans"
                    )
                }
                onUpdated(tx.statusEnum(), msg)
            }
        }
    }

    fun cancelMidtransInstallmentCharge(
        tx: MidtransTransaction,
        onDone: () -> Unit = {}
    ) {
        if (tx.orderId.isBlank()) {
            onDone()
            return
        }
        if (currentSuccessData()?.canUseMidtrans != true) {
            onDone()
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            runCatching { MidtransPaymentService.cancelTransaction(tx.orderId) }
            repository.updateMidtransTransactionStatus(
                workspaceId = wsId,
                orderId = tx.orderId,
                status = MidtransTransactionStatus.CANCEL
            )
            _isMutating.value = false
            _snackbarMessage.value = "Tagihan Midtrans ${tx.orderId} dibatalkan."
            onDone()
        }
    }

    fun testMidtransConnection(
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val data = currentSuccessData()
        if (data?.canUseMidtrans != true) {
            val msg = "Fitur Midtrans hanya aktif untuk akun Super User Utama serta User dan Kolektor terkait."
            _snackbarMessage.value = msg
            onResult(false, msg)
            return
        }
        val isOnlineNow = (data.syncStatus.let { !it.isManualOfflineMode && it.isNetworkOnline }) &&
            networkMonitor.checkCurrentlyOnline()
        if (!isOnlineNow) {
            val msg = "Perangkat sedang offline — hubungkan internet untuk menguji koneksi Midtrans."
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = msg
            onResult(false, msg)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = MidtransPaymentService.testConnection()
            _isMutating.value = false
            res.onSuccess { okMsg ->
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = okMsg
                onResult(true, okMsg)
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                val errMsg = err.localizedMessage ?: "Gagal menguji koneksi Midtrans"
                _snackbarMessage.value = errMsg
                onResult(false, errMsg)
            }
        }
    }

    private val lastMidtransBatchPollByOrder = mutableMapOf<String, Long>()
    private var midtransBatchSyncRunning = false

    /**
     * Checks all active pending Midtrans VA / Transfer / QRIS transactions in the workspace
     * so real incoming payments automatically settle and trigger notifications even after
     * the payment dialog has been closed.
     */
    fun syncAllPendingMidtransTransactions(silent: Boolean = true) {
        if (midtransBatchSyncRunning) return
        val data = currentSuccessData() ?: return
        if (!data.canUseMidtrans || !MidtransPaymentService.isConfigured()) return
        val isOnlineNow = !data.syncStatus.isManualOfflineMode &&
            data.syncStatus.isNetworkOnline &&
            networkMonitor.checkCurrentlyOnline()
        if (!isOnlineNow) {
            if (!silent) {
                _snackbarMessage.value = "Perangkat sedang offline — tidak dapat memeriksa status Midtrans."
            }
            return
        }
        val now = System.currentTimeMillis()
        val creditById = data.credits.associateBy { it.id }
        val pendingList = data.midtransTransactions
            .filter { tx ->
                tx.isValidRealPending(now) &&
                    creditById[tx.creditId]?.statusEnum() != CreditStatus.PAID_OFF
            }
            .sortedByDescending { it.createdAtMillis }
            .take(8)
        if (pendingList.isEmpty()) {
            if (!silent) {
                _snackbarMessage.value = "Tidak ada tagihan Midtrans yang sedang menunggu pembayaran."
            }
            return
        }
        val minIntervalMs = if (silent) 12_000L else 2_000L
        val pruneCutoff = now - 3_600_000L
        lastMidtransBatchPollByOrder.entries.removeAll { it.value < pruneCutoff }
        val toCheck = pendingList.filter { tx ->
            val last = lastMidtransBatchPollByOrder[tx.orderId] ?: 0L
            (now - last) >= minIntervalMs
        }
        if (toCheck.isEmpty()) return

        midtransBatchSyncRunning = true
        viewModelScope.launch {
            if (!silent) _isMutating.value = true
            var settledCount = 0
            var expiredOrFailedCount = 0
            try {
                val wsId = activeWorkspaceId()
                val actorId = currentActorAccountId()
                val actorName = currentActorDisplayName()
                for (tx in toCheck) {
                    val credit = creditById[tx.creditId] ?: continue
                    lastMidtransBatchPollByOrder[tx.orderId] = System.currentTimeMillis()
                    val statusRes = MidtransPaymentService.checkTransactionStatus(tx.orderId)
                    statusRes.onSuccess { check ->
                        if (check.orderId.isNotBlank() && check.orderId != tx.orderId) return@onSuccess
                        if (check.grossAmount > 0L && check.grossAmount != tx.grossAmount) return@onSuccess
                        if (check.status.isPaid()) {
                            if (midtransSettleInFlight.add(tx.orderId)) {
                                try {
                                    val ownerId = credit.ownerAccountId.ifBlank { currentTenantOwnerId() }
                                    val settleRes = repository.markMidtransSettledAndRecordInstallment(
                                        userId = wsId,
                                        ownerAccountId = ownerId,
                                        tx = tx,
                                        credit = credit,
                                        finalStatus = check.status,
                                        midtransTransactionId = check.transactionId,
                                        recordedByAccountId = actorId,
                                        actorNameOverride = actorName
                                    )
                                    settleRes.onSuccess { receipt ->
                                        settledCount++
                                        val isLunas = receipt.remainingAfterPayment == 0L
                                        emitMidtransNotificationOnce(
                                            orderId = tx.orderId,
                                            statusKey = check.status.name,
                                            force = false,
                                            title = if (isLunas) {
                                                "Pembayaran Midtrans Berhasil • LUNAS!"
                                            } else {
                                                "Pembayaran Midtrans Berhasil!"
                                            },
                                            body = "${tx.customerName} (${tx.customerPaymentCode}) membayar ${FormatUtils.formatRupiah(tx.grossAmount)} • ${credit.productName} (${tx.orderId}).",
                                            subText = "Midtrans Berhasil"
                                        )
                                        _selectedReceipt.value = receipt
                                        emitSound(if (isLunas) SoundEvent.PAID_OFF_LUNAS else SoundEvent.PAYMENT_SUCCESS)
                                        triggerAutoBackupIfEnabled()
                                    }
                                } finally {
                                    midtransSettleInFlight.remove(tx.orderId)
                                }
                            }
                        } else if (check.status.isTerminalFailure()) {
                            expiredOrFailedCount++
                            repository.updateMidtransTransactionStatus(
                                workspaceId = wsId,
                                orderId = tx.orderId,
                                status = check.status,
                                midtransTransactionId = check.transactionId,
                                vaNumber = check.vaNumber,
                                billerCode = check.billerCode,
                                billKey = check.billKey,
                                qrString = check.qrString,
                                qrUrl = check.qrUrl,
                                expiryMillis = check.expiryMillis
                            )
                            emitMidtransNotificationOnce(
                                orderId = tx.orderId,
                                statusKey = check.status.name,
                                force = false,
                                title = "Pembayaran Midtrans ${check.status.labelId}",
                                body = "${tx.customerName} (${tx.customerPaymentCode}) • ${FormatUtils.formatRupiah(tx.grossAmount)} (${tx.orderId}).",
                                subText = "Midtrans Gagal"
                            )
                        } else if (check.vaNumber.isNotBlank() || check.qrString.isNotBlank() || check.billKey.isNotBlank()) {
                            // Hydrate VA / QR fields if customer selected a channel on Snap checkout
                            if (tx.vaNumber.isBlank() && check.vaNumber.isNotBlank() ||
                                tx.qrString.isBlank() && check.qrString.isNotBlank() ||
                                tx.billKey.isBlank() && check.billKey.isNotBlank()
                            ) {
                                repository.updateMidtransTransactionStatus(
                                    workspaceId = wsId,
                                    orderId = tx.orderId,
                                    status = check.status,
                                    midtransTransactionId = check.transactionId,
                                    vaNumber = check.vaNumber,
                                    billerCode = check.billerCode,
                                    billKey = check.billKey,
                                    qrString = check.qrString,
                                    qrUrl = check.qrUrl,
                                    expiryMillis = check.expiryMillis
                                )
                            }
                        }
                    }
                }
                if (!silent) {
                    _snackbarMessage.value = when {
                        settledCount > 0 -> "$settledCount pembayaran Midtrans masuk & tercatat otomatis!"
                        expiredOrFailedCount > 0 -> "$expiredOrFailedCount tagihan Midtrans kedaluwarsa/gagal."
                        else -> "${toCheck.size} tagihan Midtrans masih menunggu pembayaran pelanggan."
                    }
                }
            } finally {
                if (!silent) _isMutating.value = false
                midtransBatchSyncRunning = false
            }
        }
    }

    fun handleMidtransRedirectCallback(
        pathSegment: String,
        orderId: String,
        transactionStatus: String
    ) {
        val cleanOrderId = orderId.trim()
        val data = currentSuccessData()
        if (data?.canUseMidtrans != true) {
            _snackbarMessage.value = "Fitur Midtrans hanya aktif untuk akun Super User Utama serta User dan Kolektor terkait."
            return
        }
        val tx = if (cleanOrderId.isNotBlank()) {
            data.midtransTransactions.firstOrNull { it.orderId == cleanOrderId }
        } else null
        val credit = tx?.let { t -> data.credits.firstOrNull { it.id == t.creditId } }
        val normalizedPath = pathSegment.trim().lowercase()
        val normalizedStatus = transactionStatus.trim().lowercase()

        when (normalizedPath) {
            "finish" -> {
                if (tx != null && credit != null) {
                    refreshMidtransPaymentStatus(
                        tx = tx,
                        credit = credit,
                        silentIfPending = false,
                        forceNotification = true
                    )
                } else if (cleanOrderId.isNotBlank() &&
                    MidtransPaymentService.isConfigured() &&
                    networkMonitor.checkCurrentlyOnline()
                ) {
                    viewModelScope.launch {
                        val remoteRes = MidtransPaymentService.checkTransactionStatus(cleanOrderId)
                        remoteRes.onSuccess { check ->
                            val nominalText = if (check.grossAmount > 0L) " • ${FormatUtils.formatRupiah(check.grossAmount)}" else ""
                            val (title, body, sub) = when {
                                check.status.isPaid() -> Triple(
                                    "Pembayaran Midtrans Berhasil!",
                                    "Order $cleanOrderId$nominalText telah dibayar (${check.status.labelId}).",
                                    "Midtrans Berhasil"
                                )
                                check.status.isTerminalFailure() -> {
                                    emitSound(SoundEvent.WARNING_ERROR)
                                    Triple(
                                        "Pembayaran Midtrans Gagal",
                                        "Order $cleanOrderId$nominalText berstatus ${check.status.labelId}.",
                                        "Midtrans Gagal"
                                    )
                                }
                                else -> Triple(
                                    "Pembayaran Midtrans Menunggu",
                                    "Order $cleanOrderId$nominalText berstatus ${check.status.labelId}.",
                                    "Midtrans Menunggu"
                                )
                            }
                            _snackbarMessage.value = "$title — $body"
                            emitMidtransNotificationOnce(
                                orderId = cleanOrderId,
                                statusKey = check.status.name,
                                force = true,
                                title = title,
                                body = body,
                                subText = sub
                            )
                        }.onFailure {
                            emitFallbackRedirectNotification(
                                pathSegment = normalizedPath,
                                orderId = cleanOrderId,
                                rawStatus = normalizedStatus
                            )
                        }
                    }
                } else {
                    emitFallbackRedirectNotification(
                        pathSegment = normalizedPath,
                        orderId = cleanOrderId,
                        rawStatus = normalizedStatus
                    )
                }
            }
            "unfinish" -> {
                val targetLabel = if (tx != null) {
                    "${tx.customerName} (${tx.customerPaymentCode}) • ${FormatUtils.formatRupiah(tx.grossAmount)}"
                } else {
                    cleanOrderId.ifBlank { "Transaksi Midtrans" }
                }
                val msg = "$targetLabel belum diselesaikan. Silakan lanjutkan atau cek status pembayaran."
                _snackbarMessage.value = msg
                emitMidtransNotificationOnce(
                    orderId = cleanOrderId.ifBlank { "unfinish" },
                    statusKey = "UNFINISH",
                    force = true,
                    title = "Pembayaran Midtrans Belum Selesai",
                    body = msg,
                    subText = "Midtrans Menunggu"
                )
            }
            "error" -> {
                emitSound(SoundEvent.WARNING_ERROR)
                val targetLabel = if (tx != null) {
                    "${tx.customerName} (${tx.customerPaymentCode}) • ${FormatUtils.formatRupiah(tx.grossAmount)}"
                } else {
                    cleanOrderId.ifBlank { "Transaksi Midtrans" }
                }
                val detail = normalizedStatus.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                val msg = "$targetLabel gagal atau dibatalkan$detail. Anda dapat membuat kode bayar baru."
                _snackbarMessage.value = msg
                emitMidtransNotificationOnce(
                    orderId = cleanOrderId.ifBlank { "error" },
                    statusKey = "ERROR_$normalizedStatus",
                    force = true,
                    title = "Pembayaran Midtrans Gagal",
                    body = msg,
                    subText = "Midtrans Gagal"
                )
            }
            else -> {
                if (tx != null && credit != null) {
                    refreshMidtransPaymentStatus(
                        tx = tx,
                        credit = credit,
                        silentIfPending = false,
                        forceNotification = true
                    )
                } else {
                    emitFallbackRedirectNotification(
                        pathSegment = normalizedPath,
                        orderId = cleanOrderId,
                        rawStatus = normalizedStatus
                    )
                }
            }
        }
    }

    fun triggerTestMidtransRedirectNotification(isSuccessTest: Boolean) {
        val data = currentSuccessData()
        if (data?.canUseMidtrans != true) {
            _snackbarMessage.value = "Fitur Midtrans hanya aktif untuk akun Super User Utama serta User dan Kolektor terkait."
            return
        }
        val testOrderId = if (isSuccessTest) "BK-TEST-SUCCESS" else "BK-TEST-FAILED"
        if (isSuccessTest) {
            emitSound(SoundEvent.PAYMENT_SUCCESS)
            emitMidtransNotificationOnce(
                orderId = testOrderId,
                statusKey = "TEST_OK_${System.currentTimeMillis()}",
                force = true,
                title = "Pembayaran Midtrans Berhasil! (Tes)",
                body = "Simulasi redirect URL Finish berhasil muncul langsung di notifikasi aplikasi.",
                subText = "Midtrans Berhasil"
            )
            _snackbarMessage.value = "Notifikasi tes Midtrans Berhasil dikirim."
        } else {
            emitSound(SoundEvent.WARNING_ERROR)
            emitMidtransNotificationOnce(
                orderId = testOrderId,
                statusKey = "TEST_ERR_${System.currentTimeMillis()}",
                force = true,
                title = "Pembayaran Midtrans Gagal (Tes)",
                body = "Simulasi redirect URL Error berhasil muncul langsung di notifikasi aplikasi.",
                subText = "Midtrans Gagal"
            )
            _snackbarMessage.value = "Notifikasi tes Midtrans Gagal dikirim."
        }
    }

    private fun emitFallbackRedirectNotification(
        pathSegment: String,
        orderId: String,
        rawStatus: String
    ) {
        val orderLabel = if (orderId.isNotBlank()) "Order $orderId" else "Transaksi Midtrans"
        val (title, body, sub, isFailure) = when {
            rawStatus in setOf("deny", "cancel", "expire", "failure", "failed") || pathSegment == "error" -> {
                listOf(
                    "Pembayaran Midtrans Gagal",
                    "$orderLabel gagal atau dibatalkan (${rawStatus.ifBlank { "error" }}). Silakan buat ulang kode bayar.",
                    "Midtrans Gagal",
                    "true"
                )
            }
            rawStatus == "pending" || pathSegment == "unfinish" -> {
                listOf(
                    "Pembayaran Midtrans Menunggu",
                    "$orderLabel belum selesai (${rawStatus.ifBlank { "pending" }}). Cek status bayar di menu Kredit.",
                    "Midtrans Menunggu",
                    "false"
                )
            }
            else -> {
                emitSound(SoundEvent.PAYMENT_SUCCESS)
                listOf(
                    "Pembayaran Midtrans Berhasil!",
                    "$orderLabel berhasil diproses (${rawStatus.ifBlank { "selesai" }}).",
                    "Midtrans Berhasil",
                    "false"
                )
            }
        }
        if (isFailure == "true") {
            emitSound(SoundEvent.WARNING_ERROR)
        }
        _snackbarMessage.value = "$title — $body"
        emitMidtransNotificationOnce(
            orderId = orderId.ifBlank { pathSegment.ifBlank { "midtrans" } },
            statusKey = "REDIRECT_${pathSegment}_${rawStatus}",
            force = true,
            title = title,
            body = body,
            subText = sub
        )
    }

    private fun emitMidtransNotificationOnce(
        orderId: String,
        statusKey: String,
        force: Boolean,
        title: String,
        body: String,
        subText: String
    ) {
        val prev = lastNotifiedMidtransState[orderId]
        if (!force && prev == statusKey) return
        lastNotifiedMidtransState[orderId] = statusKey
        _midtransPaymentAlerts.tryEmit(
            MidtransPaymentAlertEvent(
                orderId = orderId,
                title = title,
                body = body,
                subText = subText
            )
        )
    }

    fun cancelInstallmentPayment(
        credit: CreditContract,
        payment: CashflowEntry,
        onCancelled: () -> Unit = {}
    ) {
        val role = currentRole()
        val perms = currentPermissions()
        if (role == WorkspaceRole.COLEKTOR || !perms.canCancelPayment) {
            _snackbarMessage.value = "Hanya User dan Super User yang dapat membatalkan pembayaran cicilan."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.cancelInstallmentPayment(wsId, credit, payment)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Pembayaran cicilan ${payment.receiptNumber} dibatalkan & saldo dikembalikan"
                if (_selectedReceipt.value?.id == payment.id) {
                    _selectedReceipt.value = null
                }
                triggerAutoBackupIfEnabled()
                onCancelled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal membatalkan pembayaran cicilan"
            }
        }
    }

    fun recordGeneralCashflow(
        entryType: EntryType,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        paidAtMillis: Long = System.currentTimeMillis(),
        onSaved: () -> Unit = {}
    ) {
        if (!currentRole().canRecordGeneralCashflow) {
            _snackbarMessage.value = "Peran ${currentRole().labelId} hanya dapat mencatat pembayaran cicilan."
            return
        }
        AppIntelligenceGuardian.validateTransactionAmount("transaksi kas", amount)?.let { errMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = errMsg
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeTitle = if (strictSanitize) InputSanitizer.sanitizeText(title, maxLength = 140) else title.trim()
        val safeNotes = if (strictSanitize) InputSanitizer.sanitizeText(notes, maxLength = 400, allowNewlines = true) else notes.trim()
        AppIntelligenceGuardian.checkAndRecordTransactionFingerprint(
            actionLabel = "Kas ${entryType.name}",
            fingerprintKey = "cash:${entryType.name}:$safeTitle:$amount:${paymentMethod.name}"
        )?.let { dupMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = dupMsg
            return
        }
        val wsId = activeWorkspaceId()
        val ownerId = currentTenantOwnerId()
        val actorId = currentActorAccountId()
        val actorName = currentActorDisplayName()
        val activeMode = currentAppMode()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.recordGeneralCashflow(
                userId = wsId,
                ownerAccountId = ownerId,
                recordedByAccountId = actorId,
                entryType = entryType,
                title = safeTitle,
                amount = amount,
                paymentMethod = paymentMethod,
                notes = safeNotes,
                paidAtMillis = paidAtMillis,
                actorNameOverride = actorName,
                appMode = activeMode,
                regionCode = currentActorRegionCode()
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Transaksi kas dicatat"
                emitSound(SoundEvent.PAYMENT_SUCCESS)
                triggerAutoBackupIfEnabled()
                onSaved()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mencatat kas"
            }
        }
    }

    fun submitDailyRemittance(
        amountSubmitted: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        proofPhotoBase64: String = "",
        remittanceDateMillis: Long = System.currentTimeMillis(),
        onSubmitted: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        val role = data.currentRole
        if (role != WorkspaceRole.USER && role != WorkspaceRole.COLEKTOR) {
            _snackbarMessage.value = "Fitur kirim setoran harian khusus untuk akun User dan Kolektor."
            return
        }
        AppIntelligenceGuardian.validateTransactionAmount("setoran harian", amountSubmitted)?.let { errMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = errMsg
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeNotes = if (strictSanitize) InputSanitizer.sanitizeText(notes, maxLength = 400, allowNewlines = true) else notes.trim()
        AppIntelligenceGuardian.checkAndRecordTransactionFingerprint(
            actionLabel = "Setoran Harian",
            fingerprintKey = "remit:${currentActorAccountId()}:$amountSubmitted:${paymentMethod.name}"
        )?.let { dupMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = dupMsg
            return
        }
        val wsId = activeWorkspaceId()
        val ownerId = currentTenantOwnerId()
        val actorId = currentActorAccountId()
        val actorName = currentActorDisplayName()
        val activeMode = data.appMode
        val actorRegionCode = data.activeRegionCode
        val expectedToday = data.todayActorCollectionAmount
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.submitDailyRemittance(
                workspaceId = wsId,
                ownerAccountId = ownerId,
                appMode = activeMode,
                regionCode = actorRegionCode,
                senderAccountId = actorId,
                senderName = actorName,
                senderRole = role,
                remittanceDateMillis = remittanceDateMillis,
                expectedCollectionAmount = expectedToday,
                amountSubmitted = amountSubmitted,
                paymentMethod = paymentMethod,
                notes = safeNotes,
                proofPhotoBase64 = proofPhotoBase64
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Setoran harian ${FormatUtils.formatRupiah(amountSubmitted)} berhasil dikirim ke Super User"
                emitSound(SoundEvent.PAYMENT_SUCCESS)
                onSubmitted()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengirim setoran harian"
            }
        }
    }

    fun verifyDailyRemittance(remittance: DailyRemittance, onDone: () -> Unit = {}) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User yang dapat memverifikasi setoran harian."
            return
        }
        val wsId = activeWorkspaceId()
        val reviewerName = currentActorDisplayName().ifBlank { "Super User" }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.reviewDailyRemittance(
                workspaceId = wsId,
                remittanceId = remittance.id,
                approve = true,
                reviewerName = reviewerName
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Setoran dari ${remittance.senderName} sebesar ${FormatUtils.formatRupiah(remittance.amountSubmitted)} diterima"
                emitSound(SoundEvent.PAID_OFF_LUNAS)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memverifikasi setoran"
            }
        }
    }

    fun rejectDailyRemittance(remittance: DailyRemittance, reason: String, onDone: () -> Unit = {}) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User yang dapat menolak setoran harian."
            return
        }
        val wsId = activeWorkspaceId()
        val reviewerName = currentActorDisplayName().ifBlank { "Super User" }
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.reviewDailyRemittance(
                workspaceId = wsId,
                remittanceId = remittance.id,
                approve = false,
                reviewerName = reviewerName,
                rejectionNote = reason.trim().ifEmpty { "Nominal belum sesuai / perlu dicek ulang" }
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Setoran dari ${remittance.senderName} ditolak"
                emitSound(SoundEvent.WARNING_ERROR)
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menolak setoran"
            }
        }
    }

    fun deleteDailyRemittance(remittance: DailyRemittance) {
        val data = currentSuccessData() ?: return
        val isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER
        val isOwnPending = remittance.senderAccountId == currentActorAccountId() &&
            remittance.statusEnum() == RemittanceStatus.PENDING
        if (!isSuperUser && !isOwnPending) {
            _snackbarMessage.value = "Anda hanya dapat membatalkan setoran sendiri yang masih menunggu verifikasi."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteDailyRemittance(wsId, remittance.id)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = if (isSuperUser) "Riwayat setoran dihapus" else "Pengajuan setoran dibatalkan"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus setoran"
            }
        }
    }

    fun assignDataToRegion(
        targetRegionCode: String,
        customerIds: List<String> = emptyList(),
        productIds: List<String> = emptyList(),
        creditIds: List<String> = emptyList(),
        includeLinkedCustomerData: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User yang dapat membagi data ke wilayah."
            return
        }
        val wsId = activeWorkspaceId()
        val safeTargetCode = RegionCatalog.normalizeCode(targetRegionCode)
        val targetLabel = RegionCatalog.labelForCode(data.availableRegions, safeTargetCode)
        val finalCustomerIds = customerIds.toMutableSet()
        val finalCreditIds = creditIds.toMutableSet()
        val finalPaymentIds = mutableSetOf<String>()
        if (includeLinkedCustomerData && finalCustomerIds.isNotEmpty()) {
            latestAllCredits.filter { it.customerId in finalCustomerIds }.forEach { finalCreditIds.add(it.id) }
            latestAllPayments.filter { it.customerId in finalCustomerIds || it.creditId in finalCreditIds }
                .forEach { finalPaymentIds.add(it.id) }
        } else if (finalCreditIds.isNotEmpty()) {
            latestAllPayments.filter { it.creditId in finalCreditIds }.forEach { finalPaymentIds.add(it.id) }
        }

        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.assignRecordsToRegion(
                workspaceId = wsId,
                regionCode = safeTargetCode,
                customerIds = finalCustomerIds.toList(),
                productIds = productIds,
                creditIds = finalCreditIds.toList(),
                paymentIds = finalPaymentIds.toList()
            )
            _isMutating.value = false
            res.onSuccess { count ->
                _snackbarMessage.value = if (count > 0) {
                    "$count data berhasil dipindahkan ke $targetLabel"
                } else {
                    "Tidak ada data yang dipilih untuk dipindahkan."
                }
                emitSound(SoundEvent.RECORD_SAVED)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal membagi data ke wilayah"
            }
        }
    }

    fun saveCustomRegion(
        editingRegion: RegionItem?,
        name: String,
        shortLabel: String,
        description: String,
        colorIndex: Int,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat menambah atau mengedit wilayah."
            return
        }
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Nama wilayah tidak boleh kosong."
            return
        }
        val duplicateName = data.availableRegions.any { reg ->
            val sameRegion = editingRegion != null &&
                reg.effectiveCode().equals(editingRegion.effectiveCode(), ignoreCase = true)
            !sameRegion && reg.displayName().equals(cleanName, ignoreCase = true)
        }
        if (duplicateName) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Nama wilayah \"$cleanName\" sudah digunakan."
            return
        }

        val wsId = activeWorkspaceId()
        val initialized = data.profile?.customRegionsInitialized == true
        val storedSnapshot = latestStoredRegions
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveCustomRegion(
                workspaceId = wsId,
                editingRegion = editingRegion,
                name = cleanName,
                shortLabel = shortLabel,
                description = description,
                colorIndex = colorIndex,
                existingStoredRegions = storedSnapshot,
                customRegionsInitialized = initialized
            )
            _isMutating.value = false
            res.onSuccess { saved ->
                _snackbarMessage.value = if (editingRegion == null) {
                    "Wilayah \"${saved.displayName()}\" berhasil ditambahkan"
                } else {
                    "Wilayah \"${saved.displayName()}\" berhasil diperbarui"
                }
                emitSound(SoundEvent.RECORD_SAVED)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan wilayah"
            }
        }
    }

    fun deleteCustomRegion(
        region: RegionItem,
        reassignToRegionCode: String = RegionCatalog.UNASSIGNED_CODE,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat menghapus wilayah."
            return
        }
        val targetCode = region.effectiveCode()
        if (targetCode.isEmpty()) return

        val wsId = activeWorkspaceId()
        val initialized = data.profile?.customRegionsInitialized == true
        val storedSnapshot = latestStoredRegions
        val safeReassign = RegionCatalog.normalizeCode(reassignToRegionCode)
            .takeUnless { it.equals(targetCode, ignoreCase = true) }
            ?: RegionCatalog.UNASSIGNED_CODE

        val staffUpdatesMap = buildMap<String, List<String>> {
            latestAllStaffAccounts.forEach { st ->
                val currentList = st.effectiveAllowedRegionCodes()
                if (currentList.any { it.equals(targetCode, ignoreCase = true) }) {
                    val replaced = currentList
                        .filterNot { it.equals(targetCode, ignoreCase = true) }
                        .toMutableList()
                    if (safeReassign.isNotEmpty() && replaced.none { it.equals(safeReassign, ignoreCase = true) }) {
                        replaced.add(safeReassign)
                    }
                    put(st.id, RegionCatalog.normalizeCodeList(replaced))
                }
            }
        }
        val affectedCustomerIds = latestAllCustomers
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(targetCode, ignoreCase = true) }
            .map { it.id }
        val affectedProductIds = latestAllProducts
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(targetCode, ignoreCase = true) }
            .map { it.id }
        val affectedCreditIds = latestAllCredits
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(targetCode, ignoreCase = true) }
            .map { it.id }
        val affectedPaymentIds = latestAllPayments
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(targetCode, ignoreCase = true) }
            .map { it.id }
        val affectedRemittanceIds = latestAllRemittances
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(targetCode, ignoreCase = true) }
            .map { it.id }

        val targetDestinationLabel = RegionCatalog.labelForCode(data.availableRegions, safeReassign)

        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteCustomRegion(
                workspaceId = wsId,
                region = region,
                reassignToRegionCode = safeReassign,
                existingStoredRegions = storedSnapshot,
                customRegionsInitialized = initialized,
                affectedStaffAccountIds = emptyList(),
                affectedCustomerIds = affectedCustomerIds,
                affectedProductIds = affectedProductIds,
                affectedCreditIds = affectedCreditIds,
                affectedPaymentIds = affectedPaymentIds,
                affectedRemittanceIds = affectedRemittanceIds
            )
            var staffUpdatedCount = 0
            if (res.isSuccess && staffUpdatesMap.isNotEmpty()) {
                staffUpdatedCount = repository.updateStaffAllowedRegions(wsId, staffUpdatesMap).getOrDefault(0)
            }
            _isMutating.value = false
            res.onSuccess { migratedCount ->
                val totalMoved = migratedCount + staffUpdatedCount
                val activeFilterCode = TenantIsolationEngine.parseRegionFilterCode(_superUserFilterAccountId.value)
                if (activeFilterCode != null && activeFilterCode.equals(targetCode, ignoreCase = true)) {
                    _superUserFilterAccountId.value = null
                }
                _snackbarMessage.value = if (totalMoved > 0) {
                    "Wilayah \"${region.displayName()}\" dihapus • $totalMoved akun/data dipindahkan ke $targetDestinationLabel"
                } else {
                    "Wilayah \"${region.displayName()}\" berhasil dihapus"
                }
                emitSound(SoundEvent.RECORD_SAVED)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus wilayah"
            }
        }
    }

    fun updateRegionPolicySettings(
        defaultRegionCodeForNewData: String,
        kolektorFollowsParentRegion: Boolean,
        allowSharedUnassignedProducts: Boolean,
        strictRegionIsolation: Boolean,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat mengubah pengaturan kontrol wilayah."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateRegionPolicySettings(
                workspaceId = wsId,
                defaultRegionCodeForNewData = defaultRegionCodeForNewData,
                kolektorFollowsParentRegion = kolektorFollowsParentRegion,
                allowSharedUnassignedProducts = allowSharedUnassignedProducts,
                strictRegionIsolation = strictRegionIsolation
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Pengaturan kontrol wilayah berhasil disimpan"
                emitSound(SoundEvent.RECORD_SAVED)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan pengaturan wilayah"
            }
        }
    }

    fun reassignStaffRegions(
        staffAccount: StaffAccount,
        newRegionCodes: List<String>,
        syncOwnedData: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat mengatur wilayah akun staf."
            return
        }
        val wsId = activeWorkspaceId()
        val normalizedCodes = RegionCatalog.normalizeCodeList(newRegionCodes)
        val primaryCode = normalizedCodes.firstOrNull().orEmpty()
        val followParent = data.profile?.kolektorFollowsParentRegion ?: true

        val staffUpdates = linkedMapOf(staffAccount.id to normalizedCodes)
        if (staffAccount.roleEnum() == WorkspaceRole.USER && followParent) {
            latestAllStaffAccounts
                .filter { it.roleEnum() == WorkspaceRole.COLEKTOR && it.parentAccountId == staffAccount.id }
                .forEach { staffUpdates[it.id] = normalizedCodes }
        }

        val allowedSet = normalizedCodes.toSet()
        val needsMove: (String) -> Boolean = { raw ->
            val norm = RegionCatalog.normalizeCode(raw)
            if (allowedSet.isEmpty()) norm.isNotEmpty() else norm !in allowedSet
        }

        val custIds = if (syncOwnedData) {
            latestAllCustomers.filter { it.ownerAccountId == staffAccount.id && needsMove(it.regionCode) }.map { it.id }
        } else emptyList()
        val prodIds = if (syncOwnedData) {
            latestAllProducts.filter { it.ownerAccountId == staffAccount.id && needsMove(it.regionCode) }.map { it.id }
        } else emptyList()
        val credIds = if (syncOwnedData) {
            latestAllCredits.filter {
                (it.ownerAccountId == staffAccount.id || it.assignedCollectorId == staffAccount.id) && needsMove(it.regionCode)
            }.map { it.id }
        } else emptyList()
        val payIds = if (syncOwnedData) {
            latestAllPayments.filter {
                (it.ownerAccountId == staffAccount.id || it.recordedByAccountId == staffAccount.id) && needsMove(it.regionCode)
            }.map { it.id }
        } else emptyList()
        val remitIds = if (syncOwnedData) {
            latestAllRemittances.filter {
                (it.senderAccountId == staffAccount.id || it.ownerAccountId == staffAccount.id) && needsMove(it.regionCode)
            }.map { it.id }
        } else emptyList()

        val targetSummary = if (normalizedCodes.isEmpty()) {
            RegionCatalog.UNASSIGNED_LABEL
        } else {
            normalizedCodes.joinToString(", ") { RegionCatalog.shortLabelForCode(data.availableRegions, it) }
        }
        viewModelScope.launch {
            _isMutating.value = true
            val staffRes = repository.updateStaffAllowedRegions(
                workspaceId = wsId,
                staffAllowedRegionsById = staffUpdates
            )
            var recordCount = 0
            if (staffRes.isSuccess && (custIds.isNotEmpty() || prodIds.isNotEmpty() || credIds.isNotEmpty() || payIds.isNotEmpty() || remitIds.isNotEmpty())) {
                recordCount = repository.assignRecordsToRegion(
                    workspaceId = wsId,
                    regionCode = primaryCode,
                    customerIds = custIds,
                    productIds = prodIds,
                    creditIds = credIds,
                    paymentIds = payIds,
                    remittanceIds = remitIds
                ).getOrDefault(0)
            }
            _isMutating.value = false
            staffRes.onSuccess { staffCount ->
                val extra = if (recordCount > 0) " + $recordCount data diselaraskan" else ""
                val colInfo = if (staffCount > 1) " (+${staffCount - 1} kolektor)" else ""
                _snackbarMessage.value = "Wilayah ${staffAccount.displayName}$colInfo diatur ke $targetSummary$extra"
                emitSound(SoundEvent.RECORD_SAVED)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengatur wilayah akun"
            }
        }
    }

    fun moveAllRegionData(
        fromRegionCode: String,
        toRegionCode: String,
        includeStaff: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat memindahkan semua data antar wilayah."
            return
        }
        val fromCode = RegionCatalog.normalizeCode(fromRegionCode)
        val toCode = RegionCatalog.normalizeCode(toRegionCode)
        if (fromCode.equals(toCode, ignoreCase = true)) {
            _snackbarMessage.value = "Wilayah asal dan wilayah tujuan tidak boleh sama."
            return
        }
        val wsId = activeWorkspaceId()
        val staffUpdates = if (includeStaff) {
            buildMap<String, List<String>> {
                latestAllStaffAccounts.forEach { st ->
                    val currentList = st.effectiveAllowedRegionCodes()
                    val matchesFrom = if (fromCode.isEmpty()) currentList.isEmpty()
                    else currentList.any { it.equals(fromCode, ignoreCase = true) }
                    if (matchesFrom) {
                        val updated = currentList
                            .filterNot { it.equals(fromCode, ignoreCase = true) }
                            .toMutableList()
                        if (toCode.isNotEmpty() && updated.none { it.equals(toCode, ignoreCase = true) }) {
                            updated.add(toCode)
                        }
                        put(st.id, RegionCatalog.normalizeCodeList(updated))
                    }
                }
            }
        } else emptyMap()
        val custIds = latestAllCustomers
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(fromCode, ignoreCase = true) }
            .map { it.id }
        val prodIds = latestAllProducts
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(fromCode, ignoreCase = true) }
            .map { it.id }
        val credIds = latestAllCredits
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(fromCode, ignoreCase = true) }
            .map { it.id }
        val payIds = latestAllPayments
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(fromCode, ignoreCase = true) }
            .map { it.id }
        val remitIds = latestAllRemittances
            .filter { RegionCatalog.normalizeCode(it.regionCode).equals(fromCode, ignoreCase = true) }
            .map { it.id }

        val fromLabel = RegionCatalog.labelForCode(data.availableRegions, fromCode)
        val toLabel = RegionCatalog.labelForCode(data.availableRegions, toCode)
        viewModelScope.launch {
            _isMutating.value = true
            val staffMoved = if (staffUpdates.isNotEmpty()) {
                repository.updateStaffAllowedRegions(wsId, staffUpdates).getOrDefault(0)
            } else 0
            val res = repository.assignRecordsToRegion(
                workspaceId = wsId,
                regionCode = toCode,
                staffAccountIds = emptyList(),
                customerIds = custIds,
                productIds = prodIds,
                creditIds = credIds,
                paymentIds = payIds,
                remittanceIds = remitIds
            )
            _isMutating.value = false
            res.onSuccess { count ->
                val total = count + staffMoved
                _snackbarMessage.value = if (total > 0) {
                    "$total data/akun dari $fromLabel dipindahkan ke $toLabel"
                } else {
                    "Tidak ada data di $fromLabel untuk dipindahkan."
                }
                emitSound(SoundEvent.RECORD_SAVED)
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memindahkan data antar wilayah"
            }
        }
    }

    fun updateCreditDetail(
        credit: CreditContract,
        productName: String,
        customerPhone: String,
        customerKtpNumber: String,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        customInstallmentAmount: Long?,
        nextDueDateMillis: Long,
        finalDueDateMillis: Long,
        regionCode: String,
        assignedCollectorId: String,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat mengedit detail cicilan."
            return
        }
        AppIntelligenceGuardian.validateTransactionAmount("detail kredit", totalPrice)?.let { errMsg ->
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = errMsg
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeProductName = if (strictSanitize) InputSanitizer.sanitizeText(productName, maxLength = 120) else productName.trim()
        val safePhone = if (strictSanitize) InputSanitizer.sanitizePhone(customerPhone) else customerPhone.trim()
        val safeKtp = if (strictSanitize) InputSanitizer.sanitizeNik(customerKtpNumber) else customerKtpNumber.trim()
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateCreditDetail(
                userId = wsId,
                credit = credit,
                productName = safeProductName,
                customerPhone = safePhone,
                customerKtpNumber = safeKtp,
                totalPrice = totalPrice,
                downPayment = downPayment,
                frequency = frequency,
                totalInstallments = totalInstallments,
                customInstallmentAmount = customInstallmentAmount,
                nextDueDateMillis = nextDueDateMillis,
                finalDueDateMillis = finalDueDateMillis,
                regionCode = regionCode,
                assignedCollectorId = assignedCollectorId
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Detail cicilan ${credit.customerName} berhasil diperbarui"
                emitSound(SoundEvent.RECORD_SAVED)
                triggerAutoBackupIfEnabled()
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui detail cicilan"
            }
        }
    }

    fun applyCreditCleanup(
        credit: CreditContract,
        customerName: String,
        customerPhone: String,
        customerKtpNumber: String,
        productName: String,
        witness1Name: String,
        witness2Name: String,
        onDone: () -> Unit = {}
    ) {
        val data = currentSuccessData() ?: return
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            emitSound(SoundEvent.WARNING_ERROR)
            _snackbarMessage.value = "Hanya Super User yang dapat merapikan data kontrak kredit."
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeCustName = if (strictSanitize) InputSanitizer.sanitizeText(customerName, maxLength = 80) else customerName.trim().take(80)
        val safePhone = if (strictSanitize) InputSanitizer.sanitizePhone(customerPhone) else customerPhone.trim().take(30)
        val safeKtp = if (strictSanitize) InputSanitizer.sanitizeNik(customerKtpNumber) else customerKtpNumber.trim().take(32)
        val safeProdName = if (strictSanitize) InputSanitizer.sanitizeText(productName, maxLength = 100) else productName.trim().take(100)
        val safeWitness1 = if (strictSanitize) InputSanitizer.sanitizeText(witness1Name, maxLength = 80) else witness1Name.trim().take(80)
        val safeWitness2 = if (strictSanitize) InputSanitizer.sanitizeText(witness2Name, maxLength = 80) else witness2Name.trim().take(80)
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.cleanCreditContractMetadata(
                userId = wsId,
                credit = credit,
                customerName = safeCustName,
                customerPhone = safePhone,
                customerKtpNumber = safeKtp,
                productName = safeProdName,
                witness1Name = safeWitness1,
                witness2Name = safeWitness2
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Data kontrak ${safeCustName.ifBlank { credit.customerName }} berhasil dirapikan"
                emitSound(SoundEvent.RECORD_SAVED)
                triggerAutoBackupIfEnabled()
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal merapikan data kontrak kredit"
            }
        }
    }

    fun deleteCredit(creditId: String) {
        if (!currentPermissions().canDeleteRecords) {
            _snackbarMessage.value = "Hanya Super User yang dapat menghapus kontrak kredit."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteCredit(wsId, creditId)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Kontrak kredit dihapus"
                triggerAutoBackupIfEnabled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus kontrak"
            }
        }
    }

    fun deletePayment(paymentId: String) {
        if (!currentPermissions().canDeleteRecords) {
            _snackbarMessage.value = "Hanya Super User yang dapat menghapus transaksi."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deletePayment(wsId, paymentId)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Catatan transaksi dihapus"
                triggerAutoBackupIfEnabled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus transaksi"
            }
        }
    }

    fun updateStoreProfile(
        storeName: String,
        storePhone: String,
        storeAddress: String,
        storeLogoBase64: String? = null,
        receiptFooterNote: String? = null,
        firstPartySignatureBase64: String? = null,
        defaultWitness1Name: String? = null,
        defaultWitness1SignatureBase64: String? = null,
        defaultWitness2Name: String? = null,
        defaultWitness2SignatureBase64: String? = null
    ) {
        if (!currentPermissions().canManageStoreSettings) {
            _snackbarMessage.value = "Hanya Super User yang dapat mengubah identitas usaha."
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeStoreName = if (strictSanitize) InputSanitizer.sanitizeText(storeName, maxLength = 120) else storeName.trim()
        val safeStorePhone = if (strictSanitize) InputSanitizer.sanitizePhone(storePhone) else storePhone.trim()
        val safeStoreAddress = if (strictSanitize) InputSanitizer.sanitizeText(storeAddress, maxLength = 300, allowNewlines = true) else storeAddress.trim()
        val safeFooter = receiptFooterNote?.let {
            if (strictSanitize) InputSanitizer.sanitizeText(it, maxLength = 300, allowNewlines = true) else it.trim()
        }
        val safeWitness1Name = defaultWitness1Name?.let {
            if (strictSanitize) InputSanitizer.sanitizeText(it, maxLength = 80) else it.trim().take(80)
        }
        val safeWitness2Name = defaultWitness2Name?.let {
            if (strictSanitize) InputSanitizer.sanitizeText(it, maxLength = 80) else it.trim().take(80)
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateStoreProfile(
                workspaceId = wsId,
                storeName = safeStoreName,
                storePhone = safeStorePhone,
                storeAddress = safeStoreAddress,
                storeLogoBase64 = storeLogoBase64,
                receiptFooterNote = safeFooter,
                firstPartySignatureBase64 = firstPartySignatureBase64,
                defaultWitness1Name = safeWitness1Name,
                defaultWitness1SignatureBase64 = defaultWitness1SignatureBase64,
                defaultWitness2Name = safeWitness2Name,
                defaultWitness2SignatureBase64 = defaultWitness2SignatureBase64
            )
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Identitas usaha, tanda tangan & data saksi diperbarui"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal memperbarui profil"
            }
        }
    }

    fun updateAgreementTemplate(templateText: String) {
        if (!currentPermissions().canManageStoreSettings) {
            _snackbarMessage.value = "Hanya Super User yang dapat mengubah template perjanjian default."
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val safeTemplate = if (strictSanitize) {
            InputSanitizer.sanitizeText(templateText, maxLength = 8_000, allowNewlines = true)
        } else {
            templateText.trim()
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.updateAgreementTemplate(wsId, safeTemplate)
            _isMutating.value = false
            res.onSuccess {
                _snackbarMessage.value = "Template perjanjian kredit default disimpan"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan template perjanjian"
            }
        }
    }

    fun updateReminderPreference(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(currentUserId, reminderEnabled = enabled)
        }
    }

    // Excel & SD Card backup (#6) dihapus untuk mengurangi beban memori & APK pada HP 2 GB

    fun restoreFromJson(jsonText: String) {
        if (!currentPermissions().canManageStoreSettings) {
            _snackbarMessage.value = "Hanya Super User yang dapat memulihkan cadangan data."
            return
        }
        val wsId = activeWorkspaceId()
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.restoreFromBackupJson(wsId, jsonText)
            _isMutating.value = false
            res.onSuccess { count ->
                _snackbarMessage.value = "Berhasil memulihkan $count data dari backup"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Format file backup tidak valid"
            }
        }
    }

    // --- Exclusive Master Owner (saputragadel@gmail.com) Super Admin License Actions ---

    fun saveSuperUserLicense(
        existingLicenseId: String?,
        email: String,
        displayName: String,
        passwordPlain: String,
        existingPasswordHash: String,
        phone: String,
        notes: String,
        durationDays: Int,
        expiresAtMillis: Long,
        active: Boolean,
        allowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.BOTH,
        maxStaffAccounts: Int = 0,
        canExportBackup: Boolean = true,
        canUseCalculator: Boolean = true,
        suspendReason: String = "",
        adminTag: String = "",
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur ini khusus untuk admin utama (${StaffAuthConstants.SUPER_USER_ID})."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.saveSuperUserLicense(
                existingLicenseId = existingLicenseId,
                email = email,
                displayName = displayName,
                passwordPlainOrEmpty = passwordPlain,
                existingPasswordHash = existingPasswordHash,
                phone = phone,
                notes = notes,
                durationDays = durationDays,
                expiresAtMillis = expiresAtMillis,
                active = active,
                allowedAppMode = allowedAppMode,
                maxStaffAccounts = maxStaffAccounts,
                canExportBackup = canExportBackup,
                canUseCalculator = canUseCalculator,
                suspendReason = suspendReason,
                adminTag = adminTag
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = if (existingLicenseId.isNullOrBlank()) "Tambah Super User" else "Edit Kontrol Super User",
                    detail = "$email • Mode=${allowedAppMode.shortLabel} • KuotaStaf=${if (maxStaffAccounts <= 0) "∞" else maxStaffAccounts}"
                )
                _snackbarMessage.value = if (existingLicenseId.isNullOrBlank()) {
                    "Super User $email berhasil ditambahkan ($durationDays hari)"
                } else {
                    "Data & kontrol Super User $email diperbarui"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan data Super User"
            }
        }
    }

    fun updateSuperUserAiFeatures(
        license: SuperUserLicense,
        allowedFeatures: List<String>,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur ini khusus untuk admin utama (${StaffAuthConstants.SUPER_USER_ID})."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.updateSuperUserAiFeatures(license.id, allowedFeatures)
            _isMutating.value = false
            res.onSuccess { saved ->
                emitSound(SoundEvent.RECORD_SAVED)
                val targetLabel = license.displayName.ifBlank { license.email }
                customizationStore.appendMasterAuditEvent(
                    action = "Atur Izin Fitur AI",
                    detail = "$targetLabel (${license.email}) • ${saved.size}/${AiManagedFeature.entries.size} fitur AI aktif"
                )
                _snackbarMessage.value = if (saved.isEmpty()) {
                    "Semua fitur AI baru disembunyikan untuk $targetLabel"
                } else {
                    "Izin AI $targetLabel disimpan (${saved.size}/${AiManagedFeature.entries.size} fitur aktif)"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan izin fitur AI Super User"
            }
        }
    }

    fun bulkUpdateSuperUserAiFeatures(
        allowedFeatures: List<String>,
        onlyActive: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur ini khusus untuk admin utama (${StaffAuthConstants.SUPER_USER_ID})."
            return
        }
        val currentLicenses = currentSuccessData()?.superUserLicenses.orEmpty()
        if (currentLicenses.isEmpty()) {
            _snackbarMessage.value = "Belum ada akun Super User lain yang terdaftar."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.bulkUpdateSuperUserAiFeatures(
                licenses = currentLicenses,
                allowedAiFeatures = allowedFeatures,
                onlyActive = onlyActive
            )
            _isMutating.value = false
            res.onSuccess { count ->
                emitSound(SoundEvent.RECORD_SAVED)
                val cleanCount = AiManagedFeature.sanitizeIds(allowedFeatures).size
                customizationStore.appendMasterAuditEvent(
                    action = "Atur Izin AI Massal",
                    detail = "$count Super User • $cleanCount/${AiManagedFeature.entries.size} fitur AI aktif"
                )
                _snackbarMessage.value = if (count == 0) {
                    "Tidak ada Super User aktif yang memenuhi syarat."
                } else {
                    "Izin AI ($cleanCount/${AiManagedFeature.entries.size} fitur) diterapkan ke $count Super User"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menerapkan izin AI massal"
            }
        }
    }

    fun updateSuperUserFirebaseAppCheckToken(
        license: SuperUserLicense,
        rawToken: String,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur ini khusus untuk admin utama (${StaffAuthConstants.SUPER_USER_ID})."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.updateSuperUserFirebaseAppCheckToken(license.id, rawToken)
            _isMutating.value = false
            res.onSuccess { savedToken ->
                emitSound(SoundEvent.RECORD_SAVED)
                val targetLabel = license.displayName.ifBlank { license.email }
                customizationStore.appendMasterAuditEvent(
                    action = if (savedToken.isBlank()) "Hapus Token AI Super User" else "Kirim Token AI Super User",
                    detail = "$targetLabel (${license.email}) • ${if (savedToken.isBlank()) "Token dicabut" else "UUID ${savedToken.take(8)}..."}"
                )
                _snackbarMessage.value = if (savedToken.isBlank()) {
                    "Token Firebase AI dihapus dari $targetLabel"
                } else {
                    "Token Firebase AI dikirim ke $targetLabel — akan aktif otomatis di HP mereka"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan Token Firebase AI"
            }
        }
    }

    fun bulkUpdateSuperUserFirebaseAppCheckToken(
        rawToken: String,
        onlyActive: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur ini khusus untuk admin utama (${StaffAuthConstants.SUPER_USER_ID})."
            return
        }
        val currentLicenses = currentSuccessData()?.superUserLicenses.orEmpty()
        if (currentLicenses.isEmpty()) {
            _snackbarMessage.value = "Belum ada akun Super User lain yang terdaftar."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.bulkUpdateSuperUserFirebaseAppCheckToken(
                licenses = currentLicenses,
                rawToken = rawToken,
                onlyActive = onlyActive
            )
            _isMutating.value = false
            res.onSuccess { count ->
                emitSound(SoundEvent.RECORD_SAVED)
                val cleanToken = rawToken.trim()
                customizationStore.appendMasterAuditEvent(
                    action = if (cleanToken.isBlank()) "Hapus Token AI Massal" else "Kirim Token AI ke Semua Super User",
                    detail = "$count Super User • ${if (cleanToken.isBlank()) "Token dicabut" else "UUID ${cleanToken.take(8)}..."}"
                )
                _snackbarMessage.value = when {
                    count == 0 -> "Tidak ada Super User aktif yang memenuhi syarat."
                    cleanToken.isBlank() -> "Token Firebase AI dihapus dari $count Super User"
                    else -> "Token Firebase AI berhasil dikirim ke $count Super User — fitur AI siap dipakai di HP mereka"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal membagikan Token Firebase AI ke semua Super User"
            }
        }
    }

    fun extendSuperUserLicenseDays(
        license: SuperUserLicense,
        addDays: Int,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur ini khusus untuk admin utama (${StaffAuthConstants.SUPER_USER_ID})."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.extendSuperUserLicenseDays(license, addDays)
            _isMutating.value = false
            res.onSuccess { newExpiry ->
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Tambah Masa Aktif Super User",
                    detail = "${license.email} +$addDays hari (s/d ${FormatUtils.formatDate(newExpiry)})"
                )
                _snackbarMessage.value = "Waktu Super User ${license.email} ditambah +$addDays hari (s/d ${FormatUtils.formatDate(newExpiry)})"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menambah waktu Super User"
            }
        }
    }

    fun adjustSuperUserLicenseTime(
        license: SuperUserLicense,
        deltaDays: Int,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        if (deltaDays > 0) {
            extendSuperUserLicenseDays(license, deltaDays, onDone)
            return
        }
        val now = System.currentTimeMillis()
        val reducedExpiry = (license.expiresAtMillis + deltaDays.toLong() * StaffAuthConstants.MILLIS_PER_DAY)
            .coerceAtLeast(now - 60_000L)
        val remainingDays = ((reducedExpiry - now) / StaffAuthConstants.MILLIS_PER_DAY)
            .toInt()
            .coerceIn(1, 3650)
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.adjustSuperUserLicenseExpiry(
                licenseId = license.id,
                newExpiresAtMillis = reducedExpiry,
                newDurationDays = remainingDays,
                active = license.active
            )
            _isMutating.value = false
            res.onSuccess { newExp ->
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Kurangi Masa Aktif Super User",
                    detail = "${license.email} ($deltaDays hari → s/d ${FormatUtils.formatDate(newExp)})"
                )
                _snackbarMessage.value = if (newExp <= now) {
                    "Masa aktif ${license.email} telah berakhir sekarang"
                } else {
                    "Masa aktif ${license.email} dikurangi menjadi s/d ${FormatUtils.formatDate(newExp)}"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengubah masa aktif"
            }
        }
    }

    fun setSuperUserExactDaysFromNow(
        license: SuperUserLicense,
        exactDays: Int,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val safeDays = exactDays.coerceIn(1, 3650)
        val now = System.currentTimeMillis()
        val newExpiry = now + safeDays.toLong() * StaffAuthConstants.MILLIS_PER_DAY
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.adjustSuperUserLicenseExpiry(
                licenseId = license.id,
                newExpiresAtMillis = newExpiry,
                newDurationDays = safeDays,
                active = true
            )
            _isMutating.value = false
            res.onSuccess { newExp ->
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Atur Ulang Masa Aktif Super User",
                    detail = "${license.email} → $safeDays hari dari hari ini (s/d ${FormatUtils.formatDate(newExp)})"
                )
                _snackbarMessage.value = "Masa aktif ${license.email} diatur ke $safeDays hari (s/d ${FormatUtils.formatDate(newExp)})"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengatur masa aktif"
            }
        }
    }

    fun forceExpireSuperUserLicense(license: SuperUserLicense, onDone: () -> Unit = {}) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val expiredMillis = (System.currentTimeMillis() - 60_000L).coerceAtLeast(1L)
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.adjustSuperUserLicenseExpiry(
                licenseId = license.id,
                newExpiresAtMillis = expiredMillis,
                newDurationDays = 1,
                active = license.active
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.WARNING_ERROR)
                customizationStore.appendMasterAuditEvent(
                    action = "Akhiri Masa Aktif Paksa",
                    detail = "${license.email} diakhiri segera oleh Super Admin"
                )
                _snackbarMessage.value = "Masa aktif ${license.email} diakhiri sekarang — sesi langsung terkunci"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengakhiri masa aktif"
            }
        }
    }

    fun resetSuperUserLicensePassword(
        license: SuperUserLicense,
        newPasswordPlain: String,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.resetSuperUserLicensePassword(license.id, newPasswordPlain)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Reset Sandi Super User",
                    detail = "Sandi login ${license.email} direset oleh Super Admin"
                )
                _snackbarMessage.value = "Sandi Super User ${license.email} berhasil direset"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mereset sandi Super User"
            }
        }
    }

    fun toggleSuperUserLicenseActive(
        licenseId: String,
        active: Boolean,
        suspendReason: String = ""
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val targetEmail = currentSuccessData()?.superUserLicenses?.find { it.id == licenseId }?.email ?: licenseId
        viewModelScope.launch {
            accessRepository.toggleSuperUserLicenseActive(licenseId, active, suspendReason)
                .onSuccess {
                    emitSound(if (active) SoundEvent.RECORD_SAVED else SoundEvent.WARNING_ERROR)
                    customizationStore.appendMasterAuditEvent(
                        action = if (active) "Aktifkan Super User" else "Blokir/Nonaktifkan Super User",
                        detail = if (active) targetEmail else "$targetEmail • ${suspendReason.ifBlank { "Tanpa catatan" }}"
                    )
                    _snackbarMessage.value = if (active) "Akses Super User diaktifkan kembali" else "Akses Super User diblokir/dinonaktifkan"
                }
                .onFailure { err ->
                    emitSound(SoundEvent.WARNING_ERROR)
                    _snackbarMessage.value = err.localizedMessage ?: "Gagal mengubah status Super User"
                }
        }
    }

    fun bulkExtendSuperUserLicenses(
        addDays: Int,
        includeExpired: Boolean,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val now = System.currentTimeMillis()
        val all = currentSuccessData()?.superUserLicenses.orEmpty()
        val targets = if (includeExpired) {
            all.filter { it.active }
        } else {
            all.filter { it.isUsable(now) }
        }
        if (targets.isEmpty()) {
            _snackbarMessage.value = "Tidak ada akun Super User yang memenuhi kriteria untuk diperpanjang."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.bulkExtendSuperUserLicenses(targets, addDays)
            _isMutating.value = false
            res.onSuccess { count ->
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Perpanjangan Massal Super User",
                    detail = "$count akun ditambah +$addDays hari"
                )
                _snackbarMessage.value = "$count akun Super User berhasil diperpanjang +$addDays hari"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal melakukan perpanjangan massal"
            }
        }
    }

    fun bulkDeactivateExpiredSuperUsers() {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val all = currentSuccessData()?.superUserLicenses.orEmpty()
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.bulkDeactivateExpiredSuperUsers(all)
            _isMutating.value = false
            res.onSuccess { count ->
                emitSound(SoundEvent.RECORD_SAVED)
                if (count > 0) {
                    customizationStore.appendMasterAuditEvent(
                        action = "Nonaktifkan Massal Akun Habis",
                        detail = "$count akun Super User habis dinonaktifkan otomatis"
                    )
                    _snackbarMessage.value = "$count akun Super User habis berhasil dinonaktifkan"
                } else {
                    _snackbarMessage.value = "Tidak ada akun aktif yang masa berlakunya habis"
                }
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menonaktifkan akun habis"
            }
        }
    }

    fun sendExpiryRemindersToExpiringSuperUsers(warningDays: Int) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val data = currentSuccessData() ?: return
        val now = System.currentTimeMillis()
        val expiring = data.superUserLicenses.filter {
            it.isUsable(now) && it.remainingDaysCeil(now) <= warningDays.coerceIn(1, 30)
        }
        if (expiring.isEmpty()) {
            _snackbarMessage.value = "Tidak ada Super User yang masa aktifnya ≤ $warningDays hari"
            return
        }
        val senderName = data.profile?.storeName?.takeIf { it.isNotBlank() } ?: "Super Admin"
        viewModelScope.launch {
            _isMutating.value = true
            var sentCount = 0
            expiring.forEach { lic ->
                val rem = lic.remainingDaysCeil(now)
                val msg = "Halo ${lic.displayName}, pengingat masa aktif Super User Anda tersisa $rem hari lagi (berakhir ${FormatUtils.formatDate(lic.expiresAtMillis)}). Segera ajukan perpanjangan sewa agar operasional toko tidak terhenti."
                val res = accessRepository.sendSuperUserChat(
                    targetEmail = lic.email,
                    targetName = lic.displayName,
                    senderDisplayName = senderName,
                    messageText = msg
                )
                if (res.isSuccess) sentCount++
            }
            _isMutating.value = false
            emitSound(SoundEvent.RECORD_SAVED)
            customizationStore.appendMasterAuditEvent(
                action = "Kirim Pengingat Sewa Massal",
                detail = "Terkirim ke $sentCount Super User (sisa ≤ $warningDays hari)"
            )
            _snackbarMessage.value = "Pengingat masa aktif terkirim ke $sentCount Super User via Chat & Notifikasi"
        }
    }

    fun deleteSuperUserLicense(licenseId: String) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val targetEmail = currentSuccessData()?.superUserLicenses?.find { it.id == licenseId }?.email ?: licenseId
        viewModelScope.launch {
            accessRepository.deleteSuperUserLicense(licenseId)
                .onSuccess {
                    emitSound(SoundEvent.RECORD_SAVED)
                    customizationStore.appendMasterAuditEvent(
                        action = "Hapus Super User",
                        detail = "Lisensi $targetEmail dihapus permanen"
                    )
                    _snackbarMessage.value = "Akun Super User dihapus dari daftar aktif"
                }
                .onFailure { err ->
                    emitSound(SoundEvent.WARNING_ERROR)
                    _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus Super User"
                }
        }
    }

    // --- Super User Registration Request Flow (Login Form -> saputragadel@gmail.com) ---

    fun submitSuperUserRegistration(
        emailInput: String,
        displayName: String,
        passwordPlain: String,
        requestedDays: Int,
        whatsappNumber: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (currentSuccessData()?.superUserBillingConfig?.allowNewRegistrations == false) {
            emitSound(SoundEvent.WARNING_ERROR)
            onResult(false, "Pendaftaran Super User baru sedang ditutup sementara oleh Super Admin.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.submitSuperUserRequest(
                emailInput = emailInput,
                displayName = displayName,
                passwordPlain = passwordPlain,
                requestedDays = requestedDays,
                whatsappNumber = whatsappNumber
            )
            _isMutating.value = false
            res.onSuccess {
                val msg = "Pendaftaran Super User terkirim ke admin utama (${StaffAuthConstants.SUPER_USER_ID}). Tunggu persetujuan."
                _snackbarMessage.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mengirim pendaftaran Super User"
                onResult(false, msg)
            }
        }
    }

    fun approveSuperUserRequest(
        request: SuperUserRegistrationRequest,
        overrideDays: Int? = null
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menyetujui pendaftaran."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.approveSuperUserRequest(request, overrideDays)
            _isMutating.value = false
            res.onSuccess { expiry ->
                val daysUsed = overrideDays ?: request.requestedDays
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Setujui Pendaftaran Super User",
                    detail = "${request.displayName} (${request.email}) +$daysUsed hari"
                )
                _snackbarMessage.value = "Super User ${request.displayName} diterima & ditambahkan ($daysUsed hari, s/d ${FormatUtils.formatDate(expiry)})"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyetujui pendaftaran Super User"
            }
        }
    }

    fun rejectSuperUserRequest(request: SuperUserRegistrationRequest) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menolak pendaftaran."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.rejectSuperUserRequest(request.id)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.WARNING_ERROR)
                customizationStore.appendMasterAuditEvent(
                    action = "Tolak Pendaftaran Super User",
                    detail = "${request.displayName} (${request.email})"
                )
                _snackbarMessage.value = "Pendaftaran Super User ${request.displayName} ditolak"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menolak pendaftaran Super User"
            }
        }
    }

    fun deleteSuperUserRegistrationRequest(request: SuperUserRegistrationRequest) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.deleteSuperUserRegistrationRequest(request.id)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Hapus Riwayat Pendaftaran",
                    detail = "${request.displayName} (${request.email} • ${request.statusEnum().labelId})"
                )
                _snackbarMessage.value = "Riwayat pendaftaran ${request.displayName} dihapus"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus riwayat pendaftaran"
            }
        }
    }

    fun saveSuperUserGlobalControls(
        allowNewRegistrations: Boolean,
        defaultTrialDays: Int,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        globalAnnouncement: String,
        expiryWarningDays: Int,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super Admin yang dapat mengubah kontrol global."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.saveSuperUserGlobalControls(
                allowNewRegistrations = allowNewRegistrations,
                defaultTrialDays = defaultTrialDays,
                maintenanceMode = maintenanceMode,
                maintenanceMessage = maintenanceMessage,
                globalAnnouncement = globalAnnouncement,
                expiryWarningDays = expiryWarningDays
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Perbarui Kebijakan Global Super User",
                    detail = "Daftar=${if (allowNewRegistrations) "Buka" else "Tutup"}, Maintenance=${if (maintenanceMode) "AKTIF" else "Mati"}, Trial=${defaultTrialDays}h, Warning=${expiryWarningDays}h"
                )
                _snackbarMessage.value = "Kebijakan & kendali global Super User berhasil disimpan ke cloud"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan kebijakan global"
            }
        }
    }

    fun deleteProcessedSuperUserRenewals() {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        val all = currentSuccessData()?.allSuperUserRenewals.orEmpty()
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.deleteProcessedSuperUserRenewals(all)
            _isMutating.value = false
            res.onSuccess { count ->
                emitSound(SoundEvent.RECORD_SAVED)
                if (count > 0) {
                    customizationStore.appendMasterAuditEvent(
                        action = "Bersihkan Riwayat Sewa Selesai",
                        detail = "$count riwayat perpanjangan (Disetujui/Ditolak) dihapus"
                    )
                    _snackbarMessage.value = "$count riwayat perpanjangan selesai berhasil dibersihkan"
                } else {
                    _snackbarMessage.value = "Tidak ada riwayat perpanjangan selesai untuk dibersihkan"
                }
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal membersihkan riwayat perpanjangan"
            }
        }
    }

    // --- Super User Chat (Master-Only Broadcast & Direct Chat with Media, Read Receipts & Auto-Reply) ---

    fun sendSuperUserChat(
        targetEmail: String,
        targetName: String,
        messageText: String,
        mediaType: ChatMediaType = ChatMediaType.NONE,
        mediaBase64: String = "",
        videoThumbBase64: String = "",
        mediaFileName: String = "",
        mediaDurationMs: Long = 0L,
        onSent: () -> Unit = {}
    ) {
        if (currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Fitur chat Super User hanya untuk akun Super User."
            return
        }
        val strictSanitize = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
        val cleanText = if (strictSanitize) {
            InputSanitizer.sanitizeText(messageText, maxLength = 1_500, allowNewlines = true)
        } else {
            messageText.trim()
        }
        val safeMediaFileName = if (strictSanitize) {
            InputSanitizer.sanitizeFileName(mediaFileName, maxLength = 120)
        } else {
            mediaFileName.trim()
        }
        val hasMedia = mediaType != ChatMediaType.NONE && mediaBase64.isNotBlank()
        if (cleanText.isEmpty() && !hasMedia) return

        val resolvedTargetEmail: String
        val resolvedTargetName: String
        if (isMasterGoogleOwner) {
            val trimmed = targetEmail.trim()
            if (trimmed.isEmpty() || trimmed.equals(StaffAuthConstants.SUPER_USER_CHAT_ALL, ignoreCase = true)) {
                resolvedTargetEmail = StaffAuthConstants.SUPER_USER_CHAT_ALL
                resolvedTargetName = "Semua Super User"
            } else {
                resolvedTargetEmail = trimmed.lowercase()
                resolvedTargetName = targetName.trim().ifEmpty { resolvedTargetEmail.substringBefore("@") }
            }
        } else {
            // Non-master Super Users can ONLY reply privately to saputragadel@gmail.com
            if (targetEmail.equals(StaffAuthConstants.SUPER_USER_CHAT_ALL, ignoreCase = true)) {
                _snackbarMessage.value = "Hanya Admin Utama yang dapat mengirim chat ke semua Super User."
                return
            }
            resolvedTargetEmail = StaffAuthConstants.SUPER_USER_ID
            resolvedTargetName = "Admin Utama"
        }

        val data = currentSuccessData()
        val senderName = if (isMasterGoogleOwner) {
            data?.profile?.storeName?.takeIf { it.isNotBlank() } ?: "Admin Utama"
        } else {
            data?.ownSuperUserLicense?.displayName?.takeIf { it.isNotBlank() }
                ?: data?.profile?.storeName?.takeIf { it.isNotBlank() }
                ?: currentUserEmail.substringBefore("@").ifBlank { "Super User" }
        }

        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.sendSuperUserChat(
                targetEmail = resolvedTargetEmail,
                targetName = resolvedTargetName,
                senderDisplayName = senderName,
                messageText = cleanText,
                mediaType = mediaType,
                mediaBase64 = mediaBase64,
                videoThumbBase64 = videoThumbBase64,
                mediaFileName = safeMediaFileName,
                mediaDurationMs = mediaDurationMs
            )
            _isMutating.value = false
            res.onSuccess {
                onSent()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengirim pesan chat"
            }
        }
    }

    fun markSuperUserChatsRead(messageIds: List<String>) {
        if (currentRole() != WorkspaceRole.SUPER_USER || messageIds.isEmpty()) return
        viewModelScope.launch {
            accessRepository.markSuperUserChatsRead(messageIds)
        }
    }

    fun saveMasterAutoReplyConfig(
        enabled: Boolean,
        message: String,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User Utama yang dapat mengatur balas otomatis chat."
            return
        }
        val cleanMsg = message.trim()
            .ifEmpty { SuperUserBillingConfig.DEFAULT_MASTER_AUTO_REPLY }
            .take(500)
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.saveMasterAutoReplyConfig(
                enabled = enabled,
                message = cleanMsg
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Pengaturan Balas Otomatis Chat",
                    detail = "Status=${if (enabled) "AKTIF" else "Mati"}, Pesan=${cleanMsg.take(60)}"
                )
                _snackbarMessage.value = if (enabled) {
                    "Balas otomatis chat aktif saat Super User Utama tidak membuka aplikasi"
                } else {
                    "Balas otomatis chat dinonaktifkan"
                }
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan pengaturan balas otomatis"
            }
        }
    }

    fun quickApproveRenewalById(renewalId: String) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER || renewalId.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.approveSuperUserRenewalById(renewalId)
            _isMutating.value = false
            res.onSuccess { newExpiry ->
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "Perpanjangan sewa disetujui! Aktif sampai ${FormatUtils.formatDate(newExpiry)}"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyetujui perpanjangan sewa"
            }
        }
    }

    fun quickRejectRenewalById(renewalId: String) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER || renewalId.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.rejectSuperUserRenewalRequest(renewalId)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "Pengajuan perpanjangan sewa ditolak"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menolak perpanjangan sewa"
            }
        }
    }

    fun quickApproveRequestById(requestId: String) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER || requestId.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.approveSuperUserRequestById(requestId)
            _isMutating.value = false
            res.onSuccess { newExpiry ->
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "Pendaftaran Super User diterima! Aktif sampai ${FormatUtils.formatDate(newExpiry)}"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menerima pendaftaran Super User"
            }
        }
    }

    fun quickRejectRequestById(requestId: String) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER || requestId.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.rejectSuperUserRequest(requestId)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "Pendaftaran Super User ditolak"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menolak pendaftaran Super User"
            }
        }
    }

    fun quickExtendLicenseById(licenseId: String, days: Int = 30) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER || licenseId.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.extendSuperUserLicenseById(licenseId, days)
            _isMutating.value = false
            res.onSuccess { newExpiry ->
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "Masa aktif Super User ditambah +$days hari (sampai ${FormatUtils.formatDate(newExpiry)})"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menambah masa aktif Super User"
            }
        }
    }

    fun quickAcceptInviteById(inviteId: String) {
        if (inviteId.isBlank()) return
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.acceptWorkspaceInviteById(inviteId)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "Undangan workspace berhasil diterima"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menerima undangan workspace"
            }
        }
    }

    fun deleteSuperUserChat(messageId: String) {
        if (currentRole() != WorkspaceRole.SUPER_USER) return
        viewModelScope.launch {
            accessRepository.deleteSuperUserChat(messageId)
                .onSuccess {
                    _snackbarMessage.value = "Pesan chat dihapus"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus pesan chat"
                }
        }
    }

    // --- Super User Rental Payment Settings & Extension Proof Review ---

    fun saveSuperUserBillingConfig(
        bankName: String,
        accountNumber: String,
        accountHolderName: String,
        otherPaymentMethods: String,
        priceNote: String,
        dailyPriceRupiah: Long,
        whatsappContact: String,
        qrisPhotoBase64: String,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Admin Utama yang dapat mengatur rekening & metode pembayaran sewa."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.saveSuperUserBillingConfig(
                bankName = bankName,
                accountNumber = accountNumber,
                accountHolderName = accountHolderName,
                otherPaymentMethods = otherPaymentMethods,
                priceNote = priceNote,
                dailyPriceRupiah = dailyPriceRupiah,
                whatsappContact = whatsappContact,
                qrisPhotoBase64 = qrisPhotoBase64
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Ubah Pengaturan Pembayaran Sewa",
                    detail = "Tarif ${FormatUtils.formatRupiah(dailyPriceRupiah)}/hari • $bankName $accountNumber"
                )
                _snackbarMessage.value = "Pengaturan harga harian & rekening pembayaran sewa berhasil disimpan"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyimpan pengaturan pembayaran sewa"
            }
        }
    }

    fun submitSuperUserRenewal(
        displayName: String,
        requestedDays: Int,
        amountPaid: Long,
        paymentMethod: String,
        senderAccountName: String,
        notes: String,
        proofPhotoBase64: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        if (isMasterGoogleOwner) {
            onResult(false, "Akun Admin Utama sudah aktif permanen.")
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.submitSuperUserRenewalRequest(
                displayName = displayName,
                requestedDays = requestedDays,
                amountPaid = amountPaid,
                paymentMethod = paymentMethod,
                senderAccountName = senderAccountName,
                notes = notes,
                proofPhotoBase64 = proofPhotoBase64
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                val msg = "Bukti pembayaran perpanjangan sewa (+$requestedDays hari) terkirim ke Admin Utama. Menunggu konfirmasi."
                _snackbarMessage.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                val msg = err.localizedMessage ?: "Gagal mengirim bukti perpanjangan sewa"
                _snackbarMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    fun approveSuperUserRenewal(
        request: SuperUserRenewalRequest,
        overrideDays: Int? = null
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Admin Utama yang dapat menyetujui perpanjangan sewa."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.approveSuperUserRenewalRequest(request, overrideDays)
            _isMutating.value = false
            res.onSuccess { newExpiry ->
                val granted = overrideDays ?: request.requestedDays
                emitSound(SoundEvent.PAID_OFF_LUNAS)
                customizationStore.appendMasterAuditEvent(
                    action = "Setujui Perpanjangan Sewa",
                    detail = "${request.displayName} +$granted hari (s/d ${FormatUtils.formatDate(newExpiry)})"
                )
                _snackbarMessage.value = "Perpanjangan sewa ${request.displayName} disetujui (+$granted hari, s/d ${FormatUtils.formatDate(newExpiry)})"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menyetujui perpanjangan sewa"
            }
        }
    }

    fun rejectSuperUserRenewal(request: SuperUserRenewalRequest) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Admin Utama yang dapat menolak perpanjangan sewa."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.rejectSuperUserRenewalRequest(request.id)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.WARNING_ERROR)
                customizationStore.appendMasterAuditEvent(
                    action = "Tolak Perpanjangan Sewa",
                    detail = "${request.displayName} (${request.email})"
                )
                _snackbarMessage.value = "Pengajuan perpanjangan sewa ${request.displayName} ditolak"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menolak perpanjangan sewa"
            }
        }
    }

    fun deleteSuperUserRenewal(request: SuperUserRenewalRequest) {
        val isAllowedMaster = isMasterGoogleOwner && currentRole() == WorkspaceRole.SUPER_USER
        val isOwnRequest = !isMasterGoogleOwner && request.requesterUid == currentUserId
        if (!isAllowedMaster && !isOwnRequest) {
            _snackbarMessage.value = "Anda tidak memiliki izin menghapus riwayat pengajuan ini."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.deleteSuperUserRenewalRequest(request.id)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                if (isAllowedMaster) {
                    customizationStore.appendMasterAuditEvent(
                        action = "Hapus Riwayat Perpanjangan Sewa",
                        detail = "${request.displayName} (+${request.requestedDays} hari • ${request.statusEnum().labelId})"
                    )
                }
                _snackbarMessage.value = "Riwayat pengajuan perpanjangan berhasil dihapus"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus riwayat pengajuan perpanjangan"
            }
        }
    }

    // --- Exclusive Master Super User App Update Distribution & History Management ---

    fun publishAppUpdateRelease(
        versionName: String,
        versionCode: Int,
        apkFileName: String,
        apkFileSizeBytes: Long,
        downloadUrl: String,
        releaseNotes: String,
        mandatory: Boolean,
        active: Boolean,
        onDone: () -> Unit = {}
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User Utama yang dapat mengirim update APK."
            return
        }
        val safeUrl = if (downloadUrl.isBlank()) {
            ""
        } else {
            InputSanitizer.sanitizeHttpsUrl(downloadUrl) ?: run {
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = "Tautan unduhan APK harus menggunakan alamat HTTPS yang valid."
                return
            }
        }
        val safeVersionName = InputSanitizer.sanitizeText(versionName, maxLength = 40)
        val safeApkName = InputSanitizer.sanitizeFileName(apkFileName, maxLength = 120)
        val safeReleaseNotes = InputSanitizer.sanitizeText(releaseNotes, maxLength = 2_000, allowNewlines = true)
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.publishAppUpdateRelease(
                versionName = safeVersionName,
                versionCode = versionCode,
                apkFileName = safeApkName,
                apkFileSizeBytes = apkFileSizeBytes,
                downloadUrl = safeUrl,
                releaseNotes = safeReleaseNotes,
                mandatory = mandatory,
                active = active
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Kirim Update APK",
                    detail = "v$safeVersionName (kode $versionCode) • ${safeApkName.ifEmpty { "APK" }}"
                )
                _snackbarMessage.value = "Update aplikasi v$safeVersionName berhasil dikirim ke seluruh Super User!"
                onDone()
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengirim update APK"
            }
        }
    }

    fun updateAppUpdateReleaseStatus(
        release: AppUpdateRelease,
        active: Boolean,
        mandatory: Boolean
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User Utama yang dapat mengubah status update APK."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.updateAppUpdateReleaseStatus(
                releaseId = release.id,
                active = active,
                mandatory = mandatory
            )
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Ubah Status Update APK",
                    detail = "v${release.versionName} • Aktif=${if (active) "Ya" else "Tidak"}, Wajib=${if (mandatory) "Ya" else "Tidak"}"
                )
                _snackbarMessage.value = "Status update v${release.versionName} diperbarui"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal mengubah status update APK"
            }
        }
    }

    fun deleteAppUpdateRelease(release: AppUpdateRelease) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            _snackbarMessage.value = "Hanya Super User Utama yang dapat menghapus riwayat APK."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val res = accessRepository.deleteAppUpdateRelease(release.id)
            _isMutating.value = false
            res.onSuccess {
                emitSound(SoundEvent.RECORD_SAVED)
                customizationStore.appendMasterAuditEvent(
                    action = "Hapus Riwayat Update APK",
                    detail = "v${release.versionName} (${release.apkFileName})"
                )
                _snackbarMessage.value = "Riwayat update v${release.versionName} berhasil dihapus"
            }.onFailure { err ->
                emitSound(SoundEvent.WARNING_ERROR)
                _snackbarMessage.value = err.localizedMessage ?: "Gagal menghapus riwayat update APK"
            }
        }
    }

    // --- Exclusive Master Super User Security Management (PBKDF2, 6-Digit Vault PIN, FLAG_SECURE, Audit Log) ---

    fun changeMasterPassword(
        currentPassword: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            onResult(false, "Hanya Super User Utama yang dapat mengubah sandi keamanan ini.")
            return
        }
        val cleanNew = newPassword.trim()
        if (cleanNew.length < 8) {
            emitSound(SoundEvent.WARNING_ERROR)
            onResult(false, "Sandi baru minimal 8 karakter.")
            return
        }
        val cloudCustomHash = currentSuccessData()?.profile?.superUserPasswordHash?.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            val currentSec = customizationStore.masterSecurityFlow.first()
            val currentValid = withContext(Dispatchers.Default) {
                MasterSecurityManager.verifyMasterPassword(
                    inputPassword = currentPassword,
                    localCustomHash = currentSec.customMasterPasswordHash,
                    cloudCustomHash = cloudCustomHash
                )
            }
            if (!currentValid) {
                emitSound(SoundEvent.WARNING_ERROR)
                customizationStore.appendMasterAuditEvent(
                    action = "Ubah Sandi Utama Gagal",
                    detail = "Verifikasi sandi saat ini tidak cocok",
                    success = false
                )
                onResult(false, "Sandi saat ini tidak cocok.")
                return@launch
            }
            val newPbkdf2Hash = withContext(Dispatchers.Default) {
                MasterSecurityManager.hashSecretPbkdf2(cleanNew)
            }
            customizationStore.updateMasterSecurity { sec ->
                sec.copy(
                    customMasterPasswordHash = newPbkdf2Hash,
                    failedLoginAttempts = 0,
                    lockoutUntilMillis = 0L
                )
            }
            customizationStore.appendMasterAuditEvent(
                action = "Sandi Super User Utama Diperbarui",
                detail = "Terenkripsi dengan PBKDF2-HMAC-SHA256 (salted)",
                success = true
            )
            emitSound(SoundEvent.RECORD_SAVED)
            _snackbarMessage.value = "Sandi Super User Utama berhasil diperbarui dengan enkripsi PBKDF2"
            onResult(true, "Sandi utama berhasil diperbarui.")
        }
    }

    fun configureMasterPin(
        enable: Boolean,
        newPin: String?,
        onResult: (Boolean, String) -> Unit
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) {
            onResult(false, "Akses ditolak.")
            return
        }
        viewModelScope.launch {
            if (!enable) {
                customizationStore.updateMasterSecurity { sec ->
                    sec.copy(pinEnabled = false, pinHash = "")
                }
                customizationStore.appendMasterAuditEvent(
                    action = "PIN Brankas Dinonaktifkan",
                    detail = "Kunci PIN 6 digit dimatikan oleh Super User Utama",
                    success = true
                )
                emitSound(SoundEvent.RECORD_SAVED)
                onResult(true, "PIN Brankas 6 digit dinonaktifkan.")
                return@launch
            }
            val cleanPin = newPin.orEmpty().trim()
            if (!MasterSecurityManager.isValidPinFormat(cleanPin)) {
                emitSound(SoundEvent.WARNING_ERROR)
                onResult(false, "PIN wajib terdiri dari 6 angka.")
                return@launch
            }
            val pinHash = withContext(Dispatchers.Default) {
                MasterSecurityManager.hashSecretPbkdf2(cleanPin)
            }
            customizationStore.updateMasterSecurity { sec ->
                sec.copy(pinEnabled = true, pinHash = pinHash)
            }
            customizationStore.appendMasterAuditEvent(
                action = "PIN Brankas 6 Digit Diaktifkan",
                detail = "PIN keamanan PBKDF2 disimpan untuk aksi sensitif & kunci otomatis",
                success = true
            )
            emitSound(SoundEvent.RECORD_SAVED)
            _snackbarMessage.value = "PIN Brankas 6 digit berhasil disimpan"
            onResult(true, "PIN 6 digit aktif.")
        }
    }

    fun verifyMasterPin(pin: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val currentSec = customizationStore.masterSecurityFlow.first()
            if (!currentSec.pinEnabled || currentSec.pinHash.isBlank()) {
                onResult(true, null)
                return@launch
            }
            val ok = withContext(Dispatchers.Default) {
                MasterSecurityManager.verifySecret(pin, currentSec.pinHash)
            }
            if (ok) {
                emitSound(SoundEvent.RECORD_SAVED)
                onResult(true, null)
            } else {
                emitSound(SoundEvent.WARNING_ERROR)
                customizationStore.appendMasterAuditEvent(
                    action = "Verifikasi PIN Gagal",
                    detail = "Percobaan PIN 6 digit tidak cocok",
                    success = false
                )
                onResult(false, "PIN 6 digit tidak cocok.")
            }
        }
    }

    fun updateMasterSecurityToggles(
        requirePinForSensitive: Boolean,
        autoLockMinutes: Int,
        screenSecurityFlag: Boolean
    ) {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        viewModelScope.launch {
            customizationStore.updateMasterSecurity { sec ->
                sec.copy(
                    requirePinForSensitiveActions = requirePinForSensitive,
                    autoLockMinutes = autoLockMinutes.coerceIn(0, 60),
                    screenSecurityFlagEnabled = screenSecurityFlag
                )
            }
            customizationStore.appendMasterAuditEvent(
                action = "Pengaturan Keamanan Diperbarui",
                detail = "PIN Aksi=${if (requirePinForSensitive) "Ya" else "Tidak"}, AutoLock=${autoLockMinutes}m, AntiScreenshot=${if (screenSecurityFlag) "Aktif" else "Mati"}",
                success = true
            )
            emitSound(SoundEvent.RECORD_SAVED)
            _snackbarMessage.value = "Pengaturan keamanan Super User Utama disimpan"
        }
    }

    fun clearMasterAuditLog() {
        if (!isMasterGoogleOwner || currentRole() != WorkspaceRole.SUPER_USER) return
        viewModelScope.launch {
            customizationStore.clearMasterAuditLog()
            emitSound(SoundEvent.RECORD_SAVED)
            _snackbarMessage.value = "Log audit keamanan dibersihkan"
        }
    }

    /**
     * Configures the 6-digit Security PIN protecting sensitive financial transactions
     * (canceling payments, deleting credits/customers/products, editing credit details, restoring backups)
     * for any authenticated user on this device using salted PBKDF2-HMAC-SHA256 hashing.
     */
    fun configureTransactionPin(
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean = true,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val currentSec = customizationStore.masterSecurityFlow.first()
            if (!enable) {
                customizationStore.updateMasterSecurity { sec ->
                    sec.copy(
                        pinEnabled = false,
                        pinHash = "",
                        requirePinForSensitiveActions = false
                    )
                }
                customizationStore.appendMasterAuditEvent(
                    action = "PIN Transaksi 6 Digit Dimatikan",
                    detail = "Proteksi PIN transaksi sensitif dinonaktifkan oleh pengguna",
                    success = true
                )
                emitSound(SoundEvent.RECORD_SAVED)
                _snackbarMessage.value = "PIN Keamanan 6 digit dinonaktifkan"
                onResult(true, "PIN 6 digit dinonaktifkan.")
                return@launch
            }
            val cleanPin = newPin.orEmpty().trim()
            val resolvedPinHash = if (cleanPin.isEmpty() && currentSec.pinHash.isNotBlank()) {
                currentSec.pinHash
            } else {
                if (!MasterSecurityManager.isValidPinFormat(cleanPin)) {
                    emitSound(SoundEvent.WARNING_ERROR)
                    onResult(false, "PIN wajib terdiri dari tepat 6 angka.")
                    return@launch
                }
                withContext(Dispatchers.Default) {
                    MasterSecurityManager.hashSecretPbkdf2(cleanPin)
                }
            }
            customizationStore.updateMasterSecurity { sec ->
                sec.copy(
                    pinEnabled = true,
                    pinHash = resolvedPinHash,
                    requirePinForSensitiveActions = requireForSensitive
                )
            }
            customizationStore.appendMasterAuditEvent(
                action = "PIN Transaksi 6 Digit Diaktifkan",
                detail = "PIN 6 digit (PBKDF2) aktif untuk proteksi transaksi sensitif",
                success = true
            )
            emitSound(SoundEvent.RECORD_SAVED)
            _snackbarMessage.value = "PIN Keamanan 6 digit berhasil diaktifkan untuk transaksi sensitif"
            onResult(true, "PIN 6 digit berhasil diaktifkan.")
        }
    }

    fun setFullScreenAntiScreenshot(enabled: Boolean) {
        viewModelScope.launch {
            customizationStore.updateMasterSecurity { sec ->
                sec.copy(screenSecurityFlagEnabled = enabled)
            }
            customizationStore.appendMasterAuditEvent(
                action = if (enabled) "Anti-Screenshot Seluruh Layar Aktif" else "Anti-Screenshot Seluruh Layar Dimatikan",
                detail = "FLAG_SECURE seluruh aplikasi ${if (enabled) "diaktifkan" else "dinonaktifkan"}",
                success = true
            )
            emitSound(SoundEvent.RECORD_SAVED)
            _snackbarMessage.value = if (enabled) {
                "Anti-screenshot seluruh aplikasi diaktifkan (FLAG_SECURE)"
            } else {
                "Anti-screenshot kembali khusus halaman informasi kredit"
            }
        }
    }
}

private data class SuperUserLicenseBundle(
    val allLicenses: List<SuperUserLicense>,
    val ownLicense: SuperUserLicense?,
    val pendingRequests: List<SuperUserRegistrationRequest>,
    val allRequests: List<SuperUserRegistrationRequest>,
    val ownLatestRequest: SuperUserRegistrationRequest?,
    val isOwnLicenseExpiredNow: Boolean = false
)

private data class SuperUserBillingBundle(
    val billingConfig: SuperUserBillingConfig?,
    val pendingRenewals: List<SuperUserRenewalRequest>,
    val allRenewals: List<SuperUserRenewalRequest>,
    val ownRenewals: List<SuperUserRenewalRequest>
)
