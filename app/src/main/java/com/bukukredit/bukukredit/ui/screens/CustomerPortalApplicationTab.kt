package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.CustomerPortalUiState
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerPortalApplicationTab(
    state: CustomerPortalUiState,
    initialContractType: ContractType,
    fallbackCalculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    onSubmitApplication: (
        contractType: ContractType,
        productId: String,
        productName: String,
        requestedPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        estimatedInstallmentAmount: Long,
        purposeNote: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onCancelApplication: (String) -> Unit = {},
    onDeleteApplication: (String) -> Unit = {},
    onOpenBillsTab: () -> Unit = {},
    onOpenProfileTab: () -> Unit
) {
    val store = state.connectedStore
    val allowCredit = store?.allowCreditOnline ?: true
    val allowLoan = store?.allowLoanOnline ?: true
    val maxTenor = (store?.maxTenorInstallments ?: 24L).coerceIn(1L, 365L)
    val availableLimit = state.limitSummary.availableLimitRupiah
    val activeCalcRates = remember(store, fallbackCalculatorRates) {
        store?.resolveCalculatorRates(fallbackCalculatorRates) ?: fallbackCalculatorRates
    }

    var contractType by remember(initialContractType, allowCredit, allowLoan) {
        val initial = when {
            initialContractType == ContractType.HUTANG && allowLoan -> ContractType.HUTANG
            allowCredit -> ContractType.KREDIT
            else -> ContractType.HUTANG
        }
        mutableStateOf(initial)
    }

    var searchQuery by remember { mutableStateOf("") }
    var loanSearchQuery by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf<ProductItem?>(null) }
    var selectedLoanPackage by remember { mutableStateOf<ProductItem?>(null) }
    var customItemName by remember { mutableStateOf("") }
    var customItemPriceInput by remember { mutableStateOf("") }
    var dpInput by remember { mutableStateOf("0") }
    var loanNominalInput by remember { mutableStateOf("1000000") }
    var frequency by remember { mutableStateOf(activeCalcRates.selectedFrequency) }
    val tenorByFreq = remember(maxTenor) {
        mutableStateMapOf(
            InstallmentFrequency.DAILY to 30L,
            InstallmentFrequency.WEEKLY to 12L,
            InstallmentFrequency.MONTHLY to 6L.coerceAtMost(maxTenor)
        )
    }
    var tenorCount by remember {
        mutableLongStateOf(tenorByFreq[frequency] ?: 6L.coerceAtMost(maxTenor))
    }
    var purposeNote by remember { mutableStateOf("") }
    var agreementChecked by remember { mutableStateOf(false) }
    var signatureBase64 by remember(state.account?.signatureBase64) {
        mutableStateOf(state.account?.signatureBase64.orEmpty())
    }
    var showSignaturePad by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<String?>(null) }
    var feedbackSuccess by remember { mutableStateOf<String?>(null) }

    val creditProducts = remember(state.storeProducts, searchQuery) {
        state.storeProducts
            .filter { it.appModeEnum() != AppOperatingMode.HUTANG_PIUTANG }
            .filter {
                searchQuery.isBlank() ||
                    it.name.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true)
            }
    }

    val allLoanPackages = remember(state.storeProducts) {
        state.storeProducts.filter { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }
    }
    val loanPackages = remember(allLoanPackages, loanSearchQuery) {
        allLoanPackages.filter {
            loanSearchQuery.isBlank() ||
                it.name.contains(loanSearchQuery, ignoreCase = true) ||
                it.category.contains(loanSearchQuery, ignoreCase = true)
        }
    }

    fun maxTenorFor(freq: InstallmentFrequency): Long = when (freq) {
        InstallmentFrequency.DAILY -> maxOf(maxTenor, 150L).coerceAtMost(365L)
        InstallmentFrequency.WEEKLY -> maxOf(maxTenor, 52L).coerceAtMost(365L)
        InstallmentFrequency.MONTHLY -> maxTenor.coerceIn(1L, 365L)
    }

    val effectiveMaxTenor = maxTenorFor(frequency)
    val safeTenor = tenorCount.coerceIn(1L, effectiveMaxTenor)

    val baseCashAmount: Long
    val useCalculatorForPricing: Boolean
    val safeDpInput: Long
    val effectiveProductId: String
    val effectiveProductName: String

    if (contractType == ContractType.KREDIT) {
        val prod = selectedProduct
        if (prod != null) {
            if (prod.cashPrice > 0L) {
                baseCashAmount = prod.cashPrice
                useCalculatorForPricing = true
            } else {
                baseCashAmount = prod.defaultCreditPrice.coerceAtLeast(0L)
                useCalculatorForPricing = false
            }
            effectiveProductId = prod.id
            effectiveProductName = prod.name
        } else {
            baseCashAmount = customItemPriceInput.filter(Char::isDigit).toLongOrNull() ?: 0L
            useCalculatorForPricing = true
            effectiveProductId = "CUSTOM_ONLINE_ITEM"
            effectiveProductName = customItemName.trim().ifBlank { "Pengajuan Kredit Barang" }
        }
        val parsedDp = (dpInput.filter(Char::isDigit).toLongOrNull() ?: 0L).coerceAtLeast(0L)
        safeDpInput = parsedDp.coerceAtMost(baseCashAmount.coerceAtLeast(0L))
    } else {
        val loanPkg = selectedLoanPackage
        safeDpInput = 0L
        if (loanPkg != null) {
            if (loanPkg.cashPrice > 0L) {
                baseCashAmount = loanPkg.cashPrice
                useCalculatorForPricing = true
            } else {
                baseCashAmount = loanPkg.defaultCreditPrice.coerceAtLeast(0L)
                useCalculatorForPricing = false
            }
            effectiveProductId = loanPkg.id
            effectiveProductName = loanPkg.name
        } else {
            baseCashAmount = loanNominalInput.filter(Char::isDigit).toLongOrNull() ?: 0L
            useCalculatorForPricing = true
            effectiveProductId = ContractType.HUTANG_SYNTHETIC_PRODUCT_ID
            effectiveProductName = "Pinjaman Tunai ${FormatUtils.formatRupiah(baseCashAmount)}"
        }
    }

    fun computePortalQuote(freq: InstallmentFrequency, targetTenor: Long): CreditQuoteResult {
        val clampedTenor = targetTenor.coerceIn(1L, maxTenorFor(freq))
        if (useCalculatorForPricing) {
            return calculateCreditQuoteFromPreferences(
                cashPrice = baseCashAmount,
                downPayment = safeDpInput,
                tenor = clampedTenor,
                frequency = freq,
                calculatorRates = activeCalcRates
            )
        }
        val financed = (baseCashAmount - safeDpInput).coerceAtLeast(0L)
        val rawPer = if (financed <= 0L) 0L else ceil(financed.toDouble() / clampedTenor.toDouble()).toLong()
        val roundedPer = if (activeCalcRates.roundToThousand && rawPer > 0L) {
            ((rawPer + 999L) / 1000L) * 1000L
        } else {
            rawPer
        }
        return CreditQuoteResult(
            frequency = freq,
            cashPrice = baseCashAmount,
            downPayment = safeDpInput,
            ratePercentPerPeriod = 0.0,
            marginPercent = 0.0,
            marginAmount = 0L,
            totalCreditPrice = baseCashAmount,
            financedPrincipal = financed,
            tenor = clampedTenor,
            rawPerInstallment = rawPer,
            perInstallment = roundedPer
        )
    }

    val quotesByFreq = InstallmentFrequency.entries.associateWith { freq ->
        val freqTenor = if (freq == frequency) safeTenor else (tenorByFreq[freq] ?: 6L)
        computePortalQuote(freq, freqTenor)
    }
    val activeQuote = quotesByFreq.getValue(frequency)
    val requestedPrice = activeQuote.totalCreditPrice
    val downPayment = activeQuote.downPayment
    val principalFinanced = activeQuote.financedPrincipal
    val estInstallment = activeQuote.perInstallment
    val exceedsLimit = principalFinanced > availableLimit
    val hasValidKtp = (state.account?.ktpNumber?.filter(Char::isDigit)?.length ?: 0) >= 8
    val hasValidRegion = RegionCatalog.normalizeCode(state.account?.regionCode.orEmpty()).isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Available Limit Pill Header
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Sisa Limit Tersedia",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = FormatUtils.formatRupiah(availableLimit),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = state.account?.storeName?.take(18).orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Live Proses Pengajuan Tracker directly inside Ajukan tab
        if (state.applications.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Proses Pengajuan Anda (${state.applications.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.limitSummary.pendingApplicationsCount > 0) {
                            Surface(
                                color = LedgerTokens.DueSoonAmber.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${state.limitSummary.pendingApplicationsCount} Diproses",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LedgerTokens.DueSoonAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    state.applications.take(5).forEach { app ->
                        CustomerApplicationProgressCard(
                            application = app,
                            storeName = state.connectedStore?.storeName ?: state.account?.storeName.orEmpty(),
                            onOpenBills = onOpenBillsTab,
                            onCancel = { onCancelApplication(app.id) },
                            onDelete = { onDeleteApplication(app.id) }
                        )
                    }
                }
            }
        }

        if (!hasValidKtp || !hasValidRegion) {
            item {
                val missingLabel = when {
                    !hasValidKtp && !hasValidRegion -> "Lengkapi NIK KTP & Wilayah terlebih dahulu"
                    !hasValidKtp -> "Lengkapi NIK KTP terlebih dahulu"
                    else -> "Pilih Wilayah domisili terlebih dahulu"
                }
                val missingDesc = when {
                    !hasValidKtp && !hasValidRegion -> "Pengajuan kredit/hutang online membutuhkan NIK KTP aktif dan Wilayah domisili di menu Profil."
                    !hasValidKtp -> "Pengajuan kredit/hutang online membutuhkan NIK KTP aktif di menu Profil."
                    else -> "Biodata wajib memuat Wilayah agar data sinkron ke toko. Silakan pilih Wilayah di menu Profil."
                }
                Surface(
                    color = LedgerTokens.DueSoonAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = LedgerTokens.DueSoonAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = missingLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = missingDesc,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(onClick = onOpenProfileTab) {
                            Text("Profil")
                        }
                    }
                }
            }
        }

        // Mode Switcher: Kredit Barang vs Hutang Tunai
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = contractType == ContractType.KREDIT,
                    onClick = {
                        if (allowCredit) {
                            contractType = ContractType.KREDIT
                            feedbackError = null
                        }
                    },
                    enabled = allowCredit,
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("portal_apply_mode_kredit")
                ) {
                    Text("Kredit Barang")
                }
                SegmentedButton(
                    selected = contractType == ContractType.HUTANG,
                    onClick = {
                        if (allowLoan) {
                            contractType = ContractType.HUTANG
                            feedbackError = null
                        }
                    },
                    enabled = allowLoan,
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("portal_apply_mode_hutang")
                ) {
                    Text("Hutang / Tunai")
                }
            }
        }

        if (contractType == ContractType.KREDIT) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Cari barang di katalog toko...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_catalog_search_input")
                )
            }

            if (creditProducts.isNotEmpty()) {
                items(creditProducts.take(20), key = { it.id }) { prod ->
                    val isSelected = selectedProduct?.id == prod.id
                    PortalProductSelectCard(
                        product = prod,
                        selected = isSelected,
                        availableLimit = availableLimit,
                        calculatorRates = activeCalcRates,
                        activeFrequency = frequency,
                        activeTenor = safeTenor,
                        onClick = {
                            selectedProduct = if (isSelected) null else prod
                            feedbackError = null
                        }
                    )
                }
            } else {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ajukan Barang Khusus (Custom)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Belum ada katalog barang yang cocok. Ketik nama & harga tunai barang — cicilan otomatis dihitung sesuai kalkulator toko.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = customItemName,
                                onValueChange = { customItemName = it },
                                label = { Text("Nama Barang") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customItemPriceInput,
                                onValueChange = { customItemPriceInput = it.filter(Char::isDigit).take(10) },
                                label = { Text("Harga Tunai Barang (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = dpInput,
                    onValueChange = { dpInput = it.filter(Char::isDigit).take(10) },
                    label = { Text("Uang Muka / DP (Rp) — Opsional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_apply_dp_input")
                )
            }
        } else {
            // HUTANG / PINJAMAN TUNAI FORM (tersambung dengan Paket Pinjaman Mode Hutang Piutang)
            if (allLoanPackages.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Paket Pinjaman Toko (${allLoanPackages.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Mode Hutang Piutang",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (allLoanPackages.size > 3) {
                            OutlinedTextField(
                                value = loanSearchQuery,
                                onValueChange = { loanSearchQuery = it },
                                label = { Text("Cari paket pinjaman...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portal_loan_package_search_input")
                            )
                        }
                    }
                }

                items(loanPackages.take(20), key = { "loan_pkg_${it.id}" }) { pkg ->
                    val isSelected = selectedLoanPackage?.id == pkg.id
                    PortalLoanPackageSelectCard(
                        loanPackage = pkg,
                        selected = isSelected,
                        availableLimit = availableLimit,
                        calculatorRates = activeCalcRates,
                        activeFrequency = frequency,
                        activeTenor = safeTenor,
                        onClick = {
                            if (isSelected) {
                                selectedLoanPackage = null
                            } else {
                                selectedLoanPackage = pkg
                                val pkgBase = if (pkg.cashPrice > 0L) pkg.cashPrice else pkg.defaultCreditPrice
                                if (pkgBase > 0L) {
                                    loanNominalInput = pkgBase.toString()
                                }
                                val matchedFreq = when {
                                    pkg.category.contains("harian", ignoreCase = true) -> InstallmentFrequency.DAILY
                                    pkg.category.contains("mingguan", ignoreCase = true) -> InstallmentFrequency.WEEKLY
                                    pkg.category.contains("bulanan", ignoreCase = true) -> InstallmentFrequency.MONTHLY
                                    else -> null
                                }
                                if (matchedFreq != null) {
                                    frequency = matchedFreq
                                    val savedTenor = tenorByFreq[matchedFreq] ?: when (matchedFreq) {
                                        InstallmentFrequency.DAILY -> 30L
                                        InstallmentFrequency.WEEKLY -> 12L
                                        InstallmentFrequency.MONTHLY -> 6L.coerceAtMost(maxTenor)
                                    }
                                    tenorCount = savedTenor.coerceIn(1L, maxTenorFor(matchedFreq))
                                }
                            }
                            feedbackError = null
                        }
                    )
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedLoanPackage != null) {
                                    "Nominal Paket: ${selectedLoanPackage?.name.orEmpty()}"
                                } else {
                                    "Nominal Pinjaman / Hutang Tunai"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedLoanPackage != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = { selectedLoanPackage = null; feedbackError = null },
                                    label = { Text("Nominal Bebas") }
                                )
                            }
                        }
                        val presets = listOf(500_000L, 1_000_000L, 2_000_000L, 3_000_000L, 5_000_000L)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { preset ->
                                val selected = selectedLoanPackage == null &&
                                    loanNominalInput.filter(Char::isDigit).toLongOrNull() == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedLoanPackage = null
                                        loanNominalInput = preset.toString()
                                        feedbackError = null
                                    },
                                    label = { Text(FormatUtils.formatRupiah(preset)) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = loanNominalInput,
                            onValueChange = {
                                selectedLoanPackage = null
                                loanNominalInput = it.filter(Char::isDigit).take(10)
                                feedbackError = null
                            },
                            label = { Text("Nominal Pinjaman Diterima (Rp)") },
                            supportingText = {
                                if (useCalculatorForPricing) {
                                    val rateStr = CalculatorRatePreferences.formatRateNumber(activeQuote.ratePercentPerPeriod)
                                    val totalPctStr = CalculatorRatePreferences.formatRateNumber(activeQuote.marginPercent)
                                    Text("Sinkron Kalkulator: $rateStr% ${activeCalcRates.periodUnitLabel(frequency)} × $safeTenor = $totalPctStr% • Total pengembalian: ${FormatUtils.formatRupiah(requestedPrice)}")
                                } else {
                                    Text("Total pengembalian paket: ${FormatUtils.formatRupiah(requestedPrice)} • Masuk ke Mode Hutang Piutang")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_loan_nominal_input")
                        )
                    }
                }
            }
        }

        // Tenor & Installment Simulator Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Simulasi Cicilan & Tenor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Sinkron Kalkulator",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // Frequency Selector showing exact synced % per 1hr / 7hr / 30hr
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InstallmentFrequency.entries.forEach { freq ->
                            val isSelected = frequency == freq
                            val shortUnit = when (freq) {
                                InstallmentFrequency.DAILY -> "1hr"
                                InstallmentFrequency.WEEKLY -> "7hr"
                                InstallmentFrequency.MONTHLY -> "30hr"
                            }
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        frequency = freq
                                        val savedTenor = tenorByFreq[freq] ?: when (freq) {
                                            InstallmentFrequency.DAILY -> 30L
                                            InstallmentFrequency.WEEKLY -> 12L
                                            InstallmentFrequency.MONTHLY -> 6L.coerceAtMost(maxTenor)
                                        }
                                        tenorCount = savedTenor.coerceIn(1L, maxTenorFor(freq))
                                    }
                                    .testTag("portal_freq_${freq.name.lowercase()}")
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
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${CalculatorRatePreferences.formatRateNumber(activeCalcRates.rateFor(freq))}%/$shortUnit",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    val tenorOptions = when (frequency) {
                        InstallmentFrequency.DAILY -> (10L..150L step 10L).filter { it <= effectiveMaxTenor }
                        InstallmentFrequency.WEEKLY -> listOf(4L, 8L, 12L, 16L, 20L, 24L, 36L, 48L).filter { it <= effectiveMaxTenor }
                        InstallmentFrequency.MONTHLY -> listOf(3L, 6L, 10L, 12L, 18L, 24L).filter { it <= effectiveMaxTenor }
                    }.ifEmpty { listOf(effectiveMaxTenor) }

                    Text(
                        text = when (frequency) {
                            InstallmentFrequency.DAILY -> "Pilih Tenor Harian (kelipatan 10: 10 s/d 150 hari)"
                            InstallmentFrequency.WEEKLY -> "Pilih Tenor Mingguan"
                            InstallmentFrequency.MONTHLY -> "Pilih Tenor Bulanan"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tenorOptions.forEach { t ->
                            FilterChip(
                                selected = safeTenor == t,
                                onClick = {
                                    tenorCount = t
                                    tenorByFreq[frequency] = t
                                },
                                label = {
                                    Text(
                                        when (frequency) {
                                            InstallmentFrequency.DAILY -> "$t hr"
                                            InstallmentFrequency.WEEKLY -> "$t mg"
                                            InstallmentFrequency.MONTHLY -> "$t bln"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("portal_tenor_${frequency.name.lowercase()}_$t")
                            )
                        }
                    }

                    // Highlight Payment Amount Banner (synced with store calculator)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portal_calc_installment_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Jumlah Harus Dibayar (${safeTenor}x ${frequency.labelId})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${FormatUtils.formatRupiah(estInstallment)} / ${frequency.unitLabel}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (useCalculatorForPricing && baseCashAmount > 0L) {
                                val rStr = CalculatorRatePreferences.formatRateNumber(activeQuote.ratePercentPerPeriod)
                                val tStr = CalculatorRatePreferences.formatRateNumber(activeQuote.marginPercent)
                                Text(
                                    text = "Tarif Kalkulator: $rStr% ${activeCalcRates.periodUnitLabel(frequency)} × $safeTenor = $tStr% (${activeCalcRates.marginBasis.labelId})" +
                                        if (activeCalcRates.roundToThousand) " • Bulat Rp 1.000" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    // Quick 3-Frequency Comparison (Per Hari / Per Minggu / Per Bulan)
                    if (baseCashAmount > 0L) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Perbandingan Bayar (Harian / Mingguan / Bulanan)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                InstallmentFrequency.entries.forEach { freq ->
                                    val q = quotesByFreq.getValue(freq)
                                    val isCurrent = freq == frequency
                                    val unitShort = when (freq) {
                                        InstallmentFrequency.DAILY -> "1 hr"
                                        InstallmentFrequency.WEEKLY -> "7 hr"
                                        InstallmentFrequency.MONTHLY -> "30 hr"
                                    }
                                    Surface(
                                        color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                frequency = freq
                                                tenorCount = q.tenor
                                                tenorByFreq[freq] = q.tenor
                                            }
                                            .testTag("portal_compare_${freq.name.lowercase()}")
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
                                                    text = "${freq.labelId} • ${q.tenor}x (${CalculatorRatePreferences.formatRateNumber(q.ratePercentPerPeriod)}%/$unitShort = ${CalculatorRatePreferences.formatRateNumber(q.marginPercent)}%)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    text = "Total: ${FormatUtils.formatRupiah(q.totalCreditPrice)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${FormatUtils.formatRupiah(q.perInstallment)}/${freq.unitLabel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    SummaryMetricRow(
                        if (contractType == ContractType.HUTANG) "Pokok Pinjaman Diterima" else "Harga Tunai / Dasar",
                        FormatUtils.formatRupiah(baseCashAmount)
                    )
                    if (activeQuote.marginAmount > 0L) {
                        SummaryMetricRow(
                            "${if (contractType == ContractType.HUTANG) "Jasa / Bunga" else "Margin Kredit"} (${CalculatorRatePreferences.formatRateNumber(activeQuote.marginPercent)}%)",
                            "+${FormatUtils.formatRupiah(activeQuote.marginAmount)}"
                        )
                    }
                    SummaryMetricRow("Total Harga / Pengembalian", FormatUtils.formatRupiah(requestedPrice))
                    if (downPayment > 0L) {
                        SummaryMetricRow("Uang Muka (DP)", FormatUtils.formatRupiah(downPayment))
                    }
                    SummaryMetricRow("Pokok Menggunakan Limit", FormatUtils.formatRupiah(principalFinanced), highlight = exceedsLimit)
                    SummaryMetricRow(
                        "Harus Dibayar (${safeTenor}x ${frequency.labelId})",
                        "${FormatUtils.formatRupiah(estInstallment)} / ${frequency.unitLabel}",
                        boldValue = true
                    )

                    if (exceedsLimit) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nominal pokok (${FormatUtils.formatRupiah(principalFinanced)}) melebihi sisa limit Anda (${FormatUtils.formatRupiah(availableLimit)}). Tambahkan DP atau kurangi nominal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = purposeNote,
                        onValueChange = { purposeNote = it.take(250) },
                        label = { Text("Catatan / Keperluan (opsional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Digital Signature Preview & Button
                    val sigBitmap = rememberDecodedImageBitmap(signatureBase64)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tanda Tangan Persetujuan Pelanggan",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (sigBitmap != null) "Tanda tangan siap dilampirkan di perjanjian" else "Belum ada tanda tangan digital",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sigBitmap != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (sigBitmap != null) {
                                Image(
                                    bitmap = sigBitmap,
                                    contentDescription = "Tanda tangan pelanggan",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 38.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            OutlinedButton(
                                onClick = { showSignaturePad = true },
                                modifier = Modifier.testTag("portal_apply_signature_button")
                            ) {
                                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (sigBitmap != null) "Ubah" else "TTD")
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { agreementChecked = !agreementChecked }
                    ) {
                        Checkbox(
                            checked = agreementChecked,
                            onCheckedChange = { agreementChecked = it },
                            modifier = Modifier.testTag("portal_apply_agreement_checkbox")
                        )
                        Text(
                            text = "Saya menyetujui ketentuan perjanjian kredit/hutang dan kesanggupan membayar angsuran tepat waktu kepada ${state.account?.storeName.orEmpty()}.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (!feedbackError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedbackError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (!feedbackSuccess.isNullOrBlank()) {
                        Surface(
                            color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.45f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedbackSuccess!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTokens.InflowGreen,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            feedbackError = null
                            feedbackSuccess = null
                            when {
                                !hasValidKtp -> feedbackError = "Lengkapi NIK KTP di menu Profil terlebih dahulu."
                                !hasValidRegion -> feedbackError = "Pilih Wilayah domisili di menu Profil terlebih dahulu."
                                requestedPrice <= 0L -> feedbackError = "Pilih barang atau masukkan nominal pengajuan."
                                exceedsLimit -> feedbackError = "Nominal pokok melebihi sisa limit tersedia."
                                !agreementChecked -> feedbackError = "Centang persetujuan perjanjian terlebih dahulu."
                                else -> {
                                    onSubmitApplication(
                                        contractType,
                                        effectiveProductId,
                                        effectiveProductName,
                                        requestedPrice,
                                        downPayment,
                                        frequency,
                                        safeTenor,
                                        estInstallment,
                                        purposeNote,
                                        signatureBase64
                                    ) { ok, msg ->
                                        if (ok) {
                                            feedbackSuccess = msg
                                            purposeNote = ""
                                            agreementChecked = false
                                        } else {
                                            feedbackError = msg
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !state.isBusy && !exceedsLimit && requestedPrice > 0L,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("portal_submit_application_button")
                    ) {
                        if (state.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mengirim Pengajuan...")
                        } else {
                            Icon(Icons.Rounded.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (contractType == ContractType.HUTANG) "Ajukan Pinjaman / Hutang Online"
                                else "Ajukan Kredit Barang Online"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            title = "Tanda Tangan Persetujuan Pengajuan",
            onDismiss = { showSignaturePad = false },
            onSave = { encoded ->
                signatureBase64 = encoded
                showSignaturePad = false
            }
        )
    }
}

@Composable
private fun PortalProductSelectCard(
    product: ProductItem,
    selected: Boolean,
    availableLimit: Long,
    calculatorRates: CalculatorRatePreferences,
    activeFrequency: InstallmentFrequency,
    activeTenor: Long,
    onClick: () -> Unit
) {
    val bmp = rememberDecodedImageBitmap(product.photoBase64)
    val quote = remember(product.id, product.cashPrice, product.defaultCreditPrice, calculatorRates, activeFrequency, activeTenor) {
        if (product.cashPrice > 0L) {
            calculateCreditQuoteFromPreferences(
                cashPrice = product.cashPrice,
                downPayment = 0L,
                tenor = activeTenor,
                frequency = activeFrequency,
                calculatorRates = calculatorRates
            )
        } else {
            val total = product.defaultCreditPrice.coerceAtLeast(0L)
            val raw = if (total <= 0L) 0L else ceil(total.toDouble() / activeTenor.coerceAtLeast(1L).toDouble()).toLong()
            val per = if (calculatorRates.roundToThousand && raw > 0L) ((raw + 999L) / 1000L) * 1000L else raw
            CreditQuoteResult(
                frequency = activeFrequency,
                cashPrice = total,
                downPayment = 0L,
                ratePercentPerPeriod = 0.0,
                marginPercent = 0.0,
                marginAmount = 0L,
                totalCreditPrice = total,
                financedPrincipal = total,
                tenor = activeTenor,
                rawPerInstallment = raw,
                perInstallment = per
            )
        }
    }
    val creditPrice = quote.totalCreditPrice
    val fitsLimit = creditPrice <= availableLimit

    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("portal_product_card_${product.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = product.name,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.category} • Stok: ${product.stock}" +
                        if (product.cashPrice > 0L) " • Tunai: ${FormatUtils.formatShortRupiah(product.cashPrice)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${FormatUtils.formatRupiah(quote.perInstallment)}/${activeFrequency.unitLabel} (${activeTenor}x) • Total ${FormatUtils.formatShortRupiah(creditPrice)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (fitsLimit) MaterialTheme.colorScheme.primary else LedgerTokens.DueSoonAmber
                )
                if (!fitsLimit) {
                    Text(
                        text = "Perlu DP min. ${FormatUtils.formatRupiah((creditPrice - availableLimit).coerceAtLeast(0L))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTokens.DueSoonAmber
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Barang dipilih",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PortalLoanPackageSelectCard(
    loanPackage: ProductItem,
    selected: Boolean,
    availableLimit: Long,
    calculatorRates: CalculatorRatePreferences,
    activeFrequency: InstallmentFrequency,
    activeTenor: Long,
    onClick: () -> Unit
) {
    val bmp = rememberDecodedImageBitmap(loanPackage.photoBase64)
    val quote = remember(
        loanPackage.id,
        loanPackage.cashPrice,
        loanPackage.defaultCreditPrice,
        calculatorRates,
        activeFrequency,
        activeTenor
    ) {
        if (loanPackage.cashPrice > 0L) {
            calculateCreditQuoteFromPreferences(
                cashPrice = loanPackage.cashPrice,
                downPayment = 0L,
                tenor = activeTenor,
                frequency = activeFrequency,
                calculatorRates = calculatorRates
            )
        } else {
            val total = loanPackage.defaultCreditPrice.coerceAtLeast(0L)
            val raw = if (total <= 0L) 0L else ceil(total.toDouble() / activeTenor.coerceAtLeast(1L).toDouble()).toLong()
            val per = if (calculatorRates.roundToThousand && raw > 0L) ((raw + 999L) / 1000L) * 1000L else raw
            CreditQuoteResult(
                frequency = activeFrequency,
                cashPrice = total,
                downPayment = 0L,
                ratePercentPerPeriod = 0.0,
                marginPercent = 0.0,
                marginAmount = 0L,
                totalCreditPrice = total,
                financedPrincipal = total,
                tenor = activeTenor,
                rawPerInstallment = raw,
                perInstallment = per
            )
        }
    }
    val totalReturn = quote.totalCreditPrice
    val fitsLimit = totalReturn <= availableLimit

    Surface(
        color = if (selected) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("portal_loan_package_card_${loanPackage.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = loanPackage.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = loanPackage.name,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = loanPackage.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val catLabel = loanPackage.category.ifBlank { "Bulanan" }
                val pokokLabel = if (loanPackage.cashPrice > 0L) {
                    "Pokok: ${FormatUtils.formatShortRupiah(loanPackage.cashPrice)}"
                } else {
                    "Total: ${FormatUtils.formatShortRupiah(loanPackage.defaultCreditPrice)}"
                }
                Text(
                    text = "$catLabel • $pokokLabel" +
                        if (loanPackage.stock > 0L) " • Kuota: ${loanPackage.stock}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${FormatUtils.formatRupiah(quote.perInstallment)}/${activeFrequency.unitLabel} (${activeTenor}x) • Total ${FormatUtils.formatShortRupiah(totalReturn)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (fitsLimit) MaterialTheme.colorScheme.tertiary else LedgerTokens.DueSoonAmber
                )
                if (!fitsLimit) {
                    Text(
                        text = "Melebihi sisa limit (${FormatUtils.formatRupiah(availableLimit)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTokens.DueSoonAmber
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Paket pinjaman dipilih",
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (boldValue || highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = when {
                highlight -> MaterialTheme.colorScheme.error
                boldValue -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
