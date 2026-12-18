package com.bukukredit.bukukredit.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.data.model.DailyRemittance
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.model.endOfDayMillis
import com.bukukredit.bukukredit.data.model.startOfDayMillis
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

@Composable
fun DailyRemittanceEntryCard(
    data: LedgerWorkspaceData,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppAppearance.current
    val isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER
    val pendingCount = data.pendingRemittancesCount
    val hasAlert = isSuperUser && pendingCount > 0

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hasAlert) {
                LedgerTokens.DueSoonBg
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenSheet() }
            .testTag("daily_remittance_entry_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (isSuperUser) MaterialTheme.colorScheme.primaryContainer else LedgerTokens.InflowBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (isSuperUser) MaterialTheme.colorScheme.primary else LedgerTokens.InflowGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Setoran Harian",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (pendingCount > 0) {
                                Surface(
                                    color = LedgerTokens.DueSoonAmber,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "$pendingCount Menunggu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isSuperUser) {
                                "Verifikasi & rekap setoran harian dari User dan Kolektor"
                            } else {
                                "Kirim setoran tagihan harian ke Super User"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quick KPI Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSuperUser) {
                    RemittanceMiniStat(
                        label = "Diterima Hari Ini",
                        value = FormatUtils.formatRupiah(data.todayActorVerifiedRemittance),
                        accent = LedgerTokens.InflowGreen,
                        modifier = Modifier.weight(1f)
                    )
                    RemittanceMiniStat(
                        label = "Tagihan Hari Ini",
                        value = FormatUtils.formatRupiah(data.todayActorCollectionAmount),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    RemittanceMiniStat(
                        label = "Tagihan Hari Ini",
                        value = FormatUtils.formatRupiah(data.todayActorCollectionAmount),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RemittanceMiniStat(
                        label = "Sisa Wajib Setor",
                        value = FormatUtils.formatRupiah(data.todayActorRemainingRemittance),
                        accent = if (data.todayActorRemainingRemittance > 0L) LedgerTokens.DueSoonAmber else LedgerTokens.InflowGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Button(
                onClick = onOpenSheet,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_daily_remittance_button")
            ) {
                Icon(
                    imageVector = if (isSuperUser) Icons.Rounded.Verified else Icons.Rounded.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSuperUser) {
                        if (pendingCount > 0) "Verifikasi $pendingCount Setoran Masuk" else "Buka Rekap Setoran Harian"
                    } else {
                        "Setor Harian ke Super User"
                    }
                )
            }
        }
    }
}

@Composable
private fun RemittanceMiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppAppearance.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = cardBorderForAppearance(appearance),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DailyRemittanceDialog(
    data: LedgerWorkspaceData,
    onSubmitRemittance: (
        amountSubmitted: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        proofPhotoBase64: String,
        onDone: () -> Unit
    ) -> Unit,
    onVerifyRemittance: (DailyRemittance) -> Unit,
    onRejectRemittance: (DailyRemittance, String) -> Unit,
    onDeleteRemittance: (DailyRemittance) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appearance = LocalAppAppearance.current
    val isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER
    val isSender = data.currentRole == WorkspaceRole.USER || data.currentRole == WorkspaceRole.COLEKTOR

    // Submission form state (for User & Kolektor)
    var amountText by remember(data.todayActorRemainingRemittance) {
        mutableStateOf(
            if (data.todayActorRemainingRemittance > 0L) data.todayActorRemainingRemittance.toString()
            else ""
        )
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var notesText by remember { mutableStateOf("") }
    var proofPhotoBase64 by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    // Filter state (for Super User)
    var statusFilter by remember { mutableStateOf<RemittanceStatus?>(null) }
    var roleFilter by remember { mutableStateOf<WorkspaceRole?>(null) }
    var regionFilterCode by remember { mutableStateOf<String?>(null) }

    // Dialog sub-states
    var rejectTarget by remember { mutableStateOf<DailyRemittance?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var previewPhotoBase64 by remember { mutableStateOf<String?>(null) }

    val filteredRemittances = remember(data.dailyRemittances, statusFilter, roleFilter, regionFilterCode) {
        data.dailyRemittances.filter { rem ->
            (statusFilter == null || rem.statusEnum() == statusFilter) &&
                (roleFilter == null || rem.senderRoleEnum() == roleFilter) &&
                (regionFilterCode == null ||
                    RegionCatalog.normalizeCode(rem.regionCode).equals(regionFilterCode, ignoreCase = true))
        }
    }

    val now = System.currentTimeMillis()
    val todayStart = startOfDayMillis(now)
    val todayEnd = endOfDayMillis(now)
    val pendingTotalRupiah = remember(data.dailyRemittances) {
        data.dailyRemittances
            .filter { it.statusEnum() == RemittanceStatus.PENDING }
            .sumOf { it.amountSubmitted }
    }
    val verifiedTodayRupiah = remember(data.dailyRemittances) {
        data.dailyRemittances
            .filter {
                it.statusEnum() == RemittanceStatus.VERIFIED &&
                    (it.remittanceDateMillis in todayStart..todayEnd || it.submittedAtMillis in todayStart..todayEnd)
            }
            .sumOf { it.amountSubmitted }
    }

    val isScreenSecure = LocalScreenSecurityEnabled.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
        )
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        MonetPopupContainer(
            cornerRadiusDp = 22.dp,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Setoran Harian",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (RegionCatalog.isAssigned(data.activeRegionCode)) {
                                RegionBadgeChip(
                                    regionCode = data.activeRegionCode,
                                    regions = data.availableRegions,
                                    compact = true
                                )
                            }
                        }
                        Text(
                            text = if (isSuperUser) {
                                "Pantau & verifikasi setoran harian dari User dan Kolektor"
                            } else {
                                "${data.staffSession.displayName.ifBlank { data.currentRole.labelId }} • ${data.currentRole.labelId}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_daily_remittance_dialog")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSender) {
                        // Today's reconciliation card for User / Kolektor
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ),
                                border = cardBorderForAppearance(appearance),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Ringkasan Tagihan Hari Ini (${FormatUtils.formatDate(now)})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        RemittanceMiniStat(
                                            label = "Terkumpul",
                                            value = FormatUtils.formatRupiah(data.todayActorCollectionAmount),
                                            accent = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        RemittanceMiniStat(
                                            label = "Sudah Disetor",
                                            value = FormatUtils.formatRupiah(data.todayActorVerifiedRemittance + data.todayActorPendingRemittance),
                                            accent = LedgerTokens.InflowGreen,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Sisa Wajib Setor Hari Ini",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = FormatUtils.formatRupiah(data.todayActorRemainingRemittance),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = if (data.todayActorRemainingRemittance > 0L) LedgerTokens.DueSoonAmber else LedgerTokens.InflowGreen
                                            )
                                        }
                                        if (data.todayActorRemainingRemittance > 0L) {
                                            FilledTonalButton(
                                                onClick = {
                                                    amountText = data.todayActorRemainingRemittance.toString()
                                                    formError = null
                                                },
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .testTag("fill_remaining_remittance_button")
                                            ) {
                                                Text("Gunakan Sisa")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Submit form card
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                border = cardBorderForAppearance(appearance),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Kirim Setoran ke Super User",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = amountText,
                                        onValueChange = {
                                            amountText = it.filter(Char::isDigit).take(12)
                                            formError = null
                                        },
                                        label = { Text("Nominal Setoran (Rp) *") },
                                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("remittance_amount_input")
                                    )

                                    val parsedAmount = amountText.toLongOrNull() ?: 0L
                                    if (parsedAmount > 0L && data.todayActorCollectionAmount > 0L) {
                                        val projectedDiff = (parsedAmount + data.todayActorVerifiedRemittance + data.todayActorPendingRemittance) - data.todayActorCollectionAmount
                                        val diffText = when {
                                            projectedDiff == 0L -> "Sesuai (Pas dengan total tagihan hari ini)"
                                            projectedDiff > 0L -> "Lebih ${FormatUtils.formatRupiah(projectedDiff)} dari tagihan hari ini"
                                            else -> "Kurang ${FormatUtils.formatRupiah(-projectedDiff)} dari tagihan hari ini"
                                        }
                                        val diffColor = when {
                                            projectedDiff == 0L -> LedgerTokens.InflowGreen
                                            projectedDiff > 0L -> MaterialTheme.colorScheme.primary
                                            else -> LedgerTokens.DueSoonAmber
                                        }
                                        Text(
                                            text = diffText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = diffColor
                                        )
                                    }

                                    Text(
                                        text = "Metode Penyerahan",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val remitMethods = if (data.canUseMidtrans) {
                                            PaymentMethod.entries
                                        } else {
                                            listOf(PaymentMethod.TUNAI, PaymentMethod.TRANSFER, PaymentMethod.QRIS)
                                        }
                                        remitMethods.forEach { method ->
                                            FilterChip(
                                                selected = selectedMethod == method,
                                                onClick = { selectedMethod = method },
                                                label = { Text(method.labelId) },
                                                modifier = Modifier.testTag("remittance_method_${method.name.lowercase()}")
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = notesText,
                                        onValueChange = { notesText = it.take(300) },
                                        label = { Text("Catatan Setoran (Opsional)") },
                                        placeholder = { Text("Misal: Setoran tunai rute pagi, selisih bensin, dll.") },
                                        minLines = 2,
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("remittance_notes_input")
                                    )

                                    StandalonePhotoPickerCard(
                                        title = "Foto Bukti Setoran / Transfer (Opsional)",
                                        icon = Icons.Rounded.Image,
                                        base64 = proofPhotoBase64,
                                        testTagPrefix = "remittance_proof",
                                        maxDimensionPx = 800,
                                        maxBase64Chars = 260_000,
                                        onPhotoChanged = { proofPhotoBase64 = it }
                                    )

                                    if (!formError.isNullOrBlank()) {
                                        Text(
                                            text = formError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val amount = amountText.toLongOrNull() ?: 0L
                                            if (amount <= 0L) {
                                                formError = "Masukkan nominal setoran yang valid (> Rp 0)."
                                            } else {
                                                onSubmitRemittance(
                                                    amount,
                                                    selectedMethod,
                                                    notesText.trim(),
                                                    proofPhotoBase64
                                                ) {
                                                    amountText = ""
                                                    notesText = ""
                                                    proofPhotoBase64 = ""
                                                    formError = null
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("submit_daily_remittance_button")
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Kirim Setoran Harian")
                                    }
                                }
                            }
                        }
                    } else {
                        // Super User KPI & Filters
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RemittanceMiniStat(
                                        label = "Menunggu (${data.pendingRemittancesCount})",
                                        value = FormatUtils.formatRupiah(pendingTotalRupiah),
                                        accent = LedgerTokens.DueSoonAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    RemittanceMiniStat(
                                        label = "Diterima Hari Ini",
                                        value = FormatUtils.formatRupiah(verifiedTodayRupiah),
                                        accent = LedgerTokens.InflowGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Status Filter
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = statusFilter == null,
                                        onClick = { statusFilter = null },
                                        label = { Text("Semua Status") }
                                    )
                                    RemittanceStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = statusFilter == st,
                                            onClick = { statusFilter = st },
                                            label = { Text(st.labelId) }
                                        )
                                    }
                                }

                                // Role + Wilayah Filter
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = roleFilter == null,
                                        onClick = { roleFilter = null },
                                        label = { Text("User & Kolektor") }
                                    )
                                    FilterChip(
                                        selected = roleFilter == WorkspaceRole.USER,
                                        onClick = { roleFilter = WorkspaceRole.USER },
                                        label = { Text("User") }
                                    )
                                    FilterChip(
                                        selected = roleFilter == WorkspaceRole.COLEKTOR,
                                        onClick = { roleFilter = WorkspaceRole.COLEKTOR },
                                        label = { Text("Kolektor") }
                                    )
                                    data.availableRegions.forEach { reg ->
                                        val code = reg.effectiveCode()
                                        FilterChip(
                                            selected = regionFilterCode != null && regionFilterCode.equals(code, ignoreCase = true),
                                            onClick = {
                                                regionFilterCode = if (regionFilterCode != null && regionFilterCode.equals(code, ignoreCase = true)) null else code
                                            },
                                            label = { Text(reg.displayShortLabel()) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section Title
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSuperUser) {
                                    "Daftar Setoran Masuk (${filteredRemittances.size})"
                                } else {
                                    "Riwayat Setoran (${filteredRemittances.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (filteredRemittances.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = cardBorderForAppearance(appearance),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isSuperUser) {
                                        "Belum ada setoran harian yang cocok dengan filter."
                                    } else {
                                        "Belum ada riwayat setoran harian. Kirim setoran pertama Anda di atas."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredRemittances, key = { it.id }) { rem ->
                            DailyRemittanceRowCard(
                                remittance = rem,
                                availableRegions = data.availableRegions,
                                isSuperUser = isSuperUser,
                                canCancelOwn = !isSuperUser &&
                                    rem.senderAccountId == data.staffSession.staffAccountId &&
                                    rem.statusEnum() == RemittanceStatus.PENDING,
                                onVerify = { onVerifyRemittance(rem) },
                                onRejectClick = {
                                    rejectTarget = rem
                                    rejectReason = ""
                                },
                                onDelete = { onDeleteRemittance(rem) },
                                onPreviewPhoto = { previewPhotoBase64 = rem.proofPhotoBase64 },
                                onShareProof = {
                                    val shareText = buildString {
                                        appendLine("=== BUKTI SETORAN HARIAN ===")
                                        appendLine("Toko: ${data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"}")
                                        appendLine("Pengirim: ${rem.senderName} (${rem.senderRoleEnum().labelId})")
                                        if (RegionCatalog.isAssigned(rem.regionCode)) {
                                            appendLine("Wilayah: ${RegionCatalog.labelForCode(data.availableRegions, rem.regionCode)}")
                                        }
                                        appendLine("Tanggal: ${FormatUtils.formatDateTime(rem.submittedAtMillis)}")
                                        appendLine("Tagihan Tercatat: ${FormatUtils.formatRupiah(rem.expectedCollectionAmount)}")
                                        appendLine("Nominal Setoran: ${FormatUtils.formatRupiah(rem.amountSubmitted)}")
                                        appendLine("Metode: ${rem.paymentMethodEnum().labelId}")
                                        appendLine("Status: ${rem.statusEnum().labelId}")
                                        if (rem.verifiedByName.isNotBlank()) {
                                            appendLine("Diverifikasi oleh: ${rem.verifiedByName}")
                                        }
                                        if (rem.notes.isNotBlank()) {
                                            appendLine("Catatan: ${rem.notes}")
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan Bukti Setoran"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Rejection reason dialog
    val activeRejectTarget = rejectTarget
    if (activeRejectTarget != null) {
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Tolak Setoran Harian") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Setoran dari ${activeRejectTarget.senderName} sebesar ${FormatUtils.formatRupiah(activeRejectTarget.amountSubmitted)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it.take(300) },
                        label = { Text("Alasan Penolakan *") },
                        placeholder = { Text("Contoh: Uang tunai kurang Rp 50.000 / bukti transfer buram") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remittance_reject_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onRejectRemittance(activeRejectTarget, rejectReason.trim())
                        rejectTarget = null
                    },
                    modifier = Modifier.testTag("confirm_reject_remittance_button")
                ) {
                    Text("Tolak Setoran")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Batal") }
            }
        )
    }

    // Full-screen Proof Photo Preview Dialog
    val activePhoto = previewPhotoBase64
    if (!activePhoto.isNullOrBlank()) {
        val bmp = rememberDecodedImageBitmap(activePhoto)
        AlertDialog(
            onDismissRequest = { previewPhotoBase64 = null },
            title = { Text("Foto Bukti Setoran") },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Foto bukti setoran",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("Foto tidak dapat ditampilkan.")
                }
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoBase64 = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun DailyRemittanceRowCard(
    remittance: DailyRemittance,
    availableRegions: List<RegionItem>,
    isSuperUser: Boolean,
    canCancelOwn: Boolean,
    onVerify: () -> Unit,
    onRejectClick: () -> Unit,
    onDelete: () -> Unit,
    onPreviewPhoto: () -> Unit,
    onShareProof: () -> Unit
) {
    val status = remittance.statusEnum()
    val (statusBg, statusFg, statusIcon) = when (status) {
        RemittanceStatus.PENDING -> Triple(LedgerTokens.DueSoonBg, LedgerTokens.DueSoonAmber, Icons.Rounded.HourglassTop)
        RemittanceStatus.VERIFIED -> Triple(LedgerTokens.InflowBg, LedgerTokens.InflowGreen, Icons.Rounded.CheckCircle)
        RemittanceStatus.REJECTED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            Icons.Rounded.Cancel
        )
    }

    val diff = remittance.differenceAmount
    val diffLabel = when {
        remittance.expectedCollectionAmount <= 0L -> null
        diff == 0L -> "Pas dengan tagihan"
        diff > 0L -> "Lebih ${FormatUtils.formatRupiah(diff)}"
        else -> "Kurang ${FormatUtils.formatRupiah(-diff)}"
    }
    val diffColor = when {
        diff == 0L -> LedgerTokens.InflowGreen
        diff > 0L -> MaterialTheme.colorScheme.primary
        else -> LedgerTokens.OutflowRed
    }

    val appearance = LocalAppAppearance.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = remittance.senderName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        RoleBadgePill(role = remittance.senderRoleEnum())
                        if (RegionCatalog.isAssigned(remittance.regionCode)) {
                            RegionBadgeChip(
                                regionCode = remittance.regionCode,
                                regions = availableRegions,
                                compact = true
                            )
                        }
                    }
                    Text(
                        text = "${FormatUtils.formatDateTime(remittance.submittedAtMillis)} • ${remittance.paymentMethodEnum().labelId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(999.dp)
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
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = status.labelId,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusFg
                        )
                    }
                }
            }

            // Amounts reconciliation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Nominal Disetor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(remittance.amountSubmitted),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Tagihan Tercatat: ${FormatUtils.formatRupiah(remittance.expectedCollectionAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (diffLabel != null) {
                        Text(
                            text = diffLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = diffColor
                        )
                    }
                }
            }

            if (remittance.notes.isNotBlank()) {
                Text(
                    text = "Catatan: ${remittance.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (status == RemittanceStatus.VERIFIED && remittance.verifiedByName.isNotBlank()) {
                Text(
                    text = "Diterima oleh ${remittance.verifiedByName} • ${FormatUtils.formatDateTime(remittance.verifiedAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LedgerTokens.InflowGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (status == RemittanceStatus.REJECTED && remittance.rejectionNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alasan ditolak: ${remittance.rejectionNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (remittance.proofPhotoBase64.isNotBlank()) {
                    OutlinedButton(
                        onClick = onPreviewPhoto,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bukti Foto", style = MaterialTheme.typography.labelMedium)
                    }
                }

                IconButton(
                    onClick = onShareProof,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Bagikan Bukti Setoran",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isSuperUser && status == RemittanceStatus.PENDING) {
                    OutlinedButton(
                        onClick = onRejectClick,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("reject_remittance_${remittance.id}")
                    ) {
                        Text("Tolak", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = onVerify,
                        colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.InflowGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("verify_remittance_${remittance.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Terima")
                    }
                } else if (isSuperUser || canCancelOwn) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isSuperUser) "Hapus Setoran" else "Batalkan Setoran",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
