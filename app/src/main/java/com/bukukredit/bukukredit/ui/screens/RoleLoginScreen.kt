package com.bukukredit.bukukredit.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.firebase.AuthManager
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserAccessStatus
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.service.BiometricAuthHelper
import com.bukukredit.bukukredit.service.BiometricAvailability
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.util.EmailOtpChallenge
import com.bukukredit.bukukredit.util.EmailOtpResetManager
import com.bukukredit.bukukredit.util.EmailOtpVerifyResult
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.bukukredit.bukukredit.util.PasswordStrengthLevel
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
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
    onSetupInitialMasterPassword: (newPassword: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, onRes ->
        onRes(false, "Pembuatan sandi tidak tersedia")
    },
    onResetPasswordWithEmailOtp: (
        role: WorkspaceRole,
        targetEmailOrUserId: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, onRes -> onRes(false, "Reset sandi tidak tersedia") },
    onSubmitSuperUserRequest: (
        email: String,
        displayName: String,
        passwordPlain: String,
        requestedDays: Int,
        whatsappNumber: String,
        storeName: String,
        businessType: String,
        businessLocation: String,
        fullAddress: String,
        additionalNotes: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, onRes -> onRes(false, "Pendaftaran tidak tersedia") },
    onOpenRenewalSheet: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit
) {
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
    var confirmNewMasterPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember(registeredLoginRole) { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showRegisterSuperUserDialog by remember { mutableStateOf(false) }
    var showForgotPasswordOtpDialog by remember { mutableStateOf(false) }
    var registerSuccessMessage by remember { mutableStateOf<String?>(null) }
    var lockoutRemainingSec by remember(masterSecurityPrefs.lockoutUntilMillis) {
        mutableIntStateOf(masterSecurityPrefs.remainingLockoutSeconds())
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

    val needsInitialMasterPasswordSetup = isMasterGoogleOwner &&
        selectedRole == WorkspaceRole.SUPER_USER &&
        !MasterSecurityManager.hasConfiguredMasterPassword(
            localCustomHash = masterSecurityPrefs.customMasterPasswordHash,
            cloudCustomHash = profile?.superUserPasswordHash
        )

    val warningDays = (billingConfig?.expiryWarningDays ?: 3).coerceIn(1, 30)
    val superUserAccessStatus = remember(
        isMasterGoogleOwner,
        googleEmail,
        ownSuperUserLicense,
        ownLatestSuperUserRequest,
        billingConfig
    ) {
        if (isMasterGoogleOwner) {
            SuperUserAccessStatus.MasterUnlimited
        } else {
            StaffAuthConstants.evaluateSuperUserAccess(
                activeGoogleEmail = googleEmail,
                ownLicense = ownSuperUserLicense,
                billingConfig = billingConfig,
                ownLatestRequest = ownLatestSuperUserRequest
            )
        }
    }
    val effectiveBannerLicense = remember(ownSuperUserLicense, ownLatestSuperUserRequest) {
        StaffAuthConstants.resolveEffectiveSuperUserLicense(
            ownLicense = ownSuperUserLicense,
            ownLatestRequest = ownLatestSuperUserRequest
        )
    }
    val isUnregisteredGoogleAccount = !isMasterGoogleOwner &&
        !isLinkingGoogleInvite &&
        selectedRole == WorkspaceRole.SUPER_USER &&
        superUserAccessStatus is SuperUserAccessStatus.NotRegistered
    var preferLoginOverRegistration by remember(googleEmail, isUnregisteredGoogleAccount) {
        mutableStateOf(false)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f || isSystemInDarkTheme()
    val textPrimary = if (isDark) AuthWarmPalette.darkTextPrimary else AuthWarmPalette.lightTextPrimary
    val textSecondary = if (isDark) AuthWarmPalette.darkTextSecondary else AuthWarmPalette.lightTextSecondary
    val emeraldAccent = if (isDark) Color(0xFF6EC07A) else AuthWarmPalette.emeraldPrimary
    val cardBg = if (isDark) AuthWarmPalette.darkCardSurface.copy(alpha = 0.90f) else AuthWarmPalette.lightCardSurface.copy(alpha = 0.92f)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.85f)
    val sageBannerBg = if (isDark) AuthWarmPalette.darkSageTint else AuthWarmPalette.lightSageTint
    val sageBannerBorder = emeraldAccent.copy(alpha = if (isDark) 0.45f else 0.55f)
    val fieldShape = RoundedCornerShape(16.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = emeraldAccent,
        unfocusedBorderColor = if (isDark) AuthWarmPalette.fieldBorderDark else AuthWarmPalette.fieldBorderLight,
        focusedLabelColor = emeraldAccent,
        unfocusedLabelColor = textSecondary,
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        focusedLeadingIconColor = emeraldAccent,
        unfocusedLeadingIconColor = textSecondary,
        focusedTrailingIconColor = textSecondary,
        unfocusedTrailingIconColor = textSecondary
    )

    val storeName = profile?.storeName?.takeIf { it.isNotBlank() } ?: "BukuKredit"
    val logoBitmap = rememberDecodedImageBitmap(profile?.storeLogoBase64.orEmpty())
    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(AuthWarmPalette.bgDarkCenter, AuthWarmPalette.bgDarkOuter)
                    } else {
                        listOf(AuthWarmPalette.bgLightCenter, AuthWarmPalette.bgLightOuter)
                    },
                    radius = 1400f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .verticalScroll(
                    state = scrollState,
                    flingBehavior = rememberSmoothVerticalFlingBehavior()
                )
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            // Circular Store Emblem matching reference screenshot
            Surface(
                shape = CircleShape,
                color = sageBannerBg,
                border = BorderStroke(2.dp, emeraldAccent.copy(alpha = 0.42f)),
                modifier = Modifier.size(82.dp)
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
                            tint = emeraldAccent,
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
                    color = textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isUnregisteredGoogleAccount && !preferLoginOverRegistration ->
                            "Akun Google belum terdaftar — lengkapi formulir pendaftaran Super User (otomatis aktif 7 hari)"
                        needsInitialMasterPasswordSetup ->
                            "Buat sandi baru Super User Utama untuk akun Google Anda"
                        selectedRole == WorkspaceRole.SUPER_USER ->
                            "Masuk ke form Super User sesuai akun Google Anda"
                        selectedRole == WorkspaceRole.USER ->
                            "Akun Google Anda terdaftar sebagai User — masukkan User ID & sandi"
                        else ->
                            "Akun Google Anda terdaftar sebagai Kolektor — masukkan User ID & sandi"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            if (!isMasterGoogleOwner && selectedRole == WorkspaceRole.SUPER_USER && effectiveBannerLicense != null) {
                SuperUserActivePeriodBanner(
                    license = effectiveBannerLicense,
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
                    onSubmit = { email, fullName, password, wa, sName, bType, bLoc, addr, notes, onResult ->
                        onSubmitSuperUserRequest(
                            email,
                            fullName,
                            password,
                            StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS,
                            wa,
                            sName,
                            bType,
                            bLoc,
                            addr,
                            notes
                        ) { ok, msg ->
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
                // Registered Role Pill Badge matching Screenshot 4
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
                    color = sageBannerBg,
                    border = BorderStroke(1.3.dp, sageBannerBorder),
                    shape = RoundedCornerShape(18.dp),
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
                            color = AuthWarmPalette.emeraldPrimary,
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = roleIcon,
                                    contentDescription = selectedRole.labelId,
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Peran Terdaftar: ${selectedRole.labelId}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = roleSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                        }
                    }
                }

                if (isLinkingGoogleInvite) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp),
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

                // Main Frosted Login / Initial Master Password Card matching Screenshot 4
                Surface(
                    color = cardBg,
                    border = BorderStroke(1.2.dp, cardBorder),
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val roleTitle = when {
                            needsInitialMasterPasswordSetup -> "Buat Sandi Super User Utama"
                            selectedRole == WorkspaceRole.SUPER_USER -> "Login Super User"
                            selectedRole == WorkspaceRole.USER -> "Login User"
                            else -> "Login Kolektor"
                        }
                        val roleDesc = when {
                            needsInitialMasterPasswordSetup ->
                                "Sandi bawaan yang tertanam telah dihapus demi keamanan. Silakan buat sandi Super User Utama baru langsung di form ini untuk akun $googleEmail."
                            selectedRole == WorkspaceRole.SUPER_USER -> if (googleEmail.isNotBlank()) {
                                "Akun Google $googleEmail memiliki database terpisah. Masuk melalui form Super User menggunakan email Google aktif Anda atau ID Super User utama beserta Password Super User."
                            } else {
                                "Masuk dengan ID & Password Super User untuk mengelola seluruh data pada akun Google ini."
                            }
                            selectedRole == WorkspaceRole.USER ->
                                "Masuk dengan User ID & Password dari Super User. Data pelanggan, kredit, dan kolektor Anda terpisah dari User lain."
                            else ->
                                "Masuk dengan User ID & Password kolektor dari User/Super User untuk penagihan cicilan dan cetak struk."
                        }

                        val isSuperUserBlocked = selectedRole == WorkspaceRole.SUPER_USER &&
                            superUserAccessStatus !is SuperUserAccessStatus.MasterUnlimited &&
                            superUserAccessStatus !is SuperUserAccessStatus.ActiveLicensed

                        Text(
                            text = roleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                        Text(
                            text = roleDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )

                        if (selectedRole == WorkspaceRole.SUPER_USER) {
                            val banner = when (superUserAccessStatus) {
                                is SuperUserAccessStatus.MasterUnlimited -> LicenseBannerSpec(
                                    icon = Icons.Rounded.CheckCircle,
                                    color = emeraldAccent,
                                    title = "Admin Utama — Akses Permanen",
                                    subtitle = "Akun Google utama memiliki akses penuh tanpa batas hari & dapat mengelola seluruh Super User lewat Mode Super Admin."
                                )
                                is SuperUserAccessStatus.ActiveLicensed -> LicenseBannerSpec(
                                    icon = if (superUserAccessStatus.remainingDays <= warningDays) Icons.Rounded.Schedule else Icons.Rounded.CheckCircle,
                                    color = if (superUserAccessStatus.remainingDays <= warningDays) LedgerTokens.DueSoonAmber else emeraldAccent,
                                    title = "Masa Aktif Super User: Sisa ${superUserAccessStatus.remainingDays} hari",
                                    subtitle = "Berlaku sampai ${FormatUtils.formatDateTime(superUserAccessStatus.license.expiresAtMillis)}"
                                )
                                is SuperUserAccessStatus.Expired -> LicenseBannerSpec(
                                    icon = Icons.Rounded.TimerOff,
                                    color = LedgerTokens.OutflowRed,
                                    title = "Masa Aktif Super User Telah Habis",
                                    subtitle = "Berakhir pada ${FormatUtils.formatDateTime(superUserAccessStatus.license.expiresAtMillis)}. Ajukan perpanjangan sewa atau hubungi admin utama (${StaffAuthConstants.SUPER_USER_ID})."
                                )
                                is SuperUserAccessStatus.Inactive -> {
                                    val reason = superUserAccessStatus.license.suspendReason.trim()
                                    LicenseBannerSpec(
                                        icon = Icons.Rounded.Block,
                                        color = LedgerTokens.OutflowRed,
                                        title = "Akses Super User Diblokir / Dinonaktifkan",
                                        subtitle = if (reason.isNotBlank()) {
                                            "Alasan: $reason • Hubungi admin utama (${StaffAuthConstants.SUPER_USER_ID})."
                                        } else {
                                            "Akses Super User diblokir oleh admin utama (${StaffAuthConstants.SUPER_USER_ID})."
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
                                    subtitle = "Lengkapi formulir pendaftaran Super User untuk langsung aktif otomatis ${StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS} hari."
                                )
                            }
                            Surface(
                                color = if (banner.color == emeraldAccent) sageBannerBg else banner.color.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, banner.color.copy(alpha = 0.42f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("super_user_license_status_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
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
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = banner.color
                                        )
                                        Text(
                                            text = banner.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = userIdInput,
                            onValueChange = {
                                if (!needsInitialMasterPasswordSetup) {
                                    userIdInput = it
                                    errorMessage = null
                                }
                            },
                            readOnly = needsInitialMasterPasswordSetup,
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
                            shape = fieldShape,
                            colors = fieldColors,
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
                            label = {
                                Text(
                                    if (needsInitialMasterPasswordSetup) "Buat Sandi Baru (Min. 6 karakter)" else "Password"
                                )
                            },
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
                            shape = fieldShape,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("role_login_password_input")
                        )

                        if (needsInitialMasterPasswordSetup) {
                            if (passwordInput.isNotEmpty()) {
                                val strength = remember(passwordInput) {
                                    MasterSecurityManager.evaluatePasswordStrength(passwordInput)
                                }
                                val strColor = when (strength.level) {
                                    PasswordStrengthLevel.WEAK -> LedgerTokens.OutflowRed
                                    PasswordStrengthLevel.MEDIUM -> LedgerTokens.DueSoonAmber
                                    PasswordStrengthLevel.STRONG,
                                    PasswordStrengthLevel.VERY_STRONG -> emeraldAccent
                                }
                                LinearProgressIndicator(
                                    progress = { strength.score / 100f },
                                    color = strColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Text(
                                    text = "Kekuatan: ${strength.level.labelId} — ${strength.advice}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strColor
                                )
                            }

                            OutlinedTextField(
                                value = confirmNewMasterPassword,
                                onValueChange = {
                                    confirmNewMasterPassword = it
                                    errorMessage = null
                                },
                                label = { Text("Konfirmasi Sandi Baru") },
                                leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (confirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (confirmPasswordVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                                        )
                                    }
                                },
                                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                shape = fieldShape,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("role_login_confirm_new_master_password_input")
                            )
                        }

                        if (!infoMessage.isNullOrBlank()) {
                            Surface(
                                color = sageBannerBg,
                                border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = infoMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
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

                        if (isMasterLockedOut && !needsInitialMasterPasswordSetup) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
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

                        // Primary Emerald Pill Action Button matching Screenshot 4
                        Button(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                if (needsInitialMasterPasswordSetup) {
                                    when {
                                        passwordInput.trim().length < 6 ->
                                            errorMessage = "Sandi baru minimal 6 karakter."
                                        passwordInput != confirmNewMasterPassword ->
                                            errorMessage = "Konfirmasi sandi baru tidak cocok."
                                        else -> {
                                            onSetupInitialMasterPassword(passwordInput.trim()) { ok, msg ->
                                                if (!ok) errorMessage = msg
                                            }
                                        }
                                    }
                                } else {
                                    onLogin(selectedRole, userIdInput, passwordInput) { ok, msg ->
                                        if (!ok) errorMessage = msg
                                    }
                                }
                            },
                            enabled = if (needsInitialMasterPasswordSetup) true else (!isSuperUserBlocked && !isMasterLockedOut),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuthWarmPalette.emeraldPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("role_login_submit_button")
                        ) {
                            Icon(
                                imageVector = if (needsInitialMasterPasswordSetup) Icons.Rounded.Key else Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    needsInitialMasterPasswordSetup -> "Simpan Sandi Baru & Masuk"
                                    isMasterLockedOut -> "Terkunci Sementara (${lockoutRemainingSec}d)"
                                    isSuperUserBlocked -> "Akses Super User Terkunci"
                                    else -> "Masuk sebagai ${selectedRole.labelId}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Outlined "Lupa Sandi" (OTP Email) Button directly below Submit matching Screenshot 4
                        if (!needsInitialMasterPasswordSetup && selectedRole != WorkspaceRole.COLEKTOR) {
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    showForgotPasswordOtpDialog = true
                                },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isDark) AuthWarmPalette.fieldBorderDark else AuthWarmPalette.fieldBorderLight
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = emeraldAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("role_login_forgot_password_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = emeraldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Lupa Sandi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = emeraldAccent
                                )
                            }
                        }

                        // Non-master Super User secondary actions (renewal / registration)
                        if (!isMasterGoogleOwner && selectedRole == WorkspaceRole.SUPER_USER) {
                            if (!registerSuccessMessage.isNullOrBlank()) {
                                Surface(
                                    color = sageBannerBg,
                                    border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = registerSuccessMessage!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = emeraldAccent,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (superUserAccessStatus is SuperUserAccessStatus.NotRegistered) {
                                val allowNewRegistrations = billingConfig?.allowNewRegistrations ?: true
                                if (allowNewRegistrations) {
                                    FilledTonalButton(
                                        onClick = {
                                            errorMessage = null
                                            preferLoginOverRegistration = false
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("open_register_super_user_button")
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Daftar Super User (Otomatis Aktif 7 Hari)")
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenRenewalSheet,
                                shape = RoundedCornerShape(18.dp),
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
                                color = emeraldAccent
                            )
                        }
                    }
                }
            }

            // Bottom Cloud Status Footer matching Screenshot 4
            Surface(
                color = if (isDark) AuthWarmPalette.darkCardSurface.copy(alpha = 0.72f) else AuthWarmPalette.lightCardSurface.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, cardBorder.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            tint = emeraldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Database Cloud Terpisah Aktif",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                            Text(
                                text = googleEmail.ifBlank { "Akun Google terhubung" },
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    TextButton(
                        onClick = onSwitchGoogleAccount,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("role_login_switch_google_button")
                    ) {
                        Text(
                            text = "Ganti Cloud",
                            color = emeraldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showRegisterSuperUserDialog) {
        RegisterSuperUserDialog(
            googleEmail = googleEmail,
            defaultName = profile?.displayName?.ifBlank { profile.storeName }.orEmpty(),
            defaultDays = StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS,
            onDismiss = { showRegisterSuperUserDialog = false },
            onSubmit = { email, name, password, days, wa, onResult ->
                onSubmitSuperUserRequest(
                    email,
                    name,
                    password,
                    days,
                    wa,
                    name,
                    "Kredit Barang",
                    "",
                    "",
                    ""
                ) { ok, msg ->
                    if (ok) {
                        registerSuccessMessage = msg
                        userIdInput = email
                    }
                    onResult(ok, msg)
                }
            }
        )
    }

    if (showForgotPasswordOtpDialog) {
        ForgotPasswordOtpDialog(
            role = selectedRole,
            defaultEmail = googleEmail.ifBlank { userIdInput },
            defaultUserId = userIdInput,
            onDismiss = { showForgotPasswordOtpDialog = false },
            onPasswordResetSuccess = { newPass, onResult ->
                onResetPasswordWithEmailOtp(
                    selectedRole,
                    userIdInput.ifBlank { googleEmail },
                    newPass
                ) { ok, msg ->
                    if (ok) {
                        passwordInput = ""
                        infoMessage = msg
                        errorMessage = null
                    }
                    onResult(ok, msg)
                }
            }
        )
    }
}

private enum class OtpResetStep {
    REQUEST_OTP,
    VERIFY_OTP,
    NEW_PASSWORD
}

@Composable
private fun ForgotPasswordOtpDialog(
    role: WorkspaceRole,
    defaultEmail: String,
    defaultUserId: String,
    onDismiss: () -> Unit,
    onPasswordResetSuccess: (newPassword: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(OtpResetStep.REQUEST_OTP) }
    var emailInput by remember(defaultEmail) { mutableStateOf(defaultEmail.trim()) }
    var challenge by remember { mutableStateOf<EmailOtpChallenge?>(null) }
    var activePlainOtpForEmailClient by remember { mutableStateOf<String?>(null) }
    var otpDeliveredViaNotification by remember { mutableStateOf(false) }
    var fallbackBiometricVerifiedOtp by remember { mutableStateOf<String?>(null) }
    var otpInput by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNewPass by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var statusInfo by remember { mutableStateOf<String?>(null) }
    var remainingExpirySec by remember { mutableIntStateOf(0) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(challenge) {
        val current = challenge ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            remainingExpirySec = current.remainingSeconds(now)
            resendCooldownSec = current.resendCooldownSeconds(now)
            if (remainingExpirySec <= 0 && resendCooldownSec <= 0) break
            delay(1000L)
        }
    }

    fun dispatchNewOtpChallenge(verifiedEmail: String) {
        val (plainOtp, newChallenge) = EmailOtpResetManager.generateChallenge(verifiedEmail)
        challenge = newChallenge
        activePlainOtpForEmailClient = plainOtp
        fallbackBiometricVerifiedOtp = null
        otpInput = ""
        val sentNotif = ReminderNotificationHelper.showPasswordResetOtpNotification(
            context = context,
            targetEmail = verifiedEmail,
            otpCode = plainOtp,
            expiryMinutes = 5
        )
        otpDeliveredViaNotification = sentNotif
        statusError = null
        statusInfo = if (sentNotif) {
            "Kode OTP 6 digit telah dikirim melalui notifikasi keamanan untuk ${EmailOtpResetManager.maskEmail(verifiedEmail)} (berlaku 5 menit)."
        } else {
            "Izin notifikasi belum aktif. Gunakan tombol verifikasi perangkat atau kirim salinan ke aplikasi email Anda untuk melihat kode OTP."
        }
        step = OtpResetStep.VERIFY_OTP
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val clean = emailInput.trim().lowercase()
        isWorking = true
        AuthManager.verifyActiveEmailOwnership(
            expectedEmail = clean,
            scope = scope,
            onVerified = { verifiedEmail ->
                isWorking = false
                dispatchNewOtpChallenge(verifiedEmail)
            },
            onError = { err ->
                isWorking = false
                statusError = err
            }
        )
    }

    fun requestOtpNow() {
        val clean = emailInput.trim().lowercase()
        if (!clean.contains("@") || clean.length < 5) {
            statusError = "Masukkan alamat email Google yang valid."
            return
        }
        statusError = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        isWorking = true
        AuthManager.verifyActiveEmailOwnership(
            expectedEmail = clean,
            scope = scope,
            onVerified = { verifiedEmail ->
                isWorking = false
                dispatchNewOtpChallenge(verifiedEmail)
            },
            onError = { err ->
                isWorking = false
                statusError = err
            }
        )
    }

    val isEmailLocked = defaultEmail.contains("@")

    MonetAlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        icon = {
            Icon(
                imageVector = when (step) {
                    OtpResetStep.REQUEST_OTP -> Icons.Rounded.Email
                    OtpResetStep.VERIFY_OTP -> Icons.Rounded.MarkEmailRead
                    OtpResetStep.NEW_PASSWORD -> Icons.Rounded.Key
                },
                contentDescription = null,
                tint = AuthWarmPalette.emeraldPrimary
            )
        },
        title = {
            Text(
                text = when (step) {
                    OtpResetStep.REQUEST_OTP -> "Lupa Sandi — OTP Email"
                    OtpResetStep.VERIFY_OTP -> "Verifikasi Kode OTP 6 Digit"
                    OtpResetStep.NEW_PASSWORD -> "Buat Sandi Baru"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            val dialogScroll = rememberScrollState()
            BindScrollPerformanceGate(dialogScroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScroll),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    OtpResetStep.REQUEST_OTP -> {
                        Text(
                            text = "Masukkan email Google terdaftar untuk akun ${role.labelId} (${defaultUserId.ifBlank { defaultEmail }}). Sistem akan memverifikasi kepemilikan email Google dan mengirim kode OTP 6 digit berlaku 5 menit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { if (!isEmailLocked) { emailInput = it.trim(); statusError = null } },
                            readOnly = isEmailLocked,
                            label = { Text("Email Google Terdaftar") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_reset_email_input")
                        )
                    }

                    OtpResetStep.VERIFY_OTP -> {
                        if (!statusInfo.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusInfo!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (remainingExpirySec > 0) {
                                    "Berlaku: ${EmailOtpResetManager.formatCountdown(remainingExpirySec)}"
                                } else {
                                    "Kode OTP kedaluwarsa"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingExpirySec > 0) AuthWarmPalette.emeraldPrimary else LedgerTokens.OutflowRed
                            )
                            Text(
                                text = "Sisa coba: ${challenge?.remainingAttempts() ?: 0}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { raw ->
                                otpInput = raw.filter(Char::isDigit).take(EmailOtpResetManager.OTP_LENGTH)
                                statusError = null
                            },
                            label = { Text("Kode OTP 6 Digit") },
                            placeholder = { Text("Masukkan 6 angka OTP") },
                            leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_reset_code_input")
                        )

                        if (!otpDeliveredViaNotification && fallbackBiometricVerifiedOtp != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Kode OTP Terverifikasi Perangkat: ${fallbackBiometricVerifiedOtp!!.chunked(3).joinToString(" ")}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Optional Email App copy dispatch (mailto:) + Biometric fallback if notifications blocked
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val code = activePlainOtpForEmailClient ?: return@OutlinedButton
                                    val target = challenge?.emailNormalized ?: emailInput.trim()
                                    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:")
                                        putExtra(Intent.EXTRA_EMAIL, arrayOf(target))
                                        putExtra(Intent.EXTRA_SUBJECT, "Kode OTP Reset Sandi BukuKredit")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Kode OTP reset sandi BukuKredit Anda: ${code.chunked(3).joinToString(" ")}\nBerlaku selama 5 menit untuk akun $target."
                                        )
                                    }
                                    runCatching { context.startActivity(mailIntent) }
                                        .onFailure { statusError = "Aplikasi email tidak ditemukan di perangkat." }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buka Email", maxLines = 1)
                            }
                            if (!otpDeliveredViaNotification) {
                                OutlinedButton(
                                    onClick = {
                                        val code = activePlainOtpForEmailClient ?: return@OutlinedButton
                                        if (BiometricAuthHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE) {
                                            BiometricAuthHelper.authenticate(
                                                context = context,
                                                title = "Tampilkan Kode OTP",
                                                subtitle = "Konfirmasi identitas pemilik perangkat untuk menampilkan OTP.",
                                                onSuccess = { fallbackBiometricVerifiedOtp = code },
                                                onError = { err -> statusError = err }
                                            )
                                        } else {
                                            fallbackBiometricVerifiedOtp = code
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tampilkan OTP", maxLines = 1)
                                }
                            }
                        }

                        TextButton(
                            enabled = resendCooldownSec <= 0 && !isWorking,
                            onClick = { requestOtpNow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_reset_resend_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (resendCooldownSec > 0) {
                                    "Kirim Ulang OTP (${resendCooldownSec}d)"
                                } else {
                                    "Kirim Ulang Kode OTP"
                                }
                            )
                        }
                    }

                    OtpResetStep.NEW_PASSWORD -> {
                        val strength = remember(newPassword) {
                            MasterSecurityManager.evaluatePasswordStrength(newPassword)
                        }
                        Text(
                            text = "Verifikasi OTP berhasil! Buat sandi baru minimal 6 karakter untuk akun ${EmailOtpResetManager.maskEmail(challenge?.emailNormalized ?: emailInput)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it; statusError = null },
                            label = { Text("Sandi Baru *") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showNewPass = !showNewPass }) {
                                    Icon(
                                        if (showNewPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Tampilkan sandi"
                                    )
                                }
                            },
                            visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_reset_new_password_input")
                        )
                        if (newPassword.isNotEmpty()) {
                            val strColor = when (strength.level) {
                                PasswordStrengthLevel.WEAK -> LedgerTokens.OutflowRed
                                PasswordStrengthLevel.MEDIUM -> LedgerTokens.DueSoonAmber
                                PasswordStrengthLevel.STRONG,
                                PasswordStrengthLevel.VERY_STRONG -> AuthWarmPalette.emeraldPrimary
                            }
                            LinearProgressIndicator(
                                progress = { strength.score / 100f },
                                color = strColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "Kekuatan: ${strength.level.labelId} — ${strength.advice}",
                                style = MaterialTheme.typography.labelSmall,
                                color = strColor
                            )
                        }
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; statusError = null },
                            label = { Text("Konfirmasi Sandi Baru *") },
                            leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                            visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_reset_confirm_password_input")
                        )
                    }
                }

                if (!statusError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isWorking,
                onClick = {
                    when (step) {
                        OtpResetStep.REQUEST_OTP -> requestOtpNow()
                        OtpResetStep.VERIFY_OTP -> {
                            val current = challenge
                            if (current == null) {
                                statusError = "Silakan kirim kode OTP terlebih dahulu."
                                return@Button
                            }
                            when (val res = EmailOtpResetManager.verifyCode(current, otpInput)) {
                                is EmailOtpVerifyResult.Verified -> {
                                    challenge = res.updatedChallenge
                                    activePlainOtpForEmailClient = null
                                    fallbackBiometricVerifiedOtp = null
                                    statusError = null
                                    step = OtpResetStep.NEW_PASSWORD
                                }
                                is EmailOtpVerifyResult.InvalidCode -> {
                                    challenge = res.updatedChallenge
                                    statusError = "Kode OTP tidak cocok. Sisa ${res.remainingAttempts} percobaan."
                                }
                                EmailOtpVerifyResult.Expired -> {
                                    statusError = "Kode OTP sudah kedaluwarsa. Tekan 'Kirim Ulang Kode OTP'."
                                }
                                EmailOtpVerifyResult.LockedOut -> {
                                    statusError = "Terlalu banyak percobaan salah. Minta kode OTP baru."
                                }
                            }
                        }
                        OtpResetStep.NEW_PASSWORD -> {
                            val cleanNew = newPassword.trim()
                            when {
                                cleanNew.length < 6 -> statusError = "Sandi baru minimal 6 karakter."
                                newPassword != confirmPassword -> statusError = "Konfirmasi sandi baru tidak cocok."
                                else -> {
                                    isWorking = true
                                    statusError = null
                                    onPasswordResetSuccess(cleanNew) { ok, msg ->
                                        isWorking = false
                                        if (ok) {
                                            onDismiss()
                                        } else {
                                            statusError = msg
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuthWarmPalette.emeraldPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("otp_reset_primary_button")
            ) {
                if (isWorking) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    when (step) {
                        OtpResetStep.REQUEST_OTP -> "Kirim Kode OTP"
                        OtpResetStep.VERIFY_OTP -> "Verifikasi OTP"
                        OtpResetStep.NEW_PASSWORD -> "Simpan Sandi Baru"
                    }
                )
            }
        },
        dismissButton = {
            OutlinedButton(enabled = !isWorking, onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

private data class LicenseBannerSpec(
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val subtitle: String
)
