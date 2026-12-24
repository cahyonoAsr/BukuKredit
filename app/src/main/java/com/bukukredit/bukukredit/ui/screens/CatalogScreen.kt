package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.BadDebtRegistryEngine
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidationResult
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidator
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.RegisteredIdentityEntry
import com.bukukredit.bukukredit.data.model.SharedBadDebtCustomer
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.crystalGlassBackdrop
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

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
    onReportCustomerBadDebt: ((Customer) -> Unit)? = null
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

    var customerDetailTarget by remember { mutableStateOf<Customer?>(null) }
    var customerDialogTarget by remember { mutableStateOf<Customer?>(null) }
    var showAddCustomer by remember { mutableStateOf(false) }
    var kycViewerTarget by remember { mutableStateOf<Customer?>(null) }
    var deleteCustomerTarget by remember { mutableStateOf<Customer?>(null) }

    var productDetailTarget by remember { mutableStateOf<ProductItem?>(null) }
    var productDialogTarget by remember { mutableStateOf<ProductItem?>(null) }
    var showAddProduct by remember { mutableStateOf(false) }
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
        val effectiveCap = if (pageSize == Int.MAX_VALUE) 200 else customerVisibleLimit
        if (filteredCustomers.size <= effectiveCap) filteredCustomers
        else filteredCustomers.take(effectiveCap)
    }
    val visibleProducts = remember(filteredProducts, productVisibleLimit, pageSize) {
        val effectiveCap = if (pageSize == Int.MAX_VALUE) 200 else productVisibleLimit
        if (filteredProducts.size <= effectiveCap) filteredProducts
        else filteredProducts.take(effectiveCap)
    }

    LaunchedEffect(debouncedQuery, selectedTab, data.appMode, pageSize) {
        if (activeScrollState.value > 0) activeScrollState.scrollTo(0)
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
                        .padding(bottom = (bottomClearance - 4.dp).coerceAtLeast(0.dp))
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
                    text = if (isHutangMode) "Debitur & Pinjaman" else "Pelanggan & Barang",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                            bottom = bottomClearance + 12.dp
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
                                        canCreateCredit = canCreateCredit,
                                        onOpenDetail = { customerDetailTarget = customer },
                                        onViewKyc = { kycViewerTarget = customer },
                                        onStartCredit = { onStartCreditForCustomer(customer) }
                                    )
                                }
                            }
                            if (filteredCustomers.size > visibleCustomers.size) {
                                OutlinedButton(
                                    onClick = { customerVisibleLimit += if (pageSize == Int.MAX_VALUE) 50 else pageSize },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("catalog_customers_load_more")
                                ) {
                                    Text("Tampilkan lebih banyak (${filteredCustomers.size - visibleCustomers.size} lagi)")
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
                                        canCreateCredit = canCreateCredit,
                                        onOpenDetail = { productDetailTarget = product },
                                        onStartCredit = { onStartCreditForProduct(product) }
                                    )
                                }
                            }
                            if (filteredProducts.size > visibleProducts.size) {
                                OutlinedButton(
                                    onClick = { productVisibleLimit += if (pageSize == Int.MAX_VALUE) 50 else pageSize },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("catalog_products_load_more")
                                ) {
                                    Text("Tampilkan lebih banyak (${filteredProducts.size - visibleProducts.size} lagi)")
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
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = com.bukukredit.bukukredit.ui.theme.TOP_CONTENT_GAP_1MM_DP
                        )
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

    customerDetailTarget?.let { target ->
        val latest = data.customers.find { it.id == target.id } ?: target
        val ownerLabel = if (data.currentRole == WorkspaceRole.SUPER_USER) {
            data.ownerNamesByAccountId[latest.ownerAccountId]
                ?: if (latest.ownerAccountId.isBlank()) "Super User" else null
        } else null
        val customerCredits = remember(data.credits, latest.id) {
            data.credits.filter { it.customerId == latest.id }
        }
        val matchedGlobalBadDebt = remember(data.sharedBadDebtCustomers, latest.id, latest.ktpNumber, latest.phone, latest.name) {
            BadDebtRegistryEngine.findMatch(
                records = data.sharedBadDebtCustomers,
                customerName = latest.name,
                ktpNumber = latest.ktpNumber,
                phone = latest.phone
            )
        }
        CustomerDetailDialog(
            customer = latest,
            isHutangMode = isHutangMode,
            ownerLabel = ownerLabel,
            availableRegions = data.availableRegions,
            customerCredits = customerCredits,
            matchedGlobalBadDebt = matchedGlobalBadDebt,
            canEdit = canEditCustomer,
            canDelete = canDelete,
            canCreateCredit = canCreateCredit,
            onStartCredit = {
                customerDetailTarget = null
                onStartCreditForCustomer(latest)
            },
            onReportBadDebt = onReportCustomerBadDebt?.let { reporter ->
                {
                    customerDetailTarget = null
                    reporter(latest)
                }
            },
            onEdit = {
                customerDetailTarget = null
                customerDialogTarget = latest
            },
            onRequestDelete = {
                customerDetailTarget = null
                deleteCustomerTarget = latest
            },
            onDismiss = { customerDetailTarget = null }
        )
    }

    productDetailTarget?.let { target ->
        val latest = data.products.find { it.id == target.id } ?: target
        val relatedCredits = remember(data.credits, latest.id, latest.name) {
            data.credits.filter {
                (latest.id.isNotBlank() && it.productId == latest.id) ||
                    it.productName.equals(latest.name, ignoreCase = true)
            }
        }
        ProductDetailDialog(
            product = latest,
            isHutangMode = isHutangMode,
            relatedCredits = relatedCredits,
            canEdit = canManageProducts,
            canDelete = canDelete,
            canCreateCredit = canCreateCredit,
            onStartCredit = {
                productDetailTarget = null
                onStartCreditForProduct(latest)
            },
            onEdit = {
                productDetailTarget = null
                productDialogTarget = latest
            },
            onRequestDelete = {
                productDetailTarget = null
                deleteProductTarget = latest
            },
            onDismiss = { productDetailTarget = null }
        )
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
                    "Menghapus ${target.name} akan otomatis menghapus data di Mode Kredit & Hutang Piutang beserta SELURUH riwayat kontrak aktif/belum lunas dan pembayarannya."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCustomerTarget = null
                        onDeleteCustomer(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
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
                Button(
                    onClick = {
                        deleteProductTarget = null
                        onDeleteProduct(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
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
    canCreateCredit: Boolean,
    onOpenDetail: () -> Unit,
    onViewKyc: () -> Unit,
    onStartCredit: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val hasContactDetails = customer.ktpNumber.isNotBlank() ||
        customer.phone.isNotBlank() ||
        customer.address.isNotBlank()

    val hasCrystalBlur = LocalCrystalBackdropState.current.blurredWallpaper != null && appearance.blurCardsEnabled
    Card(
        onClick = onOpenDetail,
        colors = CardDefaults.cardColors(
            containerColor = if (hasCrystalBlur) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.medium,
        border = if (hasCrystalBlur) null else cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (hasCrystalBlur) {
                    Modifier.crystalGlassBackdrop(
                        cornerRadiusDp = appearance.cornerStyle.baseRadiusDp.dp,
                        drawCrystalRim = true
                    )
                } else {
                    Modifier
                }
            )
            .tactilePressScale()
            .testTag("customer_card_${customer.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(appearance.layoutDensity.cardPaddingDp.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomerAvatarThumb(
                    name = customer.name,
                    facePhotoBase64 = customer.facePhotoBase64,
                    onClick = if (customer.kycCount() > 0) onViewKyc else onOpenDetail
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = customer.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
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
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Lihat detail lengkap",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Middle Row: KTP, Phone & Address on left, Buat Cicilan button on right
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomerKycBadgesRow(
                        customer = customer,
                        onOpenViewer = onViewKyc
                    )
                }
                Text(
                    text = "Ketuk detail",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: ProductItem,
    isHutangMode: Boolean = false,
    canCreateCredit: Boolean,
    onOpenDetail: () -> Unit,
    onStartCredit: () -> Unit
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

    val hasCrystalBlur = LocalCrystalBackdropState.current.blurredWallpaper != null && appearance.blurCardsEnabled
    Card(
        onClick = onOpenDetail,
        colors = CardDefaults.cardColors(
            containerColor = if (hasCrystalBlur) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.medium,
        border = if (hasCrystalBlur) null else cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (hasCrystalBlur) {
                    Modifier.crystalGlassBackdrop(
                        cornerRadiusDp = appearance.cornerStyle.baseRadiusDp.dp,
                        drawCrystalRim = true
                    )
                } else {
                    Modifier
                }
            )
            .tactilePressScale()
            .testTag("product_card_${product.id}")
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
                            fontWeight = FontWeight.SemiBold,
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
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Lihat detail lengkap",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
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
private fun CustomerDetailDialog(
    customer: Customer,
    isHutangMode: Boolean,
    ownerLabel: String?,
    availableRegions: List<RegionItem>,
    customerCredits: List<CreditContract>,
    matchedGlobalBadDebt: SharedBadDebtCustomer? = null,
    canEdit: Boolean,
    canDelete: Boolean,
    canCreateCredit: Boolean,
    onStartCredit: () -> Unit,
    onReportBadDebt: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val parsedAddress = remember(customer.address) { parseStructuredAddress(customer.address) }
    val activeCredits = remember(customerCredits) {
        customerCredits.filter { it.statusEnum() == CreditStatus.ACTIVE }
    }
    val paidOffCount = remember(customerCredits) {
        customerCredits.count { it.statusEnum() == CreditStatus.PAID_OFF }
    }
    val totalOutstanding = remember(activeCredits) {
        activeCredits.sumOf { it.remainingBalance }
    }
    val regionLabel = remember(customer.regionCode, availableRegions) {
        if (RegionCatalog.isAssigned(customer.regionCode)) {
            availableRegions.firstOrNull {
                it.effectiveCode().equals(customer.regionCode, ignoreCase = true)
            }?.name?.ifBlank { customer.regionCode } ?: customer.regionCode
        } else {
            "Belum diatur"
        }
    }

    var zoomedPhoto by remember(customer.id) { mutableStateOf<Pair<String, ImageBitmap>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CustomerAvatarThumb(
                    name = customer.name,
                    facePhotoBase64 = customer.facePhotoBase64
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHutangMode) "Detail Lengkap Debitur" else "Detail Lengkap Pelanggan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            val detailScroll = rememberScrollState()
            BindScrollPerformanceGate(detailScroll)
            key(customer.id) {
                val faceBmp = rememberDecodedImageBitmap(customer.facePhotoBase64)
                val ktpBmp = rememberDecodedImageBitmap(customer.ktpPhotoBase64)
                val sigBmp = rememberDecodedImageBitmap(customer.signatureBase64)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(
                            state = detailScroll,
                            flingBehavior = rememberSmoothVerticalFlingBehavior()
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Ringkasan Wilayah, Pemilik & Status Kontrak
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isHutangMode) "Ringkasan Hutang Piutang" else "Ringkasan Kredit",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    color = if (activeCredits.isNotEmpty()) MaterialTheme.colorScheme.primary else LedgerTokens.InflowGreen,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "${activeCredits.size} Aktif • $paidOffCount Lunas",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Sisa Tagihan Berjalan: ${FormatUtils.formatRupiah(totalOutstanding)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Foto Identitas & Tanda Tangan
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Foto & Berkas Verifikasi (Ketuk untuk perbesar)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailPhotoTile(
                                    label = "Foto Pelanggan",
                                    bitmap = faceBmp,
                                    modifier = Modifier.weight(1f),
                                    onZoom = { bmp -> zoomedPhoto = "Foto Pelanggan — ${customer.name}" to bmp }
                                )
                                DetailPhotoTile(
                                    label = "Foto KTP",
                                    bitmap = ktpBmp,
                                    modifier = Modifier.weight(1f),
                                    onZoom = { bmp -> zoomedPhoto = "Foto KTP — ${customer.name}" to bmp }
                                )
                            }
                            if (sigBmp != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Tanda Tangan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                            .clickable {
                                                zoomedPhoto = "Tanda Tangan — ${customer.name}" to sigBmp
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = sigBmp,
                                            contentDescription = "Tanda tangan ${customer.name}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Identitas & Kontak
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Identitas & Kontak",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            DetailInfoRow(
                                label = "No. KTP (NIK)",
                                value = customer.ktpNumber.ifBlank { "-" },
                                mono = customer.ktpNumber.isNotBlank(),
                                trailingAction = if (customer.ktpNumber.isNotBlank()) {
                                    {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("NIK", customer.ktpNumber))
                                                Toast.makeText(context, "NIK disalin", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin NIK", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                } else null
                            )
                            DetailInfoRow(
                                label = "No. Telepon / WA",
                                value = customer.phone.ifBlank { "-" },
                                mono = customer.phone.isNotBlank(),
                                trailingAction = if (customer.phone.isNotBlank()) {
                                    {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = {
                                                    val clean = customer.phone.filter { it.isDigit() }
                                                    val wa = if (clean.startsWith("0")) "62${clean.drop(1)}" else clean
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa")))
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Phone,
                                                    contentDescription = "Buka WhatsApp",
                                                    tint = LedgerTokens.InflowGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Telepon", customer.phone))
                                                    Toast.makeText(context, "Nomor telepon disalin", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin telepon", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                } else null
                            )
                            DetailInfoRow(label = "Wilayah", value = regionLabel)
                            if (!ownerLabel.isNullOrBlank()) {
                                DetailInfoRow(label = "Pemilik Data", value = ownerLabel)
                            }
                        }
                    }

                    // Alamat Lengkap Terstruktur (Jalan/Desa, RT, RW, KEC, KAB)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Alamat Lengkap",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (customer.address.isBlank()) {
                                Text(
                                    text = "Alamat belum diisi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                if (parsedAddress.street.isNotBlank()) {
                                    DetailInfoRow(label = "Jalan / Dusun / Desa", value = parsedAddress.street)
                                }
                                if (parsedAddress.rt.isNotBlank() || parsedAddress.rw.isNotBlank()) {
                                    DetailInfoRow(
                                        label = "RT / RW",
                                        value = "RT ${parsedAddress.rt.ifBlank { "-" }} / RW ${parsedAddress.rw.ifBlank { "-" }}"
                                    )
                                }
                                if (parsedAddress.kecamatan.isNotBlank()) {
                                    DetailInfoRow(label = "Kecamatan", value = parsedAddress.kecamatan)
                                }
                                if (parsedAddress.kabupaten.isNotBlank()) {
                                    DetailInfoRow(label = "Kabupaten / Kota", value = parsedAddress.kabupaten)
                                }
                                if (parsedAddress.street.isBlank() &&
                                    parsedAddress.rt.isBlank() &&
                                    parsedAddress.rw.isBlank() &&
                                    parsedAddress.kecamatan.isBlank() &&
                                    parsedAddress.kabupaten.isBlank()
                                ) {
                                    DetailInfoRow(label = "Alamat", value = customer.address)
                                }
                            }
                        }
                    }

                    if (customer.notes.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Catatan",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = customer.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (canCreateCredit) {
                        FilledTonalButton(
                            onClick = onStartCredit,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("customer_detail_start_credit_button")
                        ) {
                            PackButtonIcon(
                                action = ButtonActionIcon.RECEIPT,
                                isHutangMode = isHutangMode,
                                iconSize = 16.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isHutangMode) "Catat Hutang Baru" else "Buat Cicilan Baru")
                        }
                    }

                    if (matchedGlobalBadDebt != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "TERDAFTAR PELANGGAN MACET GLOBAL (${matchedGlobalBadDebt.reportedByStoreName.ifBlank { matchedGlobalBadDebt.reportedByName }})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    } else if (onReportBadDebt != null) {
                        OutlinedButton(
                            onClick = onReportBadDebt,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("customer_detail_report_macet_button")
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Laporkan Pelanggan Macet Global")
                        }
                    }

                    if (canEdit || canDelete) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canEdit) {
                                Button(
                                    onClick = onEdit,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("customer_detail_edit_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit")
                                }
                            }
                            if (canDelete) {
                                OutlinedButton(
                                    onClick = onRequestDelete,
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("customer_detail_delete_button")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Hapus")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )

    zoomedPhoto?.let { (title, bmp) ->
        AlertDialog(
            onDismissRequest = { zoomedPhoto = null },
            title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Image(
                    bitmap = bmp,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            },
            confirmButton = {
                TextButton(onClick = { zoomedPhoto = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun ProductDetailDialog(
    product: ProductItem,
    isHutangMode: Boolean,
    relatedCredits: List<CreditContract>,
    canEdit: Boolean,
    canDelete: Boolean,
    canCreateCredit: Boolean,
    onStartCredit: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeUsageCount = remember(relatedCredits) {
        relatedCredits.count { it.statusEnum() == CreditStatus.ACTIVE }
    }
    val totalUsageCount = relatedCredits.size
    val marginNominal = (product.defaultCreditPrice - product.cashPrice).coerceAtLeast(0L)
    val pctLabel = remember(product.creditMarginPercent) {
        CalculatorRatePreferences.formatRateNumber(product.creditMarginPercent)
    }
    var zoomPhoto by remember(product.id) { mutableStateOf<ImageBitmap?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isHutangMode) "Detail Lengkap Paket Pinjaman" else "Detail Lengkap Barang",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            val detailScroll = rememberScrollState()
            BindScrollPerformanceGate(detailScroll)
            key(product.id) {
                val productBmp = rememberDecodedImageBitmap(product.photoBase64)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(
                            state = detailScroll,
                            flingBehavior = rememberSmoothVerticalFlingBehavior()
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Foto Barang / Paket
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .then(
                                if (productBmp != null) Modifier.clickable { zoomPhoto = productBmp }
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (productBmp != null) {
                            Image(
                                bitmap = productBmp,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("Perbesar", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Belum ada foto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Rincian Harga & Stok
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailInfoRow(
                                label = "Kategori",
                                value = product.category.ifBlank { if (isHutangMode) "Bulanan" else "Umum" }
                            )
                            DetailInfoRow(
                                label = if (isHutangMode) "Pokok Pinjaman" else "Harga Tunai / Modal",
                                value = FormatUtils.formatRupiah(product.cashPrice),
                                mono = true
                            )
                            DetailInfoRow(
                                label = if (isHutangMode) "Jasa / Margin" else "Margin Kredit",
                                value = "+$pctLabel% (${FormatUtils.formatRupiah(marginNominal)})",
                                mono = true
                            )
                            DetailInfoRow(
                                label = if (isHutangMode) "Total Pengembalian" else "Harga Kredit",
                                value = FormatUtils.formatRupiah(product.defaultCreditPrice),
                                mono = true,
                                emphasize = true
                            )
                            DetailInfoRow(
                                label = if (isHutangMode) "Kuota Tersedia" else "Stok Tersedia",
                                value = if (isHutangMode) "${product.stock} paket" else "${product.stock} unit",
                                mono = true
                            )
                            DetailInfoRow(
                                label = "Penggunaan Kontrak",
                                value = "$activeUsageCount aktif • $totalUsageCount total"
                            )
                        }
                    }

                    if (canCreateCredit) {
                        FilledTonalButton(
                            onClick = onStartCredit,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("product_detail_start_credit_button")
                        ) {
                            Icon(
                                if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isHutangMode) "Gunakan Paket Pinjaman Ini" else "Kreditkan Barang Ini")
                        }
                    }

                    if (canEdit || canDelete) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canEdit) {
                                Button(
                                    onClick = onEdit,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("product_detail_edit_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit")
                                }
                            }
                            if (canDelete) {
                                OutlinedButton(
                                    onClick = onRequestDelete,
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("product_detail_delete_button")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Hapus")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )

    zoomPhoto?.let { bmp ->
        AlertDialog(
            onDismissRequest = { zoomPhoto = null },
            title = { Text(product.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Image(
                    bitmap = bmp,
                    contentDescription = product.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            },
            confirmButton = {
                TextButton(onClick = { zoomPhoto = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun DetailPhotoTile(
    label: String,
    bitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
    onZoom: (ImageBitmap) -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(if (bitmap != null) Modifier.clickable { onZoom(bitmap) } else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "Belum ada",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    mono: Boolean = false,
    emphasize: Boolean = false,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                fontFamily = if (mono) JetBrainsMonoFontFamily else null,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium,
                color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
        if (trailingAction != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailingAction()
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

private data class StructuredCustomerAddress(
    val street: String = "",
    val rt: String = "",
    val rw: String = "",
    val kecamatan: String = "",
    val kabupaten: String = ""
)

private fun parseStructuredAddress(raw: String): StructuredCustomerAddress {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return StructuredCustomerAddress()
    val rtRegex = Regex("""(?i)\bRT\.?\s*(\d{1,3})""")
    val rwRegex = Regex("""(?i)\bRW\.?\s*(\d{1,3})""")
    val kecRegex = Regex("""(?i)\bKec(?:amatan)?\.?\s*([^,\n]+)""")
    val kabRegex = Regex("""(?i)\b(?:Kab(?:upaten)?|Kota)\.?\s*([^,\n]+)""")

    val rt = rtRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val rw = rwRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val kec = kecRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val kab = kabRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    val streetParts = trimmed.split(",").map { it.trim() }.filter { part ->
        part.isNotBlank() &&
            !rtRegex.containsMatchIn(part) &&
            !rwRegex.containsMatchIn(part) &&
            !kecRegex.containsMatchIn(part) &&
            !kabRegex.containsMatchIn(part)
    }
    return StructuredCustomerAddress(
        street = streetParts.joinToString(", "),
        rt = rt,
        rw = rw,
        kecamatan = kec,
        kabupaten = kab
    )
}

private fun formatStructuredAddress(
    street: String,
    rt: String,
    rw: String,
    kecamatan: String,
    kabupaten: String
): String {
    val parts = mutableListOf<String>()
    if (street.isNotBlank()) parts.add(street.trim())
    val rtClean = rt.filter(Char::isDigit).take(3)
    val rwClean = rw.filter(Char::isDigit).take(3)
    when {
        rtClean.isNotBlank() && rwClean.isNotBlank() -> parts.add("RT $rtClean/RW $rwClean")
        rtClean.isNotBlank() -> parts.add("RT $rtClean")
        rwClean.isNotBlank() -> parts.add("RW $rwClean")
    }
    if (kecamatan.isNotBlank()) parts.add("Kec. ${kecamatan.trim()}")
    if (kabupaten.isNotBlank()) parts.add("Kab. ${kabupaten.trim()}")
    return parts.joinToString(", ")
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
    val parsedInitialAddress = remember(initial?.id, initial?.address) {
        parseStructuredAddress(initial?.address.orEmpty())
    }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var ktpNumber by remember { mutableStateOf(initial?.ktpNumber ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var streetAddress by remember(initial?.id) { mutableStateOf(parsedInitialAddress.street) }
    var rtInput by remember(initial?.id) { mutableStateOf(parsedInitialAddress.rt) }
    var rwInput by remember(initial?.id) { mutableStateOf(parsedInitialAddress.rw) }
    var kecamatanInput by remember(initial?.id) { mutableStateOf(parsedInitialAddress.kecamatan) }
    var kabupatenInput by remember(initial?.id) { mutableStateOf(parsedInitialAddress.kabupaten) }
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
    val identityValidation = remember(
        name,
        ktpNumber,
        phone,
        googleEmailInput,
        registeredIdentities,
        initial
    ) {
        CustomerIdentityValidator.validateCustomerInput(
            name = name,
            ktpNumber = ktpNumber,
            phone = phone,
            email = googleEmailInput,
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
                                text = if (ktpDigitsCount == 16) {
                                    "16/16 digit valid"
                                } else {
                                    "$ktpDigitsCount/16 digit NIK"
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

                Text(
                    text = "Alamat $personNoun",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = streetAddress,
                    onValueChange = { streetAddress = it; errorMsg = null },
                    label = { Text("Alamat / Jalan / Dusun / Desa *") },
                    placeholder = { Text("Contoh: Jl. Merdeka / Ds. Lajer") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("customer_address_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = rtInput,
                        onValueChange = { rtInput = it.filter(Char::isDigit).take(3); errorMsg = null },
                        label = { Text("RT *") },
                        placeholder = { Text("001") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("customer_rt_input")
                    )
                    OutlinedTextField(
                        value = rwInput,
                        onValueChange = { rwInput = it.filter(Char::isDigit).take(3); errorMsg = null },
                        label = { Text("RW *") },
                        placeholder = { Text("002") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("customer_rw_input")
                    )
                }
                OutlinedTextField(
                    value = kecamatanInput,
                    onValueChange = { kecamatanInput = it.take(60); errorMsg = null },
                    label = { Text("Kecamatan (KEC) *") },
                    placeholder = { Text("Contoh: Tukdana") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_kecamatan_input")
                )
                OutlinedTextField(
                    value = kabupatenInput,
                    onValueChange = { kabupatenInput = it.take(60); errorMsg = null },
                    label = { Text("Kabupaten / Kota (KAB) *") },
                    placeholder = { Text("Contoh: Indramayu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("customer_kabupaten_input")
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
                OutlinedTextField(
                    value = googleEmailInput,
                    onValueChange = {
                        googleEmailInput = it.trim()
                        errorMsg = null
                    },
                    label = { Text("Email (opsional)") },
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
                            Text("Opsional • sinkron di data Pelanggan (Kredit) & Debitur (Hutang Piutang)")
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
                        label = { Text("Limit Kredit & Hutang (Rp, opsional)") },
                        placeholder = { Text("Contoh: 5000000") },
                        supportingText = {
                            val parsed = creditLimitInput.toLongOrNull() ?: 0L
                            if (parsed > 0L) {
                                Text("Limit aktif: ${FormatUtils.formatRupiah(parsed)}")
                            } else {
                                Text("Opsional • batas plafon kredit/hutang pelanggan")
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
                    val cleanStreet = if (sanitizeOn) InputSanitizer.sanitizeText(streetAddress, maxLength = 140) else streetAddress.trim()
                    val cleanRt = rtInput.filter(Char::isDigit).take(3)
                    val cleanRw = rwInput.filter(Char::isDigit).take(3)
                    val cleanKec = if (sanitizeOn) InputSanitizer.sanitizeText(kecamatanInput, maxLength = 60) else kecamatanInput.trim()
                    val cleanKab = if (sanitizeOn) InputSanitizer.sanitizeText(kabupatenInput, maxLength = 60) else kabupatenInput.trim()
                    val cleanAddress = formatStructuredAddress(
                        street = cleanStreet,
                        rt = cleanRt,
                        rw = cleanRw,
                        kecamatan = cleanKec,
                        kabupaten = cleanKab
                    )
                    val cleanNotes = if (sanitizeOn) InputSanitizer.sanitizeText(notes, maxLength = 300) else notes.trim()
                    val cleanEmail = googleEmailInput.trim().lowercase().take(120)
                    val submitValidation = CustomerIdentityValidator.validateCustomerInput(
                        name = cleanName,
                        ktpNumber = cleanKtp,
                        phone = cleanPhone,
                        email = cleanEmail,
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
                        cleanStreet.isBlank() -> errorMsg = "Alamat / Jalan / Desa $lower wajib diisi."
                        cleanRt.isBlank() -> errorMsg = "Nomor RT wajib diisi."
                        cleanRw.isBlank() -> errorMsg = "Nomor RW wajib diisi."
                        cleanKec.isBlank() -> errorMsg = "Kecamatan (KEC) wajib diisi."
                        cleanKab.isBlank() -> errorMsg = "Kabupaten / Kota (KAB) wajib diisi."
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

