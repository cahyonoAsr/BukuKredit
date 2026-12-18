package com.bukukredit.bukukredit.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.MidtransChannel
import com.bukukredit.bukukredit.data.model.MidtransTransaction
import com.bukukredit.bukukredit.data.model.MidtransTransactionStatus
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance

enum class MidtransStatusBucket {
    PENDING,
    SUCCESS,
    CANCELLED
}

fun MidtransTransaction.resolveDisplayBucket(nowMillis: Long = System.currentTimeMillis()): MidtransStatusBucket {
    val st = statusEnum()
    return when {
        settledRecorded || st.isPaid() -> MidtransStatusBucket.SUCCESS
        st.isPending() && !isExpiredLocally(nowMillis) -> MidtransStatusBucket.PENDING
        else -> MidtransStatusBucket.CANCELLED
    }
}

fun MidtransTransaction.resolveDisplayStatusLabel(nowMillis: Long = System.currentTimeMillis()): String {
    val st = statusEnum()
    return when {
        settledRecorded || st.isPaid() -> "Sukses"
        st.isPending() && !isExpiredLocally(nowMillis) -> "Menunggu"
        st == MidtransTransactionStatus.EXPIRE || (st.isPending() && isExpiredLocally(nowMillis)) -> "Kedaluwarsa"
        st == MidtransTransactionStatus.CANCEL -> "Dibatalkan"
        st == MidtransTransactionStatus.DENY -> "Ditolak"
        st == MidtransTransactionStatus.FAILURE -> "Gagal"
        else -> st.labelId
    }
}

