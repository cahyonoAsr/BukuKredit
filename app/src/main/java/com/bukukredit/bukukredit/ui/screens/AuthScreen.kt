package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.bukukredit.bukukredit.data.firebase.AuthManager
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior

import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onBeforeGoogleSignIn: suspend () -> Unit = {},
    onContinueAsMasterSuperUser: (() -> Unit)? = null,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleScope = LocalLifecycleOwner.current.lifecycleScope
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(
                    state = scrollState,
                    flingBehavior = rememberSmoothVerticalFlingBehavior()
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Gradient Emblem Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LedgerCrestArt(modifier = Modifier.size(84.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "BukuKredit",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Asisten Usaha Kredit Barang, Cicilan & Arus Kas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Semua pencatatan usaha dalam satu tempat",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FeatureRow(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "Cicilan Harian, Mingguan & Bulanan",
                            subtitle = "Pantau angsuran, sisa tagihan, dan kontrak lunas otomatis."
                        )
                        FeatureRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Pengingat Jatuh Tempo & Arus Kas",
                            subtitle = "Dasbor laporan harian & bulanan lengkap dengan grafik."
                        )
                        FeatureRow(
                            icon = Icons.Rounded.Print,
                            title = "Kwitansi Digital & Printer Bluetooth",
                            subtitle = "Cetak struk thermal 58mm langsung atau bagikan ke pelanggan."
                        )
                        FeatureRow(
                            icon = Icons.Rounded.Backup,
                            title = "Multi-Pengguna & Backup Memori Lokal",
                            subtitle = "Data keuangan terisolasi aman per akun & dapat dicadangkan ke memori perangkat."
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        lifecycleScope.launch {
                            // Ensure every new Google Sign-In must pass through the Super User / Role login form first
                            onBeforeGoogleSignIn()
                            AuthManager.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = lifecycleScope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Menghubungkan akun...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Masuk dengan Google",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (onContinueAsMasterSuperUser != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            lifecycleScope.launch {
                                onBeforeGoogleSignIn()
                                onContinueAsMasterSuperUser()
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("master_super_user_direct_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Masuk Super User Utama (saputragadel@gmail.com)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bisa masuk dengan akun Google manapun — tiap akun Google memiliki database Super User terpisah & wajib verifikasi form login Super User",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LedgerCrestArt(modifier: Modifier = Modifier) {
    val ivory = Color(0xFFFDFBF7)
    val mint = Color(0xFFD6F0E4)
    val gold = Color(0xFFF59E0B)
    val emerald = Color(0xFF0D5C46)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Book card
        drawRoundRect(
            color = ivory,
            topLeft = Offset(w * 0.14f, h * 0.1f),
            size = Size(w * 0.66f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        // Book spine
        drawRoundRect(
            color = mint,
            topLeft = Offset(w * 0.14f, h * 0.1f),
            size = Size(w * 0.14f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Ledger lines
        drawRoundRect(
            color = emerald,
            topLeft = Offset(w * 0.35f, h * 0.27f),
            size = Size(w * 0.34f, h * 0.06f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = emerald,
            topLeft = Offset(w * 0.35f, h * 0.41f),
            size = Size(w * 0.26f, h * 0.06f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = emerald,
            topLeft = Offset(w * 0.35f, h * 0.55f),
            size = Size(w * 0.18f, h * 0.06f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Gold seal
        drawCircle(
            color = gold,
            radius = w * 0.19f,
            center = Offset(w * 0.72f, h * 0.72f)
        )
        // Checkmark stroke
        drawLine(
            color = ivory,
            start = Offset(w * 0.64f, h * 0.72f),
            end = Offset(w * 0.70f, h * 0.78f),
            strokeWidth = w * 0.045f
        )
        drawLine(
            color = ivory,
            start = Offset(w * 0.70f, h * 0.78f),
            end = Offset(w * 0.80f, h * 0.66f),
            strokeWidth = w * 0.045f
        )
    }
}
