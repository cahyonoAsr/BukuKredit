package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.TenantIsolationEngine
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.util.InputSanitizer
import kotlinx.coroutines.delay

val RegionColorPalette: List<Pair<Color, Color>> = listOf(
    Color(0xFFDBEAFE) to Color(0xFF1D4ED8), // 0: Blue
    Color(0xFFD1FAE5) to Color(0xFF047857), // 1: Emerald
    Color(0xFFFEF3C7) to Color(0xFFB45309), // 2: Amber
    Color(0xFFF3E8FF) to Color(0xFF7E22CE), // 3: Purple
    Color(0xFFFFE4E6) to Color(0xFFBE123C), // 4: Rose
    Color(0xFFCFFAFE) to Color(0xFF0E7490), // 5: Cyan
    Color(0xFFFFEDD5) to Color(0xFFC2410C), // 6: Orange
    Color(0xFFE0E7FF) to Color(0xFF4338CA)  // 7: Indigo
)

@Composable
fun regionColorsForIndex(colorIndex: Int): Pair<Color, Color> {
    if (colorIndex < 0) {
        return MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    return RegionColorPalette[colorIndex % RegionColorPalette.size]
}

@Composable
fun regionColorsForCode(
    regionCode: String,
    regions: List<RegionItem>
): Pair<Color, Color> {
    val idx = RegionCatalog.colorIndexForCode(regions, regionCode)
    return regionColorsForIndex(idx)
}

@Composable
fun RegionBadgeChip(
    regionCode: String,
    regions: List<RegionItem>,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (bg, fg) = regionColorsForCode(regionCode, regions)
    val label = if (compact) {
        RegionCatalog.shortLabelForCode(regions, regionCode)
    } else {
        RegionCatalog.labelForCode(regions, regionCode)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ManageRegionsDialog(
    data: LedgerWorkspaceData,
    onSaveRegion: (
        editingRegion: RegionItem?,
        name: String,
        shortLabel: String,
        description: String,
        colorIndex: Int,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteRegion: (
        region: RegionItem,
        reassignToRegionCode: String,
        onDone: () -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editingRegion by remember { mutableStateOf<RegionItem?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var shortLabelInput by remember { mutableStateOf("") }
    var descriptionInput by remember { mutableStateOf("") }
    var selectedColorIndex by remember { mutableIntStateOf(0) }
    var formError by remember { mutableStateOf<String?>(null) }

    var deletingRegion by remember { mutableStateOf<RegionItem?>(null) }
    var deleteReassignTarget by remember { mutableStateOf(RegionCatalog.UNASSIGNED_CODE) }

    fun openAddForm() {
        editingRegion = null
        nameInput = ""
        shortLabelInput = ""
        descriptionInput = ""
        selectedColorIndex = data.availableRegions.size % RegionColorPalette.size
        formError = null
        showForm = true
    }

    fun openEditForm(region: RegionItem) {
        editingRegion = region
        nameInput = region.displayName()
        shortLabelInput = region.displayShortLabel()
        descriptionInput = region.description
        selectedColorIndex = region.colorIndex.coerceIn(0, RegionColorPalette.lastIndex)
        formError = null
        showForm = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MonetPopupContainer(
            cornerRadiusDp = 22.dp,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 740.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kelola Wilayah Data",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tambah, ubah, atau hapus wilayah untuk memisahkan data User & Kolektor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_manage_regions_dialog")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                if (!showForm) {
                    Button(
                        onClick = { openAddForm() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_new_region_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah Wilayah Baru")
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (editingRegion == null) {
                                        "Tambah Wilayah Baru"
                                    } else {
                                        "Edit Wilayah: ${editingRegion!!.displayName()}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val previewBgFg = regionColorsForIndex(selectedColorIndex)
                                val previewLabel = shortLabelInput.trim().ifBlank {
                                    RegionCatalog.suggestShortLabel(nameInput.ifBlank { "W?" })
                                }
                                Surface(
                                    color = previewBgFg.first,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = previewBgFg.second,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = previewLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = previewBgFg.second
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = {
                                    nameInput = it.take(60)
                                    formError = null
                                },
                                label = { Text("Nama Wilayah *") },
                                placeholder = { Text("Contoh: Wilayah 5, Kota Utara, Kecamatan Barat") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("region_name_input")
                            )

                            OutlinedTextField(
                                value = shortLabelInput,
                                onValueChange = {
                                    shortLabelInput = it.take(16)
                                    formError = null
                                },
                                label = { Text("Singkatan Lencana (Opsional)") },
                                placeholder = {
                                    Text(
                                        "Otomatis: ${RegionCatalog.suggestShortLabel(nameInput.ifBlank { "Wilayah 5" })}"
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("region_short_label_input")
                            )

                            OutlinedTextField(
                                value = descriptionInput,
                                onValueChange = { descriptionInput = it.take(200) },
                                label = { Text("Keterangan / Area Cakupan (Opsional)") },
                                placeholder = { Text("Misal: Area Pasar Baru & Kelurahan Timur") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("region_description_input")
                            )

                            Text(
                                text = "Pilih Warna Lencana Wilayah:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RegionColorPalette.forEachIndexed { idx, (bg, fg) ->
                                    val isSelected = selectedColorIndex == idx
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(bg)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) fg else fg.copy(alpha = 0.3f),
                                                shape = CircleShape
                                            )
                                            .clickable { selectedColorIndex = idx }
                                            .testTag("region_color_swatch_$idx")
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Warna dipilih",
                                                tint = fg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(fg)
                                            )
                                        }
                                    }
                                }
                            }

                            if (!formError.isNullOrBlank()) {
                                Text(
                                    text = formError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        showForm = false
                                        editingRegion = null
                                        formError = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Batal")
                                }
                                Button(
                                    onClick = {
                                        val cleanName = nameInput.trim()
                                        if (cleanName.isEmpty()) {
                                            formError = "Nama wilayah wajib diisi."
                                        } else {
                                            onSaveRegion(
                                                editingRegion,
                                                cleanName,
                                                shortLabelInput.trim(),
                                                descriptionInput.trim(),
                                                selectedColorIndex
                                            ) {
                                                showForm = false
                                                editingRegion = null
                                                nameInput = ""
                                                shortLabelInput = ""
                                                descriptionInput = ""
                                                formError = null
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(48.dp)
                                        .testTag("save_region_button")
                                ) {
                                    Text(if (editingRegion == null) "Simpan Wilayah" else "Simpan Perubahan")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Daftar Wilayah Aktif (${data.availableRegions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (data.availableRegions.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada wilayah. Tekan \"Tambah Wilayah Baru\" di atas untuk membuat wilayah pembagian data.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(data.availableRegions, key = { it.effectiveCode() }) { region ->
                            val code = region.effectiveCode()
                            val staffCount = data.regionStaffCounts[code] ?: 0
                            val custCount = data.regionCustomerCounts[code] ?: 0
                            val credCount = data.regionCreditCounts[code] ?: 0
                            val (bg, fg) = regionColorsForIndex(region.colorIndex)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(bg)
                                    ) {
                                        Text(
                                            text = region.displayShortLabel().take(4),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = region.displayName(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (region.description.isNotBlank()) {
                                            Text(
                                                text = region.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "$staffCount Akun • $custCount Pelanggan • $credCount Kontrak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { openEditForm(region) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("edit_region_${code.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit ${region.displayName()}"
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            deletingRegion = region
                                            deleteReassignTarget = RegionCatalog.UNASSIGNED_CODE
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_region_${code.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus ${region.displayName()}",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val deleteTarget = deletingRegion
    if (deleteTarget != null) {
        val code = deleteTarget.effectiveCode()
        val staffCount = data.regionStaffCounts[code] ?: 0
        val custCount = data.regionCustomerCounts[code] ?: 0
        val credCount = data.regionCreditCounts[code] ?: 0
        val prodCount = data.allWorkspaceProductsForSuperUser.count {
            RegionCatalog.normalizeCode(it.regionCode).equals(code, ignoreCase = true)
        }
        val totalAffected = staffCount + custCount + credCount + prodCount
        val otherRegions = data.availableRegions.filterNot {
            it.effectiveCode().equals(code, ignoreCase = true)
        }

        AlertDialog(
            onDismissRequest = { deletingRegion = null },
            title = { Text("Hapus ${deleteTarget.displayName()}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (totalAffected > 0) {
                            "Wilayah ini masih memiliki $staffCount akun staf, $custCount pelanggan, $credCount kontrak, dan $prodCount barang/paket. Pilih tujuan pemindahan akun & data tersebut sebelum menghapus:"
                        } else {
                            "Wilayah ini belum memiliki akun atau data terkait dan dapat dihapus langsung."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (totalAffected > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = deleteReassignTarget == RegionCatalog.UNASSIGNED_CODE,
                                onClick = { deleteReassignTarget = RegionCatalog.UNASSIGNED_CODE },
                                label = { Text("Belum Diatur") },
                                modifier = Modifier.testTag("delete_reassign_unassigned")
                            )
                            otherRegions.forEach { alt ->
                                val altCode = alt.effectiveCode()
                                FilterChip(
                                    selected = deleteReassignTarget.equals(altCode, ignoreCase = true),
                                    onClick = { deleteReassignTarget = altCode },
                                    label = { Text(alt.displayName()) },
                                    modifier = Modifier.testTag("delete_reassign_${altCode.lowercase()}")
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val regionToDelete = deleteTarget
                        val destination = deleteReassignTarget
                        deletingRegion = null
                        if (editingRegion?.effectiveCode()?.equals(code, ignoreCase = true) == true) {
                            editingRegion = null
                            showForm = false
                        }
                        onDeleteRegion(regionToDelete, destination) {}
                    },
                    modifier = Modifier.testTag("confirm_delete_region_button")
                ) {
                    Text("Hapus Wilayah")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRegion = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun RegionDataAssignmentDialog(
    data: LedgerWorkspaceData,
    onAssignData: (
        targetRegionCode: String,
        customerIds: List<String>,
        productIds: List<String>,
        creditIds: List<String>,
        includeLinkedCustomerData: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onOpenManageRegions: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pelanggan, 1 = Kontrak, 2 = Barang/Paket
    var sourceFilterRegionCode by remember { mutableStateOf<String?>(null) } // null = Semua, "" = Belum Diatur
    var targetRegionCode by remember(data.availableRegions) {
        mutableStateOf(
            data.availableRegions.firstOrNull()?.effectiveCode() ?: RegionCatalog.UNASSIGNED_CODE
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(220L)
            debouncedSearchQuery = InputSanitizer.sanitizeSearchQuery(searchQuery)
        }
    }
    var includeLinkedData by remember { mutableStateOf(true) }

    var selectedCustomerIds by remember { mutableStateOf(setOf<String>()) }
    var selectedCreditIds by remember { mutableStateOf(setOf<String>()) }
    var selectedProductIds by remember { mutableStateOf(setOf<String>()) }

    val allCustomers = data.allWorkspaceCustomersForSuperUser
    val allCredits = data.allWorkspaceCreditsForSuperUser
    val allProducts = data.allWorkspaceProductsForSuperUser

    val filteredCustomers = remember(allCustomers, sourceFilterRegionCode, debouncedSearchQuery) {
        allCustomers.filter { c ->
            val recCode = RegionCatalog.normalizeCode(c.regionCode)
            (sourceFilterRegionCode == null || recCode.equals(sourceFilterRegionCode, ignoreCase = true)) &&
                (debouncedSearchQuery.isBlank() ||
                    c.name.contains(debouncedSearchQuery, ignoreCase = true) ||
                    c.phone.contains(debouncedSearchQuery, ignoreCase = true) ||
                    c.address.contains(debouncedSearchQuery, ignoreCase = true))
        }
    }
    val filteredCredits = remember(allCredits, sourceFilterRegionCode, debouncedSearchQuery) {
        allCredits.filter { cr ->
            val recCode = RegionCatalog.normalizeCode(cr.regionCode)
            (sourceFilterRegionCode == null || recCode.equals(sourceFilterRegionCode, ignoreCase = true)) &&
                (debouncedSearchQuery.isBlank() ||
                    cr.customerName.contains(debouncedSearchQuery, ignoreCase = true) ||
                    cr.productName.contains(debouncedSearchQuery, ignoreCase = true))
        }
    }
    val filteredProducts = remember(allProducts, sourceFilterRegionCode, debouncedSearchQuery) {
        allProducts.filter { p ->
            val recCode = RegionCatalog.normalizeCode(p.regionCode)
            (sourceFilterRegionCode == null || recCode.equals(sourceFilterRegionCode, ignoreCase = true)) &&
                (debouncedSearchQuery.isBlank() ||
                    p.name.contains(debouncedSearchQuery, ignoreCase = true) ||
                    p.category.contains(debouncedSearchQuery, ignoreCase = true))
        }
    }

    val totalSelectedCount = selectedCustomerIds.size + selectedCreditIds.size + selectedProductIds.size
    val targetShortLabel = RegionCatalog.shortLabelForCode(data.availableRegions, targetRegionCode)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MonetPopupContainer(
            cornerRadiusDp = 22.dp,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bagi Data ke Wilayah",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Data di setiap wilayah terpisah penuh. User & Kolektor hanya melihat wilayahnya sendiri.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_region_assignment_dialog")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                // Target Wilayah Selection
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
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
                                text = "Tujuan Wilayah Pemindahan:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (onOpenManageRegions != null) {
                                TextButton(
                                    onClick = onOpenManageRegions,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Kelola Wilayah", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            data.availableRegions.forEach { reg ->
                                val code = reg.effectiveCode()
                                FilterChip(
                                    selected = targetRegionCode.equals(code, ignoreCase = true),
                                    onClick = { targetRegionCode = code },
                                    label = { Text(reg.displayName()) },
                                    modifier = Modifier.testTag("target_region_${code.lowercase()}")
                                )
                            }
                            FilterChip(
                                selected = targetRegionCode == RegionCatalog.UNASSIGNED_CODE,
                                onClick = { targetRegionCode = RegionCatalog.UNASSIGNED_CODE },
                                label = { Text("Belum Diatur") }
                            )
                        }
                    }
                }

                // Category tabs
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        if (isHutangMode) "Debitur (${selectedCustomerIds.size})" else "Pelanggan (${selectedCustomerIds.size})",
                        "Kontrak (${selectedCreditIds.size})",
                        if (isHutangMode) "Paket (${selectedProductIds.size})" else "Barang (${selectedProductIds.size})"
                    )
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                // Search & Source Filter
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = sourceFilterRegionCode == null,
                        onClick = { sourceFilterRegionCode = null },
                        label = { Text("Tampilkan Semua") }
                    )
                    FilterChip(
                        selected = sourceFilterRegionCode == RegionCatalog.UNASSIGNED_CODE,
                        onClick = { sourceFilterRegionCode = RegionCatalog.UNASSIGNED_CODE },
                        label = { Text("Belum Diatur") }
                    )
                    data.availableRegions.forEach { reg ->
                        val code = reg.effectiveCode()
                        FilterChip(
                            selected = sourceFilterRegionCode != null && sourceFilterRegionCode.equals(code, ignoreCase = true),
                            onClick = { sourceFilterRegionCode = code },
                            label = { Text(reg.displayShortLabel()) }
                        )
                    }
                }

                // Select All Visible + Auto-link toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            when (selectedTab) {
                                0 -> {
                                    val ids = filteredCustomers.map { it.id }.toSet()
                                    selectedCustomerIds = if (ids.all { it in selectedCustomerIds }) {
                                        selectedCustomerIds - ids
                                    } else {
                                        selectedCustomerIds + ids
                                    }
                                }
                                1 -> {
                                    val ids = filteredCredits.map { it.id }.toSet()
                                    selectedCreditIds = if (ids.all { it in selectedCreditIds }) {
                                        selectedCreditIds - ids
                                    } else {
                                        selectedCreditIds + ids
                                    }
                                }
                                else -> {
                                    val ids = filteredProducts.map { it.id }.toSet()
                                    selectedProductIds = if (ids.all { it in selectedProductIds }) {
                                        selectedProductIds - ids
                                    } else {
                                        selectedProductIds + ids
                                    }
                                }
                            }
                        }
                    ) {
                        Text("Pilih / Batal Semua Terlihat")
                    }
                    if (selectedTab == 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ikutkan kontrak",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = includeLinkedData,
                                onCheckedChange = { includeLinkedData = it }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // List items
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            if (filteredCustomers.isEmpty()) {
                                item {
                                    Text(
                                        text = "Tidak ada data pelanggan pada filter ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                }
                            } else {
                                items(filteredCustomers, key = { it.id }) { cust ->
                                    val checked = cust.id in selectedCustomerIds
                                    val ownerLabel = data.ownerNamesByAccountId[cust.ownerAccountId] ?: "Super User"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedCustomerIds = if (checked) {
                                                    selectedCustomerIds - cust.id
                                                } else {
                                                    selectedCustomerIds + cust.id
                                                }
                                            }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedCustomerIds = if (isChecked) {
                                                    selectedCustomerIds + cust.id
                                                } else {
                                                    selectedCustomerIds - cust.id
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cust.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${cust.phone.ifBlank { "-" }} • Pemilik: $ownerLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        RegionBadgeChip(
                                            regionCode = cust.regionCode,
                                            regions = data.availableRegions,
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (filteredCredits.isEmpty()) {
                                item {
                                    Text(
                                        text = "Tidak ada data kontrak pada filter ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                }
                            } else {
                                items(filteredCredits, key = { it.id }) { credit ->
                                    val checked = credit.id in selectedCreditIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedCreditIds = if (checked) {
                                                    selectedCreditIds - credit.id
                                                } else {
                                                    selectedCreditIds + credit.id
                                                }
                                            }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedCreditIds = if (isChecked) {
                                                    selectedCreditIds + credit.id
                                                } else {
                                                    selectedCreditIds - credit.id
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${credit.customerName} — ${credit.productName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Sisa: ${FormatUtils.formatRupiah(credit.remainingBalance)} • ${credit.statusEnum().labelId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        RegionBadgeChip(
                                            regionCode = credit.regionCode,
                                            regions = data.availableRegions,
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            if (filteredProducts.isEmpty()) {
                                item {
                                    Text(
                                        text = "Tidak ada data barang/paket pada filter ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                }
                            } else {
                                items(filteredProducts, key = { it.id }) { prod ->
                                    val checked = prod.id in selectedProductIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedProductIds = if (checked) {
                                                    selectedProductIds - prod.id
                                                } else {
                                                    selectedProductIds + prod.id
                                                }
                                            }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedProductIds = if (isChecked) {
                                                    selectedProductIds + prod.id
                                                } else {
                                                    selectedProductIds - prod.id
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = prod.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${prod.category} • ${FormatUtils.formatRupiah(prod.defaultCreditPrice)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        RegionBadgeChip(
                                            regionCode = prod.regionCode,
                                            regions = data.availableRegions,
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        enabled = totalSelectedCount > 0,
                        onClick = {
                            onAssignData(
                                targetRegionCode,
                                selectedCustomerIds.toList(),
                                selectedProductIds.toList(),
                                selectedCreditIds.toList(),
                                includeLinkedData
                            ) {
                                selectedCustomerIds = emptySet()
                                selectedCreditIds = emptySet()
                                selectedProductIds = emptySet()
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1.6f)
                            .height(48.dp)
                            .testTag("confirm_region_assignment_button")
                    ) {
                        Text("Pindah ($totalSelectedCount) ke $targetShortLabel")
                    }
                }
            }
        }
    }
}
