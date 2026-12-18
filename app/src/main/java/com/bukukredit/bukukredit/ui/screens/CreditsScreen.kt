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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Sync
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
import com.bukukredit.bukukredit.data.model.MidtransChannel
import com.bukukredit.bukukredit.data.model.MidtransTransaction
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.util.CustomerPaymentCodeUtils
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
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
    PAID_OFF("Lunas", "Lunas"),
    MIDTRANS_ALL("Midtrans • Semua", "Midtrans"),
    MIDTRANS_PENDING("Midtrans • Menunggu", "MT Tunggu"),
    MIDTRANS_SUCCESS("Midtrans • Sukses", "MT Sukses"),
    MIDTRANS_CANCELLED("Midtrans • Batal", "MT Batal");

    fun isMidtransFilter(): Boolean =
        this == MIDTRANS_ALL || this == MIDTRANS_PENDING || this == MIDTRANS_SUCCESS || this == MIDTRANS_CANCELLED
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
    isMidtransMutating: Boolean = false,
    onCreateMidtransCharge: (
        credit: CreditContract,
        amount: Long,
        method: PaymentMethod,
        channel: MidtransChannel,
        notes: String,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onRefreshMidtransStatus: (
        tx: MidtransTransaction,
        credit: CreditContract,
        silentIfPending: Boolean,
        onFeedback: (String?) -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onCancelMidtransCharge: (tx: MidtransTransaction) -> Unit = {},
    onSyncPendingMidtrans: () -> Unit = {},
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

    LaunchedEffect(data.canUseMidtrans) {
        if (!data.canUseMidtrans && selectedFilter.isMidtransFilter()) {
            selectedFilter = CreditFilter.ALL
        }
    }

    val dueCount = remember(data.credits) {
        data.credits.count {
            val u = it.dueUrgency()
            u == DueUrgency.OVERDUE || u == DueUrgency.DUE_TODAY || u == DueUrgency.DUE_SOON
        }
    }
    val paidOffCount = remember(data.credits) {
        data.credits.count { it.statusEnum() == CreditStatus.PAID_OFF }
    }

    val realMidtransTransactions = remember(data.canUseMidtrans, data.midtransTransactions) {
        if (!data.canUseMidtrans) emptyList()
        else data.midtransTransactions
            .filter { !it.isLegacySimulatedTestTx() }
            .sortedByDescending { maxOf(it.updatedAtMillis, it.createdAtMillis) }
    }
    val midtransCounts = remember(realMidtransTransactions) {
        val now = System.currentTimeMillis()
        var pending = 0
        var success = 0
        var cancelled = 0
        realMidtransTransactions.forEach { tx ->
            when (tx.resolveDisplayBucket(now)) {
                MidtransStatusBucket.PENDING -> pending++
                MidtransStatusBucket.SUCCESS -> success++
                MidtransStatusBucket.CANCELLED -> cancelled++
            }
        }
        Triple(pending, success, cancelled)
    }
    val filteredMidtransTransactions = remember(
        realMidtransTransactions,
        selectedFilter,
        debouncedQuery,
        data.ownerNamesByAccountId
    ) {
        if (!selectedFilter.isMidtransFilter()) emptyList()
        else {
            val now = System.currentTimeMillis()
            realMidtransTransactions.filter { tx ->
                val bucket = tx.resolveDisplayBucket(now)
                val statusOk = when (selectedFilter) {
                    CreditFilter.MIDTRANS_ALL -> true
                    CreditFilter.MIDTRANS_PENDING -> bucket == MidtransStatusBucket.PENDING
                    CreditFilter.MIDTRANS_SUCCESS -> bucket == MidtransStatusBucket.SUCCESS
                    CreditFilter.MIDTRANS_CANCELLED -> bucket == MidtransStatusBucket.CANCELLED
                    else -> true
                }
                val actorName = tx.createdByName.ifBlank {
                    data.ownerNamesByAccountId[tx.createdByAccountId]
                        ?: data.ownerNamesByAccountId[tx.ownerAccountId]
                        ?: "Super User"
                }
                val queryOk = debouncedQuery.isBlank() ||
                    tx.customerName.contains(debouncedQuery, ignoreCase = true) ||
                    tx.customerPaymentCode.contains(debouncedQuery, ignoreCase = true) ||
                    tx.productName.contains(debouncedQuery, ignoreCase = true) ||
                    actorName.contains(debouncedQuery, ignoreCase = true) ||
                    tx.orderId.contains(debouncedQuery, ignoreCase = true) ||
                    tx.vaNumber.contains(debouncedQuery, ignoreCase = true) ||
                    tx.billKey.contains(debouncedQuery, ignoreCase = true) ||
                    tx.channelEnum().label.contains(debouncedQuery, ignoreCase = true)
                statusOk && queryOk
            }
        }
    }
    val creditsById = remember(data.credits) { data.credits.associateBy { it.id } }
    val paymentsById = remember(data.payments) { data.payments.associateBy { it.id } }

    val filtered = remember(data.credits, debouncedQuery, selectedFilter) {
        if (selectedFilter.isMidtransFilter()) emptyList()
        else data.credits.filter { credit ->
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
                CreditFilter.MIDTRANS_ALL,
                CreditFilter.MIDTRANS_PENDING,
                CreditFilter.MIDTRANS_SUCCESS,
                CreditFilter.MIDTRANS_CANCELLED -> false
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
                "$stepLabel ${credit.paidInstallments}/${credit.totalInstallments}"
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
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    // Respon instan dari Asisten Suara AI Bayar (Offline): langsung filter pelanggan di tab Kredit & klik Bayar otomatis
    LaunchedEffect(voicePayRequest?.requestId) {
        val req = voicePayRequest ?: return@LaunchedEffect
        selectedFilter = CreditFilter.ALL
        searchQuery = req.searchQuery
        debouncedQuery = req.searchQuery
        highlightedCreditId = req.targetCredit?.id
        runCatching { scrollState.scrollTo(0) }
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(
                            state = scrollState,
                            flingBehavior = rememberSmoothVerticalFlingBehavior()
                        )
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = listTopPadding,
                            bottom = bottomClearance + 148.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(listAppearance.layoutDensity.itemSpacingDp.dp)
                ) {
                    val activePendingMidtransCount = remember(data.canUseMidtrans, data.midtransTransactions, data.credits) {
                        if (!data.canUseMidtrans) 0
                        else {
                            val now = System.currentTimeMillis()
                            val activeIds = data.credits
                                .filter { it.statusEnum() != CreditStatus.PAID_OFF }
                                .map { it.id }
                                .toSet()
                            data.midtransTransactions.count { tx ->
                                tx.creditId in activeIds && tx.isValidRealPending(now)
                            }
                        }
                    }
                    if (activePendingMidtransCount > 0 && !selectedFilter.isMidtransFilter()) {
                        Surface(
                            color = LedgerTokens.DueSoonBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedFilter = CreditFilter.MIDTRANS_PENDING }
                                .testTag("pending_midtrans_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = LedgerTokens.DueSoonAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$activePendingMidtransCount Tagihan Midtrans Menunggu Bayar",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = LedgerTokens.DueSoonAmber
                                    )
                                    Text(
                                        text = "Ketuk untuk melihat daftar transaksi Midtrans atau sinkronkan status.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    enabled = !isMidtransMutating,
                                    onClick = onSyncPendingMidtrans,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("sync_pending_midtrans_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isMidtransMutating) "Cek..." else "Cek Status")
                                }
                            }
                        }
                    }

                    if (data.canUseMidtrans && selectedFilter.isMidtransFilter()) {
                        val visibleMidtrans = remember(filteredMidtransTransactions, visibleLimit, pageSize) {
                            if (pageSize == Int.MAX_VALUE || filteredMidtransTransactions.size <= visibleLimit) {
                                filteredMidtransTransactions
                            } else {
                                filteredMidtransTransactions.take(visibleLimit)
                            }
                        }
                        val isOnlineNow = !data.syncStatus.isManualOfflineMode && data.syncStatus.isNetworkOnline
                        MidtransTransactionsLedgerSection(
                            selectedFilter = selectedFilter,
                            allRealTransactions = realMidtransTransactions,
                            filteredTransactions = filteredMidtransTransactions,
                            visibleTransactions = visibleMidtrans,
                            totalMatchingCount = filteredMidtransTransactions.size,
                            hasMore = pageSize != Int.MAX_VALUE && filteredMidtransTransactions.size > visibleLimit,
                            remainingCount = (filteredMidtransTransactions.size - visibleLimit).coerceAtLeast(0),
                            creditsById = creditsById,
                            paymentsById = paymentsById,
                            ownerNamesByAccountId = data.ownerNamesByAccountId,
                            currentRole = data.currentRole,
                            availableRegions = data.availableRegions,
                            isOnline = isOnlineNow,
                            isMidtransMutating = isMidtransMutating,
                            onSelectFilter = { selectedFilter = it },
                            onSyncAllPending = onSyncPendingMidtrans,
                            onCheckSingleStatus = { tx, credit ->
                                onRefreshMidtransStatus(tx, credit, false) { msg ->
                                    if (!msg.isNullOrBlank()) onMessage(msg)
                                }
                            },
                            onCancelTransaction = onCancelMidtransCharge,
                            onOpenPayDialog = { credit ->
                                val pendingForCredit = realMidtransTransactions.firstOrNull {
                                    it.creditId == credit.id && it.isValidRealPending()
                                }
                                voicePayPrefillAmount = pendingForCredit?.grossAmount
                                voicePayPrefillMethod = when {
                                    pendingForCredit?.channelEnum() == MidtransChannel.QRIS -> PaymentMethod.QRIS
                                    pendingForCredit != null -> PaymentMethod.VA
                                    else -> PaymentMethod.VA
                                }
                                voicePayPrefillNotes = ""
                                voicePayOpenedDialog = false
                                payDialogCredit = credit
                            },
                            onOpenCreditDetail = { credit -> detailCredit = credit },
                            onOpenReceipt = onOpenReceipt,
                            onLoadMore = { visibleLimit += pageSize },
                            onSearchParticipant = { name ->
                                searchQuery = name
                                debouncedQuery = name
                            }
                        )
                    } else if (filteredRows.isEmpty()) {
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
                    } else {
                        visibleRows.forEach { row ->
                            key(row.credit.id) {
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
                        }
                        if (pageSize != Int.MAX_VALUE && filteredRows.size > visibleLimit) {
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
                        placeholder = when {
                            selectedFilter.isMidtransFilter() -> "Cari pelanggan, petugas, VA..."
                            isHutangMode -> "Cari debitur, KTP..."
                            else -> "Cari pelanggan, barang..."
                        },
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
                                canUseMidtrans = data.canUseMidtrans,
                                midtransAllCount = realMidtransTransactions.size,
                                midtransPendingCount = midtransCounts.first,
                                midtransSuccessCount = midtransCounts.second,
                                midtransCancelledCount = midtransCounts.third,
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
            canUseMidtrans = data.canUseMidtrans,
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
        val latest = data.credits.find { it.id == target.id } ?: target
        val linkedCustomer = data.customers.find { it.id == latest.customerId }
            ?: data.allWorkspaceCustomersForSuperUser.find { it.id == latest.customerId }
        val isolatedPayCode = remember(data.activeWorkspaceId, latest.customerId, latest.appMode, linkedCustomer?.paymentCode) {
            CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
                workspaceId = data.activeWorkspaceId.ifBlank { latest.userId },
                customerId = latest.customerId,
                appMode = latest.appModeEnum(),
                existingCode = linkedCustomer?.paymentCode.orEmpty()
            )
        }
        val fixedVaNumber = remember(data.activeWorkspaceId, latest.customerId, latest.appMode, linkedCustomer?.fixedVaNumber) {
            CustomerPaymentCodeUtils.resolveCustomerFixedVaNumber(
                workspaceId = data.activeWorkspaceId.ifBlank { latest.userId },
                customerId = latest.customerId,
                appMode = latest.appModeEnum(),
                existingFixedVa = linkedCustomer?.fixedVaNumber.orEmpty()
            )
        }
        val fixedQrPayload = remember(
            data.activeWorkspaceId,
            latest.customerId,
            latest.appMode,
            isolatedPayCode,
            fixedVaNumber,
            latest.customerName,
            linkedCustomer?.fixedQrPayload
        ) {
            CustomerPaymentCodeUtils.resolveCustomerFixedQrPayload(
                workspaceId = data.activeWorkspaceId.ifBlank { latest.userId },
                customerId = latest.customerId,
                appMode = latest.appModeEnum(),
                existingPaymentCode = isolatedPayCode,
                existingFixedVa = fixedVaNumber,
                customerName = latest.customerName,
                existingFixedQr = linkedCustomer?.fixedQrPayload.orEmpty()
            )
        }
        val isOnlineNow = !data.syncStatus.isManualOfflineMode && data.syncStatus.isNetworkOnline
        PayInstallmentDialog(
            credit = latest,
            workspaceId = data.activeWorkspaceId,
            canUseMidtrans = data.canUseMidtrans,
            customerPaymentCode = isolatedPayCode,
            customerFixedVaNumber = fixedVaNumber,
            customerFixedVaChannel = linkedCustomer?.fixedVaChannel.orEmpty(),
            customerFixedQrPayload = fixedQrPayload,
            midtransTransactions = data.midtransTransactions,
            isOnline = isOnlineNow,
            isMidtransMutating = isMidtransMutating,
            initialAmount = voicePayPrefillAmount,
            initialMethod = voicePayPrefillMethod?.let { m ->
                if (!data.canUseMidtrans && m == PaymentMethod.VA) PaymentMethod.TRANSFER else m
            },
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
            onOpenDetail = {
                payDialogCredit = null
                voicePayPrefillAmount = null
                voicePayPrefillMethod = null
                voicePayPrefillNotes = ""
                voicePayOpenedDialog = false
                onClearInitialActions()
                detailCredit = latest
            },
            onConfirm = { amount, method, notes ->
                payDialogCredit = null
                voicePayPrefillAmount = null
                voicePayPrefillMethod = null
                voicePayPrefillNotes = ""
                voicePayOpenedDialog = false
                onClearInitialActions()
                onPayInstallment(latest, amount, method, notes)
            },
            onCreateMidtransCharge = { amount, method, channel, notes, onError ->
                onCreateMidtransCharge(latest, amount, method, channel, notes, onError)
            },
            onRefreshMidtransStatus = { tx, silent, onFeedback ->
                onRefreshMidtransStatus(tx, latest, silent, onFeedback)
            },
            onCancelMidtransCharge = { tx ->
                onCancelMidtransCharge(tx)
            },
            onMessage = onMessage
        )
    }

    detailCredit?.let { target ->
        val latest = data.credits.find { it.id == target.id } ?: target
        val creditPayments = data.payments.filter { it.creditId == latest.id }
        val linkedCustomer = data.customers.find { it.id == latest.customerId }
            ?: data.allWorkspaceCustomersForSuperUser.find { it.id == latest.customerId }
        CreditDetailDialog(
            credit = latest,
            workspaceId = data.activeWorkspaceId,
            canUseMidtrans = data.canUseMidtrans,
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

    val statusPillLabel = if (statusText.equals(row.frequencyLabel, ignoreCase = true) || isPaidOff) {
        statusText
    } else {
        "$statusText • ${row.frequencyLabel}"
    }
    val hasRegionBadge = RegionCatalog.isAssigned(credit.regionCode)

    Card(
        onClick = { if (isPaidOff) onDetailClick() else onPayClick() },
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
            .testTag("credit_card_${credit.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = appearance.layoutDensity.cardPaddingDp.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Clickable Customer Name (left) + Status/Frequency pill (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDetailClick)
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("credit_customer_name_${credit.id}")
                ) {
                    Text(
                        text = credit.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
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
                Spacer(modifier = Modifier.width(8.dp))
                Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = statusPillLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Row 2: Product Name + Region + Owner/Collector inline horizontally
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = credit.productName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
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

            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            // Row 3: Horizontal 2-column financial summary (Left: Sisa | Right: Cicilan & Harus Lunas)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (credit.isHutang()) "Sisa Hutang" else "Sisa Tagihan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = row.remainingFormatted,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = row.subtitleText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPaidOff) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isPaidOff && row.finalDueFormatted.isNotBlank()) {
                        Text(
                            text = "Lunas: ${row.finalDueFormatted}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (isPaidOff) {
                        Text(
                            text = row.frequencyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
    canUseMidtrans: Boolean,
    midtransAllCount: Int,
    midtransPendingCount: Int,
    midtransSuccessCount: Int,
    midtransCancelledCount: Int,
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

    val regularFilters = remember {
        listOf(
            CreditFilter.ALL,
            CreditFilter.DUE,
            CreditFilter.DAILY,
            CreditFilter.WEEKLY,
            CreditFilter.MONTHLY,
            CreditFilter.PAID_OFF
        )
    }
    val midtransFilters = remember {
        listOf(
            CreditFilter.MIDTRANS_ALL,
            CreditFilter.MIDTRANS_PENDING,
            CreditFilter.MIDTRANS_SUCCESS,
            CreditFilter.MIDTRANS_CANCELLED
        )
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
            modifier = Modifier.widthIn(min = 220.dp, max = 270.dp)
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
            regularFilters.forEach { filter ->
                val count = when (filter) {
                    CreditFilter.ALL -> totalCount
                    CreditFilter.DUE -> dueCount
                    CreditFilter.DAILY -> dailyCount
                    CreditFilter.WEEKLY -> weeklyCount
                    CreditFilter.MONTHLY -> monthlyCount
                    CreditFilter.PAID_OFF -> paidOffCount
                    else -> 0
                }
                val isSelected = selectedFilter == filter
                val isDueAlert = filter == CreditFilter.DUE && count > 0
                CreditFilterDropdownRow(
                    filter = filter,
                    count = count,
                    isSelected = isSelected,
                    badgeBg = when {
                        isDueAlert -> LedgerTokens.OutflowBg
                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    badgeFg = when {
                        isDueAlert -> LedgerTokens.OutflowRed
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = {
                        expanded = false
                        onSelectFilter(filter)
                    }
                )
            }

            if (canUseMidtrans) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                Text(
                    text = "Transaksi Midtrans",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                midtransFilters.forEach { filter ->
                    val count = when (filter) {
                        CreditFilter.MIDTRANS_ALL -> midtransAllCount
                        CreditFilter.MIDTRANS_PENDING -> midtransPendingCount
                        CreditFilter.MIDTRANS_SUCCESS -> midtransSuccessCount
                        CreditFilter.MIDTRANS_CANCELLED -> midtransCancelledCount
                        else -> 0
                    }
                    val isSelected = selectedFilter == filter
                    val (badgeBg, badgeFg) = when (filter) {
                        CreditFilter.MIDTRANS_PENDING ->
                            if (count > 0) LedgerTokens.DueSoonBg to LedgerTokens.DueSoonAmber
                            else MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
                        CreditFilter.MIDTRANS_SUCCESS ->
                            if (count > 0) LedgerTokens.InflowBg to LedgerTokens.InflowGreen
                            else MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
                        CreditFilter.MIDTRANS_CANCELLED ->
                            if (count > 0) LedgerTokens.OutflowBg to LedgerTokens.OutflowRed
                            else MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
                        else ->
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) to MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    CreditFilterDropdownRow(
                        filter = filter,
                        count = count,
                        isSelected = isSelected,
                        badgeBg = badgeBg,
                        badgeFg = badgeFg,
                        onClick = {
                            expanded = false
                            onSelectFilter(filter)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditFilterDropdownRow(
    filter: CreditFilter,
    count: Int,
    isSelected: Boolean,
    badgeBg: Color,
    badgeFg: Color,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        onClick = onClick,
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
                    color = badgeBg,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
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

