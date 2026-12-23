package com.bukukredit.bukukredit.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.FilledTonalButton
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserAccessStatus
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

import androidx.compose.runtime.LaunchedEffect
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import kotlinx.coroutines.delay

@Composable
fun RoleLoginScreen(
    profile: UserProfile?,
    googleEmail: String,
    isMasterGoogleOwner: Boolean = StaffAuthConstants.isMasterGoogleAccount(googleEmail),
    registeredLoginRole: WorkspaceRole = WorkspaceRole.SUPER_USER,
    linkedStaffUsernameHint: String = "",
    isLinkingGoogleInvite: Boolean = false,
    ownSuperUserLicense: SuperUserLicense? = null,
    ownLatestSuperUserRequest: SuperUserRegistrationRequest? = null,
    billingConfig: SuperUserBillingConfig? = null,
    masterSecurityPrefs: MasterSecurityPreferences = MasterSecurityPreferences(),
    staffCount: Int,
    onLogin: (role: WorkspaceRole, userId: String, password: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSubmitSuperUserRequest: (
        email: String,
        displayName: String,
        passwordPlain: String,
        requestedDays: Int,
        whatsappNumber: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, _, _, onRes -> onRes(false, "Pendaftaran tidak tersedia") },
    onOpenRenewalSheet: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val selectedRole = registeredLoginRole
    var userIdInput by remember(registeredLoginRole, linkedStaffUsernameHint, googleEmail) {
        mutableStateOf(
            when {
                linkedStaffUsernameHint.isNotBlank() -> linkedStaffUsernameHint
                registeredLoginRole == WorkspaceRole.SUPER_USER -> googleEmail
                else -> ""
            }
        )
    }
    var passwordInput by remember(registeredLoginRole) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember(registeredLoginRole) { mutableStateOf<String?>(null) }
    var showRegisterSuperUserDialog by remember { mutableStateOf(false) }
    var registerSuccessMessage by remember { mutableStateOf<String?>(null) }
    var lockoutRemainingSec by remember(masterSecurityPrefs.lockoutUntilMillis) {
        mutableStateOf(masterSecurityPrefs.remainingLockoutSeconds())
    }
    LaunchedEffect(masterSecurityPrefs.lockoutUntilMillis) {
        while (true) {
            val rem = masterSecurityPrefs.remainingLockoutSeconds()
            lockoutRemainingSec = rem
            if (rem <= 0) break
            delay(1000L)
        }
    }
    val isMasterLockedOut = isMasterGoogleOwner &&
        selectedRole == WorkspaceRole.SUPER_USER &&
        lockoutRemainingSec > 0

    val warningDays = (billingConfig?.expiryWarningDays ?: 3).coerceIn(1, 30)
    val superUserAccessStatus = remember(isMasterGoogleOwner, googleEmail, ownSuperUserLicense, billingConfig) {
        if (isMasterGoogleOwner) {
            SuperUserAccessStatus.MasterUnlimited
        } else {
            StaffAuthConstants.evaluateSuperUserAccess(
                activeGoogleEmail = googleEmail,
                ownLicense = ownSuperUserLicense,
                billingConfig = billingConfig
            )
        }
    }
    val isUnregisteredGoogleAccount = !isMasterGoogleOwner &&
        !isLinkingGoogleInvite &&
        selectedRole == WorkspaceRole.SUPER_USER &&
        superUserAccessStatus is SuperUserAccessStatus.NotRegistered
    var preferLoginOverRegistration by remember(googleEmail, isUnregisteredGoogleAccount) {
        mutableStateOf(false)
    }

    val storeName = profile?.storeName?.takeIf { it.isNotBlank() } ?: "BukuKredit"
    val logoBitmap = rememberDecodedImageBitmap(profile?.storeLogoBase64.orEmpty())
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(
                    state = scrollState,
                    flingBehavior = rememberSmoothVerticalFlingBehavior()
                )
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Logo & Store Header
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap,
                            contentDescription = "Logo Usaha $storeName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = "Logo $storeName",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isUnregisteredGoogleAccount && !preferLoginOverRegistration ->
                            "Akun Google belum terdaftar — lengkapi formulir pendaftaran Super User di bawah ini"
                        selectedRole == WorkspaceRole.SUPER_USER ->
                            "Masuk ke form Super User sesuai akun Google Anda"
                        selectedRole == WorkspaceRole.USER ->
                            "Akun Google Anda terdaftar sebagai User — masukkan User ID & sandi"
                        else ->
                            "Akun Google Anda terdaftar sebagai Kolektor — masukkan User ID & sandi"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Show Masa Aktif Super User only when this Google account is Super User (non-master)
            if (!isMasterGoogleOwner && selectedRole == WorkspaceRole.SUPER_USER && ownSuperUserLicense != null) {
                SuperUserActivePeriodBanner(
                    license = ownSuperUserLicense,
                    compact = true,
                    warningDays = warningDays,
                    onRenewClick = onOpenRenewalSheet
                )
            }

            if (isUnregisteredGoogleAccount && !preferLoginOverRegistration) {
                FirstTimeSuperUserRegistrationCard(
                    googleEmail = googleEmail,
                    defaultName = profile?.displayName?.ifBlank { profile.storeName }.orEmpty(),
                    ownLatestRequest = ownLatestSuperUserRequest,
                    billingConfig = billingConfig,
                    onSubmit = { email, name, password, days, wa, onResult ->
                        onSubmitSuperUserRequest(email, name, password, days, wa) { ok, msg ->
                            if (ok) {
                                registerSuccessMessage = msg
                                userIdInput = email
                            }
                            onResult(ok, msg)
                        }
                    },
                    onSwitchToLoginForm = { preferLoginOverRegistration = true }
                )
            } else {
                // Registered Role Locked Badge (shows ONLY the role bound to this Google email)
                val roleIcon = when (selectedRole) {
                    WorkspaceRole.SUPER_USER -> Icons.Rounded.AdminPanelSettings
                    WorkspaceRole.USER -> Icons.Rounded.Person
                    WorkspaceRole.COLEKTOR -> Icons.Rounded.Badge
                }
                val roleSubtitle = when (selectedRole) {
                    WorkspaceRole.SUPER_USER -> "Kontrol Penuh • Akun Super User"
                    WorkspaceRole.USER -> "Data Mandiri • Terdaftar oleh Super User"
                    WorkspaceRole.COLEKTOR -> "Penagihan • Terdaftar oleh Super User"
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("role_login_locked_badge_${selectedRole.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = roleIcon,
                                    contentDescription = selectedRole.labelId,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peran Terdaftar: ${selectedRole.labelId}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = roleSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (isLinkingGoogleInvite) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Menghubungkan akun Google Anda ke ruang kerja Super User...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Login Form Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val roleTitle = when (selectedRole) {
                            WorkspaceRole.SUPER_USER -> "Login Super User"
                            WorkspaceRole.USER -> "Login User"
                            WorkspaceRole.COLEKTOR -> "Login Kolektor"
                        }
                        val roleDesc = when (selectedRole) {
                            WorkspaceRole.SUPER_USER -> if (googleEmail.isNotBlank()) {
                                "Akun Google $googleEmail memiliki database terpisah. Masuk melalui form Super User menggunakan email Google aktif Anda atau ID Super User utama beserta Password Super User."
                            } else {
                                "Masuk dengan ID & Password Super User untuk mengelola seluruh data pada akun Google ini."
                            }
                            WorkspaceRole.USER -> "Masuk dengan User ID & Password dari Super User. Data pelanggan, kredit, dan kolektor Anda terpisah dari User lain."
                            WorkspaceRole.COLEKTOR -> "Masuk dengan User ID & Password kolektor dari User/Super User untuk penagihan cicilan dan cetak struk."
                        }

                        val isSuperUserBlocked = selectedRole == WorkspaceRole.SUPER_USER &&
                            superUserAccessStatus !is SuperUserAccessStatus.MasterUnlimited &&
                            superUserAccessStatus !is SuperUserAccessStatus.ActiveLicensed

                        Text(
                            text = roleTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = roleDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (selectedRole == WorkspaceRole.SUPER_USER) {
                            val banner = when (superUserAccessStatus) {
                                is SuperUserAccessStatus.MasterUnlimited -> LicenseBannerSpec(
                                    icon = Icons.Rounded.CheckCircle,
                                    color = LedgerTokens.InflowGreen,
                                    title = "Admin Utama — Akses Permanen",
                                    subtitle = "Akun Google utama memiliki akses penuh tanpa batas hari & dapat mengelola seluruh Super User lewat Mode Super Admin."
                                )
                                is SuperUserAccessStatus.ActiveLicensed -> LicenseBannerSpec(
                                    icon = if (superUserAccessStatus.remainingDays <= warningDays) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                                    color = if (superUserAccessStatus.remainingDays <= warningDays) LedgerTokens.DueSoonAmber else LedgerTokens.InflowGreen,
                                    title = "Masa Aktif Super User: Sisa ${superUserAccessStatus.remainingDays} hari",
                                    subtitle = "Berlaku sampai ${FormatUtils.formatDateTime(superUserAccessStatus.license.expiresAtMillis)}"
                                )
                                is SuperUserAccessStatus.Expired -> LicenseBannerSpec(
                                    icon = Icons.Rounded.TimerOff,
                                    color = LedgerTokens.OutflowRed,
                                    title = "Masa Aktif Super User Telah Habis",
                                    subtitle = "Berakhir pada ${FormatUtils.formatDateTime(superUserAccessStatus.license.expiresAtMillis)}. Akun tidak bisa login kembali sebelum waktunya ditambahkan oleh admin utama (${StaffAuthConstants.SUPER_USER_ID})."
                                )
                                is SuperUserAccessStatus.Inactive -> {
                                    val reason = superUserAccessStatus.license.suspendReason.trim()
                                    LicenseBannerSpec(
                                        icon = Icons.Rounded.Block,
                                        color = LedgerTokens.OutflowRed,
                                        title = "Akses Super User Dinonaktifkan",
                                        subtitle = if (reason.isNotBlank()) {
                                            "Alasan: $reason • Hubungi admin utama (${StaffAuthConstants.SUPER_USER_ID}) untuk mengaktifkan kembali."
                                        } else {
                                            "Hubungi admin utama (${StaffAuthConstants.SUPER_USER_ID}) untuk mengaktifkan kembali akun Super User ini."
                                        }
                                    )
                                }
                                is SuperUserAccessStatus.Maintenance -> LicenseBannerSpec(
                                    icon = Icons.Rounded.Block,
                                    color = LedgerTokens.OutflowRed,
                                    title = "Sistem Dalam Pemeliharaan",
                                    subtitle = superUserAccessStatus.message
                                )
                                is SuperUserAccessStatus.NotRegistered -> LicenseBannerSpec(
                                    icon = Icons.Rounded.Block,
                                    color = LedgerTokens.OutflowRed,
                                    title = "Akun Google Belum Terdaftar sebagai Super User",
                                    subtitle = "Kembali ke formulir pendaftaran Super User atau hubungi admin utama (${StaffAuthConstants.SUPER_USER_ID})."
                                )
                            }
                            Surface(
                                color = banner.color.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, banner.color.copy(alpha = 0.35f)),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("super_user_license_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = banner.icon,
                                        contentDescription = null,
                                        tint = banner.color,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = banner.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = banner.color
                                        )
                                        Text(
                                            text = banner.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = userIdInput,
                            onValueChange = {
                                userIdInput = it
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    if (selectedRole == WorkspaceRole.SUPER_USER) "ID Super User (Email)" else "User ID"
                                )
                            },
                            placeholder = {
                                Text(
                                    when (selectedRole) {
                                        WorkspaceRole.SUPER_USER -> googleEmail.ifBlank { "Masukkan ID Super User" }
                                        WorkspaceRole.USER -> "Contoh: user_budi"
                                        WorkspaceRole.COLEKTOR -> "Contoh: kolektor_andi"
                                    }
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (selectedRole == WorkspaceRole.SUPER_USER) KeyboardType.Email else KeyboardType.Text
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_login_userid_input")
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                errorMessage = null
                            },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_login_password_input")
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

                        if (isMasterLockedOut) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("master_brute_force_lockout_banner")
                            ) {
                                Text(
                                    text = "Perlindungan Anti Brute-Force aktif. Login Super User Utama dikunci sementara selama $lockoutRemainingSec detik.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onLogin(selectedRole, userIdInput, passwordInput) { ok, msg ->
                                    if (!ok) errorMessage = msg
                                }
                            },
                            enabled = !isSuperUserBlocked && !isMasterLockedOut,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(appearance.buttonSize.heightDp.dp)
                                .testTag("role_login_submit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when {
                                    isMasterLockedOut -> "Terkunci Sementara (${lockoutRemainingSec}d)"
                                    isSuperUserBlocked -> "Akses Super User Terkunci"
                                    else -> "Masuk sebagai ${selectedRole.labelId}"
                                }
                            )
                        }

                        // Daftar Super User button & live approval status for non-master Google accounts
                        if (!isMasterGoogleOwner && selectedRole == WorkspaceRole.SUPER_USER) {
                            val latestReq = ownLatestSuperUserRequest
                            val reqStatus = latestReq?.statusEnum()
                            if (latestReq != null && reqStatus == SuperUserRequestStatus.PENDING) {
                                Surface(
                                    color = LedgerTokens.DueSoonAmber.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.45f)),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("own_super_user_request_pending_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HourglassTop,
                                            contentDescription = null,
                                            tint = LedgerTokens.DueSoonAmber,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Pendaftaran Super User Menunggu Persetujuan",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = LedgerTokens.DueSoonAmber
                                            )
                                            Text(
                                                text = "Atas nama ${latestReq.displayName} • ${latestReq.requestedDays} hari • WA: ${latestReq.whatsappNumber}. Pemberitahuan sudah dikirim ke ${StaffAuthConstants.SUPER_USER_ID}.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            } else if (latestReq != null && reqStatus == SuperUserRequestStatus.REJECTED) {
                                Surface(
                                    color = LedgerTokens.OutflowRed.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, LedgerTokens.OutflowRed.copy(alpha = 0.35f)),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("own_super_user_request_rejected_banner")
                                ) {
                                    Text(
                                        text = "Pendaftaran Super User sebelumnya ditolak oleh admin utama. Anda dapat mengirim pendaftaran ulang dengan data terbaru.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTokens.OutflowRed,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (!registerSuccessMessage.isNullOrBlank()) {
                                Surface(
                                    color = LedgerTokens.InflowGreen.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.35f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = registerSuccessMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTokens.InflowGreen,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            val allowNewRegistrations = billingConfig?.allowNewRegistrations ?: true
                            if (allowNewRegistrations) {
                                FilledTonalButton(
                                    onClick = {
                                        errorMessage = null
                                        if (isUnregisteredGoogleAccount) {
                                            preferLoginOverRegistration = false
                                        } else {
                                            showRegisterSuperUserDialog = true
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_register_super_user_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (reqStatus == SuperUserRequestStatus.PENDING) {
                                            "Ubah / Kirim Ulang Daftar Super User"
                                        } else {
                                            "Buka Formulir Daftar Super User"
                                        }
                                    )
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Pendaftaran Super User baru sedang ditutup sementara oleh Admin Utama.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenRenewalSheet,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("role_login_renew_super_user_button")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Perpanjang Sewa Super User & Upload Bukti")
                            }
                        }

                        if (selectedRole != WorkspaceRole.SUPER_USER && staffCount == 0) {
                            Text(
                                text = "Belum ada akun User/Kolektor terdaftar. Masuk sebagai Super User terlebih dahulu untuk menambahkan akun User & Kolektor.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Cloud Sync Status Footer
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Database Cloud Terpisah Aktif",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = googleEmail.ifBlank { "Akun Google terhubung" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    TextButton(
                        onClick = onSwitchGoogleAccount,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("role_login_switch_google_button")
                    ) {
                        Text("Ganti Cloud")
                    }
                }
            }
        }
    }

    if (showRegisterSuperUserDialog) {
        RegisterSuperUserDialog(
            googleEmail = googleEmail,
            defaultName = profile?.displayName?.ifBlank { profile.storeName }.orEmpty(),
            defaultDays = (billingConfig?.defaultTrialDays ?: 30).coerceIn(1, 365),
            onDismiss = { showRegisterSuperUserDialog = false },
            onSubmit = { email, name, password, days, wa, onResult ->
                onSubmitSuperUserRequest(email, name, password, days, wa) { ok, msg ->
                    if (ok) {
                        registerSuccessMessage = msg
                        userIdInput = email
                    }
                    onResult(ok, msg)
                }
            }
        )
    }
}

private data class LicenseBannerSpec(
    val icon: ImageVector,
    val color: androidx.compose.ui.graphics.Color,
    val title: String,
    val subtitle: String
)

