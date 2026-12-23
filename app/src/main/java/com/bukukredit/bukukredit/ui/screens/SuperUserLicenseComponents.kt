package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance

private val PRESET_LICENSE_DAYS = listOf(7, 14, 30, 90, 180, 365)

data class SuperUserApprovalConfig(
    val days: Int,
    val allowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.BOTH,
    val maxStaffAccounts: Int = 0,
    val canExportBackup: Boolean = true,
    val canUseCalculator: Boolean = true,
    val adminTag: String = "",
    val adminNotes: String = ""
)

/**
 * Clean, prominent active-period banner displayed on all non-master Google accounts
 * (every Google account other than saputragadel@gmail.com).
 */
@Composable
fun SuperUserActivePeriodBanner(
    license: SuperUserLicense,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    warningDays: Int = 3,
    onRenewClick: (() -> Unit)? = null
) {
    val now = System.currentTimeMillis()
    val isExpired = license.isExpired(now)
    val remainingDays = license.remainingDaysCeil(now)
    val safeWarningDays = warningDays.coerceIn(1, 30)
    val totalDays = license.durationDays.coerceAtLeast(remainingDays).coerceAtLeast(1)
    val progress = if (!license.active || isExpired) {
        0f
    } else {
        (remainingDays.toFloat() / totalDays.toFloat()).coerceIn(0.04f, 1f)
    }

    val (badgeText, tint, icon) = when {
        !license.active -> Triple("Nonaktif", LedgerTokens.OutflowRed, Icons.Rounded.Block)
        isExpired -> Triple("Waktu Habis", LedgerTokens.OutflowRed, Icons.Rounded.TimerOff)
        remainingDays <= safeWarningDays -> Triple("Sisa $remainingDays Hari", LedgerTokens.DueSoonAmber, Icons.Rounded.Schedule)
        else -> Triple("Sisa $remainingDays Hari", LedgerTokens.InflowGreen, Icons.Rounded.CheckCircle)
    }

    val appearance = LocalAppAppearance.current
    Surface(
        color = tint.copy(alpha = 0.10f),
        border = cardBorderForAppearance(appearance),
        shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("non_master_super_user_active_period_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 9.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Column {
                        Text(
                            text = "Masa Aktif Super User",
                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isExpired) {
                                "Berakhir: ${FormatUtils.formatDate(license.expiresAtMillis)}"
                            } else {
                                "Berlaku s/d ${FormatUtils.formatDate(license.expiresAtMillis)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = tint.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = tint,
                trackColor = tint.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            if (onRenewClick != null) {
                FilledTonalButton(
                    onClick = onRenewClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("banner_renew_super_user_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isExpired) "Perpanjang Sewa Sekarang" else "Perpanjang Sewa Super User",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Prominent notification card shown exclusively to Master Owner (saputragadel@gmail.com)
 * when there are pending Super User registration requests submitted from the first-time Google login form.
 */
@Composable
fun MasterSuperUserRequestNotificationCard(
    requests: List<SuperUserRegistrationRequest>,
    onApproveWithConfig: (SuperUserRegistrationRequest, SuperUserApprovalConfig) -> Unit,
    onRejectWithReason: (SuperUserRegistrationRequest, String) -> Unit,
    onOpenSuperAdminQueue: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (requests.isEmpty()) return

    val context = LocalContext.current
    var approveConfigTarget by remember { mutableStateOf<SuperUserRegistrationRequest?>(null) }
    var rejectTarget by remember { mutableStateOf<SuperUserRegistrationRequest?>(null) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = LedgerTokens.DueSoonAmber.copy(alpha = 0.11f)
        ),
        border = BorderStroke(1.2.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("master_super_user_request_notification_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = LedgerTokens.DueSoonAmber.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Pemberitahuan Daftar Super User",
                        tint = LedgerTokens.DueSoonAmber,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Super User Baru Aktif 7 Hari (${requests.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Otomatis aktif 7 hari kecuali Anda memblokir. Atur lisensi atau blokir langsung di bawah.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onOpenSuperAdminQueue != null) {
                    TextButton(
                        onClick = onOpenSuperAdminQueue,
                        modifier = Modifier.testTag("master_open_super_admin_requests_button")
                    ) {
                        Text("Kelola", fontWeight = FontWeight.Bold)
                    }
                }
            }

            requests.forEach { req ->
                val createdLabel = remember(req.createdAt) {
                    req.createdAt?.toDate()?.time?.takeIf { it > 0L }?.let { FormatUtils.formatDateTime(it) }.orEmpty()
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_super_user_request_item_${req.email}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.displayName.ifBlank { req.email },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = req.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Email", req.email))
                                            Toast.makeText(context, "Email disalin", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Salin email",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                if (createdLabel.isNotBlank()) {
                                    Text(
                                        text = "Daftar: $createdLabel • Otomatis Aktif 7 Hari",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LedgerTokens.InflowGreen
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = LedgerTokens.InflowGreen.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Aktif 7 Hr",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LedgerTokens.InflowGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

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
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = LedgerTokens.InflowGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "WA: ${req.whatsappNumber.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (req.whatsappNumber.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        val clean = req.whatsappNumber.filter { it.isDigit() }
                                        val wa = if (clean.startsWith("0")) "62${clean.drop(1)}" else clean
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa")))
                                        }
                                    }
                                ) {
                                    Text("Hubungi WA", style = MaterialTheme.typography.labelMedium, color = LedgerTokens.InflowGreen)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onApproveWithConfig(
                                        req,
                                        SuperUserApprovalConfig(days = req.requestedDays.coerceIn(7, 3650))
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LedgerTokens.InflowGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(46.dp)
                                    .testTag("approve_super_user_request_${req.email}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sahkan", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { approveConfigTarget = req },
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(46.dp)
                                    .testTag("configure_approve_super_user_request_${req.email}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Atur", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { rejectTarget = req },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(46.dp)
                                    .testTag("reject_super_user_request_${req.email}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Blokir", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    approveConfigTarget?.let { target ->
        ApproveSuperUserRequestDialog(
            request = target,
            onDismiss = { approveConfigTarget = null },
            onConfirm = { config ->
                approveConfigTarget = null
                onApproveWithConfig(target, config)
            }
        )
    }

    rejectTarget?.let { target ->
        RejectSuperUserRequestDialog(
            request = target,
            onDismiss = { rejectTarget = null },
            onConfirmReject = { reason ->
                rejectTarget = null
                onRejectWithReason(target, reason)
            }
        )
    }
}

/**
 * Dialog persetujuan lengkap bagi Super User Utama untuk mengatur masa aktif,
 * mode aplikasi (Kredit / Hutang / Keduanya), kuota staf, fitur, dan catatan sebelum mengaktifkan Super User baru.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApproveSuperUserRequestDialog(
    request: SuperUserRegistrationRequest,
    onDismiss: () -> Unit,
    onConfirm: (SuperUserApprovalConfig) -> Unit
) {
    var daysText by remember(request.id) { mutableStateOf(request.requestedDays.coerceIn(1, 3650).toString()) }
    var allowedMode by remember(request.id) { mutableStateOf(StaffAllowedAppMode.BOTH) }
    var maxStaffText by remember(request.id) { mutableStateOf("0") }
    var canExportBackup by remember(request.id) { mutableStateOf(true) }
    var canUseCalculator by remember(request.id) { mutableStateOf(true) }
    var adminTag by remember(request.id) { mutableStateOf("") }
    var adminNotes by remember(request.id) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedDays = daysText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                tint = LedgerTokens.InflowGreen
            )
        },
        title = {
            Text(
                text = "Setujui & Atur Lisensi Super User",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            val scrollState = rememberScrollState()
            BindScrollPerformanceGate(scrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = request.displayName.ifBlank { request.email },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = request.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "WA: ${request.whatsappNumber.ifBlank { "-" }} • Pengajuan: ${request.requestedDays} hari",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text("Masa Aktif Disetujui (Hari) *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PRESET_LICENSE_DAYS.forEach { d ->
                        FilterChip(
                            selected = parsedDays == d,
                            onClick = {
                                daysText = d.toString()
                                errorMsg = null
                            },
                            label = { Text("$d Hr") }
                        )
                    }
                }
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter(Char::isDigit).take(4); errorMsg = null },
                    label = { Text("Jumlah Hari Aktif (1 - 3650)") },
                    suffix = { Text("hari") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Mode Aplikasi yang Diizinkan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StaffAllowedAppMode.entries.forEach { mode ->
                        FilterChip(
                            selected = allowedMode == mode,
                            onClick = { allowedMode = mode },
                            label = { Text(mode.labelId) }
                        )
                    }
                }

                Text("Kuota Maksimal Akun Staf (0 = Tanpa Batas)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Tanpa Batas", 2 to "2 Staf", 5 to "5 Staf", 10 to "10 Staf").forEach { (quota, lbl) ->
                        FilterChip(
                            selected = (maxStaffText.toIntOrNull() ?: 0) == quota,
                            onClick = { maxStaffText = quota.toString() },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(
                    value = maxStaffText,
                    onValueChange = { maxStaffText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Maks. Staf (0 - 500)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Izinkan Backup & Export", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canExportBackup, onCheckedChange = { canExportBackup = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Izinkan Kalkulator Kredit", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = canUseCalculator, onCheckedChange = { canUseCalculator = it })
                }

                OutlinedTextField(
                    value = adminTag,
                    onValueChange = { adminTag = it.take(40) },
                    label = { Text("Label / Tag Admin (Opsional)") },
                    placeholder = { Text("Contoh: Cabang Baru / VIP / Trial") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = adminNotes,
                    onValueChange = { adminNotes = it.take(200) },
                    label = { Text("Catatan Admin (Opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = daysText.toIntOrNull() ?: 0
                    if (days !in 1..3650) {
                        errorMsg = "Jumlah hari harus antara 1 sampai 3650."
                        return@Button
                    }
                    val maxStaff = (maxStaffText.toIntOrNull() ?: 0).coerceIn(0, 500)
                    onConfirm(
                        SuperUserApprovalConfig(
                            days = days,
                            allowedAppMode = allowedMode,
                            maxStaffAccounts = maxStaff,
                            canExportBackup = canExportBackup,
                            canUseCalculator = canUseCalculator,
                            adminTag = adminTag.trim(),
                            adminNotes = adminNotes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LedgerTokens.InflowGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_approve_super_user_config_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Setujui & Aktifkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Dialog konfirmasi penolakan pendaftaran Super User oleh Super User Utama,
 * dilengkapi catatan alasan (tersimpan di Audit Log) dan pintasan kirim info via WhatsApp.
 */
@Composable
fun RejectSuperUserRequestDialog(
    request: SuperUserRegistrationRequest,
    onDismiss: () -> Unit,
    onConfirmReject: (reason: String) -> Unit
) {
    val context = LocalContext.current
    var reason by remember(request.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Tolak Pendaftaran Super User?", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tolak pengajuan Super User atas nama ${request.displayName} (${request.email})?",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(180) },
                    label = { Text("Catatan / Alasan Penolakan (Opsional)") },
                    placeholder = { Text("Contoh: Nomor WA belum terverifikasi") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (request.whatsappNumber.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val clean = request.whatsappNumber.filter { it.isDigit() }
                            val wa = if (clean.startsWith("0")) "62${clean.drop(1)}" else clean
                            val msg = buildString {
                                append("Halo ${request.displayName}, pendaftaran Super User BukuKredit untuk ${request.email} belum dapat disetujui.")
                                if (reason.isNotBlank()) append(" Catatan: ${reason.trim()}")
                            }
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa?text=${Uri.encode(msg)}"))
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kirim Info Penolakan via WhatsApp")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReject(reason.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_reject_super_user_button")
            ) {
                Text("Tolak Pendaftaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Inline full-card Super User Registration Form displayed automatically on first Google Sign-In
 * whenever the signed-in Google account is not yet registered in BukuKredit.
 * Automatically activates 7-day Super User access upon submission unless blocked by Master Owner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstTimeSuperUserRegistrationCard(
    googleEmail: String,
    defaultName: String,
    ownLatestRequest: SuperUserRegistrationRequest?,
    billingConfig: SuperUserBillingConfig?,
    onSubmit: (
        email: String,
        fullName: String,
        passwordPlain: String,
        whatsappNumber: String,
        storeName: String,
        businessType: String,
        businessLocation: String,
        fullAddress: String,
        additionalNotes: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onSwitchToLoginForm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reqStatus = ownLatestRequest?.statusEnum()
    val allowNewRegistrations = billingConfig?.allowNewRegistrations ?: true
    val masterWa = billingConfig?.whatsappContact?.trim().orEmpty()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f || isSystemInDarkTheme()
    val textPrimary = if (isDark) AuthWarmPalette.darkTextPrimary else AuthWarmPalette.lightTextPrimary
    val textSecondary = if (isDark) AuthWarmPalette.darkTextSecondary else AuthWarmPalette.lightTextSecondary
    val sectionGreen = if (isDark) Color(0xFF6EC07A) else AuthWarmPalette.emeraldPrimary
    val bannerBg = if (isDark) AuthWarmPalette.darkSageTint else Color(0xFFEAF1E7)
    val cardBg = if (isDark) AuthWarmPalette.darkCardSurface.copy(alpha = 0.92f) else AuthWarmPalette.lightCardSurface.copy(alpha = 0.94f)
    val fieldShape = RoundedCornerShape(16.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = sectionGreen,
        unfocusedBorderColor = if (isDark) AuthWarmPalette.fieldBorderDark else AuthWarmPalette.fieldBorderLight,
        focusedLabelColor = sectionGreen,
        unfocusedLabelColor = textSecondary,
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        focusedLeadingIconColor = sectionGreen,
        unfocusedLeadingIconColor = textSecondary
    )

    val initialNameParts = remember(ownLatestRequest?.displayName, defaultName, googleEmail) {
        val raw = ownLatestRequest?.displayName?.trim().orEmpty()
            .ifBlank { defaultName.trim() }
            .ifBlank { googleEmail.substringBefore("@") }
        if (" • " in raw) {
            raw.substringBefore(" • ").trim() to raw.substringAfter(" • ").trim()
        } else {
            raw to ""
        }
    }

    var fullName by remember(googleEmail, ownLatestRequest?.id) { mutableStateOf(initialNameParts.first) }
    var whatsapp by remember(googleEmail, ownLatestRequest?.id) { mutableStateOf(ownLatestRequest?.whatsappNumber.orEmpty()) }
    var storeName by remember(googleEmail, ownLatestRequest?.id) { mutableStateOf(initialNameParts.second) }
    var businessType by remember { mutableStateOf(SUPER_USER_BUSINESS_TYPES.first()) }
    var businessLocation by remember { mutableStateOf("") }
    var fullAddress by remember { mutableStateOf("") }
    var password by remember(googleEmail) { mutableStateOf("") }
    var confirmPassword by remember(googleEmail) { mutableStateOf("") }
    var additionalNotes by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    fun openMasterWhatsapp(extraText: String) {
        if (masterWa.isBlank()) return
        val clean = masterWa.filter { it.isDigit() }
        val wa = if (clean.startsWith("0")) "62${clean.drop(1)}" else clean
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa?text=${Uri.encode(extraText)}"))
            )
        }
    }

    Surface(
        color = cardBg,
        border = BorderStroke(1.2.dp, if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.82f)),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("first_time_super_user_registration_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Surface(
                color = bannerBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = sectionGreen,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = "Lengkapi data pendaftaran di bawah ini. Akun Super User langsung aktif otomatis selama ${StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS} hari setelah mendaftar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = textPrimary
                    )
                }
            }

            if (ownLatestRequest != null && reqStatus == SuperUserRequestStatus.REJECTED) {
                Surface(
                    color = LedgerTokens.OutflowRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LedgerTokens.OutflowRed.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("own_super_user_request_rejected_banner")
                ) {
                    Text(
                        text = "Akun ini diblokir oleh Super User Utama (${StaffAuthConstants.SUPER_USER_ID}). Hubungi admin utama untuk membuka kembali akses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTokens.OutflowRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!allowNewRegistrations) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pendaftaran Super User Baru Ditutup Sementara",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Silakan hubungi Super User Utama (${StaffAuthConstants.SUPER_USER_ID}) untuk pendaftaran manual akun Google Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (masterWa.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    openMasterWhatsapp("Halo Admin Utama BukuKredit, saya ingin mendaftarkan akun Google $googleEmail sebagai Super User.")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Hubungi Admin Utama (WA)")
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Identitas & Kontak",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionGreen
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(80); errorMsg = null },
                    label = { Text("Nama Lengkap *") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("first_time_reg_name_input")
                )

                OutlinedTextField(
                    value = googleEmail,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Email Google *") },
                    supportingText = { Text("Email Google aktif yang dipakai saat login", color = textSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("first_time_reg_email_input")
                )

                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it.take(25); errorMsg = null },
                    label = { Text("Nomor WhatsApp (WA) *") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("first_time_reg_wa_input")
                )

                Text(
                    text = "Informasi Usaha",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionGreen,
                    modifier = Modifier.padding(top = 4.dp)
                )

                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it.take(80); errorMsg = null },
                    label = { Text("Nama Usaha / Toko *") },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("first_time_reg_store_input")
                )

                Text(
                    text = "Bidang / Jenis Usaha",
                    style = MaterialTheme.typography.labelLarge,
                    color = textSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SUPER_USER_BUSINESS_TYPES.forEach { preset ->
                        val selected = businessType.equals(preset, ignoreCase = true)
                        Surface(
                            color = if (selected) {
                                if (isDark) AuthWarmPalette.darkChipSelected else AuthWarmPalette.lightChipSelected
                            } else Color.Transparent,
                            border = if (selected) null else BorderStroke(
                                1.dp,
                                if (isDark) AuthWarmPalette.fieldBorderDark else AuthWarmPalette.fieldBorderLight
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { businessType = preset; errorMsg = null }
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = businessType,
                    onValueChange = { businessType = it.take(60); errorMsg = null },
                    label = { Text("Jenis Usaha") },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = businessLocation,
                    onValueChange = { businessLocation = it.take(80); errorMsg = null },
                    label = { Text("Lokasi Usaha (Kota / Area) *") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fullAddress,
                    onValueChange = { fullAddress = it.take(180); errorMsg = null },
                    label = { Text("Alamat Lengkap *") },
                    leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                    minLines = 2,
                    maxLines = 3,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Keamanan Akun Super User",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = sectionGreen,
                    modifier = Modifier.padding(top = 4.dp)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = { Text("Sandi Super User *") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("first_time_reg_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; errorMsg = null },
                    label = { Text("Konfirmasi Sandi *") },
                    leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { confirmVisible = !confirmVisible }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = if (confirmVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (confirmVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                            )
                        }
                    },
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("first_time_reg_confirm_password_input")
                )

                OutlinedTextField(
                    value = additionalNotes,
                    onValueChange = { additionalNotes = it.take(140) },
                    label = { Text("Catatan Tambahan (Opsional)") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                    singleLine = true,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!successMsg.isNullOrBlank()) {
                    Surface(
                        color = bannerBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = successMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = sectionGreen,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val cleanEmail = googleEmail.trim().lowercase()
                        val cleanName = fullName.trim()
                        val cleanStore = storeName.trim()
                        val cleanWa = whatsapp.trim()
                        val cleanLoc = businessLocation.trim()
                        val cleanAddr = fullAddress.trim()
                        when {
                            !cleanEmail.contains("@") || cleanEmail.length < 5 ->
                                errorMsg = "Email Google aktif tidak valid."
                            cleanName.isEmpty() ->
                                errorMsg = "Nama lengkap wajib diisi."
                            cleanWa.filter(Char::isDigit).length < 8 ->
                                errorMsg = "Nomor WhatsApp aktif wajib diisi (minimal 8 digit)."
                            cleanStore.isEmpty() ->
                                errorMsg = "Nama usaha / toko wajib diisi."
                            cleanLoc.isEmpty() ->
                                errorMsg = "Lokasi usaha (Kota / Area) wajib diisi."
                            cleanAddr.isEmpty() ->
                                errorMsg = "Alamat lengkap wajib diisi."
                            password.length < 6 ->
                                errorMsg = "Sandi Super User minimal 6 karakter."
                            password != confirmPassword ->
                                errorMsg = "Konfirmasi sandi tidak cocok."
                            else -> {
                                isSubmitting = true
                                errorMsg = null
                                onSubmit(
                                    cleanEmail,
                                    cleanName,
                                    password,
                                    cleanWa,
                                    cleanStore,
                                    businessType.trim().ifBlank { "Kredit Barang" },
                                    cleanLoc,
                                    cleanAddr,
                                    additionalNotes.trim()
                                ) { ok, msg ->
                                    isSubmitting = false
                                    if (ok) successMsg = msg else errorMsg = msg
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthWarmPalette.emeraldPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("first_time_reg_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Mengaktifkan Akun 7 Hari...")
                    } else {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Daftar & Aktifkan 7 Hari", fontWeight = FontWeight.Bold)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            TextButton(
                onClick = onSwitchToLoginForm,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("first_time_switch_to_login_button")
            ) {
                Text("Sudah Punya Sandi? Buka Form Login Super User", color = sectionGreen)
            }
        }
    }
}

/**
 * Registration dialog accessible from the Login form allowing a signed-in Google account
 * to register as Super User (Email, Nama, Sandi, Hari, Nomer WA) and notify saputragadel@gmail.com.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterSuperUserDialog(
    googleEmail: String,
    defaultName: String,
    defaultDays: Int = 30,
    onDismiss: () -> Unit,
    onSubmit: (
        email: String,
        displayName: String,
        passwordPlain: String,
        requestedDays: Int,
        whatsappNumber: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    var email by remember(googleEmail) { mutableStateOf(googleEmail.trim()) }
    var displayName by remember(defaultName) { mutableStateOf(defaultName.trim()) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var daysText by remember(defaultDays) { mutableStateOf(defaultDays.coerceIn(1, 365).toString()) }
    var whatsapp by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedDays = daysText.toIntOrNull()?.coerceIn(1, 3650) ?: 0
    val isEmailLocked = googleEmail.isNotBlank()

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.PersonAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Daftar Super User",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Lengkapi data di bawah ini. Pemberitahuan pendaftaran akan dikirim langsung ke Admin Utama (${StaffAuthConstants.SUPER_USER_ID}) untuk disetujui.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { if (!isEmailLocked) { email = it; errorMsg = null } },
                    readOnly = isEmailLocked,
                    label = { Text("Email *") },
                    placeholder = { Text("emailanda@gmail.com") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_super_user_email_input")
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorMsg = null },
                    label = { Text("Nama *") },
                    placeholder = { Text("Nama lengkap atau nama usaha") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_super_user_name_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = { Text("Sandi *") },
                    placeholder = { Text("Minimal 4 karakter") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_super_user_password_input")
                )

                Text(
                    text = "Hari (Masa Aktif yang Diajukan) *",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PRESET_LICENSE_DAYS.forEach { preset ->
                        FilterChip(
                            selected = parsedDays == preset,
                            onClick = {
                                daysText = preset.toString()
                                errorMsg = null
                            },
                            label = { Text("$preset Hari") }
                        )
                    }
                }

                OutlinedTextField(
                    value = daysText,
                    onValueChange = { raw ->
                        daysText = raw.filter { it.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("Hari *") },
                    placeholder = { Text("Contoh: 30") },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                    suffix = { Text("hari") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_super_user_days_input")
                )

                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it; errorMsg = null },
                    label = { Text("Nomer WA *") },
                    placeholder = { Text("Contoh: 081234567890") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_super_user_wa_input")
                )

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val cleanEmail = email.trim().lowercase()
                    val cleanName = displayName.trim()
                    val cleanWa = whatsapp.trim()
                    val days = daysText.toIntOrNull() ?: 0
                    when {
                        !cleanEmail.contains("@") || cleanEmail.length < 5 ->
                            errorMsg = "Masukkan alamat email yang valid."
                        cleanName.isEmpty() ->
                            errorMsg = "Nama wajib diisi."
                        password.length < 4 ->
                            errorMsg = "Sandi minimal 4 karakter."
                        days !in 1..3650 ->
                            errorMsg = "Jumlah hari harus antara 1 sampai 3650 hari."
                        cleanWa.length < 8 ->
                            errorMsg = "Nomer WA wajib diisi (minimal 8 digit)."
                        else -> {
                            isSubmitting = true
                            errorMsg = null
                            onSubmit(cleanEmail, cleanName, password, days, cleanWa) { ok, msg ->
                                isSubmitting = false
                                if (ok) {
                                    onDismiss()
                                } else {
                                    errorMsg = msg
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("submit_register_super_user_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Kirim Pendaftaran")
            }
        },
        dismissButton = {
            OutlinedButton(
                enabled = !isSubmitting,
                onClick = onDismiss
            ) {
                Text("Batal")
            }
        }
    )
}
