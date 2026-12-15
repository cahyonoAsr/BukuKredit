package com.bukukredit.bukukredit.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.CreditMarginBasis
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

data class CreditQuoteResult(
    val frequency: InstallmentFrequency,
    val cashPrice: Long,
    val downPayment: Long,
    val ratePercentPerPeriod: Double,
    val marginPercent: Double,
    val marginAmount: Long,
    val totalCreditPrice: Long,
    val financedPrincipal: Long,
    val tenor: Long,
    val rawPerInstallment: Long,
    val perInstallment: Long
)

data class CreditDraftPrefill(
    val productId: String? = null,
    val cashPrice: Long? = null,
    val totalPrice: Long? = null,
    val downPayment: Long? = null,
    val frequency: InstallmentFrequency? = null,
    val tenor: Long? = null
)

/**
 * Menghitung simulasi kredit / hutang piutang berdasarkan persentase per periode:
 * - Harian: [ratePercentPerPeriod] % per 1 hari (total % = rate × tenor hari)
 * - Mingguan: [ratePercentPerPeriod] % per 7 hari (total % = rate × tenor minggu)
 * - Bulanan: [ratePercentPerPeriod] % per 30 hari (total % = rate × tenor bulan)
 */
fun calculateCreditQuote(
    cashPrice: Long,
    downPayment: Long,
    ratePercentPerPeriod: Double,
    tenor: Long,
    frequency: InstallmentFrequency,
    basis: CreditMarginBasis,
    roundToThousand: Boolean
): CreditQuoteResult {
    val safeCash = cashPrice.coerceAtLeast(0L)
    val safeDp = downPayment.coerceAtLeast(0L)
    val safeRatePerPeriod = ratePercentPerPeriod.coerceIn(0.0, 500.0)
    val safeTenor = tenor.coerceIn(1L, 3650L)
    val totalMarginPercent = safeRatePerPeriod * safeTenor.toDouble()

    val marginAmount: Long
    val totalCreditPrice: Long
    val financedPrincipal: Long

    when (basis) {
        CreditMarginBasis.FROM_CASH_PRICE -> {
            marginAmount = (safeCash * (totalMarginPercent / 100.0)).roundToLong()
            totalCreditPrice = safeCash + marginAmount
            financedPrincipal = (totalCreditPrice - safeDp).coerceAtLeast(0L)
        }
        CreditMarginBasis.FROM_FINANCED_PRINCIPAL -> {
            val basePrincipal = (safeCash - safeDp).coerceAtLeast(0L)
            marginAmount = (basePrincipal * (totalMarginPercent / 100.0)).roundToLong()
            financedPrincipal = basePrincipal + marginAmount
            totalCreditPrice = safeDp.coerceAtMost(safeCash) + financedPrincipal
        }
    }

    val rawPerInstallment = if (financedPrincipal <= 0L) {
        0L
    } else {
        ceil(financedPrincipal.toDouble() / safeTenor.toDouble()).toLong()
    }
    val perInstallment = if (roundToThousand && rawPerInstallment > 0L) {
        ((rawPerInstallment + 999L) / 1000L) * 1000L
    } else {
        rawPerInstallment
    }

    return CreditQuoteResult(
        frequency = frequency,
        cashPrice = safeCash,
        downPayment = safeDp,
        ratePercentPerPeriod = safeRatePerPeriod,
        marginPercent = totalMarginPercent,
        marginAmount = marginAmount,
        totalCreditPrice = totalCreditPrice,
        financedPrincipal = financedPrincipal,
        tenor = safeTenor,
        rawPerInstallment = rawPerInstallment,
        perInstallment = perInstallment
    )
}

