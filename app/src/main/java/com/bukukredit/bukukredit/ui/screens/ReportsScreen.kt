package com.bukukredit.bukukredit.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Today
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import com.bukukredit.bukukredit.ui.theme.MonetDatePickerDialog as DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.model.endOfDayMillis
import com.bukukredit.bukukredit.data.model.startOfDayMillis
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.AnimatedRupiahText
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.HeroShimmerOverlay
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import androidx.compose.runtime.snapshotFlow
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.cardElevationForAppearance
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import com.bukukredit.bukukredit.util.InputSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

private data class ReportEntryRowModel(
    val entry: CashflowEntry,
    val title: String,
    val subtitle: String,
    val signedAmount: String,
    val isInflow: Boolean,
    val methodLabel: String,
    val canCancel: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    data: LedgerWorkspaceData,
    onRecordGeneralCashflow: (EntryType, String, Long, PaymentMethod, String) -> Unit,
    onCancelInstallment: (CreditContract, CashflowEntry) -> Unit = { _, _ -> },
    onOpenReceipt: (CashflowEntry) -> Unit,
    onOpenDailyRemittance: () -> Unit = {},
    onOpenAiBusinessHub: (AiBusinessHubTab) -> Unit = {},
    onMessage: (String) -> Unit
) {
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val context = LocalContext.current
    var reportMode by remember { mutableIntStateOf(0) } // 0 = Harian, 1 = Bulanan, 2 = Rentang Tanggal
    var selectedDayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val calInit = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(calInit.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(calInit.get(Calendar.MONTH)) }

    // Custom Date Range (e.g., tgl 1 sampai tgl 5)
    var rangeStartMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
            }.timeInMillis
        )
    }
    var rangeEndMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickingRangeStart by remember { mutableStateOf(false) }
    var pickingRangeEnd by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(300L)
            debouncedSearchQuery = searchQuery
        }
    }

    var showAddCashflowDialog by remember { mutableStateOf(false) }
    var showPhotoToFormDialog by remember { mutableStateOf(false) }
    var cancelTargetEntry by remember { mutableStateOf<CashflowEntry?>(null) }

    val canCancelPayment = data.currentRole != WorkspaceRole.COLEKTOR && data.permissions.canCancelPayment

    val periodEntries = remember(
        data.payments,
        reportMode,
        selectedDayMillis,
        selectedYear,
        selectedMonth,
        rangeStartMillis,
        rangeEndMillis,
        debouncedSearchQuery
    ) {
        val dateFiltered = when (reportMode) {
            0 -> {
                val start = startOfDayMillis(selectedDayMillis)
                val end = endOfDayMillis(selectedDayMillis)
                data.payments.filter { it.paidAtMillis in start..end }
            }
            1 -> {
                val start = Calendar.getInstance().apply {
                    set(selectedYear, selectedMonth, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val end = Calendar.getInstance().apply {
                    set(selectedYear, selectedMonth, getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis
                data.payments.filter { it.paidAtMillis in start..end }
            }
            else -> {
                val rawStart = minOf(rangeStartMillis, rangeEndMillis)
                val rawEnd = maxOf(rangeStartMillis, rangeEndMillis)
                val start = startOfDayMillis(rawStart)
                val end = endOfDayMillis(rawEnd)
                data.payments.filter { it.paidAtMillis in start..end }
            }
        }
        if (debouncedSearchQuery.isBlank()) dateFiltered
        else dateFiltered.filter {
            it.customerName.contains(debouncedSearchQuery, ignoreCase = true) ||
                it.productName.contains(debouncedSearchQuery, ignoreCase = true) ||
                it.receiptNumber.contains(debouncedSearchQuery, ignoreCase = true) ||
                it.notes.contains(debouncedSearchQuery, ignoreCase = true)
        }
    }

    val summaryTotals = remember(periodEntries) {
        var totalIn = 0L
        var totalOut = 0L
        var installmentSum = 0L
        var dpSum = 0L
        var otherInSum = 0L
        var expenseSum = 0L
        periodEntries.forEach { entry ->
            when (entry.directionEnum()) {
                CashDirection.IN -> totalIn += entry.amount
                CashDirection.OUT -> totalOut += entry.amount
            }
            when (entry.entryTypeEnum()) {
                EntryType.INSTALLMENT -> installmentSum += entry.amount
                EntryType.DOWN_PAYMENT -> dpSum += entry.amount
                EntryType.OTHER_INCOME -> otherInSum += entry.amount
                EntryType.EXPENSE -> expenseSum += entry.amount
            }
        }
        longArrayOf(totalIn, totalOut, totalIn - totalOut, installmentSum, dpSum, otherInSum, expenseSum)
    }
    val totalIn = summaryTotals[0]
    val totalOut = summaryTotals[1]
    val netCash = summaryTotals[2]
    val installmentSum = summaryTotals[3]
    val dpSum = summaryTotals[4]
    val otherInSum = summaryTotals[5]
    val expenseSum = summaryTotals[6]

    val periodLabel = remember(reportMode, selectedDayMillis, selectedYear, selectedMonth, rangeStartMillis, rangeEndMillis) {
        when (reportMode) {
            0 -> FormatUtils.formatDate(selectedDayMillis)
            1 -> FormatUtils.formatMonthYear(selectedYear, selectedMonth)
            else -> "${FormatUtils.formatDate(minOf(rangeStartMillis, rangeEndMillis))} - ${FormatUtils.formatDate(maxOf(rangeStartMillis, rangeEndMillis))}"
        }
    }
    val formattedRangeStart = remember(rangeStartMillis) { FormatUtils.formatDate(rangeStartMillis) }
    val formattedRangeEnd = remember(rangeEndMillis) { FormatUtils.formatDate(rangeEndMillis) }
    val formattedNetCash = remember(netCash) { FormatUtils.formatRupiah(netCash) }
    val formattedTotalIn = remember(totalIn) { FormatUtils.formatRupiah(totalIn) }
    val formattedTotalOut = remember(totalOut) { FormatUtils.formatRupiah(totalOut) }

    val reportRowModels = remember(periodEntries, canCancelPayment) {
        periodEntries.map { entry ->
            val isInflow = entry.directionEnum() == CashDirection.IN
            val title = if (entry.customerName.isNotBlank()) {
                "${entry.customerName} — ${entry.productName}"
            } else {
                entry.productName.ifBlank { entry.entryTypeEnum().labelId }
            }
            val subtitle = buildString {
                append(entry.entryTypeEnum().labelId)
                append(" • ")
                append(FormatUtils.formatDateTime(entry.paidAtMillis))
                if (entry.recordedByName.isNotBlank()) {
                    append(" • oleh ")
                    append(entry.recordedByName)
                }
            }
            val signedAmount = (if (isInflow) "+" else "-") + FormatUtils.formatRupiah(entry.amount)
            ReportEntryRowModel(
                entry = entry,
                title = title,
                subtitle = subtitle,
                signedAmount = signedAmount,
                isInflow = isInflow,
                methodLabel = entry.paymentMethodEnum().labelId,
                canCancel = canCancelPayment && entry.entryTypeEnum() == EntryType.INSTALLMENT && entry.creditId.isNotBlank()
            )
        }
    }

    val reportScope = rememberCoroutineScope()
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val entriesSnapshot = periodEntries
            val hutangSnapshot = isHutangMode
            reportScope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val csv = buildString {
                            appendLine(
                                if (hutangSnapshot) {
                                    "No Kwitansi,Tanggal,Jenis,Arah,Debitur,Pinjaman/Ket,Nominal,Metode,Petugas,Catatan"
                                } else {
                                    "No Kwitansi,Tanggal,Jenis,Arah,Pelanggan,Barang/Ket,Nominal,Metode,Petugas,Catatan"
                                }
                            )
                            entriesSnapshot.forEach { e ->
                                val typeLabel = when {
                                    hutangSnapshot && e.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
                                    hutangSnapshot && e.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal"
                                    else -> e.entryTypeEnum().labelId
                                }
                                appendLine(
                                    listOf(
                                        InputSanitizer.sanitizeCsvCell(e.receiptNumber),
                                        InputSanitizer.sanitizeCsvCell(FormatUtils.formatDateTime(e.paidAtMillis)),
                                        InputSanitizer.sanitizeCsvCell(typeLabel),
                                        InputSanitizer.sanitizeCsvCell(e.directionEnum().labelId),
                                        InputSanitizer.sanitizeCsvCell(e.customerName),
                                        InputSanitizer.sanitizeCsvCell(e.productName),
                                        e.amount.toString(),
                                        InputSanitizer.sanitizeCsvCell(e.paymentMethodEnum().labelId),
                                        InputSanitizer.sanitizeCsvCell(e.recordedByName),
                                        InputSanitizer.sanitizeCsvCell(e.notes)
                                    ).joinToString(",")
                                )
                            }
                        }
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Tidak dapat membuka berkas tujuan")
                    }
                }
                res.onSuccess {
                    onMessage("Laporan CSV berhasil diekspor")
                }.onFailure { err ->
                    onMessage("Gagal ekspor CSV: ${err.localizedMessage}")
                }
            }
        }
    }

    val bottomClearance = LocalBottomNavOverlayClearance.current
    val reportAppearance = LocalAppAppearance.current

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (data.currentRole.canRecordGeneralCashflow) {
                com.bukukredit.bukukredit.ui.theme.StyledFloatingActionButton(
                    onClick = { showAddCashflowDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(bottom = bottomClearance)
                        .tactilePressScale()
                        .testTag("add_cashflow_fab")
                ) {
                    PackButtonIcon(
                        action = ButtonActionIcon.ADD_NEW,
                        contentDescription = "Catat Kas Masuk atau Pengeluaran",
                        isHutangMode = isHutangMode,
                        iconSize = 22.dp
                    )
                }
            }
        }
    ) { innerPadding ->
        val listState = rememberLazyListState()
        BindScrollPerformanceGate(listState)
        var pageSize by remember { mutableIntStateOf(DEFAULT_DATA_PAGE_SIZE) }
        var visibleLimit by remember(
            reportMode,
            selectedDayMillis,
            selectedYear,
            selectedMonth,
            rangeStartMillis,
            rangeEndMillis,
            debouncedSearchQuery,
            data.appMode,
            pageSize
        ) { mutableIntStateOf(pageSize) }
        val visibleReportRows = remember(reportRowModels, visibleLimit, pageSize) {
            if (pageSize == Int.MAX_VALUE || reportRowModels.size <= visibleLimit) reportRowModels
            else reportRowModels.take(visibleLimit)
        }

        // Seamless continuous vertical scroll prefetch for transaction rows
        val prefetchItems = com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences.current.autoPrefetchThresholdItems
            .coerceIn(1, 30)
        LaunchedEffect(listState, pageSize, reportRowModels.size, prefetchItems) {
            if (pageSize == Int.MAX_VALUE) return@LaunchedEffect
            snapshotFlow {
                val lastIdx = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastIdx to visibleLimit
            }.collect { (lastIdx, currentLimit) ->
                if (reportRowModels.size > currentLimit && lastIdx >= (currentLimit - prefetchItems).coerceAtLeast(0)) {
                    visibleLimit = (currentLimit + pageSize).coerceAtMost(reportRowModels.size)
                }
            }
        }

        Android17UpwardDrawerLayout(
            activeTabKey = "REPORTS",
            appearance = reportAppearance,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            topHeader = {
                Text(
                    text = if (isHutangMode) "Laporan Arus Kas Hutang Piutang" else "Laporan Arus Kas",
                    style = MaterialTheme.typography.headlineSmall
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

            val reportsAiAccess = LocalAiFeatureAccess.current
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    flingBehavior = rememberSmoothVerticalFlingBehavior(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = listTopPadding,
                        bottom = bottomClearance + 84.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                item(key = "daily_remittance_entry", contentType = "remittance") {
                    DailyRemittanceEntryCard(
                        data = data,
                        onOpenSheet = onOpenDailyRemittance
                    )
                }

                // Period Selector or Custom Date Range Picker (instant, lightweight switch)
                item(key = "period_selector", contentType = "period") {
                    if (reportMode == 2) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = cardBorderForAppearance(reportAppearance),
                            elevation = cardElevationForAppearance(reportAppearance),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Cari Laporan Berdasarkan Rentang Tanggal",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { pickingRangeStart = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("report_range_start_btn")
                                    ) {
                                        Text("Dari: $formattedRangeStart", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { pickingRangeEnd = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("report_range_end_btn")
                                    ) {
                                        Text("Sampai: $formattedRangeEnd", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Text(
                                    text = "${periodEntries.size} transaksi ditemukan pada rentang ini",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = cardBorderForAppearance(reportAppearance),
                            elevation = cardElevationForAppearance(reportAppearance),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (reportMode == 0) {
                                            selectedDayMillis -= 24L * 60L * 60L * 1000L
                                        } else {
                                            val c = Calendar.getInstance().apply {
                                                set(selectedYear, selectedMonth, 1)
                                                add(Calendar.MONTH, -1)
                                            }
                                            selectedYear = c.get(Calendar.YEAR)
                                            selectedMonth = c.get(Calendar.MONTH)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Periode sebelumnya")
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = periodLabel, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${periodEntries.size} transaksi tercatat",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (reportMode == 0) {
                                            selectedDayMillis += 24L * 60L * 60L * 1000L
                                        } else {
                                            val c = Calendar.getInstance().apply {
                                                set(selectedYear, selectedMonth, 1)
                                                add(Calendar.MONTH, 1)
                                            }
                                            selectedYear = c.get(Calendar.YEAR)
                                            selectedMonth = c.get(Calendar.MONTH)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Periode berikutnya")
                                }
                            }
                        }
                    }
                }

                // Net Cashflow Summary Card
                item(key = "report_summary", contentType = "summary") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = cardBorderForAppearance(reportAppearance),
                        elevation = cardElevationForAppearance(reportAppearance),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            HeroShimmerOverlay(modifier = Modifier.matchParentSize())
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = when (reportMode) {
                                        0 -> "Arus Kas Bersih Harian"
                                        1 -> "Arus Kas Bersih Bulanan"
                                        else -> "Arus Kas Bersih Rentang Tanggal"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                AnimatedRupiahText(
                                    targetAmount = netCash,
                                    masked = false,
                                    formatter = { FormatUtils.formatRupiah(it) },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (netCash >= 0) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("Total Masuk", style = MaterialTheme.typography.labelSmall)
                                            AnimatedRupiahText(
                                                targetAmount = totalIn,
                                                masked = false,
                                                formatter = { FormatUtils.formatRupiah(it) },
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = LedgerTokens.InflowGreen,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("Total Keluar", style = MaterialTheme.typography.labelSmall)
                                            AnimatedRupiahText(
                                                targetAmount = totalOut,
                                                masked = false,
                                                formatter = { FormatUtils.formatRupiah(it) },
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = LedgerTokens.OutflowRed,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Financial Analyst, Fraud Guard & Photo-to-Form Quick Actions
                val allowCashflowFraud = reportsAiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_CASHFLOW_FRAUD)
                val allowPhotoToForm = reportsAiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_PHOTO_NOTE_TO_FORM) &&
                    data.currentRole.canRecordGeneralCashflow
                if (allowCashflowFraud || allowPhotoToForm) {
                item(key = "report_ai_insights_card", contentType = "ai_insights") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                        ),
                        border = cardBorderForAppearance(reportAppearance),
                        elevation = cardElevationForAppearance(reportAppearance),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reports_ai_insights_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Analis Keuangan AI",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Analis Keuangan & Audit AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Dapatkan ringkasan eksekutif, prediksi arus kas 7 & 30 hari, audit setoran, atau scan foto nota kertas otomatis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (allowCashflowFraud) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.CASHFLOW) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("reports_ai_cashflow_button")
                                    ) {
                                        Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Prediksi Kas", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.FRAUD_VISION) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("reports_ai_fraud_button")
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Audit Fraud", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (allowPhotoToForm) {
                                Button(
                                    onClick = { showPhotoToFormDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("reports_ai_photo_to_form_button")
                                ) {
                                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Foto Nota / Catatan Kertas -> Laporan (AI)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                }

                // Breakdown & Export Actions
                item(key = "report_breakdown", contentType = "breakdown") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = cardBorderForAppearance(reportAppearance),
                        elevation = cardElevationForAppearance(reportAppearance),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Rincian Kategori", style = MaterialTheme.typography.titleSmall)
                            BreakdownRow(
                                if (isHutangMode) "Angsuran Hutang Masuk" else "Cicilan Kredit Masuk",
                                installmentSum,
                                isPositive = true
                            )
                            BreakdownRow(
                                if (isHutangMode) "Potongan / Bayar Awal Masuk" else "Uang Muka (DP) Masuk",
                                dpSum,
                                isPositive = true
                            )
                            BreakdownRow("Pemasukan Lain", otherInSum, isPositive = true)
                            BreakdownRow(
                                if (isHutangMode) "Pengeluaran / Pencairan Dana" else "Pengeluaran / Modal",
                                expenseSum,
                                isPositive = false
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val modeTitle = if (isHutangMode) "Hutang Piutang" else "Kredit"
                                        val summary = buildString {
                                            appendLine("*Laporan Arus Kas $modeTitle ${data.profile?.storeName ?: "BukuKredit"}*")
                                            appendLine("Periode: $periodLabel")
                                            appendLine("Pemasukan: ${FormatUtils.formatRupiah(totalIn)}")
                                            appendLine(" - ${if (isHutangMode) "Angsuran Hutang" else "Cicilan"}: ${FormatUtils.formatRupiah(installmentSum)}")
                                            appendLine(" - ${if (isHutangMode) "Bayar Awal" else "Uang Muka"}: ${FormatUtils.formatRupiah(dpSum)}")
                                            appendLine(" - Lainnya: ${FormatUtils.formatRupiah(otherInSum)}")
                                            appendLine("Pengeluaran: ${FormatUtils.formatRupiah(totalOut)}")
                                            appendLine("*Arus Kas Bersih: ${FormatUtils.formatRupiah(netCash)}*")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, summary)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(intent, "Bagikan Laporan"))
                                        }.onFailure {
                                            onMessage("Tidak ada aplikasi untuk membagikan laporan.")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    PackButtonIcon(action = ButtonActionIcon.SHARE, isHutangMode = isHutangMode, iconSize = 16.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bagikan")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val safeName = periodLabel.replace(" ", "_").replace("/", "-")
                                        val prefix = if (isHutangMode) "Laporan_HutangPiutang" else "Laporan_BukuKredit"
                                        csvLauncher.launch("${prefix}_$safeName.csv")
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    PackButtonIcon(action = ButtonActionIcon.EXPORT_CSV, isHutangMode = isHutangMode, iconSize = 16.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ekspor CSV")
                                }
                            }
                        }
                    }
                }

                item(key = "report_list_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daftar Transaksi ($periodLabel)",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (reportRowModels.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${visibleReportRows.size}/${reportRowModels.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (periodEntries.isEmpty()) {
                    item(key = "report_empty", contentType = "empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada transaksi pada periode ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(
                        items = visibleReportRows,
                        key = { it.entry.id },
                        contentType = { "report_row" }
                    ) { row ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = cardBorderForAppearance(reportAppearance),
                                elevation = cardElevationForAppearance(reportAppearance),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReceipt(row.entry) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = row.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = row.signedAmount,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (row.isInflow) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                                        )
                                        Text(
                                            text = row.methodLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (row.canCancel) {
                                TextButton(
                                    onClick = { cancelTargetEntry = row.entry },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isHutangMode) "Batal Bayar Angsuran" else "Batal Bayar Cicilan")
                                }
                            }
                        }
                    }
                    if (pageSize != Int.MAX_VALUE && reportRowModels.size > visibleLimit) {
                        item(key = "report_load_more", contentType = "load_more") {
                            OutlinedButton(
                                onClick = { visibleLimit += pageSize },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reports_load_more_button")
                            ) {
                                Text("Tampilkan lebih banyak (${reportRowModels.size - visibleLimit} transaksi lagi)")
                            }
                        }
                    }
                }
                }

                // Floating & pinned compact search bar with inline Harian/Bulanan/Rentang dropdown directly to the left of the page-size filter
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
                        placeholder = if (isHutangMode) {
                            "Cari debitur, kwitansi..."
                        } else {
                            "Cari nama, kwitansi..."
                        },
                        pageSize = pageSize,
                        onPageSizeChange = { pageSize = it },
                        searchTestTag = "report_search_input",
                        pageSizeTestTag = "report_page_size_selector",
                        extraFilterSlot = {
                            ReportPeriodInlineDropdown(
                                selectedMode = reportMode,
                                onSelectMode = { reportMode = it }
                            )
                        }
                    )
                }
            }
        }
    }

    if (showAddCashflowDialog) {
        AddGeneralCashflowDialog(
            isHutangMode = isHutangMode,
            onDismiss = { showAddCashflowDialog = false },
            onSave = { type, title, amount, method, notes ->
                showAddCashflowDialog = false
                onRecordGeneralCashflow(type, title, amount, method, notes)
            }
        )
    }

    if (showPhotoToFormDialog) {
        AiPhotoToFormDialog(
            isHutangMode = isHutangMode,
            onDismiss = { showPhotoToFormDialog = false },
            onSaveCashflow = { type, title, amount, method, notes ->
                showPhotoToFormDialog = false
                onRecordGeneralCashflow(type, title, amount, method, notes)
            }
        )
    }

    if (pickingRangeStart) {
        val state = rememberDatePickerState(initialSelectedDateMillis = rangeStartMillis)
        DatePickerDialog(
            onDismissRequest = { pickingRangeStart = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { rangeStartMillis = utcToLocalNoon(it) }
                        pickingRangeStart = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingRangeStart = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (pickingRangeEnd) {
        val state = rememberDatePickerState(initialSelectedDateMillis = rangeEndMillis)
        DatePickerDialog(
            onDismissRequest = { pickingRangeEnd = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { rangeEndMillis = utcToLocalNoon(it) }
                        pickingRangeEnd = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingRangeEnd = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    cancelTargetEntry?.let { entry ->
        val relatedCredit = data.credits.find { it.id == entry.creditId }
        AlertDialog(
            onDismissRequest = { cancelTargetEntry = null },
            title = { Text("Batalkan Pembayaran Cicilan?") },
            text = {
                Text(
                    "Pembayaran cicilan ${entry.customerName} senilai ${FormatUtils.formatRupiah(entry.amount)} akan dibatalkan dan sisa saldo kontrak dikembalikan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelTargetEntry = null
                        if (relatedCredit != null) {
                            onCancelInstallment(relatedCredit, entry)
                        } else {
                            onMessage("Kontrak kredit terkait tidak ditemukan.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Ya, Batalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetEntry = null }) { Text("Tidak") }
            }
        )
    }
}

private fun utcToLocalNoon(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@Composable
private fun BreakdownRow(label: String, amount: Long, isPositive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = (if (isPositive) "+" else "-") + FormatUtils.formatRupiah(amount),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodySmall,
            color = if (isPositive) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
        )
    }
}

@Composable
private fun AddGeneralCashflowDialog(
    isHutangMode: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (EntryType, String, Long, PaymentMethod, String) -> Unit
) {
    var entryType by remember { mutableStateOf(EntryType.EXPENSE) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Pemasukan / Pengeluaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = entryType == EntryType.EXPENSE,
                        onClick = { entryType = EntryType.EXPENSE },
                        label = { Text("Pengeluaran") }
                    )
                    FilterChip(
                        selected = entryType == EntryType.OTHER_INCOME,
                        onClick = { entryType = EntryType.OTHER_INCOME },
                        label = { Text("Pemasukan Lain") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            if (entryType == EntryType.EXPENSE) {
                                if (isHutangMode) "Keperluan (mis. Pencairan Pinjaman / Modal)" else "Keperluan (mis. Kulakan Stok)"
                            } else {
                                "Sumber Pemasukan"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.labelId) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    when {
                        title.isBlank() -> errorMsg = "Keterangan wajib diisi."
                        amt <= 0L -> errorMsg = "Nominal harus lebih dari Rp 0."
                        else -> onSave(entryType, title.trim(), amt, method, notes.trim())
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ReportPeriodInlineDropdown(
    selectedMode: Int,
    onSelectMode: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "reportPeriodChevron"
    )
    val options = remember {
        listOf(
            Triple(0, "Harian", Icons.Rounded.Today),
            Triple(1, "Bulanan", Icons.Rounded.CalendarMonth),
            Triple(2, "Rentang", Icons.Rounded.DateRange)
        )
    }
    val active = options.firstOrNull { it.first == selectedMode } ?: options.first()

    val pillBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.68f)
    val pillContent = MaterialTheme.colorScheme.onSecondaryContainer

    Box {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = pillBg,
            border = if (expanded) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
            } else null,
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .testTag("report_period_dropdown_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = active.third,
                    contentDescription = active.second,
                    tint = pillContent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = active.second,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = pillContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Pilih periode laporan",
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
            modifier = Modifier.widthIn(min = 188.dp, max = 230.dp)
        ) {
            Text(
                text = "Periode Laporan",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            options.forEach { (idx, label, icon) ->
                val isSelected = selectedMode == idx
                val tag = when (idx) {
                    0 -> "report_tab_daily"
                    1 -> "report_tab_monthly"
                    else -> "report_tab_range"
                }
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelectMode(idx)
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .testTag(tag),
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

