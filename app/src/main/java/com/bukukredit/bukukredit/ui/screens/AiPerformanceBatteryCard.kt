package com.bukukredit.bukukredit.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import com.bukukredit.bukukredit.service.AiPerformanceTuningPlan
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.ThermalGuardLevel
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import kotlinx.coroutines.launch

/**
 * Kartu AI Performa, Animasi 60/90/120Hz, Pelindung Suhu & Hemat Baterai di menu Akun/Pengaturan.
 * Menampilkan sensor FPS/Jank, suhu baterai, memori foto, prediksi tab, radio jaringan,
 * serta penyesuaian otomatis 1 ketukan berbasis Gemini AI.
 */
@Composable
fun AiPerformanceBatteryCard(
    appearancePrefs: AppAppearancePreferences,
    onApplyAppearance: (AppAppearancePreferences) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appearance = LocalAppAppearance.current
    val scope = rememberCoroutineScope()
    val snap by AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()

    var expandedControls by remember { mutableStateOf(false) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var tuningPlan by remember { mutableStateOf<AiPerformanceTuningPlan?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        AdaptivePerformanceAiEngine.sampleDeviceTelemetry(context)
    }

    val scoreColor = when {
        snap.healthScore >= 85 -> LedgerTokens.InflowGreen
        snap.healthScore >= 65 -> LedgerTokens.DueSoonAmber
        else -> LedgerTokens.OutflowRed
    }

    CollapsibleSettingsDropdownCard(
        title = "AI Performa, Animasi & Baterai",
        subtitle = snap.hardwareTier.labelId,
        icon = Icons.Rounded.Speed,
        iconTint = MaterialTheme.colorScheme.primary,
        badgeText = "${snap.healthScore}/100",
        badgeContainerColor = scoreColor.copy(alpha = 0.16f),
        badgeContentColor = scoreColor,
        headerTestTag = "settings_dropdown_ai_performance_battery",
        modifier = modifier.testTag("settings_ai_performance_battery_card")
    ) {
            // Live telemetry 2x2 grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMiniTile(
                    icon = Icons.Rounded.Speed,
                    label = "FPS & Anti-Jank",
                    value = "${snap.liveFps}/${snap.displayRefreshRateHz}Hz • Drop ${snap.jankPercent}%",
                    accent = if (snap.jankMitigationActive) LedgerTokens.DueSoonAmber else LedgerTokens.InflowGreen,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMiniTile(
                    icon = Icons.Rounded.Thermostat,
                    label = "Suhu & Baterai",
                    value = "${"%.1f".format(snap.batteryTempCelsius)}°C • ${snap.batteryPercent}%",
                    accent = when (snap.thermalLevel) {
                        ThermalGuardLevel.COOL -> LedgerTokens.InflowGreen
                        ThermalGuardLevel.WARM -> LedgerTokens.DueSoonAmber
                        else -> LedgerTokens.OutflowRed
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMiniTile(
                    icon = Icons.Rounded.Memory,
                    label = "RAM & Foto Pintar",
                    value = "${snap.heapUsagePercent}% • ${snap.photoMemoryTier.maxDecodePx}px",
                    accent = if (snap.heapUsagePercent >= 75) LedgerTokens.DueSoonAmber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMiniTile(
                    icon = Icons.Rounded.NetworkCheck,
                    label = "Radio & Tab Prediktif",
                    value = "Tab: ${snap.predictedNextTab}",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = scoreColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${snap.activeStatusNote} (${snap.networkPowerTier.labelId})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Gemini AI 1-tap Performance & Battery Auto-Tuner
            FilledTonalButton(
                enabled = !isAnalyzing,
                onClick = {
                    scope.launch {
                        isAnalyzing = true
                        errorMsg = null
                        when (val res = AdaptivePerformanceAiEngine.analyzeAndRecommendWithGemini(context, appearancePrefs)) {
                            is BusinessAiResult.Success -> tuningPlan = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isAnalyzing = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_perf_gemini_tuner_button")
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini AI Menganalisa Performa HP...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Optimalkan Performa & Baterai (Gemini AI)")
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            tuningPlan?.let { plan ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Rekomendasi Gemini AI (Skor ${plan.healthScore}/100)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(plan.diagnosisSummary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Animasi: ${plan.recommendedSmoothness.labelId} • Foto: ${plan.recommendedPhotoTier.labelId} • Sinkronisasi: ${plan.recommendedPollIntervalSec}dtk",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        plan.actionHighlights.forEach { bullet ->
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                val updated = AdaptivePerformanceAiEngine.applyTuningPlanToAppearance(
                                    current = appearancePrefs,
                                    plan = plan
                                )
                                onApplyAppearance(updated)
                                onMessage("Profil performa, animasi & hemat baterai Gemini AI berhasil diterapkan.")
                                tuningPlan = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("ai_perf_apply_plan_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Terapkan Pengaturan Optimal Ini")
                        }
                    }
                }
            }

            // Expandable toggles for all 6 real-time engines
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kontrol 6 Mesin AI Performa & Baterai",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = { expandedControls = !expandedControls },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_perf_expand_toggles_button")
                ) {
                    Icon(
                        imageVector = if (expandedControls) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expandedControls) "Sembunyikan kontrol" else "Tampilkan kontrol"
                    )
                }
            }

            if (expandedControls) {
                HorizontalDivider()
                val s = snap.settings
                PerfToggleRow(
                    title = "1. Anti-Jank & FPS Auto-Tuner",
                    subtitle = "Pantau FPS 60/90/120Hz real-time & redam efek saat terjadi drop",
                    checked = s.jankAutoTunerEnabled,
                    onCheckedChange = { v -> AdaptivePerformanceAiEngine.updateSettings(context) { it.copy(jankAutoTunerEnabled = v) } }
                )
                PerfToggleRow(
                    title = "2. Pelindung Panas & Suhu Baterai",
                    subtitle = "Otomatis dinginkan render saat suhu >= 39.5°C atau thermal naik",
                    checked = s.thermalBatteryGuardEnabled,
                    onCheckedChange = { v -> AdaptivePerformanceAiEngine.updateSettings(context) { it.copy(thermalBatteryGuardEnabled = v) } }
                )
                PerfToggleRow(
                    title = "3. Kompresi Foto & RAM Pintar",
                    subtitle = "Sesuaikan resolusi dekode foto KTP/katalog dengan sisa RAM HP",
                    checked = s.smartPhotoMemoryEnabled,
                    onCheckedChange = { v -> AdaptivePerformanceAiEngine.updateSettings(context) { it.copy(smartPhotoMemoryEnabled = v) } }
                )
                PerfToggleRow(
                    title = "4. Pramuat Tab Prediktif",
                    subtitle = "Siapkan cache tab yang biasa Anda buka (prediksi: ${snap.predictedNextTab})",
                    checked = s.predictivePreloaderEnabled,
                    onCheckedChange = { v -> AdaptivePerformanceAiEngine.updateSettings(context) { it.copy(predictivePreloaderEnabled = v) } }
                )
                PerfToggleRow(
                    title = "5. Penyesuai Animasi Adaptif",
                    subtitle = "Selaraskan kehalusan gerak dengan layar & RAM perangkat",
                    checked = s.adaptiveAnimationTunerEnabled,
                    onCheckedChange = { v -> AdaptivePerformanceAiEngine.updateSettings(context) { it.copy(adaptiveAnimationTunerEnabled = v) } }
                )
                PerfToggleRow(
                    title = "6. Penghemat Radio & Sinkronisasi Jaringan",
                    subtitle = "Tunda sinkronisasi non-darurat saat sinyal seluler lemah/metered",
                    checked = s.smartNetworkRadioSaverEnabled,
                    onCheckedChange = { v -> AdaptivePerformanceAiEngine.updateSettings(context) { it.copy(smartNetworkRadioSaverEnabled = v) } }
                )
            }
    }
}

@Composable
private fun TelemetryMiniTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PerfToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
