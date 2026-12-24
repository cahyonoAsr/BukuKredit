package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Warning
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import com.bukukredit.bukukredit.ui.theme.MonetDatePickerDialog as DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.BadDebtRegistryEngine
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.SharedBadDebtCustomer
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.data.model.computeNextDueDateMillis
import com.bukukredit.bukukredit.data.model.generateInstallmentSchedule
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCreditDialog(
    customers: List<Customer>,
    products: List<ProductItem>,
    existingCreditKtpSet: Set<String>,
    existingHutangKtpSet: Set<String> = emptySet(),
    existingCredits: List<CreditContract> = emptyList(),
    sharedBadDebtCustomers: List<SharedBadDebtCustomer> = emptyList(),
    appMode: AppOperatingMode = AppOperatingMode.KREDIT,
    initialContractType: ContractType = ContractType.KREDIT,
    assignableCollectors: List<StaffAccount> = emptyList(),
    permittedRegions: List<RegionItem> = emptyList(),
    allRegions: List<RegionItem> = permittedRegions,
    defaultRegionCode: String = RegionCatalog.UNASSIGNED_CODE,
    allowUnassignedRegion: Boolean = true,
    isSuperUser: Boolean = true,
    storeProfile: UserProfile? = null,
    preselectedCustomerId: String? = null,
    preselectedProductId: String? = null,
    draftPrefill: CreditDraftPrefill? = null,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    canSaveDefaultTemplate: Boolean = false,
    onSaveDefaultAgreementTemplate: ((String) -> Unit)? = null,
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
    onQuickAddProduct: (name: String, cashPrice: Long, marginPercent: Double, creditPrice: Long, photoBase64: String, (ProductItem) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val isHutang = appMode == AppOperatingMode.HUTANG_PIUTANG || initialContractType == ContractType.HUTANG
    val contractType = if (isHutang) ContractType.HUTANG else ContractType.KREDIT

    val effectiveProductId = draftPrefill?.productId ?: preselectedProductId
    var selectedCustomer by remember(customers, preselectedCustomerId) {
        mutableStateOf(
            preselectedCustomerId?.takeIf { it.isNotBlank() }?.let { id ->
                customers.firstOrNull { it.id == id }
            }
        )
    }
    var selectedProduct by remember(products, effectiveProductId, isHutang) {
        mutableStateOf(
            effectiveProductId?.takeIf { it.isNotBlank() }?.let { id ->
                products.firstOrNull { it.id == id }
            }
        )
    }
    var loanTitleText by remember(effectiveProductId, isHutang) {
        mutableStateOf(
            effectiveProductId?.takeIf { it.isNotBlank() && isHutang }?.let { id ->
                products.firstOrNull { it.id == id }?.name
            }.orEmpty()
        )
    }
    var customerMenuOpen by remember { mutableStateOf(false) }
    var productMenuOpen by remember { mutableStateOf(false) }

    var showFullCustomerAddDialog by remember { mutableStateOf(false) }
    var showFullProductAddDialog by remember { mutableStateOf(false) }

    // Always resolve the latest Customer record (in case Data Pelanggan NIK was just updated or synced)
    val liveSelectedCustomer = remember(customers, selectedCustomer?.id) {
        selectedCustomer?.let { sel -> customers.firstOrNull { it.id == sel.id } ?: sel }
    }

    // Mandatory KTP field + auto-fill from Data Pelanggan NIK + 1-KTP-1-Contract duplicate check
    var customerKtpInput by remember(liveSelectedCustomer?.id) {
        mutableStateOf(liveSelectedCustomer?.ktpNumber.orEmpty())
    }
    LaunchedEffect(liveSelectedCustomer?.id, liveSelectedCustomer?.ktpNumber) {
        val masterNik = liveSelectedCustomer?.ktpNumber.orEmpty().trim()
        if (masterNik.isNotBlank()) {
            customerKtpInput = masterNik
        }
    }
    val normalizedKtp = FormatUtils.normalizeKtp(customerKtpInput)
    val activeKtpSet = if (isHutang) existingHutangKtpSet else existingCreditKtpSet
    val isKtpAlreadyUsed = remember(normalizedKtp, activeKtpSet) {
        normalizedKtp.length >= 8 && normalizedKtp in activeKtpSet
    }
    var assignedCollectorId by remember { mutableStateOf("") }
    var selectedRegionCode by remember(preselectedCustomerId, permittedRegions, isSuperUser) {
        val initialRaw = if (selectedCustomer != null) {
            RegionCatalog.normalizeCode(selectedCustomer?.regionCode)
        } else {
            ""
        }
        val clamped = when {
            initialRaw.isEmpty() -> ""
            isSuperUser -> initialRaw
            permittedRegions.isEmpty() -> ""
            permittedRegions.any { it.effectiveCode().equals(initialRaw, ignoreCase = true) } -> initialRaw
            else -> ""
        }
        mutableStateOf(clamped)
    }

    LaunchedEffect(selectedCustomer?.id, selectedCustomer?.regionCode, permittedRegions, isSuperUser) {
        val sel = selectedCustomer ?: return@LaunchedEffect
        val custRegion = RegionCatalog.normalizeCode(sel.regionCode)
        if (custRegion.isNotEmpty()) {
            val isPermitted = isSuperUser || permittedRegions.any {
                it.effectiveCode().equals(custRegion, ignoreCase = true)
            }
            selectedRegionCode = if (isPermitted) custRegion else ""
        } else {
            selectedRegionCode = ""
        }
    }

    // Handover photo (Foto Pelanggan Dengan Barang / Serah Terima Dana)
    var handoverPhotoBase64 by remember { mutableStateOf("") }

    var baseCashPriceText by remember(draftPrefill, isHutang, effectiveProductId) {
        mutableStateOf(
            draftPrefill?.cashPrice?.takeIf { it > 0 }?.toString()
                ?: selectedProduct?.cashPrice?.takeIf { it > 0 }?.toString()
                ?: ""
        )
    }
    var useCalculatorRates by remember(draftPrefill) {
        mutableStateOf(draftPrefill?.totalPrice == null)
    }
    var totalPriceText by remember(draftPrefill, isHutang, effectiveProductId) {
        mutableStateOf(
            draftPrefill?.totalPrice?.takeIf { it > 0 }?.toString()
                ?: selectedProduct?.defaultCreditPrice?.takeIf { it > 0 }?.toString()
                ?: ""
        )
    }
    var downPaymentText by remember(draftPrefill) {
        mutableStateOf((draftPrefill?.downPayment ?: 0L).toString())
    }
    var tenorText by remember(draftPrefill) {
        mutableStateOf((draftPrefill?.tenor ?: 10L).toString())
    }
    var frequency by remember(draftPrefill, selectedProduct?.id) {
        val inferredFromCategory = when {
            selectedProduct?.category?.contains("harian", ignoreCase = true) == true -> InstallmentFrequency.DAILY
            selectedProduct?.category?.contains("mingguan", ignoreCase = true) == true -> InstallmentFrequency.WEEKLY
            selectedProduct?.category?.contains("bulanan", ignoreCase = true) == true -> InstallmentFrequency.MONTHLY
            else -> null
        }
        mutableStateOf(draftPrefill?.frequency ?: inferredFromCategory ?: calculatorRates.selectedFrequency)
    }
    var dpMethod by remember { mutableStateOf(PaymentMethod.TUNAI) }

    val startDateMillis = remember { System.currentTimeMillis() }
    var hasCustomFirstDue by remember { mutableStateOf(false) }
    var firstDueDateMillis by remember(draftPrefill) {
        mutableLongStateOf(
            computeNextDueDateMillis(
                startDateMillis,
                draftPrefill?.frequency ?: calculatorRates.selectedFrequency,
                1
            )
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    var hasCustomFinalDue by remember { mutableStateOf(false) }
    var finalDueDateMillis by remember(draftPrefill) {
        mutableLongStateOf(
            computeDefaultFinalDueDateMillis(
                firstDueDateMillis = firstDueDateMillis,
                frequency = draftPrefill?.frequency ?: calculatorRates.selectedFrequency,
                totalInstallments = draftPrefill?.tenor ?: 10L
            )
        )
    }
    var showFinalDueDatePicker by remember { mutableStateOf(false) }

    var isCustomInstallment by remember { mutableStateOf(false) }
    var customInstallmentText by remember { mutableStateOf("") }

    var showSchedulePreview by remember { mutableStateOf(false) }
    var showAllScheduleRows by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val baseCashVal = baseCashPriceText.toLongOrNull() ?: 0L
    val dpVal = downPaymentText.toLongOrNull() ?: 0L
    val tenorVal = tenorText.toLongOrNull()?.coerceIn(1L, 3650L) ?: 1L

    // Hitung total kredit/pinjaman langsung dari pengaturan persentase kalkulator (Harian 1hr / Mingguan 7hr / Bulanan 30hr)
    val calculatorQuote = remember(baseCashVal, dpVal, tenorVal, frequency, calculatorRates) {
        if (baseCashVal > 0L) {
            calculateCreditQuoteFromPreferences(
                cashPrice = baseCashVal,
                downPayment = dpVal,
                tenor = tenorVal,
                frequency = frequency,
                calculatorRates = calculatorRates
            )
        } else {
            null
        }
    }

    LaunchedEffect(calculatorQuote, useCalculatorRates) {
        if (useCalculatorRates && calculatorQuote != null && calculatorQuote.totalCreditPrice > 0L) {
            totalPriceText = calculatorQuote.totalCreditPrice.toString()
        }
    }

    LaunchedEffect(firstDueDateMillis, frequency, tenorVal, hasCustomFinalDue) {
        if (!hasCustomFinalDue) {
            finalDueDateMillis = computeDefaultFinalDueDateMillis(
                firstDueDateMillis = firstDueDateMillis,
                frequency = frequency,
                totalInstallments = tenorVal
            )
        }
    }

    val totalVal = totalPriceText.toLongOrNull() ?: 0L
    val principal = (totalVal - dpVal).coerceAtLeast(0L)
    val autoInstallment = when {
        principal <= 0L -> 0L
        useCalculatorRates && calculatorQuote != null && calculatorQuote.totalCreditPrice == totalVal ->
            calculatorQuote.perInstallment
        else -> kotlin.math.ceil(principal.toDouble() / tenorVal.toDouble()).toLong()
    }
    val customVal = customInstallmentText.toLongOrNull()
    val effectiveInstallment = when {
        principal == 0L -> 0L
        isCustomInstallment -> customVal ?: 0L
        else -> autoInstallment
    }

    // Legal template & multi-party signatures (auto-pick Hutang Piutang KUHPerdata template in Hutang mode)
    val defaultModeTemplate = remember(isHutang) { CreditAgreementHelper.defaultTemplateForMode(isHutang) }
    var selectedTemplateId by remember(isHutang) { mutableStateOf(defaultModeTemplate.id) }
    var selectedTemplateBody by remember(isHutang) {
        mutableStateOf(
            if (isHutang) {
                defaultModeTemplate.body
            } else {
                storeProfile?.agreementTemplate?.takeIf { it.isNotBlank() } ?: defaultModeTemplate.body
            }
        )
    }
    var isAgreementCustomEdited by remember { mutableStateOf(false) }
    val effectiveItemLabel = if (isHutang) {
        loanTitleText.trim().ifBlank { "Pinjaman Tunai" }
    } else {
        selectedProduct?.name.orEmpty()
    }
    var agreementText by remember {
        mutableStateOf(
            CreditAgreementHelper.renderAgreement(
                templateOrNull = selectedTemplateBody,
                storeName = storeProfile?.storeName.orEmpty(),
                customerName = selectedCustomer?.name.orEmpty(),
                customerPhone = selectedCustomer?.phone.orEmpty(),
                customerKtp = customerKtpInput,
                customerAddress = selectedCustomer?.address.orEmpty(),
                productName = effectiveItemLabel,
                totalPrice = totalVal,
                downPayment = dpVal,
                principal = principal,
                installmentAmount = effectiveInstallment,
                frequency = frequency,
                totalInstallments = tenorVal,
                startDateMillis = startDateMillis,
                firstDueDateMillis = firstDueDateMillis,
                finalDueDateMillis = finalDueDateMillis
            )
        )
    }
    val accountFirstPartySignature = storeProfile?.firstPartySignatureBase64.orEmpty()
    val accountWitness1Name = storeProfile?.defaultWitness1Name.orEmpty()
    val accountWitness1Signature = storeProfile?.defaultWitness1SignatureBase64.orEmpty()
    val accountWitness2Name = storeProfile?.defaultWitness2Name.orEmpty()
    val accountWitness2Signature = storeProfile?.defaultWitness2SignatureBase64.orEmpty()
    val customerProfileSignature = liveSelectedCustomer?.signatureBase64.orEmpty()

    var firstPartySignatureBase64 by remember {
        mutableStateOf(accountFirstPartySignature)
    }
    var isFirstPartySignatureOverridden by remember { mutableStateOf(false) }
    LaunchedEffect(accountFirstPartySignature) {
        if (!isFirstPartySignatureOverridden || firstPartySignatureBase64.isBlank()) {
            firstPartySignatureBase64 = accountFirstPartySignature
        }
    }

    // Auto-fill Pihak Kedua signature from Data Pelanggan (re-syncs when switching customer)
    var contractSignatureBase64 by remember { mutableStateOf(customerProfileSignature) }
    var overriddenCustomerSigForId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(liveSelectedCustomer?.id, customerProfileSignature) {
        val currentCustId = liveSelectedCustomer?.id
        if (overriddenCustomerSigForId != currentCustId) {
            contractSignatureBase64 = customerProfileSignature
            overriddenCustomerSigForId = null
        } else if (contractSignatureBase64.isBlank() && customerProfileSignature.isNotBlank()) {
            contractSignatureBase64 = customerProfileSignature
        }
    }

    // Auto-fill Saksi I & II name + signature from Akun defaults
    var witness1Name by remember { mutableStateOf(accountWitness1Name) }
    var isWitness1NameOverridden by remember { mutableStateOf(false) }
    LaunchedEffect(accountWitness1Name) {
        if (!isWitness1NameOverridden || witness1Name.isBlank()) {
            witness1Name = accountWitness1Name
        }
    }
    var witness1SignatureBase64 by remember { mutableStateOf(accountWitness1Signature) }
    var isWitness1SigOverridden by remember { mutableStateOf(false) }
    LaunchedEffect(accountWitness1Signature) {
        if (!isWitness1SigOverridden || witness1SignatureBase64.isBlank()) {
            witness1SignatureBase64 = accountWitness1Signature
        }
    }

    var witness2Name by remember { mutableStateOf(accountWitness2Name) }
    var isWitness2NameOverridden by remember { mutableStateOf(false) }
    LaunchedEffect(accountWitness2Name) {
        if (!isWitness2NameOverridden || witness2Name.isBlank()) {
            witness2Name = accountWitness2Name
        }
    }
    var witness2SignatureBase64 by remember { mutableStateOf(accountWitness2Signature) }
    var isWitness2SigOverridden by remember { mutableStateOf(false) }
    LaunchedEffect(accountWitness2Signature) {
        if (!isWitness2SigOverridden || witness2SignatureBase64.isBlank()) {
            witness2SignatureBase64 = accountWitness2Signature
        }
    }

    LaunchedEffect(
        isAgreementCustomEdited,
        selectedTemplateBody,
        storeProfile,
        selectedCustomer,
        customerKtpInput,
        effectiveItemLabel,
        totalVal,
        dpVal,
        principal,
        effectiveInstallment,
        frequency,
        tenorVal,
        startDateMillis,
        firstDueDateMillis,
        finalDueDateMillis
    ) {
        if (!isAgreementCustomEdited) {
            agreementText = CreditAgreementHelper.renderAgreement(
                templateOrNull = selectedTemplateBody,
                storeName = storeProfile?.storeName.orEmpty(),
                customerName = selectedCustomer?.name.orEmpty(),
                customerPhone = selectedCustomer?.phone.orEmpty(),
                customerKtp = customerKtpInput,
                customerAddress = selectedCustomer?.address.orEmpty(),
                productName = effectiveItemLabel,
                totalPrice = totalVal,
                downPayment = dpVal,
                principal = principal,
                installmentAmount = effectiveInstallment,
                frequency = frequency,
                totalInstallments = tenorVal,
                startDateMillis = startDateMillis,
                firstDueDateMillis = firstDueDateMillis,
                finalDueDateMillis = finalDueDateMillis
            )
        }
    }

    val schedulePreview = remember(
        firstDueDateMillis,
        frequency,
        tenorVal,
        principal,
        effectiveInstallment
    ) {
        if (principal > 0L && effectiveInstallment > 0L) {
            generateInstallmentSchedule(
                anchorDueDateMillis = firstDueDateMillis,
                frequency = frequency,
                totalInstallments = tenorVal,
                principalFinanced = principal,
                installmentAmount = effectiveInstallment
            )
        } else {
            emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isHutang) "Catat Hutang Piutang Baru" else "Catat Kredit & Detail Cicilan")
        },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Active Operating Mode Banner (switchable via Settings)
                Surface(
                    color = if (isHutang) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isHutang) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = if (isHutang) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isHutang) {
                                "Mode Hutang Piutang • Angsuran Harian / Mingguan / Bulanan"
                            } else {
                                "Mode Kredit Barang • Cicilan Harian / Mingguan / Bulanan"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isHutang) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Customer / Debitur Picker + Quick Add
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = customerMenuOpen,
                        onExpandedChange = { customerMenuOpen = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isHutang) "Debitur *" else "Pelanggan *") },
                            placeholder = { Text(if (isHutang) "Pilih Debitur" else "Pilih Pelanggan") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuOpen) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("credit_customer_picker")
                        )
                        ExposedDropdownMenu(
                            expanded = customerMenuOpen,
                            onDismissRequest = { customerMenuOpen = false }
                        ) {
                            customers.forEach { c ->
                                val regSuffix = if (RegionCatalog.isAssigned(c.regionCode)) {
                                    " • ${RegionCatalog.shortLabelForCode(allRegions, c.regionCode)}"
                                } else ""
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (c.ktpNumber.isNotBlank()) "${c.name} (${c.ktpNumber})$regSuffix"
                                            else "${c.name}$regSuffix"
                                        )
                                    },
                                    onClick = {
                                        selectedCustomer = c
                                        customerKtpInput = c.ktpNumber
                                        customerMenuOpen = false
                                        errorMsg = null
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showFullCustomerAddDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PersonAdd,
                            contentDescription = if (isHutang) "Tambah Debitur Baru" else "Tambah Pelanggan Baru"
                        )
                    }
                }

                // Mandatory KTP Number + auto-filled from Data Pelanggan NIK + 1-KTP-1-Contract rule
                val masterCustomerKtp = liveSelectedCustomer?.ktpNumber.orEmpty().trim()
                val matchesMasterKtp = masterCustomerKtp.isNotBlank() &&
                    FormatUtils.normalizeKtp(customerKtpInput) == FormatUtils.normalizeKtp(masterCustomerKtp)
                OutlinedTextField(
                    value = customerKtpInput,
                    onValueChange = {
                        customerKtpInput = it.filter(Char::isDigit).take(16)
                        errorMsg = null
                    },
                    label = { Text(if (isHutang) "Nomor KTP / NIK Debitur (16 Digit) *" else "Nomor KTP / NIK Pelanggan (16 Digit) *") },
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    trailingIcon = if (masterCustomerKtp.isNotBlank() && !matchesMasterKtp) {
                        {
                            IconButton(
                                onClick = {
                                    customerKtpInput = masterCustomerKtp
                                    errorMsg = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Isi ulang NIK dari Data Pelanggan"
                                )
                            }
                        }
                    } else null,
                    isError = isKtpAlreadyUsed,
                    supportingText = {
                        val word = if (isHutang) "hutang" else "kredit"
                        when {
                            isKtpAlreadyUsed -> Text("Nomor KTP ini sudah pernah mengajukan $word. 1 KTP hanya boleh 1 kali $word.")
                            matchesMasterKtp -> Text("Otomatis terisi dari Data Pelanggan (${normalizedKtp.length}/16 digit • dapat diedit manual).")
                            else -> Text("${normalizedKtp.length}/16 digit • Setiap 1 Nomor KTP hanya dapat mengajukan $word 1 kali di mode ini.")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credit_ktp_input")
                )

                val matchedGlobalBadDebt = remember(
                    sharedBadDebtCustomers,
                    liveSelectedCustomer?.name,
                    liveSelectedCustomer?.phone,
                    customerKtpInput
                ) {
                    if (liveSelectedCustomer == null && customerKtpInput.length < 8) {
                        null
                    } else {
                        BadDebtRegistryEngine.findMatch(
                            records = sharedBadDebtCustomers,
                            customerName = liveSelectedCustomer?.name.orEmpty(),
                            ktpNumber = customerKtpInput.ifBlank { liveSelectedCustomer?.ktpNumber.orEmpty() },
                            phone = liveSelectedCustomer?.phone.orEmpty()
                        )
                    }
                }
                if (matchedGlobalBadDebt != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("credit_global_macet_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "PERINGATAN: PELANGGAN MACET GLOBAL",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = buildString {
                                        append("Terdaftar atas nama ${matchedGlobalBadDebt.customerName}")
                                        if (matchedGlobalBadDebt.reportedByStoreName.isNotBlank()) {
                                            append(" (Dilaporkan: ${matchedGlobalBadDebt.reportedByStoreName})")
                                        }
                                        if (matchedGlobalBadDebt.outstandingAmount > 0L) {
                                            append(" • Tunggakan ${FormatUtils.formatRupiah(matchedGlobalBadDebt.outstandingAmount)}")
                                        }
                                        if (matchedGlobalBadDebt.reason.isNotBlank()) {
                                            append("\nAlasan: ${matchedGlobalBadDebt.reason}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                if (isKtpAlreadyUsed) {
                    val word = if (isHutang) "hutang" else "kredit"
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Pengajuan diblokir: NIK $normalizedKtp sudah pernah mengajukan $word (aturan 1 KTP hanya 1 kali $word).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (liveSelectedCustomer != null) {
                    androidx.compose.runtime.key(liveSelectedCustomer.id) {
                        var zoomedCreateIdentityPhoto by remember(liveSelectedCustomer.id) {
                            mutableStateOf<Pair<String, androidx.compose.ui.graphics.ImageBitmap>?>(null)
                        }
                        CustomerIdentityPhotosCard(
                            customerName = liveSelectedCustomer.name,
                            customerKtpNumber = liveSelectedCustomer.ktpNumber.ifBlank { customerKtpInput },
                            facePhotoBase64 = liveSelectedCustomer.facePhotoBase64,
                            ktpPhotoBase64 = liveSelectedCustomer.ktpPhotoBase64,
                            onZoomPhoto = { title, bmp -> zoomedCreateIdentityPhoto = title to bmp }
                        )
                        val zoomedPhoto = zoomedCreateIdentityPhoto
                        if (zoomedPhoto != null) {
                            AlertDialog(
                                onDismissRequest = { zoomedCreateIdentityPhoto = null },
                                title = { Text(zoomedPhoto.first, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                text = {
                                    Image(
                                        bitmap = zoomedPhoto.second,
                                        contentDescription = zoomedPhoto.first,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(260.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                },
                                confirmButton = {
                                    TextButton(onClick = { zoomedCreateIdentityPhoto = null }) { Text("Tutup") }
                                }
                            )
                        }
                    }
                }

                // Wilayah Dropdown — kosongkan saat menambah awal sampai dipilih / terisi dari pelanggan
                RegionDropdownSelector(
                    selectedRegionCode = selectedRegionCode,
                    permittedRegions = permittedRegions,
                    allRegions = allRegions,
                    allowUnassigned = allowUnassignedRegion,
                    isSuperUser = isSuperUser,
                    requireExplicitSelection = true,
                    placeholderText = if (isHutang) "Pilih wilayah hutang..." else "Pilih wilayah kredit...",
                    label = if (isHutang) "Wilayah Hutang Piutang" else "Wilayah Kredit",
                    onSelectRegion = { selectedRegionCode = it },
                    testTag = "credit_region_dropdown"
                )

                if (assignableCollectors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tugaskan ke Kolektor (Opsional)",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = assignedCollectorId.isBlank(),
                                onClick = { assignedCollectorId = "" },
                                label = { Text("Semua Kolektor Saya") },
                                modifier = Modifier.testTag("assign_collector_all")
                            )
                            assignableCollectors.forEach { col ->
                                FilterChip(
                                    selected = assignedCollectorId == col.id,
                                    onClick = { assignedCollectorId = col.id },
                                    label = { Text(col.displayName.ifBlank { col.username }) },
                                    modifier = Modifier.testTag("assign_collector_${col.id}")
                                )
                            }
                        }
                    }
                }

                if (isHutang) {
                    // Optional Paket Pinjaman Picker + Quick Add + Editable Keterangan Pinjaman
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = productMenuOpen,
                            onExpandedChange = { productMenuOpen = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedProduct?.name.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Paket Pinjaman (Opsional)") },
                                placeholder = { Text("Input Manual / Pilih Paket Pinjaman") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productMenuOpen) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("hutang_package_picker")
                            )
                            ExposedDropdownMenu(
                                expanded = productMenuOpen,
                                onDismissRequest = { productMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Input Nominal Manual") },
                                    onClick = {
                                        selectedProduct = null
                                        productMenuOpen = false
                                    }
                                )
                                products.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${p.name} (${FormatUtils.formatShortRupiah(p.defaultCreditPrice)})") },
                                        onClick = {
                                            selectedProduct = p
                                            loanTitleText = p.name
                                            if (p.cashPrice > 0L) {
                                                baseCashPriceText = p.cashPrice.toString()
                                                useCalculatorRates = true
                                            } else if (p.defaultCreditPrice > 0L) {
                                                totalPriceText = p.defaultCreditPrice.toString()
                                                useCalculatorRates = false
                                            }
                                            when {
                                                p.category.contains("harian", ignoreCase = true) -> {
                                                    frequency = InstallmentFrequency.DAILY
                                                    if (!hasCustomFirstDue) {
                                                        firstDueDateMillis = computeNextDueDateMillis(startDateMillis, frequency, 1)
                                                    }
                                                }
                                                p.category.contains("mingguan", ignoreCase = true) -> {
                                                    frequency = InstallmentFrequency.WEEKLY
                                                    if (!hasCustomFirstDue) {
                                                        firstDueDateMillis = computeNextDueDateMillis(startDateMillis, frequency, 1)
                                                    }
                                                }
                                                p.category.contains("bulanan", ignoreCase = true) -> {
                                                    frequency = InstallmentFrequency.MONTHLY
                                                    if (!hasCustomFirstDue) {
                                                        firstDueDateMillis = computeNextDueDateMillis(startDateMillis, frequency, 1)
                                                    }
                                                }
                                            }
                                            productMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showFullProductAddDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah Paket Pinjaman")
                        }
                    }

                    OutlinedTextField(
                        value = loanTitleText,
                        onValueChange = { loanTitleText = it.take(100); errorMsg = null },
                        label = { Text("Keterangan Hutang / Pinjaman *") },
                        placeholder = { Text("Contoh: Pinjaman Tunai / Modal Usaha") },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hutang_title_input")
                    )
                } else {
                    // Product Picker + Add Product
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = productMenuOpen,
                            onExpandedChange = { productMenuOpen = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedProduct?.name.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Barang Kredit *") },
                                placeholder = { Text("Pilih Barang") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productMenuOpen) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("credit_product_picker")
                            )
                            ExposedDropdownMenu(
                                expanded = productMenuOpen,
                                onDismissRequest = { productMenuOpen = false }
                            ) {
                                products.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${p.name} (${FormatUtils.formatShortRupiah(p.defaultCreditPrice)})") },
                                        onClick = {
                                            selectedProduct = p
                                            if (p.cashPrice > 0L) {
                                                baseCashPriceText = p.cashPrice.toString()
                                                useCalculatorRates = true
                                            } else if (p.defaultCreditPrice > 0) {
                                                totalPriceText = p.defaultCreditPrice.toString()
                                                useCalculatorRates = false
                                            }
                                            productMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showFullProductAddDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tambah Barang Baru")
                        }
                    }
                }

                // Foto Serah Terima (Barang / Dana Hutang)
                StandalonePhotoPickerCard(
                    title = if (isHutang) "Foto Serah Terima Dana Hutang" else "Foto Pelanggan Dengan Barang",
                    icon = Icons.Rounded.CameraAlt,
                    base64 = handoverPhotoBase64,
                    testTagPrefix = "credit_handover_photo",
                    maxDimensionPx = 800,
                    maxBase64Chars = 240_000,
                    requiredHint = if (isHutang) {
                        "Ambil foto serah terima dana pinjaman bersama debitur"
                    } else {
                        "Ambil foto serah terima pelanggan bersama barang kredit"
                    },
                    onPhotoChanged = {
                        handoverPhotoBase64 = it
                        errorMsg = null
                    }
                )

                OutlinedTextField(
                    value = baseCashPriceText,
                    onValueChange = { input ->
                        baseCashPriceText = input.filter(Char::isDigit)
                        useCalculatorRates = true
                    },
                    label = {
                        Text(if (isHutang) "Pokok Pinjaman Awal (Rp)" else "Harga Tunai / Pokok (Rp)")
                    },
                    supportingText = {
                        val rateStr = CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(frequency))
                        val totalPct = CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(frequency) * tenorVal)
                        Text(
                            "Otomatis ikut Kalkulator: $rateStr% ${calculatorRates.periodUnitLabel(frequency)} × $tenorVal = $totalPct%"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credit_base_cash_input")
                )

                OutlinedTextField(
                    value = totalPriceText,
                    onValueChange = {
                        totalPriceText = it.filter(Char::isDigit)
                        useCalculatorRates = false
                    },
                    label = {
                        Text(if (isHutang) "Total Pinjaman / Kewajiban (Rp) *" else "Total Harga Kredit (Rp) *")
                    },
                    trailingIcon = {
                        if (!useCalculatorRates && baseCashVal > 0L) {
                            TextButton(onClick = { useCalculatorRates = true }) {
                                Text("Kalkulator")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = downPaymentText,
                        onValueChange = { downPaymentText = it.filter(Char::isDigit) },
                        label = { Text(if (isHutang) "Potongan / Awal" else "Uang Muka / DP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenorText,
                        onValueChange = { tenorText = it.filter(Char::isDigit) },
                        label = { Text(if (isHutang) "Jumlah Angsuran" else "Jumlah Cicilan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.85f)
                    )
                }

                Text(
                    text = if (isHutang) "Pola Angsuran (Harian / Mingguan / Bulanan)" else "Pola Cicilan (Harian / Mingguan / Bulanan)",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InstallmentFrequency.entries.forEach { freq ->
                        val isSelected = frequency == freq
                        val rateLabel = CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(freq))
                        val unitShort = when (freq) {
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
                                    frequency = freq
                                    if (!hasCustomFirstDue) {
                                        firstDueDateMillis = computeNextDueDateMillis(startDateMillis, freq, 1)
                                    }
                                }
                                .testTag("freq_chip_${freq.name.lowercase()}")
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
                                    text = "$rateLabel%/$unitShort",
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

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("first_due_date_button")
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tagihan ke-1: ${FormatUtils.formatDate(firstDueDateMillis)}")
                }

                OutlinedButton(
                    onClick = { showFinalDueDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("final_due_date_button")
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Jatuh Tempo Akhir (Harus Lunas): ${FormatUtils.formatDate(finalDueDateMillis)}")
                }

                if (principal > 0L) {
                    OutlinedTextField(
                        value = if (isCustomInstallment) customInstallmentText else autoInstallment.toString(),
                        onValueChange = { input ->
                            isCustomInstallment = true
                            customInstallmentText = input.filter(Char::isDigit)
                        },
                        label = { Text("Nominal per ${frequency.unitLabel} (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        trailingIcon = {
                            if (isCustomInstallment) {
                                TextButton(
                                    onClick = {
                                        isCustomInstallment = false
                                        customInstallmentText = ""
                                    }
                                ) {
                                    Text("Otomatis")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_installment_input")
                    )
                }

                if (dpVal > 0L) {
                    Text(
                        text = if (isHutang) "Metode Bayar Awal / Potongan" else "Metode Bayar DP",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(
                                selected = dpMethod == m,
                                onClick = { dpMethod = m },
                                label = { Text(m.labelId) }
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (isHutang) {
                                "Pokok Piutang: ${FormatUtils.formatRupiah(principal)}"
                            } else {
                                "Pokok Cicilan: ${FormatUtils.formatRupiah(principal)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Angsuran: ${FormatUtils.formatRupiah(effectiveInstallment)} / ${frequency.unitLabel} (${tenorVal}x)",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Harus Lunas: ${FormatUtils.formatDate(finalDueDateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (schedulePreview.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isHutang) {
                                        "Rincian Jadwal Angsuran (${schedulePreview.size}x)"
                                    } else {
                                        "Rincian Jadwal Cicilan (${schedulePreview.size}x)"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                                IconButton(
                                    onClick = { showSchedulePreview = !showSchedulePreview },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showSchedulePreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (showSchedulePreview) "Sembunyikan rincian" else "Tampilkan rincian"
                                    )
                                }
                            }
                            if (showSchedulePreview) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                val visibleRows = if (showAllScheduleRows) schedulePreview.take(60) else schedulePreview.take(5)
                                visibleRows.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Ke-${item.installmentNumber} • ${FormatUtils.formatDate(item.dueDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = FormatUtils.formatRupiah(item.amount),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                if (schedulePreview.size > 5) {
                                    TextButton(
                                        onClick = { showAllScheduleRows = !showAllScheduleRows },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text(if (showAllScheduleRows) "Ringkas" else "Lihat semua")
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-template legal agreement + Pihak Pertama + Pelanggan + Saksi I & II
                CreditAgreementFormSection(
                    selectedTemplateId = selectedTemplateId,
                    onTemplateSelected = { tmpl ->
                        selectedTemplateId = tmpl.id
                        selectedTemplateBody = tmpl.body
                        isAgreementCustomEdited = false
                    },
                    agreementText = agreementText,
                    isCustomEdited = isAgreementCustomEdited,
                    firstPartySignatureBase64 = firstPartySignatureBase64.ifBlank { accountFirstPartySignature },
                    accountFirstPartySignatureBase64 = accountFirstPartySignature,
                    customerSignatureBase64 = contractSignatureBase64.ifBlank { customerProfileSignature },
                    profileSavedSignatureBase64 = customerProfileSignature,
                    witness1Name = witness1Name,
                    witness1SignatureBase64 = witness1SignatureBase64.ifBlank { accountWitness1Signature },
                    accountWitness1Name = accountWitness1Name,
                    accountWitness1SignatureBase64 = accountWitness1Signature,
                    witness2Name = witness2Name,
                    witness2SignatureBase64 = witness2SignatureBase64.ifBlank { accountWitness2Signature },
                    accountWitness2Name = accountWitness2Name,
                    accountWitness2SignatureBase64 = accountWitness2Signature,
                    canSaveDefaultTemplate = canSaveDefaultTemplate,
                    onAgreementChanged = { updated ->
                        agreementText = updated
                        isAgreementCustomEdited = true
                        errorMsg = null
                    },
                    onResetFromTemplate = {
                        isAgreementCustomEdited = false
                        selectedTemplateBody = CreditAgreementHelper.findTemplateById(selectedTemplateId).body
                    },
                    onSaveAsDefaultTemplate = onSaveDefaultAgreementTemplate,
                    onFirstPartySignatureChanged = { newSig ->
                        firstPartySignatureBase64 = newSig
                        isFirstPartySignatureOverridden = newSig != accountFirstPartySignature
                    },
                    onCustomerSignatureChanged = { newSig ->
                        contractSignatureBase64 = newSig
                        overriddenCustomerSigForId = if (newSig != customerProfileSignature) liveSelectedCustomer?.id else null
                        errorMsg = null
                    },
                    onWitness1NameChanged = { newName ->
                        witness1Name = newName
                        isWitness1NameOverridden = newName.trim() != accountWitness1Name.trim()
                    },
                    onWitness1SignatureChanged = { newSig ->
                        witness1SignatureBase64 = newSig
                        isWitness1SigOverridden = newSig != accountWitness1Signature
                    },
                    onWitness2NameChanged = { newName ->
                        witness2Name = newName
                        isWitness2NameOverridden = newName.trim() != accountWitness2Name.trim()
                    },
                    onWitness2SignatureChanged = { newSig ->
                        witness2SignatureBase64 = newSig
                        isWitness2SigOverridden = newSig != accountWitness2Signature
                    }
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
                    val c = selectedCustomer
                    val total = totalPriceText.toLongOrNull() ?: 0L
                    val dp = downPaymentText.toLongOrNull() ?: 0L
                    val tenor = tenorText.toLongOrNull() ?: 0L
                    val currentPrincipal = (total - dp).coerceAtLeast(0L)
                    val resolvedProduct: ProductItem? = if (isHutang) {
                        val cleanLoanLabel = loanTitleText.trim()
                        if (cleanLoanLabel.isEmpty()) {
                            null
                        } else {
                            ProductItem(
                                id = ContractType.HUTANG_SYNTHETIC_PRODUCT_ID,
                                name = cleanLoanLabel,
                                category = "Hutang",
                                cashPrice = total,
                                creditMarginPercent = 0.0,
                                defaultCreditPrice = total,
                                stock = 0L
                            )
                        }
                    } else {
                        selectedProduct
                    }
                    val typeWord = if (isHutang) "hutang" else "kredit"
                    when {
                        c == null -> errorMsg = "Pilih atau tambah pelanggan terlebih dahulu."
                        normalizedKtp.length < 8 -> errorMsg = "Nomor KTP wajib diisi (minimal 8 digit)."
                        isKtpAlreadyUsed -> errorMsg = "Nomor KTP $normalizedKtp sudah pernah mengajukan $typeWord (1 KTP hanya 1 kali $typeWord)."
                        !allowUnassignedRegion && permittedRegions.isNotEmpty() && selectedRegionCode.isBlank() ->
                            errorMsg = "Pilih wilayah terlebih dahulu."
                        resolvedProduct == null -> errorMsg = if (isHutang) {
                            "Isi keterangan hutang / pinjaman terlebih dahulu."
                        } else {
                            "Pilih atau tambah barang terlebih dahulu."
                        }
                        handoverPhotoBase64.isBlank() -> errorMsg = if (isHutang) {
                            "Foto Serah Terima Dana Hutang wajib diambil."
                        } else {
                            "Foto Pelanggan Dengan Barang wajib diambil."
                        }
                        total <= 0L -> errorMsg = if (isHutang) {
                            "Total hutang harus lebih dari Rp 0."
                        } else {
                            "Harga kredit harus lebih dari Rp 0."
                        }
                        dp > total -> errorMsg = if (isHutang) {
                            "Potongan / bayar awal tidak boleh melebihi total hutang."
                        } else {
                            "Uang muka tidak boleh melebihi total harga."
                        }
                        tenor !in 1L..3650L -> errorMsg = "Jumlah cicilan harus antara 1 sampai 3650."
                        currentPrincipal > 0L && effectiveInstallment <= 0L ->
                            errorMsg = "Nominal per cicilan harus lebih dari Rp 0."
                        currentPrincipal > 0L && effectiveInstallment > currentPrincipal ->
                            errorMsg = "Nominal per cicilan tidak boleh melebihi pokok cicilan."
                        agreementText.isBlank() ->
                            errorMsg = "Kata perjanjian $typeWord tidak boleh kosong."
                        contractSignatureBase64.ifBlank { customerProfileSignature }.isBlank() ->
                            errorMsg = "Pelanggan wajib menandatangani perjanjian $typeWord terlebih dahulu."
                        else -> {
                            val customAmt = if (isCustomInstallment && currentPrincipal > 0L) {
                                effectiveInstallment
                            } else {
                                null
                            }
                            val resolvedCustomerSig = contractSignatureBase64.ifBlank { customerProfileSignature }
                            val resolvedW1Name = witness1Name.trim().ifBlank { accountWitness1Name.trim() }
                            val resolvedW1Sig = witness1SignatureBase64.ifBlank { accountWitness1Signature }
                            val resolvedW2Name = witness2Name.trim().ifBlank { accountWitness2Name.trim() }
                            val resolvedW2Sig = witness2SignatureBase64.ifBlank { accountWitness2Signature }
                            onSave(
                                c,
                                normalizedKtp,
                                resolvedProduct,
                                total,
                                dp,
                                frequency,
                                tenor,
                                startDateMillis,
                                dpMethod,
                                firstDueDateMillis,
                                finalDueDateMillis,
                                customAmt,
                                handoverPhotoBase64,
                                selectedTemplateId,
                                agreementText.trim(),
                                resolvedCustomerSig,
                                firstPartySignatureBase64.ifBlank { accountFirstPartySignature },
                                resolvedW1Name,
                                resolvedW1Sig,
                                resolvedW2Name,
                                resolvedW2Sig,
                                assignedCollectorId,
                                contractType,
                                selectedRegionCode
                            )
                        }
                    }
                },
                enabled = !isKtpAlreadyUsed,
                modifier = Modifier.testTag("save_credit_button")
            ) {
                Text(if (isHutang) "Simpan Hutang & PDF" else "Simpan Kredit & PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )

    if (showFullCustomerAddDialog) {
        CustomerFormDialog(
            initial = null,
            isHutangMode = isHutang,
            permittedRegions = permittedRegions,
            allRegions = allRegions,
            defaultRegionCode = selectedRegionCode.ifBlank { defaultRegionCode },
            allowUnassignedRegion = allowUnassignedRegion,
            isSuperUser = isSuperUser,
            onDismiss = { showFullCustomerAddDialog = false },
            onSave = { name, ktp, phone, address, notes, face, ktpImg, sig, custRegionCode ->
                showFullCustomerAddDialog = false
                onQuickAddCustomerFull(name, ktp, phone, address, notes, face, ktpImg, sig, custRegionCode) { created ->
                    selectedCustomer = created
                    customerKtpInput = created.ktpNumber
                    val normalizedNewReg = RegionCatalog.normalizeCode(custRegionCode)
                    if (isSuperUser || permittedRegions.any { it.effectiveCode().equals(normalizedNewReg, ignoreCase = true) }) {
                        selectedRegionCode = normalizedNewReg
                    }
                }
            }
        )
    }

    if (showFullProductAddDialog) {
        ProductFormDialog(
            initial = null,
            isHutangMode = isHutang,
            calculatorRates = calculatorRates,
            onDismiss = { showFullProductAddDialog = false },
            onSave = { name, _, cash, marginPct, credit, _, photo ->
                showFullProductAddDialog = false
                onQuickAddProduct(name, cash, marginPct, credit, photo) { created ->
                    selectedProduct = created
                    if (isHutang) {
                        loanTitleText = created.name
                    }
                    if (created.cashPrice > 0L) {
                        baseCashPriceText = created.cashPrice.toString()
                        useCalculatorRates = true
                    } else {
                        totalPriceText = created.defaultCreditPrice.toString()
                    }
                }
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = firstDueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            firstDueDateMillis = utcMidnightToLocalDayMillis(utcMillis)
                            hasCustomFirstDue = true
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showFinalDueDatePicker) {
        val finalPickerState = rememberDatePickerState(initialSelectedDateMillis = finalDueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showFinalDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        finalPickerState.selectedDateMillis?.let { utcMillis ->
                            finalDueDateMillis = utcMidnightToLocalDayMillis(utcMillis)
                            hasCustomFinalDue = true
                        }
                        showFinalDueDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalDueDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = finalPickerState)
        }
    }
}

private fun utcMidnightToLocalDayMillis(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
