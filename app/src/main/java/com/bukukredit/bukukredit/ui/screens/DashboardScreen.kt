package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.data.firebase.SyncConnectionState
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.TenantIsolationEngine
import com.bukukredit.bukukredit.data.model.WorkspaceInvite
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.AnimatedRupiahText
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.HeroShimmerOverlay
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

@Composable
fun DashboardScreen(
    data: LedgerWorkspaceData,
    onOpenCredits: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickPayCredit: (CreditContract) -> Unit,
    onOpenNewCredit: () -> Unit,
    onOpenNewHutang: () -> Unit = {},
    onOpenReceipt: (CashflowEntry) -> Unit,
    onAcceptInvite: (WorkspaceInvite) -> Unit = {},
    onOpenCalculator: () -> Unit = {},
    onSelectSuperUserTenantFilter: (String?) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onToggleManualOfflineMode: (Boolean) -> Unit = {},
    onToggleHideBalances: (Boolean) -> Unit = {},
    onOpenSuperAdminMode: () -> Unit = {},
    onOpenRenewalSheet: () -> Unit = {},
    onOpenSuperUserChat: () -> Unit = {},
    onOpenDailyRemittance: () -> Unit = {},
    onOpenRegionDivisionMode: (RegionDivisionTab) -> Unit = {},
    onOpenRegionAssignment: () -> Unit = {},
    onOpenManageRegions: () -> Unit = {},
    onOpenAiBusinessHub: (AiBusinessHubTab) -> Unit = {},
    onOpenUxStudio: (AiUxStudioTab) -> Unit = {},
    onOpenHeatCalendar: () -> Unit = {},
    onOpenPasteWaTransaction: () -> Unit = {},
    pendingOnlineApplicationsCount: Int = 0,
    onOpenOnlinePortalManager: () -> Unit = {},
    onMessage: (String) -> Unit = {}
) {
    val appearance = LocalAppAppearance.current
    val playSound = LocalAppSoundPlayer.current
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val storeTitle = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
    val logoBitmap = rememberDecodedImageBitmap(data.profile?.storeLogoBase64.orEmpty())

    val userAccountsForFilter = remember(data.allStaffAccounts) {
        data.allStaffAccounts.filter { it.roleEnum() == WorkspaceRole.USER }
    }
    val collectorAccountsForSuperUser = remember(data.allStaffAccounts) {
        data.allStaffAccounts.filter { it.roleEnum() == WorkspaceRole.COLEKTOR }
    }
    val myCollectorsForUser = remember(data.visibleStaffAccounts, data.currentRole) {
        if (data.currentRole == WorkspaceRole.USER) {
            data.visibleStaffAccounts.filter { it.roleEnum() == WorkspaceRole.COLEKTOR }
        } else emptyList()
    }

    val isMaster = data.isMasterGoogleOwner
    val selfEmail = (if (isMaster) StaffAuthConstants.SUPER_USER_ID else data.ownSuperUserLicense?.email.orEmpty())
        .trim()
        .lowercase()
    val unreadChatCount = remember(data.superUserChats, selfEmail, isMaster, data.currentRole) {
        if (data.currentRole != WorkspaceRole.SUPER_USER) {
            0
        } else {
            data.superUserChats.count { msg ->
                val own = (isMaster && msg.isFromMaster()) ||
                    (selfEmail.isNotBlank() && msg.senderEmail.equals(selfEmail, ignoreCase = true))
                !own && (selfEmail.isBlank() || !msg.isReadBy(selfEmail))
            }
        }
    }

    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    val bottomClearance = LocalBottomNavOverlayClearance.current
    val liveManualOffline by com.bukukredit.bukukredit.service.OfflineAiConnectivity.manualOfflineFlow.collectAsStateWithLifecycle()

    Android17UpwardDrawerLayout(
        activeTabKey = "DASHBOARD",
        appearance = appearance,
        topHeader = {
            // Store Header, Calculator & Chat Notification Badge inside Top Boundary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap,
                            contentDescription = "Logo $storeTitle",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = storeTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            onToggleManualOfflineMode(!liveManualOffline)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (liveManualOffline) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (liveManualOffline) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dashboard_quick_offline_chip")
                    ) {
                        Icon(
                            imageVector = if (liveManualOffline) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                            contentDescription = if (liveManualOffline) "Matikan Mode Offline" else "Aktifkan Mode Offline",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (liveManualOffline) "Offline" else "Online",
                            maxLines = 1
                        )
                    }
                    if (data.permissions.canUseCalculator) {
                        FilledTonalButton(
                            onClick = {
                                playSound(SoundEvent.CALCULATOR_TAP)
                                onOpenCalculator()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dashboard_calculator_button")
                        ) {
                            PackButtonIcon(
                                action = ButtonActionIcon.CALCULATOR,
                                contentDescription = if (isHutangMode) "Kalkulator Pinjaman" else "Kalkulator Kredit",
                                isHutangMode = isHutangMode,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kalkulator", maxLines = 1)
                        }
                    }
                    if (data.currentRole == WorkspaceRole.SUPER_USER) {
                        val hasUnread = unreadChatCount > 0
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    playSound(SoundEvent.NAVIGATION)
                                    onOpenSuperUserChat()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (hasUnread) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    contentColor = if (hasUnread) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .tactilePressScale()
                                    .testTag("dashboard_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = if (hasUnread) {
                                        "Chat Super User ($unreadChatCount notifikasi belum dibaca)"
                                    } else {
                                        "Chat Super User"
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Surface(
                                color = if (hasUnread) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(999.dp),
                                shadowElevation = if (hasUnread) 2.dp else 0.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                                    .testTag("dashboard_chat_badge")
                            ) {
                                Text(
                                    text = if (unreadChatCount > 99) "99+" else unreadChatCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (hasUnread) {
                                        MaterialTheme.colorScheme.onError
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) {
        val heroPrimary = MaterialTheme.colorScheme.primary
        val heroTertiary = MaterialTheme.colorScheme.tertiary
        val heroGradientBrush = remember(isHutangMode, heroPrimary, heroTertiary) {
            Brush.linearGradient(
                if (isHutangMode) {
                    listOf(heroTertiary, heroPrimary)
                } else {
                    listOf(heroPrimary, heroTertiary)
                }
            )
        }
        val latestActiveUpdate = data.latestActiveAppUpdate
        val globalAnnouncement = data.superUserBillingConfig?.globalAnnouncement?.trim().orEmpty()
        val ownLicense = data.ownSuperUserLicense
        val syncInfo = remember(data.syncStatus, liveManualOffline) {
            if (data.syncStatus.isManualOfflineMode == liveManualOffline) {
                data.syncStatus
            } else {
                val connState = when {
                    liveManualOffline || !data.syncStatus.isNetworkOnline -> SyncConnectionState.OFFLINE_LOCAL
                    data.syncStatus.pendingWritesCount > 0 -> SyncConnectionState.SYNCING
                    else -> SyncConnectionState.ONLINE_SYNCED
                }
                data.syncStatus.copy(
                    connectionState = connState,
                    isManualOfflineMode = liveManualOffline
                )
            }
        }
        val aiAccess = LocalAiFeatureAccess.current

        LazyColumn(
            state = listState,
            flingBehavior = rememberSmoothVerticalFlingBehavior(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 24.dp,
                bottom = bottomClearance + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(appearance.layoutDensity.itemSpacingDp.dp)
        ) {
            // 1. TOPMOST ITEM: Total Piutang Kredit Berjalan / Total Hutang Piutang Berjalan
            item(key = "dash_hero_banner", contentType = "hero") {
                val heroBorder = cardBorderForAppearance(appearance)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(heroGradientBrush)
                        .then(
                            if (heroBorder != null) {
                                Modifier.border(heroBorder, MaterialTheme.shapes.large)
                            } else {
                                Modifier
                            }
                        )
                        .testTag("dashboard_hero_banner")
                ) {
                    HeroShimmerOverlay(modifier = Modifier.matchParentSize())
                    Column(modifier = Modifier.padding(appearance.layoutDensity.cardPaddingDp.dp + 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isHutangMode) "Total Hutang Piutang Berjalan" else "Total Piutang Kredit Berjalan",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                IconButton(
                                    onClick = { onToggleHideBalances(!appearance.hideBalancesOnDashboard) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("dashboard_privacy_eye_button")
                                ) {
                                    Icon(
                                        imageVector = if (appearance.hideBalancesOnDashboard) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (appearance.hideBalancesOnDashboard) "Tampilkan Saldo" else "Sembunyikan Saldo",
                                        tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = "${data.activeCreditsCount} Aktif • ${data.paidOffCreditsCount} Lunas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        AnimatedRupiahText(
                            targetAmount = data.totalOutstandingReceivables,
                            masked = appearance.hideBalancesOnDashboard,
                            formatter = FormatUtils::formatRupiah,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        )

                        if (isHutangMode) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Harian: ${data.dailyActiveCount}",
                                    "Mingguan: ${data.weeklyActiveCount}",
                                    "Bulanan: ${data.monthlyActiveCount}"
                                ).forEach { chipText ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = chipText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (appearance.showQuickActions) {
                            Spacer(modifier = Modifier.height(16.dp))
                            if (data.permissions.canCreateCredit) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            playSound(SoundEvent.NAVIGATION)
                                            if (isHutangMode) onOpenNewHutang() else onOpenNewCredit()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(appearance.buttonSize.heightDp.dp)
                                            .tactilePressScale()
                                            .testTag(if (isHutangMode) "dashboard_new_hutang_button" else "dashboard_new_credit_button")
                                    ) {
                                        PackButtonIcon(
                                            action = ButtonActionIcon.ADD_NEW,
                                            isHutangMode = isHutangMode,
                                            iconSize = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isHutangMode) "Hutang Baru" else "Kredit Baru", maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            playSound(SoundEvent.NAVIGATION)
                                            onOpenReports()
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color.White.copy(alpha = 0.18f),
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(appearance.buttonSize.heightDp.dp)
                                            .tactilePressScale()
                                            .testTag("dashboard_open_reports_button")
                                    ) {
                                        PackButtonIcon(
                                            action = ButtonActionIcon.CASHFLOW_REPORTS,
                                            isHutangMode = isHutangMode,
                                            iconSize = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Arus Kas", maxLines = 1)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            playSound(SoundEvent.NAVIGATION)
                                            onOpenCredits()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(appearance.buttonSize.heightDp.dp)
                                            .tactilePressScale()
                                            .testTag("dashboard_due_credits_button")
                                    ) {
                                        PackButtonIcon(
                                            action = ButtonActionIcon.PAY_INSTALLMENT,
                                            isHutangMode = isHutangMode,
                                            iconSize = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tagihan Aktif", maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            playSound(SoundEvent.NAVIGATION)
                                            onOpenReports()
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color.White.copy(alpha = 0.18f),
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(appearance.buttonSize.heightDp.dp)
                                            .tactilePressScale()
                                            .testTag("dashboard_open_reports_button")
                                    ) {
                                        PackButtonIcon(
                                            action = ButtonActionIcon.CASHFLOW_REPORTS,
                                            isHutangMode = isHutangMode,
                                            iconSize = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Arus Kas", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1b. Portal Pengajuan Kredit & Hutang Online (Pelanggan via Akun Google)
            if (data.currentRole == WorkspaceRole.SUPER_USER || data.currentRole == WorkspaceRole.USER) {
                item(key = "dash_online_portal_entry", contentType = "online_portal") {
                    val liveCode = data.activePortalStoreCode
                    Card(
                        onClick = {
                            playSound(SoundEvent.NAVIGATION)
                            onOpenOnlinePortalManager()
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (pendingOnlineApplicationsCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        shape = MaterialTheme.shapes.medium,
                        border = cardBorderForAppearance(appearance),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_online_portal_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = "Portal Kredit & Hutang Online",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pengajuan Kredit & Hutang Online",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (pendingOnlineApplicationsCount > 0) {
                                        "$pendingOnlineApplicationsCount pengajuan baru menunggu persetujuan & atur limit pelanggan"
                                    } else {
                                        "Bagikan kode toko, atur limit kredit/hutang & review pengajuan pelanggan"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (liveCode.isNotBlank()) {
                                    Text(
                                        text = "Kode Toko Aktif: $liveCode",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                color = if (pendingOnlineApplicationsCount > 0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (pendingOnlineApplicationsCount > 0) {
                                        "$pendingOnlineApplicationsCount Baru"
                                    } else {
                                        "Kelola"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pendingOnlineApplicationsCount > 0) {
                                        MaterialTheme.colorScheme.onError
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            } else if (data.activePortalStoreCode.isNotBlank()) {
                item(key = "dash_collector_store_code", contentType = "online_portal") {
                    val ctx = LocalContext.current
                    val liveCode = data.activePortalStoreCode
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.medium,
                        border = cardBorderForAppearance(appearance),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_collector_store_code_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = "Kode Toko Aktif untuk Pelanggan",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kode Toko Aktif untuk Pelanggan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = liveCode,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Kode Toko BukuKredit", liveCode))
                                    Toast.makeText(ctx, "Kode toko $liveCode disalin", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("dashboard_copy_store_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Salin Kode Toko",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 2. SIDE-BY-SIDE ATTRACTIVE DROPDOWN FILTERS: Semua Wilayah & Semua Data
            item(key = "dash_tenant_filters", contentType = "tenant_filters") {
                DashboardDualFilterSection(
                    data = data,
                    userAccountsForFilter = userAccountsForFilter,
                    collectorAccountsForSuperUser = collectorAccountsForSuperUser,
                    myCollectorsForUser = myCollectorsForUser,
                    onSelectFilter = { filterKey ->
                        playSound(SoundEvent.NAVIGATION)
                        onSelectSuperUserTenantFilter(filterKey)
                    }
                )
            }

            // 3. Pusat AI Bisnis (Skor Kredit, Pesan WA, Prediksi Kas, Asisten Suara, Fraud & Rute Tagih)
            if (aiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_BUSINESS_HUB)) {
                item(key = "dash_ai_business_hub", contentType = "ai_hub") {
                    AiBusinessHubBannerCard(
                        data = data,
                        onOpenHubTab = { tab ->
                            playSound(SoundEvent.NAVIGATION)
                            onOpenAiBusinessHub(tab)
                        }
                    )
                }
            }

            // 3b. Daily Remittance (Setoran Harian) Entry Card
            item(key = "dash_daily_remittance", contentType = "remittance") {
                DailyRemittanceEntryCard(
                    data = data,
                    onOpenSheet = onOpenDailyRemittance
                )
            }

            // 3c. Mode Privasi Cerdas di Depan Pelanggan (#13)
            if (aiAccess.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_PRIVACY_SHIELD)) {
                item(key = "dash_ai_privacy_shield", contentType = "ai_privacy") {
                    AiSmartPrivacyShieldBar(
                        isPrivacyShieldActive = appearance.hideBalancesOnDashboard,
                        onTogglePrivacyShield = { hide ->
                            playSound(SoundEvent.NAVIGATION)
                            onToggleHideBalances(hide)
                        }
                    )
                }
            }

            // 3d. Ringkasan Suara Harian (#8) & Pintasan Kalender Jatuh Tempo (#11), Tempel WA (#12), Studio Tampilan (#1-#4,#6,#14)
            if (aiAccess.isAnyEnabled(
                    com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_AUDIO_BRIEFING,
                    com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_HEAT_CALENDAR,
                    com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_PASTE_WA_TRANSACTION,
                    com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_UX_STUDIO_HUB
                )
            ) {
                item(key = "dash_ai_audio_productivity", contentType = "ai_audio") {
                    AiDailyAudioBriefingBar(
                        data = data,
                        onOpenUxStudio = { tab ->
                            playSound(SoundEvent.NAVIGATION)
                            onOpenUxStudio(tab)
                        },
                        onOpenHeatCalendar = {
                            playSound(SoundEvent.NAVIGATION)
                            onOpenHeatCalendar()
                        },
                        onOpenPasteWaTransaction = {
                            playSound(SoundEvent.NAVIGATION)
                            onOpenPasteWaTransaction()
                        }
                    )
                }
            }

            // 4. Live Offline / Pending Auto-Sync Banner (only when offline or syncing)
            if (syncInfo.connectionState != SyncConnectionState.ONLINE_SYNCED || syncInfo.pendingWritesCount > 0) {
                item(key = "dash_offline_sync_banner", contentType = "banner") {
                    val isOffline = syncInfo.connectionState == SyncConnectionState.OFFLINE_LOCAL
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isOffline) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                            } else {
                                LedgerTokens.DueSoonBg
                            }
                        ),
                        shape = MaterialTheme.shapes.medium,
                        border = cardBorderForAppearance(appearance),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_offline_sync_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isOffline) Icons.Rounded.CloudOff else Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = if (isOffline) MaterialTheme.colorScheme.onErrorContainer else LedgerTokens.DueSoonAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = when {
                                            syncInfo.isManualOfflineMode -> "Mode Offline Manual Aktif"
                                            isOffline -> "Mode Offline — Data Disimpan Lokal"
                                            else -> "Menyinkronkan ${syncInfo.pendingWritesCount} Data ke Cloud..."
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isOffline) MaterialTheme.colorScheme.onErrorContainer else LedgerTokens.DueSoonAmber
                                    )
                                    Text(
                                        text = if (syncInfo.pendingWritesCount > 0) {
                                            "${syncInfo.pendingWritesCount} data menunggu (${syncInfo.pendingSummary}) • Otomatis sinkron saat online"
                                        } else {
                                            "Semua transaksi tetap berjalan offline dan otomatis sinkron begitu online."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOffline) {
                                            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                                        } else {
                                            LedgerTokens.DueSoonAmber
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (syncInfo.isManualOfflineMode) {
                                FilledTonalButton(
                                    onClick = { onToggleManualOfflineMode(false) },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dashboard_go_online_button")
                                ) {
                                    Text("Online")
                                }
                            } else if (syncInfo.isNetworkOnline) {
                                FilledTonalButton(
                                    onClick = onSyncNow,
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dashboard_sync_now_button")
                                ) {
                                    Text("Sinkron")
                                }
                            }
                        }
                    }
                }
            }

            // 5. Device Permissions Quick Banner (auto-hides once granted)
            item(key = "dash_permissions_banner", contentType = "banner") {
                DevicePermissionsQuickBanner(
                    onPermissionsUpdated = onMessage
                )
            }

            // 6. App Update Available Card (non-master Super Users when newer APK exists)
            if (!data.isMasterGoogleOwner &&
                data.currentRole == WorkspaceRole.SUPER_USER &&
                latestActiveUpdate != null &&
                latestActiveUpdate.isNewerThan(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
            ) {
                item(key = "dash_app_update_card", contentType = "banner") {
                    SuperUserAppUpdateCard(
                        releases = data.appUpdateReleases,
                        showHistoryToggle = false,
                        onMessage = onMessage
                    )
                }
            }

            // 6b. APK Pengajuan Online Card (non-master Super Users: Download, Kirim APK langsung & Pasang)
            if (!data.isMasterGoogleOwner &&
                data.currentRole == WorkspaceRole.SUPER_USER &&
                data.onlinePortalApkReleases.any { it.active }
            ) {
                item(key = "dash_online_portal_apk_card", contentType = "banner") {
                    SuperUserOnlinePortalApkCard(
                        releases = data.onlinePortalApkReleases,
                        showHistoryToggle = false,
                        onMessage = onMessage
                    )
                }
            }

            // 7. Global Cloud Announcement from Super Admin
            if (!data.isMasterGoogleOwner &&
                data.currentRole == WorkspaceRole.SUPER_USER &&
                globalAnnouncement.isNotBlank()
            ) {
                item(key = "dash_global_announcement", contentType = "banner") {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                        border = cardBorderForAppearance(appearance),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_user_global_announcement_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = "Pengumuman Admin",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pengumuman Admin Utama",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = globalAnnouncement,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 8. Masa Aktif Super User Banner (non-master Google accounts)
            if (!data.isMasterGoogleOwner && ownLicense != null) {
                item(key = "dash_active_period_banner", contentType = "banner") {
                    SuperUserActivePeriodBanner(
                        license = ownLicense,
                        warningDays = (data.superUserBillingConfig?.expiryWarningDays ?: 3).coerceIn(1, 30),
                        onRenewClick = onOpenRenewalSheet
                    )
                }
            }

            item(key = "dash_bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private data class DashboardDropdownOption(
    val key: String?,
    val label: String,
    val subtitle: String? = null,
    val badge: String? = null,
    val icon: ImageVector
)

@Composable
private fun DashboardDualFilterSection(
    data: LedgerWorkspaceData,
    userAccountsForFilter: List<com.bukukredit.bukukredit.data.model.StaffAccount>,
    collectorAccountsForSuperUser: List<com.bukukredit.bukukredit.data.model.StaffAccount>,
    myCollectorsForUser: List<com.bukukredit.bukukredit.data.model.StaffAccount>,
    onSelectFilter: (String?) -> Unit
) {
    val appearance = LocalAppAppearance.current
    val activeFilter = data.superUserFilterAccountId
    val activeRegionCode = TenantIsolationEngine.parseRegionFilterCode(activeFilter)
    val unassignedCount = (data.regionCustomerCounts[RegionCatalog.UNASSIGNED_CODE] ?: 0) +
        (data.regionCreditCounts[RegionCatalog.UNASSIGNED_CODE] ?: 0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (data.currentRole) {
            WorkspaceRole.SUPER_USER -> {
                val regionOptions = remember(
                    data.availableRegions,
                    data.regionCustomerCounts,
                    data.regionCreditCounts,
                    unassignedCount
                ) {
                    buildList {
                        add(
                            DashboardDropdownOption(
                                key = null,
                                label = "Semua Wilayah",
                                subtitle = "${data.availableRegions.size} wilayah aktif",
                                icon = Icons.Rounded.Public
                            )
                        )
                        data.availableRegions.forEach { region ->
                            val code = region.effectiveCode()
                            val custCount = data.regionCustomerCounts[code] ?: 0
                            val credCount = data.regionCreditCounts[code] ?: 0
                            add(
                                DashboardDropdownOption(
                                    key = TenantIsolationEngine.regionFilterKey(code),
                                    label = region.displayName(),
                                    subtitle = "$custCount pelanggan • $credCount kredit",
                                    badge = "$custCount/$credCount",
                                    icon = Icons.Rounded.LocationOn
                                )
                            )
                        }
                        if (unassignedCount > 0) {
                            add(
                                DashboardDropdownOption(
                                    key = TenantIsolationEngine.regionFilterKey(RegionCatalog.UNASSIGNED_CODE),
                                    label = "Belum Diatur",
                                    subtitle = "Data tanpa wilayah",
                                    badge = "$unassignedCount",
                                    icon = Icons.Rounded.LocationOn
                                )
                            )
                        }
                    }
                }

                val accountOptions = remember(
                    userAccountsForFilter,
                    collectorAccountsForSuperUser,
                    data.availableRegions
                ) {
                    buildList {
                        add(
                            DashboardDropdownOption(
                                key = null,
                                label = "Semua Data",
                                subtitle = "Gabungan semua akun",
                                icon = Icons.Rounded.Groups
                            )
                        )
                        add(
                            DashboardDropdownOption(
                                key = StaffAuthConstants.SUPER_USER_ACCOUNT_ID,
                                label = "Data Super User",
                                subtitle = "Khusus akun utama",
                                icon = Icons.Rounded.AdminPanelSettings
                            )
                        )
                        userAccountsForFilter.forEach { userAcc ->
                            val accRegions = userAcc.effectiveAllowedRegionCodes()
                            val regLabel = if (accRegions.isNotEmpty()) {
                                val shorts = accRegions.take(2).joinToString(", ") {
                                    RegionCatalog.shortLabelForCode(data.availableRegions, it)
                                }
                                val extra = if (accRegions.size > 2) " +${accRegions.size - 2}" else ""
                                "User • $shorts$extra"
                            } else "Akun User"
                            add(
                                DashboardDropdownOption(
                                    key = userAcc.id,
                                    label = userAcc.displayName.ifBlank { userAcc.username },
                                    subtitle = regLabel,
                                    badge = "User",
                                    icon = Icons.Rounded.Person
                                )
                            )
                        }
                        collectorAccountsForSuperUser.forEach { colAcc ->
                            val accRegions = colAcc.effectiveAllowedRegionCodes()
                            val regLabel = if (accRegions.isNotEmpty()) {
                                val shorts = accRegions.take(2).joinToString(", ") {
                                    RegionCatalog.shortLabelForCode(data.availableRegions, it)
                                }
                                val extra = if (accRegions.size > 2) " +${accRegions.size - 2}" else ""
                                "Kolektor • $shorts$extra"
                            } else "Akun Kolektor"
                            add(
                                DashboardDropdownOption(
                                    key = TenantIsolationEngine.collectorFilterKey(colAcc.id),
                                    label = colAcc.displayName.ifBlank { colAcc.username },
                                    subtitle = regLabel,
                                    badge = "Kolektor",
                                    icon = Icons.Rounded.Badge
                                )
                            )
                        }
                    }
                }

                val isRegionFiltered = activeRegionCode != null
                val isAccountFiltered = activeFilter != null && activeRegionCode == null

                val selectedRegionOption = if (isRegionFiltered) {
                    regionOptions.firstOrNull { opt ->
                        opt.key != null && TenantIsolationEngine.parseRegionFilterCode(opt.key)
                            .equals(activeRegionCode, ignoreCase = true)
                    } ?: regionOptions.first()
                } else {
                    regionOptions.first()
                }

                val selectedAccountOption = if (isAccountFiltered) {
                    accountOptions.firstOrNull { it.key == activeFilter } ?: accountOptions.first()
                } else {
                    accountOptions.first()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PolishedFilterDropdownCard(
                        caption = "WILAYAH",
                        selectedLabel = selectedRegionOption.label,
                        isFiltered = isRegionFiltered,
                        leadingIcon = if (isRegionFiltered) Icons.Rounded.LocationOn else Icons.Rounded.Public,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        options = regionOptions,
                        selectedKey = if (isRegionFiltered) selectedRegionOption.key else null,
                        menuHeaderTitle = "Filter Wilayah",
                        testTag = "dashboard_dropdown_region",
                        onSelect = onSelectFilter,
                        modifier = Modifier.weight(1f)
                    )
                    PolishedFilterDropdownCard(
                        caption = "SEMUA DATA",
                        selectedLabel = selectedAccountOption.label,
                        isFiltered = isAccountFiltered,
                        leadingIcon = if (isAccountFiltered) selectedAccountOption.icon else Icons.Rounded.ManageAccounts,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        options = accountOptions,
                        selectedKey = if (isAccountFiltered) selectedAccountOption.key else null,
                        menuHeaderTitle = "Filter Akun & Kolektor",
                        testTag = "dashboard_dropdown_account",
                        onSelect = onSelectFilter,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (activeFilter != null) {
                    ActiveFilterSummaryPill(
                        summaryText = if (isRegionFiltered) {
                            "Menampilkan wilayah: ${selectedRegionOption.label}"
                        } else {
                            "Menampilkan data: ${selectedAccountOption.label}"
                        },
                        onReset = { onSelectFilter(null) }
                    )
                }
            }

            WorkspaceRole.USER -> {
                val showRegionDropdown = data.permittedRegionsForActor.size >= 2
                val showCollectorDropdown = myCollectorsForUser.isNotEmpty()

                if (showRegionDropdown || showCollectorDropdown) {
                    val regionOptions = remember(data.permittedRegionsForActor) {
                        buildList {
                            add(
                                DashboardDropdownOption(
                                    key = null,
                                    label = "Semua Wilayah",
                                    subtitle = "${data.permittedRegionsForActor.size} wilayah diizinkan",
                                    icon = Icons.Rounded.Public
                                )
                            )
                            data.permittedRegionsForActor.forEach { reg ->
                                add(
                                    DashboardDropdownOption(
                                        key = TenantIsolationEngine.regionFilterKey(reg.effectiveCode()),
                                        label = reg.displayName(),
                                        icon = Icons.Rounded.LocationOn
                                    )
                                )
                            }
                        }
                    }
                    val accountOptions = remember(myCollectorsForUser) {
                        buildList {
                            add(
                                DashboardDropdownOption(
                                    key = null,
                                    label = "Semua Data",
                                    subtitle = "Data saya & kolektor",
                                    icon = Icons.Rounded.Groups
                                )
                            )
                            myCollectorsForUser.forEach { colAcc ->
                                add(
                                    DashboardDropdownOption(
                                        key = TenantIsolationEngine.collectorFilterKey(colAcc.id),
                                        label = colAcc.displayName.ifBlank { colAcc.username },
                                        badge = "Kolektor",
                                        icon = Icons.Rounded.Badge
                                    )
                                )
                            }
                        }
                    }

                    val isRegionFiltered = activeRegionCode != null
                    val isAccountFiltered = activeFilter != null && activeRegionCode == null

                    val selectedRegionOption = if (isRegionFiltered) {
                        regionOptions.firstOrNull { opt ->
                            opt.key != null && TenantIsolationEngine.parseRegionFilterCode(opt.key)
                                .equals(activeRegionCode, ignoreCase = true)
                        } ?: regionOptions.first()
                    } else regionOptions.first()

                    val selectedAccountOption = if (isAccountFiltered) {
                        accountOptions.firstOrNull { it.key == activeFilter } ?: accountOptions.first()
                    } else accountOptions.first()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showRegionDropdown) {
                            PolishedFilterDropdownCard(
                                caption = "WILAYAH",
                                selectedLabel = selectedRegionOption.label,
                                isFiltered = isRegionFiltered,
                                leadingIcon = if (isRegionFiltered) Icons.Rounded.LocationOn else Icons.Rounded.Public,
                                accentColor = MaterialTheme.colorScheme.primary,
                                accentContainer = MaterialTheme.colorScheme.primaryContainer,
                                options = regionOptions,
                                selectedKey = if (isRegionFiltered) selectedRegionOption.key else null,
                                menuHeaderTitle = "Filter Wilayah Saya",
                                testTag = "dashboard_dropdown_region",
                                onSelect = onSelectFilter,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (showCollectorDropdown) {
                            PolishedFilterDropdownCard(
                                caption = "SEMUA DATA",
                                selectedLabel = selectedAccountOption.label,
                                isFiltered = isAccountFiltered,
                                leadingIcon = if (isAccountFiltered) Icons.Rounded.Badge else Icons.Rounded.Groups,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                                options = accountOptions,
                                selectedKey = if (isAccountFiltered) selectedAccountOption.key else null,
                                menuHeaderTitle = "Filter Data Kolektor",
                                testTag = "dashboard_dropdown_account",
                                onSelect = onSelectFilter,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (activeFilter != null) {
                        ActiveFilterSummaryPill(
                            summaryText = if (isRegionFiltered) {
                                "Menampilkan wilayah: ${selectedRegionOption.label}"
                            } else {
                                "Menampilkan kolektor: ${selectedAccountOption.label}"
                            },
                            onReset = { onSelectFilter(null) }
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    border = cardBorderForAppearance(appearance),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_isolation_badge")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            val assignedCodes = data.activeAllowedRegionCodes
                            Text(
                                text = when {
                                    assignedCodes.size > 1 ->
                                        "Akses ${assignedCodes.size} Wilayah • Data terisolasi khusus wilayah yang diizinkan"
                                    assignedCodes.size == 1 -> {
                                        val lbl = RegionCatalog.labelForCode(data.availableRegions, assignedCodes.first())
                                        "Wilayah Terpisah • Hanya data $lbl & ${myCollectorsForUser.size} kolektor Anda"
                                    }
                                    else ->
                                        "Ruang Data Terpisah • Hanya data Anda & ${myCollectorsForUser.size} kolektor Anda"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (data.activeAllowedRegionCodes.isNotEmpty()) {
                            StaffRegionBadgesRow(
                                regionCodes = data.activeAllowedRegionCodes,
                                regions = data.availableRegions,
                                compact = true
                            )
                        }
                    }
                }
            }

            WorkspaceRole.COLEKTOR -> {
                if (data.permittedRegionsForActor.size >= 2) {
                    val regionOptions = remember(data.permittedRegionsForActor) {
                        buildList {
                            add(
                                DashboardDropdownOption(
                                    key = null,
                                    label = "Semua Wilayah",
                                    subtitle = "${data.permittedRegionsForActor.size} wilayah tugas",
                                    icon = Icons.Rounded.Public
                                )
                            )
                            data.permittedRegionsForActor.forEach { reg ->
                                add(
                                    DashboardDropdownOption(
                                        key = TenantIsolationEngine.regionFilterKey(reg.effectiveCode()),
                                        label = reg.displayName(),
                                        icon = Icons.Rounded.LocationOn
                                    )
                                )
                            }
                        }
                    }
                    val isRegionFiltered = activeRegionCode != null
                    val selectedRegionOption = if (isRegionFiltered) {
                        regionOptions.firstOrNull { opt ->
                            opt.key != null && TenantIsolationEngine.parseRegionFilterCode(opt.key)
                                .equals(activeRegionCode, ignoreCase = true)
                        } ?: regionOptions.first()
                    } else regionOptions.first()

                    PolishedFilterDropdownCard(
                        caption = "WILAYAH TUGAS",
                        selectedLabel = selectedRegionOption.label,
                        isFiltered = isRegionFiltered,
                        leadingIcon = if (isRegionFiltered) Icons.Rounded.LocationOn else Icons.Rounded.Public,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        options = regionOptions,
                        selectedKey = if (isRegionFiltered) selectedRegionOption.key else null,
                        menuHeaderTitle = "Filter Wilayah Tugas",
                        testTag = "dashboard_dropdown_region",
                        onSelect = onSelectFilter,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    border = cardBorderForAppearance(appearance),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collector_isolation_badge")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            val assignedCodes = data.activeAllowedRegionCodes
                            Text(
                                text = when {
                                    assignedCodes.size > 1 ->
                                        "Kolektor ${assignedCodes.size} Wilayah • Hanya data wilayah yang diizinkan"
                                    assignedCodes.size == 1 -> {
                                        val lbl = RegionCatalog.labelForCode(data.availableRegions, assignedCodes.first())
                                        "Wilayah Khusus Kolektor • Hanya data $lbl"
                                    }
                                    else ->
                                        "Data Khusus Kolektor • Induk: ${data.parentUserDisplayName.ifBlank { "User" }}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (data.activeAllowedRegionCodes.isNotEmpty()) {
                            StaffRegionBadgesRow(
                                regionCodes = data.activeAllowedRegionCodes,
                                regions = data.availableRegions,
                                compact = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PolishedFilterDropdownCard(
    caption: String,
    selectedLabel: String,
    isFiltered: Boolean,
    leadingIcon: ImageVector,
    accentColor: Color,
    accentContainer: Color,
    options: List<DashboardDropdownOption>,
    selectedKey: String?,
    menuHeaderTitle: String,
    testTag: String,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "filterDropdownChevron"
    )

    val appearance = LocalAppAppearance.current
    val containerBg = if (isFiltered) {
        accentContainer.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderStroke = cardBorderForAppearance(appearance)

    Box(modifier = modifier) {
        Surface(
            color = containerBg,
            shape = RoundedCornerShape(16.dp),
            border = borderStroke,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .tactilePressScale()
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (isFiltered) accentColor else accentContainer.copy(alpha = 0.82f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = caption,
                        tint = if (isFiltered) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            accentColor
                        },
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFiltered) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        if (isFiltered) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                        }
                    }
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (expanded || isFiltered) {
                                accentColor.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Buka $caption",
                        tint = if (expanded || isFiltered) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.widthIn(min = 220.dp, max = 300.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = menuHeaderTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = "${options.size} opsi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            options.forEach { option ->
                val isSelected = option.key == selectedKey
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelect(option.key)
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) accentContainer.copy(alpha = 0.45f) else Color.Transparent
                        ),
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (isSelected) accentColor.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!option.subtitle.isNullOrBlank()) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!option.badge.isNullOrBlank()) {
                                Surface(
                                    color = if (isSelected) {
                                        accentColor.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = option.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Terpilih",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ActiveFilterSummaryPill(
    summaryText: String,
    onReset: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = cardBorderForAppearance(appearance),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onReset)
                    .testTag("dashboard_reset_filter_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Reset Filter",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
