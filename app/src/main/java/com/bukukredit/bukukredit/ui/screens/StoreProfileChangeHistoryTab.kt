package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CustomerProfileChangeRequest
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProfileChangeRequestStatus
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

/**
 * Store operator view for reviewing immutable customer biodata change history.
 * Editing submitted change values is strictly forbidden; store operators can only
 * Approve (atomically updating portal account & KREDIT/HUTANG_PIUTANG customer records)
 * or Reject (leaving existing customer data untouched).
 */
@Composable
fun StoreProfileChangeHistoryTab(
    requests: List<CustomerProfileChangeRequest>,
    regions: List<RegionItem>,
    isBusy: Boolean,
    onApprove: (CustomerProfileChangeRequest) -> Unit,
    onReject: (CustomerProfileChangeRequest) -> Unit,
    onDelete: (CustomerProfileChangeRequest) -> Unit = {}
) {
    var statusFilter by remember { mutableIntStateOf(0) } // 0=Menunggu, 1=Semua, 2=Disetujui, 3=Tidak Disetujui

    val pendingCount = remember(requests) {
        requests.count { it.statusEnum() == ProfileChangeRequestStatus.PENDING }
    }
    val approvedCount = remember(requests) {
        requests.count { it.statusEnum() == ProfileChangeRequestStatus.APPROVED }
    }
    val rejectedCount = remember(requests) {
        requests.count { it.statusEnum() == ProfileChangeRequestStatus.REJECTED }
    }
    val filtered = remember(requests, statusFilter) {
        when (statusFilter) {
            0 -> requests.filter { it.statusEnum() == ProfileChangeRequestStatus.PENDING }
            2 -> requests.filter { it.statusEnum() == ProfileChangeRequestStatus.APPROVED }
            3 -> requests.filter { it.statusEnum() == ProfileChangeRequestStatus.REJECTED }
            else -> requests
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Riwayat perubahan biodata bersifat tetap (edit perubahan data tidak diizinkan). Pilih Setujui untuk langsung memperbarui data pelanggan Kredit & Hutang Piutang, atau Tidak Setujui.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == 0,
                    onClick = { statusFilter = 0 },
                    label = { Text("Menunggu ($pendingCount)") },
                    modifier = Modifier.testTag("store_profile_changes_filter_pending")
                )
                FilterChip(
                    selected = statusFilter == 1,
                    onClick = { statusFilter = 1 },
                    label = { Text("Semua (${requests.size})") },
                    modifier = Modifier.testTag("store_profile_changes_filter_all")
                )
                FilterChip(
                    selected = statusFilter == 2,
                    onClick = { statusFilter = 2 },
                    label = { Text("Disetujui ($approvedCount)") },
                    modifier = Modifier.testTag("store_profile_changes_filter_approved")
                )
                FilterChip(
                    selected = statusFilter == 3,
                    onClick = { statusFilter = 3 },
                    label = { Text("Ditolak ($rejectedCount)") },
                    modifier = Modifier.testTag("store_profile_changes_filter_rejected")
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyPortalInfoCard(
                    title = if (statusFilter == 0) "Tidak Ada Perubahan Biodata Menunggu" else "Belum Ada Riwayat Perubahan Biodata",
                    subtitle = "Setiap perubahan biodata dari Mode Pelanggan akan tercatat otomatis di sini untuk disetujui atau tidak disetujui."
                )
            }
        } else {
            items(filtered, key = { it.id }) { req ->
                StoreProfileChangeRequestCard(
                    request = req,
                    regions = regions,
                    isBusy = isBusy,
                    onApprove = { onApprove(req) },
                    onReject = { onReject(req) },
                    onDelete = { onDelete(req) }
                )
            }
        }
    }
}

