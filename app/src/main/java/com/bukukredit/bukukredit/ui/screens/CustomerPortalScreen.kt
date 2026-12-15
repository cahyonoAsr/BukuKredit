package com.bukukredit.bukukredit.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warning
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.OnlineApplicationStatus
import com.bukukredit.bukukredit.data.model.OnlineCreditApplication
import com.bukukredit.bukukredit.data.model.OnlineStoreDirectoryEntry
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.CustomerPortalUiState
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost

enum class CustomerPortalTab(val label: String, val icon: ImageVector) {
    HOME("Limit", Icons.Rounded.AccountBalanceWallet),
    APPLY("Ajukan", Icons.Rounded.CreditScore),
    BILLS("Tagihan", Icons.AutoMirrored.Rounded.ReceiptLong),
    PROFILE("Profil", Icons.Rounded.Person)
}

data class PortalCustomerPreviewOption(
    val key: String,
    val displayName: String,
    val email: String,
    val subtitle: String = "",
    val isSelfAccount: Boolean = false,
    val isOnlineRegistered: Boolean = false,
    val customer: Customer? = null
) {
    fun dropdownLabel(): String =
        if (email.isNotBlank()) "${displayName.ifBlank { email }} ($email)"
        else displayName.ifBlank { "Pelanggan" }
}

