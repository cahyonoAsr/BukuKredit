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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.data.model.computeNextDueDateMillis
import com.bukukredit.bukukredit.data.model.generateInstallmentSchedule
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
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
    canUseMidtrans: Boolean = false,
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
    var selectedCustomer by remember(preselectedCustomerId) {
        mutableStateOf(
            preselectedCustomerId?.let { targetId -> customers.firstOrNull { it.id == targetId } }
        )
    }
    var selectedProduct by remember(effectiveProductId, isHutang) {
        mutableStateOf(
            effectiveProductId?.let { targetId -> products.firstOrNull { it.id == targetId } }
        )
    }
    var loanTitleText by remember(effectiveProductId, isHutang) {
        mutableStateOf(
            products.firstOrNull { it.id == effectiveProductId }?.name?.takeIf { isHutang }
                ?: ""
        )
    }
    var customerMenuOpen by remember { mutableStateOf(false) }
    var productMenuOpen by remember { mutableStateOf(false) }

    var showFullCustomerAddDialog by remember { mutableStateOf(false) }
    var showFullProductAddDialog by remember { mutableStateOf(false) }

    // Always resolve the latest Customer record (in case Data Pelanggan NIK was just updated or synced)
    val liveSelectedCustomer = remember(customers, selectedCustomer?.id) {
        customers.firstOrNull { it.id == selectedCustomer?.id } ?: selectedCustomer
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
    var hasSelectedRegion by remember(preselectedCustomerId) {
        val preCustRegion = preselectedCustomerId
            ?.let { targetId -> customers.firstOrNull { it.id == targetId } }
            ?.let { RegionCatalog.normalizeCode(it.regionCode) }
            .orEmpty()
        val preCustPermitted = preCustRegion.isNotEmpty() && (
            isSuperUser || permittedRegions.any { it.effectiveCode().equals(preCustRegion, ignoreCase = true) }
        )
        mutableStateOf(preCustPermitted)
    }
    var hasManuallySelectedRegion by remember(preselectedCustomerId) { mutableStateOf(false) }
    var selectedRegionCode by remember(preselectedCustomerId) {
        val preCustRegion = preselectedCustomerId
            ?.let { targetId -> customers.firstOrNull { it.id == targetId } }
            ?.let { RegionCatalog.normalizeCode(it.regionCode) }
            .orEmpty()
        val preCustPermitted = preCustRegion.isNotEmpty() && (
            isSuperUser || permittedRegions.any { it.effectiveCode().equals(preCustRegion, ignoreCase = true) }
        )
        mutableStateOf(if (preCustPermitted) preCustRegion else "")
    }

    LaunchedEffect(selectedCustomer?.id, selectedCustomer?.regionCode, permittedRegions, isSuperUser) {
        if (!hasManuallySelectedRegion) {
            val custRegion = RegionCatalog.normalizeCode(selectedCustomer?.regionCode)
            if (custRegion.isNotEmpty()) {
                val isPermitted = isSuperUser || permittedRegions.any {
                    it.effectiveCode().equals(custRegion, ignoreCase = true)
                }
                if (isPermitted) {
                    selectedRegionCode = custRegion
                    hasSelectedRegion = true
                }
            }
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

    val effectiveItemLabel = if (isHutang) {
        loanTitleText.trim().ifBlank { "Pinjaman Tunai" }
    } else {
        selectedProduct?.name.orEmpty()
    }
    val hasStoreCustomTemplate = !storeProfile?.agreementTemplate.isNullOrBlank()
    val orderedTemplates = remember(isHutang) {
        CreditAgreementPdfGenerator.orderedTemplatesFor(isHutang)
    }
    var selectedTemplateId by remember(isHutang, hasStoreCustomTemplate) {
        mutableStateOf(
            if (hasStoreCustomTemplate && !isHutang) {
                "CUSTOM_STORE"
            } else {
                CreditAgreementPdfGenerator.defaultTemplateIdFor(isHutang)
            }
        )
    }
    var agreementText by remember { mutableStateOf("") }
    var isAgreementManuallyEdited by remember { mutableStateOf(false) }
    var activeSignatureTarget by remember { mutableStateOf<String?>(null) } // "FIRST", "CUSTOMER", "W1", "W2"
    var savedTemplateNotice by remember { mutableStateOf(false) }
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

    fun generateCurrentTemplateText(templateId: String): String {
        return CreditAgreementPdfGenerator.buildAgreementText(
            templateId = templateId,
            isHutang = isHutang,
            storeName = storeProfile?.storeName.orEmpty().ifBlank { "Toko" },
            storeAddress = storeProfile?.storeAddress.orEmpty(),
            storePhone = storeProfile?.storePhone.orEmpty(),
            customerName = liveSelectedCustomer?.name.orEmpty(),
            customerKtp = normalizedKtp,
            customerPhone = liveSelectedCustomer?.phone.orEmpty(),
            customerAddress = liveSelectedCustomer?.address.orEmpty(),
            itemName = effectiveItemLabel,
            totalPrice = totalVal,
            downPayment = dpVal,
            principal = principal,
            frequency = frequency,
            totalInstallments = tenorVal,
            installmentAmount = effectiveInstallment,
            startDateMillis = startDateMillis,
            firstDueDateMillis = firstDueDateMillis,
            finalDueDateMillis = finalDueDateMillis,
            witness1Name = witness1Name.trim().ifBlank { accountWitness1Name.trim() },
            witness2Name = witness2Name.trim().ifBlank { accountWitness2Name.trim() },
            customStoreTemplate = storeProfile?.agreementTemplate.orEmpty()
        )
    }

    LaunchedEffect(
        selectedTemplateId,
        isHutang,
        liveSelectedCustomer?.id,
        normalizedKtp,
        effectiveItemLabel,
        totalVal,
        dpVal,
        principal,
        frequency,
        tenorVal,
        effectiveInstallment,
        firstDueDateMillis,
        finalDueDateMillis,
        witness1Name,
        witness2Name,
        isAgreementManuallyEdited
    ) {
        if (!isAgreementManuallyEdited || agreementText.isBlank()) {
            agreementText = generateCurrentTemplateText(selectedTemplateId)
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
            var guidedMode by remember { mutableStateOf(false) }
            var guidedStep by remember { mutableIntStateOf(0) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode formulir ringan untuk HP 2 GB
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

                if (!guidedMode || guidedStep == 0) {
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
                            placeholder = { Text(if (isHutang) "Pilih Debitur..." else "Pilih Pelanggan...") },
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

                // Wilayah Dropdown — strictly displays ONLY regions permitted by Super User
                RegionDropdownSelector(
                    selectedRegionCode = selectedRegionCode,
                    permittedRegions = permittedRegions,
                    allRegions = allRegions,
                    allowUnassigned = allowUnassignedRegion,
                    isSuperUser = isSuperUser,
                    requireExplicitSelection = !hasSelectedRegion,
                    placeholderText = if (isHutang) "Pilih wilayah hutang piutang..." else "Pilih wilayah kredit...",
                    label = if (isHutang) "Wilayah Hutang Piutang *" else "Wilayah Kredit *",
                    onSelectRegion = {
                        selectedRegionCode = it
                        hasSelectedRegion = true
                        hasManuallySelectedRegion = true
                        errorMsg = null
                    },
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
                                placeholder = { Text("Pilih Barang...") },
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

                // Foto Pelanggan & Foto KTP Pelanggan (Otomatis diambil dari Data Pelanggan)
                val autoFacePhotoBase64 = liveSelectedCustomer?.facePhotoBase64.orEmpty()
                val autoKtpPhotoBase64 = liveSelectedCustomer?.ktpPhotoBase64.orEmpty()
                val autoFaceBmp = rememberDecodedImageBitmap(autoFacePhotoBase64)
                val autoKtpBmp = rememberDecodedImageBitmap(autoKtpPhotoBase64)
                var zoomedAutoPhoto by remember(liveSelectedCustomer?.id) {
                    mutableStateOf<Pair<String, androidx.compose.ui.graphics.ImageBitmap>?>(null)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credit_auto_customer_kyc_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Foto Pelanggan & KTP (Otomatis dari Data Pelanggan)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Otomatis dilampirkan ke PDF perjanjian saat disimpan.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Foto Pelanggan
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (autoFaceBmp != null) LedgerTokens.InflowGreen.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .let { mod ->
                                        if (autoFaceBmp != null) {
                                            mod.clickable {
                                                zoomedAutoPhoto = "Foto Pelanggan • ${liveSelectedCustomer?.name.orEmpty()}" to autoFaceBmp
                                            }
                                        } else mod
                                    }
                                    .testTag("credit_auto_face_photo_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (autoFaceBmp != null) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = if (autoFaceBmp != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Foto Pelanggan",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (autoFaceBmp != null) {
                                        Image(
                                            bitmap = autoFaceBmp,
                                            contentDescription = "Foto Pelanggan",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Text(
                                            text = "Otomatis • Ketuk perbesar",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LedgerTokens.InflowGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Belum ada di\nData Pelanggan",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Foto KTP Pelanggan
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (autoKtpBmp != null) LedgerTokens.InflowGreen.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .let { mod ->
                                        if (autoKtpBmp != null) {
                                            mod.clickable {
                                                zoomedAutoPhoto = "Foto KTP • ${liveSelectedCustomer?.name.orEmpty()}" to autoKtpBmp
                                            }
                                        } else mod
                                    }
                                    .testTag("credit_auto_ktp_photo_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (autoKtpBmp != null) Icons.Rounded.CheckCircle else Icons.Rounded.Badge,
                                            contentDescription = null,
                                            tint = if (autoKtpBmp != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Foto KTP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (autoKtpBmp != null) {
                                        Image(
                                            bitmap = autoKtpBmp,
                                            contentDescription = "Foto KTP Pelanggan",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Text(
                                            text = "Otomatis • Ketuk perbesar",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LedgerTokens.InflowGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Belum ada di\nData Pelanggan",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val zoomedPhoto = zoomedAutoPhoto
                if (zoomedPhoto != null) {
                    AlertDialog(
                        onDismissRequest = { zoomedAutoPhoto = null },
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
                            TextButton(onClick = { zoomedAutoPhoto = null }) { Text("Tutup") }
                        }
                    )
                }

                }

                if (!guidedMode || guidedStep == 1) {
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
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val methods = if (canUseMidtrans) {
                            PaymentMethod.entries
                        } else {
                            listOf(PaymentMethod.TUNAI, PaymentMethod.TRANSFER, PaymentMethod.QRIS)
                        }
                        methods.forEach { m ->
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

                }

                if (!guidedMode || guidedStep == 2) {
                    // 1. Foto Serah Terima Barang / Dana Hutang (Wajib)
                    StandalonePhotoPickerCard(
                        title = if (isHutang) {
                            "Foto Serah Terima Dana Hutang (Wajib)"
                        } else {
                            "Foto Penerimaan Barang & Pelanggan (Wajib)"
                        },
                        icon = Icons.Rounded.CameraAlt,
                        base64 = handoverPhotoBase64,
                        testTagPrefix = "credit_handover_photo",
                        maxDimensionPx = 720,
                        maxBase64Chars = 220_000,
                        requiredHint = if (isHutang) {
                            "Ambil foto penerima dana / bukti transfer untuk lampiran PDF perjanjian hutang."
                        } else {
                            "Ambil foto pelanggan bersama barang yang diterima untuk lampiran PDF perjanjian."
                        },
                        onPhotoChanged = {
                            handoverPhotoBase64 = it
                            errorMsg = null
                        }
                    )

                    // 2. Template Perjanjian (10 Template: 5 Inti + 5 Baru) + Naskah Dapat Diedit
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isHutang) {
                                            "Perjanjian Hutang Piutang (10 Template)"
                                        } else {
                                            "Perjanjian Kredit (10 Template)"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hasStoreCustomTemplate) {
                                    FilterChip(
                                        selected = selectedTemplateId == "CUSTOM_STORE",
                                        onClick = {
                                            selectedTemplateId = "CUSTOM_STORE"
                                            isAgreementManuallyEdited = false
                                            agreementText = generateCurrentTemplateText("CUSTOM_STORE")
                                        },
                                        label = { Text("Template Toko") },
                                        modifier = Modifier.testTag("template_chip_CUSTOM_STORE")
                                    )
                                }
                                orderedTemplates.forEach { tpl ->
                                    FilterChip(
                                        selected = selectedTemplateId == tpl.id,
                                        onClick = {
                                            selectedTemplateId = tpl.id
                                            isAgreementManuallyEdited = false
                                            agreementText = generateCurrentTemplateText(tpl.id)
                                        },
                                        label = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(tpl.shortLabel, maxLines = 1)
                                                if (tpl.isNewTemplate) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "BARU",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("template_chip_${tpl.id}")
                                    )
                                }
                            }

                            val activePreset = remember(selectedTemplateId) {
                                if (selectedTemplateId == "CUSTOM_STORE") null
                                else CreditAgreementPdfGenerator.findTemplate(selectedTemplateId)
                            }
                            Text(
                                text = activePreset?.let { "${it.title} — ${it.subtitle}" }
                                    ?: "Menggunakan Template Default Toko yang tersimpan di pengaturan.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = agreementText,
                                onValueChange = {
                                    agreementText = it
                                    isAgreementManuallyEdited = true
                                    errorMsg = null
                                },
                                label = {
                                    Text(if (isHutang) "Isi Surat Perjanjian Hutang Piutang" else "Isi Surat Perjanjian Kredit")
                                },
                                minLines = 5,
                                maxLines = 10,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("agreement_text_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isAgreementManuallyEdited = false
                                        agreementText = generateCurrentTemplateText(selectedTemplateId)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("reset_agreement_template_btn")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Isi Ulang Template", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (canSaveDefaultTemplate && onSaveDefaultAgreementTemplate != null) {
                                    OutlinedButton(
                                        onClick = {
                                            if (agreementText.isNotBlank()) {
                                                onSaveDefaultAgreementTemplate(agreementText.trim())
                                                savedTemplateNotice = true
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag("save_default_template_btn")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Default Toko", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (savedTemplateNotice) {
                                Text(
                                    text = "Tersimpan sebagai template default toko.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LedgerTokens.InflowGreen
                                )
                            }
                        }
                    }

                    // 3. Tanda Tangan Para Pihak & Saksi-Saksi (4 Pihak)
                    val resolvedFirstSig = firstPartySignatureBase64.ifBlank { accountFirstPartySignature }
                    val resolvedCustSig = contractSignatureBase64.ifBlank { customerProfileSignature }
                    val resolvedW1Sig = witness1SignatureBase64.ifBlank { accountWitness1Signature }
                    val resolvedW2Sig = witness2SignatureBase64.ifBlank { accountWitness2Signature }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Draw,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Tanda Tangan Para Pihak & Saksi-Saksi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ContractSignatureSlotCard(
                                    roleLabel = if (isHutang) "Pihak I (Pemberi)" else "Pihak I (Toko)",
                                    personLabel = storeProfile?.storeName?.ifBlank { "Toko" } ?: "Toko",
                                    signatureBase64 = resolvedFirstSig,
                                    isRequired = false,
                                    testTag = "sign_first_party_btn",
                                    onSignClick = { activeSignatureTarget = "FIRST" },
                                    modifier = Modifier.weight(1f)
                                )
                                ContractSignatureSlotCard(
                                    roleLabel = if (isHutang) "Pihak II (Debitur)*" else "Pihak II (Pembeli)*",
                                    personLabel = liveSelectedCustomer?.name?.ifBlank { "Pelanggan" } ?: "Pelanggan",
                                    signatureBase64 = resolvedCustSig,
                                    isRequired = true,
                                    testTag = "sign_customer_btn",
                                    onSignClick = { activeSignatureTarget = "CUSTOMER" },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider()

                            Text(
                                text = "Saksi-Saksi (Akan Tercetak di PDF Perjanjian)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = witness1Name,
                                onValueChange = {
                                    witness1Name = it
                                    isWitness1NameOverridden = true
                                },
                                label = { Text("Nama Saksi I") },
                                placeholder = { Text("Contoh: Budi Santoso") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("witness1_name_input")
                            )
                            ContractSignatureSlotCard(
                                roleLabel = "Tanda Tangan Saksi I",
                                personLabel = witness1Name.trim().ifBlank { "Belum diisi" },
                                signatureBase64 = resolvedW1Sig,
                                isRequired = false,
                                testTag = "sign_witness1_btn",
                                onSignClick = { activeSignatureTarget = "W1" },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = witness2Name,
                                onValueChange = {
                                    witness2Name = it
                                    isWitness2NameOverridden = true
                                },
                                label = { Text("Nama Saksi II") },
                                placeholder = { Text("Contoh: Siti Aminah") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("witness2_name_input")
                            )
                            ContractSignatureSlotCard(
                                roleLabel = "Tanda Tangan Saksi II",
                                personLabel = witness2Name.trim().ifBlank { "Belum diisi" },
                                signatureBase64 = resolvedW2Sig,
                                isRequired = false,
                                testTag = "sign_witness2_btn",
                                onSignClick = { activeSignatureTarget = "W2" },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (guidedMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (guidedStep > 0) {
                            OutlinedButton(
                                onClick = { guidedStep -= 1 },
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("Sebelumnya")
                            }
                        }
                        if (guidedStep < 2) {
                            Button(
                                onClick = { guidedStep += 1 },
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("Lanjut Langkah ${guidedStep + 2}/3")
                            }
                        }
                    }
                }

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
                    val c = liveSelectedCustomer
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
                        !hasSelectedRegion -> errorMsg = if (isHutang) {
                            "Pilih wilayah hutang piutang terlebih dahulu."
                        } else {
                            "Pilih wilayah kredit terlebih dahulu."
                        }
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

    val sigTarget = activeSignatureTarget
    if (sigTarget != null) {
        val sigTitle = when (sigTarget) {
            "FIRST" -> if (isHutang) "TTD Pihak Pertama (Pemberi Pinjaman)" else "TTD Pihak Pertama (Toko)"
            "CUSTOMER" -> if (isHutang) "TTD Pihak Kedua (Penerima / Debitur)" else "TTD Pihak Kedua (Pelanggan)"
            "W1" -> "TTD Saksi I"
            else -> "TTD Saksi II"
        }
        SignaturePadDialog(
            title = sigTitle,
            onDismiss = { activeSignatureTarget = null },
            onSave = { encodedSig ->
                when (sigTarget) {
                    "FIRST" -> {
                        firstPartySignatureBase64 = encodedSig
                        isFirstPartySignatureOverridden = true
                    }
                    "CUSTOMER" -> {
                        contractSignatureBase64 = encodedSig
                        overriddenCustomerSigForId = liveSelectedCustomer?.id
                    }
                    "W1" -> {
                        witness1SignatureBase64 = encodedSig
                        isWitness1SigOverridden = true
                    }
                    "W2" -> {
                        witness2SignatureBase64 = encodedSig
                        isWitness2SigOverridden = true
                    }
                }
                errorMsg = null
                activeSignatureTarget = null
            }
        )
    }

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

@Composable
internal fun ContractSignatureSlotCard(
    roleLabel: String,
    personLabel: String,
    signatureBase64: String,
    isRequired: Boolean,
    testTag: String,
    onSignClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sigBmp = rememberDecodedImageBitmap(signatureBase64)
    val borderColor = when {
        sigBmp != null -> LedgerTokens.InflowGreen.copy(alpha = 0.65f)
        isRequired -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clickable(onClick = onSignClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (sigBmp != null) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = LedgerTokens.InflowGreen,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sigBmp != null) {
                Image(
                    bitmap = sigBmp,
                    contentDescription = "$roleLabel $personLabel",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isRequired) "Ketuk untuk TTD (Wajib)" else "Ketuk untuk TTD",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRequired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = personLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

