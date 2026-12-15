package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData

/**
 * Menampilkan SELURUH fitur AI yang disembunyikan dari Super User lain langsung di dalam
 * Mode Super Admin, agar Master Super Admin dapat mengakses, menguji, dan memakai semua
 * fitur AI tersebut secara langsung dari ruang kendali Super Admin.
 */
@Composable
fun SuperAdminHiddenAiGallerySection(
    data: LedgerWorkspaceData,
    appearancePrefs: AppAppearancePreferences,
    masterSecurityPrefs: com.bukukredit.bukukredit.util.MasterSecurityPreferences,
    onOpenAiBusinessHub: (AiBusinessHubTab) -> Unit,
    onOpenAiUxStudio: (AiUxStudioTab) -> Unit,
    onOpenHeatCalendar: () -> Unit,
    onOpenPasteWaTransaction: () -> Unit,
    onOpenPhotoToForm: () -> Unit,
    onToggleHideBalances: (Boolean) -> Unit,
    onApplyAppearance: (AppAppearancePreferences) -> Unit,
    onRunLocalSelfHeal: () -> com.bukukredit.bukukredit.service.SelfHealCheckResult,
    onConfigureTransactionPin: (
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onToggleFullScreenAntiScreenshot: (Boolean) -> Unit,
    onOpenChat: (String?) -> Unit,
    onExitToWorkspace: () -> Unit,
    onMessage: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_hidden_ai_gallery"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.tertiary,
                                MaterialTheme.colorScheme.primary
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "EKSKLUSIF MODE SUPER ADMIN",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.88f)
                )
                Text(
                    text = "Semua ${AiManagedFeature.entries.size} Fitur AI Tersembunyi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Seluruh fitur AI terbaru yang disembunyikan dari Super User lain tampil lengkap & dapat langsung Anda gunakan dari sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        // 1. Pusat AI Bisnis (7 Modul)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "1. Pusat AI Bisnis & Penagihan (7 Modul)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ketuk modul mana saja untuk langsung membuka analis & asisten Gemini AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Mic,
                        label = "Asisten Suara",
                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.ASSISTANT) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ai_assistant")
                    )
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Route,
                        label = "Rute Tagih",
                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.ROUTE) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ai_route")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Insights,
                        label = "Prediksi Kas",
                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.CASHFLOW) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ai_cashflow")
                    )
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Shield,
                        label = "Audit Fraud",
                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.FRAUD_VISION) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ai_fraud")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Groups,
                        label = "Tim & Wilayah",
                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.TEAM_REGION) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ai_team")
                    )
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Sell,
                        label = "Harga Katalog",
                        onClick = { onOpenAiBusinessHub(AiBusinessHubTab.CATALOG_PRICING) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ai_pricing")
                    )
                }
                QuickLaunchAiButton(
                    icon = Icons.Rounded.Loyalty,
                    label = "Loyalitas & Repeat Order Pelanggan (AI)",
                    onClick = { onOpenAiBusinessHub(AiBusinessHubTab.LOYALTY_REPEAT) },
                    modifier = Modifier.fillMaxWidth().testTag("sa_launch_ai_loyalty")
                )
            }
        }

        // 2. Studio Tampilan, Kenyamanan, Kwitansi, Perapi Data, Promo WA & Panduan (5 Modul)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "2. Studio Tampilan, Kwitansi, Promo & Panduan AI (5 Modul)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Palette,
                        label = "Tema & Mata",
                        onClick = { onOpenAiUxStudio(AiUxStudioTab.THEME_COMFORT) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ux_theme")
                    )
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.ReceiptLong,
                        label = "Gaya Kwitansi",
                        onClick = { onOpenAiUxStudio(AiUxStudioTab.RECEIPT_STYLE) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ux_receipt")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.AutoFixHigh,
                        label = "Perapi Data",
                        onClick = { onOpenAiUxStudio(AiUxStudioTab.DATA_CLEANER) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ux_cleaner")
                    )
                    QuickLaunchAiButton(
                        icon = Icons.Rounded.Share,
                        label = "Kartu Promo WA",
                        onClick = { onOpenAiUxStudio(AiUxStudioTab.PROMO_CARD) },
                        modifier = Modifier.weight(1f).testTag("sa_launch_ux_promo")
                    )
                }
                QuickLaunchAiButton(
                    icon = Icons.Rounded.HelpOutline,
                    label = "Panduan Pengguna Baru & Penjelas Fitur (AI)",
                    onClick = { onOpenAiUxStudio(AiUxStudioTab.GUIDE_HELPER) },
                    modifier = Modifier.fillMaxWidth().testTag("sa_launch_ux_guide")
                )
            }
        }

        // 3. AI Produktivitas Harian (Langsung Aktif)
        Text(
            text = "3. AI Produktivitas Harian, Privasi & Foto Nota",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        AiSmartPrivacyShieldBar(
            isPrivacyShieldActive = appearancePrefs.hideBalancesOnDashboard,
            onTogglePrivacyShield = onToggleHideBalances
        )

        AiDailyAudioBriefingBar(
            data = data,
            onOpenUxStudio = onOpenAiUxStudio,
            onOpenHeatCalendar = onOpenHeatCalendar,
            onOpenPasteWaTransaction = onOpenPasteWaTransaction
        )

        Button(
            onClick = onOpenPhotoToForm,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sa_launch_photo_to_form")
        ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Foto Nota / Catatan Kertas -> Laporan (AI)", fontWeight = FontWeight.Bold)
        }

        // 4. AI Performa, Keamanan & Self-Healing (Langsung Aktif)
        Text(
            text = "4. Kecerdasan AI, Self-Healing, Keamanan & Performa",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        AppIntelligenceSettingsCard(
            data = data,
            appearancePrefs = appearancePrefs,
            masterSecurityPrefs = masterSecurityPrefs,
            onRunLocalSelfHeal = onRunLocalSelfHeal,
            onApplyOptimizedAppearance = onApplyAppearance,
            onConfigureTransactionPin = onConfigureTransactionPin,
            onToggleFullScreenAntiScreenshot = onToggleFullScreenAntiScreenshot,
            onMessage = onMessage
        )

        AiPerformanceBatteryCard(
            appearancePrefs = appearancePrefs,
            onApplyAppearance = onApplyAppearance,
            onMessage = onMessage
        )

        // 5. Fitur AI Terintegrasi Form & Tema
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "5. Fitur AI Terintegrasi Formulir, Chat & Paket Tema",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Aktif otomatis untuk Super User Utama (dan Super User lain jika Anda izinkan di tab Izin Akses AI):\n" +
                        "• Pengaturan -> Paket Tema: Pembuat Paket Tema AI (Prompt)\n" +
                        "• Form Kredit Baru: Mode Bertahap, Verifikasi Foto Serah Terima & Skor Risiko DP AI\n" +
                        "• Form Pelanggan & Barang: Scan KTP Vision AI & Pelengkap Katalog Otomatis\n" +
                        "• Detail & Akad Kredit: Tagih WA AI, Restrukturisasi AI & Penyusun Pasal Perjanjian AI\n" +
                        "• Chat Super User: Ringkasan Chat & Balasan Cepat 1 Ketukan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { onOpenChat(null) },
                        modifier = Modifier.weight(1f).height(46.dp).testTag("sa_launch_chat_ai")
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Chat AI")
                    }
                    OutlinedButton(
                        onClick = onExitToWorkspace,
                        modifier = Modifier.weight(1f).height(46.dp).testTag("sa_launch_workspace")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Workspace")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLaunchAiButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = modifier.height(48.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
