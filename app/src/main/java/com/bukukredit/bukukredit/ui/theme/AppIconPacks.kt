package com.bukukredit.bukukredit.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.sharp.Chat
import androidx.compose.material.icons.automirrored.sharp.ReceiptLong
import androidx.compose.material.icons.automirrored.sharp.Send
import androidx.compose.material.icons.automirrored.sharp.TrendingUp
import androidx.compose.material.icons.automirrored.sharp.Undo
import androidx.compose.material.icons.automirrored.sharp.VolumeUp
import androidx.compose.material.icons.automirrored.twotone.Chat
import androidx.compose.material.icons.automirrored.twotone.ReceiptLong
import androidx.compose.material.icons.automirrored.twotone.Send
import androidx.compose.material.icons.automirrored.twotone.TrendingUp
import androidx.compose.material.icons.automirrored.twotone.Undo
import androidx.compose.material.icons.automirrored.twotone.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Cottage
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LocalMall
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Cottage
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.LocalPrintshop
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material.icons.sharp.Add
import androidx.compose.material.icons.sharp.AddBox
import androidx.compose.material.icons.sharp.Animation
import androidx.compose.material.icons.sharp.Assessment
import androidx.compose.material.icons.sharp.AutoAwesome
import androidx.compose.material.icons.sharp.Backup
import androidx.compose.material.icons.sharp.BlurOn
import androidx.compose.material.icons.sharp.Calculate
import androidx.compose.material.icons.sharp.Download
import androidx.compose.material.icons.sharp.History
import androidx.compose.material.icons.sharp.Home
import androidx.compose.material.icons.sharp.Inventory2
import androidx.compose.material.icons.sharp.Palette
import androidx.compose.material.icons.sharp.Payments
import androidx.compose.material.icons.sharp.People
import androidx.compose.material.icons.sharp.Print
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material.icons.sharp.Share
import androidx.compose.material.icons.sharp.Style
import androidx.compose.material.icons.sharp.Sync
import androidx.compose.material.icons.sharp.Tune
import androidx.compose.material.icons.twotone.AddCircle
import androidx.compose.material.icons.twotone.Animation
import androidx.compose.material.icons.twotone.Assessment
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.Backup
import androidx.compose.material.icons.twotone.BlurOn
import androidx.compose.material.icons.twotone.Calculate
import androidx.compose.material.icons.twotone.Download
import androidx.compose.material.icons.twotone.History
import androidx.compose.material.icons.twotone.Home
import androidx.compose.material.icons.twotone.Inventory2
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Payments
import androidx.compose.material.icons.twotone.People
import androidx.compose.material.icons.twotone.Print
import androidx.compose.material.icons.twotone.Search
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.Share
import androidx.compose.material.icons.twotone.Style
import androidx.compose.material.icons.twotone.Sync
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppIconPack
import com.bukukredit.bukukredit.data.preferences.ButtonIconBadgeStyle
import com.bukukredit.bukukredit.data.preferences.ButtonIconPack

enum class AppNavTabKey {
    DASHBOARD,
    CREDITS,
    CATALOG,
    REPORTS,
    SETTINGS
}

enum class ButtonActionIcon {
    ADD_NEW,
    PAY_INSTALLMENT,
    CASHFLOW_REPORTS,
    CALCULATOR,
    SETTINGS,
    PRINT_RECEIPT,
    SHARE,
    EXPORT_CSV,
    SYNC,
    BACKUP,
    SEARCH,
    EDIT_STYLE,
    CANCEL_UNDO,
    CHAT,
    CUSTOMERS,
    PRODUCTS,
    HISTORY,
    SOUND,
    BLUR,
    COLOR,
    ANIMATION,
    ICON_PACK,
    RECEIPT
}

object AppIconPackResolver {

    fun navIcon(
        pack: AppIconPack,
        tab: AppNavTabKey,
        selected: Boolean,
        isHutangMode: Boolean = false
    ): ImageVector = when (pack) {
        AppIconPack.MODERN_ROUNDED -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
            AppNavTabKey.CREDITS -> if (selected) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.Assessment else Icons.Outlined.Assessment
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
        }

