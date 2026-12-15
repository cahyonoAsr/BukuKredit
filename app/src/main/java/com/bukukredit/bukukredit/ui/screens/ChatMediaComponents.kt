package com.bukukredit.bukukredit.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.ui.theme.monetPopupEntranceMotion
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.bukukredit.bukukredit.data.model.ChatMediaType
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PendingChatMedia(
    val mediaType: ChatMediaType,
    val mediaBase64: String,
    val videoThumbBase64: String = "",
    val fileName: String = "",
    val durationMs: Long = 0L
)

fun formatVideoDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

/**
 * Play-policy-compliant attachment tray for Super User Chat:
 * - Zero storage permissions for Galeri Foto / Galeri Video via Android Photo Picker (PickVisualMedia)
 * - Runtime CAMERA permission for Kamera Foto (TakePicture) and Rekam Video (ACTION_VIDEO_CAPTURE)
 */
@Composable
fun ChatMediaAttachmentBar(
    onMediaReady: (PendingChatMedia) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var tempVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraAction by remember { mutableStateOf<String?>(null) } // "PHOTO" or "VIDEO"

    fun processImageUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            val encoded = withContext(Dispatchers.IO) {
                CustomerMediaUtils.encodeUriToCompressedBase64(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 1080,
                    initialQuality = 82,
                    maxBase64Chars = 220_000
                )
            }
            isProcessing = false
            if (encoded.isNullOrBlank()) {
                onMessage("Gagal memproses foto. Coba pilih foto lain.")
            } else {
                onMediaReady(
                    PendingChatMedia(
                        mediaType = ChatMediaType.IMAGE,
                        mediaBase64 = encoded,
                        fileName = "foto_${System.currentTimeMillis() % 10000}.jpg"
                    )
                )
            }
        }
    }

    fun processVideoUri(uri: Uri) {
        scope.launch {
            isProcessing = true
            val encodedRes = withContext(Dispatchers.IO) {
                CustomerMediaUtils.encodeVideoUriForChat(
                    context = context,
                    uri = uri,
                    maxRawBytes = 480_000
                )
            }
            isProcessing = false
            encodedRes.onSuccess { encoded ->
                onMediaReady(
                    PendingChatMedia(
                        mediaType = ChatMediaType.VIDEO,
                        mediaBase64 = encoded.videoBase64,
                        videoThumbBase64 = encoded.thumbnailBase64,
                        fileName = encoded.fileName,
                        durationMs = encoded.durationMs
                    )
                )
            }.onFailure { err ->
                onMessage(
                    err.localizedMessage
                        ?: "Video terlalu besar untuk chat cloud (maks ~480 KB). Gunakan tombol Rekam Video untuk klip singkat otomatis."
                )
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processImageUri(uri)
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processVideoUri(uri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempPhotoUri
        if (success && uri != null) {
            processImageUri(uri)
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: tempVideoUri
            if (uri != null) {
                processVideoUri(uri)
            } else {
                onMessage("Rekaman video tidak ditemukan.")
            }
        }
    }

    fun launchCameraPhoto() {
        val uri = runCatching { CustomerMediaUtils.createCameraTempImageUri(context) }.getOrNull()
        if (uri == null) {
            onMessage("Gagal menyiapkan kamera foto.")
            return
        }
        tempPhotoUri = uri
        runCatching {
            takePictureLauncher.launch(uri)
        }.onFailure {
            onMessage("Aplikasi kamera tidak tersedia di perangkat ini.")
        }
    }

    fun launchCameraVideo() {
        val uri = runCatching { CustomerMediaUtils.createCameraTempVideoUri(context) }.getOrNull()
        tempVideoUri = uri
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0) // Low/MMS quality so clip stays compact
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 8) // Max 8s for fast cloud sync
            putExtra(MediaStore.EXTRA_SIZE_LIMIT, 460_000L)
            if (uri != null) {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        runCatching {
            recordVideoLauncher.launch(intent)
        }.onFailure {
            onMessage("Aplikasi kamera video tidak tersedia di perangkat ini.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted) {
            if (action == "VIDEO") launchCameraVideo() else launchCameraPhoto()
        } else {
            onMessage("Izin kamera ditolak. Aktifkan izin kamera untuk memotret atau merekam video.")
        }
    }

    fun requestCameraAndRun(action: String) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (action == "VIDEO") launchCameraVideo() else launchCameraPhoto()
        } else {
            pendingCameraAction = action
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_media_attachment_bar")
    ) {
        if (isProcessing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(
                    text = "Memproses media untuk dikirim...",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { requestCameraAndRun("PHOTO") },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_attach_camera_photo_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Kamera Foto", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kamera", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = { requestCameraAndRun("VIDEO") },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_attach_camera_video_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "Rekam Video", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rekam Video", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_attach_gallery_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pilih Foto", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Foto", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chat_attach_gallery_video_button")
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = "Pilih Video", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Video", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PendingChatMediaPreviewCard(
    media: PendingChatMedia,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbRaw = if (media.mediaType == ChatMediaType.VIDEO) media.videoThumbBase64 else media.mediaBase64
    val thumbBitmap = rememberDecodedImageBitmap(thumbRaw)
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_pending_media_preview")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = "Pratinjau lampiran",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (media.mediaType == ChatMediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (media.mediaType == ChatMediaType.VIDEO) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = CircleShape,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (media.mediaType == ChatMediaType.VIDEO) "Lampiran Video Siap Kirim" else "Lampiran Foto Siap Kirim",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = if (media.mediaType == ChatMediaType.VIDEO && media.durationMs > 0L) {
                    "${media.fileName.ifBlank { "video.mp4" }} • ${formatVideoDuration(media.durationMs)}"
                } else {
                    media.fileName.ifBlank { "foto.jpg" }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_remove_pending_media_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus lampiran")
            }
        }
    }
}

