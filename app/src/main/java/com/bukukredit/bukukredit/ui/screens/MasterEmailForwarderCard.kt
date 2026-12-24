package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.MasterEmailAlertForwarder
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.service.SuperUserRealtimeAlertService
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.launch

/**
 * Exclusive Master Owner settings card for forwarding EVERY incoming BukuKredit notification
 * automatically to `saputragadel@gmail.com` via the user's own free Google Apps Script Web App.
 * Webhook URL and secret are kept strictly on-device in SharedPreferences so non-Master accounts
 * can never read them.
 */
@Composable
fun MasterEmailForwarderCard(
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var stats by remember { mutableStateOf(SuperUserNotificationStateStore.getEmailForwardStats(context)) }
    var enabled by remember { mutableStateOf(stats.enabled) }
    var urlInput by remember { mutableStateOf(stats.webhookUrl) }
    var secretInput by remember { mutableStateOf(stats.webhookSecret) }
    var showGuide by remember { mutableStateOf(stats.webhookUrl.isBlank()) }
    var isTesting by remember { mutableStateOf(false) }
    var queuedCount by remember { mutableStateOf(MasterEmailAlertForwarder.getQueuedCount(context)) }

    val urlIsValid = MasterEmailAlertForwarder.isValidAppsScriptUrl(urlInput)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (enabled && urlIsValid) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            1.dp,
            if (enabled && urlIsValid) LedgerTokens.InflowGreen.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("master_email_forwarder_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = if (enabled && urlIsValid) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Teruskan Semua Notifikasi ke Email",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tujuan: ${MasterEmailAlertForwarder.MASTER_ALERT_EMAIL} (Google Apps Script Gratis)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { checked ->
                        enabled = checked
                        SuperUserNotificationStateStore.setEmailForwardingEnabled(context, checked)
                        stats = SuperUserNotificationStateStore.getEmailForwardStats(context)
                        onMessage(
                            if (checked) "Penerusan notifikasi ke email diaktifkan"
                            else "Penerusan notifikasi ke email dimatikan"
                        )
                    },
                    modifier = Modifier.testTag("master_email_forward_switch")
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Terkirim: ${stats.totalSentCount} • Antrean: $queuedCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            !enabled -> "Nonaktif"
                            !urlIsValid -> "Perlu URL"
                            else -> "Siap Kirim"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                            !urlIsValid -> LedgerTokens.DueSoonAmber
                            else -> LedgerTokens.InflowGreen
                        }
                    )
                }
            }

            if (stats.lastStatusOk != null && stats.lastStatusDetail.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (stats.lastStatusOk == true) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (stats.lastStatusOk == true) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    val tsLabel = if (stats.lastStatusAtMillis > 0L) {
                        " (${FormatUtils.formatDateTime(stats.lastStatusAtMillis)})"
                    } else ""
                    Text(
                        text = "${stats.lastStatusDetail}$tsLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (stats.lastStatusOk == true) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.error
                    )
                }
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it.trim() },
                label = { Text("URL Web App Google Apps Script") },
                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                isError = urlInput.isNotBlank() && !urlIsValid,
                supportingText = {
                    if (urlInput.isNotBlank() && !urlIsValid) {
                        Text("Harus berawal https://script.google.com/macros/.../exec")
                    } else {
                        Text("Disimpan aman hanya di perangkat Super User Utama")
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("master_email_webhook_url_input")
            )

            OutlinedTextField(
                value = secretInput,
                onValueChange = { if (it.length <= 128) secretInput = it },
                label = { Text("Token Rahasia (Opsional)") },
                placeholder = { Text("Kosongkan jika SHARED_SECRET kosong") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("master_email_webhook_secret_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val trimmedUrl = urlInput.trim()
                        if (trimmedUrl.isNotEmpty() && !MasterEmailAlertForwarder.isValidAppsScriptUrl(trimmedUrl)) {
                            onMessage("URL Google Apps Script tidak valid (harus HTTPS /macros/.../exec)")
                            return@Button
                        }
                        SuperUserNotificationStateStore.setEmailWebhookUrl(context, trimmedUrl)
                        SuperUserNotificationStateStore.setEmailWebhookSecret(context, secretInput.trim())
                        SuperUserNotificationStateStore.setEmailForwardingEnabled(context, enabled)
                        stats = SuperUserNotificationStateStore.getEmailForwardStats(context)
                        onMessage("Pengaturan email notifikasi disimpan")
                        if (enabled && MasterEmailAlertForwarder.isValidAppsScriptUrl(trimmedUrl)) {
                            scope.launch {
                                val flushed = MasterEmailAlertForwarder.flushQueue(context)
                                stats = SuperUserNotificationStateStore.getEmailForwardStats(context)
                                queuedCount = MasterEmailAlertForwarder.getQueuedCount(context)
                                if (flushed > 0) {
                                    onMessage("$flushed email notifikasi tertunda berhasil dikirim")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("master_email_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simpan", maxLines = 1)
                }

                FilledTonalButton(
                    enabled = !isTesting && urlIsValid,
                    onClick = {
                        isTesting = true
                        scope.launch {
                            val result = MasterEmailAlertForwarder.sendTestEmail(
                                context = context,
                                webhookUrlOverride = urlInput.trim(),
                                secretOverride = secretInput.trim()
                            )
                            isTesting = false
                            stats = SuperUserNotificationStateStore.getEmailForwardStats(context)
                            queuedCount = MasterEmailAlertForwarder.getQueuedCount(context)
                            when (result) {
                                is MasterEmailAlertForwarder.EmailDispatchResult.Success ->
                                    onMessage("Berhasil! Cek kotak masuk ${MasterEmailAlertForwarder.MASTER_ALERT_EMAIL}")
                                is MasterEmailAlertForwarder.EmailDispatchResult.Failure ->
                                    onMessage("Gagal tes email: ${result.reason}")
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("master_email_test_button")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(if (isTesting) "Mengirim..." else "Tes Email", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText("BukuKredit Apps Script", MasterEmailAlertForwarder.GOOGLE_APPS_SCRIPT_TEMPLATE)
                    )
                    onMessage("Kode Google Apps Script disalin! Tempel di script.google.com")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("master_email_copy_script_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin Kode Google Apps Script (Gratis)")
            }

            TextButton(
                onClick = { showGuide = !showGuide },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (showGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (showGuide) "Sembunyikan Panduan Pasang" else "Lihat Panduan Pasang 4 Langkah")
            }

            AnimatedVisibility(visible = showGuide) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Cara Aktifkan Gratis Tanpa Upgrade Firebase:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("1. Klik tombol \"Salin Kode Google Apps Script\" di atas.", style = MaterialTheme.typography.bodySmall)
                        Text("2. Buka script.google.com dengan akun saputragadel@gmail.com -> Project Baru -> tempel kode.", style = MaterialTheme.typography.bodySmall)
                        Text("3. Klik Deploy -> New deployment -> Web app -> Execute as: Me -> Who has access: Anyone.", style = MaterialTheme.typography.bodySmall)
                        Text("4. Salin URL berakhiran /exec, tempel di kolom atas, klik Simpan, lalu klik Tes Email.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/**
 * Reusable controls to keep background real-time notifications alive even when the app is closed
 * or swiped away, plus a one-tap shortcut to exempt BukuKredit from Android battery optimization.
 */
@Composable
fun AlwaysOnBackgroundMonitorControls(
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var monitorEnabled by remember {
        mutableStateOf(SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(context))
    }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var isIgnoringBattery by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
            } else true
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = if (monitorEnabled) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Monitor Real-Time Latar Belakang",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Menjaga notifikasi tetap muncul instan walau aplikasi tidak dibuka",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = monitorEnabled,
                onCheckedChange = { checked ->
                    monitorEnabled = checked
                    SuperUserNotificationStateStore.setRealtimeForegroundMonitorEnabled(context, checked)
                    if (checked) {
                        SuperUserRealtimeAlertService.startIfEligible(context)
                        onMessage("Monitor real-time latar belakang diaktifkan")
                    } else {
                        SuperUserRealtimeAlertService.stop(context)
                        onMessage("Monitor real-time latar belakang dimatikan (memakai sinkronisasi berkala 15 menit)")
                    }
                    SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
                },
                modifier = Modifier.testTag("toggle_realtime_fg_monitor_service")
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            OutlinedButton(
                onClick = {
                    val refreshed = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    isIgnoringBattery = refreshed
                    if (refreshed) {
                        onMessage("BukuKredit sudah dikecualikan dari pembatasan baterai Android")
                    } else {
                        val opened = runCatching {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                            true
                        }.getOrElse {
                            runCatching {
                                val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(fallback)
                                true
                            }.getOrDefault(false)
                        }
                        if (!opened) {
                            onMessage("Buka Pengaturan HP -> Aplikasi -> BukuKredit -> Baterai -> Tidak Dibatasi")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("request_ignore_battery_optimization_button")
            ) {
                Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isIgnoringBattery) {
                        "Bebas Pembatasan Baterai (Aktif)"
                    } else {
                        "Bebaskan dari Penghemat Baterai Android"
                    },
                    maxLines = 1
                )
            }
        }
    }
}
