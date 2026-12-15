package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TimerOff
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance

private val PRESET_LICENSE_DAYS = listOf(7, 14, 30, 90, 180, 365)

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
 * when there are pending Super User registration requests submitted from the login form.
 */
@Composable
fun MasterSuperUserRequestNotificationCard(
    requests: List<SuperUserRegistrationRequest>,
    onApprove: (SuperUserRegistrationRequest) -> Unit,
    onReject: (SuperUserRegistrationRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    if (requests.isEmpty()) return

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
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Pemberitahuan Daftar Super User",
                        tint = LedgerTokens.DueSoonAmber,
                        modifier = Modifier.padding(7.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pendaftaran Super User Baru (${requests.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Konfirmasi untuk menerima & menambahkan atau menolak akses.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            requests.forEach { req ->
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
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.displayName.ifBlank { req.email },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = req.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${req.requestedDays} Hari",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onApprove(req) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LedgerTokens.InflowGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(48.dp)
                                    .testTag("approve_super_user_request_${req.email}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Terima & Tambahkan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onReject(req) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(48.dp)
                                    .testTag("reject_super_user_request_${req.email}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tolak", maxLines = 1)
                            }
                        }
                    }
                }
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
