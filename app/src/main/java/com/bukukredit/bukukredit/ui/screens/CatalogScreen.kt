package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import androidx.compose.runtime.snapshotFlow
import com.bukukredit.bukukredit.ui.theme.buildSubSectionTransition
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import android.graphics.BitmapFactory
import android.util.Base64
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.MlKitDocumentScanner
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

import com.bukukredit.bukukredit.data.model.CustomerIdentityValidationResult
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidator
import com.bukukredit.bukukredit.data.model.CustomerPortalAccount
import com.bukukredit.bukukredit.data.model.CustomerPortalStatus
import com.bukukredit.bukukredit.data.model.RegisteredIdentityEntry
import com.bukukredit.bukukredit.data.model.RegisteredIdentityRole
import com.bukukredit.bukukredit.ui.theme.LedgerTokens

val LocalActivePortalStoreCode = compositionLocalOf { "" }
val LocalWorkspacePortalAccounts = compositionLocalOf<List<CustomerPortalAccount>> { emptyList() }
val LocalRegisteredIdentities = compositionLocalOf<List<RegisteredIdentityEntry>> { emptyList() }

internal fun isCustomerOnlinePortalActive(
    customer: Customer,
    portalAccounts: List<CustomerPortalAccount>
): Boolean {
    val cleanEmail = customer.googleEmail.trim().lowercase()
    val cleanUid = customer.googleUid.trim().ifBlank {
        when {
            customer.id.startsWith("portal_kredit_") -> customer.id.removePrefix("portal_kredit_").trim()
            customer.id.startsWith("portal_hutang_") -> customer.id.removePrefix("portal_hutang_").trim()
            else -> ""
        }
    }
    val hasActivePortalAccount = portalAccounts.any { acc ->
        acc.portalStatusEnum() != CustomerPortalStatus.REMOVED && (
            (cleanUid.isNotBlank() && acc.uid == cleanUid) ||
                acc.linkedCustomerId == customer.id ||
                (cleanEmail.isNotBlank() && acc.email.equals(cleanEmail, ignoreCase = true))
            )
    }
    return hasActivePortalAccount || (cleanEmail.isNotBlank() && customer.onlinePortalEnabled)
}