fun calculateCreditQuoteFromPreferences(
    cashPrice: Long,
    downPayment: Long,
    tenor: Long,
    frequency: InstallmentFrequency,
    calculatorRates: CalculatorRatePreferences
): CreditQuoteResult {
    return calculateCreditQuote(
        cashPrice = cashPrice,
        downPayment = downPayment,
        ratePercentPerPeriod = calculatorRates.rateFor(frequency),
        tenor = tenor,
        frequency = frequency,
        basis = calculatorRates.marginBasis,
        roundToThousand = calculatorRates.roundToThousand
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditCalculatorSheet(
    products: List<ProductItem>,
    storeName: String,
    canCreateCredit: Boolean,
    appMode: AppOperatingMode = AppOperatingMode.KREDIT,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    onSaveCalculatorRates: (CalculatorRatePreferences) -> Unit = {},
    onDismiss: () -> Unit,
    onCreateCreditFromQuote: (CreditDraftPrefill) -> Unit,
    onMessage: (String) -> Unit
) {
    val isHutangMode = appMode == AppOperatingMode.HUTANG_PIUTANG
    val playSound = LocalAppSoundPlayer.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseCorner = (appearance.cornerStyle.baseRadiusDp + 8).coerceIn(14, 30).dp
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    var selectedProduct by remember { mutableStateOf<ProductItem?>(null) }
    var productMenuOpen by remember { mutableStateOf(false) }

    var cashPriceText by remember { mutableStateOf("2000000") }
    var downPaymentText by remember { mutableStateOf("0") }
    var activeFreq by remember(calculatorRates.selectedFrequency) {
        mutableStateOf(calculatorRates.selectedFrequency)
    }
    var marginBasis by remember(calculatorRates.marginBasis) {
        mutableStateOf(calculatorRates.marginBasis)
    }
    var roundToThousand by remember(calculatorRates.roundToThousand) {
        mutableStateOf(calculatorRates.roundToThousand)
    }

    val tenorByFreq = remember {
        mutableStateMapOf(
            InstallmentFrequency.DAILY to "30",
            InstallmentFrequency.WEEKLY to "12",
            InstallmentFrequency.MONTHLY to "6"
        )
    }

    val cashPriceVal = cashPriceText.toLongOrNull() ?: 0L
    val dpVal = downPaymentText.toLongOrNull() ?: 0L

    fun persistDisplayOptions(
        freq: InstallmentFrequency = activeFreq,
        basis: CreditMarginBasis = marginBasis,
        round: Boolean = roundToThousand
    ) {
        onSaveCalculatorRates(
            calculatorRates.copy(
                selectedFrequency = freq,
                marginBasis = basis,
                roundToThousand = round
            )
        )
    }

    val activePercentText = CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(activeFreq))
    val activeTenorText = tenorByFreq[activeFreq].orEmpty()

    val quotesByFreq = InstallmentFrequency.entries.associateWith { freq ->
        calculateCreditQuote(
            cashPrice = cashPriceVal,
            downPayment = dpVal,
            ratePercentPerPeriod = calculatorRates.rateFor(freq),
            tenor = tenorByFreq[freq].orEmpty().toLongOrNull() ?: 1L,
            frequency = freq,
            basis = marginBasis,
            roundToThousand = roundToThousand
        )
    }
    val activeQuote = quotesByFreq.getValue(activeFreq)
    val quoteMessage = remember(selectedProduct, quotesByFreq, activeFreq, storeName, isHutangMode) {
        buildCalculatorShareText(
            storeName = storeName,
            productName = selectedProduct?.name,
            quotes = quotesByFreq,
            activeQuote = activeQuote,
            isHutangMode = isHutangMode
        )
    }

    val dialogProperties = remember(isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = dialogProperties
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxPopupHeight = if (maxHeight < 440.dp) {
                    maxHeight
                } else {
                    (maxHeight * 0.88f).coerceAtMost(640.dp)
                }
                MonetPopupContainer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(min = 280.dp, max = 540.dp)
                        .heightIn(max = maxPopupHeight)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {})
                        }
                        .testTag("credit_calculator_floating_popup"),
                    cornerRadiusDp = baseCorner,
                    shape = RoundedCornerShape(baseCorner)
                ) {
                    val scheme = MaterialTheme.colorScheme
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)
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
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHutangMode) "Kalkulator Hutang Piutang" else "Kalkulator Harga Kredit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Simulasi bunga harian, mingguan & bulanan",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_calculator_popup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup kalkulator",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // === SCROLLABLE CALCULATOR CONTENT ===
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

            // Optional Catalog Product / Paket Pinjaman Picker
            if (products.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = productMenuOpen,
                    onExpandedChange = { productMenuOpen = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedProduct?.let {
                            val baseLbl = if (isHutangMode) "Pokok" else "Tunai"
                            "${it.name} ($baseLbl ${FormatUtils.formatShortRupiah(it.cashPrice)})"
                        } ?: if (isHutangMode) {
                            "Input Manual / Pilih dari Paket Pinjaman"
                        } else {
                            "Input Manual / Pilih dari Katalog Barang"
                        },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isHutangMode) "Paket Pinjaman (Opsional)" else "Barang (Opsional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productMenuOpen) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("calc_product_picker")
                    )
                    ExposedDropdownMenu(
                        expanded = productMenuOpen,
                        onDismissRequest = { productMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isHutangMode) "Input Nominal Manual" else "Input Harga Manual") },
                            onClick = {
                                selectedProduct = null
                                productMenuOpen = false
                            }
                        )
                        products.forEach { prod ->
                            DropdownMenuItem(
                                text = {
                                    val baseLbl = if (isHutangMode) "Pokok" else "Tunai"
                                    Text("${prod.name} • $baseLbl ${FormatUtils.formatRupiah(prod.cashPrice)}")
                                },
                                onClick = {
                                    selectedProduct = prod
                                    val baseCash = if (prod.cashPrice > 0L) prod.cashPrice else prod.defaultCreditPrice
                                    if (baseCash > 0L) cashPriceText = baseCash.toString()
                                    productMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // Cash Price / Pokok Pinjaman & DP / Potongan Inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = cashPriceText,
                    onValueChange = { input ->
                        cashPriceText = input.filter(Char::isDigit)
                    },
                    label = { Text(if (isHutangMode) "Pokok Pinjaman (Rp)" else "Harga Tunai (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("calc_cash_price_input")
                )
                OutlinedTextField(
                    value = downPaymentText,
                    onValueChange = { input ->
                        downPaymentText = input.filter(Char::isDigit)
                    },
                    label = { Text(if (isHutangMode) "Potongan / Awal (Rp)" else "DP / Muka (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_dp_input")
                )
            }

            // Quick DP% / Potongan Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isHutangMode) "Awal:" else "DP:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(0, 10, 20, 30).forEach { dpPct ->
                    val targetDp = (cashPriceVal * dpPct / 100L)
                    FilterChip(
                        selected = dpVal == targetDp && (dpPct > 0 || dpVal == 0L),
                        onClick = {
                            playSound(SoundEvent.CALCULATOR_TAP)
                            downPaymentText = targetDp.toString()
                        },
                        label = {
                            Text(
                                if (dpPct == 0) {
                                    if (isHutangMode) "Tanpa Potongan" else "Tanpa DP"
                                } else {
                                    "$dpPct%"
                                }
                            )
                        }
                    )
                }
            }

            // Frequency Selector (tersimpan otomatis & berlaku ke seluruh perhitungan Kredit & Hutang)
            Text(
                if (isHutangMode) "Pilih Pola Angsuran & Persentase Tersimpan" else "Pilih Pola Cicilan & Persentase Tersimpan",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InstallmentFrequency.entries.forEach { freq ->
                    val isSelected = activeFreq == freq
                    val shortUnit = when (freq) {
                        InstallmentFrequency.DAILY -> "1hr"
                        InstallmentFrequency.WEEKLY -> "7hr"
                        InstallmentFrequency.MONTHLY -> "30hr"
                    }
                    Surface(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clickable {
                                playSound(SoundEvent.CALCULATOR_TAP)
                                activeFreq = freq
                                persistDisplayOptions(freq = freq)
                            }
                            .testTag("calc_freq_${freq.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = freq.labelId,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(freq))}%/$shortUnit",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Locked per-period % (hanya bisa diedit lewat Akun dengan PIN) + Editable Tenor
            val periodLabel = calculatorRates.periodUnitLabel(activeFreq)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = activePercentText,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Bunga Terkunci ($periodLabel)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Bunga terkunci",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    suffix = { Text("%") },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLeadingIconColor = MaterialTheme.colorScheme.primary,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledSuffixColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("calc_percent_input")
                )
                OutlinedTextField(
                    value = activeTenorText,
                    onValueChange = { raw ->
                        tenorByFreq[activeFreq] = raw.filter(Char::isDigit).take(4)
                    },
                    label = { Text("Jumlah (${activeFreq.unitLabel})") },
                    suffix = { Text("x") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("calc_tenor_input")
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Bunga terkunci (${CalculatorRatePreferences.formatRateNumber(calculatorRates.dailyPercentPerDay)}%/1 hr • ${CalculatorRatePreferences.formatRateNumber(calculatorRates.weeklyPercentPer7Days)}%/7 hr • ${CalculatorRatePreferences.formatRateNumber(calculatorRates.monthlyPercentPer30Days)}%/30 hr). Hanya dapat diubah oleh Super User di menu Akun (Proteksi Transaksi Sensitif PIN AI).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Calculation Basis & Rounding Toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CreditMarginBasis.entries.forEach { basis ->
                    val basisLabel = when {
                        isHutangMode && basis == CreditMarginBasis.FROM_CASH_PRICE -> "Dari Pokok Pinjaman"
                        isHutangMode && basis == CreditMarginBasis.FROM_FINANCED_PRINCIPAL -> "Dari Sisa Piutang"
                        else -> basis.labelId
                    }
                    FilterChip(
                        selected = marginBasis == basis,
                        onClick = {
                            playSound(SoundEvent.CALCULATOR_TAP)
                            marginBasis = basis
                            persistDisplayOptions(basis = basis)
                        },
                        label = { Text(basisLabel) }
                    )
                }
                FilterChip(
                    selected = roundToThousand,
                    onClick = {
                        playSound(SoundEvent.CALCULATOR_TAP)
                        val next = !roundToThousand
                        roundToThousand = next
                        persistDisplayOptions(round = next)
                    },
                    label = { Text("Bulatkan Rp 1.000") }
                )
            }

            // Highlight Quote Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calc_result_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isHutangMode) {
                            "Estimasi Angsuran ${activeFreq.labelId} (${activeQuote.tenor}x)"
                        } else {
                            "Estimasi Cicilan ${activeFreq.labelId} (${activeQuote.tenor}x)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${FormatUtils.formatRupiah(activeQuote.perInstallment)} / ${activeFreq.unitLabel}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("calc_installment_result")
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    QuoteMetricRow(
                        if (isHutangMode) "Total Pengembalian" else "Total Harga Kredit",
                        FormatUtils.formatRupiah(activeQuote.totalCreditPrice)
                    )
                    QuoteMetricRow(
                        "${if (isHutangMode) "Jasa / Bunga" else "Margin"} (${formatPercentDisplay(activeQuote.ratePercentPerPeriod)}% $periodLabel × ${activeQuote.tenor} = ${formatPercentDisplay(activeQuote.marginPercent)}%)",
                        "+${FormatUtils.formatRupiah(activeQuote.marginAmount)}"
                    )
                    QuoteMetricRow(
                        if (isHutangMode) "Potongan / Bayar Awal" else "Uang Muka (DP)",
                        FormatUtils.formatRupiah(activeQuote.downPayment)
                    )
                    QuoteMetricRow(
                        if (isHutangMode) "Sisa Pokok Piutang" else "Sisa Pokok Dicicil",
                        FormatUtils.formatRupiah(activeQuote.financedPrincipal)
                    )
                    if (roundToThousand && activeQuote.perInstallment != activeQuote.rawPerInstallment) {
                        Text(
                            text = "Dibulatkan ke ribuan terdekat (angsuran terakhir menyesuaikan sisa).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Quick 3-Frequency Comparison Summary
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Perbandingan Cepat (Ketuk untuk Pilih)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    InstallmentFrequency.entries.forEach { freq ->
                        val q = quotesByFreq.getValue(freq)
                        val isCurrent = freq == activeFreq
                        val unitShort = when (freq) {
                            InstallmentFrequency.DAILY -> "1 hr"
                            InstallmentFrequency.WEEKLY -> "7 hr"
                            InstallmentFrequency.MONTHLY -> "30 hr"
                        }
                        Surface(
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeFreq = freq
                                    persistDisplayOptions(freq = freq)
                                }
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
                                        text = "${freq.labelId} • ${q.tenor}x (${formatPercentDisplay(q.ratePercentPerPeriod)}%/$unitShort = ${formatPercentDisplay(q.marginPercent)}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = if (isHutangMode) {
                                            "Total Kembali: ${FormatUtils.formatRupiah(q.totalCreditPrice)}"
                                        } else {
                                            "Total Kredit: ${FormatUtils.formatRupiah(q.totalCreditPrice)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${FormatUtils.formatRupiah(q.perInstallment)}/${freq.unitLabel}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

                }

                Spacer(modifier = Modifier.height(10.dp))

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

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(quoteMessage))
                                onMessage(
                                    if (isHutangMode) "Simulasi hutang piutang disalin ke clipboard"
                                    else "Simulasi harga kredit disalin ke clipboard"
                                )
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("calc_copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Salin simulasi",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, quoteMessage)
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(
                                            sendIntent,
                                            if (isHutangMode) "Bagikan Simulasi Hutang Piutang" else "Bagikan Harga Kredit"
                                        )
                                    )
                                }.onFailure {
                                    onMessage("Tidak ada aplikasi untuk membagikan simulasi.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calc_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bagikan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (canCreateCredit && activeQuote.totalCreditPrice > 0L) {
                        Button(
                            onClick = {
                                onCreateCreditFromQuote(
                                    CreditDraftPrefill(
                                        productId = selectedProduct?.id,
                                        cashPrice = activeQuote.cashPrice,
                                        totalPrice = activeQuote.totalCreditPrice,
                                        downPayment = activeQuote.downPayment.coerceAtMost(activeQuote.totalCreditPrice),
                                        frequency = activeQuote.frequency,
                                        tenor = activeQuote.tenor
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("calc_create_credit_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHutangMode) {
                                    "Catat Jadi Hutang ${activeFreq.labelId} (${activeQuote.tenor}x)"
                                } else {
                                    "Catat Jadi Kredit ${activeFreq.labelId} (${activeQuote.tenor}x)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun QuoteMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var hasSeparator = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if ((ch == '.' || ch == ',') && !hasSeparator) {
            sb.append(ch)
            hasSeparator = true
        }
    }
    return sb.toString()
}

private fun formatPercentDisplay(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

private fun buildCalculatorShareText(
    storeName: String,
    productName: String?,
    quotes: Map<InstallmentFrequency, CreditQuoteResult>,
    activeQuote: CreditQuoteResult,
    isHutangMode: Boolean = false
): String {
    val title = storeName.ifBlank { "BukuKredit" }
    return buildString {
        if (isHutangMode) {
            appendLine("*SIMULASI HUTANG PIUTANG - $title*")
            if (!productName.isNullOrBlank()) {
                appendLine("Paket Pinjaman: $productName")
            }
            appendLine("Pokok Pinjaman: ${FormatUtils.formatRupiah(activeQuote.cashPrice)}")
            if (activeQuote.downPayment > 0L) {
                appendLine("Potongan / Bayar Awal: ${FormatUtils.formatRupiah(activeQuote.downPayment)}")
            }
            appendLine("--------------------------------")
            InstallmentFrequency.entries.forEach { freq ->
                val q = quotes.getValue(freq)
                val periodTag = when (freq) {
                    InstallmentFrequency.DAILY -> "1 hr"
                    InstallmentFrequency.WEEKLY -> "7 hr"
                    InstallmentFrequency.MONTHLY -> "30 hr"
                }
                appendLine(
                    "${freq.labelId} (${q.tenor}x, ${formatPercentDisplay(q.ratePercentPerPeriod)}%/$periodTag = ${formatPercentDisplay(q.marginPercent)}%): " +
                        "${FormatUtils.formatRupiah(q.perInstallment)}/${freq.unitLabel} | Total ${FormatUtils.formatRupiah(q.totalCreditPrice)}"
                )
            }
        } else {
            appendLine("*SIMULASI HARGA KREDIT - $title*")
            if (!productName.isNullOrBlank()) {
                appendLine("Barang: $productName")
            }
            appendLine("Harga Tunai: ${FormatUtils.formatRupiah(activeQuote.cashPrice)}")
            if (activeQuote.downPayment > 0L) {
                appendLine("Uang Muka (DP): ${FormatUtils.formatRupiah(activeQuote.downPayment)}")
            }
            appendLine("--------------------------------")
            InstallmentFrequency.entries.forEach { freq ->
                val q = quotes.getValue(freq)
                val periodTag = when (freq) {
                    InstallmentFrequency.DAILY -> "1 hr"
                    InstallmentFrequency.WEEKLY -> "7 hr"
                    InstallmentFrequency.MONTHLY -> "30 hr"
                }
                appendLine(
                    "${freq.labelId} (${q.tenor}x, ${formatPercentDisplay(q.ratePercentPerPeriod)}%/$periodTag = ${formatPercentDisplay(q.marginPercent)}%): " +
                        "${FormatUtils.formatRupiah(q.perInstallment)}/${freq.unitLabel} | Total ${FormatUtils.formatRupiah(q.totalCreditPrice)}"
                )
            }
        }
    }
}
