package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.firebase.FirebaseConfig
import com.bukukredit.bukukredit.service.FcmTokenSyncManager
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.launch

/**
 * Displays the device's live Firebase Cloud Messaging (FCM) registration token along with
 * Device ID and Firebase Project ID, with one-tap Copy, Refresh & Cloud Sync, and Share actions.
 */
@Composable
fun FirebaseTokenInfoCard(
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deviceId = remember { FcmTokenSyncManager.getOrCreateDeviceId(context) }
    val firebaseProjectId = remember {
        FirebaseConfig.resolve(context).projectId.ifBlank { "-" }
    }

    val liveToken by FcmTokenSyncManager.tokenFlow.collectAsStateWithLifecycle()
    val cachedInitial = remember { FcmTokenSyncManager.getCachedToken(context) }
    val token = liveToken.ifBlank { cachedInitial }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    fun refreshToken(notifyUser: Boolean) {
        if (isLoading) return
        scope.launch {
            isLoading = true
            statusText = null
            val result = FcmTokenSyncManager.fetchCurrentToken(context, forceSyncToFirestore = true)
            isLoading = false
            result.onSuccess {
                statusText = "Token Firebase aktif & tersinkron ke cloud."
                if (notifyUser) onMessage("Firebase token berhasil diperbarui & disinkronkan.")
            }.onFailure { err ->
                val msg = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Gagal mengambil Firebase token. Pastikan koneksi internet & Google Play Services aktif."
                statusText = msg
                if (notifyUser) onMessage(msg)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (token.isBlank()) {
            refreshToken(notifyUser = false)
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(if (embedded) 12.dp else 16.dp),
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = "Firebase Token",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Firebase Token (FCM)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Proyek: $firebaseProjectId • ID: $deviceId • Khusus notifikasi FCM (bukan Debug Token App Check)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = when {
                        isLoading -> LedgerTokens.DueSoonAmber
                        token.isNotBlank() -> LedgerTokens.InflowGreen
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = when {
                            isLoading -> "MEMUAT"
                            token.isNotBlank() -> "AKTIF"
                            else -> "KOSONG"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLoading || token.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Full Selectable Firebase Token Container
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firebase_token_value_box")
            ) {
                if (token.isBlank() && isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Mengambil Firebase token perangkat...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (token.isBlank()) {
                    Text(
                        text = "Token Firebase belum tersedia. Tekan tombol \"Perbarui\" saat perangkat terhubung internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    SelectionContainer {
                        Text(
                            text = token,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }
            }

            if (!statusText.isNullOrBlank()) {
                Text(
                    text = statusText.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (token.isNotBlank()) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Firebase FCM Token", token))
                        onMessage("Firebase token berhasil disalin ke papan klip!")
                    },
                    enabled = token.isNotBlank(),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("copy_firebase_token_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin Token", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { refreshToken(notifyUser = true) },
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("refresh_firebase_token_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isLoading) "Memuat..." else "Perbarui", maxLines = 1)
                }

                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Firebase FCM Token ($deviceId)")
                            putExtra(Intent.EXTRA_TEXT, token)
                        }
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Bagikan Firebase Token")
                            )
                        }.onFailure {
                            onMessage("Tidak dapat membuka menu bagikan.")
                        }
                    },
                    enabled = token.isNotBlank(),
                    modifier = Modifier.testTag("share_firebase_token_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Bagikan Firebase token",
                        tint = if (token.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (embedded) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            shape = MaterialTheme.shapes.medium,
            modifier = modifier
                .fillMaxWidth()
                .testTag("firebase_token_card")
        ) {
            content()
        }
    } else {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            shape = MaterialTheme.shapes.large,
            modifier = modifier
                .fillMaxWidth()
                .testTag("firebase_token_card")
        ) {
            content()
        }
    }
}
