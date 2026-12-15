package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.PopupGlassThemePreset
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.BukuKreditTheme
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import kotlin.math.roundToInt

/**
 * Dedicated Blur & Glass Theme Settings specifically for ALL Popups, Forms, Bottom Sheets & Date Pickers:
 * - Live interactive Mini-Popup preview proving multi-tone Monet framing + razor-sharp text legibility
 * - 12 curated multi-tone Monet Blur & Glass popup themes
 * - Fine controls for Popup Blur Sheen Intensity, Safe High-Legibility Glass Opacity (84%–99%),
 *   and Multi-Tone Monet Tint Richness.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PopupGlassThemeSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.Layers,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Tema Blur & Kaca Khusus Seluruh Popup (${PopupGlassThemePreset.entries.size} Tema)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
    Text(
        text = "Berlaku untuk semua form popup (Catat Kredit, Bayar, Pelanggan, Setoran, Akun, Wilayah, Kwitansi & lainnya) dengan kontras tulisan tetap tajam.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // Live Interactive Mini-Popup Preview over glowing backdrop
    BukuKreditTheme(appearance = draft) {
        val scheme = MaterialTheme.colorScheme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            AnimatedAmbientBackdrop(appearance = draft.copy(blurBackdropEnabled = true))
            // Simulated background busy strip behind popup to verify crisp text legibility
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.primary.copy(alpha = 0.35f))
                )
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(scheme.tertiary.copy(alpha = 0.35f))
                )
            }

            MonetPopupContainer(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                cornerRadiusDp = 18.dp,
                animateEntrance = false,
                appearanceOverride = draft
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Popup: ${draft.popupGlassTheme.labelId}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cicilan • Rp 1.250.000",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Opasitas ${(draft.popupGlassOpacity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "Kilau Blur ${(draft.popupBlurIntensity * 100).roundToInt()}% • Monet ${(draft.popupMonetTintStrength * 100).roundToInt()}% • Teks Jelas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // 12 Multi-Tone Monet Popup Glass Theme Chips
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PopupGlassThemePreset.entries.forEach { preset ->
            val selected = draft.popupGlassTheme == preset
            FilterChip(
                selected = selected,
                onClick = {
                    onDraftChange(
                        draft.copy(
                            popupGlassTheme = preset,
                            popupBlurIntensity = if (preset != PopupGlassThemePreset.AUTO_MONET && draft.popupBlurIntensity < 0.45f) {
                                0.68f
                            } else {
                                draft.popupBlurIntensity
                            }
                        )
                    )
                },
                leadingIcon = {
                    val dotBrush = if (preset == PopupGlassThemePreset.AUTO_MONET) {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                Color(preset.primaryHex),
                                Color(preset.secondaryHex),
                                Color(preset.tertiaryHex)
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotBrush)
                            .border(0.8.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                },
                label = { Text(preset.labelId) },
                modifier = Modifier.testTag("popup_glass_theme_${preset.name.lowercase()}")
            )
        }
    }

    // Dedicated Popup Blur & Glass Fine-Tune Sliders
    PopupSliderRow(
        label = "Intensitas Kilau Blur & Kaca Popup: ${(draft.popupBlurIntensity * 100).roundToInt()}%",
        value = draft.popupBlurIntensity,
        valueRange = 0f..1.0f,
        testTag = "popup_blur_intensity_slider",
        onValueChange = { onDraftChange(draft.copy(popupBlurIntensity = it)) }
    )
    PopupSliderRow(
        label = "Opasitas Kaca Popup (Jelas Dibaca): ${(draft.popupGlassOpacity * 100).roundToInt()}%",
        value = draft.popupGlassOpacity,
        valueRange = 0.84f..0.99f,
        testTag = "popup_glass_opacity_slider",
        onValueChange = { onDraftChange(draft.copy(popupGlassOpacity = it)) }
    )
    PopupSliderRow(
        label = "Kepekatan Warna Monet Multi-Nada Popup: ${(draft.popupMonetTintStrength * 100).roundToInt()}%",
        value = draft.popupMonetTintStrength,
        valueRange = 0.15f..1.0f,
        testTag = "popup_monet_tint_slider",
        onValueChange = { onDraftChange(draft.copy(popupMonetTintStrength = it)) }
    )
}

@Composable
private fun PopupSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
