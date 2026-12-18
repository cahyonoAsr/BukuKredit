package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import android.widget.Toast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.util.CustomerPaymentCodeUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

data class StructuredAddress(
    val rt: String = "",
    val rw: String = "",
    val desa: String = "",
    val kec: String = "",
    val kab: String = ""
) {
    fun hasStructuredParts(): Boolean =
        rt.isNotBlank() || rw.isNotBlank() || kec.isNotBlank() || kab.isNotBlank()

    fun formatFullAddress(): String {
        val cleanRt = rt.trim().replace(Regex("^(?i)rt\\.?\\s*"), "")
        val cleanRw = rw.trim().replace(Regex("^(?i)rw\\.?\\s*"), "")
        val cleanDesa = desa.trim().replace(Regex("^(?i)(desa|kelurahan|kel\\.?)\\s+"), "")
        val cleanKec = kec.trim().replace(Regex("^(?i)(kecamatan|kec\\.?)\\s+"), "")
        val cleanKab = kab.trim().replace(Regex("^(?i)(kabupaten|kab\\.?)\\s+"), "")

        val parts = buildList {
            when {
                cleanRt.isNotBlank() && cleanRw.isNotBlank() -> add("RT $cleanRt/RW $cleanRw")
                cleanRt.isNotBlank() -> add("RT $cleanRt")
                cleanRw.isNotBlank() -> add("RW $cleanRw")
            }
            if (cleanDesa.isNotBlank()) add("Desa $cleanDesa")
            if (cleanKec.isNotBlank()) add("Kec. $cleanKec")
            if (cleanKab.isNotBlank()) {
                val hasKotaPrefix = cleanKab.startsWith("Kota ", ignoreCase = true)
                add(if (hasKotaPrefix) cleanKab else "Kab. $cleanKab")
            }
        }
        return parts.joinToString(", ")
    }

    companion object {
        private val RT_REGEX = Regex("(?i)\\bRT\\.?\\s*(\\d{1,4})\\b")
        private val RW_REGEX = Regex("(?i)\\bRW\\.?\\s*(\\d{1,4})\\b")
        private val DESA_REGEX = Regex("(?i)\\b(?:Desa|Kelurahan|Kel\\.?)\\s+([^,\\n]+)")
        private val KEC_REGEX = Regex("(?i)\\b(?:Kecamatan|Kec\\.?)\\s+([^,\\n]+)")
        private val KAB_REGEX = Regex("(?i)\\b(?:Kabupaten|Kab\\.?)\\s+([^,\\n]+)")
        private val KOTA_REGEX = Regex("(?i)\\b(Kota\\s+[^,\\n]+)")

        fun parse(raw: String): StructuredAddress {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return StructuredAddress()

            val rt = RT_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val rw = RW_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val desa = DESA_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val kec = KEC_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val kab = KAB_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
                ?: KOTA_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()

            return if (rt.isEmpty() && rw.isEmpty() && desa.isEmpty() && kec.isEmpty() && kab.isEmpty()) {
                StructuredAddress(desa = trimmed)
            } else {
                StructuredAddress(rt = rt, rw = rw, desa = desa, kec = kec, kab = kab)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerFullDetailDialog(
    customer: Customer,
    isHutangMode: Boolean,
    activeCreditsCount: Int,
    paidOffCreditsCount: Int,
    totalRemainingBalance: Long,
    ownerLabel: String?,
    workspaceId: String = "",
    canUseMidtrans: Boolean = false,
    availableRegions: List<RegionItem>,
    canEdit: Boolean,
    canDelete: Boolean,
    canCreateCredit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onStartCredit: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val faceBmp = rememberDecodedImageBitmap(customer.facePhotoBase64)
    val ktpBmp = rememberDecodedImageBitmap(customer.ktpPhotoBase64)
    val sigBmp = rememberDecodedImageBitmap(customer.signatureBase64)
    val isolatedPayCode = remember(workspaceId, customer.id, customer.paymentCode, isHutangMode) {
        val mode = if (isHutangMode) AppOperatingMode.HUTANG_PIUTANG else AppOperatingMode.KREDIT
        CustomerPaymentCodeUtils.resolveCustomerPaymentCode(
            workspaceId = workspaceId.ifBlank { customer.userId },
            customerId = customer.id,
            appMode = mode,
            existingCode = customer.paymentCode
        )
    }
    val fixedVaNumber = remember(workspaceId, customer.id, customer.fixedVaNumber, isHutangMode) {
        val mode = if (isHutangMode) AppOperatingMode.HUTANG_PIUTANG else AppOperatingMode.KREDIT
        CustomerPaymentCodeUtils.resolveCustomerFixedVaNumber(
            workspaceId = workspaceId.ifBlank { customer.userId },
            customerId = customer.id,
            appMode = mode,
            existingFixedVa = customer.fixedVaNumber
        )
    }
    val fixedQrPayload = remember(workspaceId, customer.id, isolatedPayCode, fixedVaNumber, customer.name, customer.fixedQrPayload, isHutangMode) {
        val mode = if (isHutangMode) AppOperatingMode.HUTANG_PIUTANG else AppOperatingMode.KREDIT
        CustomerPaymentCodeUtils.resolveCustomerFixedQrPayload(
            workspaceId = workspaceId.ifBlank { customer.userId },
            customerId = customer.id,
            appMode = mode,
            existingPaymentCode = isolatedPayCode,
            existingFixedVa = fixedVaNumber,
            customerName = customer.name,
            existingFixedQr = customer.fixedQrPayload
        )
    }
    val fixedQrBitmap = remember(fixedQrPayload) {
        CustomerPaymentCodeUtils.generateQrImageBitmap(fixedQrPayload, 440)
    }

    var zoomPreview by remember { mutableStateOf<Triple<String, ImageBitmap, Boolean>?>(null) }

    val regionLabel = remember(customer.regionCode, availableRegions) {
        if (RegionCatalog.isAssigned(customer.regionCode)) {
            RegionCatalog.labelForCode(availableRegions, customer.regionCode)
        } else {
            "Belum diatur / Umum"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomerAvatarThumb(
                    name = customer.name,
                    facePhotoBase64 = customer.facePhotoBase64,
                    onClick = if (faceBmp != null) {
                        { zoomPreview = Triple("Foto Wajah • ${customer.name}", faceBmp, false) }
                    } else null
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHutangMode) "Detail Lengkap Debitur" else "Detail Lengkap Pelanggan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customer_detail_close_icon_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup detail pelanggan"
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status & Metadata Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {

                    if (RegionCatalog.isAssigned(customer.regionCode)) {
                        RegionBadgeChip(
                            regionCode = customer.regionCode,
                            regions = availableRegions,
                            compact = false
                        )
                    }

                    if (!ownerLabel.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Milik: $ownerLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Surface(
                        color = if (customer.hasCompleteKyc()) {
                            LedgerTokens.InflowGreen.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (customer.hasCompleteKyc()) Icons.Rounded.CheckCircle else Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = if (customer.hasCompleteKyc()) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Berkas ${customer.kycCount()}/3",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (customer.hasCompleteKyc()) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Ringkasan Kontrak Kredit / Hutang
                if (activeCreditsCount > 0 || paidOffCreditsCount > 0 || totalRemainingBalance > 0L) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isHutangMode) "Ringkasan Hutang Piutang" else "Ringkasan Kredit",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isHutangMode) "Aktif: $activeCreditsCount • Lunas: $paidOffCreditsCount"
                                    else "Aktif: $activeCreditsCount • Lunas: $paidOffCreditsCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (totalRemainingBalance > 0L) {
                                Text(
                                    text = "Total Sisa Tagihan: ${FormatUtils.formatRupiah(totalRemainingBalance)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Biodata & Kontak Lengkap
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Informasi Identitas & Kontak",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        DetailInfoRow(
                            icon = Icons.Rounded.Badge,
                            label = "No. KTP (NIK)",
                            value = customer.ktpNumber.ifBlank { "Belum diisi" },
                            isMonospace = customer.ktpNumber.isNotBlank()
                        )
                        DetailInfoRow(
                            icon = Icons.Rounded.Phone,
                            label = "No. HP / WhatsApp",
                            value = customer.phone.ifBlank { "Belum diisi" },
                            isMonospace = customer.phone.isNotBlank()
                        )
                        val parsedAddress = remember(customer.address) {
                            StructuredAddress.parse(customer.address)
                        }
                        if (parsedAddress.hasStructuredParts()) {
                            val addressLines = buildList {
                                val rtRw = listOfNotNull(
                                    parsedAddress.rt.takeIf { it.isNotBlank() }?.let { "RT $it" },
                                    parsedAddress.rw.takeIf { it.isNotBlank() }?.let { "RW $it" }
                                ).joinToString(" / ")
                                if (rtRw.isNotBlank()) add(rtRw)
                                if (parsedAddress.desa.isNotBlank()) add("Desa: ${parsedAddress.desa}")
                                if (parsedAddress.kec.isNotBlank()) add("Kec: ${parsedAddress.kec}")
                                if (parsedAddress.kab.isNotBlank()) add("Kab: ${parsedAddress.kab}")
                            }.joinToString("\n")
                            DetailInfoRow(
                                icon = Icons.Rounded.LocationOn,
                                label = "Alamat Lengkap",
                                value = addressLines.ifBlank { customer.address.ifBlank { "Belum diisi" } }
                            )
                        } else {
                            DetailInfoRow(
                                icon = Icons.Rounded.LocationOn,
                                label = "Alamat Lengkap",
                                value = customer.address.ifBlank { "Belum diisi" }
                            )
                        }
                        DetailInfoRow(
                            icon = Icons.Rounded.Public,
                            label = "Wilayah",
                            value = regionLabel
                        )
                        if (customer.notes.isNotBlank()) {
                            DetailInfoRow(
                                icon = Icons.Rounded.Notes,
                                label = "Catatan / Pekerjaan",
                                value = customer.notes
                            )
                        }
                    }
                }

                // Kode Bayar, VA Tetap & QR Tetap Pelanggan (Khusus akun Super User Utama beserta User & Kolektor terkait)
                if (canUseMidtrans) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kode Bayar Khusus Pelanggan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = isolatedPayCode,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("customer_detail_payment_code")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(isolatedPayCode))
                                        Toast.makeText(
                                            context,
                                            "Kode bayar $isolatedPayCode disalin",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("copy_customer_payment_code_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Salin kode bayar pelanggan",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            val hasRealVa = CustomerPaymentCodeUtils.hasRealMidtransVa(fixedVaNumber)
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (hasRealVa) "Nomor Virtual Account Tetap (Midtrans)" else "Nomor Virtual Account Midtrans",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (hasRealVa) fixedVaNumber else "Otomatis terkunci saat tagihan VA pertama dibuat",
                                            fontFamily = if (hasRealVa) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                            fontWeight = if (hasRealVa) FontWeight.Bold else FontWeight.Normal,
                                            style = if (hasRealVa) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                                            color = if (hasRealVa) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("customer_detail_fixed_va")
                                        )
                                    }
                                    if (hasRealVa) {
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(fixedVaNumber))
                                                Toast.makeText(
                                                    context,
                                                    "Nomor VA tetap $fixedVaNumber disalin",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("copy_customer_fixed_va_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Salin nomor VA tetap pelanggan",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            if (fixedQrBitmap != null) {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Image(
                                        bitmap = fixedQrBitmap,
                                        contentDescription = "QR Identitas Pelanggan ${customer.name}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(160.dp)
                                            .padding(8.dp)
                                            .testTag("customer_detail_fixed_qr_bitmap")
                                    )
                                }
                            }

                            Text(
                                text = "Kode & VA Midtrans tetap khusus ${customer.name}. Untuk QRIS scan bayar bank/e-wallet, buat melalui dialog Bayar Cicilan.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Berkas Verifikasi (KYC)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Berkas Verifikasi (Ketuk foto untuk perbesar)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        DetailMediaPreviewBlock(
                            label = "Foto Wajah",
                            bitmap = faceBmp,
                            emptyText = "Foto wajah belum diunggah",
                            heightDp = 160,
                            onZoom = faceBmp?.let { bmp ->
                                { zoomPreview = Triple("Foto Wajah • ${customer.name}", bmp, false) }
                            }
                        )
                        DetailMediaPreviewBlock(
                            label = "Foto KTP",
                            bitmap = ktpBmp,
                            emptyText = "Foto KTP belum diunggah",
                            heightDp = 160,
                            onZoom = ktpBmp?.let { bmp ->
                                { zoomPreview = Triple("Foto KTP • ${customer.name}", bmp, false) }
                            }
                        )
                        DetailMediaPreviewBlock(
                            label = "Tanda Tangan",
                            bitmap = sigBmp,
                            emptyText = "Tanda tangan belum diisi",
                            heightDp = 110,
                            whiteBackground = true,
                            onZoom = sigBmp?.let { bmp ->
                                { zoomPreview = Triple("Tanda Tangan • ${customer.name}", bmp, true) }
                            }
                        )
                    }
                }

                // Aksi Cepat
                if (canCreateCredit) {
                    FilledTonalButton(
                        onClick = onStartCredit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("customer_detail_start_credit_button")
                    ) {
                        Icon(
                            imageVector = if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isHutangMode) "Catat Hutang Baru" else "Buat Cicilan Baru")
                    }
                }
            }
        },
        confirmButton = {
            if (canEdit || canDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canDelete) {
                        Button(
                            onClick = onRequestDelete,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("customer_detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hapus")
                        }
                    }
                    if (canEdit) {
                        Button(
                            onClick = onEdit,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("customer_detail_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                    }
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("customer_detail_close_button")
                ) {
                    Text("Tutup")
                }
            }
        }
    )

    zoomPreview?.let { (title, bitmap, whiteBg) ->
        FullScreenImagePreviewDialog(
            title = title,
            bitmap = bitmap,
            whiteBackground = whiteBg,
            onDismiss = { zoomPreview = null }
        )
    }
}

@Composable
fun ProductFullDetailDialog(
    product: ProductItem,
    isHutangMode: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    canCreateCredit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onStartCredit: () -> Unit
) {
    val productBmp = rememberDecodedImageBitmap(product.photoBase64)
    var zoomPreview by remember { mutableStateOf(false) }
    val pctLabel = remember(product.creditMarginPercent) {
        CalculatorRatePreferences.formatRateNumber(product.creditMarginPercent)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHutangMode) "Detail Lengkap Paket Pinjaman" else "Detail Lengkap Barang",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("product_detail_close_icon_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup detail barang"
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailMediaPreviewBlock(
                    label = if (isHutangMode) "Foto Paket" else "Foto Barang",
                    bitmap = productBmp,
                    emptyText = if (isHutangMode) "Belum ada foto paket" else "Belum ada foto barang",
                    heightDp = 170,
                    onZoom = productBmp?.let { { zoomPreview = true } }
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailInfoRow(
                            icon = if (isHutangMode) Icons.Rounded.WorkOutline else Icons.Rounded.Inventory2,
                            label = "Kategori",
                            value = product.category.ifBlank { if (isHutangMode) "Bulanan" else "Umum" }
                        )
                        DetailInfoRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = if (isHutangMode) "Pokok Pinjaman" else "Harga Modal / Tunai",
                            value = FormatUtils.formatRupiah(product.cashPrice),
                            isMonospace = true
                        )
                        DetailInfoRow(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            label = if (isHutangMode) "Total Pengembalian (+$pctLabel%)" else "Harga Kredit (+$pctLabel%)",
                            value = FormatUtils.formatRupiah(product.defaultCreditPrice),
                            isMonospace = true
                        )
                        DetailInfoRow(
                            icon = Icons.Rounded.Inventory2,
                            label = if (isHutangMode) "Kuota Tersedia" else "Stok Tersedia",
                            value = if (isHutangMode) "${product.stock} paket" else "${product.stock} unit",
                            isMonospace = true
                        )
                    }
                }

                if (canCreateCredit) {
                    FilledTonalButton(
                        onClick = onStartCredit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("product_detail_start_credit_button")
                    ) {
                        Icon(
                            imageVector = if (isHutangMode) Icons.Rounded.AccountBalanceWallet else Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isHutangMode) "Gunakan Paket Pinjaman Ini" else "Kreditkan Barang Ini")
                }
            }
        }
        },
        confirmButton = {
            if (canEdit || canDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canDelete) {
                        Button(
                            onClick = onRequestDelete,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("product_detail_delete_button")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hapus")
                        }
                    }
                    if (canEdit) {
                        Button(
                            onClick = onEdit,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("product_detail_edit_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                    }
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("product_detail_close_button")
                ) {
                    Text("Tutup")
                }
            }
        }
    )

    if (zoomPreview && productBmp != null) {
        FullScreenImagePreviewDialog(
            title = product.name,
            bitmap = productBmp,
            whiteBackground = false,
            onDismiss = { zoomPreview = false }
        )
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    isMonospace: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = if (isMonospace) JetBrainsMonoFontFamily else null,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DetailMediaPreviewBlock(
    label: String,
    bitmap: ImageBitmap?,
    emptyText: String,
    heightDp: Int,
    whiteBackground: Boolean = false,
    onZoom: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                contentScale = if (whiteBackground) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (whiteBackground) Color.White else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .then(if (onZoom != null) Modifier.clickable(onClick = onZoom) else Modifier)
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun FullScreenImagePreviewDialog(
    title: String,
    bitmap: ImageBitmap,
    whiteBackground: Boolean,
    onDismiss: () -> Unit
) {
    val isScreenSecure = LocalScreenSecurityEnabled.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
        )
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        Surface(
            color = Color.Black.copy(alpha = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_fullscreen_image_preview")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup pratinjau gambar",
                            tint = Color.White
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (whiteBackground) Color.White else Color.Transparent)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
