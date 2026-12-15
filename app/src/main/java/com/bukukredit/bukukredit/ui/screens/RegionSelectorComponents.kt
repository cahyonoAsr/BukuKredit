package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem

/**
 * Displays one or multiple compact RegionBadgeChips for a StaffAccount (User or Kolektor).
 */
@Composable
fun StaffRegionBadgesRow(
    regionCodes: List<String>,
    regions: List<RegionItem>,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    showUnassignedPlaceholder: Boolean = true
) {
    val cleanCodes = remember(regionCodes) { RegionCatalog.normalizeCodeList(regionCodes) }
    if (cleanCodes.isEmpty()) {
        if (showUnassignedPlaceholder) {
            RegionBadgeChip(
                regionCode = RegionCatalog.UNASSIGNED_CODE,
                regions = regions,
                compact = compact,
                modifier = modifier
            )
        }
        return
    }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cleanCodes.forEach { code ->
            RegionBadgeChip(
                regionCode = code,
                regions = regions,
                compact = compact
            )
        }
    }
}

/**
 * Reusable Multi-Region selector allowing Super User to assign 0, 1, or multiple Wilayah
 * to a User or Kolektor account with quick "Pilih Semua" and "Kosongkan" actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiRegionSelectorSection(
    selectedRegionCodes: List<String>,
    availableRegions: List<RegionItem>,
    onSelectionChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Wilayah Akses (Bisa Pilih Lebih Dari 1)",
    subtitle: String? = null,
    testTagPrefix: String = "multi_region"
) {
    val normalizedSelected = remember(selectedRegionCodes) {
        RegionCatalog.normalizeCodeList(selectedRegionCodes)
    }
    val allCodes = remember(availableRegions) {
        availableRegions.map { it.effectiveCode() }.filter { it.isNotEmpty() }
    }
    val allSelected = allCodes.isNotEmpty() && allCodes.all { code ->
        normalizedSelected.any { it.equals(code, ignoreCase = true) }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                color = if (normalizedSelected.isEmpty()) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (normalizedSelected.isEmpty()) {
                        "Belum Diatur"
                    } else {
                        "${normalizedSelected.size} Wilayah"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (normalizedSelected.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (availableRegions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (allSelected) {
                            onSelectionChanged(emptyList())
                        } else {
                            onSelectionChanged(allCodes)
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("${testTagPrefix}_toggle_all")
                ) {
                    Text(
                        text = if (allSelected) "Batal Pilih Semua" else "Pilih Semua (${allCodes.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (normalizedSelected.isNotEmpty()) {
                    TextButton(
                        onClick = { onSelectionChanged(emptyList()) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("${testTagPrefix}_clear_all")
                    ) {
                        Text(
                            text = "Kosongkan (Belum Diatur)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableRegions.forEach { reg ->
                    val code = reg.effectiveCode()
                    val isSelected = normalizedSelected.any { it.equals(code, ignoreCase = true) }
                    val (bg, fg) = regionColorsForIndex(reg.colorIndex)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val updated = if (isSelected) {
                                normalizedSelected.filterNot { it.equals(code, ignoreCase = true) }
                            } else {
                                RegionCatalog.normalizeCodeList(normalizedSelected + code)
                            }
                            onSelectionChanged(updated)
                        },
                        leadingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Dipilih",
                                    tint = fg,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(fg)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = reg.displayName(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = bg,
                            selectedLabelColor = fg,
                            selectedLeadingIconColor = fg
                        ),
                        modifier = Modifier.testTag("${testTagPrefix}_chip_${code.lowercase()}")
                    )
                }
            }

            val summaryText = if (normalizedSelected.isEmpty()) {
                "Belum ada wilayah dipilih — akun hanya dapat mengakses data miliknya sendiri yang belum masuk wilayah."
            } else {
                val names = normalizedSelected.joinToString(", ") { code ->
                    RegionCatalog.labelForCode(availableRegions, code)
                }
                "Akses aktif: $names"
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        } else {
            Text(
                text = "Belum ada wilayah terdaftar. Tambahkan wilayah melalui Mode Bagi Data ke Wilayah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Material 3 ExposedDropdownMenuBox for picking a Wilayah on Credit/Hutang creation,
 * Credit detail editing, and Customer/Debitur add/edit forms.
 *
 * Strictly displays ONLY [permittedRegions] granted by Super User (+ "Belum Diatur / Umum" when [allowUnassigned] is true).
 * When the active account is restricted to a single region, displays a clear locked indicator.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionDropdownSelector(
    selectedRegionCode: String,
    permittedRegions: List<RegionItem>,
    onSelectRegion: (String) -> Unit,
    modifier: Modifier = Modifier,
    allRegions: List<RegionItem> = permittedRegions,
    allowUnassigned: Boolean = false,
    label: String = "Wilayah",
    helperText: String? = null,
    isSuperUser: Boolean = false,
    requireExplicitSelection: Boolean = false,
    placeholderText: String = "Pilih wilayah...",
    isError: Boolean = false,
    enabled: Boolean = true,
    testTag: String = "region_dropdown"
) {
    val normSelected = RegionCatalog.normalizeCode(selectedRegionCode)
    val dropdownItems = remember(permittedRegions, allowUnassigned) {
        buildList<Pair<String, String>> {
            permittedRegions.forEach { reg ->
                add(reg.effectiveCode() to reg.displayName())
            }
            if (allowUnassigned || permittedRegions.isEmpty()) {
                add(RegionCatalog.UNASSIGNED_CODE to "Belum Diatur / Umum")
            }
        }
    }

    val effectiveSelectedCode = remember(normSelected, dropdownItems, requireExplicitSelection) {
        when {
            normSelected.isNotEmpty() && dropdownItems.any { it.first.equals(normSelected, ignoreCase = true) } ->
                dropdownItems.first { it.first.equals(normSelected, ignoreCase = true) }.first
            requireExplicitSelection -> ""
            dropdownItems.isNotEmpty() -> dropdownItems.first().first
            else -> RegionCatalog.UNASSIGNED_CODE
        }
    }
    val displayLabel = remember(effectiveSelectedCode, allRegions, dropdownItems, requireExplicitSelection) {
        if (requireExplicitSelection && effectiveSelectedCode.isEmpty()) {
            ""
        } else {
            dropdownItems.firstOrNull { it.first.equals(effectiveSelectedCode, ignoreCase = true) }?.second
                ?: RegionCatalog.labelForCode(allRegions, effectiveSelectedCode)
        }
    }
    val (_, accentFg) = if (effectiveSelectedCode.isEmpty() && requireExplicitSelection) {
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        regionColorsForCode(effectiveSelectedCode, allRegions)
    }
    val isInteractive = enabled && (if (requireExplicitSelection) dropdownItems.isNotEmpty() else dropdownItems.size > 1)
    var expanded by remember { mutableStateOf(false) }

    val resolvedHelper = helperText ?: when {
        isSuperUser -> "Pilih wilayah tujuan sesuai pengaturan pembagian wilayah"
        !isInteractive && effectiveSelectedCode.isNotEmpty() ->
            "Wilayah ditetapkan otomatis oleh Super User"
        !isInteractive ->
            "Akun belum memiliki pembagian wilayah khusus (Umum)"
        else ->
            "Menampilkan ${permittedRegions.size} wilayah yang diizinkan Super User"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (!isInteractive) {
            OutlinedTextField(
                value = displayLabel,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                isError = isError,
                label = { Text(label) },
                placeholder = if (requireExplicitSelection) { { Text(placeholderText) } } else null,
                leadingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accentFg)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = accentFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Wilayah diatur Super User",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                supportingText = {
                    Text(
                        text = resolvedHelper,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        } else {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = displayLabel,
                    onValueChange = {},
                    readOnly = true,
                    isError = isError,
                    label = { Text(label) },
                    placeholder = if (requireExplicitSelection) { { Text(placeholderText) } } else null,
                    leadingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accentFg)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = accentFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    supportingText = {
                        Text(
                            text = resolvedHelper,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag(testTag)
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    permittedRegions.forEach { reg ->
                        val code = reg.effectiveCode()
                        val isSelected = effectiveSelectedCode.equals(code, ignoreCase = true)
                        val (bg, fg) = regionColorsForIndex(reg.colorIndex)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(fg)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reg.displayName(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (reg.description.isNotBlank()) {
                                            Text(
                                                text = reg.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        color = bg,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = reg.displayShortLabel(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Terpilih",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSelectRegion(code)
                                expanded = false
                            },
                            modifier = Modifier.testTag("${testTag}_option_${code.lowercase()}")
                        )
                    }

                    if (allowUnassigned) {
                        if (permittedRegions.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                        val isUnassignedSelected = effectiveSelectedCode.isEmpty()
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.outline)
                                    )
                                    Text(
                                        text = "Belum Diatur / Umum",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isUnassignedSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isUnassignedSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Terpilih",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSelectRegion(RegionCatalog.UNASSIGNED_CODE)
                                expanded = false
                            },
                            modifier = Modifier.testTag("${testTag}_option_unassigned")
                        )
                    }
                }
            }
        }
    }
}
