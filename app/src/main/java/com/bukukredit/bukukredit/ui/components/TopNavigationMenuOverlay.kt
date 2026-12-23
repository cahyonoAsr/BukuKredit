package com.bukukredit.bukukredit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState
import com.bukukredit.bukukredit.ui.theme.crystalGlassBackdrop
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior

private val NovaMenuEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

private data class TopNavMenuItemSpec(
    val id: String,
    val section: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean = false,
    val badgeCount: Int = 0,
    val isAlertBadge: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Nova Studio 100% Crystal Glass Floating Top Navigation Overlay (Light & Dark modes).
 * Features 3 distinct frosted floating glass cards over the razor-sharp background wallpaper:
 * 1. Top Floating Store/Role Header Pill with emerald badge & circular `<` collapse button.
 * 2. Frosted Search + `UTAMA` & `WORKSPACE` Navigation Panel with active glass pill & count badges.
 * 3. Floating Bottom Controls Card with `Mode Malam` and `Sembunyikan Navigasi Bawah` switches.
 */
@Composable
fun TopNavigationMenuOverlay(
    visible: Boolean,
    storeName: String,
    roleLabel: String,
    appMode: AppOperatingMode,
    activeTabId: String,
    activeCreditsCount: Int,
    overdueCustomersCount: Int,
    isDarkMode: Boolean,
    hideBottomNavBar: Boolean,
    canOpenRegionDivision: Boolean,
    canOpenSuperAdmin: Boolean,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenOverdueCustomers: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenDailyRemittance: () -> Unit,
    onOpenRegionDivision: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onPickGalleryBackground: () -> Unit,
    onResetDefaultAppearance: () -> Unit,
    onOpenSuperAdmin: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleHideBottomNavBar: (Boolean) -> Unit
) {
    val isHutang = appMode == AppOperatingMode.HUTANG_PIUTANG
    val backdropState = LocalCrystalBackdropState.current
    val useDarkGlass = isDarkMode || backdropState.isDark
    val statusTopPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBotPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var searchQuery by remember(visible) { mutableStateOf("") }

    val primaryText = if (useDarkGlass) Color(0xFFFBF7F2) else Color(0xFF1A1511)
    val secondaryText = if (useDarkGlass) Color(0xFFCBBFB2) else Color(0xFF5D4E40)
    val sectionLabelColor = if (useDarkGlass) Color(0xFFB5A89A) else Color(0xFF6B5B4D)
    val emeraldAccent = if (useDarkGlass) Color(0xFF5A9A66) else Color(0xFF3E784B)
    val glassTint = if (useDarkGlass) Color(0xFF281F17) else Color(0xFFFDF3E6)
    val glassAlpha = if (useDarkGlass) 0.54f else 0.56f

    val mainItems = remember(
        activeTabId,
        isHutang,
        activeCreditsCount,
        onSelectTab,
        onDismiss
    ) {
        listOf(
            TopNavMenuItemSpec(
                id = "DASHBOARD",
                section = "UTAMA",
                label = "Beranda",
                icon = Icons.Rounded.GridView,
                selected = activeTabId == "DASHBOARD",
                onClick = {
                    onSelectTab("DASHBOARD")
                    onDismiss()
                }
            ),
            TopNavMenuItemSpec(
                id = "CREDITS",
                section = "UTAMA",
                label = if (isHutang) "Hutang Piutang" else "Kredit",
                icon = if (isHutang) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.CalendarToday,
                selected = activeTabId == "CREDITS",
                badgeCount = activeCreditsCount,
                onClick = {
                    onSelectTab("CREDITS")
                    onDismiss()
                }
            ),
            TopNavMenuItemSpec(
                id = "CATALOG",
                section = "UTAMA",
                label = if (isHutang) "Debitur & Paket" else "Data & Pelanggan",
                icon = Icons.Rounded.Layers,
                selected = activeTabId == "CATALOG",
                onClick = {
                    onSelectTab("CATALOG")
                    onDismiss()
                }
            ),
            TopNavMenuItemSpec(
                id = "REPORTS",
                section = "UTAMA",
                label = "Laporan",
                icon = Icons.Rounded.BarChart,
                selected = activeTabId == "REPORTS",
                onClick = {
                    onSelectTab("REPORTS")
                    onDismiss()
                }
            )
        )
    }

    val workspaceItems = remember(
        activeTabId,
        overdueCustomersCount,
        canOpenRegionDivision,
        canOpenSuperAdmin,
        onSelectTab,
        onOpenOverdueCustomers,
        onOpenCalculator,
        onOpenDailyRemittance,
        onOpenRegionDivision,
        onOpenSoundSettings,
        onPickGalleryBackground,
        onResetDefaultAppearance,
        onOpenSuperAdmin,
        onDismiss
    ) {
        buildList {
            add(
                TopNavMenuItemSpec(
                    id = "OVERDUE",
                    section = "WORKSPACE",
                    label = "Pelanggan Macet",
                    icon = Icons.Rounded.WarningAmber,
                    badgeCount = overdueCustomersCount,
                    isAlertBadge = overdueCustomersCount > 0,
                    onClick = {
                        onOpenOverdueCustomers()
                        onDismiss()
                    }
                )
            )
            add(
                TopNavMenuItemSpec(
                    id = "CALCULATOR",
                    section = "WORKSPACE",
                    label = "Kalkulator Cicilan",
                    icon = Icons.Rounded.Calculate,
                    onClick = {
                        onOpenCalculator()
                        onDismiss()
                    }
                )
            )
            add(
                TopNavMenuItemSpec(
                    id = "REMITTANCE",
                    section = "WORKSPACE",
                    label = "Setoran Harian",
                    icon = Icons.Rounded.Payments,
                    onClick = {
                        onOpenDailyRemittance()
                        onDismiss()
                    }
                )
            )
            if (canOpenRegionDivision) {
                add(
                    TopNavMenuItemSpec(
                        id = "REGIONS",
                        section = "WORKSPACE",
                        label = "Pembagian Wilayah",
                        icon = Icons.Rounded.Map,
                        onClick = {
                            onOpenRegionDivision()
                            onDismiss()
                        }
                    )
                )
            }
            add(
                TopNavMenuItemSpec(
                    id = "SOUND",
                    section = "WORKSPACE",
                    label = "Pengaturan Suara (50 Efek)",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    onClick = {
                        onOpenSoundSettings()
                        onDismiss()
                    }
                )
            )
            add(
                TopNavMenuItemSpec(
                    id = "WALLPAPER",
                    section = "WORKSPACE",
                    label = "Ganti Latar Belakang",
                    icon = Icons.Rounded.Image,
                    onClick = {
                        onPickGalleryBackground()
                        onDismiss()
                    }
                )
            )
            add(
                TopNavMenuItemSpec(
                    id = "RESET_APPEARANCE",
                    section = "WORKSPACE",
                    label = "Kembali ke Default Tampilan",
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        onResetDefaultAppearance()
                        onDismiss()
                    }
                )
            )
            add(
                TopNavMenuItemSpec(
                    id = "SETTINGS",
                    section = "WORKSPACE",
                    label = "Akun & Pengaturan",
                    icon = Icons.Rounded.Tune,
                    selected = activeTabId == "SETTINGS",
                    onClick = {
                        onSelectTab("SETTINGS")
                        onDismiss()
                    }
                )
            )
            if (canOpenSuperAdmin) {
                add(
                    TopNavMenuItemSpec(
                        id = "SUPER_ADMIN",
                        section = "WORKSPACE",
                        label = "Mode Super Admin",
                        icon = Icons.Rounded.AdminPanelSettings,
                        onClick = {
                            onOpenSuperAdmin()
                            onDismiss()
                        }
                    )
                )
            }
        }
    }

    val normalizedQuery = searchQuery.trim()
    val filteredMain = remember(mainItems, normalizedQuery) {
        if (normalizedQuery.isEmpty()) mainItems
        else mainItems.filter { it.label.contains(normalizedQuery, ignoreCase = true) }
    }
    val filteredWorkspace = remember(workspaceItems, normalizedQuery) {
        if (normalizedQuery.isEmpty()) workspaceItems
        else workspaceItems.filter { it.label.contains(normalizedQuery, ignoreCase = true) }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, easing = NovaMenuEasing)),
        exit = fadeOut(tween(150, easing = NovaMenuEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (useDarkGlass) 0.30f else 0.16f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("top_nav_overlay_scrim")
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(tween(240, easing = NovaMenuEasing)) { -it / 6 } +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = NovaMenuEasing)),
                exit = slideOutVertically(tween(170, easing = NovaMenuEasing)) { -it / 8 } +
                    scaleOut(targetScale = 0.97f, animationSpec = tween(160, easing = NovaMenuEasing)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            top = statusTopPad + 12.dp,
                            bottom = navBotPad + 12.dp
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .verticalScroll(
                            state = rememberScrollState(),
                            flingBehavior = rememberSmoothVerticalFlingBehavior()
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Floating Nova Studio Header Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlassBackdrop(
                                cornerRadiusDp = 28.dp,
                                tintColor = glassTint,
                                tintAlpha = glassAlpha,
                                drawCrystalRim = true
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("top_nav_header_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF6BA66E), Color(0xFF3E6F44))
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(15.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = storeName.ifBlank { "BukuKredit" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "$roleLabel • ${appMode.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (useDarkGlass) Color.White.copy(alpha = 0.14f)
                                        else Color.White.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = if (useDarkGlass) 0.30f else 0.88f),
                                        shape = CircleShape
                                    )
                                    .clickable(onClick = onDismiss)
                                    .testTag("top_nav_close_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Tutup navigasi atas",
                                    tint = primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // 2. Main Frosted Glass Navigation Card (Search + UTAMA + WORKSPACE)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlassBackdrop(
                                cornerRadiusDp = 28.dp,
                                tintColor = glassTint,
                                tintAlpha = glassAlpha,
                                drawCrystalRim = true
                            )
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("top_nav_menu_card"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Frosted Search Box (`Cari menu...` + `BK` pill)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (useDarkGlass) Color.White.copy(alpha = 0.10f)
                                    else Color.White.copy(alpha = 0.56f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = if (useDarkGlass) 0.18f else 0.82f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = secondaryText,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Cari menu...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = secondaryText.copy(alpha = 0.82f),
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = primaryText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(emeraldAccent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("top_nav_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus pencarian",
                                    tint = secondaryText,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { searchQuery = "" }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (useDarkGlass) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.72f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 0.9.dp,
                                    color = if (useDarkGlass) Color.White.copy(alpha = 0.24f) else Color(0xFFCBBBA9)
                                )
                            ) {
                                Text(
                                    text = "BK",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (filteredMain.isNotEmpty()) {
                            Text(
                                text = "UTAMA",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                                color = sectionLabelColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            filteredMain.forEach { item ->
                                NovaStudioNavRow(
                                    item = item,
                                    useDarkGlass = useDarkGlass,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    emeraldAccent = emeraldAccent
                                )
                            }
                        }

                        if (filteredWorkspace.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "WORKSPACE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                                color = sectionLabelColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            filteredWorkspace.forEach { item ->
                                NovaStudioNavRow(
                                    item = item,
                                    useDarkGlass = useDarkGlass,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    emeraldAccent = emeraldAccent
                                )
                            }
                        }

                        if (filteredMain.isEmpty() && filteredWorkspace.isEmpty()) {
                            Text(
                                text = "Menu \"$normalizedQuery\" tidak ditemukan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
                            )
                        }
                    }

                    // 3. Floating Bottom Controls Card (`Mode Malam` + `Sembunyikan Navigasi Bawah`)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .crystalGlassBackdrop(
                                cornerRadiusDp = 26.dp,
                                tintColor = glassTint,
                                tintAlpha = glassAlpha,
                                drawCrystalRim = true
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("top_nav_bottom_controls_card")
                    ) {
                        NovaStudioToggleRow(
                            icon = if (useDarkGlass) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            label = "Mode Malam",
                            checked = isDarkMode,
                            useDarkGlass = useDarkGlass,
                            primaryText = primaryText,
                            accentColor = emeraldAccent,
                            testTag = "top_nav_dark_mode_switch",
                            onCheckedChange = onToggleDarkMode
                        )
                        HorizontalDivider(
                            color = if (useDarkGlass) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                            thickness = 0.8.dp
                        )
                        NovaStudioToggleRow(
                            icon = if (hideBottomNavBar) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            label = "Sembunyikan Navigasi Bawah",
                            checked = hideBottomNavBar,
                            useDarkGlass = useDarkGlass,
                            primaryText = primaryText,
                            accentColor = emeraldAccent,
                            testTag = "top_nav_hide_dock_switch",
                            onCheckedChange = onToggleHideBottomNavBar
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaStudioNavRow(
    item: TopNavMenuItemSpec,
    useDarkGlass: Boolean,
    primaryText: Color,
    secondaryText: Color,
    emeraldAccent: Color
) {
    val activeBg = when {
        !item.selected -> Color.Transparent
        useDarkGlass -> Color.White.copy(alpha = 0.15f)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val activeBorder = when {
        !item.selected -> Color.Transparent
        useDarkGlass -> Color.White.copy(alpha = 0.24f)
        else -> Color.White.copy(alpha = 0.94f)
    }
    val iconTint = if (item.selected) emeraldAccent else primaryText.copy(alpha = 0.86f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(activeBg)
            .then(
                if (item.selected) {
                    Modifier.border(1.dp, activeBorder, RoundedCornerShape(16.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = item.onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("top_nav_item_${item.id.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(13.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
            color = primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (item.badgeCount > 0) {
            val badgeBg = when {
                item.isAlertBadge -> Color(0xFFD93025)
                useDarkGlass -> Color.White.copy(alpha = 0.16f)
                else -> Color(0xFFD6C8B8).copy(alpha = 0.78f)
            }
            val badgeFg = when {
                item.isAlertBadge -> Color.White
                useDarkGlass -> Color(0xFFF6EFE7)
                else -> Color(0xFF2B231B)
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeBg
            ) {
                Text(
                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else if (item.selected) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(emeraldAccent)
            )
        }
    }
}

@Composable
private fun NovaStudioToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    useDarkGlass: Boolean,
    primaryText: Color,
    accentColor: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(durationMillis = 180, easing = NovaMenuEasing),
        label = "nova_toggle_offset"
    )
    val trackAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = NovaMenuEasing),
        label = "nova_toggle_track"
    )
    val uncheckedTrack = if (useDarkGlass) Color.White.copy(alpha = 0.18f) else Color(0xFF9C8976).copy(alpha = 0.36f)
    val trackColor = if (trackAlpha > 0.5f) accentColor else uncheckedTrack

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primaryText.copy(alpha = 0.88f),
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .border(
                    width = 0.9.dp,
                    color = Color.White.copy(alpha = if (useDarkGlass) 0.25f else 0.72f),
                    shape = RoundedCornerShape(999.dp)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(2.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}
