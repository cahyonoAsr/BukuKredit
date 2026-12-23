package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.ui.theme.DisplayRefreshCoordinator
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState
import com.bukukredit.bukukredit.ui.theme.MonetPopupExitEasing
import com.bukukredit.bukukredit.ui.theme.MonetPopupSilkyEasing
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.crystalGlassBackdrop

const val DEFAULT_DATA_PAGE_SIZE = 10

val DATA_PAGE_SIZE_OPTIONS: List<Pair<Int, String>> = listOf(
    10 to "10",
    20 to "20",
    30 to "30",
    50 to "50",
    100 to "100",
    Int.MAX_VALUE to "Semua"
)

private val CrispAccordionEasing = MonetPopupSilkyEasing

/**
 * Ultra-slim floating search bar with an integrated right-side data display limit selector
 * (default 10 items). Designed to stay pinned/floating cleanly above scrolling LazyColumns
 * while keeping text inside crisp and unaffected by backdrop blur.
 */
@Composable
fun SlimFloatingSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    pageSize: Int,
    onPageSizeChange: (Int) -> Unit,
    searchTestTag: String,
    pageSizeTestTag: String,
    modifier: Modifier = Modifier,
    extraFilterSlot: (@Composable () -> Unit)? = null
) {
    val appearance = LocalAppAppearance.current
    val focusManager = LocalFocusManager.current
    var showLimitMenu by remember { mutableStateOf(false) }

    val pageSizeShortLabel = remember(pageSize) {
        DATA_PAGE_SIZE_OPTIONS.firstOrNull { it.first == pageSize }?.second ?: pageSize.toString()
    }
    val shape = RoundedCornerShape(16.dp)
    val hasCrystalBlur = com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState.current.blurredWallpaper != null
    val frameBorder = if (hasCrystalBlur) {
        null
    } else {
        cardBorderForAppearance(appearance) ?: BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        )
    }

    Surface(
        shape = shape,
        color = if (hasCrystalBlur) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = frameBorder,
        shadowElevation = if (hasCrystalBlur) 0.dp else 1.dp,
        tonalElevation = if (hasCrystalBlur) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .then(
                if (hasCrystalBlur) {
                    Modifier.crystalGlassBackdrop(
                        cornerRadiusDp = 16.dp,
                        drawCrystalRim = true
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(searchTestTag)
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onQueryChange("") }
                        .testTag("${searchTestTag}_clear"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus pencarian",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Hairline divider separating search input from right-side filter controls
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            )

            if (extraFilterSlot != null) {
                extraFilterSlot()
                Spacer(modifier = Modifier.width(4.dp))
            }

            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .height(32.dp)
                        .widthIn(min = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            DisplayRefreshCoordinator.pulseInteractionBoost()
                            showLimitMenu = true
                        }
                        .testTag(pageSizeTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = pageSizeShortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Pilih jumlah data tampil",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showLimitMenu,
                    onDismissRequest = { showLimitMenu = false }
                ) {
                    DATA_PAGE_SIZE_OPTIONS.forEach { (limitVal, label) ->
                        val isSelected = pageSize == limitVal
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (limitVal == Int.MAX_VALUE) "Tampil Semua Data" else "Tampil $label data",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Dipilih",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                showLimitMenu = false
                                onPageSizeChange(limitVal)
                            },
                            modifier = Modifier.testTag("${pageSizeTestTag}_opt_${label.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact, sleek collapsible accordion/dropdown card used for SettingsScreen sections.
 * Collapsed by default so the Akun menu stays concise, scannable, and lightweight.
 */
@Composable
fun CollapsibleSettingsDropdownCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    badgeText: String? = null,
    badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    borderColor: Color? = null,
    initialExpanded: Boolean = false,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val appearance = LocalAppAppearance.current
    var expanded by remember { mutableStateOf(initialExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 145, easing = CrispAccordionEasing),
        label = "settingsChevron"
    )
    val hasCrystalBlur = LocalCrystalBackdropState.current.blurredWallpaper != null && appearance.blurCardsEnabled
    val resolvedBorder = if (hasCrystalBlur) {
        null
    } else {
        borderColor?.let { BorderStroke(1.dp, it) }
            ?: cardBorderForAppearance(appearance)
            ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (hasCrystalBlur) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(18.dp),
        border = resolvedBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (hasCrystalBlur) {
                    Modifier.crystalGlassBackdrop(
                        cornerRadiusDp = 18.dp,
                        drawCrystalRim = true
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        DisplayRefreshCoordinator.pulseInteractionBoost()
                        expanded = !expanded
                    }
                    .let { base -> if (headerTestTag != null) base.testTag(headerTestTag) else base }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconTint.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = badgeContainerColor,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeContentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Tutup $title" else "Buka $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 160, easing = CrispAccordionEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 115, easing = CrispAccordionEasing)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 130, easing = MonetPopupExitEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 90, easing = MonetPopupExitEasing))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = content
                    )
                }
            }
        }
    }
}