        AppIconPack.MINIMAL_OUTLINE -> when (tab) {
            AppNavTabKey.DASHBOARD -> Icons.Outlined.Home
            AppNavTabKey.CREDITS -> Icons.AutoMirrored.Outlined.ReceiptLong
            AppNavTabKey.CATALOG -> Icons.Outlined.Inventory2
            AppNavTabKey.REPORTS -> Icons.Outlined.Assessment
            AppNavTabKey.SETTINGS -> Icons.Outlined.Settings
        }

        AppIconPack.BOLD_FILLED -> when (tab) {
            AppNavTabKey.DASHBOARD -> Icons.Filled.Home
            AppNavTabKey.CREDITS -> Icons.AutoMirrored.Filled.ReceiptLong
            AppNavTabKey.CATALOG -> Icons.Filled.Inventory2
            AppNavTabKey.REPORTS -> Icons.Filled.Assessment
            AppNavTabKey.SETTINGS -> Icons.Filled.Settings
        }

        AppIconPack.SHARP_GEOMETRIC -> when (tab) {
            AppNavTabKey.DASHBOARD -> Icons.Sharp.Home
            AppNavTabKey.CREDITS -> Icons.AutoMirrored.Sharp.ReceiptLong
            AppNavTabKey.CATALOG -> Icons.Sharp.Inventory2
            AppNavTabKey.REPORTS -> Icons.Sharp.Assessment
            AppNavTabKey.SETTINGS -> Icons.Sharp.Settings
        }

        AppIconPack.DUOTONE_SOFT -> when (tab) {
            AppNavTabKey.DASHBOARD -> Icons.TwoTone.Home
            AppNavTabKey.CREDITS -> Icons.AutoMirrored.TwoTone.ReceiptLong
            AppNavTabKey.CATALOG -> Icons.TwoTone.Inventory2
            AppNavTabKey.REPORTS -> Icons.TwoTone.Assessment
            AppNavTabKey.SETTINGS -> Icons.TwoTone.Settings
        }

