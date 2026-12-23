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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Pure GPU-accelerated opacity pulse (graphicsLayer only — zero layout/measure invalidations)
 * for 60fps+ skeleton loading placeholders.
 */
@Composable
fun rememberSkeletonPulseAlpha(): Float {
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
 * Cold-start Dashboard Skeleton Screen while live Cloud Firestore streams synchronize.
 */
@Composable
fun WorkspaceLoadingSkeleton(
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    var slowLoadingTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(3_000L)
        slowLoadingTimedOut = true
    }

    val pulseAlpha = rememberSkeletonPulseAlpha()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("workspace_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                        .graphicsLayer { alpha = pulseAlpha }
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
                SkeletonBlock(modifier = Modifier.width(140.dp), height = 12.dp, pulseAlpha = pulseAlpha)
                SkeletonBlock(modifier = Modifier.width(210.dp), height = 30.dp, cornerRadius = 10.dp, pulseAlpha = pulseAlpha)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkeletonBlock(modifier = Modifier.width(74.dp), height = 14.dp, pulseAlpha = pulseAlpha)
                    SkeletonBlock(modifier = Modifier.width(74.dp), height = 14.dp, pulseAlpha = pulseAlpha)
                    SkeletonBlock(modifier = Modifier.width(86.dp), height = 14.dp, pulseAlpha = pulseAlpha)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SkeletonStatCard(
                title = "Masuk Hari Ini",
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
            SkeletonStatCard(
                title = "Masuk Bulan Ini",
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SkeletonStatCard(
                title = "Pelanggan",
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
            SkeletonStatCard(
                title = "Jatuh Tempo Hari Ini",
                pulseAlpha = pulseAlpha,
                modifier = Modifier.weight(1f)
            )
        }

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
private fun SkeletonStatCard(
    title: String,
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
            SkeletonBlock(
                modifier = Modifier.fillMaxWidth(0.75f),
                height = 18.dp,
                pulseAlpha = pulseAlpha
            )
        }
    }
}