@Composable
fun ChatBubbleMediaContent(
    message: SuperUserChatMessage,
    onOpenPhoto: () -> Unit,
    onOpenVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (message.mediaTypeEnum()) {
        ChatMediaType.IMAGE -> {
            val bitmap = rememberDecodedImageBitmap(message.mediaBase64)
            if (bitmap != null) {
                Box(
                    modifier = modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenPhoto() }
                        .testTag("chat_bubble_photo_${message.id}")
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Foto chat dari ${message.senderName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        ChatMediaType.VIDEO -> {
            val thumbBitmap = rememberDecodedImageBitmap(message.videoThumbBase64)
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0F172A))
                    .clickable { onOpenVideo() }
                    .testTag("chat_bubble_video_${message.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = "Cuplikan video dari ${message.senderName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = CircleShape,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Putar video",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (message.mediaDurationMs > 0L) {
                                "Video • ${formatVideoDuration(message.mediaDurationMs)}"
                            } else {
                                "Video"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        ChatMediaType.NONE -> Unit
    }
}

@Composable
fun ChatFullScreenPhotoDialog(
    imageBase64: String,
    caption: String,
    onDismiss: () -> Unit
) {
    val bitmap = rememberDecodedImageBitmap(imageBase64)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncDialogWindowSecureFlag(LocalScreenSecurityEnabled.current)
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier
                .fillMaxSize()
                .monetPopupEntranceMotion(
                    floatDistanceDp = 4.dp,
                    initialScale = 0.97f,
                    enableVerticalFloat = false
                )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Tampilan penuh foto chat",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .testTag("chat_photo_viewer_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup foto", tint = Color.White)
                }
                if (caption.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = caption,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatFullScreenVideoDialog(
    messageId: String,
    videoBase64: String,
    caption: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var decodedFile by remember(messageId) { mutableStateOf<File?>(null) }
    var loadError by remember(messageId) { mutableStateOf(false) }

    LaunchedEffect(messageId, videoBase64) {
        val file = withContext(Dispatchers.IO) {
            CustomerMediaUtils.decodeChatVideoBase64ToCacheFile(context, messageId, videoBase64)
        }
        decodedFile = file
        loadError = (file == null)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncDialogWindowSecureFlag(LocalScreenSecurityEnabled.current)
        Surface(
            color = Color.Black.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxSize()
                .monetPopupEntranceMotion(
                    floatDistanceDp = 4.dp,
                    initialScale = 0.97f,
                    enableVerticalFloat = false
                )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val file = decodedFile
                when {
                    loadError -> {
                        Text(
                            text = "Gagal memutar video ini.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    file == null -> {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoPath(file.absolutePath)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .testTag("chat_video_viewer_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup video", tint = Color.White)
                }

                if (caption.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = caption,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exclusive Super User Utama settings card for Automatic Offline Chat Reply.
 * Triggers automatically whenever Super User Utama receives a chat from another Super User
 * while NOT actively opening the app, using customizable wording synced to Firestore.
 */
@Composable
fun MasterAutoReplySettingsCard(
    billingConfig: SuperUserBillingConfig?,
    isMutating: Boolean,
    onSave: (enabled: Boolean, message: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var enabled by remember(billingConfig?.autoReplyEnabled) {
        mutableStateOf(billingConfig?.autoReplyEnabled ?: false)
    }
    var messageText by remember(billingConfig?.autoReplyMessage) {
        mutableStateOf(
            billingConfig?.autoReplyMessage?.ifBlank { SuperUserBillingConfig.DEFAULT_MASTER_AUTO_REPLY }
                ?: SuperUserBillingConfig.DEFAULT_MASTER_AUTO_REPLY
        )
    }

    val presets = listOf(
        "Standar" to SuperUserBillingConfig.DEFAULT_MASTER_AUTO_REPLY,
        "Sedang Sibuk" to "Halo Super User, Admin Utama sedang menangani operasional lain. Pesan Anda sudah masuk dan akan segera dibalas.",
        "Di Luar Jam Kerja" to "Terima kasih telah menghubungi Admin Utama. Saat ini sedang di luar jam aktif, pesan akan dibalas secepatnya saat online."
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            1.dp,
            if (enabled) LedgerTokens.InflowGreen.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("master_auto_reply_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (enabled) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Balas Otomatis Chat (Saat Aplikasi Ditutup)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (enabled) {
                                "AKTIF — membalas otomatis saat Super User Utama tidak membuka aplikasi"
                            } else {
                                "Nonaktif — aktifkan untuk membalas chat otomatis saat sedang offline"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (enabled) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.testTag("master_auto_reply_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { (label, text) ->
                    FilterChip(
                        selected = messageText.trim() == text.trim(),
                        onClick = { messageText = text },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = messageText,
                onValueChange = { if (it.length <= 500) messageText = it },
                label = { Text("Kata-kata Balas Otomatis (Dapat Diedit)") },
                supportingText = { Text("${messageText.length}/500 karakter • Jeda anti-spam 3 menit per pengirim") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("master_auto_reply_message_input")
            )

            Button(
                onClick = { onSave(enabled, messageText) },
                enabled = !isMutating && messageText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("master_auto_reply_save_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isMutating) "Menyimpan..." else "Simpan Pengaturan Balas Otomatis",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
