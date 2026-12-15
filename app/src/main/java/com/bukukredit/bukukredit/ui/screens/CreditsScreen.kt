package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import androidx.compose.runtime.snapshotFlow
import com.bukukredit.bukukredit.ui.theme.buildSubSectionTransition
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.ui.theme.tactilePressScale

private data class CreditCardRowModel(
    val credit: CreditContract,
    val urgency: DueUrgency,
    val isPaidOff: Boolean,
    val frequencyLabel: String,
    val progress: Float,
    val remainingFormatted: String,
    val subtitleText: String,
    val finalDueFormatted: String,
    val ownerLabel: String?,
    val assignedCollectorLabel: String?
)

enum class CreditFilter(val label: String, val compactLabel: String) {
    ALL("Semua", "Semua"),
    DUE("Jatuh Tempo", "J.Tempo"),
    DAILY("Harian", "Harian"),
    WEEKLY("Mingguan", "Mingguan"),
    MONTHLY("Bulanan", "Bulanan"),
    PAID_OFF("Lunas", "Lunas")
}

@Composable
fun CreditsScreen(
    data: LedgerWorkspaceData,
    showNewCreditInitial: Boolean,
    initialCreateContractType: ContractType = ContractType.KREDIT,
    initialPayCredit: CreditContract?,
    voicePayRequest: VoicePayLaunchRequest? = null,
    onConsumeVoicePayRequest: () -> Unit = {},
    preselectedCustomerId: String? = null,
    preselectedProductId: String? = null,
    draftPrefill: CreditDraftPrefill? = null,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    onOpenCalculator: () -> Unit = {},
    onClearInitialActions: () -> Unit,
    onCreateCredit: (
        customer: Customer,
        customerKtpNumber: String,
        product: ProductItem,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        startDateMillis: Long,
        dpMethod: PaymentMethod,
        firstDueDateMillis: Long,
        finalDueDateMillis: Long,
        customInstallmentAmount: Long?,
        handoverPhotoBase64: String,
        agreementTemplateId: String,
        agreementText: String,
        customerSignatureBase64: String,
        firstPartySignatureBase64: String,
        witness1Name: String,
        witness1SignatureBase64: String,
        witness2Name: String,
        witness2SignatureBase64: String,
        assignedCollectorId: String,
        contractType: ContractType,
        regionCode: String
    ) -> Unit,
    onUpdateCreditAgreement: (
        creditId: String,
        agreementText: String,
        customerSig: String?,
        firstPartySig: String?,
        witness1Name: String?,
        witness1Sig: String?,
        witness2Name: String?,
        witness2Sig: String?
    ) -> Unit,
    onSaveDefaultAgreementTemplate: (String) -> Unit = {},
    onQuickAddCustomerFull: (
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        regionCode: String,
        onDone: (Customer) -> Unit
    ) -> Unit,
    onQuickAddProduct: (name: String, cashPrice: Long, marginPercent: Double, creditPrice: Long, photoBase64: String, onDone: (ProductItem) -> Unit) -> Unit,
    onPayInstallment: (CreditContract, Long, PaymentMethod, String) -> Unit,
    onCancelInstallment: (CreditContract, CashflowEntry) -> Unit,
    onUpdateCreditDetail: (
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
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onSaveAgreementPdf: (fileName: String, pdfBytes: ByteArray) -> Unit,
    onDeleteCredit: (String) -> Unit,
    onOpenReceipt: (CashflowEntry) -> Unit,
    onMessage: (String) -> Unit
) {
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val modeContractType = if (isHutangMode) ContractType.HUTANG else ContractType.KREDIT

    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedQuery = ""
        } else if (debouncedQuery != searchQuery) {
            delay(300L)
            debouncedQuery = searchQuery
        }
    }
    var selectedFilter by remember { mutableStateOf(CreditFilter.ALL) }
    var showCreateDialog by remember(showNewCreditInitial) { mutableStateOf(showNewCreditInitial) }
    var payDialogCredit by remember(initialPayCredit) { mutableStateOf(initialPayCredit) }
    var voicePayPrefillAmount by remember { mutableStateOf<Long?>(null) }
    var voicePayPrefillMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var voicePayPrefillNotes by remember { mutableStateOf("") }
    var voicePayOpenedDialog by remember { mutableStateOf(false) }
    var highlightedCreditId by remember { mutableStateOf<String?>(null) }
    var detailCredit by remember { mutableStateOf<CreditContract?>(null) }

    val dueCount = remember(data.credits) {
        data.credits.count {
            val u = it.dueUrgency()
            u == DueUrgency.OVERDUE || u == DueUrgency.DUE_TODAY || u == DueUrgency.DUE_SOON
        }
    }
    val paidOffCount = remember(data.credits) {
        data.credits.count { it.statusEnum() == CreditStatus.PAID_OFF }
    }

    val filtered = remember(data.credits, debouncedQuery, selectedFilter) {
        data.credits.filter { credit ->
            val matchesQuery = debouncedQuery.isBlank() ||
                credit.customerName.contains(debouncedQuery, ignoreCase = true) ||
                credit.customerKtpNumber.contains(debouncedQuery, ignoreCase = true) ||
                credit.productName.contains(debouncedQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                CreditFilter.ALL -> true
                CreditFilter.DUE -> {
                    val u = credit.dueUrgency()
                    u == DueUrgency.OVERDUE || u == DueUrgency.DUE_TODAY || u == DueUrgency.DUE_SOON
                }
                CreditFilter.DAILY -> credit.frequencyEnum() == InstallmentFrequency.DAILY && credit.statusEnum() == CreditStatus.ACTIVE
                CreditFilter.WEEKLY -> credit.frequencyEnum() == InstallmentFrequency.WEEKLY && credit.statusEnum() == CreditStatus.ACTIVE
                CreditFilter.MONTHLY -> credit.frequencyEnum() == InstallmentFrequency.MONTHLY && credit.statusEnum() == CreditStatus.ACTIVE
                CreditFilter.PAID_OFF -> credit.statusEnum() == CreditStatus.PAID_OFF
            }
            matchesQuery && matchesFilter
        }
    }

    val filteredRows = remember(filtered, data.ownerNamesByAccountId, data.currentRole) {
        val now = System.currentTimeMillis()
        filtered.map { credit ->
            val urgency = credit.dueUrgency(now)
            val isPaidOff = credit.statusEnum() == CreditStatus.PAID_OFF
            val freqLabel = credit.frequencyEnum().labelId
            val stepUnit = if (credit.isHutang()) "angsuran" else "cicilan"
            val stepLabel = if (credit.isHutang()) "Angsuran" else "Cicilan"
            val subtitleText = if (isPaidOff) {
                "Selesai ${credit.paidInstallments}/${credit.totalInstallments} $stepUnit"
            } else {
                "$stepLabel ${credit.paidInstallments}/${credit.totalInstallments} • JT ${FormatUtils.formatDate(credit.nextDueDateMillis)}"
            }
            val finalDueMillis = credit.effectiveFinalDueDateMillis()
            val ownerLabel = if (data.currentRole == WorkspaceRole.SUPER_USER) {
                data.ownerNamesByAccountId[credit.ownerAccountId]
                    ?: if (credit.ownerAccountId.isBlank()) "Super User" else null
            } else null
            val assignedColLabel = credit.assignedCollectorId.takeIf { it.isNotBlank() }?.let { colId ->
                data.ownerNamesByAccountId[colId]
            }
            CreditCardRowModel(
                credit = credit,
                urgency = urgency,
                isPaidOff = isPaidOff,
                frequencyLabel = freqLabel,
                progress = credit.progressFraction(),
                remainingFormatted = FormatUtils.formatRupiah(credit.remainingBalance),
                subtitleText = subtitleText,
                finalDueFormatted = if (finalDueMillis > 0L) FormatUtils.formatDate(finalDueMillis) else "",
                ownerLabel = ownerLabel,
                assignedCollectorLabel = assignedColLabel
            )
        }
    }

    val canCancelPayment = data.currentRole != WorkspaceRole.COLEKTOR && data.permissions.canCancelPayment
    val listAppearance = LocalAppAppearance.current
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    // Respon instan dari Asisten Suara AI Bayar (Offline): langsung filter pelanggan di tab Kredit & klik Bayar otomatis
    LaunchedEffect(voicePayRequest?.requestId) {
        val req = voicePayRequest ?: return@LaunchedEffect
        selectedFilter = CreditFilter.ALL
        searchQuery = req.searchQuery
        debouncedQuery = req.searchQuery
        highlightedCreditId = req.targetCredit?.id
        runCatching { listState.scrollToItem(0) }
        if (req.targetCredit != null) {
            voicePayPrefillAmount = req.suggestedAmount
            voicePayPrefillMethod = req.suggestedMethod
            voicePayPrefillNotes = req.suggestedNotes
            voicePayOpenedDialog = req.openedByVoiceAi
            payDialogCredit = req.targetCredit
        }
        onConsumeVoicePayRequest()
    }

    LaunchedEffect(highlightedCreditId) {
        if (highlightedCreditId != null) {
            delay(3500L)
            highlightedCreditId = null
        }
    }
    var pageSize by remember { mutableIntStateOf(DEFAULT_DATA_PAGE_SIZE) }
    var visibleLimit by remember(debouncedQuery, selectedFilter, data.appMode, pageSize) {
        mutableIntStateOf(pageSize)
    }
    val visibleRows = remember(filteredRows, visibleLimit, pageSize) {
        if (pageSize == Int.MAX_VALUE || filteredRows.size <= visibleLimit) filteredRows
        else filteredRows.take(visibleLimit)
    }

    // Seamless continuous vertical scroll prefetch: automatically expand visibleLimit as the user
    // scrolls near the bottom so high-speed vertical flings never hit an abrupt stop wall.
    val prefetchItems = com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences.current.autoPrefetchThresholdItems
        .coerceIn(1, 30)
    LaunchedEffect(listState, pageSize, filteredRows.size, prefetchItems) {
        if (pageSize == Int.MAX_VALUE) return@LaunchedEffect
        snapshotFlow {
            val lastIdx = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastIdx to visibleLimit
        }.collect { (lastIdx, currentLimit) ->
            if (filteredRows.size > currentLimit && lastIdx >= (currentLimit - prefetchItems).coerceAtLeast(0)) {
                visibleLimit = (currentLimit + pageSize).coerceAtMost(filteredRows.size)
            }
        }
    }

    val bottomClearance = LocalBottomNavOverlayClearance.current

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (data.permissions.canCreateCredit) {
                com.bukukredit.bukukredit.ui.theme.StyledFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(bottom = bottomClearance)
                        .tactilePressScale()
                        .testTag("add_credit_fab")
                ) {
                    PackButtonIcon(
                        action = ButtonActionIcon.ADD_NEW,
                        contentDescription = if (isHutangMode) "Tambah Hutang Piutang" else "Tambah Kredit Barang",
                        isHutangMode = isHutangMode,
                        iconSize = 22.dp
                    )
                }
            }
        }
    ) { innerPadding ->
        Android17UpwardDrawerLayout(
            activeTabKey = "CREDITS",
            appearance = listAppearance,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            topHeader = {
                Text(
                    text = if (isHutangMode) "Buku Hutang Piutang" else "Buku Kredit",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        ) {
            val density = LocalDensity.current
            var floatingControlsHeightPx by remember { mutableIntStateOf(0) }
            val listTopPadding = if (floatingControlsHeightPx > 0) {
                with(density) { floatingControlsHeightPx.toDp() } + 8.dp
            } else {
                72.dp
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    flingBehavior = rememberSmoothVerticalFlingBehavior(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = listTopPadding,
                        bottom = bottomClearance + 148.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(listAppearance.layoutDensity.itemSpacingDp.dp)
                ) {
                    if (filteredRows.isEmpty()) {
                        item(key = "credits_empty_state", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.AutoMirrored.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (data.credits.isEmpty()) {
                                            if (isHutangMode) "Belum ada catatan hutang piutang" else "Belum ada kontrak kredit"
                                        } else {
                                            if (isHutangMode) "Tidak ada hutang piutang yang cocok" else "Tidak ada kredit yang cocok"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (data.permissions.canCreateCredit) {
                                            if (isHutangMode) {
                                                "Tekan tombol + untuk mencatat hutang piutang dengan angsuran harian, mingguan, atau bulanan."
                                            } else {
                                                "Tekan tombol + untuk mencatat kredit barang dengan cicilan harian, mingguan, atau bulanan."
                                            }
                                        } else {
                                            if (isHutangMode) {
                                                "Mode Kolektor: ketuk kartu hutang untuk melihat jadwal angsuran atau catat pembayaran."
                                            } else {
                                                "Mode Kolektor: ketuk kartu kredit untuk melihat jadwal cicilan atau catat pembayaran."
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = visibleRows,
                            key = { it.credit.id },
                            contentType = { "credit_card" }
                        ) { row ->
                            CreditContractCard(
                                row = row,
                                availableRegions = data.availableRegions,
                                isVoiceHighlighted = highlightedCreditId == row.credit.id,
                                onPayClick = {
                                    voicePayPrefillAmount = null
                                    voicePayPrefillMethod = null
                                    voicePayPrefillNotes = ""
                                    voicePayOpenedDialog = false
                                    payDialogCredit = row.credit
                                },
                                onDetailClick = { detailCredit = row.credit }
                            )
                        }
                        if (pageSize != Int.MAX_VALUE && filteredRows.size > visibleLimit) {
                            item(key = "credits_load_more", contentType = "load_more") {
                                OutlinedButton(
                                    onClick = { visibleLimit += pageSize },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("credits_load_more_button")
                                ) {
                                    Text("Tampilkan lebih banyak (${filteredRows.size - visibleLimit} lagi)")
                                }
                            }
                        }
                    }
                }

                // Floating & pinned slim search bar with integrated filter dropdown (left of number filter) + page size selector
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .graphicsLayer {}
                        .onSizeChanged { if (it.height != floatingControlsHeightPx) floatingControlsHeightPx = it.height }
                        .padding(start = 16.dp, end = 16.dp, top = 22.dp)
                ) {
                    SlimFloatingSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isHutangMode) "Cari debitur, KTP..." else "Cari pelanggan, barang...",
                        pageSize = pageSize,
                        onPageSizeChange = { pageSize = it },
                        searchTestTag = "credits_search_input",
                        pageSizeTestTag = "credits_page_size_selector",
                        extraFilterSlot = {
                            CreditFilterInlineDropdown(
                                selectedFilter = selectedFilter,
                                totalCount = data.credits.size,
                                dueCount = dueCount,
                                dailyCount = data.dailyActiveCount,
                                weeklyCount = data.weeklyActiveCount,
                                monthlyCount = data.monthlyActiveCount,
                                paidOffCount = paidOffCount,
                                onSelectFilter = { selectedFilter = it }
                            )
                        }
                    )
                }
            }
        }
    }

    val assignableCollectors = remember(data.visibleStaffAccounts) {
        data.visibleStaffAccounts.filter { it.roleEnum() == WorkspaceRole.COLEKTOR && it.active }
    }

    if (showCreateDialog) {
        CreateCreditDialog(
            customers = data.customers,
            products = data.products,
            existingCreditKtpSet = data.existingCreditKtpSet,
            existingHutangKtpSet = data.existingHutangKtpSet,
            existingCredits = data.credits,
            appMode = data.appMode,
            initialContractType = modeContractType,
            assignableCollectors = assignableCollectors,
            permittedRegions = data.permittedRegionsForActor,
            allRegions = data.availableRegions,
            defaultRegionCode = data.defaultRegionCodeForNewEntry,
            allowUnassignedRegion = data.canChooseUnassignedRegion,
            isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER,
            storeProfile = data.profile,
            preselectedCustomerId = preselectedCustomerId,
            preselectedProductId = preselectedProductId,
            draftPrefill = draftPrefill,
            calculatorRates = calculatorRates,
            canSaveDefaultTemplate = data.permissions.canManageStoreSettings,
            onSaveDefaultAgreementTemplate = onSaveDefaultAgreementTemplate,
            onQuickAddCustomerFull = onQuickAddCustomerFull,
            onQuickAddProduct = onQuickAddProduct,
            onDismiss = {
                showCreateDialog = false
                onClearInitialActions()
            },
            onSave = { cust, ktpNum, prod, total, dp, freq, tenor, start, method, firstDue, finalDue,
                       customInstallment, handoverPhoto, templateId, agreementText, custSig,
                       firstPartySig, w1Name, w1Sig, w2Name, w2Sig, assignedColId, contractType, regionCode ->
                showCreateDialog = false
                onClearInitialActions()
                onCreateCredit(
                    cust,
                    ktpNum,
                    prod,
                    total,
                    dp,
                    freq,
                    tenor,
                    start,
                    method,
                    firstDue,
                    finalDue,
                    customInstallment,
                    handoverPhoto,
                    templateId,
                    agreementText,
                    custSig,
                    firstPartySig,
                    w1Name,
                    w1Sig,
                    w2Name,
                    w2Sig,
                    assignedColId,
                    contractType,
                    regionCode
                )
            }
        )
    }

    payDialogCredit?.let { target ->
        PayInstallmentDialog(
            credit = target,
            initialAmount = voicePayPrefillAmount,
            initialMethod = voicePayPrefillMethod,
            initialNotes = voicePayPrefillNotes,
            openedByVoiceAi = voicePayOpenedDialog,
            onDismiss = {
                payDialogCredit = null
                voicePayPrefillAmount = null
                voicePayPrefillMethod = null
                voicePayPrefillNotes = ""
                voicePayOpenedDialog = false
                onClearInitialActions()
            },
            onConfirm = { amount, method, notes ->
                payDialogCredit = null
                voicePayPrefillAmount = null
                voicePayPrefillMethod = null
                voicePayPrefillNotes = ""
                voicePayOpenedDialog = false
                onClearInitialActions()
                onPayInstallment(target, amount, method, notes)
            }
        )
    }

    detailCredit?.let { target ->
        val latest = data.credits.find { it.id == target.id } ?: target
        val creditPayments = data.payments.filter { it.creditId == latest.id }
        val linkedCustomer = data.customers.find { it.id == latest.customerId }
            ?: data.allWorkspaceCustomersForSuperUser.find { it.id == latest.customerId }
        CreditDetailDialog(
            credit = latest,
            linkedCustomer = linkedCustomer,
            payments = creditPayments,
            storeProfile = data.profile,
            canDelete = data.permissions.canDeleteRecords,
            canEditCreditDetail = data.currentRole == WorkspaceRole.SUPER_USER,
            canEditAgreement = data.permissions.canEditAgreement,
            canCancelInstallment = canCancelPayment,
            availableRegions = data.availableRegions,
            availableCollectors = assignableCollectors,
            onDismiss = { detailCredit = null },
            onPayClick = {
                detailCredit = null
                payDialogCredit = latest
            },
            onOpenReceipt = { receipt ->
                detailCredit = null
                onOpenReceipt(receipt)
            },
            onCancelInstallment = { payment ->
                onCancelInstallment(latest, payment)
            },
            onEditCreditDetail = { prodName, phone, ktp, total, dp, freq, tenor, instAmt, nextDue, finalDue, regCode, colId, onDone ->
                onUpdateCreditDetail(
                    latest,
                    prodName,
                    phone,
                    ktp,
                    total,
                    dp,
                    freq,
                    tenor,
                    instAmt,
                    nextDue,
                    finalDue,
                    regCode,
                    colId,
                    onDone
                )
            },
            onUpdateAgreement = { updatedText, custSig, fpSig, w1Name, w1Sig, w2Name, w2Sig ->
                onUpdateCreditAgreement(latest.id, updatedText, custSig, fpSig, w1Name, w1Sig, w2Name, w2Sig)
            },
            onSavePdfToBackup = onSaveAgreementPdf,
            onMessage = onMessage,
            onDelete = {
                detailCredit = null
                onDeleteCredit(latest.id)
            }
        )
    }
}

@Composable
private fun CreditContractCard(
    row: CreditCardRowModel,
    availableRegions: List<RegionItem>,
    isVoiceHighlighted: Boolean = false,
    onPayClick: () -> Unit,
    onDetailClick: () -> Unit
) {
    val credit = row.credit
    val appearance = LocalAppAppearance.current
    val isPaidOff = row.isPaidOff
    val (statusBg, statusFg, statusText) = when (row.urgency) {
        DueUrgency.PAID_OFF -> Triple(LedgerTokens.InflowBg, LedgerTokens.InflowGreen, "Lunas")
        DueUrgency.OVERDUE -> Triple(LedgerTokens.OutflowBg, LedgerTokens.OutflowRed, "Terlambat")
        DueUrgency.DUE_TODAY -> Triple(LedgerTokens.DueSoonBg, LedgerTokens.DueSoonAmber, "Jatuh Tempo")
        DueUrgency.DUE_SOON -> Triple(LedgerTokens.DueSoonBg, LedgerTokens.DueSoonAmber, "Segera")
        DueUrgency.UPCOMING -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, row.frequencyLabel)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        border = if (isVoiceHighlighted) {
            BorderStroke(2.dp, LedgerTokens.InflowGreen)
        } else {
            cardBorderForAppearance(appearance)
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDetailClick)
    ) {
        Column(modifier = Modifier.padding(appearance.layoutDensity.cardPaddingDp.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = credit.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (credit.isHutang()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "HUTANG",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = credit.productName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val hasRegionBadge = RegionCatalog.isAssigned(credit.regionCode)
                    if (hasRegionBadge || !row.ownerLabel.isNullOrBlank() || !row.assignedCollectorLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasRegionBadge) {
                                RegionBadgeChip(
                                    regionCode = credit.regionCode,
                                    regions = availableRegions,
                                    compact = true
                                )
                            }
                            if (!row.ownerLabel.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Milik: ${row.ownerLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (!row.assignedCollectorLabel.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Kolektor: ${row.assignedCollectorLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(color = statusBg, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "$statusText • ${row.frequencyLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { row.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
                color = if (isPaidOff) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sisa: ${row.remainingFormatted}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = row.subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isPaidOff && row.finalDueFormatted.isNotBlank()) {
                        Text(
                            text = "Harus Lunas: ${row.finalDueFormatted}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))

                if (!isPaidOff) {
                    Button(
                        onClick = onPayClick,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.height(appearance.buttonSize.heightDp.dp)
                    ) {
                        PackButtonIcon(
                            action = ButtonActionIcon.PAY_INSTALLMENT,
                            isHutangMode = credit.isHutang(),
                            iconSize = 16.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bayar")
                    }
                } else {
                    OutlinedButton(
                        onClick = onDetailClick,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.height(appearance.buttonSize.heightDp.dp)
                    ) {
                        PackButtonIcon(
                            action = ButtonActionIcon.HISTORY,
                            isHutangMode = credit.isHutang(),
                            iconSize = 16.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Riwayat")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditFilterInlineDropdown(
    selectedFilter: CreditFilter,
    totalCount: Int,
    dueCount: Int,
    dailyCount: Int,
    weeklyCount: Int,
    monthlyCount: Int,
    paidOffCount: Int,
    onSelectFilter: (CreditFilter) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isActiveFilter = selectedFilter != CreditFilter.ALL
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "creditFilterChevron"
    )

    val pillBg = if (isActiveFilter) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.68f)
    }
    val pillContent = if (isActiveFilter) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Box {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = pillBg,
            border = if (expanded && !isActiveFilter) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
            } else null,
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .testTag("credits_filter_dropdown_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = "Filter kredit",
                    tint = pillContent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = selectedFilter.compactLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = pillContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Pilih filter",
                    tint = pillContent,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.widthIn(min = 200.dp, max = 250.dp)
        ) {
            Text(
                text = "Filter Kategori",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            CreditFilter.entries.forEach { filter ->
                val count = when (filter) {
                    CreditFilter.ALL -> totalCount
                    CreditFilter.DUE -> dueCount
                    CreditFilter.DAILY -> dailyCount
                    CreditFilter.WEEKLY -> weeklyCount
                    CreditFilter.MONTHLY -> monthlyCount
                    CreditFilter.PAID_OFF -> paidOffCount
                }
                val isSelected = selectedFilter == filter
                val isDueAlert = filter == CreditFilter.DUE && count > 0
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelectFilter(filter)
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .testTag("credit_filter_${filter.name.lowercase()}"),
                    text = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = when {
                                    isDueAlert -> LedgerTokens.OutflowBg
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isDueAlert -> LedgerTokens.OutflowRed
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Terpilih",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

