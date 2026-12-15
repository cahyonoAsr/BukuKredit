package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppIconPack
import com.bukukredit.bukukredit.data.preferences.ButtonIconBadgeStyle
import com.bukukredit.bukukredit.data.preferences.ButtonIconPack
import com.bukukredit.bukukredit.ui.theme.AppIconPackResolver
import com.bukukredit.bukukredit.ui.theme.AppNavTabKey
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon

private val NAV_PREVIEW_TABS = listOf(
    AppNavTabKey.DASHBOARD to "Beranda",
    AppNavTabKey.CREDITS to "Kredit",
    AppNavTabKey.CATALOG to "Data",
    AppNavTabKey.REPORTS to "Laporan",
    AppNavTabKey.SETTINGS to "Akun"
)

private val APP_PACK_PREVIEW_TABS = listOf(
    AppNavTabKey.DASHBOARD,
    AppNavTabKey.CREDITS,
    AppNavTabKey.CATALOG,
    AppNavTabKey.REPORTS,
    AppNavTabKey.SETTINGS
)

private val BUTTON_PACK_PREVIEW_ACTIONS = listOf(
    ButtonActionIcon.ADD_NEW,
    ButtonActionIcon.PAY_INSTALLMENT,
    ButtonActionIcon.CALCULATOR,
    ButtonActionIcon.PRINT_RECEIPT,
    ButtonActionIcon.SHARE
)

private val APP_ICON_PACK_ROWS = AppIconPack.entries.chunked(2)
private val BUTTON_ICON_PACK_ROWS = ButtonIconPack.entries.chunked(2)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPackSettingsSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    // Live Preview Card: Navigation Bar + Action Buttons
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("icon_pack_live_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Pratinjau Langsung: ${draft.iconPack.labelId} • ${draft.buttonIconPack.labelId}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Live Mini Bottom Nav Preview
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NAV_PREVIEW_TABS.forEachIndexed { idx, (tabKey, label) ->
                        val isSelected = idx == 0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = AppIconPackResolver.navIcon(
                                    pack = draft.iconPack,
                                    tab = tabKey,
                                    selected = isSelected
                                ),
                                contentDescription = label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Live Action Buttons Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {},
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    PackButtonIcon(
                        action = ButtonActionIcon.ADD_NEW,
                        iconSize = 15.dp,
                        appearanceOverride = draft
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Baru", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {},
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    PackButtonIcon(
                        action = ButtonActionIcon.PAY_INSTALLMENT,
                        iconSize = 15.dp,
                        appearanceOverride = draft
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bayar", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {},
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    PackButtonIcon(
                        action = ButtonActionIcon.PRINT_RECEIPT,
                        iconSize = 15.dp,
                        appearanceOverride = draft
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cetak", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }

    // Section 1: App Icon Packs (12 packs)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.Apps,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Icon Pack Aplikasi (${AppIconPack.entries.size} Paket)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        APP_ICON_PACK_ROWS.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { pack ->
                    val selected = draft.iconPack == pack
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDraftChange(draft.copy(iconPack = pack)) }
                            .testTag("app_icon_pack_${pack.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = pack.labelId,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Terpilih",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                APP_PACK_PREVIEW_TABS.forEach { tabKey ->
                                    Icon(
                                        imageVector = AppIconPackResolver.navIcon(pack, tabKey, selected = true),
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Text(
                                text = pack.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    HorizontalDivider()

    // Section 2: Dedicated Button Icon Packs (10 packs)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.SmartButton,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Icon Pack Tombol (${ButtonIconPack.entries.size} Paket)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BUTTON_ICON_PACK_ROWS.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { btnPack ->
                    val selected = draft.buttonIconPack == btnPack
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDraftChange(draft.copy(buttonIconPack = btnPack)) }
                            .testTag("button_icon_pack_${btnPack.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = btnPack.labelId,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Terpilih",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BUTTON_PACK_PREVIEW_ACTIONS.forEach { action ->
                                    Icon(
                                        imageVector = AppIconPackResolver.buttonIcon(
                                            appPack = draft.iconPack,
                                            buttonPack = btnPack,
                                            action = action
                                        ),
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Text(
                                text = btnPack.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    HorizontalDivider()

    // Section 3: Button Icon Badge / Frame Style (5 styles)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.Style,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Gaya Bingkai Ikon Tombol (${ButtonIconBadgeStyle.entries.size} Gaya)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ButtonIconBadgeStyle.entries.forEach { style ->
            val previewDraft = draft.copy(buttonIconBadgeStyle = style)
            FilterChip(
                selected = draft.buttonIconBadgeStyle == style,
                onClick = { onDraftChange(draft.copy(buttonIconBadgeStyle = style)) },
                leadingIcon = {
                    Box(contentAlignment = Alignment.Center) {
                        PackButtonIcon(
                            action = ButtonActionIcon.PAY_INSTALLMENT,
                            iconSize = 14.dp,
                            appearanceOverride = previewDraft
                        )
                    }
                },
                label = { Text(style.labelId) },
                modifier = Modifier.testTag("button_icon_badge_${style.name.lowercase()}")
            )
        }
    }
}
