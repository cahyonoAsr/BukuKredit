package com.bukukredit.bukukredit.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun iconForScreenCoverTheme(theme: ScreenCoverTheme): ImageVector = when (theme) {
    ScreenCoverTheme.FROST_CRYSTAL -> Icons.Rounded.AcUnit
    ScreenCoverTheme.CYBER_LIGHTNING -> Icons.Rounded.Bolt
    ScreenCoverTheme.AURORA_BOREALIS -> Icons.Rounded.AutoAwesome
    ScreenCoverTheme.MATRIX_DIGITAL_RAIN -> Icons.Rounded.Code
    ScreenCoverTheme.GOLDEN_EMBERS -> Icons.Rounded.LocalFireDepartment
    ScreenCoverTheme.DIGITAL_CLOCK_AMOLED -> Icons.Rounded.AccessTime
}

/**
 * Full-screen edge-to-edge animated idle cover overlay.
 * Supports 5 distinct procedural Canvas themes + 1 pure-black AMOLED digital clock theme,
 * real-time Indonesian clock/date, top-right close button, optional tap-anywhere unlock,
 * and a live bottom theme switcher when launched in Preview mode from Settings.
 */
@Composable
fun FullScreenIdleCoverOverlay(
    visible: Boolean,
    activeTheme: ScreenCoverTheme,
    prefs: ScreenCoverPreferences,
    isPreviewMode: Boolean,
    onSwitchPreviewTheme: (ScreenCoverTheme) -> Unit,
    onApplyPreviewTheme: (ScreenCoverTheme) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = visible) {
        onDismiss()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320)) + scaleIn(
            initialScale = 1.03f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.02f),
        modifier = modifier.fillMaxSize()
    ) {
        var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }

        val idLocale = remember { Locale.forLanguageTag("id-ID") }
        val hmFormat = remember(idLocale) { SimpleDateFormat("HH:mm", idLocale) }
        val secFormat = remember(idLocale) { SimpleDateFormat("ss", idLocale) }
        val dateFormat = remember(idLocale) { SimpleDateFormat("EEEE, dd MMMM yyyy", idLocale) }

        val nowDate = remember(nowMillis) { Date(nowMillis) }
        val timeHm = hmFormat.format(nowDate)
        val timeSec = secFormat.format(nowDate)
        val fullDateText = dateFormat.format(nowDate).replaceFirstChar { it.titlecase(idLocale) }
        val accentColor = Color(activeTheme.accentHex)
        val secondaryColor = Color(activeTheme.secondaryHex)

        val noRippleInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("full_screen_idle_cover_overlay")
                .clickable(
                    interactionSource = noRippleInteraction,
                    indication = null
                ) {
                    if (prefs.tapAnywhereToDismiss && !isPreviewMode) {
                        onDismiss()
                    }
                }
        ) {
            // 1. Full-screen edge-to-edge procedural animated Canvas (or pure #000000 AMOLED)
            ScreenCoverAnimatedBackdrop(
                theme = activeTheme,
                speed = prefs.animationSpeed,
                backdropOpacity = prefs.backdropOpacity,
                modifier = Modifier.fillMaxSize()
            )

            // 2. Top-right circular glass close (X) button (48dp touch target inside safe status bar)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (activeTheme.isAmoledClock) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        Color.Black.copy(alpha = 0.34f)
                    },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("screen_cover_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup penutup layar",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 3. Center Focal Content: AMOLED Digital Clock OR Frosted Glass Center Card
            if (activeTheme.isAmoledClock) {
                AmoledDigitalClockCenter(
                    timeHm = timeHm,
                    timeSec = timeSec,
                    showSeconds = prefs.showSeconds,
                    dateText = fullDateText,
                    minuteBucket = (nowMillis / 60_000L).toInt(),
                    tapAnywhereHint = prefs.tapAnywhereToDismiss && !isPreviewMode,
                    onContinue = onDismiss,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                AnimatedThemeGlassCenterCard(
                    theme = activeTheme,
                    accentColor = accentColor,
                    secondaryColor = secondaryColor,
                    showClockAndDate = prefs.showClockAndDate,
                    showSeconds = prefs.showSeconds,
                    timeHm = timeHm,
                    timeSec = timeSec,
                    dateText = fullDateText,
                    tapAnywhereHint = prefs.tapAnywhereToDismiss && !isPreviewMode,
                    onContinue = onDismiss,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )
            }

            // 4. Live Full-Screen Theme Switcher Bar when in Preview Mode from Settings
            if (isPreviewMode) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .testTag("screen_cover_preview_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pratinjau • ${activeTheme.labelId}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onApplyPreviewTheme(activeTheme)
                                    onDismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color(0xFF041019)
                                ),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("screen_cover_apply_preview_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pakai Tema", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScreenCoverTheme.entries.forEach { candidate ->
                                val selected = candidate == activeTheme
                                val chipAccent = Color(candidate.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        chipAccent.copy(alpha = 0.25f)
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) chipAccent else Color.White.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSwitchPreviewTheme(candidate) }
                                        .testTag("screen_cover_preview_chip_${candidate.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = iconForScreenCoverTheme(candidate),
                                            contentDescription = null,
                                            tint = if (candidate.isAmoledClock) Color.White else chipAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = candidate.labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedThemeGlassCenterCard(
    theme: ScreenCoverTheme,
    accentColor: Color,
    secondaryColor: Color,
    showClockAndDate: Boolean,
    showSeconds: Boolean,
    timeHm: String,
    timeSec: String,
    dateText: String,
    tapAnywhereHint: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF0A1424).copy(alpha = 0.56f),
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.52f),
                    accentColor.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.20f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .testTag("screen_cover_glass_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode pill badge (e.g. MODE BEKU, MODE BADAI, MODE AURORA, MODE SIBER, MODE BARA)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accentColor.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = iconForScreenCoverTheme(theme),
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = theme.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp,
                        color = secondaryColor
                    )
                }
            }

            // Glowing icon medallion
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, secondaryColor.copy(alpha = 0.45f)),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForScreenCoverTheme(theme),
                        contentDescription = theme.labelId,
                        tint = secondaryColor,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            if (showClockAndDate) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = timeHm,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 48.sp,
                        letterSpacing = (-1).sp,
                        color = Color.White,
                        modifier = Modifier.testTag("screen_cover_clock_text")
                    )
                    if (showSeconds) {
                        Text(
                            text = ":$timeSec",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = accentColor,
                            modifier = Modifier.padding(bottom = 8.dp, start = 2.dp)
                        )
                    }
                }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = theme.labelId,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = "Buku Kredit • ${theme.labelId}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color(0xFF04131E)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("screen_cover_continue_button")
            ) {
                Text(
                    text = theme.actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (tapAnywhereHint) {
                Text(
                    text = "Atau ketuk di mana saja untuk membuka kembali",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AmoledDigitalClockCenter(
    timeHm: String,
    timeSec: String,
    showSeconds: Boolean,
    dateText: String,
    minuteBucket: Int,
    tapAnywhereHint: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Gentle OLED anti-burn-in pixel shift cycling subtly every minute
    val shiftX = remember(minuteBucket) { ((minuteBucket % 7) - 3) * 4 }
    val shiftY = remember(minuteBucket) { (((minuteBucket / 7) % 5) - 2) * 5 }

    val pulseTransition = rememberInfiniteTransition(label = "amoled_clock_pulse")
    val barAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "amoled_bar_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .offset { IntOffset(shiftX, shiftY) }
            .testTag("screen_cover_amoled_clock"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "JAM DIGITAL • AMOLED HITAM",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = timeHm,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 72.sp,
                letterSpacing = (-2).sp,
                color = Color.White,
                modifier = Modifier.testTag("screen_cover_amoled_time_text")
            )
            if (showSeconds) {
                Text(
                    text = ":$timeSec",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    color = Color(0xFF38BDF8).copy(alpha = 0.92f),
                    modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
                )
            }
        }

        // Subtle breathing OLED accent line
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF38BDF8).copy(alpha = barAlpha),
                            Color.Transparent
                        )
                    )
                )
        )

        Text(
            text = dateText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )

        Text(
            text = "Buku Kredit",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.42f),
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onContinue,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White.copy(alpha = 0.06f),
                contentColor = Color.White
            ),
            modifier = Modifier
                .widthIn(min = 190.dp)
                .height(48.dp)
                .testTag("screen_cover_continue_button")
        ) {
            Text(
                text = "Lanjutkan",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (tapAnywhereHint) {
            Text(
                text = "Ketuk layar di mana saja untuk kembali",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.40f),
                textAlign = TextAlign.Center
            )
        }
    }
}
