package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptElementId
import com.bukukredit.bukukredit.data.preferences.ReceiptElementSection
import com.bukukredit.bukukredit.data.preferences.ReceiptFontStyle
import com.bukukredit.bukukredit.data.preferences.ReceiptPaperTheme
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import kotlin.math.roundToInt

private enum class ReceiptEditorTab(val label: String) {
    ELEMENTS("Per Elemen"),
    GLOBAL("Gaya Global"),
    PREVIEW("Pratinjau")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceiptCustomizationDialog(
    current: ReceiptDisplayPreferences,
    previewEntry: CashflowEntry? = null,
    previewProfile: UserProfile? = null,
    previewCredit: CreditContract? = null,
    isHutangMode: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (ReceiptDisplayPreferences) -> Unit
) {
    var draft by remember(current) { mutableStateOf(current) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var selectedSectionFilter by remember { mutableStateOf<ReceiptElementSection?>(null) }
    var expandedElementId by remember { mutableStateOf<ReceiptElementId?>(ReceiptElementId.STORE_NAME) }

    val activeCount = remember(draft) {
        val textOn = ReceiptElementId.entries.count { draft.isElementVisible(it) }
        textOn + if (draft.showLogo) 1 else 0
    }
    val totalCount = ReceiptElementId.entries.size + 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MonetPopupContainer(
            cornerRadiusDp = 24.dp,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.90f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Atur Kwitansi Digital",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$activeCount/$totalCount elemen aktif • ukuran & font per elemen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_receipt_customization_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup pengaturan kwitansi")
                    }
                }

