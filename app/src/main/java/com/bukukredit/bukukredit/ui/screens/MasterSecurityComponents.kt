package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.BiometricAuthHelper
import com.bukukredit.bukukredit.service.BiometricAvailability
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.bukukredit.bukukredit.util.PasswordStrengthLevel

/**
 * Entry Card shown ONLY to Master Super User in SettingsScreen.
 */
@Composable
fun MasterSecuritySummaryCard(
    securityPrefs: MasterSecurityPreferences,
    onOpenSecurityCenter: () -> Unit
) {
    val score = securityPrefs.securityScorePercent()
    val scoreColor = when {
        score >= 80 -> LedgerTokens.InflowGreen
        score >= 55 -> LedgerTokens.DueSoonAmber
        else -> LedgerTokens.OutflowRed
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("master_security_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = scoreColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Keamanan Super User Utama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Enkripsi PBKDF2, PIN 6 Digit, Anti Brute-Force & Audit Log",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = scoreColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "$score%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { score / 100f },
                color = scoreColor,
                trackColor = scoreColor.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Text(
                text = buildString {
                    append(if (securityPrefs.hasCustomMasterPassword) "Sandi Kustom PBKDF2 Aktif" else "Sandi Belum Diatur")
                    append(" • ")
                    append(if (securityPrefs.pinEnabled) "PIN Vault Aktif" else "PIN Belum Aktif")
                    append(" • ")
                    append(if (securityPrefs.screenSecurityFlagEnabled) "Anti-Screenshot Aktif" else "Layar Normal")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onOpenSecurityCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_master_security_center_button")
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kelola Keamanan & Audit Log")
            }
        }
    }
}

/**
 * Comprehensive Security Control Center for Master Super User.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasterSecuritySettingsDialog(
    securityPrefs: MasterSecurityPreferences,
    onDismiss: () -> Unit,
    onChangeMasterPassword: (currentPass: String, newPass: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onConfigureMasterPin: (enable: Boolean, newPin: String?, onResult: (Boolean, String) -> Unit) -> Unit,
    onUpdateSecurityToggles: (
        requirePinForSensitive: Boolean,
        autoLockMinutes: Int,
        screenSecurityFlag: Boolean
    ) -> Unit,
    onClearAuditLog: () -> Unit
) {
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var passFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val strength = remember(newPass) { MasterSecurityManager.evaluatePasswordStrength(newPass) }
    val auditEntries = remember(securityPrefs.auditLogJson) { securityPrefs.parsedAuditLog() }
    val score = securityPrefs.securityScorePercent()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pusat Keamanan Super User Utama")
            }
        },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status & Brute-Force Summary
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Skor Proteksi Akun: $score% • Anti Brute-Force Aktif",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Otomatis mengunci login sementara setelah ${MasterSecurityManager.MAX_FAILED_ATTEMPTS}x percobaan sandi salah berturut-turut (durasi meningkat progresif).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1. Change Master Password (PBKDF2-SHA256)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ubah Sandi Super User Utama (PBKDF2)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it; passFeedback = null },
                    label = { Text("Sandi Saat Ini") },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPasswords = !showPasswords }) {
                            Icon(
                                if (showPasswords) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan sandi"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("master_sec_current_password_input")
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it; passFeedback = null },
                    label = { Text("Sandi Baru (Min. 8 karakter)") },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("master_sec_new_password_input")
                )

                if (newPass.isNotEmpty()) {
                    val strColor = when (strength.level) {
                        PasswordStrengthLevel.WEAK -> LedgerTokens.OutflowRed
                        PasswordStrengthLevel.MEDIUM -> LedgerTokens.DueSoonAmber
                        PasswordStrengthLevel.STRONG, PasswordStrengthLevel.VERY_STRONG -> LedgerTokens.InflowGreen
                    }
                    LinearProgressIndicator(
                        progress = { strength.score / 100f },
                        color = strColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = "Kekuatan: ${strength.level.labelId} (${strength.score}%) — ${strength.advice}",
                        style = MaterialTheme.typography.labelSmall,
                        color = strColor
                    )
                }

                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; passFeedback = null },
                    label = { Text("Konfirmasi Sandi Baru") },
                    visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("master_sec_confirm_password_input")
                )

                passFeedback?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (newPass.length < 8) {
                            passFeedback = false to "Sandi baru minimal 8 karakter."
                        } else if (newPass != confirmPass) {
                            passFeedback = false to "Konfirmasi sandi baru tidak cocok."
                        } else {
                            onChangeMasterPassword(currentPass, newPass) { ok, msg ->
                                passFeedback = ok to msg
                                if (ok) {
                                    currentPass = ""
                                    newPass = ""
                                    confirmPass = ""
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("master_sec_save_password_button")
                ) {
                    Text("Perbarui Sandi Utama")
                }

                HorizontalDivider()

                // 2. 6-Digit Vault PIN Lock
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PIN Brankas 6 Digit & Kunci Otomatis", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = if (securityPrefs.pinEnabled) {
                        "Status: PIN 6 Digit AKTIF melindungi aksi sensitif & kunci layar otomatis."
                    } else {
                        "Status: PIN 6 Digit belum aktif. Masukkan 6 angka di bawah untuk mengaktifkan."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (securityPrefs.pinEnabled) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            pinInput = raw.filter { it.isDigit() }.take(6)
                            pinFeedback = null
                        },
                        label = { Text(if (securityPrefs.pinEnabled) "PIN Baru (6 Digit)" else "PIN 6 Digit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("master_sec_pin_input")
                    )
                    OutlinedTextField(
                        value = pinConfirm,
                        onValueChange = { raw ->
                            pinConfirm = raw.filter { it.isDigit() }.take(6)
                            pinFeedback = null
                        },
                        label = { Text("Ulangi PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("master_sec_pin_confirm_input")
                    )
                }

                pinFeedback?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (!MasterSecurityManager.isValidPinFormat(pinInput)) {
                                pinFeedback = false to "PIN wajib tepat 6 angka."
                            } else if (pinInput != pinConfirm) {
                                pinFeedback = false to "Konfirmasi PIN tidak cocok."
                            } else {
                                onConfigureMasterPin(true, pinInput) { ok, msg ->
                                    pinFeedback = ok to msg
                                    if (ok) {
                                        pinInput = ""
                                        pinConfirm = ""
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("master_sec_save_pin_button")
                    ) {
                        Text(if (securityPrefs.pinEnabled) "Ganti PIN" else "Aktifkan PIN")
                    }
                    if (securityPrefs.pinEnabled) {
                        OutlinedButton(
                            onClick = {
                                onConfigureMasterPin(false, null) { ok, msg ->
                                    pinFeedback = ok to msg
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("master_sec_disable_pin_button")
                        ) {
                            Text("Nonaktifkan PIN")
                        }
                    }
                }

                // Require PIN for sensitive actions toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Wajib PIN untuk Aksi Sensitif", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Verifikasi PIN sebelum menyetujui/menolak Super User, ubah rekening, atau hapus lisensi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = securityPrefs.requirePinForSensitiveActions,
                        enabled = securityPrefs.pinEnabled,
                        onCheckedChange = { req ->
                            onUpdateSecurityToggles(
                                req,
                                securityPrefs.autoLockMinutes,
                                securityPrefs.screenSecurityFlagEnabled
                            )
                        },
                        modifier = Modifier.testTag("master_sec_require_pin_switch")
                    )
                }

                // Auto-lock timeout chips
                Text("Kunci Layar Otomatis Saat Keluar Aplikasi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Mati", 1 to "1 Menit", 5 to "5 Menit", 15 to "15 Menit").forEach { (mins, label) ->
                        FilterChip(
                            selected = securityPrefs.autoLockMinutes == mins,
                            enabled = securityPrefs.pinEnabled,
                            onClick = {
                                onUpdateSecurityToggles(
                                    securityPrefs.requirePinForSensitiveActions,
                                    mins,
                                    securityPrefs.screenSecurityFlagEnabled
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("master_sec_autolock_$mins")
                        )
                    }
                }

                HorizontalDivider()

                // 3. Screen Protection (FLAG_SECURE)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PhonelinkLock, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Blokir Screenshot & Rekam Layar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Aktifkan perlindungan layar FLAG_SECURE agar data keuangan tidak dapat direkam diam-diam",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = securityPrefs.screenSecurityFlagEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSecurityToggles(
                                securityPrefs.requirePinForSensitiveActions,
                                securityPrefs.autoLockMinutes,
                                enabled
                            )
                        },
                        modifier = Modifier.testTag("master_sec_flag_secure_switch")
                    )
                }

                HorizontalDivider()

                // 4. Security Audit Log
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Log Audit Keamanan (${auditEntries.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (auditEntries.isNotEmpty()) {
                        TextButton(onClick = onClearAuditLog) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bersihkan")
                        }
                    }
                }

                if (auditEntries.isEmpty()) {
                    Text(
                        text = "Belum ada riwayat aktivitas keamanan tercatat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    auditEntries.take(12).forEach { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (entry.success) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (entry.success) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    if (entry.detail.isNotBlank()) {
                                        Text(
                                            text = entry.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatDateTime(entry.timestampMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Selesai") }
        }
    )
}

/**
 * Clean 6-digit PIN Keypad Dialog for Auto-Lock unlock & sensitive Master actions.
 */
@Composable
fun MasterPinPromptDialog(
    title: String,
    subtitle: String,
    allowCancel: Boolean = true,
    onVerifyPin: (pin: String, onResult: (Boolean, String?) -> Unit) -> Unit,
    onBiometricVerified: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val biometricEnabled = remember {
        AppIntelligenceGuardian.snapshot.value.settings.biometricPromptEnabled
    }
    val canUseBiometric = remember(context, biometricEnabled, onBiometricVerified) {
        biometricEnabled &&
            onBiometricVerified != null &&
            BiometricAuthHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE
    }
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        val verifiedCallback = onBiometricVerified ?: return
        BiometricAuthHelper.authenticate(
            context = context,
            title = title,
            subtitle = "Tempelkan sidik jari atau pindai wajah Anda",
            negativeButtonText = "Gunakan PIN 6 Digit",
            onSuccess = { verifiedCallback() },
            onError = { err -> errorMsg = err }
        )
    }

    fun appendDigit(d: String) {
        if (entered.length >= 6) return
        errorMsg = null
        val updated = entered + d
        entered = updated
        if (updated.length == 6) {
            onVerifyPin(updated) { ok, err ->
                if (!ok) {
                    errorMsg = err ?: "PIN salah. Coba lagi."
                    entered = ""
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (allowCancel) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(title)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // 6-Dot Indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(6) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                // Numeric Keypad Grid (1-9, Clear, 0, Backspace)
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            row.forEach { key ->
                                FilledTonalButton(
                                    onClick = {
                                        when (key) {
                                            "C" -> { entered = ""; errorMsg = null }
                                            "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                            else -> appendDigit(key)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("master_pin_key_$key")
                                ) {
                                    if (key == "DEL") {
                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                                    } else {
                                        Text(key, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                if (canUseBiometric) {
                    OutlinedButton(
                        onClick = { triggerBiometric() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("master_pin_biometric_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Verifikasi Sidik Jari atau Wajah",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buka dengan Sidik Jari / Wajah", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (allowCancel) {
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        }
    )
}
