package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.bukukredit.bukukredit.service.InAppSuperUserAlert
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.ui.theme.DisplayRefreshCoordinator
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetPopupExitEasing
import com.bukukredit.bukukredit.ui.theme.MonetPopupSilkyEasing

object InAppAlertQuickAction {
    const val MARK_READ = "mark_read"
    const val APPROVE_RENEWAL = "approve_renewal"
    const val REJECT_RENEWAL = "reject_renewal"
    const val APPROVE_REQUEST = "approve_request"
    const val REJECT_REQUEST = "reject_request"
    const val EXTEND_30 = "extend_30"
    const val OPEN_CHAT = "open_chat"
    const val ACCEPT_INVITE = "accept_invite"
    const val DOWNLOAD_UPDATE = "download_update"
}

/**
 * Floating heads-up notification overlay shown at the top of the screen with contextual quick actions:
 * - Chat: Inline "Balas Cepat" composer + preset chips + "Dibaca" + "Buka"
 * - Renewal: "Setujui (+X Hr)" + "Tolak" + "Cek Bukti"
 * - Registration: "Terima (+X Hr)" + "Tolak" + "Lihat"
 * - Expired License: "+30 Hari" + "Chat" + "Kelola"
 * - Workspace Invite: "Terima" + "Lihat"
 * - App Update: "Update & Install" + "Detail"
 */
