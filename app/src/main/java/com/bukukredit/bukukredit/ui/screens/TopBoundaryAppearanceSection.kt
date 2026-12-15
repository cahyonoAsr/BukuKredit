package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.TopBoundaryEdgeStylePreset
import com.bukukredit.bukukredit.data.preferences.TopBoundaryEffectPreset
import com.bukukredit.bukukredit.data.preferences.TopBoundaryHandleStylePreset
import com.bukukredit.bukukredit.data.preferences.TopBoundaryShapePreset
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.BukuKreditTheme
import com.bukukredit.bukukredit.ui.theme.TopBoundaryMiniPreview
import com.bukukredit.bukukredit.ui.theme.buildPrecisionTopBoundaryCurvePath
import kotlin.math.roundToInt

private data class TopBoundaryQuickCombo(
    val id: String,
    val label: String,
    val apply: (AppAppearancePreferences) -> AppAppearancePreferences
)

private val TOP_BOUNDARY_QUICK_COMBOS = listOf(
    TopBoundaryQuickCombo("a17_classic", "Laci Android 17") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.ANDROID_17_ARCH,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.MONET_SILK,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.ANDROID_17_PILL,
            topBoundaryEffect = TopBoundaryEffectPreset.SILK_SHIMMER,
            topBoundaryCurveDepthDp = 20f,
            topBoundaryThicknessDp = 2.2f,
            topBoundaryGlowStrength = 0.55f
        )
    },
    TopBoundaryQuickCombo("squircle_glass", "Persegi Lengkung Kaca") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.ROUNDED_SQUARE,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.CRYSTAL_BEVEL,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.DUAL_DOTS_PILL,
            topBoundaryEffect = TopBoundaryEffectPreset.LIQUID_GLINT,
            topBoundaryCurveDepthDp = 24f,
            topBoundaryThicknessDp = 2.4f,
            topBoundaryGlowStrength = 0.65f
        )
    },
    TopBoundaryQuickCombo("neon_chamfer", "Diagonal Neon") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.SHARP_CHAMFER,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.NEON_BEAM,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.SLIM_NEEDLE,
            topBoundaryEffect = TopBoundaryEffectPreset.CENTER_PULSE,
            topBoundaryCurveDepthDp = 22f,
            topBoundaryThicknessDp = 2.6f,
            topBoundaryGlowStrength = 0.90f
        )
    },
    TopBoundaryQuickCombo("gold_crown", "Mahkota Emas") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.CROWN_SCOOP,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.GOLD_FILIGREE,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.CHEVRON_GRIP,
            topBoundaryEffect = TopBoundaryEffectPreset.STARLIGHT_SPARK,
            topBoundaryCurveDepthDp = 24f,
            topBoundaryThicknessDp = 2.4f,
            topBoundaryGlowStrength = 0.60f
        )
    },
    TopBoundaryQuickCombo("aurora_wave", "Gelombang Aurora") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.DOUBLE_WAVE,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.PRISM_AURORA,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.ANDROID_17_PILL,
            topBoundaryEffect = TopBoundaryEffectPreset.AURORA_FLOW,
            topBoundaryCurveDepthDp = 22f,
            topBoundaryThicknessDp = 2.5f,
            topBoundaryGlowStrength = 0.78f
        )
    },
    TopBoundaryQuickCombo("terrace_double", "Teras Garis Ganda") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.STEPPED_TERRACE,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.DOUBLE_PRECISION,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.WIDE_BAR,
            topBoundaryEffect = TopBoundaryEffectPreset.BREATHING_AURA,
            topBoundaryCurveDepthDp = 21f,
            topBoundaryThicknessDp = 2.2f,
            topBoundaryGlowStrength = 0.50f
        )
    },
    TopBoundaryQuickCombo("capsule_chrome", "Kapsul Krom") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.CAPSULE_ISLAND,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.METALLIC_CHROME,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.SLIM_NEEDLE,
            topBoundaryEffect = TopBoundaryEffectPreset.SILK_SHIMMER,
            topBoundaryCurveDepthDp = 28f,
            topBoundaryThicknessDp = 2.4f,
            topBoundaryGlowStrength = 0.58f
        )
    },
    TopBoundaryQuickCombo("minimal_clean", "Datar Minimalis") {
        it.copy(
            topBoundaryShape = TopBoundaryShapePreset.MINIMAL_FLAT,
            topBoundaryEdgeStyle = TopBoundaryEdgeStylePreset.FROSTED_GLASS_RIM,
            topBoundaryHandleStyle = TopBoundaryHandleStylePreset.HIDDEN,
            topBoundaryEffect = TopBoundaryEffectPreset.TAB_REACTIVE,
            topBoundaryCurveDepthDp = 12f,
            topBoundaryThicknessDp = 1.6f,
            topBoundaryGlowStrength = 0.30f
        )
    }
)