                // 3-tab selector
                TabRow(selectedTabIndex = selectedTabIndex) {
                    ReceiptEditorTab.entries.forEachIndexed { idx, tab ->
                        Tab(
                            selected = selectedTabIndex == idx,
                            onClick = { selectedTabIndex = idx },
                            modifier = Modifier.testTag("receipt_editor_tab_${tab.name.lowercase()}"),
                            text = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selectedTabIndex == idx) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }

                // Body content
                when (ReceiptEditorTab.entries[selectedTabIndex]) {
                    ReceiptEditorTab.ELEMENTS -> {
                        ReceiptElementsEditorTab(
                            draft = draft,
                            isHutangMode = isHutangMode,
                            selectedSectionFilter = selectedSectionFilter,
                            expandedElementId = expandedElementId,
                            onSelectSection = { selectedSectionFilter = it },
                            onToggleExpand = { id ->
                                expandedElementId = if (expandedElementId == id) null else id
                            },
                            onUpdateDraft = { draft = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ReceiptEditorTab.GLOBAL -> {
                        ReceiptGlobalStyleTab(
                            draft = draft,
                            onUpdateDraft = { draft = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ReceiptEditorTab.PREVIEW -> {
                        ReceiptLivePreviewTab(
                            draft = draft,
                            previewEntry = previewEntry,
                            previewProfile = previewProfile,
                            previewCredit = previewCredit,
                            isHutangMode = isHutangMode,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider()

                // Action footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("cancel_receipt_customization_button")
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            onSave(draft)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("save_receipt_customization_button")
                    ) {
                        Text("Simpan Tampilan")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptElementsEditorTab(
    draft: ReceiptDisplayPreferences,
    isHutangMode: Boolean,
    selectedSectionFilter: ReceiptElementSection?,
    expandedElementId: ReceiptElementId?,
    onSelectSection: (ReceiptElementSection?) -> Unit,
    onToggleExpand: (ReceiptElementId) -> Unit,
    onUpdateDraft: (ReceiptDisplayPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    val filteredElements = remember(selectedSectionFilter) {
        if (selectedSectionFilter == null) {
            ReceiptElementId.entries
        } else {
            ReceiptElementId.entries.filter { it.section == selectedSectionFilter }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick bulk controls + section filter chips
        item(key = "section_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onUpdateDraft(draft.withAllElementsVisible(true)) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("receipt_enable_all_button")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hidupkan Semua", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateDraft(
                                draft.withAllCustomFontsCleared(draft.fontStyle)
                                    .withAllCustomSizesCleared(draft.fontSizeSp)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("receipt_reset_styles_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Ukuran/Font", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedSectionFilter == null,
                        onClick = { onSelectSection(null) },
                        label = { Text("Semua (${ReceiptElementId.entries.size + 1})") }
                    )
                    ReceiptElementSection.entries.forEach { sec ->
                        val count = ReceiptElementId.entries.count { it.section == sec } +
                            if (sec == ReceiptElementSection.HEADER) 1 else 0
                        FilterChip(
                            selected = selectedSectionFilter == sec,
                            onClick = { onSelectSection(if (selectedSectionFilter == sec) null else sec) },
                            label = { Text("${sec.title} ($count)") }
                        )
                    }
                }
                Text(
                    text = "Ketuk setiap baris untuk mengubah ukuran font (sp) dan jenis font secara terpisah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Logo toggle card (Header section)
        if (selectedSectionFilter == null || selectedSectionFilter == ReceiptElementSection.HEADER) {
            item(key = "element_logo") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Logo Usaha di Header",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tampilkan gambar logo usaha di bagian atas kwitansi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.showLogo,
                            onCheckedChange = { onUpdateDraft(draft.copy(showLogo = it)) },
                            modifier = Modifier.testTag("receipt_toggle_logo")
                        )
                    }
                }
            }
        }

        // Every single text element card
        items(filteredElements, key = { it.name }) { elementId ->
            ReceiptElementStyleCard(
                elementId = elementId,
                prefs = draft,
                isHutangMode = isHutangMode,
                expanded = expandedElementId == elementId,
                onToggleExpand = { onToggleExpand(elementId) },
                onToggleVisible = { visible ->
                    onUpdateDraft(draft.withElementVisible(elementId, visible))
                },
                onChangeFontSize = { newSize ->
                    onUpdateDraft(draft.withElementFontSize(elementId, newSize))
                },
                onChangeFontStyle = { newFont ->
                    onUpdateDraft(draft.withElementFontStyle(elementId, newFont))
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptElementStyleCard(
    elementId: ReceiptElementId,
    prefs: ReceiptDisplayPreferences,
    isHutangMode: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleVisible: (Boolean) -> Unit,
    onChangeFontSize: (Float?) -> Unit,
    onChangeFontStyle: (ReceiptFontStyle?) -> Unit
) {
    val isVisible = prefs.isElementVisible(elementId)
    val style = prefs.styleFor(elementId)
    val resolvedSize = prefs.resolvedFontSizeSp(elementId)
    val resolvedFont = prefs.resolvedFontStyle(elementId)
    val hasCustom = prefs.hasCustomStyle(elementId)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = if (expanded) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            null
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("receipt_element_card_${elementId.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = elementId.displayLabel(isHutangMode),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isVisible) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            }
                        )
                        if (hasCustom) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Kustom",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = elementId.samplePreview,
                        fontFamily = resolvedFont.toFontFamily(),
                        fontSize = resolvedSize.coerceIn(10f, 18f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isVisible) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                    Text(
                        text = "${elementId.section.title} • ${formatSpLabel(resolvedSize)} • ${resolvedFont.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Tutup pengaturan font" else "Buka pengaturan font"
                    )
                }

                Switch(
                    checked = isVisible,
                    onCheckedChange = onToggleVisible,
                    modifier = Modifier.testTag("receipt_toggle_${elementId.name.lowercase()}")
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider()

                    // Per-element font size control
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.FormatSize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ukuran Font: ${formatSpLabel(resolvedSize)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (style.fontSizeSp != null) {
                            TextButton(
                                onClick = { onChangeFontSize(null) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Ikuti Global", fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = (resolvedSize - 0.5f).coerceAtLeast(ReceiptDisplayPreferences.MIN_ELEMENT_FONT_SP)
                                onChangeFontSize(next)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("receipt_size_dec_${elementId.name.lowercase()}")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Perkecil font")
                        }
                        Slider(
                            value = resolvedSize,
                            onValueChange = { raw ->
                                val snapped = (raw * 2f).roundToInt() / 2f
                                onChangeFontSize(snapped)
                            },
                            valueRange = ReceiptDisplayPreferences.MIN_ELEMENT_FONT_SP..ReceiptDisplayPreferences.MAX_ELEMENT_FONT_SP,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("receipt_size_slider_${elementId.name.lowercase()}")
                        )
                        IconButton(
                            onClick = {
                                val next = (resolvedSize + 0.5f).coerceAtMost(ReceiptDisplayPreferences.MAX_ELEMENT_FONT_SP)
                                onChangeFontSize(next)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("receipt_size_inc_${elementId.name.lowercase()}")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Perbesar font")
                        }
                    }

                    // Per-element font family picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Jenis Font Elemen Ini",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = style.fontStyle == null,
                            onClick = { onChangeFontStyle(null) },
                            label = {
                                Text(
                                    text = "Global (${prefs.fontStyle.shortLabel})",
                                    fontFamily = prefs.fontStyle.toFontFamily()
                                )
                            }
                        )
                        ReceiptFontStyle.entries.forEach { fontChoice ->
                            FilterChip(
                                selected = style.fontStyle == fontChoice,
                                onClick = { onChangeFontStyle(fontChoice) },
                                modifier = Modifier.testTag("receipt_font_${elementId.name.lowercase()}_${fontChoice.name.lowercase()}"),
                                label = {
                                    Text(
                                        text = fontChoice.shortLabel,
                                        fontFamily = fontChoice.toFontFamily()
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptGlobalStyleTab(
    draft: ReceiptDisplayPreferences,
    onUpdateDraft: (ReceiptDisplayPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Global font size
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Ukuran Font Dasar Global: ${formatSpLabel(draft.fontSizeSp)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = draft.fontSizeSp,
                    onValueChange = { raw ->
                        val snapped = (raw * 2f).roundToInt() / 2f
                        onUpdateDraft(draft.copy(fontSizeSp = snapped))
                    },
                    valueRange = ReceiptDisplayPreferences.MIN_GLOBAL_FONT_SP..ReceiptDisplayPreferences.MAX_GLOBAL_FONT_SP,
                    modifier = Modifier.testTag("receipt_font_size_slider")
                )
                OutlinedButton(
                    onClick = { onUpdateDraft(draft.withAllCustomSizesCleared(draft.fontSizeSp)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("receipt_apply_global_size_all_button")
                ) {
                    Text("Terapkan Ukuran Dasar ke Semua Elemen")
                }
            }
        }

        // Global font family
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Font Utama Kwitansi (${draft.fontStyle.labelId})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReceiptFontStyle.entries.forEach { st ->
                        FilterChip(
                            selected = draft.fontStyle == st,
                            onClick = { onUpdateDraft(draft.copy(fontStyle = st)) },
                            label = {
                                Text(
                                    text = st.labelId,
                                    fontFamily = st.toFontFamily()
                                )
                            }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onUpdateDraft(draft.withAllCustomFontsCleared(draft.fontStyle)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("receipt_apply_global_font_all_button")
                ) {
                    Text("Terapkan Font Ini ke Semua Elemen")
                }
            }
        }

        // Paper theme
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tema Kertas Kwitansi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReceiptPaperTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = draft.paperTheme == theme,
                            onClick = { onUpdateDraft(draft.copy(paperTheme = theme)) },
                            label = { Text(theme.labelId) }
                        )
                    }
                }
            }
        }

        // Divider style
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Gaya Garis Pemisah",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReceiptDividerStyle.entries.forEach { div ->
                        FilterChip(
                            selected = draft.dividerStyle == div,
                            onClick = { onUpdateDraft(draft.copy(dividerStyle = div)) },
                            label = { Text(div.labelId) }
                        )
                    }
                }
            }
        }

        // Full reset
        OutlinedButton(
            onClick = { onUpdateDraft(ReceiptDisplayPreferences()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("receipt_reset_all_default_button")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Kembalikan Semua Pengaturan Kwitansi ke Default")
        }
    }
}

@Composable
private fun ReceiptLivePreviewTab(
    draft: ReceiptDisplayPreferences,
    previewEntry: CashflowEntry?,
    previewProfile: UserProfile?,
    previewCredit: CreditContract?,
    isHutangMode: Boolean,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    val effectiveProfile = previewProfile ?: remember {
        UserProfile(
            storeName = if (isHutangMode) "HUTANG PIUTANG" else "KREDIT BARANG",
            storePhone = "085947662011",
            storeAddress = "Indramayu",
            receiptFooterNote = "Simpan Kwitansi Digital Ini Sebagai Bukti Yang Sah"
        )
    }

    val effectiveEntry = previewEntry ?: remember(isHutangMode) {
        val now = System.currentTimeMillis()
        CashflowEntry(
            id = "preview_entry",
            creditId = "preview_credit",
            customerName = "cahtono",
            productName = if (isHutangMode) "Pinjaman Modal Usaha" else "emas",
            entryType = EntryType.INSTALLMENT.name,
            amount = 35_000L,
            remainingAfterPayment = 4_825_000L,
            installmentNumber = 5,
            totalInstallments = 150,
            paymentMethod = PaymentMethod.TUNAI.name,
            receiptNumber = if (isHutangMode) "HP-20261124-193057-409" else "KW-20261124-193057-409",
            paidAtMillis = now,
            nextDueDateMillis = now + 24L * 60L * 60L * 1000L,
            finalDueDateMillis = now + 145L * 24L * 60L * 60L * 1000L,
            recordedByName = "Petugas Lapangan",
            appMode = if (isHutangMode) AppOperatingMode.HUTANG_PIUTANG.name else AppOperatingMode.KREDIT.name
        )
    }

    val effectiveCredit = previewCredit ?: remember(isHutangMode) {
        val now = System.currentTimeMillis()
        CreditContract(
            id = "preview_credit",
            customerName = "cahtono",
            productName = if (isHutangMode) "Pinjaman Modal Usaha" else "emas",
            totalPrice = 5_000_000L,
            downPayment = 0L,
            principalFinanced = 5_000_000L,
            installmentAmount = 35_000L,
            totalInstallments = 150,
            paidInstallments = 5,
            remainingBalance = 4_825_000L,
            frequency = InstallmentFrequency.DAILY.name,
            nextDueDateMillis = now + 24L * 60L * 60L * 1000L,
            finalDueDateMillis = now + 145L * 24L * 60L * 60L * 1000L,
            appMode = if (isHutangMode) AppOperatingMode.HUTANG_PIUTANG.name else AppOperatingMode.KREDIT.name
        )
    }

    val nextDue = remember(effectiveEntry, effectiveCredit) {
        when {
            effectiveEntry.remainingAfterPayment == 0L && effectiveEntry.creditId.isNotBlank() -> 0L
            effectiveEntry.nextDueDateMillis > 0L -> effectiveEntry.nextDueDateMillis
            effectiveCredit.remainingBalance > 0L -> effectiveCredit.nextDueDateMillis
            else -> 0L
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Pratinjau Langsung Kwitansi Digital",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Semua perubahan hidup/mati, ukuran font, dan jenis font langsung terlihat di bawah ini sebelum disimpan.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DigitalReceiptPaperCard(
            entry = effectiveEntry,
            profile = effectiveProfile,
            relatedCredit = effectiveCredit,
            resolvedNextDueMillis = nextDue,
            receiptPrefs = draft,
            isHutangReceipt = isHutangMode
        )
    }
}

private fun formatSpLabel(sp: Float): String {
    val roundedHalf = (sp * 2f).roundToInt() / 2f
    return if (roundedHalf % 1f == 0f) {
        "${roundedHalf.toInt()} sp"
    } else {
        "$roundedHalf sp"
    }
}
