package com.bukukredit.bukukredit.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlineStoreCodeUtils
import com.bukukredit.bukukredit.data.model.OnlineStoreDirectoryEntry
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.service.MlKitDocumentScanner
import com.bukukredit.bukukredit.service.MlKitScanResult
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustomerPortalAuthScreen(
    googleEmail: String,
    defaultDisplayName: String,
    publishedStores: List<OnlineStoreDirectoryEntry>,
    storeRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    onSelectedStoreChanged: (String) -> Unit = {},
    isBusy: Boolean,
    onRegisterCustomer: (
        store: OnlineStoreDirectoryEntry,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onSwitchToSuperUserLogin: () -> Unit,
    onSwitchGoogleAccount: () -> Unit
) {
    var storeSearchOrCode by remember { mutableStateOf("") }
    var selectedStoreId by remember(publishedStores) {
        mutableStateOf(publishedStores.firstOrNull()?.workspaceId.orEmpty())
    }
    var name by remember(defaultDisplayName) {
        mutableStateOf(defaultDisplayName.ifBlank { googleEmail.substringBefore("@").replace('.', ' ') })
    }
    var ktpNumber by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var regionCode by remember { mutableStateOf("") }
    var regionError by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var facePhotoBase64 by remember { mutableStateOf("") }
    var ktpPhotoBase64 by remember { mutableStateOf("") }
    var signatureBase64 by remember { mutableStateOf("") }
    var isScanningKtpOcr by remember { mutableStateOf(false) }
    var ktpScanStatusText by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val filteredStores = remember(publishedStores, storeSearchOrCode) {
        val q = storeSearchOrCode.trim()
        if (q.isBlank()) publishedStores
        else {
            val normCode = OnlineStoreCodeUtils.normalizeCode(q)
            publishedStores.filter {
                it.storeName.contains(q, ignoreCase = true) ||
                    it.storeCode.equals(normCode, ignoreCase = true) ||
                    it.storeCode.contains(q, ignoreCase = true) ||
                    it.storeAddress.contains(q, ignoreCase = true)
            }
        }
    }
    val selectedStore = remember(publishedStores, selectedStoreId, filteredStores) {
        publishedStores.firstOrNull { it.workspaceId == selectedStoreId }
            ?: filteredStores.firstOrNull()
    }
    val effectiveRegions = remember(storeRegions) {
        storeRegions.ifEmpty { RegionCatalog.defaultRegions }
    }

    LaunchedEffect(selectedStore?.workspaceId) {
        onSelectedStoreChanged(selectedStore?.workspaceId.orEmpty())
    }
    LaunchedEffect(effectiveRegions) {
        val norm = RegionCatalog.normalizeCode(regionCode)
        if (norm.isNotEmpty() && effectiveRegions.none { it.effectiveCode().equals(norm, ignoreCase = true) }) {
            regionCode = ""
        }
    }

    fun applyScanResult(scanned: MlKitScanResult) {
        val nik = scanned.detectedNik?.filter(Char::isDigit)?.take(16).orEmpty()
        if (nik.length == 16) ktpNumber = nik
        if (name.isBlank() && !scanned.detectedName.isNullOrBlank()) name = scanned.detectedName
        if (address.isBlank() && !scanned.detectedAddress.isNullOrBlank()) address = scanned.detectedAddress
        ktpScanStatusText = if (nik.length == 16) {
            "NIK 16 digit terbaca otomatis dari KTP — dapat diedit manual."
        } else {
            "Foto KTP tersimpan. Silakan lengkapi NIK 16 digit secara manual."
        }
    }

    fun rescanKtp() {
        if (ktpPhotoBase64.isBlank() || isScanningKtpOcr) return
        scope.launch {
            isScanningKtpOcr = true
            val scanned = withContext(Dispatchers.Default) {
                runCatching {
                    val bytes = Base64.decode(ktpPhotoBase64, Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        val res = MlKitDocumentScanner.scanFromBitmap(bmp).getOrNull()
                        bmp.recycle()
                        res
                    } else null
                }.getOrNull()
            }
            isScanningKtpOcr = false
            if (scanned != null) applyScanResult(scanned)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Badge
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CreditScore,
                        contentDescription = "Portal Kredit dan Hutang Online",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Kredit & Hutang Piutang Online",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Daftar akun pelanggan dengan Google untuk melihat limit kredit/hutang, ajukan cicilan barang atau pinjaman tunai, serta pantau tagihan & perjanjian.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Feature highlights pill row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PortalHighlightBadge(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = "Limit Otomatis",
                    modifier = Modifier.weight(1f)
                )
                PortalHighlightBadge(
                    icon = Icons.Rounded.Storefront,
                    label = "Katalog Barang",
                    modifier = Modifier.weight(1f)
                )
                PortalHighlightBadge(
                    icon = Icons.Rounded.VerifiedUser,
                    label = "Perjanjian Resmi",
                    modifier = Modifier.weight(1f)
                )
            }

            // Step 1: Select Store / Store Code
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. Pilih Toko / Masukkan Kode Toko",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = storeSearchOrCode,
                        onValueChange = { storeSearchOrCode = it; errorMessage = null },
                        label = { Text("Cari nama toko atau ketik Kode Toko (misal: BK-MAJU)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_portal_store_search_input")
                    )

                    if (filteredStores.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (publishedStores.isEmpty()) {
                                    "Belum ada toko yang mengaktifkan Mode Pengajuan Online. Minta pemilik toko untuk mengaktifkan 'Portal Pengajuan Online' di aplikasi mereka, atau masuk sebagai Super User di bawah."
                                } else {
                                    "Kode / nama toko tidak ditemukan. Periksa kembali kode toko dari penjual."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredStores.take(8).forEach { store ->
                                val isSelected = selectedStore?.workspaceId == store.workspaceId
                                StoreDirectoryOptionCard(
                                    store = store,
                                    selected = isSelected,
                                    onClick = {
                                        selectedStoreId = store.workspaceId
                                        errorMessage = null
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Step 2: Customer Identity & KYC Form
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Pendaftaran Data Pelanggan Online",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Email Google terhubung: $googleEmail",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMessage = null },
                        label = { Text("Nama Lengkap (sesuai KTP) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_portal_name_input")
                    )
                    OutlinedTextField(
                        value = ktpNumber,
                        onValueChange = { ktpNumber = it.filter(Char::isDigit).take(16); errorMessage = null },
                        label = { Text("Nomor KTP / NIK (16 Digit) *") },
                        supportingText = {
                            Text("${ktpNumber.length}/16 digit • Diperlukan untuk pengajuan kredit & perjanjian")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_portal_ktp_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMessage = null },
                        label = { Text("No. HP / WhatsApp Aktif *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_portal_phone_input")
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it; errorMessage = null },
                        label = { Text("Alamat Domisili Lengkap *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_portal_address_input")
                    )

                    RegionDropdownSelector(
                        selectedRegionCode = regionCode,
                        permittedRegions = effectiveRegions,
                        allRegions = effectiveRegions,
                        onSelectRegion = { selectedCode ->
                            regionCode = selectedCode
                            regionError = false
                            errorMessage = null
                        },
                        allowUnassigned = false,
                        label = "Wilayah *",
                        placeholderText = "Pilih wilayah domisili Anda...",
                        helperText = if (regionError) {
                            "Wilayah wajib dipilih sebelum melanjutkan pendaftaran"
                        } else {
                            "Wajib dipilih — data otomatis masuk ke Pelanggan Kredit & Debitur Hutang Piutang"
                        },
                        requireExplicitSelection = true,
                        isError = regionError,
                        testTag = "customer_portal_region_dropdown"
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(180); errorMessage = null },
                        label = { Text("Pekerjaan / Keterangan *") },
                        placeholder = { Text("Contoh: Wiraswasta / Karyawan Swasta") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_portal_notes_input")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    val kycFilledCount = listOf(facePhotoBase64, ktpPhotoBase64, signatureBase64).count { it.isNotBlank() }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Berkas Verifikasi Wajib (KYC) * ($kycFilledCount/3)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Semua biodata dan berkas verifikasi (Foto Wajah, Foto KTP & Tanda Tangan) wajib dilengkapi sebelum mendaftar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (kycFilledCount == 3) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    CustomerKycFormSection(
                        facePhotoBase64 = facePhotoBase64,
                        ktpPhotoBase64 = ktpPhotoBase64,
                        signatureBase64 = signatureBase64,
                        onFaceChanged = { facePhotoBase64 = it; errorMessage = null },
                        onKtpChanged = {
                            ktpPhotoBase64 = it
                            if (it.isBlank()) ktpScanStatusText = null
                            errorMessage = null
                        },
                        onSignatureChanged = { signatureBase64 = it; errorMessage = null },
                        isScanningKtpOcr = isScanningKtpOcr,
                        ktpScanStatusText = ktpScanStatusText,
                        onKtpScanningChanged = { isScanningKtpOcr = it },
                        onKtpScanned = { applyScanResult(it) },
                        onRescanKtpNow = { rescanKtp() }
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val store = selectedStore
                            val cleanName = InputSanitizer.sanitizeText(name, maxLength = 80)
                            val cleanKtp = FormatUtils.normalizeKtp(InputSanitizer.sanitizeNik(ktpNumber))
                            val cleanPhone = InputSanitizer.sanitizePhone(phone)
                            val cleanAddr = InputSanitizer.sanitizeText(address, maxLength = 200, allowNewlines = true)
                            val cleanRegion = RegionCatalog.normalizeCode(regionCode)
                            val cleanNotes = InputSanitizer.sanitizeText(notes, maxLength = 180)
                            when {
                                store == null -> errorMessage = "Pilih toko tujuan terlebih dahulu."
                                cleanName.length < 2 -> errorMessage = "Nama lengkap wajib diisi (minimal 2 karakter)."
                                cleanKtp.length != 16 -> errorMessage = "Nomor KTP / NIK wajib diisi lengkap 16 digit."
                                cleanPhone.filter(Char::isDigit).length < 8 -> errorMessage = "Nomor HP / WhatsApp wajib diisi (minimal 8 digit)."
                                cleanAddr.length < 4 -> errorMessage = "Alamat domisili lengkap wajib diisi."
                                cleanRegion.isBlank() -> {
                                    regionError = true
                                    errorMessage = "Wilayah wajib dipilih terlebih dahulu."
                                }
                                cleanNotes.length < 2 -> errorMessage = "Pekerjaan / keterangan wajib diisi."
                                facePhotoBase64.isBlank() -> errorMessage = "Foto wajah (selfie) wajib diunggah."
                                ktpPhotoBase64.isBlank() -> errorMessage = "Foto KTP wajib diunggah."
                                signatureBase64.isBlank() -> errorMessage = "Tanda tangan digital wajib diisi."
                                else -> {
                                    regionError = false
                                    onRegisterCustomer(
                                        store,
                                        cleanName,
                                        cleanKtp,
                                        cleanPhone,
                                        cleanAddr,
                                        cleanRegion,
                                        cleanNotes,
                                        facePhotoBase64,
                                        ktpPhotoBase64,
                                        signatureBase64
                                    ) { ok, msg ->
                                        if (!ok) errorMessage = msg
                                    }
                                }
                            }
                        },
                        enabled = !isBusy && selectedStore != null,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("customer_portal_register_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Memproses Pendaftaran...")
                        } else {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Masuk & Aktifkan Limit Online")
                        }
                    }
                }
            }

            // Secondary Option: Merchant / Super User Login & Registration
            OutlinedButton(
                onClick = onSwitchToSuperUserLogin,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("switch_to_super_user_login_button")
            ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pemilik Toko? Masuk / Daftar Super User")
            }

            // Google Account Footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Akun Google Pelanggan",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = googleEmail.ifBlank { "Akun Google terhubung" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(
                        onClick = onSwitchGoogleAccount,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("customer_portal_switch_google_button")
                    ) {
                        Text("Ganti Akun")
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalHighlightBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StoreDirectoryOptionCard(
    store: OnlineStoreDirectoryEntry,
    selected: Boolean,
    onClick: () -> Unit
) {
    val logoBitmap = rememberDecodedImageBitmap(store.storeLogoBase64)
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("store_directory_option_${store.storeCode}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap,
                            contentDescription = "Logo ${store.storeName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = store.storeName,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = store.storeName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = store.storeCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (store.storeAddress.isNotBlank()) {
                    Text(
                        text = store.storeAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val modes = buildList {
                    if (store.allowCreditOnline) add("Kredit Barang")
                    if (store.allowLoanOnline) add("Hutang Tunai")
                }.joinToString(" • ")
                Text(
                    text = "Limit Awal: ${FormatUtils.formatRupiah(store.defaultCustomerLimitRupiah)} • $modes",
                    style = MaterialTheme.typography.labelSmall,
                    color = LedgerTokens.InflowGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Toko terpilih",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
