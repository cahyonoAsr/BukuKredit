package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppColorPalette
import com.bukukredit.bukukredit.data.preferences.BlurStylePreset
import com.bukukredit.bukukredit.data.preferences.ColorHarmonyMode
import com.bukukredit.bukukredit.data.preferences.GlassMaterialStyle
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.BukuKreditTheme
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.glassAndFrameOverlay
import kotlin.math.roundToInt

/**
 * Deep Color Customization Section:
 * - 14 curated palettes + full HSV Custom Color (Hue, Saturation, Lightness)
 * - Color Harmony engine (Auto, Analogous, Complementary, Triadic, Monochrome, Dual Hue)
 * - Global Vibrancy, Surface Tint Strength, Contrast Boost
 * - Mode-Aware Accent Tint (distinct subtle color feel for Mode Kredit vs Mode Hutang Piutang)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeepColorSettingsSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Palet & Warna Mendalam (${AppColorPalette.entries.size} Pilihan)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }

    // Live 3-token Color Swatch Strip (Primary / Secondary / Tertiary)
    BukuKreditTheme(appearance = draft) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorTokenChip("Utama", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, Modifier.weight(1f))
                ColorTokenChip("Aksen 2", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary, Modifier.weight(1f))
                ColorTokenChip("Aksen 3", MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onTertiary, Modifier.weight(1f))
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppColorPalette.entries.forEach { palette ->
            val swatchColor = if (palette == AppColorPalette.CUSTOM) {
                Color(android.graphics.Color.HSVToColor(floatArrayOf(draft.customHue, draft.customSaturation, draft.customLightness.coerceIn(0.38f, 0.78f))))
            } else {
                Color(palette.primaryHex)
            }
            val selected = draft.colorPalette == palette
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onDraftChange(draft.copy(colorPalette = palette)) }
                    .testTag("color_swatch_${palette.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = palette.labelId.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }

    if (draft.colorPalette == AppColorPalette.CUSTOM) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Racik Warna Kustom (HSV)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                // Rainbow Hue Reference Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red
                                )
                            )
                        )
                )
                LabeledSliderRow(
                    label = "Rona Utama (Hue): ${draft.customHue.roundToInt()}°",
                    value = draft.customHue,
                    valueRange = 0f..360f,
                    testTag = "deep_color_hue_slider",
                    onValueChange = { onDraftChange(draft.copy(customHue = it)) }
                )
                LabeledSliderRow(
                    label = "Saturasi Warna: ${(draft.customSaturation * 100).roundToInt()}%",
                    value = draft.customSaturation,
                    valueRange = 0.25f..1.0f,
                    testTag = "deep_color_sat_slider",
                    onValueChange = { onDraftChange(draft.copy(customSaturation = it)) }
                )
                LabeledSliderRow(
                    label = "Kecerahan Warna (Lightness): ${(draft.customLightness * 100).roundToInt()}%",
                    value = draft.customLightness,
                    valueRange = 0.32f..0.82f,
                    testTag = "deep_color_lightness_slider",
                    onValueChange = { onDraftChange(draft.copy(customLightness = it)) }
                )
            }
        }
    }

    // Color Harmony Mode
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Harmoni Warna Sekunder & Aksen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ColorHarmonyMode.entries.forEach { harmony ->
            FilterChip(
                selected = draft.colorHarmony == harmony,
                onClick = { onDraftChange(draft.copy(colorHarmony = harmony)) },
                label = { Text(harmony.labelId) },
                modifier = Modifier.testTag("color_harmony_${harmony.name.lowercase()}")
            )
        }
    }

    if (draft.colorHarmony == ColorHarmonyMode.CUSTOM_DUAL) {
        LabeledSliderRow(
            label = "Rona Aksen Kedua (Dual Hue): ${draft.customSecondaryHue.roundToInt()}°",
            value = draft.customSecondaryHue,
            valueRange = 0f..360f,
            testTag = "deep_color_secondary_hue_slider",
            onValueChange = { onDraftChange(draft.copy(customSecondaryHue = it)) }
        )
    }

    // Fine Color Controls: Vibrancy, Surface Tint, Contrast Boost
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Contrast, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Kalibrasi Intensitas & Kontras", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
    LabeledSliderRow(
        label = "Kepekatan Warna (Vibrancy): ${(draft.colorVibrancy * 100).roundToInt()}%",
        value = draft.colorVibrancy,
        valueRange = 0.55f..1.35f,
        testTag = "deep_color_vibrancy_slider",
        onValueChange = { onDraftChange(draft.copy(colorVibrancy = it)) }
    )
    LabeledSliderRow(
        label = "Nuansa Warna Permukaan (Surface Tint): ${(draft.surfaceTintStrength * 100).roundToInt()}%",
        value = draft.surfaceTintStrength,
        valueRange = 0f..1.0f,
        testTag = "deep_color_surface_tint_slider",
        onValueChange = { onDraftChange(draft.copy(surfaceTintStrength = it)) }
    )
    LabeledSliderRow(
        label = "Penguat Kontras Teks & Garis: ${(draft.contrastBoost * 100).roundToInt()}%",
        value = draft.contrastBoost,
        valueRange = 0f..1.0f,
        testTag = "deep_color_contrast_slider",
        onValueChange = { onDraftChange(draft.copy(contrastBoost = it)) }
    )

    DeepSettingToggleRow(
        title = "Bedakan Aksen Mode Kredit & Hutang Piutang",
        subtitle = "Geser nuansa warna secara halus saat berpindah ke Mode Hutang Piutang agar langsung dikenali",
        checked = draft.modeAccentTintEnabled,
        onCheckedChange = { onDraftChange(draft.copy(modeAccentTintEnabled = it)) }
    )
}

/**
 * Deep Blur & Frosted Glass Customization Section:
 * - Live frosted glass card preview over glowing ambient orbs
 * - 6 Blur Presets (Mati, Embun Lembut, Kaca Kristal, Kaca Dalam, Aurora Cair, Kustom)
 * - Blur Radius 0..36dp, Glass Transparency 45..100%, Glass Border Glow 0..45%,
 *   Backdrop Glow Intensity 20..160%, Frosted Tint Strength 0..45%
 * - Target Scope Switches (Kartu, Navigasi Bawah, Cahaya Latar)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeepBlurSettingsSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.BlurOn, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Pengaturan Mendalam Blur & Kaca", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }

    // Live Frosted Glass & Reflection Preview Card
    BukuKreditTheme(appearance = draft) {
        val colorScheme = MaterialTheme.colorScheme
        val previewGlassAlpha = if (draft.blurRadiusDp > 0f) {
            draft.glassSurfaceAlpha.coerceIn(0.42f, 0.88f)
        } else {
            0.96f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(MaterialTheme.shapes.large)
                .border(1.dp, colorScheme.outlineVariant, MaterialTheme.shapes.large)
        ) {
            AnimatedAmbientBackdrop(appearance = draft.copy(blurBackdropEnabled = true))
            Surface(
                color = colorScheme.surfaceContainerLow.copy(alpha = previewGlassAlpha),
                shape = MaterialTheme.shapes.medium,
                border = cardBorderForAppearance(draft) ?: BorderStroke(
                    width = 1.dp,
                    color = colorScheme.onSurface.copy(alpha = draft.glassBorderAlpha.coerceIn(0.05f, 0.55f))
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .glassAndFrameOverlay(
                        appearance = draft,
                        colorScheme = colorScheme,
                        cornerRadiusDp = draft.cornerStyle.baseRadiusDp.dp
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kaca: ${draft.blurPreset.labelId} • ${draft.glassMaterialStyle.labelId}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Blur ${draft.blurRadiusDp.roundToInt()}dp • Opasitas ${(draft.glassSurfaceAlpha * 100).roundToInt()}% • Kilap ${(draft.glassReflectionStrength * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    Text("Preset Blur & Kaca (${BlurStylePreset.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BlurStylePreset.entries.forEach { preset ->
            FilterChip(
                selected = draft.blurPreset == preset,
                onClick = { onDraftChange(draft.applyBlurPreset(preset)) },
                label = { Text(preset.labelId) },
                modifier = Modifier.testTag("blur_preset_${preset.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Text("Tekstur & Material Kaca (${GlassMaterialStyle.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        GlassMaterialStyle.entries.forEach { mat ->
            FilterChip(
                selected = draft.glassMaterialStyle == mat,
                onClick = {
                    onDraftChange(
                        draft.copy(
                            blurPreset = BlurStylePreset.CUSTOM,
                            glassMaterialStyle = mat,
                            blurRadiusDp = if (draft.blurRadiusDp < 8f) 14f else draft.blurRadiusDp,
                            glassReflectionStrength = if (draft.glassReflectionStrength < 0.25f) 0.50f else draft.glassReflectionStrength
                        )
                    )
                },
                label = { Text(mat.labelId) },
                modifier = Modifier.testTag("glass_material_${mat.name.lowercase()}")
            )
        }
    }

    LabeledSliderRow(
        label = "Radius Blur Latar: ${draft.blurRadiusDp.roundToInt()} dp",
        value = draft.blurRadiusDp,
        valueRange = 0f..42f,
        testTag = "appearance_blur_slider",
        onValueChange = { onDraftChange(draft.copy(blurPreset = BlurStylePreset.CUSTOM, blurRadiusDp = it)) }
    )
    LabeledSliderRow(
        label = "Opasitas Permukaan Kaca: ${(draft.glassSurfaceAlpha * 100).roundToInt()}%",
        value = draft.glassSurfaceAlpha,
        valueRange = 0.32f..1.0f,
        testTag = "deep_blur_alpha_slider",
        onValueChange = { onDraftChange(draft.copy(blurPreset = BlurStylePreset.CUSTOM, glassSurfaceAlpha = it)) }
    )
    LabeledSliderRow(
        label = "Kilap Pantulan Cahaya Kaca: ${(draft.glassReflectionStrength * 100).roundToInt()}%",
        value = draft.glassReflectionStrength,
        valueRange = 0f..1.0f,
        testTag = "deep_glass_reflection_slider",
        onValueChange = { onDraftChange(draft.copy(blurPreset = BlurStylePreset.CUSTOM, glassReflectionStrength = it)) }
    )
    LabeledSliderRow(
        label = "Kilau Garis Tepi Kaca: ${(draft.glassBorderAlpha * 100).roundToInt()}%",
        value = draft.glassBorderAlpha,
        valueRange = 0f..0.55f,
        testTag = "deep_blur_border_slider",
        onValueChange = { onDraftChange(draft.copy(blurPreset = BlurStylePreset.CUSTOM, glassBorderAlpha = it)) }
    )
    LabeledSliderRow(
        label = "Intensitas Cahaya Aurora Belakang: ${(draft.backdropIntensity * 100).roundToInt()}%",
        value = draft.backdropIntensity,
        valueRange = 0.20f..1.60f,
        testTag = "deep_blur_backdrop_intensity_slider",
        onValueChange = { onDraftChange(draft.copy(blurPreset = BlurStylePreset.CUSTOM, backdropIntensity = it)) }
    )
    LabeledSliderRow(
        label = "Tint Warna Kaca (Frosted Tint): ${(draft.blurTintStrength * 100).roundToInt()}%",
        value = draft.blurTintStrength,
        valueRange = 0f..0.45f,
        testTag = "deep_blur_tint_slider",
        onValueChange = { onDraftChange(draft.copy(blurPreset = BlurStylePreset.CUSTOM, blurTintStrength = it)) }
    )

    HorizontalDivider()
    Text("Area Penerapan Efek Blur & Kaca", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    DeepSettingToggleRow(
        title = "Terapkan Kaca & Blur pada Kartu",
        subtitle = "Kartu dashboard, kredit, piutang & laporan memakai kaca transparan",
        checked = draft.blurCardsEnabled,
        onCheckedChange = { onDraftChange(draft.copy(blurCardsEnabled = it)) }
    )
    DeepSettingToggleRow(
        title = "Terapkan Kaca pada Navigasi Bawah",
        subtitle = "Bar menu bawah transparan mengikuti cahaya latar belakang",
        checked = draft.blurNavBarEnabled,
        onCheckedChange = { onDraftChange(draft.copy(blurNavBarEnabled = it)) }
    )
    DeepSettingToggleRow(
        title = "Aktifkan Cahaya Latar (Ambient Glow)",
        subtitle = "Matikan jika ingin latar polos murni tanpa gradasi blur",
        checked = draft.blurBackdropEnabled,
        onCheckedChange = { onDraftChange(draft.copy(blurBackdropEnabled = it)) }
    )

    HorizontalDivider()

    PopupGlassThemeSection(
        draft = draft,
        onDraftChange = onDraftChange
    )
}

/**
 * Animation Physics Smoothness & High Refresh Rate Section.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmoothnessPhysicsSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Profil Kemulusan & Performa Animasi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AnimationSmoothnessPreset.entries.forEach { preset ->
            FilterChip(
                selected = draft.smoothnessPreset == preset,
                onClick = { onDraftChange(draft.copy(smoothnessPreset = preset)) },
                label = { Text(preset.labelId) },
                modifier = Modifier.testTag("smoothness_preset_${preset.name.lowercase()}")
            )
        }
    }
    DeepSettingToggleRow(
        title = "Prioritaskan Refresh Rate Tinggi (90/120Hz)",
        subtitle = "Meminta mode layar paling mulus yang didukung perangkat untuk scroll & animasi",
        checked = draft.highFrameRateEnabled,
        onCheckedChange = { onDraftChange(draft.copy(highFrameRateEnabled = it)) }
    )
}

@Composable
private fun ColorTokenChip(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun DeepSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