/**
 * Dedicated Appearance Studio for Top Boundary Themes (Tema Batas Atas):
 * - Live real-time preview with one-tap shimmer test
 * - 8 curated 1-tap theme presets
 * - 14 mathematically mirror-symmetric shapes (Android 17 Arch, Rounded Square, Pillow, Chamfer, Waves, Terrace, etc.)
 * - 10 precision edge/border rendering styles
 * - 8 silky animated visual effects
 * - 6 centered drawer handle styles
 * - 3 fine calibration sliders (Curve Depth, Rim Thickness, Glow & Shadow Intensity)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopBoundaryAppearanceSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    var previewPulse by remember { mutableIntStateOf(0) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.BorderTop,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Tema Batas Atas Presisi (Beranda–Akun)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }

    // Live Real-Time Interactive Top Boundary Preview
    BukuKreditTheme(appearance = draft) {
        val cs = MaterialTheme.colorScheme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(MaterialTheme.shapes.large)
                .border(1.dp, cs.outlineVariant, MaterialTheme.shapes.large)
        ) {
            AnimatedAmbientBackdrop(appearance = draft.copy(blurBackdropEnabled = true))
            TopBoundaryMiniPreview(
                appearance = draft,
                previewPulseKey = previewPulse,
                modifier = Modifier.fillMaxSize(),
                headerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pratinjau Batas Atas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${draft.topBoundaryShape.labelId} • ${draft.topBoundaryEdgeStyle.labelId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = { previewPulse += 1 },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("top_boundary_test_effect_button")
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Tes Kilau Batas Atas",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Tes Kilau", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                bodyContent = {
                    Surface(
                        color = cs.surfaceContainerHigh.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Efek: ${draft.topBoundaryEffect.labelId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${draft.topBoundaryCurveDepthDp.roundToInt()}dp • ${String.format("%.1f", draft.topBoundaryThicknessDp)}dp",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )
        }
    }

    // 8 Curated 1-Tap Top Boundary Theme Combos
    Text(
        text = "Preset Tema Batas Atas Cepat (1 Klik)",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TOP_BOUNDARY_QUICK_COMBOS.forEach { combo ->
            FilterChip(
                selected = false,
                onClick = {
                    onDraftChange(combo.apply(draft))
                    previewPulse += 1
                },
                leadingIcon = {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                },
                label = { Text(combo.label) },
                modifier = Modifier.testTag("top_boundary_combo_${combo.id}")
            )
        }
    }

    HorizontalDivider()

    // 14 Precision Mirror-Symmetric Top Boundary Shapes
    Text(
        text = "Bentuk Batas Atas (${TopBoundaryShapePreset.entries.size} Bentuk Presisi)",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val activeColor = MaterialTheme.colorScheme.primary
        val idleColor = MaterialTheme.colorScheme.onSurfaceVariant
        TopBoundaryShapePreset.entries.forEach { shape ->
            val selected = draft.topBoundaryShape == shape
            FilterChip(
                selected = selected,
                onClick = {
                    onDraftChange(draft.copy(topBoundaryShape = shape))
                    previewPulse += 1
                },
                leadingIcon = {
                    Canvas(modifier = Modifier.size(width = 22.dp, height = 12.dp)) {
                        val p = buildPrecisionTopBoundaryCurvePath(
                            shape = shape,
                            width = size.width,
                            apexY = 2.dp.toPx(),
                            depth = (size.height - 4.dp.toPx()).coerceAtLeast(3f)
                        )
                        drawPath(
                            path = p,
                            color = if (selected) activeColor else idleColor,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                },
                label = { Text(shape.labelId) },
                modifier = Modifier.testTag("top_boundary_shape_${shape.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    // 10 Precision Edge / Rim Rendering Styles
    Text(
        text = "Gaya Tepi & Garis Batas (${TopBoundaryEdgeStylePreset.entries.size} Gaya)",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TopBoundaryEdgeStylePreset.entries.forEach { edge ->
            FilterChip(
                selected = draft.topBoundaryEdgeStyle == edge,
                onClick = {
                    onDraftChange(draft.copy(topBoundaryEdgeStyle = edge))
                    previewPulse += 1
                },
                label = { Text(edge.labelId) },
                modifier = Modifier.testTag("top_boundary_edge_${edge.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    // 8 Silky Animated Visual Effects
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Animasi & Efek Cahaya Halus (${TopBoundaryEffectPreset.entries.size} Efek)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TopBoundaryEffectPreset.entries.forEach { effect ->
            FilterChip(
                selected = draft.topBoundaryEffect == effect,
                onClick = {
                    onDraftChange(draft.copy(topBoundaryEffect = effect))
                    previewPulse += 1
                },
                label = { Text(effect.labelId) },
                modifier = Modifier.testTag("top_boundary_effect_${effect.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    // 6 Centered Drawer Handle Styles
    Text(
        text = "Gaya Pegangan Laci Tengah (${TopBoundaryHandleStylePreset.entries.size} Gaya)",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TopBoundaryHandleStylePreset.entries.forEach { handle ->
            FilterChip(
                selected = draft.topBoundaryHandleStyle == handle,
                onClick = {
                    onDraftChange(draft.copy(topBoundaryHandleStyle = handle))
                    previewPulse += 1
                },
                label = { Text(handle.labelId) },
                modifier = Modifier.testTag("top_boundary_handle_${handle.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    // 3 Precision Calibration Sliders
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Kalibrasi Presisi Batas Atas",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Kedalaman Lengkung & Sudut: ${draft.topBoundaryCurveDepthDp.roundToInt()} dp",
            style = MaterialTheme.typography.labelMedium
        )
        Slider(
            value = draft.topBoundaryCurveDepthDp,
            onValueChange = { onDraftChange(draft.copy(topBoundaryCurveDepthDp = it)) },
            valueRange = 8f..34f,
            modifier = Modifier.testTag("top_boundary_depth_slider")
        )
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Ketebalan Garis Tepi: ${String.format("%.1f", draft.topBoundaryThicknessDp)} dp",
            style = MaterialTheme.typography.labelMedium
        )
        Slider(
            value = draft.topBoundaryThicknessDp,
            onValueChange = { onDraftChange(draft.copy(topBoundaryThicknessDp = it)) },
            valueRange = 0.8f..4.2f,
            modifier = Modifier.testTag("top_boundary_thickness_slider")
        )
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Intensitas Cahaya & Bayangan: ${(draft.topBoundaryGlowStrength * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium
        )
        Slider(
            value = draft.topBoundaryGlowStrength,
            onValueChange = { onDraftChange(draft.copy(topBoundaryGlowStrength = it)) },
            valueRange = 0f..1f,
            modifier = Modifier.testTag("top_boundary_glow_slider")
        )
    }
}