data class MidtransParticipantSummary(
    val customerName: String,
    val paymentCode: String,
    val totalCount: Int,
    val successCount: Int,
    val pendingCount: Int,
    val cancelledCount: Int,
    val totalSuccessAmount: Long
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MidtransTransactionsLedgerSection(
    selectedFilter: CreditFilter,
    allRealTransactions: List<MidtransTransaction>,
    filteredTransactions: List<MidtransTransaction>,
    visibleTransactions: List<MidtransTransaction>,
    totalMatchingCount: Int,
    hasMore: Boolean,
    remainingCount: Int,
    creditsById: Map<String, CreditContract>,
    paymentsById: Map<String, CashflowEntry>,
    ownerNamesByAccountId: Map<String, String>,
    currentRole: WorkspaceRole,
    availableRegions: List<RegionItem>,
    isOnline: Boolean,
    isMidtransMutating: Boolean,
    onSelectFilter: (CreditFilter) -> Unit,
    onSyncAllPending: () -> Unit,
    onCheckSingleStatus: (MidtransTransaction, CreditContract) -> Unit,
    onCancelTransaction: (MidtransTransaction) -> Unit,
    onOpenPayDialog: (CreditContract) -> Unit,
    onOpenCreditDetail: (CreditContract) -> Unit,
    onOpenReceipt: (CashflowEntry) -> Unit,
    onLoadMore: () -> Unit,
    onSearchParticipant: (String) -> Unit
) {
    val now = remember(allRealTransactions) { System.currentTimeMillis() }

    val pendingList = remember(allRealTransactions, now) {
        allRealTransactions.filter { it.resolveDisplayBucket(now) == MidtransStatusBucket.PENDING }
    }
    val successList = remember(allRealTransactions, now) {
        allRealTransactions.filter { it.resolveDisplayBucket(now) == MidtransStatusBucket.SUCCESS }
    }
    val cancelledList = remember(allRealTransactions, now) {
        allRealTransactions.filter { it.resolveDisplayBucket(now) == MidtransStatusBucket.CANCELLED }
    }

    val pendingTotal = remember(pendingList) { pendingList.sumOf { it.grossAmount } }
    val successTotal = remember(successList) { successList.sumOf { it.grossAmount } }
    val cancelledTotal = remember(cancelledList) { cancelledList.sumOf { it.grossAmount } }

    // Distinct customers & staff who performed Midtrans transactions
    val participants = remember(filteredTransactions, now) {
        filteredTransactions
            .groupBy { it.customerId.ifBlank { it.customerPaymentCode.ifBlank { it.customerName } } }
            .values
            .map { group ->
                val first = group.first()
                var s = 0
                var p = 0
                var c = 0
                var sAmt = 0L
                group.forEach { tx ->
                    when (tx.resolveDisplayBucket(now)) {
                        MidtransStatusBucket.SUCCESS -> {
                            s++
                            sAmt += tx.grossAmount
                        }
                        MidtransStatusBucket.PENDING -> p++
                        MidtransStatusBucket.CANCELLED -> c++
                    }
                }
                MidtransParticipantSummary(
                    customerName = first.customerName.ifBlank { "Pelanggan" },
                    paymentCode = first.customerPaymentCode,
                    totalCount = group.size,
                    successCount = s,
                    pendingCount = p,
                    cancelledCount = c,
                    totalSuccessAmount = sAmt
                )
            }
            .sortedByDescending { it.totalCount }
    }

    val staffActors = remember(filteredTransactions, ownerNamesByAccountId) {
        filteredTransactions
            .map { tx ->
                resolveActorLabel(tx, ownerNamesByAccountId)
            }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    // 1. Interactive 3-Status Summary Strip (Menunggu / Sukses / Batal)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("midtrans_filter_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Riwayat Transaksi Midtrans",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${allRealTransactions.size} transaksi • ${participants.size} pelanggan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (pendingList.isNotEmpty()) {
                    OutlinedButton(
                        enabled = !isMidtransMutating && isOnline,
                        onClick = onSyncAllPending,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("midtrans_section_sync_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isMidtransMutating) "Cek..." else "Cek Status")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MidtransStatusMetricTile(
                    label = "Menunggu",
                    count = pendingList.size,
                    amount = pendingTotal,
                    selected = selectedFilter == CreditFilter.MIDTRANS_PENDING,
                    accentColor = LedgerTokens.DueSoonAmber,
                    bgColor = LedgerTokens.DueSoonBg,
                    onClick = {
                        onSelectFilter(
                            if (selectedFilter == CreditFilter.MIDTRANS_PENDING) CreditFilter.MIDTRANS_ALL
                            else CreditFilter.MIDTRANS_PENDING
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("midtrans_tile_pending")
                )
                MidtransStatusMetricTile(
                    label = "Sukses",
                    count = successList.size,
                    amount = successTotal,
                    selected = selectedFilter == CreditFilter.MIDTRANS_SUCCESS,
                    accentColor = LedgerTokens.InflowGreen,
                    bgColor = LedgerTokens.InflowBg,
                    onClick = {
                        onSelectFilter(
                            if (selectedFilter == CreditFilter.MIDTRANS_SUCCESS) CreditFilter.MIDTRANS_ALL
                            else CreditFilter.MIDTRANS_SUCCESS
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("midtrans_tile_success")
                )
                MidtransStatusMetricTile(
                    label = "Batal",
                    count = cancelledList.size,
                    amount = cancelledTotal,
                    selected = selectedFilter == CreditFilter.MIDTRANS_CANCELLED,
                    accentColor = LedgerTokens.OutflowRed,
                    bgColor = LedgerTokens.OutflowBg,
                    onClick = {
                        onSelectFilter(
                            if (selectedFilter == CreditFilter.MIDTRANS_CANCELLED) CreditFilter.MIDTRANS_ALL
                            else CreditFilter.MIDTRANS_CANCELLED
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("midtrans_tile_cancelled")
                )
            }

            // 2. Who transacted with Midtrans (Customers + Staff / Collectors)
            if (participants.isNotEmpty() || staffActors.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pelanggan Bertransaksi Midtrans (${participants.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        participants.take(12).forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSearchParticipant(p.customerName) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${p.customerName} (${p.totalCount}x)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (participants.size > 12) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = "+${participants.size - 12} lainnya",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    if (staffActors.isNotEmpty()) {
                        Text(
                            text = "Petugas / Pembuat Tagihan: " + staffActors.take(6).joinToString(" • ") { (name, cnt) ->
                                "$name ($cnt)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // 3. Transaction List or Friendly Empty State
    if (visibleTransactions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 44.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = when (selectedFilter) {
                        CreditFilter.MIDTRANS_PENDING -> "Tidak ada transaksi Midtrans yang menunggu"
                        CreditFilter.MIDTRANS_SUCCESS -> "Belum ada transaksi Midtrans yang sukses"
                        CreditFilter.MIDTRANS_CANCELLED -> "Tidak ada transaksi Midtrans batal / kedaluwarsa"
                        else -> "Belum ada riwayat transaksi Midtrans"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Transaksi VA, Transfer, dan QRIS Midtrans yang dibuat akan tercatat otomatis di sini beserta nama pelanggan dan petugasnya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        visibleTransactions.forEach { tx ->
            key(tx.id.ifBlank { tx.orderId }) {
                val linkedCredit = creditsById[tx.creditId]
                val linkedReceipt = tx.settledPaymentId.takeIf { it.isNotBlank() }?.let { paymentsById[it] }
                val actorLabel = resolveActorLabel(tx, ownerNamesByAccountId)
                val ownerLabel = if (currentRole == WorkspaceRole.SUPER_USER) {
                    ownerNamesByAccountId[tx.ownerAccountId]
                        ?: if (tx.ownerAccountId.isBlank()) "Super User" else null
                } else null
                MidtransTransactionHistoryCard(
                    tx = tx,
                    nowMillis = now,
                    actorLabel = actorLabel,
                    ownerLabel = ownerLabel,
                    linkedCredit = linkedCredit,
                    linkedReceipt = linkedReceipt,
                    availableRegions = availableRegions,
                    isOnline = isOnline,
                    isMidtransMutating = isMidtransMutating,
                    onCheckStatus = {
                        if (linkedCredit != null) onCheckSingleStatus(tx, linkedCredit)
                    },
                    onCancel = { onCancelTransaction(tx) },
                    onOpenPayDialog = {
                        if (linkedCredit != null) onOpenPayDialog(linkedCredit)
                    },
                    onOpenCreditDetail = {
                        if (linkedCredit != null) onOpenCreditDetail(linkedCredit)
                    },
                    onOpenReceipt = {
                        if (linkedReceipt != null) onOpenReceipt(linkedReceipt)
                    }
                )
            }
        }

        if (hasMore && remainingCount > 0) {
            OutlinedButton(
                onClick = onLoadMore,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("midtrans_load_more_button")
            ) {
                Text("Tampilkan lebih banyak ($remainingCount dari $totalMatchingCount transaksi lagi)")
            }
        }
    }
}

@Composable
private fun MidtransStatusMetricTile(
    label: String,
    count: Int,
    amount: Long,
    selected: Boolean,
    accentColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) bgColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }
            Text(
                text = FormatUtils.formatRupiah(amount),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MidtransTransactionHistoryCard(
    tx: MidtransTransaction,
    nowMillis: Long,
    actorLabel: String,
    ownerLabel: String?,
    linkedCredit: CreditContract?,
    linkedReceipt: CashflowEntry?,
    availableRegions: List<RegionItem>,
    isOnline: Boolean,
    isMidtransMutating: Boolean,
    onCheckStatus: () -> Unit,
    onCancel: () -> Unit,
    onOpenPayDialog: () -> Unit,
    onOpenCreditDetail: () -> Unit,
    onOpenReceipt: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appearance = LocalAppAppearance.current
    val bucket = tx.resolveDisplayBucket(nowMillis)
    val statusLabel = tx.resolveDisplayStatusLabel(nowMillis)
    val channel = tx.channelEnum()
    val isQris = channel == MidtransChannel.QRIS

    val (statusFg, statusBg, statusIcon) = when (bucket) {
        MidtransStatusBucket.SUCCESS -> Triple(LedgerTokens.InflowGreen, LedgerTokens.InflowBg, Icons.Rounded.CheckCircle)
        MidtransStatusBucket.PENDING -> Triple(LedgerTokens.DueSoonAmber, LedgerTokens.DueSoonBg, Icons.Rounded.HourglassTop)
        MidtransStatusBucket.CANCELLED -> Triple(LedgerTokens.OutflowRed, LedgerTokens.OutflowBg, Icons.Rounded.Cancel)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = cardBorderForAppearance(appearance),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("midtrans_tx_card_${tx.orderId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Customer Name + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.customerName.ifBlank { "Pelanggan" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(tx.productName.ifBlank { "Pembayaran Cicilan" })
                            if (tx.customerPaymentCode.isNotBlank()) {
                                append(" • ${tx.customerPaymentCode}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, statusFg.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusFg
                        )
                    }
                }
            }

            // Row 2: Who made / processed the transaction + Channel + Region + Owner
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Oleh: $actorLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isQris) Icons.Rounded.QrCode2 else Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = channel.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                if (!ownerLabel.isNullOrBlank() && ownerLabel != actorLabel) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Akun: $ownerLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                if (RegionCatalog.isAssigned(tx.regionCode)) {
                    val regionName = RegionCatalog.labelForCode(availableRegions, tx.regionCode)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = regionName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Row 3: Amount + VA / Bill Key + Timestamps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val netAmount = tx.resolvedNetAmount()
                val adminFee = tx.resolvedAdminFeeAmount()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (adminFee > 0L) "Total Bayar Pelanggan" else "Nominal Transaksi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(tx.grossAmount),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = statusFg
                    )
                    if (adminFee > 0L) {
                        Text(
                            text = "Terima Bersih: ${FormatUtils.formatRupiah(netAmount)} (+Admin ${FormatUtils.formatRupiah(adminFee)})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LedgerTokens.InflowGreen
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    val primaryTime = if (bucket == MidtransStatusBucket.SUCCESS && tx.settledAtMillis > 0L) {
                        "Lunas: ${FormatUtils.formatDateTime(tx.settledAtMillis)}"
                    } else if (tx.createdAtMillis > 0L) {
                        FormatUtils.formatDateTime(tx.createdAtMillis)
                    } else {
                        ""
                    }
                    if (primaryTime.isNotBlank()) {
                        Text(
                            text = primaryTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (bucket == MidtransStatusBucket.PENDING && tx.expiryMillis > 0L) {
                        Text(
                            text = "Batas: ${FormatUtils.formatDateTime(tx.expiryMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LedgerTokens.DueSoonAmber,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // VA / Mandiri Bill Key inline box when available
            val displayCode = when {
                tx.billerCode.isNotBlank() && tx.billKey.isNotBlank() -> "${tx.billerCode} / ${tx.billKey}"
                tx.vaNumber.isNotBlank() -> tx.vaNumber
                else -> ""
            }
            if (displayCode.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (tx.billKey.isNotBlank()) "Biller / Bill Key Mandiri" else "Nomor Virtual Account",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = displayCode,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                val clip = (tx.billKey.ifBlank { tx.vaNumber }).filter(Char::isDigit)
                                    .ifBlank { displayCode }
                                clipboard.setText(AnnotatedString(clip))
                                Toast.makeText(context, "Nomor VA $clip disalin", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Salin nomor Virtual Account",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Order: ${tx.orderId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Action Buttons per status
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (bucket) {
                    MidtransStatusBucket.PENDING -> {
                        if (linkedCredit != null) {
                            Button(
                                onClick = onOpenPayDialog,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("midtrans_card_open_pay_${tx.orderId}")
                            ) {
                                Text(if (isQris) "Tampilkan QRIS" else "Tampilkan VA")
                            }
                            FilledTonalButton(
                                enabled = !isMidtransMutating && isOnline,
                                onClick = onCheckStatus,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cek Status")
                            }
                        }
                        TextButton(
                            enabled = !isMidtransMutating,
                            onClick = onCancel
                        ) {
                            Text("Batalkan", color = LedgerTokens.OutflowRed)
                        }
                    }
                    MidtransStatusBucket.SUCCESS -> {
                        if (linkedReceipt != null) {
                            FilledTonalButton(
                                onClick = onOpenReceipt,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lihat Struk")
                            }
                        }
                        if (linkedCredit != null) {
                            OutlinedButton(
                                onClick = onOpenCreditDetail,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Detail Kontrak")
                            }
                        }
                    }
                    MidtransStatusBucket.CANCELLED -> {
                        if (linkedCredit != null && linkedCredit.statusEnum() != CreditStatus.PAID_OFF) {
                            FilledTonalButton(
                                onClick = onOpenPayDialog,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Buat Tagihan Baru")
                            }
                        }
                        if (linkedCredit != null) {
                            OutlinedButton(
                                onClick = onOpenCreditDetail,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Detail Kontrak")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveActorLabel(
    tx: MidtransTransaction,
    ownerNamesByAccountId: Map<String, String>
): String {
    val byName = tx.createdByName.trim()
    if (byName.isNotEmpty()) return byName
    val byAcc = tx.createdByAccountId.takeIf { it.isNotBlank() }?.let { ownerNamesByAccountId[it] }
    if (!byAcc.isNullOrBlank()) return byAcc
    val byOwner = tx.ownerAccountId.takeIf { it.isNotBlank() }?.let { ownerNamesByAccountId[it] }
    if (!byOwner.isNullOrBlank()) return byOwner
    return "Super User"
}