        AppIconPack.FINTECH_PRO -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.AccountBalance else Icons.Outlined.AccountBalance
            AppNavTabKey.CREDITS -> if (isHutangMode) {
                if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
            } else {
                if (selected) Icons.Rounded.CreditScore else Icons.Outlined.CreditScore
            }
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.Analytics else Icons.Outlined.Analytics
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
        }

        AppIconPack.RETAIL_KASIR -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
            AppNavTabKey.CREDITS -> if (selected) Icons.Rounded.PointOfSale else Icons.Outlined.PointOfSale
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.ShoppingBag else Icons.Outlined.ShoppingBag
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.Receipt else Icons.Outlined.Receipt
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.ManageAccounts else Icons.Outlined.ManageAccounts
        }

        AppIconPack.LUXURY_EXECUTIVE -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.SpaceDashboard else Icons.Outlined.SpaceDashboard
            AppNavTabKey.CREDITS -> if (selected) Icons.Rounded.WorkspacePremium else Icons.Outlined.WorkspacePremium
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.Diamond else Icons.Outlined.Diamond
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
        }

        AppIconPack.PLAYFUL_DYNAMIC -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.Widgets else Icons.Outlined.Widgets
            AppNavTabKey.CREDITS -> if (selected) Icons.Rounded.Bolt else Icons.Outlined.Bolt
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.Category else Icons.Outlined.Category
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.AutoGraph else Icons.Outlined.AutoGraph
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.Palette else Icons.Outlined.Palette
        }

        AppIconPack.CLASSIC_LEDGER -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.Book else Icons.Outlined.Book
            AppNavTabKey.CREDITS -> if (selected) Icons.Rounded.Description else Icons.Outlined.Description
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.Folder else Icons.Outlined.Folder
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.TableChart else Icons.Outlined.TableChart
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.AccountCircle else Icons.Outlined.AccountCircle
        }

        AppIconPack.CYBER_TECH -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
            AppNavTabKey.CREDITS -> if (selected) Icons.Rounded.QrCode2 else Icons.Outlined.QrCode2
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.Layers else Icons.Outlined.Layers
            AppNavTabKey.REPORTS -> if (selected) Icons.Rounded.Leaderboard else Icons.Outlined.Leaderboard
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.Hub else Icons.Outlined.Hub
        }

        AppIconPack.NATURE_ORGANIC -> when (tab) {
            AppNavTabKey.DASHBOARD -> if (selected) Icons.Rounded.Cottage else Icons.Outlined.Cottage
            AppNavTabKey.CREDITS -> if (selected) Icons.Rounded.Savings else Icons.Outlined.Savings
            AppNavTabKey.CATALOG -> if (selected) Icons.Rounded.LocalMall else Icons.Outlined.LocalMall
            AppNavTabKey.REPORTS -> if (selected) Icons.AutoMirrored.Rounded.ShowChart else Icons.AutoMirrored.Outlined.ShowChart
            AppNavTabKey.SETTINGS -> if (selected) Icons.Rounded.Face else Icons.Outlined.Face
        }
    }

    fun effectiveButtonPack(appPack: AppIconPack, buttonPack: ButtonIconPack): ButtonIconPack {
        if (buttonPack != ButtonIconPack.FOLLOW_APP) return buttonPack
        return when (appPack) {
            AppIconPack.MODERN_ROUNDED -> ButtonIconPack.CLASSIC_ROUNDED
            AppIconPack.MINIMAL_OUTLINE -> ButtonIconPack.OUTLINED_CLEAN
            AppIconPack.BOLD_FILLED -> ButtonIconPack.COMPACT_SYMBOL
            AppIconPack.SHARP_GEOMETRIC -> ButtonIconPack.SHARP_TACTICAL
            AppIconPack.DUOTONE_SOFT -> ButtonIconPack.DUOTONE_BUTTON
            AppIconPack.FINTECH_PRO -> ButtonIconPack.FINANCE_WALLET
            AppIconPack.RETAIL_KASIR -> ButtonIconPack.CASHIER_POS
            AppIconPack.LUXURY_EXECUTIVE -> ButtonIconPack.EXECUTIVE_PRO
            AppIconPack.PLAYFUL_DYNAMIC -> ButtonIconPack.NEON_ACTION
            AppIconPack.CLASSIC_LEDGER -> ButtonIconPack.CLASSIC_ROUNDED
            AppIconPack.CYBER_TECH -> ButtonIconPack.NEON_ACTION
            AppIconPack.NATURE_ORGANIC -> ButtonIconPack.FINANCE_WALLET
        }
    }

    fun buttonIcon(
        appPack: AppIconPack,
        buttonPack: ButtonIconPack,
        action: ButtonActionIcon,
        isHutangMode: Boolean = false
    ): ImageVector {
        return when (effectiveButtonPack(appPack, buttonPack)) {
            ButtonIconPack.FOLLOW_APP,
            ButtonIconPack.CLASSIC_ROUNDED -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.Rounded.Payments else Icons.Rounded.Add
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Rounded.Payments
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.AutoMirrored.Rounded.TrendingUp
                ButtonActionIcon.CALCULATOR -> Icons.Rounded.Calculate
                ButtonActionIcon.SETTINGS -> Icons.Rounded.Settings
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Rounded.Print
                ButtonActionIcon.SHARE -> Icons.Rounded.Share
                ButtonActionIcon.EXPORT_CSV -> Icons.Rounded.Download
                ButtonActionIcon.SYNC -> Icons.Rounded.Sync
                ButtonActionIcon.BACKUP -> Icons.Rounded.Backup
                ButtonActionIcon.SEARCH -> Icons.Rounded.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Rounded.Tune
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Rounded.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Rounded.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Rounded.People
                ButtonActionIcon.PRODUCTS -> if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Inventory2
                ButtonActionIcon.HISTORY -> Icons.Rounded.History
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Rounded.BlurOn
                ButtonActionIcon.COLOR -> Icons.Rounded.Palette
                ButtonActionIcon.ANIMATION -> Icons.Rounded.Animation
                ButtonActionIcon.ICON_PACK -> Icons.Rounded.Style
                ButtonActionIcon.RECEIPT -> Icons.AutoMirrored.Rounded.ReceiptLong
            }

            ButtonIconPack.OUTLINED_CLEAN -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.Outlined.Payments else Icons.Outlined.AddCircleOutline
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Outlined.Payments
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.AutoMirrored.Outlined.TrendingUp
                ButtonActionIcon.CALCULATOR -> Icons.Outlined.Calculate
                ButtonActionIcon.SETTINGS -> Icons.Outlined.Settings
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Outlined.Print
                ButtonActionIcon.SHARE -> Icons.Outlined.Share
                ButtonActionIcon.EXPORT_CSV -> Icons.Outlined.Download
                ButtonActionIcon.SYNC -> Icons.Outlined.Sync
                ButtonActionIcon.BACKUP -> Icons.Outlined.Backup
                ButtonActionIcon.SEARCH -> Icons.Outlined.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Outlined.Tune
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Outlined.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Outlined.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Outlined.People
                ButtonActionIcon.PRODUCTS -> if (isHutangMode) Icons.Outlined.AccountBalanceWallet else Icons.Outlined.Inventory2
                ButtonActionIcon.HISTORY -> Icons.Outlined.History
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Outlined.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Outlined.BlurOn
                ButtonActionIcon.COLOR -> Icons.Outlined.Palette
                ButtonActionIcon.ANIMATION -> Icons.Outlined.Animation
                ButtonActionIcon.ICON_PACK -> Icons.Outlined.Style
                ButtonActionIcon.RECEIPT -> Icons.AutoMirrored.Outlined.ReceiptLong
            }

            ButtonIconPack.SHARP_TACTICAL -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.Sharp.Payments else Icons.Sharp.AddBox
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Sharp.Payments
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.AutoMirrored.Sharp.TrendingUp
                ButtonActionIcon.CALCULATOR -> Icons.Sharp.Calculate
                ButtonActionIcon.SETTINGS -> Icons.Sharp.Settings
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Sharp.Print
                ButtonActionIcon.SHARE -> Icons.Sharp.Share
                ButtonActionIcon.EXPORT_CSV -> Icons.Sharp.Download
                ButtonActionIcon.SYNC -> Icons.Sharp.Sync
                ButtonActionIcon.BACKUP -> Icons.Sharp.Backup
                ButtonActionIcon.SEARCH -> Icons.Sharp.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Sharp.Tune
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Sharp.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Sharp.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Sharp.People
                ButtonActionIcon.PRODUCTS -> Icons.Sharp.Inventory2
                ButtonActionIcon.HISTORY -> Icons.Sharp.History
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Sharp.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Sharp.BlurOn
                ButtonActionIcon.COLOR -> Icons.Sharp.Palette
                ButtonActionIcon.ANIMATION -> Icons.Sharp.Animation
                ButtonActionIcon.ICON_PACK -> Icons.Sharp.Style
                ButtonActionIcon.RECEIPT -> Icons.AutoMirrored.Sharp.ReceiptLong
            }

            ButtonIconPack.CASHIER_POS -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.Rounded.RequestQuote else Icons.Rounded.AddShoppingCart
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Rounded.PointOfSale
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.Rounded.BarChart
                ButtonActionIcon.CALCULATOR -> Icons.Rounded.Dialpad
                ButtonActionIcon.SETTINGS -> Icons.Rounded.Storefront
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Rounded.LocalPrintshop
                ButtonActionIcon.SHARE -> Icons.AutoMirrored.Rounded.Send
                ButtonActionIcon.EXPORT_CSV -> Icons.Rounded.Receipt
                ButtonActionIcon.SYNC -> Icons.Rounded.Autorenew
                ButtonActionIcon.BACKUP -> Icons.Rounded.CloudDownload
                ButtonActionIcon.SEARCH -> Icons.Rounded.QrCode2
                ButtonActionIcon.EDIT_STYLE -> Icons.Rounded.Brush
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Rounded.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Rounded.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Rounded.Groups
                ButtonActionIcon.PRODUCTS -> Icons.Rounded.Sell
                ButtonActionIcon.HISTORY -> Icons.Rounded.Receipt
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Rounded.BlurOn
                ButtonActionIcon.COLOR -> Icons.Rounded.Brush
                ButtonActionIcon.ANIMATION -> Icons.Rounded.Speed
                ButtonActionIcon.ICON_PACK -> Icons.Rounded.Apps
                ButtonActionIcon.RECEIPT -> Icons.Rounded.Receipt
            }

            ButtonIconPack.FINANCE_WALLET -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.Rounded.CurrencyExchange else Icons.Rounded.PostAdd
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Rounded.Paid
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.Rounded.Insights
                ButtonActionIcon.CALCULATOR -> Icons.Rounded.Functions
                ButtonActionIcon.SETTINGS -> Icons.Rounded.AdminPanelSettings
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Rounded.Receipt
                ButtonActionIcon.SHARE -> Icons.Rounded.IosShare
                ButtonActionIcon.EXPORT_CSV -> Icons.Rounded.CloudDownload
                ButtonActionIcon.SYNC -> Icons.Rounded.CurrencyExchange
                ButtonActionIcon.BACKUP -> Icons.Rounded.AccountBalance
                ButtonActionIcon.SEARCH -> Icons.Rounded.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Rounded.Tune
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Rounded.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Rounded.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Rounded.AccountCircle
                ButtonActionIcon.PRODUCTS -> Icons.Rounded.Savings
                ButtonActionIcon.HISTORY -> Icons.Rounded.Schedule
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Rounded.BlurOn
                ButtonActionIcon.COLOR -> Icons.Rounded.Palette
                ButtonActionIcon.ANIMATION -> Icons.Rounded.AutoGraph
                ButtonActionIcon.ICON_PACK -> Icons.Rounded.Style
                ButtonActionIcon.RECEIPT -> Icons.Rounded.CreditCard
            }

            ButtonIconPack.NEON_ACTION -> when (action) {
                ButtonActionIcon.ADD_NEW -> Icons.Rounded.AddCircle
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Rounded.Bolt
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.Rounded.AutoGraph
                ButtonActionIcon.CALCULATOR -> Icons.Rounded.Speed
                ButtonActionIcon.SETTINGS -> Icons.Rounded.Hub
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Rounded.FlashOn
                ButtonActionIcon.SHARE -> Icons.Rounded.RocketLaunch
                ButtonActionIcon.EXPORT_CSV -> Icons.Rounded.CloudDownload
                ButtonActionIcon.SYNC -> Icons.Rounded.Autorenew
                ButtonActionIcon.BACKUP -> Icons.Rounded.Backup
                ButtonActionIcon.SEARCH -> Icons.Rounded.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Rounded.AutoAwesome
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Rounded.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Rounded.Send
                ButtonActionIcon.CUSTOMERS -> Icons.Rounded.Groups
                ButtonActionIcon.PRODUCTS -> Icons.Rounded.Category
                ButtonActionIcon.HISTORY -> Icons.Rounded.Schedule
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Rounded.AutoAwesome
                ButtonActionIcon.COLOR -> Icons.Rounded.Palette
                ButtonActionIcon.ANIMATION -> Icons.Rounded.RocketLaunch
                ButtonActionIcon.ICON_PACK -> Icons.Rounded.Widgets
                ButtonActionIcon.RECEIPT -> Icons.AutoMirrored.Rounded.ReceiptLong
            }

            ButtonIconPack.EXECUTIVE_PRO -> when (action) {
                ButtonActionIcon.ADD_NEW -> Icons.Rounded.LibraryAdd
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Rounded.Verified
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.Rounded.Analytics
                ButtonActionIcon.CALCULATOR -> Icons.Rounded.Calculate
                ButtonActionIcon.SETTINGS -> Icons.Rounded.Tune
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Rounded.Description
                ButtonActionIcon.SHARE -> Icons.Rounded.IosShare
                ButtonActionIcon.EXPORT_CSV -> Icons.Rounded.TableChart
                ButtonActionIcon.SYNC -> Icons.Rounded.Sync
                ButtonActionIcon.BACKUP -> Icons.Rounded.Workspaces
                ButtonActionIcon.SEARCH -> Icons.Rounded.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Rounded.WorkspacePremium
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Rounded.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Rounded.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Rounded.ManageAccounts
                ButtonActionIcon.PRODUCTS -> Icons.Rounded.Diamond
                ButtonActionIcon.HISTORY -> Icons.AutoMirrored.Rounded.MenuBook
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Rounded.BlurOn
                ButtonActionIcon.COLOR -> Icons.Rounded.Palette
                ButtonActionIcon.ANIMATION -> Icons.Rounded.Animation
                ButtonActionIcon.ICON_PACK -> Icons.Rounded.Diamond
                ButtonActionIcon.RECEIPT -> Icons.Rounded.Description
            }

            ButtonIconPack.DUOTONE_BUTTON -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.TwoTone.Payments else Icons.TwoTone.AddCircle
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.TwoTone.Payments
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.AutoMirrored.TwoTone.TrendingUp
                ButtonActionIcon.CALCULATOR -> Icons.TwoTone.Calculate
                ButtonActionIcon.SETTINGS -> Icons.TwoTone.Settings
                ButtonActionIcon.PRINT_RECEIPT -> Icons.TwoTone.Print
                ButtonActionIcon.SHARE -> Icons.TwoTone.Share
                ButtonActionIcon.EXPORT_CSV -> Icons.TwoTone.Download
                ButtonActionIcon.SYNC -> Icons.TwoTone.Sync
                ButtonActionIcon.BACKUP -> Icons.TwoTone.Backup
                ButtonActionIcon.SEARCH -> Icons.TwoTone.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.TwoTone.Tune
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.TwoTone.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.TwoTone.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.TwoTone.People
                ButtonActionIcon.PRODUCTS -> Icons.TwoTone.Inventory2
                ButtonActionIcon.HISTORY -> Icons.TwoTone.History
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.TwoTone.VolumeUp
                ButtonActionIcon.BLUR -> Icons.TwoTone.BlurOn
                ButtonActionIcon.COLOR -> Icons.TwoTone.Palette
                ButtonActionIcon.ANIMATION -> Icons.TwoTone.Animation
                ButtonActionIcon.ICON_PACK -> Icons.TwoTone.Style
                ButtonActionIcon.RECEIPT -> Icons.AutoMirrored.TwoTone.ReceiptLong
            }

            ButtonIconPack.COMPACT_SYMBOL -> when (action) {
                ButtonActionIcon.ADD_NEW -> if (isHutangMode) Icons.Filled.Payments else Icons.Filled.AddCircle
                ButtonActionIcon.PAY_INSTALLMENT -> Icons.Filled.Payments
                ButtonActionIcon.CASHFLOW_REPORTS -> Icons.AutoMirrored.Filled.TrendingUp
                ButtonActionIcon.CALCULATOR -> Icons.Filled.Calculate
                ButtonActionIcon.SETTINGS -> Icons.Filled.Settings
                ButtonActionIcon.PRINT_RECEIPT -> Icons.Filled.Print
                ButtonActionIcon.SHARE -> Icons.Filled.Share
                ButtonActionIcon.EXPORT_CSV -> Icons.Filled.Download
                ButtonActionIcon.SYNC -> Icons.Filled.Sync
                ButtonActionIcon.BACKUP -> Icons.Filled.Backup
                ButtonActionIcon.SEARCH -> Icons.Filled.Search
                ButtonActionIcon.EDIT_STYLE -> Icons.Filled.Tune
                ButtonActionIcon.CANCEL_UNDO -> Icons.AutoMirrored.Filled.Undo
                ButtonActionIcon.CHAT -> Icons.AutoMirrored.Filled.Chat
                ButtonActionIcon.CUSTOMERS -> Icons.Filled.People
                ButtonActionIcon.PRODUCTS -> Icons.Filled.Inventory2
                ButtonActionIcon.HISTORY -> Icons.Filled.History
                ButtonActionIcon.SOUND -> Icons.AutoMirrored.Filled.VolumeUp
                ButtonActionIcon.BLUR -> Icons.Filled.BlurOn
                ButtonActionIcon.COLOR -> Icons.Filled.Palette
                ButtonActionIcon.ANIMATION -> Icons.Filled.Animation
                ButtonActionIcon.ICON_PACK -> Icons.Filled.Style
                ButtonActionIcon.RECEIPT -> Icons.AutoMirrored.Filled.ReceiptLong
            }
        }
    }
}

