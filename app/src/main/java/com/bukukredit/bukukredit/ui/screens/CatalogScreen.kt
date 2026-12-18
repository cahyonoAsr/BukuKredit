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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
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
import com.bukukredit.bukukredit.ui.theme.buildSubSectionTransition
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import android.graphics.BitmapFactory
import android.util.Base64
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

import com.bukukredit.bukukredit.data.model.CustomerIdentityValidationResult
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidator
import com.bukukredit.bukukredit.data.model.RegisteredIdentityEntry

val LocalRegisteredIdentities = compositionLocalOf<List<RegisteredIdentityEntry>> { emptyList() }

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
        regionCode: String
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
    onStartCreditForProduct: (ProductItem) -> Unit
) {
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pelanggan/Debitur, 1 = Barang/Paket Pinjaman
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
    var customerDetailTarget by remember { mutableStateOf<Customer?>(null) }
    var deleteCustomerTarget by remember { mutableStateOf<Customer?>(null) }

    var productDialogTarget by remember { mutableStateOf<ProductItem?>(null) }
    var showAddProduct by remember { mutableStateOf(false) }
    var productDetailTarget by remember { mutableStateOf<ProductItem?>(null) }
    var deleteProductTarget by remember { mutableStateOf<ProductItem?>(null) }

    val filteredCustomers = remember(data.customers, debouncedQuery) {
        if (debouncedQuery.isBlank()) data.customers
        else data.customers.filter {
            it.name.contains(debouncedQuery, ignoreCase = true) ||
                it.ktpNumber.contains(debouncedQuery, ignoreCase = true) ||
                it.phone.contains(debouncedQuery, ignoreCase = true) ||
                it.address.contains(debouncedQuery, ignoreCase = true)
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
    val customerScrollState = rememberScrollState()
    val productScrollState = rememberScrollState()
    val activeScrollState = if (selectedTab == 0) customerScrollState else productScrollState
    BindScrollPerformanceGate(activeScrollState)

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

            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(
                            state = activeScrollState,
                            flingBehavior = rememberSmoothVerticalFlingBehavior()
                        )
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = listTopPadding,
                            bottom = bottomClearance + 84.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(catalogAppearance.layoutDensity.itemSpacingDp.dp)
                ) {
                    if (!canAddCustomer && !canManageProducts) {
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

                    if (selectedTab == 0) {
                        if (filteredCustomers.isEmpty()) {
                            EmptyCatalogState(
                                icon = Icons.Rounded.People,
                                title = if (isHutangMode) "Belum ada data debitur" else "Belum ada data pelanggan",
                                subtitle = if (isHutangMode) {
                                    "Tambahkan data debitur lengkap dengan No. KTP, WA, alamat, dan berkas verifikasi."
                                } else {
                                    "Tambahkan data pelanggan lengkap dengan No. KTP, WA, alamat, dan berkas verifikasi."
                                }
                            )
                        } else {
                            visibleCustomers.forEach { customer ->
                                key("cust_${customer.id}") {
                                    val activeCount = activeCreditsByCustomerId[customer.id] ?: 0
                                    val ownerLabel = if (data.currentRole == WorkspaceRole.SUPER_USER) {
                                        data.ownerNamesByAccountId[customer.ownerAccountId]
                                            ?: if (customer.ownerAccountId.isBlank()) "Super User" else null
                                    } else null
                                    CustomerCard(
                                        customer = customer,
                                        isHutangMode = isHutangMode,
                                        activeCreditsCount = activeCount,
                                        ownerLabel = ownerLabel,
                                        availableRegions = data.availableRegions,
                                        onViewDetail = { customerDetailTarget = customer }
                                    )
                                }
                            }
                            if (pageSize != Int.MAX_VALUE && filteredCustomers.size > customerVisibleLimit) {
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
                    } else {
                        if (filteredProducts.isEmpty()) {
                            EmptyCatalogState(
                                icon = if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Inventory2,
                                title = if (isHutangMode) "Belum ada paket pinjaman" else "Belum ada barang di katalog",
                                subtitle = if (isHutangMode) {
                                    "Tambahkan paket pinjaman (Harian, Mingguan, Bulanan) beserta pokok & jasa untuk pencatatan cepat."
                                } else {
                                    "Tambahkan barang beserta foto, harga modal, dan persentase harga kredit."
                                }
                            )
                        } else {
                            visibleProducts.forEach { product ->
                                key("prod_${product.id}") {
                                    ProductCard(
                                        product = product,
                                        isHutangMode = isHutangMode,
                                        onViewDetail = { productDetailTarget = product }
                                    )
                                }
                            }
                            if (pageSize != Int.MAX_VALUE && filteredProducts.size > productVisibleLimit) {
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
                onSaveCustomer(id, name, ktpNumber, phone, address, notes, facePhoto, ktpPhoto, signature, regionCode)
            }
        )
    }

    customerDetailTarget?.let { target ->
        val latest = data.customers.find { it.id == target.id } ?: target
        val customerCredits = remember(data.credits, latest.id) {
            data.credits.filter { it.customerId == latest.id }
        }
        val activeCount = remember(customerCredits) {
            customerCredits.count { it.statusEnum() == CreditStatus.ACTIVE }
        }
        val paidOffCount = remember(customerCredits) {
            customerCredits.count { it.statusEnum() == CreditStatus.PAID_OFF }
        }
        val totalRemaining = remember(customerCredits) {
            customerCredits.filter { it.statusEnum() == CreditStatus.ACTIVE }.sumOf { it.remainingBalance.coerceAtLeast(0L) }
        }
        val ownerLabel = if (data.currentRole == WorkspaceRole.SUPER_USER) {
            data.ownerNamesByAccountId[latest.ownerAccountId]
                ?: if (latest.ownerAccountId.isBlank()) "Super User" else null
        } else null
        CustomerFullDetailDialog(
            customer = latest,
            isHutangMode = isHutangMode,
            activeCreditsCount = activeCount,
            paidOffCreditsCount = paidOffCount,
            totalRemainingBalance = totalRemaining,
            ownerLabel = ownerLabel,
            workspaceId = data.activeWorkspaceId,
            canUseMidtrans = data.canUseMidtrans,
            availableRegions = data.availableRegions,
            canEdit = canEditCustomer,
            canDelete = canDelete,
            canCreateCredit = canCreateCredit,
            onDismiss = { customerDetailTarget = null },
            onEdit = {
                customerDetailTarget = null
                customerDialogTarget = latest
            },
            onRequestDelete = {
                customerDetailTarget = null
                deleteCustomerTarget = latest
            },
            onStartCredit = {
                customerDetailTarget = null
                onStartCreditForCustomer(latest)
            }
        )
    }

    productDetailTarget?.let { target ->
        val latest = data.products.find { it.id == target.id } ?: target
        ProductFullDetailDialog(
            product = latest,
            isHutangMode = isHutangMode,
            canEdit = canManageProducts,
            canDelete = canDelete,
            canCreateCredit = canCreateCredit,
            onDismiss = { productDetailTarget = null },
            onEdit = {
                productDetailTarget = null
                productDialogTarget = latest
            },
            onRequestDelete = {
                productDetailTarget = null
                deleteProductTarget = latest
            },
            onStartCredit = {
                productDetailTarget = null
                onStartCreditForProduct(latest)
            }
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
                    "Menghapus ${target.name} akan otomatis menghapus data di Mode Kredit & Hutang Piutang beserta SELURUH riwayat kontrak aktif/belum lunas dan pembayaran."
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
    activeCreditsCount: Int,
    ownerLabel: String? = null,
    availableRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    onViewDetail: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val hasRegionBadge = RegionCatalog.isAssigned(customer.regionCode)
    val hasMetaRow = activeCreditsCount > 0 || hasRegionBadge || !ownerLabel.isNullOrBlank()
    val hasKtpOrPhone = customer.ktpNumber.isNotBlank() || customer.phone.isNotBlank()
    val hasAddress = customer.address.isNotBlank()
    val hasBottomSection = hasKtpOrPhone || hasAddress

    Card(
        onClick = onViewDetail,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_card_${customer.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = appearance.layoutDensity.cardPaddingDp.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Horizontal Header: Avatar + Name & Meta Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomerAvatarThumb(
                    name = customer.name,
                    facePhotoBase64 = customer.facePhotoBase64,
                    onClick = null
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (hasMetaRow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeCreditsCount > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (isHutangMode) "$activeCreditsCount hutang" else "$activeCreditsCount kredit",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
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
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f, fill = false)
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
                }
            }

            // Bottom Horizontal Contact & Address Strip
            if (hasBottomSection) {
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasKtpOrPhone) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (customer.ktpNumber.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Rounded.Badge,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = customer.ktpNumber,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (customer.phone.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = customer.phone,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (hasAddress) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = customer.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ProductCard(
    product: ProductItem,
    isHutangMode: Boolean = false,
    onViewDetail: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val productBmp = rememberDecodedImageBitmap(product.photoBase64)
    val pctLabel = remember(product.creditMarginPercent) {
        CalculatorRatePreferences.formatRateNumber(product.creditMarginPercent)
    }
    val cashLineText = remember(product.id, product.cashPrice, product.stock, isHutangMode) {
        if (isHutangMode) {
            "Pokok: ${FormatUtils.formatRupiah(product.cashPrice)} • Kuota: ${product.stock}"
        } else {
            "Modal: ${FormatUtils.formatRupiah(product.cashPrice)} • Stok: ${product.stock} unit"
        }
    }

    Card(
        onClick = onViewDetail,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.medium,
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = appearance.layoutDensity.cardPaddingDp.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Horizontal Header: Photo + Name & Category Pill + Modal/Stock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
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
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = product.category.ifBlank { if (isHutangMode) "Bulanan" else "Umum" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = cashLineText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            // Bottom Horizontal Pricing Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isHutangMode) "Pengembalian (+$pctLabel%)" else "Harga Kredit (+$pctLabel%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = FormatUtils.formatRupiah(product.defaultCreditPrice),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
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
    ) -> Unit
) {
    val personNoun = if (isHutangMode) "Debitur" else "Pelanggan"
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var ktpNumber by remember { mutableStateOf(initial?.ktpNumber ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    val initialAddress = remember(initial?.id, initial?.address) {
        StructuredAddress.parse(initial?.address.orEmpty())
    }
    var addressRt by remember(initial?.id) { mutableStateOf(initialAddress.rt) }
    var addressRw by remember(initial?.id) { mutableStateOf(initialAddress.rw) }
    var addressDesa by remember(initial?.id) { mutableStateOf(initialAddress.desa) }
    var addressKec by remember(initial?.id) { mutableStateOf(initialAddress.kec) }
    var addressKab by remember(initial?.id) { mutableStateOf(initialAddress.kab) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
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
    val identityValidation = remember(
        name,
        ktpNumber,
        phone,
        registeredIdentities,
        initial
    ) {
        CustomerIdentityValidator.validateCustomerInput(
            name = name,
            ktpNumber = ktpNumber,
            phone = phone,
            email = "",
            registeredIdentities = registeredIdentities,
            editingCustomer = initial
        )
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
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Alamat Lengkap *",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = addressRt,
                                onValueChange = {
                                    addressRt = it.filter(Char::isDigit).take(4)
                                    errorMsg = null
                                },
                                label = { Text("RT") },
                                placeholder = { Text("01") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customer_address_rt_input")
                            )
                            OutlinedTextField(
                                value = addressRw,
                                onValueChange = {
                                    addressRw = it.filter(Char::isDigit).take(4)
                                    errorMsg = null
                                },
                                label = { Text("RW") },
                                placeholder = { Text("02") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("customer_address_rw_input")
                            )
                        }
                        OutlinedTextField(
                            value = addressDesa,
                            onValueChange = { addressDesa = it; errorMsg = null },
                            label = { Text("Desa *") },
                            placeholder = { Text("Nama Desa / Kelurahan") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_address_desa_input")
                        )
                        OutlinedTextField(
                            value = addressKec,
                            onValueChange = { addressKec = it; errorMsg = null },
                            label = { Text("Kec") },
                            placeholder = { Text("Nama Kecamatan") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_address_kec_input")
                        )
                        OutlinedTextField(
                            value = addressKab,
                            onValueChange = { addressKab = it; errorMsg = null },
                            label = { Text("Kab") },
                            placeholder = { Text("Nama Kabupaten / Kota") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_address_kab_input")
                        )
                    }
                }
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
                    onSignatureChanged = { signatureBase64 = it; errorMsg = null }
                )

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
                    val formattedAddress = StructuredAddress(
                        rt = addressRt.filter(Char::isDigit).take(4),
                        rw = addressRw.filter(Char::isDigit).take(4),
                        desa = if (sanitizeOn) InputSanitizer.sanitizeText(addressDesa, maxLength = 80) else addressDesa.trim(),
                        kec = if (sanitizeOn) InputSanitizer.sanitizeText(addressKec, maxLength = 80) else addressKec.trim(),
                        kab = if (sanitizeOn) InputSanitizer.sanitizeText(addressKab, maxLength = 80) else addressKab.trim()
                    ).formatFullAddress()
                    val cleanAddress = if (sanitizeOn) InputSanitizer.sanitizeText(formattedAddress, maxLength = 240, allowNewlines = false) else formattedAddress.trim()
                    val cleanNotes = if (sanitizeOn) InputSanitizer.sanitizeText(notes, maxLength = 300) else notes.trim()
                    val submitValidation = CustomerIdentityValidator.validateCustomerInput(
                        name = cleanName,
                        ktpNumber = cleanKtp,
                        phone = cleanPhone,
                        email = "",
                        registeredIdentities = registeredIdentities,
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
                        addressDesa.trim().isBlank() -> errorMsg = "Desa pada alamat wajib diisi."
                        cleanAddress.isBlank() -> errorMsg = "Alamat lengkap (RT, RW, Desa, Kec, Kab) wajib diisi."
                        facePhotoBase64.isBlank() -> errorMsg = "Foto Wajah $lower wajib diunggah."
                        ktpPhotoBase64.isBlank() -> errorMsg = "Foto KTP $lower wajib diunggah."
                        signatureBase64.isBlank() -> errorMsg = "Tanda Tangan $lower wajib diisi."
                        else -> {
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