@Composable
private fun StoreProfileChangeRequestCard(
    request: CustomerProfileChangeRequest,
    regions: List<RegionItem>,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    val status = request.statusEnum()
    val effectiveRegions = remember(regions) { regions.ifEmpty { RegionCatalog.defaultRegions } }
    val submittedAtMillis = request.createdAt?.toDate()?.time ?: 0L
    val oldRegionLabel = remember(request.oldRegionCode, effectiveRegions) {
        if (request.oldRegionCode.isBlank()) "-"
        else RegionCatalog.labelForCode(effectiveRegions, request.oldRegionCode)
    }
    val newRegionLabel = remember(request.newRegionCode, effectiveRegions) {
        RegionCatalog.labelForCode(effectiveRegions, request.newRegionCode)
    }

    val statusColor = when (status) {
        ProfileChangeRequestStatus.PENDING -> LedgerTokens.DueSoonAmber
        ProfileChangeRequestStatus.APPROVED -> LedgerTokens.InflowGreen
        ProfileChangeRequestStatus.REJECTED -> LedgerTokens.OutflowRed
        ProfileChangeRequestStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = if (status == ProfileChangeRequestStatus.PENDING) 1.5.dp else 1.dp,
            color = if (status == ProfileChangeRequestStatus.PENDING) LedgerTokens.DueSoonAmber.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("store_profile_change_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.oldName.ifBlank { request.newName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(request.customerEmail)
                            if (submittedAtMillis > 0L) {
                                append(" • ")
                                append(FormatUtils.formatDate(submittedAtMillis))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = status.labelId,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (request.changeSummary.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Bagian diubah: ${request.changeSummary}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider()

            // Field-by-field immutable diff (Lama -> Baru)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ProfileDiffLine("Nama Lengkap", request.oldName, request.newName)
                ProfileDiffLine("NIK / KTP", request.oldKtpNumber, request.newKtpNumber)
                ProfileDiffLine("No. HP / WA", request.oldPhone, request.newPhone)
                ProfileDiffLine("Alamat", request.oldAddress, request.newAddress)
                ProfileDiffLine(
                    "Wilayah",
                    oldRegionLabel,
                    newRegionLabel,
                    forceChanged = !request.oldRegionCode.equals(request.newRegionCode, ignoreCase = true)
                )
                ProfileDiffLine("Pekerjaan / Ket.", request.oldNotes, request.newNotes)
            }

            // KYC thumbnails preview when KYC changed or on pending review
            if (request.oldFacePhotoChanged || request.oldKtpPhotoChanged || request.oldSignatureChanged) {
                HorizontalDivider()
                Text(
                    text = "Pembaruan Berkas Verifikasi (KYC):",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (request.oldFacePhotoChanged) {
                        KycChangePreviewThumb(
                            label = "Foto Wajah Baru",
                            base64 = request.newFacePhotoBase64,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (request.oldKtpPhotoChanged) {
                        KycChangePreviewThumb(
                            label = "Foto KTP Baru",
                            base64 = request.newKtpPhotoBase64,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (request.oldSignatureChanged) {
                        KycChangePreviewThumb(
                            label = "TTD Baru",
                            base64 = request.newSignatureBase64,
                            isSignature = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (request.reviewNote.isNotBlank() || request.reviewedByName.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val reviewerLine = buildString {
                            if (request.reviewedByName.isNotBlank()) append("Diproses oleh ${request.reviewedByName}")
                            if (request.reviewedAtMillis > 0L) {
                                if (isNotEmpty()) append(" • ")
                                append(FormatUtils.formatDate(request.reviewedAtMillis))
                            }
                        }
                        if (reviewerLine.isNotBlank()) {
                            Text(
                                text = reviewerLine,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                        }
                        if (request.reviewNote.isNotBlank()) {
                            Text(
                                text = request.reviewNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (status == ProfileChangeRequestStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("store_profile_change_reject_${request.id}")
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tidak Setujui", maxLines = 1)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("store_profile_change_approve_${request.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Setujui & Update", maxLines = 1)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("store_profile_change_delete_${request.id}")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus riwayat biodata", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus Riwayat")
                }
            }
        }
    }
}

@Composable
internal fun ProfileDiffLine(
    label: String,
    oldValue: String,
    newValue: String,
    forceChanged: Boolean? = null
) {
    val changed = forceChanged ?: (oldValue.trim() != newValue.trim())
    val safeOld = oldValue.ifBlank { "-" }
    val safeNew = newValue.ifBlank { "-" }

    Surface(
        color = if (changed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (changed) 8.dp else 2.dp,
                vertical = if (changed) 5.dp else 2.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (changed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (changed) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "DIUBAH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            if (changed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = safeOld,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = safeNew,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(
                    text = safeNew,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun KycChangePreviewThumb(
    label: String,
    base64: String,
    modifier: Modifier = Modifier,
    isSignature: Boolean = false
) {
    val bmp = rememberDecodedImageBitmap(base64)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = label,
                    contentScale = if (isSignature) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSignature) Color.White else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
