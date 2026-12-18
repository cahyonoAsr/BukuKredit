package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptElementId
import com.bukukredit.bukukredit.data.preferences.ReceiptElementSection
import com.bukukredit.bukukredit.data.preferences.ReceiptPaperTheme
import com.bukukredit.bukukredit.service.BluetoothPrinterInfo
import com.bukukredit.bukukredit.service.BluetoothPrinterManager
import com.bukukredit.bukukredit.service.PrinterSettings
import com.bukukredit.bukukredit.service.ThermalReceiptFormatter
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.launch

@Composable
fun ReceiptBottomSheet(
    entry: CashflowEntry,
    profile: UserProfile?,
    printerManager: BluetoothPrinterManager,
    relatedCredit: CreditContract? = null,
    receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences(),
    onSaveReceiptPrefs: (ReceiptDisplayPreferences) -> Unit = {},
    canCancelInstallment: Boolean = false,
    onCancelInstallment: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val isHutangReceipt = entry.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG ||
        entry.receiptNumber.startsWith("HP-", ignoreCase = true) ||
        relatedCredit?.isHutang() == true
    val resolvedNextDueMillis = remember(entry, relatedCredit) {
        when {
            entry.remainingAfterPayment == 0L && entry.creditId.isNotBlank() -> 0L
            entry.nextDueDateMillis > 0L -> entry.nextDueDateMillis
            relatedCredit != null && relatedCredit.remainingBalance > 0L -> relatedCredit.nextDueDateMillis
            else -> 0L
        }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseCorner = (appearance.cornerStyle.baseRadiusDp + 8).coerceIn(14, 30).dp
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    val printerSettings by printerManager.settingsFlow.collectAsStateWithLifecycle(
        initialValue = PrinterSettings()
    )
    val savedPrinter = printerSettings.savedPrinter

    var showPrinterPicker by remember { mutableStateOf(false) }
    var showCustomizeReceipt by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var isPrinting by remember { mutableStateOf(false) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            showPrinterPicker = true
        } else {
            onMessage("Izin Bluetooth diperlukan untuk mencetak ke printer thermal.")
        }
    }

    fun printTo(printer: BluetoothPrinterInfo) {
        scope.launch {
            isPrinting = true
            printerManager.savePreferredPrinter(printer)
            val res = printerManager.printReceipt(
                printerAddress = printer.address,
                entry = entry,
                profile = profile,
                relatedCredit = relatedCredit,
                nextDueDateMillis = resolvedNextDueMillis,
                receiptPrefs = receiptPrefs
            )
            isPrinting = false
            res.onSuccess {
                onMessage("Kwitansi berhasil dicetak ke ${printer.name}")
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Gagal mencetak kwitansi")
            }
        }
    }

    fun buildPlainText(): String = printerManager.buildPlainTextReceipt(
        entry = entry,
        profile = profile,
        relatedCredit = relatedCredit,
        nextDueDateMillis = resolvedNextDueMillis,
        receiptPrefs = receiptPrefs
    )

    // Silky GPU entrance for Digital Receipt card inside the floating popup
    val receiptEntrance = remember(entry.id) { Animatable(0f) }
    val density = LocalDensity.current
    val entranceOffsetPx = with(density) { 14.dp.toPx() }
    LaunchedEffect(entry.id) {
        receiptEntrance.snapTo(0f)
        receiptEntrance.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 300,
                easing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
            )
        )
    }

    val isPaidOff = entry.creditId.isNotBlank() && entry.remainingAfterPayment == 0L
    val isInflow = entry.directionEnum() == CashDirection.IN
    val statusBadgeText = when {
        isPaidOff -> "LUNAS"
        entry.entryTypeEnum() == EntryType.INSTALLMENT && entry.totalInstallments > 0 ->
            if (isHutangReceipt) "Angsuran ${entry.installmentNumber}/${entry.totalInstallments}"
            else "Cicilan ${entry.installmentNumber}/${entry.totalInstallments}"
        entry.entryTypeEnum() == EntryType.DOWN_PAYMENT ->
            if (isHutangReceipt) "Bayar Awal" else "Uang Muka (DP)"
        entry.entryTypeEnum() == EntryType.EXPENSE -> "Pengeluaran"
        else -> "Pemasukan"
    }
    val statusBadgeColor = when {
        isPaidOff -> LedgerTokens.InflowGreen
        isInflow -> MaterialTheme.colorScheme.primary
        else -> LedgerTokens.OutflowRed
    }

    val dialogProperties = remember(isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
            usePlatformDefaultWidth = false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = dialogProperties
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        MonetPopupContainer(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp)
                .testTag("digital_receipt_floating_popup"),
            cornerRadiusDp = baseCorner,
            shape = RoundedCornerShape(baseCorner)
        ) {
            val scheme = MaterialTheme.colorScheme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
            ) {
                // === FIXED FLOATING POPUP HEADER ===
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
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHutangReceipt) "Kwitansi Hutang Piutang" else "Kwitansi Digital",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.receiptNumber} • ${FormatUtils.formatDate(entry.paidAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showCustomizeReceipt = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_receipt_appearance_button")
                        ) {
                            PackButtonIcon(
                                action = ButtonActionIcon.EDIT_STYLE,
                                contentDescription = "Atur tampilan kwitansi",
                                isHutangMode = isHutangReceipt,
                                iconSize = 20.dp
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_receipt_popup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup kwitansi",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // === QUICK-GLANCE SUMMARY CARD (EASY TO UNDERSTAND AT A GLANCE) ===
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, statusBadgeColor.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = statusBadgeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = statusBadgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusBadgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = scheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = entry.paymentMethodEnum().labelId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (entry.customerName.isNotBlank()) {
                                Text(
                                    text = entry.customerName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = FormatUtils.formatRupiah(entry.amount),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (isInflow) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // === SCROLLABLE MIDDLE BODY (DIGITAL RECEIPT PAPER + PRINTER + CANCEL) ===
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val p = receiptEntrance.value.coerceIn(0f, 1f)
                                alpha = p
                                translationY = (1f - p) * entranceOffsetPx
                                val s = 0.965f + 0.035f * p
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        DigitalReceiptPaperCard(
                            entry = entry,
                            profile = profile,
                            relatedCredit = relatedCredit,
                            resolvedNextDueMillis = resolvedNextDueMillis,
                            receiptPrefs = receiptPrefs,
                            isHutangReceipt = isHutangReceipt
                        )
                    }

                    // Printer connection status / easy one-tap selector
                    Surface(
                        color = scheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (printerManager.hasPermissions()) {
                                    showPrinterPicker = true
                                } else {
                                    btPermissionLauncher.launch(BluetoothPrinterManager.requiredPermissions())
                                }
                            }
                            .testTag("select_bluetooth_printer_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (savedPrinter != null) {
                                        "Printer: ${savedPrinter.name} (${printerSettings.paperWidth.label})"
                                    } else {
                                        "Printer Bluetooth belum dipilih"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (savedPrinter != null) "Ganti" else "Pilih",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary
                            )
                        }
                    }

                    if (canCancelInstallment && onCancelInstallment != null && entry.entryTypeEnum() == EntryType.INSTALLMENT) {
                        OutlinedButton(
                            onClick = { showCancelConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.error),
                            border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("receipt_cancel_installment_button")
                        ) {
                            PackButtonIcon(
                                action = ButtonActionIcon.CANCEL_UNDO,
                                isHutangMode = isHutangReceipt,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Batalkan Pembayaran Cicilan Ini", maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // === MULTI-TONE MONET DIVIDER & PINNED ACTION FOOTER ===
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = 0.30f),
                                    scheme.secondary.copy(alpha = 0.30f),
                                    scheme.tertiary.copy(alpha = 0.30f)
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val plain = buildPlainText()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Kwitansi ${entry.receiptNumber}", plain))
                            onMessage("Teks kwitansi berhasil disalin")
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurface
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_receipt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin teks kwitansi",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val plain = buildPlainText()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Kwitansi ${entry.receiptNumber}")
                                putExtra(Intent.EXTRA_TEXT, plain)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kwitansi"))
                            }.onFailure {
                                onMessage("Tidak ada aplikasi untuk membagikan kwitansi.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_receipt_button")
                    ) {
                        PackButtonIcon(
                            action = ButtonActionIcon.SHARE,
                            isHutangMode = isHutangReceipt,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = {
                            if (!printerManager.hasPermissions()) {
                                btPermissionLauncher.launch(BluetoothPrinterManager.requiredPermissions())
                            } else if (savedPrinter != null) {
                                printTo(savedPrinter)
                            } else {
                                showPrinterPicker = true
                            }
                        },
                        enabled = !isPrinting,
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("print_bluetooth_button")
                    ) {
                        if (isPrinting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = scheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mencetak...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        } else {
                            PackButtonIcon(
                                action = ButtonActionIcon.PRINT_RECEIPT,
                                isHutangMode = isHutangReceipt,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cetak", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showPrinterPicker) {
        BluetoothPrinterPickerDialog(
            printerManager = printerManager,
            selectedAddress = savedPrinter?.address,
            onSelect = { printer ->
                showPrinterPicker = false
                printTo(printer)
            },
            onDismiss = { showPrinterPicker = false },
            onMessage = onMessage
        )
    }

    if (showCustomizeReceipt) {
        ReceiptCustomizationDialog(
            current = receiptPrefs,
            previewEntry = entry,
            previewProfile = profile,
            previewCredit = relatedCredit,
            isHutangMode = isHutangReceipt,
            onDismiss = { showCustomizeReceipt = false },
            onSave = onSaveReceiptPrefs
        )
    }

    if (showCancelConfirm && onCancelInstallment != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Batalkan Pembayaran Cicilan?") },
            text = {
                Text(
                    "Pembayaran ${FormatUtils.formatRupiah(entry.amount)} (${entry.receiptNumber}) akan dibatalkan dan sisa saldo kredit dikembalikan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelInstallment()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Ya, Batalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) { Text("Tidak") }
            }
        )
    }
}

/**
 * Reusable Digital Receipt Paper renderer shared by [ReceiptBottomSheet] and
 * [ReceiptCustomizationDialog] live preview. Every single element individually
 * honors visibility, font size (sp), and font family from [receiptPrefs].
 */
@Composable
fun DigitalReceiptPaperCard(
    entry: CashflowEntry,
    profile: UserProfile?,
    relatedCredit: CreditContract?,
    resolvedNextDueMillis: Long,
    receiptPrefs: ReceiptDisplayPreferences,
    isHutangReceipt: Boolean,
    modifier: Modifier = Modifier
) {
    val logoBitmap = rememberDecodedImageBitmap(profile?.storeLogoBase64.orEmpty())

    val (paperBg, paperInk, accentGreen, accentAmber) = when (receiptPrefs.paperTheme) {
        ReceiptPaperTheme.THERMAL_CREAM -> Quad(LedgerTokens.ReceiptPaper, LedgerTokens.ReceiptInk, LedgerTokens.InflowGreen, LedgerTokens.DueSoonAmber)
        ReceiptPaperTheme.CLEAN_WHITE -> Quad(Color.White, Color(0xFF181C1A), Color(0xFF0E7A4B), Color(0xFFB86300))
        ReceiptPaperTheme.CLASSIC_BLUE -> Quad(Color(0xFFF0F6FF), Color(0xFF0E294B), Color(0xFF0E6F4E), Color(0xFFB45309))
        ReceiptPaperTheme.DARK_SLATE -> Quad(Color(0xFF1B2120), Color(0xFFEAF2EE), Color(0xFF56D99F), Color(0xFFFFCA6B))
    }

    fun visible(id: ReceiptElementId): Boolean = receiptPrefs.isElementVisible(id)
    fun fontSp(id: ReceiptElementId): TextUnit = receiptPrefs.resolvedFontSizeSp(id).sp
    fun fontFam(id: ReceiptElementId): FontFamily = receiptPrefs.resolvedFontStyle(id).toFontFamily()

    val hasHeaderContent = (receiptPrefs.showLogo && logoBitmap != null) ||
        visible(ReceiptElementId.STORE_NAME) ||
        (visible(ReceiptElementId.STORE_PHONE) && !profile?.storePhone.isNullOrBlank()) ||
        (visible(ReceiptElementId.STORE_ADDRESS) && !profile?.storeAddress.isNullOrBlank())

    val hasTransactionContent = visible(ReceiptElementId.RECEIPT_NUMBER) ||
        visible(ReceiptElementId.DATE) ||
        visible(ReceiptElementId.ENTRY_TYPE) ||
        (visible(ReceiptElementId.CUSTOMER) && entry.customerName.isNotBlank()) ||
        (visible(ReceiptElementId.ITEM_NAME) && entry.productName.isNotBlank()) ||
        (visible(ReceiptElementId.INSTALLMENT_PROGRESS) && entry.entryTypeEnum() == EntryType.INSTALLMENT && entry.totalInstallments > 0) ||
        visible(ReceiptElementId.PAYMENT_METHOD) ||
        (visible(ReceiptElementId.OFFICER) && entry.recordedByName.isNotBlank())

    val hasBillingContent = entry.creditId.isNotBlank() && relatedCredit != null &&
        receiptPrefs.hasAnyVisibleInSection(ReceiptElementSection.BILLING)

    val hasPaymentContent = visible(ReceiptElementId.PAID_AMOUNT) ||
        (entry.creditId.isNotBlank() && (
            visible(ReceiptElementId.REMAINING_BALANCE) ||
                (visible(ReceiptElementId.REMAINING_INSTALLMENTS) && entry.entryTypeEnum() == EntryType.INSTALLMENT && entry.totalInstallments > 0) ||
                visible(ReceiptElementId.NEXT_DUE_DATE)
            ))

    Surface(
        color = paperBg,
        contentColor = paperInk,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // === HEADER SECTION ===
            if (receiptPrefs.showLogo && logoBitmap != null) {
                Image(
                    bitmap = logoBitmap,
                    contentDescription = "Logo Usaha",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (visible(ReceiptElementId.STORE_NAME)) {
                Text(
                    text = (profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit").uppercase(),
                    fontFamily = fontFam(ReceiptElementId.STORE_NAME),
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSp(ReceiptElementId.STORE_NAME),
                    lineHeight = (receiptPrefs.resolvedFontSizeSp(ReceiptElementId.STORE_NAME) * 1.25f).sp,
                    color = paperInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("receipt_el_store_name")
                )
            }

            if (visible(ReceiptElementId.STORE_PHONE) && !profile?.storePhone.isNullOrBlank()) {
                Text(
                    text = "Telp: ${profile.storePhone}",
                    fontFamily = fontFam(ReceiptElementId.STORE_PHONE),
                    fontSize = fontSp(ReceiptElementId.STORE_PHONE),
                    lineHeight = (receiptPrefs.resolvedFontSizeSp(ReceiptElementId.STORE_PHONE) * 1.3f).sp,
                    color = paperInk.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("receipt_el_store_phone")
                )
            }

            if (visible(ReceiptElementId.STORE_ADDRESS) && !profile?.storeAddress.isNullOrBlank()) {
                Text(
                    text = profile.storeAddress,
                    fontFamily = fontFam(ReceiptElementId.STORE_ADDRESS),
                    fontSize = fontSp(ReceiptElementId.STORE_ADDRESS),
                    lineHeight = (receiptPrefs.resolvedFontSizeSp(ReceiptElementId.STORE_ADDRESS) * 1.3f).sp,
                    color = paperInk.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("receipt_el_store_address")
                )
            }

            if (hasHeaderContent && (hasTransactionContent || hasBillingContent || hasPaymentContent)) {
                ReceiptStyledDivider(
                    style = receiptPrefs.dividerStyle,
                    inkColor = paperInk,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }

            // === TRANSACTION INFO SECTION ===
            if (visible(ReceiptElementId.RECEIPT_NUMBER)) {
                ReceiptRow(
                    label = "No. Struk",
                    value = entry.receiptNumber,
                    fontFamily = fontFam(ReceiptElementId.RECEIPT_NUMBER),
                    fontSize = fontSp(ReceiptElementId.RECEIPT_NUMBER),
                    inkColor = paperInk
                )
            }
            if (visible(ReceiptElementId.DATE)) {
                ReceiptRow(
                    label = "Tanggal",
                    value = FormatUtils.formatDateTime(entry.paidAtMillis),
                    fontFamily = fontFam(ReceiptElementId.DATE),
                    fontSize = fontSp(ReceiptElementId.DATE),
                    inkColor = paperInk
                )
            }
            val entryKindLabel = when {
                isHutangReceipt && entry.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
                isHutangReceipt && entry.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal"
                else -> entry.entryTypeEnum().labelId
            }
            if (visible(ReceiptElementId.ENTRY_TYPE)) {
                ReceiptRow(
                    label = "Jenis",
                    value = entryKindLabel,
                    fontFamily = fontFam(ReceiptElementId.ENTRY_TYPE),
                    fontSize = fontSp(ReceiptElementId.ENTRY_TYPE),
                    inkColor = paperInk
                )
            }
            if (visible(ReceiptElementId.CUSTOMER) && entry.customerName.isNotBlank()) {
                ReceiptRow(
                    label = if (isHutangReceipt) "Debitur" else "Pelanggan",
                    value = entry.customerName,
                    fontFamily = fontFam(ReceiptElementId.CUSTOMER),
                    fontSize = fontSp(ReceiptElementId.CUSTOMER),
                    inkColor = paperInk
                )
                if (entry.customerPaymentCode.isNotBlank()) {
                    ReceiptRow(
                        label = "Kode Bayar",
                        value = entry.customerPaymentCode,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = fontSp(ReceiptElementId.CUSTOMER),
                        inkColor = paperInk
                    )
                }
            }
            if (visible(ReceiptElementId.ITEM_NAME) && entry.productName.isNotBlank()) {
                ReceiptRow(
                    label = if (isHutangReceipt) "Pinjaman" else "Barang/Ket",
                    value = entry.productName,
                    fontFamily = fontFam(ReceiptElementId.ITEM_NAME),
                    fontSize = fontSp(ReceiptElementId.ITEM_NAME),
                    inkColor = paperInk
                )
            }
            if (visible(ReceiptElementId.INSTALLMENT_PROGRESS) &&
                entry.entryTypeEnum() == EntryType.INSTALLMENT &&
                entry.totalInstallments > 0
            ) {
                ReceiptRow(
                    label = "Angsuran",
                    value = "Ke-${entry.installmentNumber} / ${entry.totalInstallments}",
                    fontFamily = fontFam(ReceiptElementId.INSTALLMENT_PROGRESS),
                    fontSize = fontSp(ReceiptElementId.INSTALLMENT_PROGRESS),
                    inkColor = paperInk
                )
            }
            if (visible(ReceiptElementId.PAYMENT_METHOD)) {
                ReceiptRow(
                    label = "Metode",
                    value = entry.paymentMethodEnum().labelId,
                    fontFamily = fontFam(ReceiptElementId.PAYMENT_METHOD),
                    fontSize = fontSp(ReceiptElementId.PAYMENT_METHOD),
                    inkColor = paperInk
                )
                if (entry.midtransOrderId.isNotBlank()) {
                    ReceiptRow(
                        label = "Ref. Midtrans",
                        value = entry.midtransOrderId,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (receiptPrefs.resolvedFontSizeSp(ReceiptElementId.PAYMENT_METHOD) - 1f)
                            .coerceAtLeast(ReceiptDisplayPreferences.MIN_ELEMENT_FONT_SP).sp,
                        inkColor = paperInk
                    )
                }
            }
            if (visible(ReceiptElementId.OFFICER) && entry.recordedByName.isNotBlank()) {
                ReceiptRow(
                    label = "Petugas",
                    value = entry.recordedByName,
                    fontFamily = fontFam(ReceiptElementId.OFFICER),
                    fontSize = fontSp(ReceiptElementId.OFFICER),
                    inkColor = paperInk
                )
            }

            // === BILLING DETAIL SECTION ===
            if (hasBillingContent && relatedCredit != null) {
                val totalPaidToHere = (relatedCredit.totalPrice - entry.remainingAfterPayment)
                    .coerceIn(0L, relatedCredit.totalPrice)
                if (hasTransactionContent) {
                    ReceiptStyledDivider(
                        style = receiptPrefs.dividerStyle,
                        inkColor = paperInk,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
                if (visible(ReceiptElementId.BILLING_HEADER)) {
                    Text(
                        text = if (isHutangReceipt) "DETAIL TAGIHAN HUTANG PIUTANG" else "DETAIL TAGIHAN KREDIT",
                        fontFamily = fontFam(ReceiptElementId.BILLING_HEADER),
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSp(ReceiptElementId.BILLING_HEADER),
                        lineHeight = (receiptPrefs.resolvedFontSizeSp(ReceiptElementId.BILLING_HEADER) * 1.3f).sp,
                        color = paperInk.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .testTag("receipt_billing_detail_header")
                    )
                }
                if (visible(ReceiptElementId.TOTAL_CREDIT)) {
                    ReceiptRow(
                        label = if (isHutangReceipt) "Total Pinjaman" else "Total Kredit",
                        value = FormatUtils.formatRupiah(relatedCredit.totalPrice),
                        fontFamily = fontFam(ReceiptElementId.TOTAL_CREDIT),
                        fontSize = fontSp(ReceiptElementId.TOTAL_CREDIT),
                        inkColor = paperInk
                    )
                }
                if (visible(ReceiptElementId.DOWN_PAYMENT) && relatedCredit.downPayment > 0L) {
                    ReceiptRow(
                        label = if (isHutangReceipt) "Bayar Awal" else "Uang Muka/DP",
                        value = FormatUtils.formatRupiah(relatedCredit.downPayment),
                        fontFamily = fontFam(ReceiptElementId.DOWN_PAYMENT),
                        fontSize = fontSp(ReceiptElementId.DOWN_PAYMENT),
                        inkColor = paperInk
                    )
                }
                if (visible(ReceiptElementId.PRINCIPAL)) {
                    ReceiptRow(
                        label = if (isHutangReceipt) "Pokok Piutang" else "Pokok Kredit",
                        value = FormatUtils.formatRupiah(relatedCredit.principalFinanced),
                        fontFamily = fontFam(ReceiptElementId.PRINCIPAL),
                        fontSize = fontSp(ReceiptElementId.PRINCIPAL),
                        inkColor = paperInk
                    )
                }
                if (visible(ReceiptElementId.INSTALLMENT_AMOUNT)) {
                    ReceiptRow(
                        label = "Angsuran",
                        value = "${FormatUtils.formatRupiah(relatedCredit.installmentAmount)} / ${relatedCredit.frequencyEnum().unitLabel}",
                        fontFamily = fontFam(ReceiptElementId.INSTALLMENT_AMOUNT),
                        fontSize = fontSp(ReceiptElementId.INSTALLMENT_AMOUNT),
                        inkColor = paperInk
                    )
                }
                if (visible(ReceiptElementId.TOTAL_PAID)) {
                    ReceiptRow(
                        label = "Total Masuk",
                        value = FormatUtils.formatRupiah(totalPaidToHere),
                        fontFamily = fontFam(ReceiptElementId.TOTAL_PAID),
                        fontSize = fontSp(ReceiptElementId.TOTAL_PAID),
                        inkColor = paperInk
                    )
                }
            }

            // === PAYMENT & REMAINING SECTION ===
            if (hasPaymentContent && (hasTransactionContent || hasBillingContent)) {
                ReceiptStyledDivider(
                    style = receiptPrefs.dividerStyle,
                    inkColor = paperInk,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }

            if (visible(ReceiptElementId.PAID_AMOUNT)) {
                val paidSizeSp = receiptPrefs.resolvedFontSizeSp(ReceiptElementId.PAID_AMOUNT)
                val paidLabelSizeSp = (paidSizeSp - 2.5f).coerceAtLeast(ReceiptDisplayPreferences.MIN_ELEMENT_FONT_SP)
                val paidFont = fontFam(ReceiptElementId.PAID_AMOUNT)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_paid_amount_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DIBAYAR",
                        fontFamily = paidFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = paidLabelSizeSp.sp,
                        lineHeight = (paidLabelSizeSp * 1.25f).sp,
                        color = paperInk
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatRupiah(entry.amount),
                        fontFamily = paidFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = paidSizeSp.sp,
                        lineHeight = (paidSizeSp * 1.25f).sp,
                        color = accentGreen,
                        textAlign = TextAlign.End
                    )
                }
            }

            if (entry.creditId.isNotBlank()) {
                val isPaidOff = entry.remainingAfterPayment == 0L
                if (visible(ReceiptElementId.REMAINING_BALANCE)) {
                    val remSizeSp = receiptPrefs.resolvedFontSizeSp(ReceiptElementId.REMAINING_BALANCE)
                    val remFont = fontFam(ReceiptElementId.REMAINING_BALANCE)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_remaining_balance_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHutangReceipt) "Sisa Hutang" else "Sisa Saldo",
                            fontFamily = remFont,
                            fontSize = (remSizeSp - 0.5f).coerceAtLeast(ReceiptDisplayPreferences.MIN_ELEMENT_FONT_SP).sp,
                            lineHeight = (remSizeSp * 1.25f).sp,
                            color = paperInk.copy(alpha = 0.8f),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPaidOff) "LUNAS (Rp 0)" else FormatUtils.formatRupiah(entry.remainingAfterPayment),
                            fontFamily = remFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = remSizeSp.sp,
                            lineHeight = (remSizeSp * 1.25f).sp,
                            color = if (isPaidOff) accentGreen else paperInk,
                            textAlign = TextAlign.End
                        )
                    }
                }
                if (visible(ReceiptElementId.REMAINING_INSTALLMENTS) &&
                    entry.entryTypeEnum() == EntryType.INSTALLMENT &&
                    entry.totalInstallments > 0
                ) {
                    val remainingCount = (entry.totalInstallments - entry.installmentNumber).coerceAtLeast(0L)
                    Spacer(modifier = Modifier.height(4.dp))
                    ReceiptRow(
                        label = if (isHutangReceipt) "Sisa Angsuran" else "Sisa Cicilan",
                        value = if (isPaidOff) "0x (Lunas)" else "${remainingCount}x lagi",
                        fontFamily = fontFam(ReceiptElementId.REMAINING_INSTALLMENTS),
                        fontSize = fontSp(ReceiptElementId.REMAINING_INSTALLMENTS),
                        inkColor = paperInk
                    )
                }

                if (visible(ReceiptElementId.NEXT_DUE_DATE)) {
                    val dueLabel = when {
                        isPaidOff -> "Lunas"
                        resolvedNextDueMillis > 0L -> FormatUtils.formatDate(resolvedNextDueMillis)
                        else -> ""
                    }
                    if (dueLabel.isNotBlank()) {
                        val dueSizeSp = receiptPrefs.resolvedFontSizeSp(ReceiptElementId.NEXT_DUE_DATE)
                        val dueFont = fontFam(ReceiptElementId.NEXT_DUE_DATE)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receipt_due_date_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tagihan Berikutnya",
                                fontFamily = dueFont,
                                fontSize = dueSizeSp.sp,
                                lineHeight = (dueSizeSp * 1.25f).sp,
                                color = paperInk.copy(alpha = 0.8f),
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = dueLabel,
                                fontFamily = dueFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = dueSizeSp.sp,
                                lineHeight = (dueSizeSp * 1.25f).sp,
                                color = if (isPaidOff) accentGreen else accentAmber,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }

            // === NOTES & FOOTER SECTION ===
            val resolvedReceiptNote = remember(entry, relatedCredit) {
                ThermalReceiptFormatter.resolveReceiptNoteDisplay(entry, relatedCredit)
            }
            if (visible(ReceiptElementId.NOTES) && resolvedReceiptNote.isNotBlank()) {
                val notesSizeSp = receiptPrefs.resolvedFontSizeSp(ReceiptElementId.NOTES)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Catatan: $resolvedReceiptNote",
                    fontFamily = fontFam(ReceiptElementId.NOTES),
                    fontSize = notesSizeSp.sp,
                    lineHeight = (notesSizeSp * 1.3f).sp,
                    fontWeight = if (entry.creditId.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                    color = paperInk.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_notes_row")
                )
            }

            if (visible(ReceiptElementId.FOOTER_NOTE)) {
                val footerSizeSp = receiptPrefs.resolvedFontSizeSp(ReceiptElementId.FOOTER_NOTE)
                ReceiptStyledDivider(
                    style = receiptPrefs.dividerStyle,
                    inkColor = paperInk,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                val footer = profile?.receiptFooterNote?.takeIf { it.isNotBlank() }
                    ?: "Simpan Kwitansi Digital Ini Sebagai Bukti Yang Sah"
                Text(
                    text = footer,
                    fontFamily = fontFam(ReceiptElementId.FOOTER_NOTE),
                    fontSize = footerSizeSp.sp,
                    lineHeight = (footerSizeSp * 1.3f).sp,
                    color = paperInk.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("receipt_footer_row")
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    inkColor: Color
) {
    val lineHeight = (fontSize.value * 1.28f).sp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = inkColor.copy(alpha = 0.72f),
            modifier = Modifier.weight(0.95f, fill = false)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = inkColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.15f, fill = false)
        )
    }
}

@Composable
private fun ReceiptStyledDivider(
    style: ReceiptDividerStyle,
    inkColor: Color,
    modifier: Modifier = Modifier
) {
    val lineColor = inkColor.copy(alpha = 0.30f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (style == ReceiptDividerStyle.DOUBLE) 6.dp else 2.dp)
    ) {
        when (style) {
            ReceiptDividerStyle.DASHED -> {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }
            ReceiptDividerStyle.SOLID -> {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2f
                )
            }
            ReceiptDividerStyle.DOUBLE -> {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, 1.5f),
                    end = Offset(size.width, 1.5f),
                    strokeWidth = 1.6f
                )
                drawLine(
                    color = lineColor,
                    start = Offset(0f, size.height - 1.5f),
                    end = Offset(size.width, size.height - 1.5f),
                    strokeWidth = 1.6f
                )
            }
        }
    }
}
