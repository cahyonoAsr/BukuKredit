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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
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
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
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
import com.bukukredit.bukukredit.ui.theme.crystalGlassBackdrop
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
    ALL("Belum Lunas", "Belum Lunas"),
    DUE("Jatuh Tempo", "J.Tempo"),
    DAILY("Harian", "Harian"),
    WEEKLY("Mingguan", "Mingguan"),
    MONTHLY("Bulanan", "Bulanan"),
    PAID_OFF("Lunas", "Lunas")
}

/**
 * Case-insensitive natural alphabetical comparator (A -> Z) where numeric suffixes sort
 * numerically (e.g. "tes 2" comes before "tes 10").
 */
internal fun naturalAlphaCompare(rawA: String, rawB: String): Int {
    val a = rawA.trim().lowercase()
    val b = rawB.trim().lowercase()
    var ia = 0
    var ib = 0
    while (ia < a.length && ib < b.length) {
        val ca = a[ia]
        val cb = b[ib]
        if (ca.isDigit() && cb.isDigit()) {
            var ea = ia
            while (ea < a.length && a[ea].isDigit()) ea++
            var eb = ib
            while (eb < b.length && b[eb].isDigit()) eb++
            val na = a.substring(ia, ea).trimStart('0').ifEmpty { "0" }
            val nb = b.substring(ib, eb).trimStart('0').ifEmpty { "0" }
            if (na.length != nb.length) return na.length.compareTo(nb.length)
            val numCmp = na.compareTo(nb)
            if (numCmp != 0) return numCmp
            ia = ea
            ib = eb
        } else {
            val chCmp = ca.compareTo(cb)
            if (chCmp != 0) return chCmp
            ia++
            ib++
        }
    }
    return (a.length - ia).compareTo(b.length - ib)
}

internal fun sortCreditsAlphabetically(credits: List<CreditContract>): List<CreditContract> {
    if (credits.size <= 1) return credits
    return credits.sortedWith { a, b ->
        val byName = naturalAlphaCompare(a.customerName, b.customerName)
        if (byName != 0) return@sortedWith byName
        val byProduct = naturalAlphaCompare(a.productName, b.productName)
        if (byProduct != 0) return@sortedWith byProduct
        val byDue = a.nextDueDateMillis.compareTo(b.nextDueDateMillis)
        if (byDue != 0) return@sortedWith byDue
        a.id.compareTo(b.id)
    }
}

internal fun isCreditPaidOff(credit: CreditContract): Boolean =
    credit.statusEnum() == CreditStatus.PAID_OFF || credit.remainingBalance <= 0L

internal fun filterCreditsByCategory(
    credits: List<CreditContract>,
    selectedFilter: CreditFilter,
    query: String = "",
    nowMillis: Long = System.currentTimeMillis()
): List<CreditContract> {
    val trimmedQuery = query.trim()
    val matched = credits.filter { credit ->
        val matchesQuery = trimmedQuery.isBlank() ||
            credit.customerName.contains(trimmedQuery, ignoreCase = true) ||
            credit.customerKtpNumber.contains(trimmedQuery, ignoreCase = true) ||
            credit.productName.contains(trimmedQuery, ignoreCase = true)
        val paidOff = isCreditPaidOff(credit)
        val matchesFilter = when (selectedFilter) {
            CreditFilter.ALL -> !paidOff
            CreditFilter.DUE -> {
                if (paidOff) false
                else {
                    val u = credit.dueUrgency(nowMillis)
                    u == DueUrgency.OVERDUE || u == DueUrgency.DUE_TODAY || u == DueUrgency.DUE_SOON
                }
            }
            CreditFilter.DAILY -> !paidOff && credit.frequencyEnum() == InstallmentFrequency.DAILY
            CreditFilter.WEEKLY -> !paidOff && credit.frequencyEnum() == InstallmentFrequency.WEEKLY
            CreditFilter.MONTHLY -> !paidOff && credit.frequencyEnum() == InstallmentFrequency.MONTHLY
            CreditFilter.PAID_OFF -> paidOff
        }
        matchesQuery && matchesFilter
    }
    return sortCreditsAlphabetically(matched)
}

