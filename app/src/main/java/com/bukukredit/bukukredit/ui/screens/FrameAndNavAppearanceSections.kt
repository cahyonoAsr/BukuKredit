package com.bukukredit.bukukredit.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.FrameColorPreset
import com.bukukredit.bukukredit.data.preferences.FramePressEffectPreset
import com.bukukredit.bukukredit.data.preferences.FrameStylePreset
import com.bukukredit.bukukredit.data.preferences.NavBarSlideEffectPreset
import com.bukukredit.bukukredit.data.preferences.NavBarStylePreset
import com.bukukredit.bukukredit.data.preferences.NavIndicatorStylePreset
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.BukuKreditTheme
import com.bukukredit.bukukredit.ui.theme.StyledBottomNavBar
import com.bukukredit.bukukredit.ui.theme.StyledNavTabSpec
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.glassAndFrameOverlay
import com.bukukredit.bukukredit.ui.theme.resolveFrameColor
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import kotlin.math.roundToInt

/**
 * Deep Bottom Navigation Bar Customization Section:
 * - Interactive live 3-tab StyledBottomNavBar preview (tap tabs live to feel press & indicator effects!)
 * - 8 Bottom Navigation Bar Styles
 * - 5 Active Indicator Shapes (all keeping icon names visible!)
 * - Navigation bar elevation/shadow slider & blur/bounce switches
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeepNavBarSettingsSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    var previewSelectedTab by remember { mutableIntStateOf(0) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.ViewCarousel, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Pengaturan Gaya Navigasi Bawah", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }

    // Live Interactive Bottom Nav Preview
    BukuKreditTheme(appearance = draft) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(MaterialTheme.shapes.large)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
        ) {
            AnimatedAmbientBackdrop(appearance = draft.copy(blurBackdropEnabled = true))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                StyledBottomNavBar(
                    tabs = listOf(
                        StyledNavTabSpec(
                            id = "prev_home",
                            label = "Beranda",
                            icon = Icons.Rounded.Home,
                            selected = previewSelectedTab == 0,
                            onClick = { previewSelectedTab = 0 }
                        ),
                        StyledNavTabSpec(
                            id = "prev_credit",
                            label = "Kredit",
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            selected = previewSelectedTab == 1,
                            onClick = { previewSelectedTab = 1 }
                        ),
                        StyledNavTabSpec(
                            id = "prev_report",
                            label = "Laporan",
                            icon = Icons.Rounded.Assessment,
                            selected = previewSelectedTab == 2,
                            onClick = { previewSelectedTab = 2 }
                        )
                    ),
                    appearance = draft
                )
            }
        }
    }
    Text(
        text = "Ketuk atau geser jari ke kiri/kanan pada pratinjau di atas untuk mencoba langsung efek geser & indikatornya.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Text("Gaya Bar Navigasi Bawah (${NavBarStylePreset.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NavBarStylePreset.entries.forEach { nav ->
            FilterChip(
                selected = draft.navBarStyle == nav,
                onClick = { onDraftChange(draft.copy(navBarStyle = nav)) },
                label = { Text(nav.labelId) },
                modifier = Modifier.testTag("nav_style_${nav.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Text("Bentuk Indikator Tab Aktif (${NavIndicatorStylePreset.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NavIndicatorStylePreset.entries.forEach { ind ->
            FilterChip(
                selected = draft.navIndicatorStyle == ind,
                onClick = { onDraftChange(draft.copy(navIndicatorStyle = ind)) },
                label = { Text(ind.labelId) },
                modifier = Modifier.testTag("nav_indicator_${ind.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Text("Efek Geser Dok Navigasi Bawah (${NavBarSlideEffectPreset.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NavBarSlideEffectPreset.entries.forEach { slide ->
            FilterChip(
                selected = draft.navSlideEffect == slide,
                onClick = { onDraftChange(draft.copy(navSlideEffect = slide)) },
                label = { Text(slide.labelId) },
                modifier = Modifier.testTag("nav_slide_effect_${slide.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Bayangan / Elevasi Bar Navigasi: ${draft.navBarElevationDp.roundToInt()} dp",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = draft.navBarElevationDp,
            onValueChange = { onDraftChange(draft.copy(navBarElevationDp = it)) },
            valueRange = 0f..16f,
            modifier = Modifier.testTag("nav_bar_elevation_slider")
        )
    }

    FrameToggleRow(
        title = "Terapkan Kaca Transparan pada Bar Bawah",
        subtitle = "Bar navigasi menyatu dengan cahaya latar & efek pantulan kaca",
        checked = draft.blurNavBarEnabled,
        onCheckedChange = { onDraftChange(draft.copy(blurNavBarEnabled = it)) }
    )
    FrameToggleRow(
        title = "Animasi Ikon Navigasi Membal",
        subtitle = "Ikon membesar, terangkat halus & sedikit berayun saat dipilih",
        checked = draft.navIconBounceEnabled,
        onCheckedChange = { onDraftChange(draft.copy(navIconBounceEnabled = it)) }
    )
}

/**
 * Deep Frame / Border, Frame Color, and Frame Press Effect Customization Section:
 * - Interactive tap-to-test frame card preview
 * - 9 Frame Styles, 10 Frame Colors (with live swatches), 7 Frame Press Effects
 * - Frame Width (0.5..3.5dp) & Frame Glow Strength (0..100%) sliders
 * - 7 Card Surface Styles
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeepFrameSettingsSection(
    draft: AppAppearancePreferences,
    onDraftChange: (AppAppearancePreferences) -> Unit
) {
    var tapCount by remember { mutableIntStateOf(0) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.BorderStyle, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Gaya Bingkai, Warna & Efek Tekan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }

    // Live Interactive Tap-to-Test Frame Preview
    BukuKreditTheme(appearance = draft) {
        val colorScheme = MaterialTheme.colorScheme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .clip(MaterialTheme.shapes.large)
                .border(1.dp, colorScheme.outlineVariant, MaterialTheme.shapes.large)
        ) {
            AnimatedAmbientBackdrop(appearance = draft.copy(blurBackdropEnabled = true))
            val radiusDp = draft.cornerStyle.baseRadiusDp.dp
            Surface(
                color = colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                border = cardBorderForAppearance(draft),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .tactilePressScale()
                    .clip(MaterialTheme.shapes.medium)
                    .glassAndFrameOverlay(draft, colorScheme, cornerRadiusDp = radiusDp)
                    .clickable { tapCount += 1 }
                    .testTag("frame_preview_tap_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ketuk Kartu Ini (Tes Efek Tekan)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${draft.frameStyle.labelId} • ${draft.frameColorPreset.labelId} • ${draft.framePressEffect.labelId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (draft.frameColorPreset == FrameColorPreset.AUTO_THEME) colorScheme.primary else resolveFrameColor(draft, colorScheme),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    Text("Gaya Bingkai (${FrameStylePreset.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FrameStylePreset.entries.forEach { style ->
            FilterChip(
                selected = draft.frameStyle == style,
                onClick = { onDraftChange(draft.copy(frameStyle = style)) },
                label = { Text(style.labelId) },
                modifier = Modifier.testTag("frame_style_${style.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Text("Warna Bingkai & Pendaran (${FrameColorPreset.entries.size} Warna)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FrameColorPreset.entries.forEach { fc ->
            FilterChip(
                selected = draft.frameColorPreset == fc,
                onClick = { onDraftChange(draft.copy(frameColorPreset = fc)) },
                leadingIcon = {
                    val swatchModifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .border(0.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    if (fc == FrameColorPreset.RAINBOW_GRADIENT) {
                        Box(
                            modifier = swatchModifier.background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF00E5FF), Color(0xFFFF2E93), Color(0xFFFFC107), Color(0xFF00E676))
                                )
                            )
                        )
                    } else {
                        val swatchCol = when (fc) {
                            FrameColorPreset.AUTO_THEME -> MaterialTheme.colorScheme.outlineVariant
                            FrameColorPreset.PRIMARY_ACCENT -> MaterialTheme.colorScheme.primary
                            else -> Color(fc.hex)
                        }
                        Box(modifier = swatchModifier.background(swatchCol))
                    }
                },
                label = { Text(fc.labelId) },
                modifier = Modifier.testTag("frame_color_${fc.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Efek Tekan Bingkai & Tab (${FramePressEffectPreset.entries.size} Efek)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FramePressEffectPreset.entries.forEach { effect ->
            FilterChip(
                selected = draft.framePressEffect == effect,
                onClick = { onDraftChange(draft.copy(framePressEffect = effect, pressBounceEnabled = true)) },
                label = { Text(effect.labelId) },
                modifier = Modifier.testTag("frame_press_${effect.name.lowercase()}")
            )
        }
    }

    HorizontalDivider()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Ketebalan Garis Bingkai: ${String.format("%.1f", draft.frameWidthDp)} dp",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = draft.frameWidthDp,
            onValueChange = { onDraftChange(draft.copy(frameWidthDp = it)) },
            valueRange = 0.5f..3.5f,
            modifier = Modifier.testTag("frame_width_slider")
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Intensitas Cahaya / Glow Bingkai: ${(draft.frameGlowStrength * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = draft.frameGlowStrength,
            onValueChange = { onDraftChange(draft.copy(frameGlowStrength = it)) },
            valueRange = 0f..1f,
            modifier = Modifier.testTag("frame_glow_slider")
        )
    }

    HorizontalDivider()

    Text("Gaya Permukaan Kartu (${CardStylePreset.entries.size} Pilihan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CardStylePreset.entries.forEach { cs ->
            FilterChip(
                selected = draft.cardStyle == cs,
                onClick = { onDraftChange(draft.copy(cardStyle = cs)) },
                label = { Text(cs.labelId) },
                modifier = Modifier.testTag("card_style_${cs.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun FrameToggleRow(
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