@Composable
fun CatalogScreen(
    data: LedgerWorkspaceData,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    onSaveCustomer: (
        id: String?,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        regionCode: String,
        googleEmail: String,
        creditLimitRupiah: Long
    ) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onSaveProduct: (
        id: String?,
        name: String,
        category: String,
        cashPrice: Long,
        creditMarginPercent: Double,
        creditPrice: Long,
        stock: Long,
        photoBase64: String
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onStartCreditForCustomer: (Customer) -> Unit,
    onStartCreditForProduct: (ProductItem) -> Unit,
    onOpenCustomerInPortal: (Customer) -> Unit = {},
    onOpenAiBusinessHub: (AiBusinessHubTab) -> Unit = {},
    onOpenUxStudio: (AiUxStudioTab) -> Unit = {}
) {
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val workspacePortalAccounts = LocalWorkspacePortalAccounts.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pelanggan/Debitur, 1 = Barang/Paket Pinjaman
    var portalOnlineFilter by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = Portal Online, 2 = Tidak Online
    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(300L)
            debouncedQuery = searchQuery
        }
    }

    var customerDialogTarget by remember { mutableStateOf<Customer?>(null) }
    var showAddCustomer by remember { mutableStateOf(false) }
    var kycViewerTarget by remember { mutableStateOf<Customer?>(null) }
    var deleteCustomerTarget by remember { mutableStateOf<Customer?>(null) }

    var productDialogTarget by remember { mutableStateOf<ProductItem?>(null) }
    var showAddProduct by remember { mutableStateOf(false) }
    var deleteProductTarget by remember { mutableStateOf<ProductItem?>(null) }

    val onlinePortalIds = remember(data.customers, workspacePortalAccounts) {
        data.customers.filter { isCustomerOnlinePortalActive(it, workspacePortalAccounts) }
            .map { it.id }
            .toSet()
    }
    val onlineCount = onlinePortalIds.size
    val offlineCount = (data.customers.size - onlineCount).coerceAtLeast(0)

    val filteredCustomers = remember(data.customers, debouncedQuery, portalOnlineFilter, onlinePortalIds) {
        val byQuery = if (debouncedQuery.isBlank()) data.customers
        else data.customers.filter {
            it.name.contains(debouncedQuery, ignoreCase = true) ||
                it.ktpNumber.contains(debouncedQuery, ignoreCase = true) ||
                it.phone.contains(debouncedQuery, ignoreCase = true) ||
                it.address.contains(debouncedQuery, ignoreCase = true) ||
                it.googleEmail.contains(debouncedQuery, ignoreCase = true)
        }
        when (portalOnlineFilter) {
            1 -> byQuery.filter { it.id in onlinePortalIds }
            2 -> byQuery.filter { it.id !in onlinePortalIds }
            else -> byQuery
        }
    }

    val filteredProducts = remember(data.products, debouncedQuery) {
        if (debouncedQuery.isBlank()) data.products
        else data.products.filter {
            it.name.contains(debouncedQuery, ignoreCase = true) ||
                it.category.contains(debouncedQuery, ignoreCase = true)
        }
    }

    val canAddCustomer = data.permissions.canCreateCustomer
    val canEditCustomer = data.permissions.canEditCustomer
    val canManageProducts = data.permissions.canCreateProduct
    val canCreateCredit = data.permissions.canCreateCredit
    val canDelete = data.permissions.canDeleteRecords

    val catalogAppearance = LocalAppAppearance.current
    val customerListState = rememberLazyListState()
    val productListState = rememberLazyListState()
    val activeListState = if (selectedTab == 0) customerListState else productListState
    BindScrollPerformanceGate(activeListState)

    var pageSize by remember { mutableIntStateOf(DEFAULT_DATA_PAGE_SIZE) }
    var customerVisibleLimit by remember(debouncedQuery, data.appMode, pageSize) {
        mutableIntStateOf(pageSize)
    }
    var productVisibleLimit by remember(debouncedQuery, data.appMode, pageSize) {
        mutableIntStateOf(pageSize)
    }

    val activeCreditsByCustomerId = remember(data.credits) {
        buildMap<String, Int> {
            data.credits.forEach { credit ->
                if (credit.statusEnum() == CreditStatus.ACTIVE) {
                    put(credit.customerId, (get(credit.customerId) ?: 0) + 1)
                }
            }
        }
    }

    val visibleCustomers = remember(filteredCustomers, customerVisibleLimit, pageSize) {
        if (pageSize == Int.MAX_VALUE || filteredCustomers.size <= customerVisibleLimit) filteredCustomers
        else filteredCustomers.take(customerVisibleLimit)
    }
    val visibleProducts = remember(filteredProducts, productVisibleLimit, pageSize) {
        if (pageSize == Int.MAX_VALUE || filteredProducts.size <= productVisibleLimit) filteredProducts
        else filteredProducts.take(productVisibleLimit)
    }

    // Seamless continuous vertical scroll prefetch for both Pelanggan and Barang lists
    val prefetchItems = com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences.current.autoPrefetchThresholdItems
        .coerceIn(1, 30)
    LaunchedEffect(activeListState, selectedTab, pageSize, filteredCustomers.size, filteredProducts.size, prefetchItems) {
        if (pageSize == Int.MAX_VALUE) return@LaunchedEffect
        snapshotFlow {
            val lastIdx = activeListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastIdx
        }.collect { lastIdx ->
            if (selectedTab == 0) {
                val currentLimit = customerVisibleLimit
                if (filteredCustomers.size > currentLimit && lastIdx >= (currentLimit - prefetchItems).coerceAtLeast(0)) {
                    customerVisibleLimit = (currentLimit + pageSize).coerceAtMost(filteredCustomers.size)
                }
            } else {
                val currentLimit = productVisibleLimit
                if (filteredProducts.size > currentLimit && lastIdx >= (currentLimit - prefetchItems).coerceAtLeast(0)) {
                    productVisibleLimit = (currentLimit + pageSize).coerceAtMost(filteredProducts.size)
                }
            }
        }
    }

    val bottomClearance = LocalBottomNavOverlayClearance.current

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            val showFab = if (selectedTab == 0) canAddCustomer else canManageProducts
            if (showFab) {
                com.bukukredit.bukukredit.ui.theme.StyledFloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) showAddCustomer = true else showAddProduct = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(bottom = bottomClearance)
                        .tactilePressScale()
                        .testTag(if (selectedTab == 0) "add_customer_fab" else "add_product_fab")
                ) {
                    PackButtonIcon(
                        action = ButtonActionIcon.ADD_NEW,
                        contentDescription = when {
                            selectedTab == 0 && isHutangMode -> "Tambah Debitur"
                            selectedTab == 0 -> "Tambah Pelanggan"
                            isHutangMode -> "Tambah Paket Pinjaman"
                            else -> "Tambah Barang"
                        },
                        isHutangMode = isHutangMode,
                        iconSize = 22.dp
                    )
                }
            }
        }
    ) { innerPadding ->
        Android17UpwardDrawerLayout(
            activeTabKey = "CATALOG",
            appearance = catalogAppearance,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            topHeader = {
                Text(
                    text = if (isHutangMode) "Debitur & Paket Pinjaman" else "Pelanggan & Katalog Barang",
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

            val catalogAiAccess = LocalAiFeatureAccess.current
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = activeListState,
                    flingBehavior = rememberSmoothVerticalFlingBehavior(),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = listTopPadding,
                        bottom = bottomClearance + 84.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(catalogAppearance.layoutDensity.itemSpacingDp.dp)
                ) {
                    if (!canAddCustomer && !canManageProducts) {
                        item(key = "catalog_readonly_banner", contentType = "readonly_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isHutangMode) {
                                        "Mode ${data.currentRole.labelId}: hanya melihat data debitur & paket pinjaman."
                                    } else {
                                        "Mode ${data.currentRole.labelId}: hanya melihat data pelanggan & katalog barang."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (selectedTab == 0) {
                        val allowLoyalty = catalogAiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_LOYALTY_PRICING)
                        val allowCleaner = catalogAiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_UX_STUDIO_HUB)
                        if (allowLoyalty || allowCleaner) {
                            item(key = "catalog_ai_loyalty_banner", contentType = "ai_banner") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (allowLoyalty) {
                                        FilledTonalButton(
                                            onClick = { onOpenAiBusinessHub(AiBusinessHubTab.LOYALTY_REPEAT) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("catalog_ai_loyalty_button")
                                        ) {
                                            Icon(Icons.Rounded.Loyalty, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Loyal AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (allowCleaner) {
                                        OutlinedButton(
                                            onClick = { onOpenUxStudio(AiUxStudioTab.DATA_CLEANER) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("catalog_ai_data_cleaner_button")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Rapikan Data", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        item(key = "catalog_portal_status_filter", contentType = "portal_filter") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                androidx.compose.material3.FilterChip(
                                    selected = portalOnlineFilter == 0,
                                    onClick = { portalOnlineFilter = 0 },
                                    label = { Text("Semua (${data.customers.size})", maxLines = 1) },
                                    modifier = Modifier.testTag("catalog_filter_portal_all")
                                )
                                androidx.compose.material3.FilterChip(
                                    selected = portalOnlineFilter == 1,
                                    onClick = { portalOnlineFilter = 1 },
                                    label = { Text("Portal Online ($onlineCount)", maxLines = 1) },
                                    modifier = Modifier.testTag("catalog_filter_portal_online")
                                )
                                androidx.compose.material3.FilterChip(
                                    selected = portalOnlineFilter == 2,
                                    onClick = { portalOnlineFilter = 2 },
                                    label = { Text("Tidak Online ($offlineCount)", maxLines = 1) },
                                    modifier = Modifier.testTag("catalog_filter_portal_offline")
                                )
                            }
                        }
                        if (filteredCustomers.isEmpty()) {
                            item(key = "catalog_customers_empty", contentType = "empty") {
                                EmptyCatalogState(
                                    icon = Icons.Rounded.People,
                                    title = if (isHutangMode) "Belum ada data debitur" else "Belum ada data pelanggan",
                                    subtitle = if (isHutangMode) {
                                        "Tambahkan data debitur lengkap dengan No. KTP, WA, alamat, dan berkas verifikasi."
                                    } else {
                                        "Tambahkan data pelanggan lengkap dengan No. KTP, WA, alamat, dan berkas verifikasi."
                                    }
                                )
                            }
                        } else {
                            items(
                                items = visibleCustomers,
                                key = { "cust_${it.id}" },
                                contentType = { "customer_card" }
                            ) { customer ->
                                val activeCount = activeCreditsByCustomerId[customer.id] ?: 0
                                val isOnlinePortal = customer.id in onlinePortalIds
                                val ownerLabel = if (data.currentRole == WorkspaceRole.SUPER_USER) {
                                    data.ownerNamesByAccountId[customer.ownerAccountId]
                                        ?: if (customer.ownerAccountId.isBlank()) "Super User" else null
                                } else null
                                CustomerCard(
                                    customer = customer,
                                    isHutangMode = isHutangMode,
                                    isPortalOnline = isOnlinePortal,
                                    activeCreditsCount = activeCount,
                                    ownerLabel = ownerLabel,
                                    availableRegions = data.availableRegions,
                                    canEdit = canEditCustomer,
                                    canCreateCredit = canCreateCredit,
                                    canDelete = canDelete,
                                    onOpenCustomerPortal = { onOpenCustomerInPortal(customer) },
                                    onViewKyc = { kycViewerTarget = customer },
                                    onStartCredit = { onStartCreditForCustomer(customer) },
                                    onEdit = { customerDialogTarget = customer },
                                    onRequestDelete = { deleteCustomerTarget = customer }
                                )
                            }
                            if (pageSize != Int.MAX_VALUE && filteredCustomers.size > customerVisibleLimit) {
                                item(key = "catalog_customers_load_more", contentType = "load_more") {
                                    OutlinedButton(
                                        onClick = { customerVisibleLimit += pageSize },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("catalog_customers_load_more")
                                    ) {
                                        Text("Tampilkan lebih banyak (${filteredCustomers.size - customerVisibleLimit} lagi)")
                                    }
                                }
                            }
                        }
                    } else {
                        val allowPricing = catalogAiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_LOYALTY_PRICING)
                        val allowPromo = catalogAiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_UX_STUDIO_HUB)
                        if (allowPricing || allowPromo) {
                            item(key = "catalog_ai_pricing_banner", contentType = "ai_banner") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (allowPricing) {
                                        FilledTonalButton(
                                            onClick = { onOpenAiBusinessHub(AiBusinessHubTab.CATALOG_PRICING) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("catalog_ai_pricing_button")
                                        ) {
                                            Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Analisa Harga AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (allowPromo) {
                                        OutlinedButton(
                                            onClick = { onOpenUxStudio(AiUxStudioTab.PROMO_CARD) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("catalog_ai_promo_wa_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Kartu Promo WA", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        if (filteredProducts.isEmpty()) {
                            item(key = "catalog_products_empty", contentType = "empty") {
                                EmptyCatalogState(
                                    icon = if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Inventory2,
                                    title = if (isHutangMode) "Belum ada paket pinjaman" else "Belum ada barang di katalog",
                                    subtitle = if (isHutangMode) {
                                        "Tambahkan paket pinjaman (Harian, Mingguan, Bulanan) beserta pokok & jasa untuk pencatatan cepat."
                                    } else {
                                        "Tambahkan barang beserta foto, harga modal, dan persentase harga kredit."
                                    }
                                )
                            }
                        } else {
                            items(
                                items = visibleProducts,
                                key = { "prod_${it.id}" },
                                contentType = { "product_card" }
                            ) { product ->
                                ProductCard(
                                    product = product,
                                    isHutangMode = isHutangMode,
                                    canEdit = canManageProducts,
                                    canCreateCredit = canCreateCredit,
                                    canDelete = canDelete,
                                    onStartCredit = { onStartCreditForProduct(product) },
                                    onEdit = { productDialogTarget = product },
                                    onRequestDelete = { deleteProductTarget = product }
                                )
                            }
                            if (pageSize != Int.MAX_VALUE && filteredProducts.size > productVisibleLimit) {
                                item(key = "catalog_products_load_more", contentType = "load_more") {
                                    OutlinedButton(
                                        onClick = { productVisibleLimit += pageSize },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("catalog_products_load_more")
                                    ) {
                                        Text("Tampilkan lebih banyak (${filteredProducts.size - productVisibleLimit} lagi)")
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating & pinned slim search bar with inline Pelanggan/Barang dropdown directly to the left of the page-size number filter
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
                        placeholder = when {
                            selectedTab == 0 && isHutangMode -> "Cari debitur..."
                            selectedTab == 0 -> "Cari pelanggan..."
                            isHutangMode -> "Cari paket..."
                            else -> "Cari barang..."
                        },
                        pageSize = pageSize,
                        onPageSizeChange = { pageSize = it },
                        searchTestTag = "catalog_search_input",
                        pageSizeTestTag = "catalog_page_size_selector",
                        extraFilterSlot = {
                            CatalogTabInlineDropdown(
                                selectedTab = selectedTab,
                                isHutangMode = isHutangMode,
                                customerCount = data.customers.size,
                                productCount = data.products.size,
                                onSelectTab = { selectedTab = it }
                            )
                        }
                    )
                }
            }
        }
    }

    if (showAddCustomer || customerDialogTarget != null) {
        CustomerFormDialog(
            initial = customerDialogTarget,
            isHutangMode = isHutangMode,
            permittedRegions = data.permittedRegionsForActor,
            allRegions = data.availableRegions,
            defaultRegionCode = data.defaultRegionCodeForNewEntry,
            allowUnassignedRegion = data.canChooseUnassignedRegion,
            isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER,
            registeredIdentities = data.registeredIdentities,
            onDismiss = {
                showAddCustomer = false
                customerDialogTarget = null
            },
            onSave = { name, ktpNumber, phone, address, notes, facePhoto, ktpPhoto, signature, regionCode ->
                val id = customerDialogTarget?.id
                showAddCustomer = false
                customerDialogTarget = null
                onSaveCustomer(id, name, ktpNumber, phone, address, notes, facePhoto, ktpPhoto, signature, regionCode, customerDialogTarget?.googleEmail.orEmpty(), customerDialogTarget?.creditLimitRupiah ?: 0L)
            },
            onSaveWithPortalFields = { name, ktpNumber, phone, address, notes, facePhoto, ktpPhoto, signature, regionCode, gEmail, limitRp ->
                val id = customerDialogTarget?.id
                showAddCustomer = false
                customerDialogTarget = null
                onSaveCustomer(id, name, ktpNumber, phone, address, notes, facePhoto, ktpPhoto, signature, regionCode, gEmail, limitRp)
            }
        )
    }

    kycViewerTarget?.let { target ->
        val latest = data.customers.find { it.id == target.id } ?: target
        CustomerKycViewerDialog(
            customer = latest,
            onDismiss = { kycViewerTarget = null }
        )
    }

    if (showAddProduct || productDialogTarget != null) {
        ProductFormDialog(
            initial = productDialogTarget,
            isHutangMode = isHutangMode,
            calculatorRates = calculatorRates,
            onDismiss = {
                showAddProduct = false
                productDialogTarget = null
            },
            onSave = { name, category, cash, marginPct, credit, stock, photoBase64 ->
                val id = productDialogTarget?.id
                showAddProduct = false
                productDialogTarget = null
                onSaveProduct(id, name, category, cash, marginPct, credit, stock, photoBase64)
            }
        )
    }
    deleteCustomerTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCustomerTarget = null },
            title = { Text(if (isHutangMode) "Hapus Debitur & Semua Riwayat?" else "Hapus Pelanggan & Semua Riwayat?") },
            text = {
                Text(
                    "Menghapus ${target.name} akan otomatis menghapus data di Mode Kredit & Hutang Piutang beserta SELURUH riwayat kontrak aktif/belum lunas, pembayaran, pengajuan online, dan perubahan biodata. Akun Mode Pelanggan juga akan otomatis keluar."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCustomerTarget = null
                        onDeleteCustomer(target.id)
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus Semua") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCustomerTarget = null }) { Text("Batal") }
            }
        )
    }

    deleteProductTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteProductTarget = null },
            title = { Text(if (isHutangMode) "Hapus Paket Pinjaman?" else "Hapus Barang?") },
            text = {
                Text(
                    if (isHutangMode) "Hapus paket ${target.name} dari daftar paket pinjaman?"
                    else "Hapus ${target.name} dari katalog barang?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    deleteProductTarget = null
                    onDeleteProduct(target.id)
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteProductTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CustomerCard(
    customer: Customer,
    isHutangMode: Boolean = false,
    isPortalOnline: Boolean = false,
    activeCreditsCount: Int,
    ownerLabel: String? = null,
    availableRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    canEdit: Boolean,
    canCreateCredit: Boolean,
    canDelete: Boolean,
    onOpenCustomerPortal: () -> Unit = {},
    onViewKyc: () -> Unit,
    onStartCredit: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val hasContactDetails = customer.ktpNumber.isNotBlank() ||
        customer.phone.isNotBlank() ||
        customer.address.isNotBlank()

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(appearance.layoutDensity.cardPaddingDp.dp)) {
            // Top Row: Avatar + Clickable Name (opens Mode Pelanggan) + Portal Online / Tidak Online badge + Edit & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                CustomerAvatarThumb(
                    name = customer.name,
                    facePhotoBase64 = customer.facePhotoBase64,
                    onClick = if (customer.kycCount() > 0) onViewKyc else null
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenCustomerPortal)
                            .padding(vertical = 2.dp)
                            .testTag("open_customer_portal_${customer.id}")
                    ) {
                        Text(
                            text = customer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka Mode Pelanggan untuk ${customer.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        if (activeCreditsCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isHutangMode) "$activeCreditsCount hutang" else "$activeCreditsCount kredit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (isPortalOnline) {
                                LedgerTokens.InflowGreen.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag(
                                if (isPortalOnline) "badge_portal_online_${customer.id}"
                                else "badge_portal_offline_${customer.id}"
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPortalOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (isPortalOnline) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isPortalOnline) "Portal Online" else "Tidak Online",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isPortalOnline) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        val hasRegionBadge = RegionCatalog.isAssigned(customer.regionCode)
                        if (hasRegionBadge) {
                            RegionBadgeChip(
                                regionCode = customer.regionCode,
                                regions = availableRegions,
                                compact = true
                            )
                        }
                        if (!ownerLabel.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Milik: $ownerLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                if (canEdit || canDelete) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (canEdit) {
                            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = if (isHutangMode) "Edit debitur" else "Edit pelanggan"
                                )
                            }
                        }
                        if (canDelete) {
                            IconButton(onClick = onRequestDelete, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = if (isHutangMode) "Hapus debitur" else "Hapus pelanggan",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Middle Row: KTP, Phone & Address on left, Buat Cicilan button directly beneath Edit & Delete on right
            if (hasContactDetails || canCreateCredit) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (customer.ktpNumber.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "KTP: ${customer.ktpNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (customer.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = customer.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (customer.address.isNotBlank()) {
                            Text(
                                text = customer.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (customer.creditLimitRupiah > 0L || customer.googleEmail.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        if (customer.creditLimitRupiah > 0L) {
                                            append("Limit Online: ${FormatUtils.formatRupiah(customer.creditLimitRupiah)}")
                                        }
                                        if (customer.googleEmail.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(customer.googleEmail)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (canCreateCredit) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onStartCredit,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(appearance.buttonSize.heightDp.dp)
                                .testTag("start_credit_customer_${customer.id}")
                        ) {
                            PackButtonIcon(
                                action = ButtonActionIcon.RECEIPT,
                                isHutangMode = isHutangMode,
                                iconSize = 16.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHutangMode) "Catat Hutang" else "Buat Cicilan",
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
            CustomerKycBadgesRow(
                customer = customer,
                onOpenViewer = onViewKyc
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: ProductItem,
    isHutangMode: Boolean = false,
    canEdit: Boolean,
    canCreateCredit: Boolean,
    canDelete: Boolean,
    onStartCredit: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val productBmp = rememberDecodedImageBitmap(product.photoBase64)
    val (creditLineText, cashLineText) = remember(
        product.id,
        product.defaultCreditPrice,
        product.cashPrice,
        product.creditMarginPercent,
        product.stock,
        isHutangMode
    ) {
        val pctLabel = CalculatorRatePreferences.formatRateNumber(product.creditMarginPercent)
        val line1 = if (isHutangMode) {
            "Pengembalian: ${FormatUtils.formatRupiah(product.defaultCreditPrice)} (+$pctLabel%)"
        } else {
            "Kredit: ${FormatUtils.formatRupiah(product.defaultCreditPrice)} (+$pctLabel%)"
        }
        val line2 = if (isHutangMode) {
            "Pokok: ${FormatUtils.formatRupiah(product.cashPrice)} • Kuota: ${product.stock}"
        } else {
            "Modal: ${FormatUtils.formatRupiah(product.cashPrice)} • Stok: ${product.stock} unit"
        }
        line1 to line2
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (productBmp != null) {
                        Image(
                            bitmap = productBmp,
                            contentDescription = if (isHutangMode) "Foto paket ${product.name}" else "Foto barang ${product.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = product.category.ifBlank { if (isHutangMode) "Bulanan" else "Umum" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = creditLineText,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = cashLineText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canEdit) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = if (isHutangMode) "Edit paket pinjaman" else "Edit barang")
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onRequestDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = if (isHutangMode) "Hapus paket pinjaman" else "Hapus barang", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (canCreateCredit) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                FilledTonalButton(
                    onClick = onStartCredit,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(appearance.buttonSize.heightDp.dp)
                        .testTag("start_credit_product_${product.id}")
                ) {
                    Icon(
                        if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isHutangMode) "Gunakan Paket Pinjaman Ini" else "Kreditkan Barang Ini")
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CustomerFormDialog(
    initial: Customer?,
    isHutangMode: Boolean = false,
    permittedRegions: List<RegionItem> = emptyList(),
    allRegions: List<RegionItem> = permittedRegions,
    defaultRegionCode: String = RegionCatalog.UNASSIGNED_CODE,
    allowUnassignedRegion: Boolean = true,
    isSuperUser: Boolean = true,
    activeStoreCode: String = "",
    registeredIdentities: List<RegisteredIdentityEntry> = LocalRegisteredIdentities.current,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        regionCode: String
    ) -> Unit,
    onSaveWithPortalFields: ((
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        regionCode: String,
        googleEmail: String,
        creditLimitRupiah: Long
    ) -> Unit)? = null
) {
    val personNoun = if (isHutangMode) "Debitur" else "Pelanggan"
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var ktpNumber by remember { mutableStateOf(initial?.ktpNumber ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var googleEmailInput by remember { mutableStateOf(initial?.googleEmail ?: "") }
    var creditLimitInput by remember {
        mutableStateOf(if ((initial?.creditLimitRupiah ?: 0L) > 0L) initial!!.creditLimitRupiah.toString() else "")
    }
    var facePhotoBase64 by remember { mutableStateOf(initial?.facePhotoBase64 ?: "") }
    var ktpPhotoBase64 by remember { mutableStateOf(initial?.ktpPhotoBase64 ?: "") }
    var signatureBase64 by remember { mutableStateOf(initial?.signatureBase64 ?: "") }
    var selectedRegionCode by remember(initial?.id, defaultRegionCode, permittedRegions) {
        val raw = RegionCatalog.normalizeCode(initial?.regionCode).ifEmpty {
            RegionCatalog.normalizeCode(defaultRegionCode)
        }
        val clamped = when {
            isSuperUser -> raw
            permittedRegions.isEmpty() -> RegionCatalog.UNASSIGNED_CODE
            permittedRegions.any { it.effectiveCode().equals(raw, ignoreCase = true) } -> raw
            else -> permittedRegions.first().effectiveCode()
        }
        mutableStateOf(clamped)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var conflictPopupState by remember { mutableStateOf<CustomerIdentityValidationResult?>(null) }
    var isScanningKtpOcr by remember { mutableStateOf(false) }
    var ktpScanStatusText by remember { mutableStateOf<String?>(null) }
    val formScope = rememberCoroutineScope()
    val workspacePortalAccounts = LocalWorkspacePortalAccounts.current
    val combinedRegisteredIdentities = remember(registeredIdentities, workspacePortalAccounts) {
        if (workspacePortalAccounts.isEmpty()) {
            registeredIdentities
        } else {
            val portalEntries = workspacePortalAccounts
                .filter { it.portalStatusEnum() != CustomerPortalStatus.REMOVED }
                .map { acc ->
                    RegisteredIdentityEntry(
                        recordId = "portal_acc_${acc.uid}",
                        role = RegisteredIdentityRole.PELANGGAN_DAN_DEBITUR,
                        displayName = acc.name,
                        ktpNumber = acc.ktpNumber,
                        phone = acc.phone,
                        email = acc.email,
                        googleUid = acc.uid
                    )
                }
            registeredIdentities + portalEntries
        }
    }
    val identityValidation = remember(
        name,
        ktpNumber,
        phone,
        googleEmailInput,
        combinedRegisteredIdentities,
        initial
    ) {
        CustomerIdentityValidator.validateCustomerInput(
            name = name,
            ktpNumber = ktpNumber,
            phone = phone,
            email = googleEmailInput,
            registeredIdentities = combinedRegisteredIdentities,
            editingCustomer = initial
        )
    }

    fun applyMlKitKtpScanResult(scanned: com.bukukredit.bukukredit.service.MlKitScanResult) {
        val nik = scanned.detectedNik?.filter(Char::isDigit)?.take(16).orEmpty()
        var filledParts = mutableListOf<String>()
        if (nik.length == 16) {
            ktpNumber = nik
            filledParts.add("NIK 16 digit")
        }
        if (name.isBlank() && !scanned.detectedName.isNullOrBlank()) {
            name = scanned.detectedName
            filledParts.add("Nama")
        }
        if (address.isBlank() && !scanned.detectedAddress.isNullOrBlank()) {
            address = scanned.detectedAddress
            filledParts.add("Alamat")
        }
        ktpScanStatusText = if (nik.length == 16) {
            "ML Kit Offline: ${filledParts.joinToString(", ")} terisi otomatis (${scanned.elapsedMs} md) — tetap bisa diedit manual."
        } else {
            "Foto KTP tersimpan, namun NIK 16 digit belum terbaca jelas. Silakan ketik manual atau foto KTP lebih dekat."
        }
        errorMsg = null
    }

    fun rescanAttachedKtpPhoto() {
        if (ktpPhotoBase64.isBlank() || isScanningKtpOcr) return
        formScope.launch {
            isScanningKtpOcr = true
            val scanned = withContext(Dispatchers.Default) {
                runCatching {
                    val bytes = Base64.decode(ktpPhotoBase64, Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        val res = MlKitDocumentScanner.scanFromBitmap(bmp).getOrNull()
                        bmp.recycle()
                        res
                    } else null
                }.getOrNull()
            }
            isScanningKtpOcr = false
            if (scanned != null) {
                applyMlKitKtpScanResult(scanned)
            } else {
                ktpScanStatusText = "Gagal membaca teks KTP. Silakan ketik NIK 16 digit secara manual."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) "Tambah $personNoun (Wajib Verifikasi)" else "Edit $personNoun"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Unggah/foto KTP untuk mengisi Nomor KTP (NIK 16 digit) secara otomatis dengan ML Kit Offline — hasil scan tetap bisa diedit manual.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (identityValidation.hasConflict) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_identity_conflict_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Pemberitahuan",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Pemberitahuan: Data Sudah Terdaftar",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            identityValidation.allConflicts.forEach { conflict ->
                                Text(
                                    text = "• ${conflict.fullNotification}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Nama Lengkap $personNoun *") },
                    isError = identityValidation.nameConflict != null,
                    supportingText = identityValidation.nameConflict?.let { conflict ->
                        {
                            Text(
                                text = conflict.shortNotification,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )
                val ktpDigitsCount = FormatUtils.normalizeKtp(ktpNumber).length
                OutlinedTextField(
                    value = ktpNumber,
                    onValueChange = {
                        ktpNumber = it.filter(Char::isDigit).take(16)
                        errorMsg = null
                    },
                    label = { Text("Nomor KTP / NIK (16 Digit) *") },
                    isError = identityValidation.nikConflict != null,
                    supportingText = {
                        val nikConflict = identityValidation.nikConflict
                        if (nikConflict != null) {
                            Text(
                                text = nikConflict.shortNotification,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = when {
                                    isScanningKtpOcr -> "Memindai NIK 16 digit dari Foto KTP..."
                                    ktpDigitsCount == 16 -> "16/16 digit valid (otomatis dari KTP / dapat diedit manual)"
                                    else -> "$ktpDigitsCount/16 digit • Ambil Foto KTP di bawah untuk isi otomatis"
                                }
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_ktp_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("No. Telepon / WhatsApp *") },
                    isError = identityValidation.phoneConflict != null,
                    supportingText = identityValidation.phoneConflict?.let { conflict ->
                        {
                            Text(
                                text = conflict.shortNotification,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_phone_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = { Text("Alamat Lengkap *") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("customer_address_input")
                )
                RegionDropdownSelector(
                    selectedRegionCode = selectedRegionCode,
                    permittedRegions = permittedRegions,
                    allRegions = allRegions,
                    allowUnassigned = allowUnassignedRegion,
                    isSuperUser = isSuperUser,
                    label = if (isHutangMode) "Wilayah Debitur" else "Wilayah Pelanggan",
                    onSelectRegion = { selectedRegionCode = it },
                    testTag = "customer_region_dropdown"
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val resolvedStoreCode = activeStoreCode.ifBlank { LocalActivePortalStoreCode.current }
                if (resolvedStoreCode.isNotBlank()) {
                    OutlinedTextField(
                        value = resolvedStoreCode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kode Toko Aktif untuk Pelanggan") },
                        leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                        trailingIcon = { Icon(Icons.Rounded.Lock, contentDescription = "Otomatis, tidak dapat diedit") },
                        supportingText = {
                            Text("Terisi otomatis dari Portal Pengajuan Kredit → Atur (tidak dapat diedit)")
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_active_store_code_readonly")
                    )
                }
                OutlinedTextField(
                    value = googleEmailInput,
                    onValueChange = {
                        googleEmailInput = it.trim()
                        errorMsg = null
                    },
                    label = { Text("Email Google Portal Online (opsional)") },
                    placeholder = { Text("pelanggan@gmail.com") },
                    isError = identityValidation.emailConflict != null,
                    supportingText = {
                        val emailConflict = identityValidation.emailConflict
                        if (emailConflict != null) {
                            Text(
                                text = emailConflict.shortNotification,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                if (googleEmailInput.isNotBlank()) {
                                    "Aktif: data otomatis terisi di Pelanggan (Kredit) & Debitur (Hutang Piutang)"
                                } else {
                                    "Jika diisi, data otomatis terisi di Pelanggan (Kredit) & Debitur (Hutang Piutang)"
                                }
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_google_email_input")
                )
                if (onSaveWithPortalFields != null) {
                    OutlinedTextField(
                        value = creditLimitInput,
                        onValueChange = { creditLimitInput = it.filter(Char::isDigit).take(12) },
                        label = { Text("Limit Kredit & Hutang Online (Rp, opsional)") },
                        placeholder = { Text("Contoh: 5000000") },
                        supportingText = {
                            val parsed = creditLimitInput.toLongOrNull() ?: 0L
                            if (parsed > 0L) {
                                Text("Limit aktif: ${FormatUtils.formatRupiah(parsed)} • Sinkron di Kredit, Hutang Piutang & Portal")
                            } else {
                                Text("Kosongkan untuk mengikuti limit default portal toko (sinkron kedua mode)")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_credit_limit_input")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                CustomerKycFormSection(
                    facePhotoBase64 = facePhotoBase64,
                    ktpPhotoBase64 = ktpPhotoBase64,
                    signatureBase64 = signatureBase64,
                    onFaceChanged = { facePhotoBase64 = it; errorMsg = null },
                    onKtpChanged = {
                        ktpPhotoBase64 = it
                        if (it.isBlank()) ktpScanStatusText = null
                        errorMsg = null
                    },
                    onSignatureChanged = { signatureBase64 = it; errorMsg = null },
                    isScanningKtpOcr = isScanningKtpOcr,
                    ktpScanStatusText = ktpScanStatusText,
                    onKtpScanningChanged = { isScanningKtpOcr = it },
                    onKtpScanned = { scanned -> applyMlKitKtpScanResult(scanned) },
                    onRescanKtpNow = { rescanAttachedKtpPhoto() }
                )

                // Fitur #1 (Baru): Scan KTP Otomatis dengan Gemini Vision AI
                if (LocalAiFeatureAccess.current.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_KTP_VISION_OCR)) {
                    AiKtpVisionOcrBar(
                        ktpPhotoBase64 = ktpPhotoBase64,
                        onApplyExtractedData = { extractedNik, extractedName, extractedAddress ->
                            val filled = mutableListOf<String>()
                            if (extractedNik.length == 16) {
                                ktpNumber = extractedNik
                                filled.add("NIK")
                            }
                            if (extractedName.isNotBlank() && name.isBlank()) {
                                name = extractedName
                                filled.add("Nama")
                            } else if (extractedName.isNotBlank() && name != extractedName) {
                                name = extractedName
                                filled.add("Nama")
                            }
                            if (extractedAddress.isNotBlank()) {
                                address = extractedAddress
                                filled.add("Alamat")
                            }
                            if (filled.isNotEmpty()) {
                                ktpScanStatusText = "Gemini Vision AI mengisi ${filled.joinToString(", ")} otomatis — tetap bisa diedit manual."
                                errorMsg = null
                            }
                        }
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sanitizeOn = AppIntelligenceGuardian.snapshot.value.settings.strictInputSanitizationEnabled
                    val cleanName = if (sanitizeOn) InputSanitizer.sanitizeText(name, maxLength = 100) else name.trim()
                    val cleanKtp = FormatUtils.normalizeKtp(InputSanitizer.sanitizeNik(ktpNumber))
                    val cleanPhone = if (sanitizeOn) InputSanitizer.sanitizePhone(phone) else phone.trim()
                    val cleanAddress = if (sanitizeOn) InputSanitizer.sanitizeText(address, maxLength = 240, allowNewlines = true) else address.trim()
                    val cleanNotes = if (sanitizeOn) InputSanitizer.sanitizeText(notes, maxLength = 300) else notes.trim()
                    val cleanEmail = googleEmailInput.trim().lowercase().take(120)
                    val submitValidation = CustomerIdentityValidator.validateCustomerInput(
                        name = cleanName,
                        ktpNumber = cleanKtp,
                        phone = cleanPhone,
                        email = cleanEmail,
                        registeredIdentities = combinedRegisteredIdentities,
                        editingCustomer = initial
                    )
                    val lower = personNoun.lowercase()
                    when {
                        submitValidation.hasConflict -> {
                            errorMsg = submitValidation.summaryNotificationMessage()
                            conflictPopupState = submitValidation
                        }
                        cleanName.isBlank() -> errorMsg = "Nama lengkap $lower wajib diisi."
                        cleanKtp.length < 8 -> errorMsg = "Nomor KTP wajib diisi (minimal 8 digit)."
                        cleanPhone.isBlank() -> errorMsg = "No. Telepon / WhatsApp wajib diisi."
                        cleanAddress.isBlank() -> errorMsg = "Alamat lengkap wajib diisi."
                        facePhotoBase64.isBlank() -> errorMsg = "Foto Wajah $lower wajib diunggah."
                        ktpPhotoBase64.isBlank() -> errorMsg = "Foto KTP $lower wajib diunggah."
                        signatureBase64.isBlank() -> errorMsg = "Tanda Tangan $lower wajib diisi."
                        else -> {
                            val parsedLimit = creditLimitInput.filter(Char::isDigit).toLongOrNull() ?: 0L
                            if (onSaveWithPortalFields != null) {
                                onSaveWithPortalFields(
                                    cleanName,
                                    cleanKtp,
                                    cleanPhone,
                                    cleanAddress,
                                    cleanNotes,
                                    facePhotoBase64,
                                    ktpPhotoBase64,
                                    signatureBase64,
                                    selectedRegionCode,
                                    cleanEmail,
                                    parsedLimit
                                )
                            } else {
                                onSave(
                                    cleanName,
                                    cleanKtp,
                                    cleanPhone,
                                    cleanAddress,
                                    cleanNotes,
                                    facePhotoBase64,
                                    ktpPhotoBase64,
                                    signatureBase64,
                                    selectedRegionCode
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text("Simpan $personNoun")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    conflictPopupState?.let { conflictResult ->
        AlertDialog(
            onDismissRequest = { conflictPopupState = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Pemberitahuan",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text("Pemberitahuan Data Sudah Terdaftar")
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_identity_conflict_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Data $personNoun tidak dapat disimpan karena ditemukan kesamaan dengan akun atau data yang sudah terdaftar:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    conflictResult.allConflicts.forEach { conflict ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val badgePrefix = if (conflict.matchedRole.isStaffOrAdminRole) {
                                    "Sudah Terdaftar Sebagai: ${conflict.matchedRole.roleLabel}"
                                } else {
                                    "Sudah Mendaftar Sebagai: ${conflict.matchedRole.roleLabel}"
                                }
                                Text(
                                    text = badgePrefix,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = conflict.fullNotification,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { conflictPopupState = null },
                    modifier = Modifier.testTag("dismiss_customer_conflict_dialog_button")
                ) {
                    Text("Mengerti & Perbaiki Data")
                }
            }
        )
    }
}

@Composable
fun ProductFormDialog(
    initial: ProductItem?,
    isHutangMode: Boolean = false,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        cashPrice: Long,
        creditMarginPercent: Double,
        creditPrice: Long,
        stock: Long,
        photoBase64: String
    ) -> Unit
) {
    val defaultCalcFreq = remember(initial, isHutangMode, calculatorRates) {
        if (isHutangMode) {
            when {
                initial?.category.equals("Harian", ignoreCase = true) -> InstallmentFrequency.DAILY
                initial?.category.equals("Mingguan", ignoreCase = true) -> InstallmentFrequency.WEEKLY
                initial?.category.equals("Bulanan", ignoreCase = true) -> InstallmentFrequency.MONTHLY
                else -> calculatorRates.selectedFrequency
            }
        } else {
            calculatorRates.selectedFrequency
        }
    }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember {
        mutableStateOf(initial?.category ?: if (isHutangMode) defaultCalcFreq.labelId else "Elektronik")
    }
    var cashPriceText by remember { mutableStateOf(initial?.cashPrice?.takeIf { it > 0 }?.toString() ?: "") }
    var marginPercentText by remember {
        val initPct = initial?.creditMarginPercent ?: calculatorRates.rateFor(defaultCalcFreq)
        mutableStateOf(CalculatorRatePreferences.formatRateNumber(initPct))
    }
    var creditPriceText by remember {
        mutableStateOf(initial?.defaultCreditPrice?.takeIf { it > 0 }?.toString() ?: "")
    }
    var stockText by remember { mutableStateOf(initial?.stock?.toString() ?: if (isHutangMode) "10" else "1") }
    var photoBase64 by remember { mutableStateOf(initial?.photoBase64 ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun recalcCreditFromModalAndPercent(cashStr: String, pctStr: String) {
        val cash = cashStr.toLongOrNull() ?: 0L
        val pct = pctStr.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (cash > 0L) {
            val computed = (cash * (1.0 + pct / 100.0)).roundToLong()
            creditPriceText = computed.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isHutangMode && initial == null -> "Tambah Paket Pinjaman"
                    isHutangMode -> "Edit Paket Pinjaman"
                    initial == null -> "Tambah Barang"
                    else -> "Edit Barang"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = {
                        Text(if (isHutangMode) "Nama Paket Pinjaman (mis. Pinjaman 1 Juta) *" else "Nama Barang *")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                )
                if (LocalAiFeatureAccess.current.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_PRODUCT_FORMATTER)) {
                    AiProductFormatterInlineBar(
                        rawName = name,
                        cashPriceText = cashPriceText,
                        defaultMarginPercent = calculatorRates.rateFor(defaultCalcFreq),
                        isHutangMode = isHutangMode,
                        onApplySuggestion = { sug ->
                            name = sug.cleanName
                            category = sug.suggestedCategory
                            val pctStr = CalculatorRatePreferences.formatRateNumber(sug.recommendedMarginPercent)
                            marginPercentText = pctStr
                            if (sug.recommendedCreditPrice > 0L) {
                                creditPriceText = sug.recommendedCreditPrice.toString()
                            } else {
                                recalcCreditFromModalAndPercent(cashPriceText, pctStr)
                            }
                            errorMsg = null
                        }
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = {
                        Text(if (isHutangMode) "Pola Angsuran / Kategori" else "Kategori (Elektronik, Perabot, dll)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isHutangMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InstallmentFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = category.equals(freq.labelId, ignoreCase = true),
                                onClick = {
                                    category = freq.labelId
                                    val rateStr = CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(freq))
                                    marginPercentText = rateStr
                                    recalcCreditFromModalAndPercent(cashPriceText, rateStr)
                                },
                                label = { Text(freq.labelId, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = cashPriceText,
                    onValueChange = { input ->
                        val digits = input.filter(Char::isDigit)
                        cashPriceText = digits
                        recalcCreditFromModalAndPercent(digits, marginPercentText)
                        errorMsg = null
                    },
                    label = {
                        Text(if (isHutangMode) "Pokok Pinjaman (Rp) *" else "Harga Modal / Tunai (Rp) *")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_cash_price_input")
                )

                // Editable markup / interest percentage (default sourced from Calculator)
                OutlinedTextField(
                    value = marginPercentText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                        marginPercentText = clean
                        recalcCreditFromModalAndPercent(cashPriceText, clean)
                    },
                    label = {
                        Text(if (isHutangMode) "Jasa / Bunga Pinjaman (%)" else "Persentase Harga Kredit dari Modal (%)")
                    },
                    trailingIcon = { Icon(Icons.Rounded.Percent, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_margin_percent_input")
                )

                // Single source of truth: Calculator saved daily / weekly / monthly rates
                Text(
                    text = "Ambil Persentase dari Kalkulator:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InstallmentFrequency.entries.forEach { freq ->
                        val rateStr = CalculatorRatePreferences.formatRateNumber(calculatorRates.rateFor(freq))
                        val shortLabel = when (freq) {
                            InstallmentFrequency.DAILY -> "Hr $rateStr%"
                            InstallmentFrequency.WEEKLY -> "Mgg $rateStr%"
                            InstallmentFrequency.MONTHLY -> "Bln $rateStr%"
                        }
                        FilterChip(
                            selected = marginPercentText.replace(',', '.') == rateStr,
                            onClick = {
                                marginPercentText = rateStr
                                if (isHutangMode) category = freq.labelId
                                recalcCreditFromModalAndPercent(cashPriceText, rateStr)
                            },
                            label = { Text(shortLabel, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = creditPriceText,
                    onValueChange = { input ->
                        val digits = input.filter(Char::isDigit)
                        creditPriceText = digits
                        val cash = cashPriceText.toLongOrNull() ?: 0L
                        val credit = digits.toLongOrNull() ?: 0L
                        if (cash > 0L && credit >= cash) {
                            val pct = ((credit - cash).toDouble() / cash.toDouble()) * 100.0
                            marginPercentText = String.format("%.1f", pct).removeSuffix(".0")
                        }
                        errorMsg = null
                    },
                    label = {
                        Text(if (isHutangMode) "Total Pengembalian Otomatis (Rp) *" else "Harga Kredit Otomatis (Rp) *")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_credit_price_input")
                )

                val cashPreview = cashPriceText.toLongOrNull() ?: 0L
                val creditPreview = creditPriceText.toLongOrNull() ?: 0L
                if (cashPreview > 0L && creditPreview > 0L) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val marginRp = (creditPreview - cashPreview).coerceAtLeast(0L)
                        Text(
                            text = if (isHutangMode) {
                                "Jasa / Bunga: +${FormatUtils.formatRupiah(marginRp)} (${marginPercentText.ifBlank { "0" }}% dari pokok)"
                            } else {
                                "Selisih Margin Kredit: +${FormatUtils.formatRupiah(marginRp)} (${marginPercentText.ifBlank { "0" }}% dari modal)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter(Char::isDigit) },
                    label = { Text(if (isHutangMode) "Kuota Paket (Opsional)" else "Jumlah Stok") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                StandalonePhotoPickerCard(
                    title = if (isHutangMode) "Foto / Lampiran Paket (Opsional)" else "Foto Barang",
                    icon = if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Inventory2,
                    base64 = photoBase64,
                    testTagPrefix = "product_photo",
                    maxDimensionPx = 720,
                    maxBase64Chars = 240_000,
                    onPhotoChanged = { photoBase64 = it }
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val credit = creditPriceText.toLongOrNull() ?: 0L
                    val cash = cashPriceText.toLongOrNull() ?: 0L
                    val pct = marginPercentText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 0.0
                    val stock = stockText.toLongOrNull() ?: 0L
                    when {
                        name.isBlank() -> errorMsg = if (isHutangMode) "Nama paket pinjaman wajib diisi." else "Nama barang wajib diisi."
                        credit <= 0L -> errorMsg = if (isHutangMode) "Total pengembalian harus lebih dari Rp 0." else "Harga kredit harus lebih dari Rp 0."
                        else -> onSave(name.trim(), category.trim(), cash, pct, credit, stock, photoBase64)
                    }
                },
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text(if (isHutangMode) "Simpan Paket" else "Simpan Barang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun CatalogTabInlineDropdown(
    selectedTab: Int,
    isHutangMode: Boolean,
    customerCount: Int,
    productCount: Int,
    onSelectTab: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "catalogTabChevron"
    )
    val firstLabel = if (isHutangMode) "Debitur" else "Pelanggan"
    val secondLabel = if (isHutangMode) "Paket" else "Barang"
    val activeLabel = if (selectedTab == 0) firstLabel else secondLabel
    val activeIcon = if (selectedTab == 0) Icons.Rounded.People else Icons.Rounded.Inventory2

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
                .testTag("catalog_tab_dropdown_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = activeIcon,
                    contentDescription = activeLabel,
                    tint = pillContent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = activeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = pillContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Pilih data",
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
            modifier = Modifier.widthIn(min = 196.dp, max = 240.dp)
        ) {
            Text(
                text = "Pilih Jenis Data",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            val items = listOf(
                Triple(0, firstLabel, customerCount to Icons.Rounded.People),
                Triple(1, secondLabel, productCount to Icons.Rounded.Inventory2)
            )
            items.forEach { (idx, label, countAndIcon) ->
                val isSelected = selectedTab == idx
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelectTab(idx)
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .testTag(if (idx == 0) "catalog_dropdown_customers" else "catalog_dropdown_products"),
                    leadingIcon = {
                        Icon(
                            imageVector = countAndIcon.second,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = countAndIcon.first.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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