@Composable
fun InAppSuperUserAlertOverlay(
    alert: InAppSuperUserAlert?,
    isMasterOwner: Boolean = false,
    queuedMoreCount: Int = 0,
    onOpen: (InAppSuperUserAlert) -> Unit,
    onQuickReplyChat: (InAppSuperUserAlert, String) -> Unit = { _, _ -> },
    onQuickAction: (InAppSuperUserAlert, String) -> Unit = { _, _ -> },
    onInteractionChanged: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showQuickReplyBox by remember(alert?.id) { mutableStateOf(false) }
    var quickReplyText by remember(alert?.id) { mutableStateOf("") }
    var dragOffsetY by remember(alert?.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(alert?.id) {
        if (alert != null) {
            DisplayRefreshCoordinator.pulseInteractionBoost()
        }
    }

    LaunchedEffect(alert?.id, showQuickReplyBox) {
        onInteractionChanged(alert != null && showQuickReplyBox)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = alert != null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 620f),
                initialOffsetY = { -(it * 0.85f).toInt() }
            ) + fadeIn(
                animationSpec = tween(durationMillis = 135, easing = MonetPopupSilkyEasing)
            ) + scaleIn(
                initialScale = 0.965f,
                animationSpec = tween(durationMillis = 175, easing = MonetPopupSilkyEasing)
            ),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 145, easing = MonetPopupExitEasing),
                targetOffsetY = { -(it * 0.85f).toInt() }
            ) + fadeOut(
                animationSpec = tween(durationMillis = 115, easing = MonetPopupExitEasing)
            ) + scaleOut(
                targetScale = 0.97f,
                animationSpec = tween(durationMillis = 140, easing = MonetPopupExitEasing)
            )
        ) {
            val current = alert ?: return@AnimatedVisibility
            val icon = when (current.destination) {
                ReminderNotificationHelper.DEST_SUPER_USER_CHAT -> Icons.Rounded.Forum
                ReminderNotificationHelper.DEST_SUPER_USER_RENEWALS -> Icons.Rounded.Payments
                ReminderNotificationHelper.DEST_SUPER_USER_REQUESTS -> Icons.Rounded.HowToReg
                ReminderNotificationHelper.DEST_SUPER_USER_LICENSES -> Icons.Rounded.TimerOff
                ReminderNotificationHelper.DEST_APP_UPDATE -> Icons.Rounded.SystemUpdate
                else -> Icons.Rounded.NotificationsActive
            }
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 10.dp,
                shadowElevation = 14.dp,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                    .pointerInput(current.id, showQuickReplyBox) {
                        if (!showQuickReplyBox) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetY < -85f) {
                                        dragOffsetY = 0f
                                        onDismiss()
                                    } else {
                                        dragOffsetY = 0f
                                    }
                                },
                                onDragCancel = { dragOffsetY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    val next = (dragOffsetY + dragAmount).coerceAtMost(12f)
                                    dragOffsetY = next
                                }
                            )
                        }
                    }
                    .clickable {
                        if (!showQuickReplyBox) onOpen(current)
                    }
                    .testTag("in_app_super_user_alert_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Top info row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "Notifikasi Super User",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = current.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (queuedMoreCount > 0) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "+$queuedMoreCount lagi",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = current.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                showQuickReplyBox = false
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("in_app_alert_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup notifikasi",
                                tint = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Contextual Quick Response Actions Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (current.destination) {
                            ReminderNotificationHelper.DEST_SUPER_USER_CHAT -> {
                                Button(
                                    onClick = { showQuickReplyBox = !showQuickReplyBox },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_quick_reply_toggle")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Balas Cepat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                if (current.entityId.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.MARK_READ) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_mark_read_button")
                                    ) {
                                        Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Dibaca", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.4f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.inverseOnSurface),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Buka", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            ReminderNotificationHelper.DEST_SUPER_USER_RENEWALS -> {
                                if (isMasterOwner && current.entityId.isNotBlank()) {
                                    val daysLabel = if (current.actionDays > 0) " (+${current.actionDays} Hr)" else ""
                                    Button(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.APPROVE_RENEWAL) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.InflowGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_approve_renewal_button")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Setujui$daysLabel", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.REJECT_RENEWAL) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.errorContainer),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_reject_renewal_button")
                                    ) {
                                        Text("Tolak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Cek Bukti", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }

                            ReminderNotificationHelper.DEST_SUPER_USER_REQUESTS -> {
                                if (isMasterOwner && current.entityId.isNotBlank()) {
                                    val daysLabel = if (current.actionDays > 0) " (+${current.actionDays} Hr)" else ""
                                    Button(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.APPROVE_REQUEST) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.InflowGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_approve_request_button")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Terima$daysLabel", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.REJECT_REQUEST) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.errorContainer),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_reject_request_button")
                                    ) {
                                        Text("Tolak", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Lihat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }

                            ReminderNotificationHelper.DEST_SUPER_USER_LICENSES -> {
                                if (isMasterOwner && current.entityId.isNotBlank()) {
                                    Button(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.EXTEND_30) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.InflowGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_extend_30_button")
                                    ) {
                                        Text("+30 Hari", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    FilledTonalButton(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.OPEN_CHAT) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_chat_license_button")
                                    ) {
                                        Text("Chat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.4f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.inverseOnSurface),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Kelola", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            ReminderNotificationHelper.DEST_WORKSPACE_INVITES -> {
                                if (current.entityId.isNotBlank()) {
                                    Button(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.ACCEPT_INVITE) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.InflowGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_accept_invite_button")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Terima", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Lihat", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            ReminderNotificationHelper.DEST_APP_UPDATE -> {
                                if (!current.actionUrl.isNullOrBlank()) {
                                    Button(
                                        onClick = { onQuickAction(current, InAppAlertQuickAction.DOWNLOAD_UPDATE) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("in_app_alert_download_update_button")
                                    ) {
                                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Update & Install", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Detail", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            else -> {
                                FilledTonalButton(
                                    onClick = { onOpen(current) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("in_app_alert_open_button")
                                ) {
                                    Text("Buka", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Expandable inline Quick Reply composer for Chat alerts
                    AnimatedVisibility(
                        visible = showQuickReplyBox && current.destination == ReminderNotificationHelper.DEST_SUPER_USER_CHAT,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 160, easing = MonetPopupSilkyEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 120, easing = MonetPopupSilkyEasing)),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 130, easing = MonetPopupExitEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 95, easing = MonetPopupExitEasing))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Siap!", "Terima kasih", "Sebentar dicek ya").forEach { quickChip ->
                                    SuggestionChip(
                                        onClick = {
                                            onQuickReplyChat(current, quickChip)
                                            showQuickReplyBox = false
                                            quickReplyText = ""
                                        },
                                        label = {
                                            Text(
                                                text = quickChip,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.inverseOnSurface
                                            )
                                        },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = quickReplyText,
                                    onValueChange = { if (it.length <= 500) quickReplyText = it },
                                    placeholder = {
                                        Text(
                                            text = "Ketik balasan cepat...",
                                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.65f)
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            val txt = quickReplyText.trim()
                                            if (txt.isNotEmpty()) {
                                                onQuickReplyChat(current, txt)
                                                showQuickReplyBox = false
                                                quickReplyText = ""
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.inverseOnSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.inverseOnSurface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.45f),
                                        cursorColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("in_app_alert_quick_reply_input")
                                )
                                FilledIconButton(
                                    onClick = {
                                        val txt = quickReplyText.trim()
                                        if (txt.isNotEmpty()) {
                                            onQuickReplyChat(current, txt)
                                            showQuickReplyBox = false
                                            quickReplyText = ""
                                        }
                                    },
                                    enabled = quickReplyText.isNotBlank(),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("in_app_alert_quick_reply_send")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Kirim balasan cepat"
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