private const val CREDITS_UI_STATE_BUCKET = "credits_ui_state_v1"

@Composable
fun CreditsScreen(
    data: LedgerWorkspaceData,
    showNewCreditInitial: Boolean,
    initialCreateContractType: ContractType = ContractType.KREDIT,
    initialPayCredit: CreditContract?,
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
    onSyncNow: () -> Unit = {},
    initialFilterOverdue: Boolean = false,
    onConsumeInitialFilterOverdue: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val modeContractType = if (isHutangMode) ContractType.HUTANG else ContractType.KREDIT

    val context = LocalContext.current
    val prefsBucket = remember(context) { MmkvEngine.bucket(context, CREDITS_UI_STATE_BUCKET) }
    val modeKey = data.appMode.name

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

    var selectedFilter by remember(modeKey) {
        val savedFilterName = prefsBucket.getString("filter_$modeKey", CreditFilter.ALL.name)
        mutableStateOf(
            if (initialFilterOverdue) CreditFilter.DUE
            else CreditFilter.entries.firstOrNull { it.name == savedFilterName } ?: CreditFilter.ALL
        )
    }
    LaunchedEffect(initialFilterOverdue) {
        if (initialFilterOverdue) {
            selectedFilter = CreditFilter.DUE
            onConsumeInitialFilterOverdue()
        }
    }
    var showCreateDialog by remember(showNewCreditInitial) { mutableStateOf(showNewCreditInitial) }
    var payDialogCredit by remember(initialPayCredit) { mutableStateOf(initialPayCredit) }
    var detailCredit by remember { mutableStateOf<CreditContract?>(null) }

    val unpaidCount = remember(data.credits) {
        data.credits.count { !isCreditPaidOff(it) }
    }
    val dueCount = remember(data.credits) {
        val now = System.currentTimeMillis()
        data.credits.count {
            if (isCreditPaidOff(it)) false
            else {
                val u = it.dueUrgency(now)
                u == DueUrgency.OVERDUE || u == DueUrgency.DUE_TODAY || u == DueUrgency.DUE_SOON
            }
        }
    }
    val dailyUnpaidCount = remember(data.credits) {
        data.credits.count { !isCreditPaidOff(it) && it.frequencyEnum() == InstallmentFrequency.DAILY }
    }
    val weeklyUnpaidCount = remember(data.credits) {
        data.credits.count { !isCreditPaidOff(it) && it.frequencyEnum() == InstallmentFrequency.WEEKLY }
    }
    val monthlyUnpaidCount = remember(data.credits) {
        data.credits.count { !isCreditPaidOff(it) && it.frequencyEnum() == InstallmentFrequency.MONTHLY }
    }
    val paidOffCount = remember(data.credits) {
        data.credits.count { isCreditPaidOff(it) }
    }

    val filtered = remember(data.credits, debouncedQuery, selectedFilter) {
        filterCreditsByCategory(
            credits = data.credits,
            selectedFilter = selectedFilter,
            query = debouncedQuery
        )
    }

    val filteredRows = remember(filtered, data.ownerNamesByAccountId, data.currentRole) {
        val now = System.currentTimeMillis()
        filtered.map { credit ->
            val urgency = credit.dueUrgency(now)
            val isPaidOff = isCreditPaidOff(credit)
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
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    var pageSize by remember(modeKey) {
        mutableIntStateOf(
            prefsBucket.getInt("page_size_$modeKey", DEFAULT_DATA_PAGE_SIZE).takeIf { it > 0 }
                ?: DEFAULT_DATA_PAGE_SIZE
        )
    }
    var visibleLimit by remember(modeKey) {
        val savedLimit = prefsBucket.getInt("visible_limit_$modeKey", pageSize)
        mutableIntStateOf(savedLimit.coerceAtLeast(pageSize))
    }
    var pendingRestoreScrollY by remember(modeKey) {
        mutableIntStateOf(prefsBucket.getInt("scroll_y_$modeKey", 0).coerceAtLeast(0))
    }
    var hasRestoredScroll by remember(modeKey) { mutableStateOf(false) }
    var lastResetSignature by remember(modeKey) {
        mutableStateOf(Triple(debouncedQuery, selectedFilter, pageSize))
    }

    val visibleRows = remember(filteredRows, visibleLimit, pageSize) {
        val effectiveCap = if (pageSize == Int.MAX_VALUE) 200 else visibleLimit
        if (filteredRows.size <= effectiveCap) filteredRows
        else filteredRows.take(effectiveCap)
    }

    // Restore remembered scroll position once content is laid out for this mode
    LaunchedEffect(modeKey, filteredRows.isNotEmpty(), visibleRows.size) {
        if (!hasRestoredScroll && filteredRows.isNotEmpty()) {
            val targetY = pendingRestoreScrollY
            if (targetY > 0) {
                // Wait one layout frame so scrollState.maxValue reflects the restored visibleRows
                withFrameNanos { }
                val clamped = targetY.coerceIn(0, scrollState.maxValue)
                scrollState.scrollTo(clamped)
            }
            hasRestoredScroll = true
        }
    }

    // Only reset scroll position when user actively changes search/filter/pageSize after restore
    LaunchedEffect(debouncedQuery, selectedFilter, pageSize, modeKey) {
        val currentSig = Triple(debouncedQuery, selectedFilter, pageSize)
        if (currentSig != lastResetSignature) {
            lastResetSignature = currentSig
            visibleLimit = pageSize
            pendingRestoreScrollY = 0
            if (scrollState.value > 0) scrollState.scrollTo(0)
            withContext(Dispatchers.IO) {
                prefsBucket.write {
                    putString("filter_$modeKey", selectedFilter.name)
                    putInt("page_size_$modeKey", pageSize)
                    putInt("visible_limit_$modeKey", pageSize)
                    putInt("scroll_y_$modeKey", 0)
                }
            }
        }
    }

    // Persist scroll offset & visible limit off the main thread whenever scrolling settles
    LaunchedEffect(modeKey, scrollState, hasRestoredScroll) {
        if (!hasRestoredScroll) return@LaunchedEffect
        snapshotFlow {
            Triple(scrollState.isScrollInProgress, scrollState.value, visibleLimit)
        }
            .distinctUntilChanged()
            .collect { (isScrolling, scrollY, currentLimit) ->
                if (!isScrolling && debouncedQuery.isBlank()) {
                    withContext(Dispatchers.IO) {
                        prefsBucket.write {
                            putString("filter_$modeKey", selectedFilter.name)
                            putInt("page_size_$modeKey", pageSize)
                            putInt("visible_limit_$modeKey", currentLimit)
                            putInt("scroll_y_$modeKey", scrollY.coerceAtLeast(0))
                        }
                    }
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
                        .padding(bottom = (bottomClearance - 4.dp).coerceAtLeast(0.dp))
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
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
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
                            bottom = bottomClearance + 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(listAppearance.layoutDensity.itemSpacingDp.dp)
                ) {
                    if (filteredRows.isEmpty()) {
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
                                    text = when {
                                        data.credits.isEmpty() -> {
                                            if (isHutangMode) "Belum ada catatan hutang piutang" else "Belum ada kontrak kredit"
                                        }
                                        debouncedQuery.isBlank() && selectedFilter == CreditFilter.ALL -> {
                                            if (isHutangMode) "Semua hutang piutang sudah lunas" else "Semua kredit sudah lunas"
                                        }
                                        debouncedQuery.isBlank() && selectedFilter == CreditFilter.PAID_OFF -> {
                                            if (isHutangMode) "Belum ada hutang piutang yang lunas" else "Belum ada kredit yang lunas"
                                        }
                                        else -> {
                                            if (isHutangMode) "Tidak ada hutang piutang yang cocok" else "Tidak ada kredit yang cocok"
                                        }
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
                                if (data.credits.isEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = onSyncNow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("credits_empty_refresh_button")
                                    ) {
                                        Text("Muat Ulang / Sinkronkan")
                                    }
                                }
                            }
                        }
                    } else {
                        visibleRows.forEach { row ->
                            key(row.credit.id) {
                                CreditContractCard(
                                    row = row,
                                    availableRegions = data.availableRegions,
                                    isVoiceHighlighted = false,
                                    onPayClick = { payDialogCredit = row.credit },
                                    onDetailClick = { detailCredit = row.credit }
                                )
                            }
                        }
                        if (filteredRows.size > visibleRows.size) {
                            OutlinedButton(
                                onClick = { visibleLimit += if (pageSize == Int.MAX_VALUE) 50 else pageSize },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("credits_load_more_button")
                            ) {
                                Text("Tampilkan lebih banyak (${filteredRows.size - visibleRows.size} lagi)")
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
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = com.bukukredit.bukukredit.ui.theme.TOP_CONTENT_GAP_1MM_DP
                        )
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
                                unpaidCount = unpaidCount,
                                dueCount = dueCount,
                                dailyCount = dailyUnpaidCount,
                                weeklyCount = weeklyUnpaidCount,
                                monthlyCount = monthlyUnpaidCount,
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
            sharedBadDebtCustomers = data.sharedBadDebtCustomers,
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
            onDismiss = {
                payDialogCredit = null
                onClearInitialActions()
            },
            onConfirm = { amount, method, notes ->
                payDialogCredit = null
                onClearInitialActions()
                onPayInstallment(target, amount, method, notes)
            }
        )
    }

    detailCredit?.let { target ->
        val latest = data.credits.find { it.id == target.id } ?: target
        val creditPayments = data.payments.filter { it.creditId == latest.id }
        val allCustomersPool = if (data.allWorkspaceCustomersForSuperUser.isNotEmpty()) {
            data.allWorkspaceCustomersForSuperUser
        } else {
            data.customers
        }
        val normalizedCreditKtp = FormatUtils.normalizeKtp(latest.customerKtpNumber)
        val linkedCustomer = data.customers.find { it.id == latest.customerId }
            ?: allCustomersPool.find { it.id == latest.customerId }
            ?: normalizedCreditKtp.takeIf { it.isNotBlank() }?.let { ktp ->
                allCustomersPool.find { FormatUtils.normalizeKtp(it.ktpNumber) == ktp }
            }
            ?: latest.customerName.trim().takeIf { it.isNotBlank() }?.let { name ->
                allCustomersPool.find { it.name.trim().equals(name, ignoreCase = true) }
            }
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

    val hasCrystalBlur = com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState.current.blurredWallpaper != null &&
        appearance.blurCardsEnabled
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hasCrystalBlur) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.medium,
        border = when {
            isVoiceHighlighted -> BorderStroke(2.dp, LedgerTokens.InflowGreen)
            hasCrystalBlur -> null
            else -> cardBorderForAppearance(appearance)
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (hasCrystalBlur) {
                    Modifier.crystalGlassBackdrop(
                        cornerRadiusDp = appearance.cornerStyle.baseRadiusDp.dp,
                        drawCrystalRim = !isVoiceHighlighted
                    )
                } else {
                    Modifier
                }
            )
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
    unpaidCount: Int,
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
                if (filter == CreditFilter.PAID_OFF) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                val count = when (filter) {
                    CreditFilter.ALL -> unpaidCount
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