@Composable
fun CustomerPortalScreen(
    state: CustomerPortalUiState,
    fallbackCalculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    snackbarMessage: String?,
    onConsumeMessage: () -> Unit,
    onPostMessage: (String) -> Unit,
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
    onCancelApplication: (String) -> Unit,
    onDeleteApplication: (String) -> Unit = {},
    onUpdateProfile: (
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onCancelProfileChangeRequest: (String) -> Unit,
    onDeleteProfileChangeRequest: (String) -> Unit = {},
    onSwitchStore: (OnlineStoreDirectoryEntry) -> Unit,
    onSwitchToSuperUserLogin: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onBackToCustomerList: (() -> Unit)? = null,
    initialTab: CustomerPortalTab = CustomerPortalTab.HOME,
    onActiveTabChanged: (CustomerPortalTab) -> Unit = {},
    previewCustomerOptions: List<PortalCustomerPreviewOption> = emptyList(),
    selectedPreviewCustomerKey: String? = null,
    onSelectPreviewCustomer: (PortalCustomerPreviewOption) -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(initialTab) }
    var applyInitialType by remember { mutableStateOf(ContractType.KREDIT) }
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(activeTab) {
        onActiveTabChanged(activeTab)
    }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onConsumeMessage()
        }
    }

    // Tahap 2: When phone Back button is pressed inside Mode Pelanggan, return directly to Data Pelanggan
    if (onBackToCustomerList != null) {
        BackHandler {
            onBackToCustomerList()
        }
    } else if (activeTab != CustomerPortalTab.HOME) {
        BackHandler {
            activeTab = CustomerPortalTab.HOME
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        CustomerPortalTab.entries.forEach { tab ->
                            val showPendingDot = tab == CustomerPortalTab.APPLY && state.limitSummary.pendingApplicationsCount > 0
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = {
                                    Box {
                                        Icon(tab.icon, contentDescription = tab.label)
                                        if (showPendingDot) {
                                            Surface(
                                                color = LedgerTokens.DueSoonAmber,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(10.dp)
                                            ) {}
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        if (showPendingDot) "${tab.label} (${state.limitSummary.pendingApplicationsCount})"
                                        else tab.label
                                    )
                                },
                                modifier = Modifier.testTag("portal_nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight().statusBarsPadding()) {
                        CustomerPortalTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("portal_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    // Compact Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (onBackToCustomerList != null) {
                                IconButton(
                                    onClick = onBackToCustomerList,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("portal_back_to_customer_list_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Kembali ke Data Pelanggan"
                                    )
                                }
                            }
                            CustomerAvatarThumb(
                                name = state.account?.name.orEmpty(),
                                facePhotoBase64 = state.account?.facePhotoBase64.orEmpty()
                            )
                            Column {
                                Text(
                                    text = "Halo, ${state.account?.name?.ifBlank { "Pelanggan" }.orEmpty()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.connectedStore?.storeName ?: state.account?.storeName.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (state.isOperatorPreview) {
                            Surface(
                                color = if (state.isPreviewCustomerOnline) {
                                    LedgerTokens.InflowGreen.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.isPreviewCustomerOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = if (state.isPreviewCustomerOnline) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (state.isPreviewCustomerOnline) "Portal Online" else "Tidak Online",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.isPreviewCustomerOnline) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Mode Pelanggan",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    SmoothKeepAliveTabHost(
                        currentTab = activeTab,
                        allTabs = CustomerPortalTab.entries,
                        onTabSelected = { tab ->
                            if (activeTab != tab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeTab = tab
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { tab ->
                        when (tab) {
                            CustomerPortalTab.HOME -> CustomerPortalHomeTab(
                                state = state,
                                onOpenApply = { type ->
                                    applyInitialType = type
                                    activeTab = CustomerPortalTab.APPLY
                                },
                                onOpenBills = { activeTab = CustomerPortalTab.BILLS },
                                onOpenProfile = { activeTab = CustomerPortalTab.PROFILE },
                                onCancelApplication = onCancelApplication,
                                onDeleteApplication = onDeleteApplication,
                                onMessage = onPostMessage
                            )

                            CustomerPortalTab.APPLY -> CustomerPortalApplicationTab(
                                state = state,
                                initialContractType = applyInitialType,
                                fallbackCalculatorRates = fallbackCalculatorRates,
                                onSubmitApplication = onSubmitApplication,
                                onCancelApplication = onCancelApplication,
                                onDeleteApplication = onDeleteApplication,
                                onOpenBillsTab = { activeTab = CustomerPortalTab.BILLS },
                                onOpenProfileTab = { activeTab = CustomerPortalTab.PROFILE }
                            )

                            CustomerPortalTab.BILLS -> CustomerPortalBillsTab(
                                state = state,
                                onMessage = onPostMessage
                            )

                            CustomerPortalTab.PROFILE -> CustomerPortalProfileTab(
                                state = state,
                                onUpdateProfile = onUpdateProfile,
                                onCancelProfileChangeRequest = onCancelProfileChangeRequest,
                                onDeleteProfileChangeRequest = onDeleteProfileChangeRequest,
                                onSwitchStore = onSwitchStore,
                                onSwitchToSuperUserLogin = onSwitchToSuperUserLogin,
                                onSignOutGoogle = onSignOutGoogle,
                                onMessage = onPostMessage,
                                previewCustomerOptions = previewCustomerOptions,
                                selectedPreviewCustomerKey = selectedPreviewCustomerKey,
                                onSelectPreviewCustomer = onSelectPreviewCustomer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerPortalHomeTab(
    state: CustomerPortalUiState,
    onOpenApply: (ContractType) -> Unit,
    onOpenBills: () -> Unit,
    onOpenProfile: () -> Unit,
    onCancelApplication: (String) -> Unit,
    onDeleteApplication: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val summary = state.limitSummary
    val account = state.account
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Gradient Credit & Loan Limit Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_hero_limit_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Sisa Limit Kredit & Hutang",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = FormatUtils.formatRupiah(summary.availableLimitRupiah),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CreditScore,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { summary.utilizationFraction },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LimitSubMetric("Total Limit", FormatUtils.formatRupiah(summary.totalLimitRupiah))
                            LimitSubMetric("Terpakai", FormatUtils.formatRupiah(summary.usedLimitRupiah))
                            LimitSubMetric("Pending", FormatUtils.formatRupiah(summary.pendingRequestedRupiah))
                        }
                    }
                }
            }
        }

        // Live Proses Pengajuan Highlight right below Limit Card when customer has applications
        val activePendingApps = state.applications.filter { it.statusEnum() == OnlineApplicationStatus.PENDING }
        if (activePendingApps.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Proses Pengajuan Berjalan (${activePendingApps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = LedgerTokens.DueSoonAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Tahap Verifikasi",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.DueSoonAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    activePendingApps.take(3).forEach { pendingApp ->
                        CustomerApplicationProgressCard(
                            application = pendingApp,
                            storeName = state.connectedStore?.storeName ?: state.account?.storeName.orEmpty(),
                            onOpenBills = onOpenBills,
                            onCancel = { onCancelApplication(pendingApp.id) }
                        )
                    }
                }
            }
        }

        // KYC Completion Reminder if incomplete
        if (account != null && !account.hasCompleteKyc()) {
            item {
                Surface(
                    color = LedgerTokens.DueSoonAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onOpenProfile)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = LedgerTokens.DueSoonAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lengkapi Berkas KYC (${account.kycCompletedSteps()}/5)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Lengkapi foto wajah, KTP, dan tanda tangan agar pengajuan online lebih cepat disetujui.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Layanan Pengajuan Online",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val creditProductsCount = state.storeProducts.count { it.appModeEnum() != AppOperatingMode.HUTANG_PIUTANG }
                val loanPackagesCount = state.storeProducts.count { it.appModeEnum() == AppOperatingMode.HUTANG_PIUTANG }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PortalQuickActionCard(
                        icon = Icons.Rounded.ShoppingBag,
                        title = "Kredit Barang",
                        subtitle = "$creditProductsCount barang katalog",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).testTag("portal_quick_kredit"),
                        onClick = { onOpenApply(ContractType.KREDIT) }
                    )
                    PortalQuickActionCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "Hutang / Tunai",
                        subtitle = if (loanPackagesCount > 0) "$loanPackagesCount paket pinjaman" else "Pinjaman sesuai limit",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f).testTag("portal_quick_hutang"),
                        onClick = { onOpenApply(ContractType.HUTANG) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PortalQuickActionCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "Tagihan & Surat",
                        subtitle = "${summary.activeContractsCount} kontrak aktif",
                        tint = LedgerTokens.InflowGreen,
                        modifier = Modifier.weight(1f).testTag("portal_quick_bills"),
                        onClick = onOpenBills
                    )
                    PortalQuickActionCard(
                        icon = Icons.Rounded.Chat,
                        title = "Hubungi Toko",
                        subtitle = "Chat WhatsApp",
                        tint = LedgerTokens.DueSoonAmber,
                        modifier = Modifier.weight(1f).testTag("portal_quick_wa"),
                        onClick = {
                            val storePhone = state.connectedStore?.storePhone.orEmpty()
                            if (storePhone.isBlank()) {
                                onMessage("Nomor WhatsApp toko belum diisi.")
                            } else {
                                val digits = storePhone.filter(Char::isDigit).let {
                                    if (it.startsWith("0")) "62" + it.drop(1) else it
                                }
                                val url = "https://wa.me/$digits?text=" + Uri.encode("Halo ${account?.storeName.orEmpty()}, saya ${account?.name.orEmpty()} ingin konsultasi pengajuan kredit/hutang online.")
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure { onMessage("Tidak dapat membuka WhatsApp.") }
                            }
                        }
                    )
                }
            }
        }

        // Active Billing Summary Strip
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBills)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sisa Tagihan Aktif (${summary.activeContractsCount} kontrak)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatRupiah(summary.totalRemainingBillsRupiah),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        val dueText = when {
                            summary.overdueCount > 0 -> "${summary.overdueCount} tagihan melewati jatuh tempo!"
                            summary.nearestDueDateMillis > 0L -> "Jatuh tempo terdekat: ${FormatUtils.formatDate(summary.nearestDueDateMillis)}"
                            else -> "Tidak ada tagihan jatuh tempo saat ini."
                        }
                        Text(
                            text = dueText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (summary.overdueCount > 0) LedgerTokens.OutflowRed else MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Recent Online Applications & Full Process History
        item {
            Text(
                text = "Proses & Riwayat Pengajuan Online (${state.applications.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.applications.isEmpty()) {
            item {
                EmptyPortalInfoCard(
                    title = "Belum Ada Pengajuan Online",
                    subtitle = "Pilih 'Kredit Barang' atau 'Hutang / Tunai' di atas untuk mengajukan menggunakan limit Anda dan pantau prosesnya secara langsung di sini."
                )
            }
        } else {
            items(state.applications, key = { it.id }) { app ->
                CustomerApplicationProgressCard(
                    application = app,
                    storeName = state.connectedStore?.storeName ?: state.account?.storeName.orEmpty(),
                    onOpenBills = onOpenBills,
                    onCancel = { onCancelApplication(app.id) },
                    onDelete = { onDeleteApplication(app.id) }
                )
            }
        }
    }
}

@Composable
private fun LimitSubMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun PortalQuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = tint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class ProcessStepState { DONE, ACTIVE, REJECTED, PENDING }

@Composable
internal fun CustomerApplicationProgressCard(
    application: OnlineCreditApplication,
    storeName: String,
    onOpenBills: () -> Unit,
    onCancel: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var confirmDelete by remember(application.id) { mutableStateOf(false) }
    val status = application.statusEnum()
    val statusColor = when (status) {
        OnlineApplicationStatus.PENDING -> LedgerTokens.DueSoonAmber
        OnlineApplicationStatus.APPROVED -> LedgerTokens.InflowGreen
        OnlineApplicationStatus.REJECTED -> LedgerTokens.OutflowRed
        OnlineApplicationStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusIcon = when (status) {
        OnlineApplicationStatus.PENDING -> Icons.Rounded.HourglassTop
        OnlineApplicationStatus.APPROVED -> Icons.Rounded.CheckCircle
        OnlineApplicationStatus.REJECTED, OnlineApplicationStatus.CANCELLED -> Icons.Rounded.Cancel
    }

    val step1State = ProcessStepState.DONE
    val step2State = when (status) {
        OnlineApplicationStatus.PENDING -> ProcessStepState.ACTIVE
        OnlineApplicationStatus.APPROVED -> ProcessStepState.DONE
        OnlineApplicationStatus.REJECTED, OnlineApplicationStatus.CANCELLED -> ProcessStepState.REJECTED
    }
    val step3State = when (status) {
        OnlineApplicationStatus.PENDING -> ProcessStepState.PENDING
        OnlineApplicationStatus.APPROVED -> ProcessStepState.DONE
        OnlineApplicationStatus.REJECTED, OnlineApplicationStatus.CANCELLED -> ProcessStepState.REJECTED
    }
    val step3Label = when (status) {
        OnlineApplicationStatus.APPROVED -> "Disetujui"
        OnlineApplicationStatus.REJECTED -> "Ditolak"
        OnlineApplicationStatus.CANCELLED -> "Dibatalkan"
        OnlineApplicationStatus.PENDING -> "Kontrak Aktif"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (status == OnlineApplicationStatus.PENDING) 1.3.dp else 1.dp,
            color = if (status == OnlineApplicationStatus.PENDING) statusColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_application_progress_card_${application.id}")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = application.productName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val submittedDate = application.createdAt?.toDate()?.time
                        ?.takeIf { it > 0L }
                        ?.let { FormatUtils.formatDateTime(it) }
                        ?: "Baru dikirim"
                    Text(
                        text = "${if (application.isHutang()) "Hutang Tunai" else "Kredit Barang"} • $submittedDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = status.labelId,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            // 3-Step Visual Application Progress Stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProcessStepNode(number = "1", label = "Diajukan", state = step1State)
                ProcessStepConnector(
                    filled = step2State != ProcessStepState.PENDING,
                    color = if (step2State == ProcessStepState.REJECTED) LedgerTokens.OutflowRed else LedgerTokens.InflowGreen,
                    modifier = Modifier.weight(1f)
                )
                ProcessStepNode(number = "2", label = "Verifikasi", state = step2State)
                ProcessStepConnector(
                    filled = step3State != ProcessStepState.PENDING,
                    color = if (step3State == ProcessStepState.DONE) LedgerTokens.InflowGreen else statusColor,
                    modifier = Modifier.weight(1f)
                )
                ProcessStepNode(number = "3", label = step3Label, state = step3State)
            }

            // Amount & Installment Summary Strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pokok Limit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatRupiah(application.principalFinanced),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Tenor ${application.totalInstallments}x ${application.frequencyEnum().labelId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${FormatUtils.formatRupiah(application.estimatedInstallmentAmount)} / ${application.frequencyEnum().unitLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Narrative status box
            val narrative = when (status) {
                OnlineApplicationStatus.PENDING ->
                    "Sedang diverifikasi oleh ${storeName.ifBlank { "toko" }}. Limit sementara ditahan hingga pengajuan disetujui atau dibatalkan."
                OnlineApplicationStatus.APPROVED ->
                    "Pengajuan disetujui${if (application.reviewedByName.isNotBlank()) " oleh ${application.reviewedByName}" else ""}! Kontrak dan surat perjanjian sudah aktif di tab Tagihan."
                OnlineApplicationStatus.REJECTED ->
                    if (application.reviewNote.isNotBlank()) "Alasan penolakan: ${application.reviewNote}"
                    else "Pengajuan belum dapat disetujui oleh toko. Silakan hubungi toko atau ajukan ulang."
                OnlineApplicationStatus.CANCELLED ->
                    "Pengajuan dibatalkan dan limit Anda telah dikembalikan."
            }
            Surface(
                color = statusColor.copy(alpha = 0.09f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status == OnlineApplicationStatus.CANCELLED) MaterialTheme.colorScheme.onSurfaceVariant else statusColor,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            if (application.reviewNote.isNotBlank() && status == OnlineApplicationStatus.APPROVED) {
                Text(
                    text = "Catatan Toko: ${application.reviewNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (status == OnlineApplicationStatus.APPROVED) {
                    TextButton(
                        onClick = onOpenBills,
                        modifier = Modifier.testTag("portal_app_open_bills_${application.id}")
                    ) {
                        Text("Lihat Tagihan & Perjanjian", fontWeight = FontWeight.Bold)
                    }
                }
                if (status == OnlineApplicationStatus.PENDING) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("portal_app_cancel_${application.id}")
                    ) {
                        Text("Batalkan", color = LedgerTokens.DueSoonAmber)
                    }
                }
                if (onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("portal_app_delete_${application.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Hapus riwayat pengajuan",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus Riwayat Pengajuan?") },
            text = {
                Text("Hapus riwayat pengajuan \"${application.productName}\" secara permanen?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ProcessStepNode(
    number: String,
    label: String,
    state: ProcessStepState
) {
    val bgColor = when (state) {
        ProcessStepState.DONE -> LedgerTokens.InflowGreen
        ProcessStepState.ACTIVE -> LedgerTokens.DueSoonAmber
        ProcessStepState.REJECTED -> LedgerTokens.OutflowRed
        ProcessStepState.PENDING -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = when (state) {
        ProcessStepState.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color.White
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = bgColor,
            shape = CircleShape,
            modifier = Modifier.size(26.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when (state) {
                    ProcessStepState.DONE -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    ProcessStepState.ACTIVE -> Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    ProcessStepState.REJECTED -> Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = label,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    ProcessStepState.PENDING -> Text(
                        text = number,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (state == ProcessStepState.ACTIVE || state == ProcessStepState.DONE) FontWeight.SemiBold else FontWeight.Normal,
            color = when (state) {
                ProcessStepState.ACTIVE -> LedgerTokens.DueSoonAmber
                ProcessStepState.REJECTED -> LedgerTokens.OutflowRed
                ProcessStepState.DONE -> MaterialTheme.colorScheme.onSurface
                ProcessStepState.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun ProcessStepConnector(
    filled: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .padding(bottom = 16.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (filled) color else MaterialTheme.colorScheme.outlineVariant)
    )
}

