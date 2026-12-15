package com.bukukredit.bukukredit.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.bukukredit.bukukredit.util.DevicePermissionHelper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.PhotoLibrary
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.MlKitDocumentScanner
import com.bukukredit.bukukredit.service.MlKitScanResult
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustomerAvatarThumb(
    name: String,
    facePhotoBase64: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bmp = rememberDecodedImageBitmap(facePhotoBase64)
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Foto wajah $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun CustomerKycBadgesRow(
    customer: Customer,
    onOpenViewer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KycStatusBadge("Wajah", customer.facePhotoBase64.isNotBlank(), Modifier.clickable(onClick = onOpenViewer))
        KycStatusBadge("KTP", customer.ktpPhotoBase64.isNotBlank(), Modifier.clickable(onClick = onOpenViewer))
        KycStatusBadge("TTD", customer.signatureBase64.isNotBlank(), Modifier.clickable(onClick = onOpenViewer))
    }
}

@Composable
private fun KycStatusBadge(
    label: String,
    present: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (present) LedgerTokens.InflowBg else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (present) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = LedgerTokens.InflowGreen,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (present) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private enum class ActivePhotoTarget { FACE, KTP }

@Composable
fun CustomerKycFormSection(
    facePhotoBase64: String,
    ktpPhotoBase64: String,
    signatureBase64: String,
    onFaceChanged: (String) -> Unit,
    onKtpChanged: (String) -> Unit,
    onSignatureChanged: (String) -> Unit,
    isScanningKtpOcr: Boolean = false,
    ktpScanStatusText: String? = null,
    onKtpScanningChanged: ((Boolean) -> Unit)? = null,
    onKtpScanned: ((MlKitScanResult) -> Unit)? = null,
    onRescanKtpNow: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTarget by remember { mutableStateOf(ActivePhotoTarget.FACE) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun processUri(uri: Uri, target: ActivePhotoTarget) {
        scope.launch {
            val shouldRunMlKitKtp = target == ActivePhotoTarget.KTP &&
                onKtpScanned != null &&
                AppIntelligenceGuardian.snapshot.value.settings.mlKitOnDeviceOcrEnabled

            if (shouldRunMlKitKtp) {
                onKtpScanningChanged?.invoke(true)
            }

            val encodeDeferred = async(Dispatchers.IO) {
                when (target) {
                    ActivePhotoTarget.FACE -> CustomerMediaUtils.encodeUriToCompressedBase64(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 640,
                        initialQuality = 74,
                        maxBase64Chars = 240_000
                    )
                    ActivePhotoTarget.KTP -> CustomerMediaUtils.encodeUriToCompressedBase64(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 960,
                        initialQuality = 76,
                        maxBase64Chars = 285_000
                    )
                }
            }

            // Scan the full-resolution original KTP URI directly with on-device ML Kit for highest 16-digit NIK accuracy
            val ocrDeferred = if (shouldRunMlKitKtp) {
                async(Dispatchers.Default) {
                    MlKitDocumentScanner.scanFromUri(context, uri).getOrNull()
                }
            } else {
                null
            }

            val encoded = encodeDeferred.await()
            if (encoded != null) {
                statusMessage = null
                when (target) {
                    ActivePhotoTarget.FACE -> onFaceChanged(encoded)
                    ActivePhotoTarget.KTP -> onKtpChanged(encoded)
                }
            } else {
                statusMessage = "Gagal memproses foto. Coba pilih foto lain."
            }

            if (ocrDeferred != null) {
                val scanned = ocrDeferred.await()
                onKtpScanningChanged?.invoke(false)
                if (scanned != null) {
                    onKtpScanned?.invoke(scanned)
                } else {
                    onKtpScanned?.invoke(MlKitScanResult(fullText = ""))
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processUri(uri, activeTarget)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            processUri(uri, activeTarget)
        }
    }

    fun openCameraNow() {
        try {
            val uri = CustomerMediaUtils.createCameraTempImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            statusMessage = "Kamera tidak tersedia; gunakan tombol Galeri."
        } catch (_: Exception) {
            statusMessage = "Gagal membuka kamera; silakan pilih dari Galeri."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            statusMessage = null
            openCameraNow()
        } else {
            statusMessage = "Izin Kamera diperlukan untuk mengambil foto langsung. Anda tetap bisa memilih dari Galeri."
        }
    }

    fun launchCamera(target: ActivePhotoTarget) {
        activeTarget = target
        if (DevicePermissionHelper.hasCameraPermission(context)) {
            openCameraNow()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery(target: ActivePhotoTarget) {
        activeTarget = target
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Berkas Verifikasi Pelanggan",
            style = MaterialTheme.typography.titleSmall
        )

        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        PhotoCaptureCard(
            title = "Foto Wajah Pelanggan",
            icon = Icons.Rounded.Face,
            base64 = facePhotoBase64,
            testTagPrefix = "face_photo",
            onTakePhoto = { launchCamera(ActivePhotoTarget.FACE) },
            onPickGallery = { launchGallery(ActivePhotoTarget.FACE) },
            onClear = { onFaceChanged("") }
        )

        PhotoCaptureCard(
            title = "Foto KTP",
            icon = Icons.Rounded.Badge,
            base64 = ktpPhotoBase64,
            testTagPrefix = "ktp_photo",
            badgeText = if (onKtpScanned != null) "ML Kit Auto-NIK" else null,
            isScanning = isScanningKtpOcr,
            scanStatusText = ktpScanStatusText,
            onRescanClick = if (ktpPhotoBase64.isNotBlank()) onRescanKtpNow else null,
            onTakePhoto = { launchCamera(ActivePhotoTarget.KTP) },
            onPickGallery = { launchGallery(ActivePhotoTarget.KTP) },
            onClear = { onKtpChanged("") }
        )

        // Digital Signature Card
        val sigBitmap = rememberDecodedImageBitmap(signatureBase64)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Draw,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tanda Tangan Pelanggan", style = MaterialTheme.typography.labelLarge)
                    }
                    if (sigBitmap != null) {
                        IconButton(
                            onClick = { onSignatureChanged("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus tanda tangan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (sigBitmap != null) {
                    Image(
                        bitmap = sigBitmap,
                        contentDescription = "Pratinjau tanda tangan pelanggan",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                    )
                }

                OutlinedButton(
                    onClick = { showSignaturePad = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_signature_pad_button")
                ) {
                    Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (sigBitmap == null) "Gores / Foto Tanda Tangan" else "Ubah / Foto Tanda Tangan")
                }
            }
        }
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            title = "Tanda Tangan Pelanggan",
            onDismiss = { showSignaturePad = false },
            onSave = { sigBase64 ->
                showSignaturePad = false
                onSignatureChanged(sigBase64)
            }
        )
    }
}

@Composable
fun StandalonePhotoPickerCard(
    title: String,
    icon: ImageVector,
    base64: String,
    testTagPrefix: String,
    maxDimensionPx: Int = 720,
    maxBase64Chars: Int = 220_000,
    requiredHint: String? = null,
    onPhotoChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun processUri(uri: Uri) {
        scope.launch {
            val encoded = withContext(Dispatchers.IO) {
                CustomerMediaUtils.encodeUriToCompressedBase64(
                    context = context,
                    uri = uri,
                    maxDimensionPx = maxDimensionPx,
                    initialQuality = 76,
                    maxBase64Chars = maxBase64Chars
                )
            }
            if (encoded != null) {
                statusMessage = null
                onPhotoChanged(encoded)
            } else {
                statusMessage = "Gagal memproses foto. Coba pilih foto lain."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) processUri(uri)
    }

    fun openStandaloneCameraNow() {
        try {
            val uri = CustomerMediaUtils.createCameraTempImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            statusMessage = "Kamera tidak tersedia; gunakan tombol Galeri."
        } catch (_: Exception) {
            statusMessage = "Gagal membuka kamera; silakan pilih dari Galeri."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            statusMessage = null
            openStandaloneCameraNow()
        } else {
            statusMessage = "Izin Kamera diperlukan untuk mengambil foto langsung. Anda tetap bisa memilih dari Galeri."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PhotoCaptureCard(
            title = if (requiredHint != null) "$title *" else title,
            icon = icon,
            base64 = base64,
            testTagPrefix = testTagPrefix,
            onTakePhoto = {
                if (DevicePermissionHelper.hasCameraPermission(context)) {
                    openStandaloneCameraNow()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onPickGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClear = { onPhotoChanged("") }
        )
        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        } else if (requiredHint != null && base64.isBlank()) {
            Text(
                text = requiredHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PhotoCaptureCard(
    title: String,
    icon: ImageVector,
    base64: String,
    testTagPrefix: String,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onClear: () -> Unit,
    badgeText: String? = null,
    isScanning: Boolean = false,
    scanStatusText: String? = null,
    onRescanClick: (() -> Unit)? = null
) {
    val bmp = rememberDecodedImageBitmap(base64)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(title, style = MaterialTheme.typography.labelLarge)
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (bmp != null) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus $title",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Pratinjau $title",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }

            if (isScanning) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "ML Kit sedang memindai NIK 16 digit secara offline...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else if (!scanStatusText.isNullOrBlank()) {
                val isDetected = scanStatusText.contains("terisi otomatis", ignoreCase = true)
                Surface(
                    color = if (isDetected) LedgerTokens.InflowGreen.copy(alpha = 0.13f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isDetected) Icons.Rounded.CheckCircle else Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = if (isDetected) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = scanStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDetected) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTakePhoto,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kamera", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galeri", maxLines = 1)
                }
            }

            if (onRescanClick != null && !isScanning) {
                OutlinedButton(
                    onClick = onRescanClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("${testTagPrefix}_rescan_mlkit_button")
                ) {
                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan Ulang NIK 16 Digit (ML Kit Offline)", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun SignaturePadDialog(
    title: String = "Tanda Tangan Digital",
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    val sigScope = rememberCoroutineScope()
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }
    var isPhotoMode by remember { mutableStateOf(false) }
    var photoBase64 by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var isEncodingSig by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val photoBitmap = rememberDecodedImageBitmap(photoBase64)

    fun processSignaturePhotoUri(uri: Uri) {
        sigScope.launch {
            isProcessingPhoto = true
            errorMsg = null
            val encoded = withContext(Dispatchers.IO) {
                CustomerMediaUtils.encodeUriToCompressedBase64(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 640,
                    initialQuality = 76,
                    maxBase64Chars = 110_000
                )
            }
            isProcessingPhoto = false
            if (encoded != null) {
                photoBase64 = encoded
            } else {
                errorMsg = "Gagal memproses foto tanda tangan. Coba pilih foto lain."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processSignaturePhotoUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) processSignaturePhotoUri(uri)
    }

    fun openSignatureCameraNow() {
        try {
            val uri = CustomerMediaUtils.createCameraTempImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            errorMsg = "Kamera tidak tersedia; gunakan tombol Galeri."
        } catch (_: Exception) {
            errorMsg = "Gagal membuka kamera; silakan pilih dari Galeri."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            errorMsg = null
            openSignatureCameraNow()
        } else {
            errorMsg = "Izin Kamera diperlukan untuk foto tanda tangan. Anda tetap bisa memilih dari Galeri."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isPhotoMode,
                        onClick = {
                            isPhotoMode = false
                            errorMsg = null
                        },
                        label = { Text("Gores Layar", maxLines = 1) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("signature_mode_draw_chip")
                    )
                    FilterChip(
                        selected = isPhotoMode,
                        onClick = {
                            isPhotoMode = true
                            errorMsg = null
                        },
                        label = { Text("Foto TTD", maxLines = 1) },
                        leadingIcon = {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("signature_mode_photo_chip")
                    )
                }

                if (!isPhotoMode) {
                    Text(
                        text = "Goreskan tanda tangan di kotak putih di bawah ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { size ->
                                        canvasWidthPx = size.width.toFloat()
                                        canvasHeightPx = size.height.toFloat()
                                    }
                                    .pointerInput(Unit) {
                                        detectTapGestures { offset ->
                                            errorMsg = null
                                            strokes.add(listOf(offset))
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { startOffset ->
                                                errorMsg = null
                                                activeStroke = listOf(startOffset)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val clamped = Offset(
                                                    x = change.position.x.coerceIn(0f, size.width.toFloat()),
                                                    y = change.position.y.coerceIn(0f, size.height.toFloat())
                                                )
                                                activeStroke = activeStroke + clamped
                                            },
                                            onDragEnd = {
                                                if (activeStroke.isNotEmpty()) {
                                                    strokes.add(activeStroke)
                                                    activeStroke = emptyList()
                                                }
                                            },
                                            onDragCancel = {
                                                activeStroke = emptyList()
                                            }
                                        )
                                    }
                            ) {
                                val allStrokes = if (activeStroke.isNotEmpty()) strokes + listOf(activeStroke) else strokes
                                allStrokes.forEach { pts ->
                                    if (pts.size == 1) {
                                        drawCircle(
                                            color = Color(0xFF111827),
                                            radius = 3.5f,
                                            center = pts.first()
                                        )
                                    } else if (pts.size > 1) {
                                        val path = Path().apply {
                                            moveTo(pts.first().x, pts.first().y)
                                            for (i in 1 until pts.size) {
                                                val prev = pts[i - 1]
                                                val curr = pts[i]
                                                quadraticTo(
                                                    prev.x,
                                                    prev.y,
                                                    (prev.x + curr.x) * 0.5f,
                                                    (prev.y + curr.y) * 0.5f
                                                )
                                            }
                                            lineTo(pts.last().x, pts.last().y)
                                        }
                                        drawPath(
                                            path = path,
                                            color = Color(0xFF111827),
                                            style = Stroke(
                                                width = 6f,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }
                            }

                            if (strokes.isEmpty() && activeStroke.isEmpty()) {
                                Text(
                                    text = "Tanda tangan di sini",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF9CA3AF),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                            },
                            enabled = strokes.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ulangi")
                        }
                        OutlinedButton(
                            onClick = {
                                strokes.clear()
                                activeStroke = emptyList()
                            },
                            enabled = strokes.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bersihkan")
                        }
                    }
                } else {
                    Text(
                        text = "Ambil foto tanda tangan di kertas putih lewat kamera atau pilih dari galeri.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isProcessingPhoto -> {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                                photoBitmap != null -> {
                                    Image(
                                        bitmap = photoBitmap,
                                        contentDescription = "Pratinjau foto tanda tangan",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp)
                                    )
                                }
                                else -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = Color(0xFF9CA3AF),
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = "Belum ada foto tanda tangan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF6B7280)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (DevicePermissionHelper.hasCameraPermission(context)) {
                                    openSignatureCameraNow()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !isProcessingPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("signature_photo_camera_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kamera", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("signature_photo_gallery_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Galeri", maxLines = 1)
                        }
                    }

                    if (photoBase64.isNotBlank()) {
                        TextButton(
                            onClick = { photoBase64 = "" },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus Foto TTD")
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isEncodingSig && !isProcessingPhoto,
                onClick = {
                    if (isPhotoMode) {
                        if (photoBase64.isBlank()) {
                            errorMsg = "Ambil atau pilih foto tanda tangan terlebih dahulu."
                        } else {
                            onSave(photoBase64)
                        }
                    } else {
                        if (strokes.isEmpty()) {
                            errorMsg = "Goreskan tanda tangan terlebih dahulu."
                        } else {
                            val snapshot = strokes.toList()
                            val w = canvasWidthPx
                            val h = canvasHeightPx
                            sigScope.launch {
                                isEncodingSig = true
                                val base64 = withContext(Dispatchers.Default) {
                                    CustomerMediaUtils.encodeSignatureStrokesToBase64(
                                        strokes = snapshot,
                                        sourceWidthPx = w,
                                        sourceHeightPx = h
                                    )
                                }
                                isEncodingSig = false
                                onSave(base64)
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("save_signature_button")
            ) {
                Text(if (isEncodingSig) "Menyimpan..." else "Simpan Tanda Tangan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun CustomerKycViewerDialog(
    customer: Customer,
    onDismiss: () -> Unit
) {
    val faceBmp = rememberDecodedImageBitmap(customer.facePhotoBase64)
    val ktpBmp = rememberDecodedImageBitmap(customer.ktpPhotoBase64)
    val sigBmp = rememberDecodedImageBitmap(customer.signatureBase64)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Berkas Pelanggan: ${customer.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KycPreviewBlock(
                    label = "Foto Wajah",
                    bitmap = faceBmp,
                    emptyText = "Foto wajah belum diunggah",
                    heightDp = 180
                )
                KycPreviewBlock(
                    label = "Foto KTP",
                    bitmap = ktpBmp,
                    emptyText = "Foto KTP belum diunggah",
                    heightDp = 180
                )
                KycPreviewBlock(
                    label = "Tanda Tangan",
                    bitmap = sigBmp,
                    emptyText = "Tanda tangan belum diisi",
                    heightDp = 120,
                    whiteBackground = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun KycPreviewBlock(
    label: String,
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    emptyText: String,
    heightDp: Int,
    whiteBackground: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                contentScale = if (whiteBackground) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (whiteBackground) Color.White else MaterialTheme.colorScheme.surfaceContainerLow)
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}
