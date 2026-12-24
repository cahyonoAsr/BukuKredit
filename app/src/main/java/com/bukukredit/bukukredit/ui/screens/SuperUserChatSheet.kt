package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.MonetPopupExitEasing
import com.bukukredit.bukukredit.ui.theme.MonetPopupSilkyEasing
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior

private val ReadReceiptBlue = Color(0xFF2563EB)

private data class SuperUserChatRecipient(
    val email: String,
    val label: String,
    val isBroadcast: Boolean,
    val unreadCount: Int = 0,
    val lastTimestampMillis: Long = 0L
)

/**
 * Real-time Super User Chat modal bottom sheet with:
 * - Single check (✓ belum dibaca) & double blue check (✓✓ sudah dibaca) read receipts
 * - Photo, Video & Camera capture attachments (zero broad storage permissions)
 * - Automatic read-receipt marking when viewing incoming messages
 * - Master Owner auto-reply status indicator
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperUserChatSheet(
    data: LedgerWorkspaceData,
    currentGoogleEmail: String,
    initialRecipientEmail: String? = null,
    onSendMessage: (
        targetEmail: String,
        targetName: String,
        messageText: String,
        media: PendingChatMedia?,
        onSent: () -> Unit
    ) -> Unit,
    onMarkMessagesRead: (List<String>) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    if (data.currentRole != WorkspaceRole.SUPER_USER) {
        onDismiss()
        return
    }

    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseCorner = (appearance.cornerStyle.baseRadiusDp + 8).coerceIn(14, 30).dp
    val isMaster = data.isMasterGoogleOwner
    val cleanSelfEmail = currentGoogleEmail.trim().lowercase()

    // Build recipient list for Master Owner (ALL + registered licenses + senders, sorted by unread then recent)
    val masterRecipients = remember(isMaster, data.superUserLicenses, data.superUserChats, cleanSelfEmail) {
        if (!isMaster) {
            emptyList()
        } else {
            val unreadByEmail = HashMap<String, Int>()
            val lastTsByEmail = HashMap<String, Long>()
            var broadcastLastTs = 0L
            data.superUserChats.forEach { msg ->
                val ts = msg.effectiveTimestampMillis()
                if (msg.isBroadcastMessage()) {
                    if (ts > broadcastLastTs) broadcastLastTs = ts
                } else {
                    val peer = if (!msg.isFromMaster()) {
                        msg.senderEmail.trim().lowercase()
                    } else {
                        msg.targetEmail.trim().lowercase()
                    }
                    if (peer.isNotEmpty()) {
                        if (ts > (lastTsByEmail[peer] ?: 0L)) lastTsByEmail[peer] = ts
                        val isUnreadIncoming = !msg.isFromMaster() &&
                            !msg.senderEmail.equals(cleanSelfEmail, ignoreCase = true) &&
                            cleanSelfEmail.contains("@") &&
                            !msg.isReadBy(cleanSelfEmail)
                        if (isUnreadIncoming) {
                            unreadByEmail[peer] = (unreadByEmail[peer] ?: 0) + 1
                        }
                    }
                }
            }

            val broadcastItem = SuperUserChatRecipient(
                email = StaffAuthConstants.SUPER_USER_CHAT_ALL,
                label = "Semua Super User",
                isBroadcast = true,
                unreadCount = 0,
                lastTimestampMillis = broadcastLastTs
            )
            val seen = mutableSetOf(
                StaffAuthConstants.SUPER_USER_CHAT_ALL.lowercase(),
                StaffAuthConstants.SUPER_USER_ID.lowercase()
            )
            val peers = mutableListOf<SuperUserChatRecipient>()
            data.superUserLicenses.forEach { lic ->
                val clean = lic.email.trim().lowercase()
                if (clean.isNotEmpty() && seen.add(clean)) {
                    peers.add(
                        SuperUserChatRecipient(
                            email = clean,
                            label = lic.displayName.ifBlank { clean.substringBefore("@") },
                            isBroadcast = false,
                            unreadCount = unreadByEmail[clean] ?: 0,
                            lastTimestampMillis = lastTsByEmail[clean] ?: 0L
                        )
                    )
                }
            }
            data.superUserChats.forEach { msg ->
                val candidate = if (!msg.isFromMaster()) {
                    msg.senderEmail.trim().lowercase() to msg.senderName
                } else if (!msg.isBroadcastMessage()) {
                    msg.targetEmail.trim().lowercase() to msg.targetName
                } else {
                    "" to ""
                }
                if (candidate.first.isNotEmpty() && seen.add(candidate.first)) {
                    peers.add(
                        SuperUserChatRecipient(
                            email = candidate.first,
                            label = candidate.second.ifBlank { candidate.first.substringBefore("@") },
                            isBroadcast = false,
                            unreadCount = unreadByEmail[candidate.first] ?: 0,
                            lastTimestampMillis = lastTsByEmail[candidate.first] ?: 0L
                        )
                    )
                }
            }
            val sortedPeers = peers.sortedWith(
                compareByDescending<SuperUserChatRecipient> { it.unreadCount }
                    .thenByDescending { it.lastTimestampMillis }
                    .thenBy { it.label.lowercase() }
            )
            listOf(broadcastItem) + sortedPeers
        }
    }

    var recipientSearchQuery by remember { mutableStateOf("") }
    val filteredMasterRecipients = remember(masterRecipients, recipientSearchQuery) {
        val q = recipientSearchQuery.trim()
        if (q.isEmpty()) {
            masterRecipients
        } else {
            masterRecipients.filter { r ->
                r.isBroadcast ||
                    r.label.contains(q, ignoreCase = true) ||
                    r.email.contains(q, ignoreCase = true)
            }
        }
    }

    var selectedRecipientEmail by remember(isMaster, initialRecipientEmail) {
        val resolvedInitial = if (isMaster) {
            val cleaned = initialRecipientEmail?.trim().orEmpty()
            when {
                cleaned.isBlank() || cleaned.equals(StaffAuthConstants.SUPER_USER_CHAT_ALL, ignoreCase = true) ->
                    StaffAuthConstants.SUPER_USER_CHAT_ALL
                else -> cleaned.lowercase()
            }
        } else {
            StaffAuthConstants.SUPER_USER_ID
        }
        mutableStateOf(resolvedInitial)
    }

    val selectedRecipient = remember(selectedRecipientEmail, masterRecipients, isMaster) {
        if (isMaster) {
            masterRecipients.firstOrNull {
                it.email.equals(selectedRecipientEmail, ignoreCase = true)
            } ?: SuperUserChatRecipient(
                email = StaffAuthConstants.SUPER_USER_CHAT_ALL,
                label = "Semua Super User",
                isBroadcast = true
            )
        } else {
            SuperUserChatRecipient(
                email = StaffAuthConstants.SUPER_USER_ID,
                label = "Admin Utama",
                isBroadcast = false
            )
        }
    }

    // Track currently viewed thread so alerts from OTHER Super Users still pop up as floating banners
    DisposableEffect(selectedRecipient.email) {
        SuperUserBackgroundNotificationEngine.activeOpenChatRecipientEmail = selectedRecipient.email
        onDispose {
            SuperUserBackgroundNotificationEngine.activeOpenChatRecipientEmail = null
        }
    }

    val visibleMessages = remember(data.superUserChats, isMaster, selectedRecipient) {
        if (!isMaster) {
            data.superUserChats
        } else if (selectedRecipient.isBroadcast) {
            data.superUserChats
        } else {
            data.superUserChats.filter { msg ->
                msg.isBroadcastMessage() || msg.belongsToThreadWith(selectedRecipient.email)
            }
        }
    }

    var draftText by remember { mutableStateOf("") }
    var sendInFlight by remember { mutableStateOf(false) }
    LaunchedEffect(sendInFlight) {
        if (sendInFlight) {
            kotlinx.coroutines.delay(4_000L)
            sendInFlight = false
        }
    }
    var pendingMedia by remember { mutableStateOf<PendingChatMedia?>(null) }
    var showMediaTray by remember { mutableStateOf(false) }
    var viewingPhotoMessage by remember { mutableStateOf<SuperUserChatMessage?>(null) }
    var viewingVideoMessage by remember { mutableStateOf<SuperUserChatMessage?>(null) }
    var pendingDeleteMessage by remember { mutableStateOf<SuperUserChatMessage?>(null) }
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    // Automatically mark visible unread incoming messages as read so sender sees double blue checkmarks
    LaunchedEffect(visibleMessages, cleanSelfEmail) {
        if (cleanSelfEmail.contains("@")) {
            val unreadIncomingIds = visibleMessages.filter { msg ->
                val isOwn = msg.senderEmail.equals(cleanSelfEmail, ignoreCase = true) ||
                    (isMaster && msg.isFromMaster())
                !isOwn && msg.id.isNotBlank() && !msg.isReadBy(cleanSelfEmail)
            }.map { it.id }
            if (unreadIncomingIds.isNotEmpty()) {
                onMarkMessagesRead(unreadIncomingIds)
            }
        }
    }

    LaunchedEffect(visibleMessages.size, selectedRecipient.email) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    val dialogProperties = remember(isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
            usePlatformDefaultWidth = false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = dialogProperties
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        MonetPopupContainer(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp)
                .fillMaxHeight(0.86f)
                .imePadding()
                .testTag("super_user_chat_sheet"),
            cornerRadiusDp = baseCorner,
            shape = RoundedCornerShape(baseCorner)
        ) {
            val scheme = MaterialTheme.colorScheme
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // === FIXED FLOATING POPUP HEADER ===
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isMaster) Icons.Rounded.Campaign else Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isMaster) "Chat Semua Super User" else "Pesan Admin Utama",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isMaster && data.superUserBillingConfig?.autoReplyEnabled == true) {
                                    Surface(
                                        color = LedgerTokens.InflowGreen.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = LedgerTokens.InflowGreen,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Auto-Balas",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = LedgerTokens.InflowGreen
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (isMaster) {
                                    "Kirim teks, foto, video & cek status dibaca (✓ / ✓✓)"
                                } else {
                                    "Admin Utama • Teks, Foto, Video & Status Dibaca"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_super_user_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup Chat",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }

                if (isMaster) {
                    if (masterRecipients.size > 6) {
                        OutlinedTextField(
                            value = recipientSearchQuery,
                            onValueChange = { if (it.length <= 60) recipientSearchQuery = it },
                            placeholder = { Text("Cari Super User (${masterRecipients.size - 1})...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                if (recipientSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { recipientSearchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("super_user_chat_recipient_search")
                        )
                    }
                    // Exclusive Master Owner recipient selector: "Semua Super User" + every Super User
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("super_user_chat_recipient_row")
                    ) {
                        items(filteredMasterRecipients, key = { it.email }) { recipient ->
                            val isSelected = selectedRecipient.email.equals(recipient.email, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedRecipientEmail = recipient.email },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (recipient.isBroadcast) Icons.Rounded.Campaign else Icons.Rounded.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = recipient.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (recipient.unreadCount > 0) {
                                            Surface(
                                                color = LedgerTokens.OutflowRed,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = recipient.unreadCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("chat_recipient_chip_${recipient.email}")
                            )
                        }
                    }
                } else {
                    Surface(
                        color = scheme.secondaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = scheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Anda dapat mengirim pesan, foto, video, atau kamera langsung ke Admin Utama.",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = 0.08f),
                                    scheme.primary.copy(alpha = 0.34f),
                                    scheme.tertiary.copy(alpha = 0.30f),
                                    scheme.primary.copy(alpha = 0.08f)
                                )
                            )
                        )
                )

            // Message Thread
            if (visibleMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isMaster) {
                                if (selectedRecipient.isBroadcast) {
                                    "Belum ada pesan chat ke Super User"
                                } else {
                                    "Belum ada percakapan dengan ${selectedRecipient.label}"
                                }
                            } else {
                                "Belum ada pesan dari Admin Utama"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Tulis pesan atau ketuk ikon kamera untuk mengirim foto & video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("super_user_chat_message_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    flingBehavior = rememberSmoothVerticalFlingBehavior()
                ) {
                    items(visibleMessages, key = { it.id.ifBlank { "${it.sentAtMillis}_${it.senderUid}" } }) { msg ->
                        val isOwnMessage = msg.senderEmail.equals(cleanSelfEmail, ignoreCase = true) ||
                            (isMaster && msg.isFromMaster())
                        SuperUserChatBubble(
                            message = msg,
                            isOwnMessage = isOwnMessage,
                            canDelete = isMaster || isOwnMessage,
                            onOpenPhoto = { viewingPhotoMessage = msg },
                            onOpenVideo = { viewingVideoMessage = msg },
                            onDeleteClick = { pendingDeleteMessage = msg }
                        )
                    }
                }
            }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = 0.08f),
                                    scheme.primary.copy(alpha = 0.34f),
                                    scheme.tertiary.copy(alpha = 0.30f),
                                    scheme.primary.copy(alpha = 0.08f)
                                )
                            )
                        )
                )

                // === PINNED BOTTOM COMPOSER ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedRecipient.isBroadcast) Icons.Rounded.Campaign else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (selectedRecipient.isBroadcast) scheme.primary else LedgerTokens.InflowGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isMaster) {
                                if (selectedRecipient.isBroadcast) {
                                    "Tujuan: Semua Super User (Siaran)"
                                } else {
                                    "Tujuan: ${selectedRecipient.label} (${selectedRecipient.email})"
                                }
                            } else {
                                "Balas privat ke Admin Utama"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedRecipient.isBroadcast) scheme.primary else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedVisibility(
                        visible = showMediaTray,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 165, easing = MonetPopupSilkyEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 120, easing = MonetPopupSilkyEasing)),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 130, easing = MonetPopupExitEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 95, easing = MonetPopupExitEasing))
                    ) {
                        ChatMediaAttachmentBar(
                            onMediaReady = { ready ->
                                pendingMedia = ready
                                showMediaTray = false
                            },
                            onMessage = onMessage
                        )
                    }

                    val currentMedia = pendingMedia
                    if (currentMedia != null) {
                        PendingChatMediaPreviewCard(
                            media = currentMedia,
                            onRemove = { pendingMedia = null }
                        )
                    }

                    if (draftText.isBlank() && pendingMedia == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Siap!", "Terima kasih", "Mohon ditunggu", "Sudah diproses ✅", "Bisa kirim bukti?").forEach { preset ->
                                SuggestionChip(
                                    onClick = { draftText = preset },
                                    label = {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    val dispatchSend: () -> Unit = {
                        val textToSend = draftText.trim()
                        val mediaToSend = pendingMedia
                        if (!sendInFlight && (textToSend.isNotEmpty() || mediaToSend != null)) {
                            sendInFlight = true
                            val targetEmail = if (isMaster) selectedRecipient.email else StaffAuthConstants.SUPER_USER_ID
                            val targetName = if (isMaster) selectedRecipient.label else "Admin Utama"
                            draftText = ""
                            pendingMedia = null
                            showMediaTray = false
                            onSendMessage(targetEmail, targetName, textToSend, mediaToSend) {
                                sendInFlight = false
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { showMediaTray = !showMediaTray },
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("super_user_chat_media_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (showMediaTray) Icons.Rounded.Close else Icons.Rounded.CameraAlt,
                                contentDescription = "Lampiran Foto, Video & Kamera"
                            )
                        }

                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { if (it.length <= 1000) draftText = it },
                            placeholder = {
                                Text(
                                    text = when {
                                        pendingMedia != null -> "Tambah keterangan (opsional)..."
                                        isMaster && selectedRecipient.isBroadcast -> "Tulis pesan ke semua Super User..."
                                        isMaster -> "Tulis pesan ke ${selectedRecipient.label}..."
                                        else -> "Tulis balasan ke Admin Utama..."
                                    }
                                )
                            },
                            minLines = 1,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { dispatchSend() }),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("super_user_chat_input")
                        )

                        FilledIconButton(
                            onClick = dispatchSend,
                            enabled = !sendInFlight && (draftText.isNotBlank() || pendingMedia != null),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("super_user_chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim Pesan"
                            )
                        }
                    }
                }
            }
        }
    }

    val photoMsg = viewingPhotoMessage
    if (photoMsg != null && photoMsg.mediaBase64.isNotBlank()) {
        ChatFullScreenPhotoDialog(
            imageBase64 = photoMsg.mediaBase64,
            caption = photoMsg.messageText,
            onDismiss = { viewingPhotoMessage = null }
        )
    }

    val videoMsg = viewingVideoMessage
    if (videoMsg != null && videoMsg.mediaBase64.isNotBlank()) {
        ChatFullScreenVideoDialog(
            messageId = videoMsg.id.ifBlank { videoMsg.sentAtMillis.toString() },
            videoBase64 = videoMsg.mediaBase64,
            caption = videoMsg.messageText,
            onDismiss = { viewingVideoMessage = null }
        )
    }

    val deleteTarget = pendingDeleteMessage
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteMessage = null },
            title = { Text("Hapus Pesan Chat?") },
            text = {
                Text("Pesan ini akan dihapus secara permanen dari riwayat chat Super User.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMessage(deleteTarget.id)
                        pendingDeleteMessage = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMessage = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SuperUserChatBubble(
    message: SuperUserChatMessage,
    isOwnMessage: Boolean,
    canDelete: Boolean,
    onOpenPhoto: () -> Unit,
    onOpenVideo: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val alignment = if (isOwnMessage) Alignment.End else Alignment.Start
    val bubbleColor = when {
        message.isBroadcastMessage() && isOwnMessage -> MaterialTheme.colorScheme.primaryContainer
        message.isBroadcastMessage() -> MaterialTheme.colorScheme.tertiaryContainer
        isOwnMessage -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val bubbleTextColor = when {
        message.isBroadcastMessage() && isOwnMessage -> MaterialTheme.colorScheme.onPrimaryContainer
        message.isBroadcastMessage() -> MaterialTheme.colorScheme.onTertiaryContainer
        isOwnMessage -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isOwnMessage) 16.dp else 4.dp,
        bottomEnd = if (isOwnMessage) 4.dp else 16.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bubbleColor,
            shape = bubbleShape,
            border = if (message.isBroadcastMessage()) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            } else {
                null
            },
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (message.isFromMaster()) {
                            val cleanMasterName = message.senderName.trim()
                            val displayMasterName = if (
                                cleanMasterName.isBlank() ||
                                cleanMasterName.contains("@") ||
                                cleanMasterName.equals(StaffAuthConstants.SUPER_USER_ID, ignoreCase = true)
                            ) {
                                "Admin Utama"
                            } else {
                                "$cleanMasterName (Admin)"
                            }
                            displayMasterName
                        } else {
                            message.senderName.ifBlank { message.senderEmail }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = bubbleTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (message.isAutoReply) {
                        Surface(
                            color = LedgerTokens.InflowGreen.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Balas Otomatis",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LedgerTokens.InflowGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    } else if (message.isBroadcastMessage()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Semua Super User",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    } else if (message.isFromMaster()) {
                        Surface(
                            color = LedgerTokens.InflowGreen.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Ke: ${message.targetName.ifBlank { message.targetEmail }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LedgerTokens.InflowGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                if (message.hasMedia()) {
                    ChatBubbleMediaContent(
                        message = message,
                        onOpenPhoto = onOpenPhoto,
                        onOpenVideo = onOpenVideo
                    )
                }

                if (message.messageText.isNotBlank()) {
                    Text(
                        text = message.messageText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = bubbleTextColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = FormatUtils.formatDateTime(message.effectiveTimestampMillis()),
                            style = MaterialTheme.typography.labelSmall,
                            color = bubbleTextColor.copy(alpha = 0.72f)
                        )
                        // Single check (✓ belum dibaca) vs Double blue check (✓✓ sudah dibaca)
                        if (isOwnMessage) {
                            val isRead = message.isReadByRecipient()
                            val readCount = message.recipientReadCount()
                            Icon(
                                imageVector = if (isRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                contentDescription = if (isRead) "Sudah dibaca" else "Terkirim, belum dibaca",
                                tint = if (isRead) ReadReceiptBlue else bubbleTextColor.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .size(16.dp)
                                    .testTag("chat_read_receipt_${message.id}")
                            )
                            if (isRead && message.isBroadcastMessage() && readCount > 0) {
                                Text(
                                    text = "$readCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ReadReceiptBlue
                                )
                            }
                        }
                    }
                    if (canDelete && message.id.isNotBlank()) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus pesan",
                                tint = bubbleTextColor.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
