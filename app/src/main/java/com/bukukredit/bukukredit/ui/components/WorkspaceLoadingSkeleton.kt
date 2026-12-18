package com.bukukredit.bukukredit.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.cache.CachedDashboardSnapshot
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.AdaptiveBatteryProfile
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.delay

/**
 * Pure GPU-accelerated opacity pulse (graphicsLayer only — zero layout/measure invalidations)
 * for 60fps+ skeleton loading placeholders.
 */
@Composable
fun rememberSkeletonPulseAlpha(): Float {
    val perfSnap by AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()
    val guardianSnap by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
    val reduceMotionForBattery = perfSnap.powerSaveModeActive ||
        perfSnap.thermalThrottleActive ||
        guardianSnap.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO
    if (reduceMotionForBattery) {
        return 0.62f
    }
    val transition = rememberInfiniteTransition(label = "gpu_skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gpu_skeleton_alpha"
    )
    return alpha
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    cornerRadius: Dp = 8.dp,
    pulseAlpha: Float,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .graphicsLayer { alpha = pulseAlpha }
            .background(color)
    )
}

/**
 * Instant cold-start Dashboard Skeleton Screen.
 * When a [cachedSnapshot] from a prior visit is available, real cached KPI numbers appear
 * immediately (0ms perceived boot) while live Firestore streams synchronize in the background.
 */
@Composable
fun WorkspaceLoadingSkeleton(
    cachedSnapshot: CachedDashboardSnapshot?,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    var slowLoadingTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(8_000L)
        slowLoadingTimedOut = true
    }

    val pulseAlpha = rememberSkeletonPulseAlpha()
    val isHutang = cachedSnapshot?.isHutangMode == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("workspace_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row (instant cached store title or skeleton bar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .graphicsLayer { alpha = if (cachedSnapshot != null) 1f else pulseAlpha }
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (cachedSnapshot != null) {
                        Text(
                            text = cachedSnapshot.storeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Cache instan aktif • Menyinkronkan data terbaru...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        SkeletonBlock(
                            modifier = Modifier.width(150.dp),
                            height = 18.dp,
                            pulseAlpha = pulseAlpha
                        )
                        SkeletonBlock(
                            modifier = Modifier.width(195.dp),
                            height = 12.dp,
                            pulseAlpha = pulseAlpha
                        )
                    }
                }
            }
        }

        // Hero KPI Card
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cachedSnapshot != null) {
                    Text(
                        text = if (isHutang) "Total Piutang Aktif (Cache)" else "Total Sisa Piutang Kredit (Cache)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = FormatUtils.formatRupiah(cachedSnapshot.totalOutstandingReceivables),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Aktif: ${cachedSnapshot.activeCreditsCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Lunas: ${cachedSnapshot.paidOffCreditsCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LedgerTokens.InflowGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Terlambat: ${cachedSnapshot.overdueCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (cachedSnapshot.overdueCount > 0) LedgerTokens.OutflowRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    SkeletonBlock(modifier = Modifier.width(140.dp), height = 12.dp, pulseAlpha = pulseAlpha)
                    SkeletonBlock(modifier = Modifier.width(210.dp), height = 30.dp, cornerRadius = 10.dp, pulseAlpha = pulseAlpha)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonBlock(modifier = Modifier.width(74.dp), height = 14.dp, pulseAlpha = pulseAlpha)
                        SkeletonBlock(modifier = Modifier.width(74.dp), height = 14.dp, pulseAlpha = pulseAlpha)
                        SkeletonBlock(modifier = Modifier.width(86.dp), height = 14.dp, pulseAlpha = pulseAlpha)
                    }
                }
            }
        }

        // 2x2 Summary KPI Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CachedOrSkeletonStatCard(
                title = "Masuk Hari Ini",
                value = cachedSnapshot?.let { FormatUtils.formatRupiah(it.todayInflow) },
                accent = LedgerTokens.InflowGreen,
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
            CachedOrSkeletonStatCard(
                title = "Masuk Bulan Ini",
                value = cachedSnapshot?.let { FormatUtils.formatRupiah(it.monthInflow) },
                accent = MaterialTheme.colorScheme.primary,
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CachedOrSkeletonStatCard(
                title = if (isHutang) "Debitur" else "Pelanggan",
                value = cachedSnapshot?.let { "${it.customersCount} data" },
                accent = MaterialTheme.colorScheme.secondary,
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
            CachedOrSkeletonStatCard(
                title = "Jatuh Tempo Hari Ini",
                value = cachedSnapshot?.let { "${it.dueTodayCount} tagihan" },
                accent = LedgerTokens.DueSoonAmber,
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Action Pills Skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) {
                SkeletonBlock(
                    modifier = Modifier.weight(1f),
                    height = 42.dp,
                    cornerRadius = 14.dp,
                    pulseAlpha = pulseAlpha
                )
            }
        }

        // Incoming Live List Rows Skeleton
        SkeletonBlock(modifier = Modifier.width(155.dp), height = 14.dp, pulseAlpha = pulseAlpha)
        repeat(3) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBlock(
                        modifier = Modifier.size(40.dp),
                        height = 40.dp,
                        cornerRadius = 20.dp,
                        pulseAlpha = pulseAlpha
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.68f), height = 14.dp, pulseAlpha = pulseAlpha)
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.45f), height = 11.dp, pulseAlpha = pulseAlpha)
                    }
                    SkeletonBlock(modifier = Modifier.width(68.dp), height = 16.dp, pulseAlpha = pulseAlpha)
                }
            }
        }

        if (slowLoadingTimedOut) {
            OutlinedButton(
                onClick = {
                    slowLoadingTimedOut = false
                    onRetrySync()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("loading_slow_retry_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Koneksi Lambat • Muat Ulang & Sinkron")
            }
        }
    }
}

@Composable
private fun CachedOrSkeletonStatCard(
    title: String,
    value: String?,
    accent: Color,
    pulseAlpha: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                SkeletonBlock(
                    modifier = Modifier.fillMaxWidth(0.75f),
                    height = 18.dp,
                    pulseAlpha = pulseAlpha
                )
            }
        }
    }
}

/**
 * Compact GPU-accelerated skeleton shown for the brief moment before Gemini 4 Neon
 * emits its very first streamed token.
 */
@Composable
fun AiStreamingSkeletonPlaceholder(
    modelLabel: String,
    modifier: Modifier = Modifier
) {
    val pulseAlpha = rememberSkeletonPulseAlpha()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { alpha = pulseAlpha }
                )
                Text(
                    text = "Menghubungkan streaming $modelLabel...",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.92f), height = 12.dp, pulseAlpha = pulseAlpha)
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.78f), height = 12.dp, pulseAlpha = pulseAlpha)
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.55f), height = 12.dp, pulseAlpha = pulseAlpha)
        }
    }
}