/**
 * Renders a button icon resolved from the active [AppIconPack], [ButtonIconPack],
 * and [ButtonIconBadgeStyle] in [LocalAppAppearance].
 */
@Composable
fun PackButtonIcon(
    action: ButtonActionIcon,
    contentDescription: String? = null,
    isHutangMode: Boolean = false,
    iconSize: Dp = 18.dp,
    tint: Color = LocalContentColor.current,
    appearanceOverride: AppAppearancePreferences? = null,
    modifier: Modifier = Modifier
) {
    val appearance = appearanceOverride ?: LocalAppAppearance.current
    val vector = AppIconPackResolver.buttonIcon(
        appPack = appearance.iconPack,
        buttonPack = appearance.buttonIconPack,
        action = action,
        isHutangMode = isHutangMode
    )

    val isLiquidGlass = appearance.glassMaterialStyle.isLiquidGlassOptic
    val glassRimColor = Color.White.copy(alpha = 0.58f)

    when (appearance.buttonIconBadgeStyle) {
        ButtonIconBadgeStyle.PLAIN -> {
            Icon(
                imageVector = vector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = modifier.size(iconSize)
            )
        }

        ButtonIconBadgeStyle.SOFT_CIRCLE -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(iconSize + 8.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (isLiquidGlass) 0.20f else 0.16f))
                    .then(
                        if (isLiquidGlass) Modifier.border(BorderStroke(1.dp, glassRimColor), CircleShape)
                        else Modifier
                    )
            ) {
                Icon(
                    imageVector = vector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((iconSize.value * 0.78f).dp)
                )
            }
        }

        ButtonIconBadgeStyle.ROUNDED_CHIP -> {
            val chipShape = RoundedCornerShape(8.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(iconSize + 8.dp)
                    .clip(chipShape)
                    .background(tint.copy(alpha = if (isLiquidGlass) 0.20f else 0.16f))
                    .then(
                        if (isLiquidGlass) Modifier.border(BorderStroke(1.dp, glassRimColor), chipShape)
                        else Modifier
                    )
            ) {
                Icon(
                    imageVector = vector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((iconSize.value * 0.78f).dp)
                )
            }
        }

        ButtonIconBadgeStyle.OUTLINED_RING -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(iconSize + 8.dp)
                    .clip(CircleShape)
                    .then(
                        if (isLiquidGlass) Modifier.background(Color.White.copy(alpha = 0.14f))
                        else Modifier
                    )
                    .border(
                        BorderStroke(1.2.dp, if (isLiquidGlass) glassRimColor else tint.copy(alpha = 0.65f)),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = vector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((iconSize.value * 0.74f).dp)
                )
            }
        }

        ButtonIconBadgeStyle.GLOW_FILLED -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(iconSize + 9.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (isLiquidGlass) 0.30f else 0.28f))
                    .border(
                        BorderStroke(1.1.dp, if (isLiquidGlass) glassRimColor else tint.copy(alpha = 0.45f)),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = vector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((iconSize.value * 0.78f).dp)
                )
            }
        }
    }
}
