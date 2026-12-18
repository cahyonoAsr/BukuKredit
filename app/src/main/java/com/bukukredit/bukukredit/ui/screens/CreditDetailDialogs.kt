package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import com.bukukredit.bukukredit.ui.theme.MonetDatePickerDialog as DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.bukukredit.bukukredit.data.model.MidtransChannel
import com.bukukredit.bukukredit.data.model.MidtransTransaction
import com.bukukredit.bukukredit.data.model.MidtransTransactionStatus
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bukukredit.bukukredit.service.AdaptiveBatteryProfile
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.MidtransPaymentService
import com.bukukredit.bukukredit.util.CustomerPaymentCodeUtils
import com.bukukredit.bukukredit.util.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.util.MidtransFeeCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.ScheduleItemStatus
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.data.model.computeNextDueDateMillis
import com.bukukredit.bukukredit.data.model.generateInstallmentSchedule
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayInstallmentDialog(
    credit: CreditContract,
    workspaceId: String = "",
    canUseMidtrans: Boolean = false,
    customerPaymentCode: String = "",
    customerFixedVaNumber: String = "",
    customerFixedVaChannel: String = "",
    customerFixedQrPayload: String = "",
    midtransTransactions: List<MidtransTransaction> = emptyList(),
    isOnline: Boolean = true,
    isMidtransMutating: Boolean = false,
    initialAmount: Long? = null,
    initialMethod: PaymentMethod? = null,
    initialNotes: String = "",
    openedByVoiceAi: Boolean = false,
    onOpenDetail: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, method: PaymentMethod, notes: String) -> Unit,
    onCreateMidtransCharge: (
        amount: Long,
        method: PaymentMethod,
        channel: MidtransChannel,
        notes: String,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onRefreshMidtransStatus: (
        tx: MidtransTransaction,
        silentIfPending: Boolean,
        onFeedback: (String?) -> Unit
    ) -> Unit = { _, _, _ -> },
    onCancelMidtransCharge: (tx: MidtransTransaction) -> Unit = {},
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isHutang = credit.isHutang()
    val defaultDue = credit.installmentAmount.coerceAtMost(credit.remainingBalance)
    val effectiveInitialAmount = initialAmount
        ?.takeIf { it > 0L }
        ?: defaultDue
    var amountText by remember(credit.id, initialAmount) { mutableStateOf(effectiveInitialAmount.toString()) }
    val availableMethods = remember(canUseMidtrans) {
        if (canUseMidtrans) PaymentMethod.entries
        else listOf(PaymentMethod.TUNAI, PaymentMethod.TRANSFER, PaymentMethod.QRIS)
    }
    var method by remember(credit.id, initialMethod, canUseMidtrans) {
        val requested = initialMethod ?: PaymentMethod.TUNAI
        mutableStateOf(
            if (!canUseMidtrans && requested == PaymentMethod.VA) PaymentMethod.TRANSFER
            else requested
        )
    }
    val preferredInitialBank = remember(credit.id, customerFixedVaChannel, customerFixedVaNumber) {
        if (CustomerPaymentCodeUtils.hasRealMidtransVa(customerFixedVaNumber) && customerFixedVaChannel.isNotBlank()) {
            val ch = MidtransChannel.fromRaw(customerFixedVaChannel)
            if (ch == MidtransChannel.QRIS) MidtransChannel.PERMATA else ch
        } else {
            // Permata VA works from ALL Indonesian m-Banking apps (BCA, BRI, BNI, Mandiri, SeaBank, etc.)
            MidtransChannel.PERMATA
        }
    }
    var selectedChannel by remember(credit.id, preferredInitialBank) { mutableStateOf(preferredInitialBank) }
    var notes by remember(credit.id, initialNotes) { mutableStateOf(initialNotes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var inAppCheckoutTx by remember { mutableStateOf<MidtransTransaction?>(null) }
    var autoRequestedKey by remember(credit.id) { mutableStateOf<String?>(null) }

    val resolvedPayCode = remember(workspaceId, credit.userId, credit.customerId, credit.appMode, customerPaymentCode) {
        CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
            workspaceId = workspaceId.ifBlank { credit.userId },
            customerId = credit.customerId,
            appMode = credit.appModeEnum(),
            existingCode = customerPaymentCode
        )
    }
    val resolvedFixedVa = remember(workspaceId, credit.userId, credit.customerId, credit.appMode, customerFixedVaNumber) {
        CustomerPaymentCodeUtils.resolveCustomerFixedVaNumber(
            workspaceId = workspaceId.ifBlank { credit.userId },
            customerId = credit.customerId,
            appMode = credit.appModeEnum(),
            existingFixedVa = customerFixedVaNumber
        )
    }

    val activeMidtransTx = remember(midtransTransactions, credit.id, credit.customerId, resolvedPayCode, method) {
        val now = System.currentTimeMillis()
        val wantQr = method == PaymentMethod.QRIS
        val candidates = midtransTransactions
            .filter { tx ->
                tx.creditId == credit.id &&
                    tx.customerId == credit.customerId &&
                    tx.customerPaymentCode == resolvedPayCode &&
                    !tx.settledRecorded &&
                    !tx.statusEnum().isPaid() &&
                    !tx.isLegacySimulatedTestTx() &&
                    (!tx.statusEnum().isPending() || tx.isValidRealPending(now))
            }
        val methodMatched = candidates.filter { tx ->
            val isQrTx = tx.channelEnum() == MidtransChannel.QRIS || tx.paymentMethodEnum() == PaymentMethod.QRIS
            isQrTx == wantQr
        }
        methodMatched.maxByOrNull { it.createdAtMillis }
    }

    // Track last active pending order so if it transitions to SETTLEMENT/CAPTURE, dialog closes cleanly for ReceiptBottomSheet
    var trackedPendingOrderId by remember(credit.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(activeMidtransTx?.orderId, activeMidtransTx?.status) {
        val current = activeMidtransTx
        if (current != null && current.isValidRealPending()) {
            trackedPendingOrderId = current.orderId
            errorMsg = null
        }
    }
    val settledTrackedTx = remember(midtransTransactions, trackedPendingOrderId) {
        val oid = trackedPendingOrderId ?: return@remember false
        midtransTransactions.any { it.orderId == oid && (it.settledRecorded || it.statusEnum().isPaid()) }
    }
    LaunchedEffect(settledTrackedTx) {
        if (settledTrackedTx) {
            onDismiss()
        }
    }

    // Lifecycle-aware Midtrans auto-poll with progressive backoff (pauses automatically when backgrounded)
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPendingTx = activeMidtransTx?.takeIf { it.isValidRealPending() }
    LaunchedEffect(canUseMidtrans, currentPendingTx?.orderId, currentPendingTx?.status, method, isOnline, lifecycleOwner) {
        if (canUseMidtrans &&
            method != PaymentMethod.TUNAI &&
            currentPendingTx != null &&
            isOnline &&
            MidtransPaymentService.isConfigured()
        ) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var pollCount = 0
                val maxPolls = 40
                while (pollCount < maxPolls) {
                    val exp = currentPendingTx.expiryMillis
                    if (exp > 0L && System.currentTimeMillis() > exp) break
                    val isDeepEco = AppIntelligenceGuardian.snapshot.value.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO
                    val waitMs = when {
                        isDeepEco -> 15_000L
                        pollCount < 6 -> 5_000L
                        pollCount < 16 -> 10_000L
                        else -> 15_000L
                    }
                    delay(waitMs)
                    pollCount++
                    onRefreshMidtransStatus(currentPendingTx, true) {}
                }
            }
        }
    }

    // Auto-generate real Bank VA or QRIS directly inside the popup when user selects VA or QR / QRIS
    LaunchedEffect(canUseMidtrans, method, selectedChannel, isOnline, currentPendingTx?.orderId) {
        if (!canUseMidtrans || !isOnline || isMidtransMutating) return@LaunchedEffect
        if (method != PaymentMethod.VA && method != PaymentMethod.QRIS) return@LaunchedEffect
        if (currentPendingTx != null) return@LaunchedEffect
        if (MidtransPaymentService.configurationWarningMessage() != null) return@LaunchedEffect
        val amt = amountText.toLongOrNull() ?: 0L
        if (amt < 1000L) return@LaunchedEffect
        val ch = if (method == PaymentMethod.QRIS) MidtransChannel.QRIS else selectedChannel
        val key = "${credit.id}|${method.name}|${ch.code}"
        if (autoRequestedKey == key) return@LaunchedEffect
        autoRequestedKey = key
        errorMsg = null
        onCreateMidtransCharge(amt, method, ch, notes) { err ->
            errorMsg = err
        }
    }

    inAppCheckoutTx?.let { snapTx ->
        MidtransInAppCheckoutDialog(
            checkoutUrl = snapTx.qrUrl,
            customerName = credit.customerName,
            onFinishedOrClosed = {
                inAppCheckoutTx = null
                onRefreshMidtransStatus(snapTx, false) { msg ->
                    if (!msg.isNullOrBlank()) errorMsg = msg
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isHutang) "Catat Pembayaran Angsuran Hutang" else "Catat Pembayaran Cicilan")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (openedByVoiceAi) {
                    Surface(
                        color = LedgerTokens.InflowBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Dibuka otomatis oleh Asisten Suara AI Bayar (Offline)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LedgerTokens.InflowGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    text = "${credit.customerName} — ${credit.productName}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (isHutang) {
                        "Angsuran ke-${credit.paidInstallments + 1} dari ${credit.totalInstallments} • Sisa Hutang ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    } else {
                        "Cicilan ke-${credit.paidInstallments + 1} dari ${credit.totalInstallments} • Sisa ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter(Char::isDigit)
                        errorMsg = null
                    },
                    label = {
                        Text(
                            if (canUseMidtrans && method != PaymentMethod.TUNAI) {
                                "Nominal Bersih Anda Terima (Rp)"
                            } else {
                                "Nominal Dibayar (Rp)"
                            }
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pay_amount_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        amountText = defaultDue.toString()
                        errorMsg = null
                    }) {
                        Text(if (isHutang) "1x Angsuran" else "1x Cicilan")
                    }
                    TextButton(onClick = {
                        amountText = credit.remainingBalance.toString()
                        errorMsg = null
                    }) {
                        Text("Lunasi Semua")
                    }
                }

                Text("Metode Pembayaran", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableMethods.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = {
                                method = m
                                errorMsg = null
                                if (m == PaymentMethod.QRIS) {
                                    selectedChannel = MidtransChannel.QRIS
                                } else if (selectedChannel == MidtransChannel.QRIS) {
                                    selectedChannel = preferredInitialBank
                                }
                            },
                            label = { Text(m.labelId) },
                            modifier = Modifier.testTag("pay_method_${m.name.lowercase()}")
                        )
                    }
                }

                // Isolated per-customer Permanent Payment Code + Real Midtrans Live Payment Section
                if (canUseMidtrans && method != PaymentMethod.TUNAI) {
                    val hasRealFixedVa = CustomerPaymentCodeUtils.hasRealMidtransVa(resolvedFixedVa)
                    val configured = MidtransPaymentService.isConfigured()
                    val isProdEnv = MidtransPaymentService.isProduction()
                    Surface(
                        color = when {
                            !configured -> LedgerTokens.OutflowBg
                            isProdEnv -> LedgerTokens.InflowBg
                            else -> LedgerTokens.DueSoonBg
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                !configured -> LedgerTokens.OutflowRed.copy(alpha = 0.35f)
                                isProdEnv -> LedgerTokens.InflowGreen.copy(alpha = 0.35f)
                                else -> LedgerTokens.DueSoonAmber.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                !configured -> "Midtrans Belum Aktif • Atur MIDTRANS_SERVER_KEY di Secrets AI Studio"
                                isProdEnv -> "Midtrans Production • Transaksi Nyata (VA, Transfer, QRIS)"
                                else -> "Midtrans Sandbox • Mode Uji Coba (Gunakan kunci Mid-server-... untuk transaksi nyata)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                !configured -> LedgerTokens.OutflowRed
                                isProdEnv -> LedgerTokens.InflowGreen
                                else -> LedgerTokens.DueSoonAmber
                            },
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("midtrans_env_status_banner")
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kode Bayar Tetap Pelanggan (Terpisah)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = resolvedPayCode,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("pay_dialog_isolated_code")
                                    )
                                    Text(
                                        text = "Tetap sejak awal pengajuan • Khusus ${credit.customerName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(resolvedPayCode))
                                        Toast.makeText(context, "Kode bayar $resolvedPayCode disalin", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pay_dialog_copy_code_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Salin kode bayar pelanggan",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (method == PaymentMethod.VA || method == PaymentMethod.TRANSFER) {
                                if (hasRealFixedVa) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Nomor VA Tetap Midtrans",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = resolvedFixedVa,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.testTag("pay_dialog_fixed_va_text")
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboardManager.setText(AnnotatedString(resolvedFixedVa))
                                                    Toast.makeText(context, "Nomor VA tetap disalin", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("pay_dialog_copy_fixed_va_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Salin nomor VA tetap",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Nomor VA permanen Midtrans akan otomatis dibuat & terkunci untuk ${credit.customerName} saat tagihan VA pertama dibuat.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    val activePending = activeMidtransTx?.takeIf { it.isValidRealPending() }
                    val activeTerminalFailure = activeMidtransTx?.takeIf { it.statusEnum().isTerminalFailure() }

                    // Official Midtrans Gross-Up Breakdown Card (never shown for Tunai)
                    val previewNet = amountText.toLongOrNull() ?: 0L
                    val previewChannel = if (method == PaymentMethod.QRIS) MidtransChannel.QRIS else selectedChannel
                    val feeBreakdown = remember(previewNet, method, previewChannel) {
                        MidtransFeeCalculator.calculate(
                            netAmount = previewNet,
                            paymentMethod = method,
                            channel = previewChannel
                        )
                    }
                    if (previewNet >= 1000L && feeBreakdown.hasFee) {
                        Surface(
                            color = LedgerTokens.InflowBg.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("midtrans_grossup_breakdown_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Rincian Gross-Up Midtrans (Anda Terima Bersih)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LedgerTokens.InflowGreen
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isHutang) "Angsuran Bersih (Anda Terima)" else "Cicilan Bersih (Anda Terima)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = FormatUtils.formatRupiah(feeBreakdown.netAmount),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTokens.InflowGreen
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Biaya Admin Midtrans",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = feeBreakdown.feeDetailLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "+ ${FormatUtils.formatRupiah(feeBreakdown.totalFeeAmount)}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = LedgerTokens.InflowGreen.copy(alpha = 0.25f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total Bayar Pelanggan",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = FormatUtils.formatRupiah(feeBreakdown.grossAmount),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("midtrans_grossup_total_text")
                                    )
                                }
                                Text(
                                    text = feeBreakdown.formulaLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (activePending != null) {
                        val txChannel = activePending.channelEnum()
                        val pendingNet = activePending.resolvedNetAmount()
                        val pendingFee = activePending.resolvedAdminFeeAmount()
                        val isSnapLink = MidtransPaymentService.isSnapCheckoutUrl(activePending.qrUrl)
                        val hasDirectVa = activePending.vaNumber.isNotBlank() ||
                            (activePending.billerCode.isNotBlank() && activePending.billKey.isNotBlank())
                        val validEmvQris = activePending.qrString.takeIf {
                            CustomerPaymentCodeUtils.isValidEmvQrisPayload(it)
                        }.orEmpty()
                        val hasDirectQrUrl = !isSnapLink && activePending.qrUrl.isNotBlank()
                        val hasDirectQris = validEmvQris.isNotBlank() || hasDirectQrUrl

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            hasDirectVa -> "Nomor Virtual Account • ${txChannel.label}"
                                            hasDirectQris -> "QRIS Pembayaran • Midtrans Resmi"
                                            method == PaymentMethod.QRIS -> "QRIS Pembayaran • Midtrans"
                                            else -> "Virtual Account Bank • Midtrans"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = LedgerTokens.DueSoonBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = activePending.statusEnum().labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LedgerTokens.DueSoonAmber,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Total Bayar: ${FormatUtils.formatRupiah(activePending.grossAmount)}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        if (pendingFee > 0L) {
                                            Text(
                                                text = "Anda terima bersih ${FormatUtils.formatRupiah(pendingNet)} (+Biaya Midtrans ${FormatUtils.formatRupiah(pendingFee)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = LedgerTokens.InflowGreen
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(activePending.grossAmount.toString()))
                                            Toast.makeText(context, "Total bayar ${activePending.grossAmount} disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("copy_midtrans_amount_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Salin total bayar tagihan",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                val editedAmt = amountText.toLongOrNull() ?: 0L
                                if (editedAmt >= 1000L && editedAmt != pendingNet) {
                                    OutlinedButton(
                                        enabled = !isMidtransMutating && isOnline,
                                        onClick = {
                                            errorMsg = null
                                            autoRequestedKey = null
                                            onCancelMidtransCharge(activePending)
                                            val ch = if (method == PaymentMethod.QRIS) MidtransChannel.QRIS else selectedChannel
                                            onCreateMidtransCharge(editedAmt, method, ch, notes) { err ->
                                                errorMsg = err
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("midtrans_update_amount_button")
                                    ) {
                                        Text("Perbarui Kode Bayar (Bersih ${FormatUtils.formatRupiah(editedAmt)})")
                                    }
                                }

                                if (activePending.grossAmount < 10_000L && txChannel != MidtransChannel.QRIS && method != PaymentMethod.QRIS) {
                                    Surface(
                                        color = LedgerTokens.DueSoonBg,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Info m-Banking: Sebagian besar bank (BCA/BRI/BNI/Mandiri) mensyaratkan minimal transfer VA Rp 10.000. Untuk di bawah Rp 10.000 gunakan metode QR / QRIS.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LedgerTokens.DueSoonAmber,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }

                                // 1. Direct Bank Virtual Account / Mandiri Bill directly inside the popup
                                if (activePending.billerCode.isNotBlank() && activePending.billKey.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = MidtransPaymentService.bankCodeLabel(MidtransChannel.MANDIRI),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Kode Perusahaan (Biller Code): ${activePending.billerCode}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text("Kode Bayar (Bill Key):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = activePending.billKey,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("midtrans_va_number_text")
                                            )
                                            Button(
                                                onClick = {
                                                    val clip = activePending.billKey.filter { it.isDigit() }.ifBlank { activePending.billKey }
                                                    clipboardManager.setText(AnnotatedString(clip))
                                                    Toast.makeText(context, "Kode Bayar Mandiri $clip disalin", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("copy_midtrans_va_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Salin Kode Bayar Mandiri")
                                            }
                                        }
                                    }
                                    Text(
                                        text = MidtransPaymentService.mBankingTransferSteps(MidtransChannel.MANDIRI),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (activePending.vaNumber.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = MidtransPaymentService.bankCodeLabel(txChannel),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = activePending.vaNumber,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("midtrans_va_number_text")
                                            )
                                            Button(
                                                onClick = {
                                                    val cleanVa = activePending.vaNumber.filter { it.isDigit() }.ifBlank { activePending.vaNumber }
                                                    clipboardManager.setText(AnnotatedString(cleanVa))
                                                    Toast.makeText(context, "Nomor VA $cleanVa disalin — siap tempel di m-Banking", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("copy_midtrans_va_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Salin Nomor Virtual Account")
                                            }
                                        }
                                    }
                                    Text(
                                        text = MidtransPaymentService.mBankingTransferSteps(txChannel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // 2. Genuine Payment QRIS directly inside the popup (NEVER encode a web link as a QR code!)
                                val generatedQrBmp = remember(validEmvQris) {
                                    if (validEmvQris.isNotBlank()) {
                                        CustomerPaymentCodeUtils.generateQrImageBitmap(validEmvQris, 560)
                                    } else null
                                }
                                var downloadedQrBmp by remember(activePending.qrUrl) { mutableStateOf<ImageBitmap?>(null) }
                                var isLoadingQrImg by remember(activePending.qrUrl) { mutableStateOf(false) }
                                LaunchedEffect(activePending.qrUrl, generatedQrBmp, isSnapLink) {
                                    if (generatedQrBmp == null && hasDirectQrUrl) {
                                        isLoadingQrImg = true
                                        downloadedQrBmp = MidtransPaymentService.fetchQrImageBitmap(activePending.qrUrl)
                                        isLoadingQrImg = false
                                    } else {
                                        isLoadingQrImg = false
                                    }
                                }
                                val displayQrBmp = generatedQrBmp ?: downloadedQrBmp
                                if (isLoadingQrImg) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Memuat gambar QRIS Pembayaran...", style = MaterialTheme.typography.bodySmall)
                                    }
                                } else if (displayQrBmp != null && hasDirectQris) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Text(
                                                text = "QRIS PEMBAYARAN RESMI",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF1B1B1F)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Image(
                                                bitmap = displayQrBmp,
                                                contentDescription = "QRIS Pembayaran ${credit.customerName}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(220.dp)
                                                    .testTag("midtrans_qris_bitmap")
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = FormatUtils.formatRupiah(activePending.grossAmount),
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color(0xFF1B1B1F)
                                            )
                                        }
                                    }
                                    Text(
                                        text = MidtransPaymentService.mBankingTransferSteps(MidtransChannel.QRIS),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (hasDirectQrUrl && displayQrBmp == null) {
                                    Text(
                                        text = "Gambar QRIS sedang dimuat dari server Midtrans. Ketuk 'Cek Status Bayar' atau 'Ganti Bank / Buat Ulang' bila belum tampil.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LedgerTokens.DueSoonAmber
                                    )
                                }

                                // 3. If Midtrans merchant only supports Snap (no direct VA/QRIS yet),
                                // embed Snap directly inside this popup (never show a QR link or leave the app!)
                                val safeCheckoutUrl = MidtransPaymentService.validateTrustedCheckoutUrl(activePending.qrUrl)
                                if (safeCheckoutUrl != null && isSnapLink && !hasDirectVa && !hasDirectQris && inAppCheckoutTx == null) {
                                    InlineMidtransSnapCard(
                                        checkoutUrl = safeCheckoutUrl,
                                        isQrisMode = method == PaymentMethod.QRIS || txChannel == MidtransChannel.QRIS,
                                        onPollForPaymentCode = {
                                            onRefreshMidtransStatus(activePending, true) {}
                                        },
                                        onExpandFullscreen = {
                                            inAppCheckoutTx = activePending
                                        },
                                        onFinishedCallback = {
                                            onRefreshMidtransStatus(activePending, false) { msg ->
                                                if (!msg.isNullOrBlank()) errorMsg = msg
                                            }
                                        }
                                    )
                                }

                                Text(
                                    text = buildString {
                                        append("Order: ${activePending.orderId}")
                                        if (activePending.expiryMillis > 0L) {
                                            append(" • Batas: ${FormatUtils.formatDateTime(activePending.expiryMillis)}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalButton(
                                        enabled = !isMidtransMutating && isOnline,
                                        onClick = {
                                            errorMsg = null
                                            onRefreshMidtransStatus(activePending, false) { msg ->
                                                if (!msg.isNullOrBlank()) errorMsg = msg
                                            }
                                        },
                                        modifier = Modifier.testTag("midtrans_check_status_button")
                                    ) {
                                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isMidtransMutating) "Mengecek..." else "Cek Status Bayar")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val shareText = buildString {
                                                appendLine("Tagihan ${if (isHutang) "Angsuran Hutang" else "Cicilan"} Buku Kredit")
                                                appendLine("Pelanggan: ${credit.customerName}")
                                                appendLine("Kode Bayar Pelanggan: $resolvedPayCode")
                                                appendLine("Barang/Paket: ${credit.productName}")
                                                if (pendingFee > 0L) {
                                                    appendLine("${if (isHutang) "Angsuran" else "Cicilan"}: ${FormatUtils.formatRupiah(pendingNet)}")
                                                    appendLine("Biaya Admin Midtrans: ${FormatUtils.formatRupiah(pendingFee)}")
                                                    appendLine("Total Transfer (Persis): ${FormatUtils.formatRupiah(activePending.grossAmount)}")
                                                } else {
                                                    appendLine("Nominal: ${FormatUtils.formatRupiah(activePending.grossAmount)}")
                                                }
                                                appendLine("Kanal: ${MidtransPaymentService.bankCodeLabel(txChannel)}")
                                                when {
                                                    activePending.billerCode.isNotBlank() && activePending.billKey.isNotBlank() -> {
                                                        appendLine("Biller Code Mandiri: ${activePending.billerCode}")
                                                        appendLine("Bill Key Mandiri: ${activePending.billKey}")
                                                    }
                                                    activePending.vaNumber.isNotBlank() -> {
                                                        appendLine("No. Virtual Account: ${activePending.vaNumber}")
                                                    }
                                                }
                                                appendLine(MidtransPaymentService.mBankingTransferSteps(txChannel))
                                                append("Ref Midtrans: ${activePending.orderId}")
                                            }
                                            runCatching {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Kode Bayar Pelanggan"))
                                            }.onFailure {
                                                clipboardManager.setText(AnnotatedString(shareText))
                                                onMessage("Instruksi pembayaran disalin ke clipboard")
                                            }
                                        },
                                        modifier = Modifier.testTag("midtrans_share_wa_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Bagikan")
                                    }
                                    TextButton(
                                        enabled = !isMidtransMutating,
                                        onClick = {
                                            errorMsg = null
                                            // Keep autoRequestedKey set so user can pick a different bank before creating
                                            val ch = if (method == PaymentMethod.QRIS) MidtransChannel.QRIS else selectedChannel
                                            autoRequestedKey = "${credit.id}|${method.name}|${ch.code}"
                                            onCancelMidtransCharge(activePending)
                                        },
                                        modifier = Modifier.testTag("midtrans_reset_charge_button")
                                    ) {
                                        Text(if (method == PaymentMethod.QRIS) "Buat Ulang QRIS" else "Ganti Bank / Buat Ulang")
                                    }
                                }
                            }
                        }
                    } else {
                        if (activeTerminalFailure != null) {
                            Surface(
                                color = LedgerTokens.OutflowBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Transaksi sebelumnya (${activeTerminalFailure.orderId}) berstatus ${activeTerminalFailure.statusEnum().labelId}. Silakan buat kode bayar baru.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LedgerTokens.OutflowRed,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (method == PaymentMethod.TRANSFER || method == PaymentMethod.VA) {
                            Text("Pilih Bank / Kanal Midtrans", style = MaterialTheme.typography.labelMedium)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MidtransChannel.bankTransferChannels.forEach { ch ->
                                    FilterChip(
                                        selected = selectedChannel == ch,
                                        onClick = { selectedChannel = ch },
                                        label = { Text(ch.label.removePrefix("Mandiri ").replace(" VA", "")) },
                                        modifier = Modifier.testTag("midtrans_channel_${ch.code}")
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = "QRIS Resmi Midtrans (${credit.customerName})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = "Tekan tombol di bawah untuk membuat QRIS resmi sesuai nominal tagihan. QRIS yang muncul langsung dapat dipindai GoPay, OVO, DANA, ShopeePay, dan semua m-Banking.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        val configWarn = MidtransPaymentService.configurationWarningMessage()
                        if (!isOnline) {
                            Text(
                                text = "Mode offline: hubungkan internet untuk membuat kode bayar Midtrans, atau klik 'Catat Manual' di bawah.",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedgerTokens.DueSoonAmber
                            )
                        } else if (configWarn != null) {
                            Text(
                                text = configWarn,
                                style = MaterialTheme.typography.labelSmall,
                                color = LedgerTokens.OutflowRed
                            )
                        }

                        val enteredAmount = amountText.toLongOrNull() ?: 0L
                        if (method != PaymentMethod.QRIS && enteredAmount in 1L..9_999L) {
                            Surface(
                                color = LedgerTokens.DueSoonBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Catatan m-Banking: Sebagian besar bank mensyaratkan minimal Rp 10.000 untuk transfer Virtual Account. Gunakan QRIS untuk nominal di bawah Rp 10.000.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LedgerTokens.DueSoonAmber,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        val createLabel = when (method) {
                            PaymentMethod.QRIS -> "Buat QRIS Asli Midtrans"
                            PaymentMethod.VA -> "Buat Virtual Account Midtrans"
                            else -> "Buat Kode Transfer / VA Midtrans"
                        }
                        Button(
                            enabled = isOnline && configWarn == null && !isMidtransMutating,
                            onClick = {
                                errorMsg = null
                                val amt = amountText.toLongOrNull() ?: 0L
                                when {
                                    amt < 1000L -> errorMsg = "Nominal pembayaran Midtrans minimal Rp 1.000."
                                    else -> {
                                        val ch = if (method == PaymentMethod.QRIS) MidtransChannel.QRIS else selectedChannel
                                        onCreateMidtransCharge(amt, method, ch, notes) { err ->
                                            errorMsg = err
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("midtrans_create_charge_button")
                        ) {
                            if (isMidtransMutating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Menghubungkan Midtrans...")
                            } else {
                                Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(createLabel)
                            }
                        }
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
                    Surface(
                        color = LedgerTokens.OutflowBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LedgerTokens.OutflowRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pay_dialog_error_banner")
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = LedgerTokens.OutflowRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (onOpenDetail != null) {
                    TextButton(
                        onClick = onOpenDetail,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("pay_dialog_open_detail_button")
                    ) {
                        Text(if (isHutang) "Lihat Detail Hutang" else "Lihat Detail Cicilan")
                    }
                }
            }
        },
        confirmButton = {
            if (!canUseMidtrans || method == PaymentMethod.TUNAI) {
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            errorMsg = "Nominal harus lebih dari Rp 0."
                        } else {
                            onConfirm(amt, method, notes)
                        }
                    },
                    modifier = Modifier.testTag("pay_confirm_manual_button")
                ) {
                    Text("Bayar & Cetak Struk")
                }
            } else {
                OutlinedButton(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            errorMsg = "Nominal harus lebih dari Rp 0."
                        } else {
                            onConfirm(amt, method, notes)
                        }
                    },
                    modifier = Modifier.testTag("pay_confirm_manual_button")
                ) {
                    Text("Catat Manual & Cetak Struk")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun CreditDetailDialog(
    credit: CreditContract,
    workspaceId: String = "",
    canUseMidtrans: Boolean = false,
    linkedCustomer: Customer? = null,
    payments: List<CashflowEntry>,
    storeProfile: UserProfile? = null,
    canDelete: Boolean = true,
    canEditCreditDetail: Boolean = false,
    canEditAgreement: Boolean = false,
    canCancelInstallment: Boolean = false,
    availableRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    availableCollectors: List<StaffAccount> = emptyList(),
    onDismiss: () -> Unit,
    onPayClick: () -> Unit,
    onOpenReceipt: (CashflowEntry) -> Unit,
    onCancelInstallment: (CashflowEntry) -> Unit = {},
    onEditCreditDetail: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateAgreement: (
        agreementText: String,
        newCustomerSig: String?,
        newFirstPartySig: String?,
        newWitness1Name: String?,
        newWitness1Sig: String?,
        newWitness2Name: String?,
        newWitness2Sig: String?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSavePdfToBackup: (fileName: String, pdfBytes: ByteArray) -> Unit = { _, _ -> },
    onMessage: (String) -> Unit = {},
    onDelete: () -> Unit
) {
    val isHutang = credit.isHutang()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var showEditDetailDialog by remember { mutableStateOf(false) }
    var showEditAgreementDialog by remember { mutableStateOf(false) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var cancelTargetPayment by remember { mutableStateOf<CashflowEntry?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Jadwal, 1 = Kwitansi, 2 = Perjanjian
    var scheduleLimit by remember(credit.id) { mutableStateOf<Int?>(10) } // 10, 15, 25, null = Semua
    var receiptsLimit by remember(credit.id) { mutableStateOf<Int?>(10) } // 10, 15, 25, null = Semua
    var agreementExpanded by remember(credit.id) { mutableStateOf(false) }

    val schedule = remember(credit) {
        val anchor = if (credit.nextDueDateMillis > 0L) {
            credit.nextDueDateMillis
        } else {
            computeNextDueDateMillis(credit.startDateMillis, credit.frequencyEnum(), 1)
        }
        generateInstallmentSchedule(
            anchorDueDateMillis = anchor,
            frequency = credit.frequencyEnum(),
            totalInstallments = credit.totalInstallments,
            principalFinanced = credit.principalFinanced,
            installmentAmount = credit.installmentAmount,
            paidInstallments = credit.paidInstallments,
            isPaidOff = credit.statusEnum() == CreditStatus.PAID_OFF
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(credit.customerName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canEditCreditDetail) {
                        IconButton(
                            onClick = { showEditDetailDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_credit_detail_button")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = if (isHutang) "Edit detail hutang" else "Edit detail cicilan",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = if (isHutang) "Hapus hutang" else "Hapus kontrak",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = credit.productName,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RegionBadgeChip(
                        regionCode = credit.regionCode,
                        regions = availableRegions,
                        compact = true
                    )
                }
                val masterCustomerKtp = linkedCustomer?.ktpNumber.orEmpty().trim()
                val resolvedKtpNumber = credit.customerKtpNumber.trim().ifBlank { masterCustomerKtp }
                val isKtpAutoFromCustomer = credit.customerKtpNumber.isBlank() && masterCustomerKtp.isNotBlank()
                if (resolvedKtpNumber.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = "Nomor KTP Pelanggan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isKtpAutoFromCustomer) {
                                "No. KTP (NIK): $resolvedKtpNumber (Data Pelanggan)"
                            } else {
                                "No. KTP (NIK): $resolvedKtpNumber"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("credit_detail_ktp_number")
                        )
                    }
                }
                if (canUseMidtrans) {
                    val clipboardManager = LocalClipboardManager.current
                    val resolvedPayCode = remember(workspaceId, credit.userId, credit.customerId, credit.appMode, linkedCustomer?.paymentCode) {
                        CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
                            workspaceId = workspaceId.ifBlank { credit.userId },
                            customerId = credit.customerId,
                            appMode = credit.appModeEnum(),
                            existingCode = linkedCustomer?.paymentCode.orEmpty()
                        )
                    }
                    val resolvedFixedVa = remember(workspaceId, credit.userId, credit.customerId, credit.appMode, linkedCustomer?.fixedVaNumber) {
                        CustomerPaymentCodeUtils.resolveCustomerFixedVaNumber(
                            workspaceId = workspaceId.ifBlank { credit.userId },
                            customerId = credit.customerId,
                            appMode = credit.appModeEnum(),
                            existingFixedVa = linkedCustomer?.fixedVaNumber.orEmpty()
                        )
                    }
                    val resolvedFixedQr = remember(
                        workspaceId,
                        credit.userId,
                        credit.customerId,
                        credit.appMode,
                        resolvedPayCode,
                        resolvedFixedVa,
                        credit.customerName,
                        linkedCustomer?.fixedQrPayload
                    ) {
                        CustomerPaymentCodeUtils.resolveCustomerFixedQrPayload(
                            workspaceId = workspaceId.ifBlank { credit.userId },
                            customerId = credit.customerId,
                            appMode = credit.appModeEnum(),
                            existingPaymentCode = resolvedPayCode,
                            existingFixedVa = resolvedFixedVa,
                            customerName = credit.customerName,
                            existingFixedQr = linkedCustomer?.fixedQrPayload.orEmpty()
                        )
                    }
                    val fixedQrBitmap = remember(resolvedFixedQr) {
                        CustomerPaymentCodeUtils.generateQrImageBitmap(resolvedFixedQr, 360)
                    }
                    var showFixedQr by remember(credit.id) { mutableStateOf(false) }

                    val hasRealFixedVa = CustomerPaymentCodeUtils.hasRealMidtransVa(resolvedFixedVa)
                    val fixedVaBankLabel = linkedCustomer?.fixedVaChannel
                        ?.takeIf { it.isNotBlank() }
                        ?.let { MidtransChannel.fromRaw(it).label }
                        ?: "Midtrans"

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kode Bayar: $resolvedPayCode",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("credit_detail_customer_payment_code")
                                    )
                                    Text(
                                        text = if (hasRealFixedVa) {
                                            "VA Tetap ($fixedVaBankLabel): $resolvedFixedVa"
                                        } else {
                                            "VA Midtrans: Belum dibuat (otomatis terkunci saat tagihan VA pertama)"
                                        },
                                        fontFamily = if (hasRealFixedVa) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                        fontWeight = if (hasRealFixedVa) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasRealFixedVa) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("credit_detail_fixed_va")
                                    )
                                }
                                Row {
                                    if (hasRealFixedVa) {
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(resolvedFixedVa))
                                                Toast.makeText(context, "Nomor VA tetap $resolvedFixedVa disalin", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Salin VA tetap pelanggan",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showFixedQr = !showFixedQr },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("credit_detail_toggle_fixed_qr")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.QrCode2,
                                            contentDescription = "Tampilkan QR identitas pelanggan",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (showFixedQr && fixedQrBitmap != null) {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Image(
                                        bitmap = fixedQrBitmap,
                                        contentDescription = "QR Identitas Pelanggan ${credit.customerName}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(150.dp)
                                            .padding(8.dp)
                                            .testTag("credit_detail_fixed_qr_bitmap")
                                    )
                                }
                                Text(
                                    text = "QR Identitas Pelanggan ($resolvedPayCode). Untuk scan bayar bank/e-wallet, gunakan tombol Bayar -> QRIS Midtrans.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (isHutang) {
                        "Total Pinjaman: ${FormatUtils.formatRupiah(credit.totalPrice)} • Bayar Awal: ${FormatUtils.formatRupiah(credit.downPayment)}"
                    } else {
                        "Harga Kredit: ${FormatUtils.formatRupiah(credit.totalPrice)} • DP: ${FormatUtils.formatRupiah(credit.downPayment)}"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = if (isHutang) {
                        "Pola Angsuran: ${credit.frequencyEnum().labelId} • ${FormatUtils.formatRupiah(credit.installmentAmount)} / ${credit.frequencyEnum().unitLabel} (${credit.paidInstallments}/${credit.totalInstallments})"
                    } else {
                        "Pola Cicilan: ${credit.frequencyEnum().labelId} • ${FormatUtils.formatRupiah(credit.installmentAmount)} / ${credit.frequencyEnum().unitLabel} (${credit.paidInstallments}/${credit.totalInstallments})"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                val finalDueMillis = credit.effectiveFinalDueDateMillis()
                if (finalDueMillis > 0L) {
                    Text(
                        text = "Jatuh Tempo Akhir (Harus Lunas): ${FormatUtils.formatDate(finalDueMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LedgerTokens.DueSoonAmber,
                        modifier = Modifier.testTag("credit_detail_final_due_date")
                    )
                }
                Text(
                    text = if (isHutang) {
                        "Sisa Hutang: ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    } else {
                        "Sisa Tagihan: ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (credit.remainingBalance == 0L) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        modifier = Modifier.testTag("credit_detail_schedule_tab")
                    ) {
                        Text("Jadwal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        modifier = Modifier.testTag("credit_detail_receipts_tab")
                    ) {
                        Text("Kwitansi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        modifier = Modifier.testTag("credit_detail_agreement_tab")
                    ) {
                        Text("Perjanjian", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                if (selectedTab == 0) {
                    if (schedule.isEmpty()) {
                        Text(
                            "Tidak ada jadwal angsuran.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val visibleItems = remember(schedule, scheduleLimit) {
                            val lim = scheduleLimit
                            if (lim == null) schedule else schedule.take(lim)
                        }
                        DetailListLimitRow(
                            shownCount = visibleItems.size,
                            totalCount = schedule.size,
                            selectedLimit = scheduleLimit,
                            testTagPrefix = "credit_detail_schedule",
                            onLimitSelected = { scheduleLimit = it }
                        )
                        visibleItems.forEach { item ->
                            val (badgeBg, badgeFg) = when (item.status) {
                                ScheduleItemStatus.PAID -> LedgerTokens.InflowBg to LedgerTokens.InflowGreen
                                ScheduleItemStatus.NEXT_DUE -> LedgerTokens.DueSoonBg to LedgerTokens.DueSoonAmber
                                ScheduleItemStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isHutang) {
                                                    "Angsuran ke-${item.installmentNumber}"
                                                } else {
                                                    "Cicilan ke-${item.installmentNumber}"
                                                },
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    text = item.status.labelId,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = badgeFg,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "JT ${FormatUtils.formatDate(item.dueDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatRupiah(item.amount),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                } else if (selectedTab == 1) {
                    if (payments.isEmpty()) {
                        Text(
                            text = if (isHutang) "Belum ada angsuran hutang masuk." else "Belum ada cicilan masuk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val visiblePayments = remember(payments, receiptsLimit) {
                            val lim = receiptsLimit
                            if (lim == null) payments else payments.take(lim)
                        }
                        DetailListLimitRow(
                            shownCount = visiblePayments.size,
                            totalCount = payments.size,
                            selectedLimit = receiptsLimit,
                            testTagPrefix = "credit_detail_receipts",
                            onLimitSelected = { receiptsLimit = it }
                        )
                        visiblePayments.forEach { p ->
                            val entryLabel = when {
                                isHutang && p.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
                                isHutang && p.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal / Potongan"
                                else -> p.entryTypeEnum().labelId
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReceipt(p) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entryLabel, style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = buildString {
                                                    append(FormatUtils.formatDateTime(p.paidAtMillis))
                                                    if (p.recordedByName.isNotBlank()) {
                                                        append(" • ")
                                                        append(p.recordedByName)
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            FormatUtils.formatRupiah(p.amount),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = LedgerTokens.InflowGreen
                                        )
                                    }
                                    // Batal Bayar — ONLY User & Super User (NOT Kolektor)
                                    if (canCancelInstallment && p.entryTypeEnum() == EntryType.INSTALLMENT) {
                                        OutlinedButton(
                                            onClick = { cancelTargetPayment = p },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("cancel_installment_btn_${p.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isHutang) "Batal Bayar Angsuran Ini" else "Batal Bayar Cicilan Ini")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val templatePreset = remember(credit.agreementTemplateId) {
                        CreditAgreementPdfGenerator.findTemplate(credit.agreementTemplateId)
                    }
                    val displayAgreementText = remember(credit, storeProfile, linkedCustomer) {
                        credit.agreementText.trim().ifBlank {
                            CreditAgreementPdfGenerator.buildAgreementText(
                                templateId = credit.agreementTemplateId.ifBlank {
                                    CreditAgreementPdfGenerator.defaultTemplateIdFor(isHutang)
                                },
                                isHutang = isHutang,
                                storeName = storeProfile?.storeName.orEmpty().ifBlank { "Toko" },
                                storeAddress = storeProfile?.storeAddress.orEmpty(),
                                storePhone = storeProfile?.storePhone.orEmpty(),
                                customerName = credit.customerName,
                                customerKtp = credit.customerKtpNumber,
                                customerPhone = credit.customerPhone,
                                customerAddress = linkedCustomer?.address.orEmpty(),
                                itemName = credit.productName,
                                totalPrice = credit.totalPrice,
                                downPayment = credit.downPayment,
                                principal = credit.principalFinanced,
                                frequency = credit.frequencyEnum(),
                                totalInstallments = credit.totalInstallments,
                                installmentAmount = credit.installmentAmount,
                                startDateMillis = credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                firstDueDateMillis = credit.nextDueDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                finalDueDateMillis = credit.effectiveFinalDueDateMillis(),
                                witness1Name = credit.witness1Name.ifBlank { storeProfile?.defaultWitness1Name.orEmpty() },
                                witness2Name = credit.witness2Name.ifBlank { storeProfile?.defaultWitness2Name.orEmpty() }
                            )
                        }
                    }

                    fun runAgreementPdfAction(shareAfter: Boolean) {
                        if (isGeneratingPdf) return
                        isGeneratingPdf = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                CreditAgreementPdfGenerator.generateAndSavePdf(
                                    context = context,
                                    credit = credit,
                                    storeProfile = storeProfile,
                                    customerAddress = linkedCustomer?.address.orEmpty(),
                                    customerFallbackSignatureBase64 = linkedCustomer?.signatureBase64.orEmpty(),
                                    customerFacePhotoBase64 = linkedCustomer?.facePhotoBase64.orEmpty(),
                                    customerKtpPhotoBase64 = linkedCustomer?.ktpPhotoBase64.orEmpty()
                                )
                            }
                            isGeneratingPdf = false
                            result.onSuccess { generated ->
                                onSavePdfToBackup(generated.fileName, generated.pdfBytes)
                                val actionRes = if (shareAfter) {
                                    CreditAgreementPdfGenerator.sharePdf(context, generated.file, credit)
                                } else {
                                    CreditAgreementPdfGenerator.openPdfInViewer(context, generated.file)
                                }
                                actionRes.onFailure { err ->
                                    onMessage(err.localizedMessage ?: "Tidak ditemukan aplikasi pembuka PDF di perangkat ini.")
                                }
                                if (generated.savedToDownloadsName != null) {
                                    onMessage("PDF disimpan ke Downloads/BukuKredit/${generated.savedToDownloadsName}")
                                }
                            }.onFailure { err ->
                                onMessage(err.localizedMessage ?: "Gagal membuat PDF perjanjian.")
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isHutang) "Surat Perjanjian Hutang Piutang" else "Surat Perjanjian Kredit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Template: ${if (credit.agreementTemplateId == "CUSTOM_STORE") "Template Default Toko" else templatePreset.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("credit_detail_agreement_dropdown")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { agreementExpanded = !agreementExpanded }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Isi Surat Perjanjian",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (agreementExpanded) "Ketuk untuk menyembunyikan" else "Ketuk untuk membaca naskah lengkap",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (agreementExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (agreementExpanded) "Tutup isi perjanjian" else "Buka isi perjanjian",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AnimatedVisibility(visible = agreementExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            HorizontalDivider()
                                            Text(
                                                text = displayAgreementText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { runAgreementPdfAction(shareAfter = false) },
                                    enabled = !isGeneratingPdf,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("credit_detail_open_pdf_btn")
                                ) {
                                    if (isGeneratingPdf) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buka PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { runAgreementPdfAction(shareAfter = true) },
                                    enabled = !isGeneratingPdf,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("credit_detail_share_pdf_btn")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bagikan PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (canEditAgreement) {
                                OutlinedButton(
                                    onClick = { showEditAgreementDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("credit_detail_edit_agreement_btn")
                                ) {
                                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Perjanjian, TTD & Saksi")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (credit.statusEnum() == CreditStatus.ACTIVE) {
                Button(onClick = onPayClick) {
                    Text(if (isHutang) "Bayar Angsuran" else "Bayar Cicilan")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        },
        dismissButton = {
            if (credit.statusEnum() == CreditStatus.ACTIVE) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )

    if (showEditAgreementDialog) {
        EditCreditAgreementDialog(
            credit = credit,
            linkedCustomer = linkedCustomer,
            storeProfile = storeProfile,
            onDismiss = { showEditAgreementDialog = false },
            onSave = { updatedText, newCustSig, newFirstSig, newW1Name, newW1Sig, newW2Name, newW2Sig ->
                showEditAgreementDialog = false
                onUpdateAgreement(updatedText, newCustSig, newFirstSig, newW1Name, newW1Sig, newW2Name, newW2Sig)
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isHutang) "Hapus Catatan Hutang?" else "Hapus Kontrak Kredit?") },
            text = {
                Text(
                    if (isHutang) {
                        "Catatan hutang ${credit.customerName} (${credit.productName}) akan dihapus dari daftar aktif."
                    } else {
                        "Kontrak kredit ${credit.customerName} (${credit.productName}) akan dihapus dari daftar aktif."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }

    cancelTargetPayment?.let { targetPayment ->
        AlertDialog(
            onDismissRequest = { cancelTargetPayment = null },
            title = {
                Text(if (isHutang) "Batalkan Pembayaran Angsuran?" else "Batalkan Pembayaran Cicilan?")
            },
            text = {
                Text(
                    "Pembayaran ${FormatUtils.formatRupiah(targetPayment.amount)} (${targetPayment.receiptNumber}) akan dibatalkan, kwitansi dihapus dari arus kas, dan sisa ${if (isHutang) "hutang" else "tagihan"} ${credit.customerName} akan dikembalikan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelTargetPayment = null
                        onCancelInstallment(targetPayment)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_cancel_installment_button")
                ) {
                    Text("Ya, Batalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetPayment = null }) { Text("Tidak") }
            }
        )
    }

    if (showEditDetailDialog && canEditCreditDetail) {
        EditCreditDetailDialog(
            credit = credit,
            customerMasterKtp = linkedCustomer?.ktpNumber.orEmpty().trim(),
            availableRegions = availableRegions,
            availableCollectors = availableCollectors,
            onDismiss = { showEditDetailDialog = false },
            onSave = { prodName, phone, ktp, total, dp, freq, tenor, instAmt, nextDue, finalDue, regCode, colId ->
                onEditCreditDetail(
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
                    colId
                ) {
                    showEditDetailDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCreditDetailDialog(
    credit: CreditContract,
    customerMasterKtp: String = "",
    availableRegions: List<RegionItem>,
    availableCollectors: List<StaffAccount>,
    onDismiss: () -> Unit,
    onSave: (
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
        assignedCollectorId: String
    ) -> Unit
) {
    val isHutang = credit.isHutang()
    var productName by remember(credit.id) { mutableStateOf(credit.productName) }
    var customerPhone by remember(credit.id) { mutableStateOf(credit.customerPhone) }
    var customerKtp by remember(credit.id, customerMasterKtp) {
        mutableStateOf(credit.customerKtpNumber.trim().ifBlank { customerMasterKtp })
    }
    LaunchedEffect(credit.id, customerMasterKtp) {
        if (customerKtp.isBlank() && customerMasterKtp.isNotBlank()) {
            customerKtp = customerMasterKtp
        }
    }
    var totalPriceText by remember(credit.id) { mutableStateOf(credit.totalPrice.toString()) }
    var downPaymentText by remember(credit.id) { mutableStateOf(credit.downPayment.toString()) }
    var frequency by remember(credit.id) { mutableStateOf(credit.frequencyEnum()) }
    var totalInstallmentsText by remember(credit.id) { mutableStateOf(credit.totalInstallments.toString()) }
    var installmentAmountText by remember(credit.id) { mutableStateOf(credit.installmentAmount.toString()) }
    var nextDueMillis by remember(credit.id) {
        mutableLongStateOf(
            if (credit.nextDueDateMillis > 0L) credit.nextDueDateMillis
            else computeNextDueDateMillis(credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(), credit.frequencyEnum(), 1)
        )
    }
    var finalDueMillis by remember(credit.id) {
        mutableLongStateOf(credit.effectiveFinalDueDateMillis())
    }
    var selectedRegionCode by remember(credit.id) {
        mutableStateOf(RegionCatalog.normalizeCode(credit.regionCode))
    }
    var selectedCollectorId by remember(credit.id) {
        mutableStateOf(credit.assignedCollectorId)
    }
    var pickingNextDue by remember { mutableStateOf(false) }
    var pickingFinalDue by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedTotal = totalPriceText.toLongOrNull() ?: 0L
    val parsedDp = (downPaymentText.toLongOrNull() ?: 0L).coerceIn(0L, parsedTotal.coerceAtLeast(0L))
    val parsedTenor = (totalInstallmentsText.toLongOrNull() ?: 1L).coerceIn(1L, 3650L)
    val previewPrincipal = (parsedTotal - parsedDp).coerceAtLeast(0L)
    val autoInstallment = if (previewPrincipal <= 0L) {
        1L
    } else {
        kotlin.math.ceil(previewPrincipal.toDouble() / parsedTenor.toDouble()).toLong().coerceAtLeast(1L)
    }
    val previewRemaining = (previewPrincipal - credit.paidInstallmentsAmount).coerceAtLeast(0L)
    val previewStatusLabel = if (previewRemaining <= 0L) "Lunas" else "Berjalan"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isHutang) "Edit Detail Hutang (Super User)" else "Edit Detail Cicilan (Super User)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = credit.customerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = productName,
                    onValueChange = {
                        productName = it.take(100)
                        errorMsg = null
                    },
                    label = { Text(if (isHutang) "Keterangan Pinjaman" else "Nama Barang / Kredit") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_credit_product_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.take(30) },
                        label = { Text("No. HP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customerKtp,
                        onValueChange = { customerKtp = it.filter(Char::isDigit).take(16) },
                        label = { Text("No. KTP (NIK)") },
                        trailingIcon = if (customerMasterKtp.isNotBlank() &&
                            FormatUtils.normalizeKtp(customerKtp) != FormatUtils.normalizeKtp(customerMasterKtp)
                        ) {
                            {
                                IconButton(onClick = { customerKtp = customerMasterKtp.filter(Char::isDigit).take(16) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Ambil NIK dari Data Pelanggan"
                                    )
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_credit_ktp_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = totalPriceText,
                        onValueChange = {
                            totalPriceText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text(if (isHutang) "Total Pinjaman (Rp)" else "Harga Kredit (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_credit_total_price_input")
                    )
                    OutlinedTextField(
                        value = downPaymentText,
                        onValueChange = {
                            downPaymentText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text(if (isHutang) "Bayar Awal (Rp)" else "DP (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Frekuensi Cicilan",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InstallmentFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.labelId) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = totalInstallmentsText,
                        onValueChange = {
                            totalInstallmentsText = it.filter(Char::isDigit).take(4)
                            errorMsg = null
                        },
                        label = { Text("Tenor (${frequency.unitLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = installmentAmountText,
                        onValueChange = {
                            installmentAmountText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text("Per Cicilan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                TextButton(
                    onClick = {
                        installmentAmountText = autoInstallment.toString()
                        finalDueMillis = computeDefaultFinalDueDateMillis(
                            firstDueDateMillis = nextDueMillis,
                            frequency = frequency,
                            totalInstallments = (parsedTenor - credit.paidInstallments).coerceAtLeast(1L)
                        )
                    }
                ) {
                    Text("Hitung Otomatis Nominal (${FormatUtils.formatRupiah(autoInstallment)}) & Jatuh Tempo Akhir")
                }

                // Date pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingNextDue = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text("JT Berikutnya", style = MaterialTheme.typography.labelSmall)
                            Text(
                                FormatUtils.formatDate(nextDueMillis),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingFinalDue = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text("JT Akhir", style = MaterialTheme.typography.labelSmall)
                            Text(
                                FormatUtils.formatDate(finalDueMillis),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Region selection via dropdown
                RegionDropdownSelector(
                    selectedRegionCode = selectedRegionCode,
                    permittedRegions = availableRegions,
                    allRegions = availableRegions,
                    allowUnassigned = true,
                    isSuperUser = true,
                    label = if (isHutang) "Wilayah Hutang Piutang" else "Wilayah Kredit",
                    onSelectRegion = { selectedRegionCode = it },
                    testTag = "edit_credit_region_dropdown"
                )

                // Collector selection
                if (availableCollectors.isNotEmpty()) {
                    Text(
                        text = "Kolektor Penagih",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCollectorId.isBlank(),
                            onClick = { selectedCollectorId = "" },
                            label = { Text("Semua / Bebas") }
                        )
                        availableCollectors.forEach { col ->
                            FilterChip(
                                selected = selectedCollectorId == col.id,
                                onClick = { selectedCollectorId = col.id },
                                label = { Text(col.displayName.ifBlank { col.username }) }
                            )
                        }
                    }
                }

                // Live Preview Summary
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Ringkasan Setelah Edit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pokok Pembiayaan: ${FormatUtils.formatRupiah(previewPrincipal)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = "Sudah Dibayar (${credit.paidInstallments}x): ${FormatUtils.formatRupiah(credit.paidInstallmentsAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = "Sisa Tagihan Baru: ${FormatUtils.formatRupiah(previewRemaining)} ($previewStatusLabel)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (previewRemaining == 0L) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = productName.trim()
                    val total = totalPriceText.toLongOrNull() ?: 0L
                    val dp = downPaymentText.toLongOrNull() ?: 0L
                    val tenor = totalInstallmentsText.toLongOrNull() ?: 0L
                    val inst = installmentAmountText.toLongOrNull()
                    when {
                        cleanName.isEmpty() -> errorMsg = "Nama barang / keterangan tidak boleh kosong."
                        total <= 0L -> errorMsg = "Harga / total pinjaman harus lebih dari Rp 0."
                        dp < 0L || dp > total -> errorMsg = "DP / bayar awal tidak boleh melebihi total."
                        tenor < 1L || tenor > 3650L -> errorMsg = "Tenor harus antara 1 sampai 3650."
                        inst != null && inst <= 0L -> errorMsg = "Nominal per cicilan harus lebih dari Rp 0."
                        else -> onSave(
                            cleanName,
                            customerPhone.trim(),
                            customerKtp.trim(),
                            total,
                            dp,
                            frequency,
                            tenor,
                            inst,
                            nextDueMillis,
                            finalDueMillis,
                            selectedRegionCode,
                            selectedCollectorId
                        )
                    }
                },
                modifier = Modifier.testTag("save_edit_credit_detail_button")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (pickingNextDue) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = nextDueMillis)
        DatePickerDialog(
            onDismissRequest = { pickingNextDue = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let { nextDueMillis = it }
                        pickingNextDue = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingNextDue = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    if (pickingFinalDue) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = finalDueMillis.takeIf { it > 0L } ?: nextDueMillis
        )
        DatePickerDialog(
            onDismissRequest = { pickingFinalDue = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let { finalDueMillis = it }
                        pickingFinalDue = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingFinalDue = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }
}

@Composable
private fun DetailSignatureMiniCard(
    roleLabel: String,
    personName: String,
    sourceHint: String?,
    bmp: androidx.compose.ui.graphics.ImageBitmap?,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "$roleLabel $personName",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                )
            } else {
                Text(
                    text = "Belum TTD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
            Text(
                text = personName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!sourceHint.isNullOrBlank()) {
                Text(
                    text = sourceHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = LedgerTokens.InflowGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditCreditAgreementDialog(
    credit: CreditContract,
    linkedCustomer: Customer?,
    storeProfile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (
        agreementText: String,
        newCustomerSig: String?,
        newFirstPartySig: String?,
        newWitness1Name: String?,
        newWitness1Sig: String?,
        newWitness2Name: String?,
        newWitness2Sig: String?
    ) -> Unit
) {
    val isHutang = credit.isHutang()
    val orderedTemplates = remember(isHutang) {
        CreditAgreementPdfGenerator.orderedTemplatesFor(isHutang)
    }
    var selectedTemplateId by remember {
        mutableStateOf(
            credit.agreementTemplateId.ifBlank {
                CreditAgreementPdfGenerator.defaultTemplateIdFor(isHutang)
            }
        )
    }
    var agreementText by remember {
        mutableStateOf(
            credit.agreementText.trim().ifBlank {
                CreditAgreementPdfGenerator.buildAgreementText(
                    templateId = selectedTemplateId,
                    isHutang = isHutang,
                    storeName = storeProfile?.storeName.orEmpty().ifBlank { "Toko" },
                    storeAddress = storeProfile?.storeAddress.orEmpty(),
                    storePhone = storeProfile?.storePhone.orEmpty(),
                    customerName = credit.customerName,
                    customerKtp = credit.customerKtpNumber,
                    customerPhone = credit.customerPhone,
                    customerAddress = linkedCustomer?.address.orEmpty(),
                    itemName = credit.productName,
                    totalPrice = credit.totalPrice,
                    downPayment = credit.downPayment,
                    principal = credit.principalFinanced,
                    frequency = credit.frequencyEnum(),
                    totalInstallments = credit.totalInstallments,
                    installmentAmount = credit.installmentAmount,
                    startDateMillis = credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    firstDueDateMillis = credit.nextDueDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    finalDueDateMillis = credit.effectiveFinalDueDateMillis(),
                    witness1Name = credit.witness1Name.ifBlank { storeProfile?.defaultWitness1Name.orEmpty() },
                    witness2Name = credit.witness2Name.ifBlank { storeProfile?.defaultWitness2Name.orEmpty() }
                )
            }
        )
    }
    var firstPartySig by remember {
        mutableStateOf(credit.firstPartySignatureBase64.ifBlank { storeProfile?.firstPartySignatureBase64.orEmpty() })
    }
    var customerSig by remember {
        mutableStateOf(credit.customerSignatureBase64.ifBlank { linkedCustomer?.signatureBase64.orEmpty() })
    }
    var witness1Name by remember {
        mutableStateOf(credit.witness1Name.ifBlank { storeProfile?.defaultWitness1Name.orEmpty() })
    }
    var witness1Sig by remember {
        mutableStateOf(credit.witness1SignatureBase64.ifBlank { storeProfile?.defaultWitness1SignatureBase64.orEmpty() })
    }
    var witness2Name by remember {
        mutableStateOf(credit.witness2Name.ifBlank { storeProfile?.defaultWitness2Name.orEmpty() })
    }
    var witness2Sig by remember {
        mutableStateOf(credit.witness2SignatureBase64.ifBlank { storeProfile?.defaultWitness2SignatureBase64.orEmpty() })
    }
    var activeSigTarget by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isHutang) "Edit Perjanjian Hutang & Saksi" else "Edit Perjanjian Kredit & Saksi")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ganti Template Cepat (10 Template):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    orderedTemplates.forEach { tpl ->
                        FilterChip(
                            selected = selectedTemplateId == tpl.id,
                            onClick = {
                                selectedTemplateId = tpl.id
                                agreementText = CreditAgreementPdfGenerator.buildAgreementText(
                                    templateId = tpl.id,
                                    isHutang = isHutang,
                                    storeName = storeProfile?.storeName.orEmpty().ifBlank { "Toko" },
                                    storeAddress = storeProfile?.storeAddress.orEmpty(),
                                    storePhone = storeProfile?.storePhone.orEmpty(),
                                    customerName = credit.customerName,
                                    customerKtp = credit.customerKtpNumber,
                                    customerPhone = credit.customerPhone,
                                    customerAddress = linkedCustomer?.address.orEmpty(),
                                    itemName = credit.productName,
                                    totalPrice = credit.totalPrice,
                                    downPayment = credit.downPayment,
                                    principal = credit.principalFinanced,
                                    frequency = credit.frequencyEnum(),
                                    totalInstallments = credit.totalInstallments,
                                    installmentAmount = credit.installmentAmount,
                                    startDateMillis = credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                    firstDueDateMillis = credit.nextDueDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                    finalDueDateMillis = credit.effectiveFinalDueDateMillis(),
                                    witness1Name = witness1Name.trim(),
                                    witness2Name = witness2Name.trim()
                                )
                            },
                            label = { Text(if (tpl.isNewTemplate) "${tpl.shortLabel} • BARU" else tpl.shortLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = agreementText,
                    onValueChange = {
                        agreementText = it
                        errorMsg = null
                    },
                    label = { Text("Isi Surat Perjanjian") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContractSignatureSlotCard(
                        roleLabel = "Pihak I (Toko)",
                        personLabel = storeProfile?.storeName?.ifBlank { "Toko" } ?: "Toko",
                        signatureBase64 = firstPartySig,
                        isRequired = false,
                        testTag = "edit_agreement_first_sig",
                        onSignClick = { activeSigTarget = "FIRST" },
                        modifier = Modifier.weight(1f)
                    )
                    ContractSignatureSlotCard(
                        roleLabel = "Pihak II",
                        personLabel = credit.customerName,
                        signatureBase64 = customerSig,
                        isRequired = true,
                        testTag = "edit_agreement_customer_sig",
                        onSignClick = { activeSigTarget = "CUSTOMER" },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = witness1Name,
                    onValueChange = { witness1Name = it },
                    label = { Text("Nama Saksi I") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ContractSignatureSlotCard(
                    roleLabel = "Tanda Tangan Saksi I",
                    personLabel = witness1Name.trim().ifBlank { "Belum diisi" },
                    signatureBase64 = witness1Sig,
                    isRequired = false,
                    testTag = "edit_agreement_w1_sig",
                    onSignClick = { activeSigTarget = "W1" },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = witness2Name,
                    onValueChange = { witness2Name = it },
                    label = { Text("Nama Saksi II") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ContractSignatureSlotCard(
                    roleLabel = "Tanda Tangan Saksi II",
                    personLabel = witness2Name.trim().ifBlank { "Belum diisi" },
                    signatureBase64 = witness2Sig,
                    isRequired = false,
                    testTag = "edit_agreement_w2_sig",
                    onSignClick = { activeSigTarget = "W2" },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = agreementText.trim()
                    if (clean.isEmpty()) {
                        errorMsg = "Isi perjanjian tidak boleh kosong."
                    } else {
                        onSave(
                            clean,
                            customerSig.takeIf { it.isNotBlank() },
                            firstPartySig.takeIf { it.isNotBlank() },
                            witness1Name.trim(),
                            witness1Sig.takeIf { it.isNotBlank() },
                            witness2Name.trim(),
                            witness2Sig.takeIf { it.isNotBlank() }
                        )
                    }
                },
                modifier = Modifier.testTag("save_edit_agreement_btn")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )

    val target = activeSigTarget
    if (target != null) {
        val sigTitle = when (target) {
            "FIRST" -> "TTD Pihak Pertama (Toko)"
            "CUSTOMER" -> "TTD Pihak Kedua (${credit.customerName})"
            "W1" -> "TTD Saksi I"
            else -> "TTD Saksi II"
        }
        SignaturePadDialog(
            title = sigTitle,
            onDismiss = { activeSigTarget = null },
            onSave = { encoded ->
                when (target) {
                    "FIRST" -> firstPartySig = encoded
                    "CUSTOMER" -> customerSig = encoded
                    "W1" -> witness1Sig = encoded
                    "W2" -> witness2Sig = encoded
                }
                activeSigTarget = null
            }
        )
    }
}

@Composable
private fun DetailListLimitRow(
    shownCount: Int,
    totalCount: Int,
    selectedLimit: Int?,
    testTagPrefix: String,
    onLimitSelected: (Int?) -> Unit
) {
    val options: List<Pair<String, Int?>> = listOf(
        "10" to 10,
        "15" to 15,
        "25" to 25,
        "Semua" to null
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Tampilkan ($shownCount dari $totalCount)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (label, limitVal) ->
                FilterChip(
                    selected = selectedLimit == limitVal,
                    onClick = { onLimitSelected(limitVal) },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("${testTagPrefix}_limit_${limitVal?.toString() ?: "all"}")
                )
            }
        }
    }
}



