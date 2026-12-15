package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AiFeatureAccessPolicy
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.ChatMediaType
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.service.InAppSuperUserAlert
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.MainViewModel
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.LocalTopCurvedBoundaryClearance
import com.bukukredit.bukukredit.ui.theme.topCurvedBoundaryClearanceFor
import com.bukukredit.bukukredit.util.MasterSecurityPreferences

/**
 * Modular, lazily-mounted host for Super Admin Mode (only composed when the master owner
 * explicitly opens Mode Super Admin, keeping initial MainActivity composition fast and lean).
 */
@Composable
fun SuperAdminWorkspaceHost(
    adminData: LedgerWorkspaceData,
    googleEmail: String,
    appearance: AppAppearancePreferences,
    masterSecurityPrefs: MasterSecurityPreferences,
    isMutating: Boolean,
    snackbarHostState: SnackbarHostState,
    initialTab: SuperAdminTab,
    viewModel: MainViewModel,
    playAppSound: (SoundEvent) -> Unit,
    showSuperUserChatSheet: Boolean,
    chatInitialRecipientEmail: String?,
    onOpenChat: (String?) -> Unit,
    onDismissChat: () -> Unit,
    pendingPinProtectedAction: Pair<String, () -> Unit>?,
    onRunWithMasterPinGuard: (String, () -> Unit) -> Unit,
    onClearPendingPinAction: () -> Unit,
    isMasterVaultLocked: Boolean,
    onUnlockVault: () -> Unit,
    activeInAppAlert: InAppSuperUserAlert?,
    onOpenNotificationAlert: (InAppSuperUserAlert) -> Unit,
    onQuickReplyChat: (InAppSuperUserAlert, String) -> Unit,
    onQuickAction: (InAppSuperUserAlert, String) -> Unit,
    onAlertInteractionChanged: (Boolean) -> Unit,
    onDismissAlert: () -> Unit,
    receiptPrefs: ReceiptDisplayPreferences = ReceiptDisplayPreferences(),
    onSaveAppearance: (AppAppearancePreferences) -> Unit = {},
    onSaveReceiptPrefs: (ReceiptDisplayPreferences) -> Unit = {}
) {
    val safeTopDp = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val topCurvedClearance = topCurvedBoundaryClearanceFor(safeTopDp)

    var showSaBusinessHub by remember { mutableStateOf(false) }
    var saBusinessHubTab by remember { mutableStateOf(AiBusinessHubTab.ASSISTANT) }
    var showSaUxStudio by remember { mutableStateOf(false) }
    var saUxStudioTab by remember { mutableStateOf(AiUxStudioTab.THEME_COMFORT) }
    var showSaHeatCalendar by remember { mutableStateOf(false) }
    var showSaPasteWa by remember { mutableStateOf(false) }
    var showSaPhotoToForm by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalAppSoundPlayer provides playAppSound,
        LocalTopCurvedBoundaryClearance provides topCurvedClearance,
        LocalAiFeatureAccess provides AiFeatureAccessPolicy.ALL_ENABLED,
        LocalNewAiFeaturesVisible provides true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedAmbientBackdrop(appearance = appearance)
            SuperAdminModeScreen(
                data = adminData,
                masterSecurityPrefs = masterSecurityPrefs,
                isMutating = isMutating,
                snackbarHostState = snackbarHostState,
                initialTab = initialTab,
                onExitSuperAdmin = { viewModel.setSuperAdminMode(false) },
                onSwitchToAppMode = { targetMode ->
                    viewModel.setSuperAdminMode(false)
                    viewModel.setAppOperatingMode(targetMode)
                },
                onOpenChat = onOpenChat,
                onSaveSuperUserLicense = { existingId, email, name, passPlain, existingHash, phone, notes, days, expiresAt, active, allowedMode, maxStaff, canExport, canCalc, suspendReason, adminTag, onDone ->
                    viewModel.saveSuperUserLicense(
                        existingLicenseId = existingId,
                        email = email,
                        displayName = name,
                        passwordPlain = passPlain,
                        existingPasswordHash = existingHash,
                        phone = phone,
                        notes = notes,
                        durationDays = days,
                        expiresAtMillis = expiresAt,
                        active = active,
                        allowedAppMode = allowedMode,
                        maxStaffAccounts = maxStaff,
                        canExportBackup = canExport,
                        canUseCalculator = canCalc,
                        suspendReason = suspendReason,
                        adminTag = adminTag,
                        onDone = onDone
                    )
                },
                onExtendDays = { license, addDays, onDone ->
                    viewModel.extendSuperUserLicenseDays(license, addDays, onDone)
                },
                onAdjustDeltaDays = { license, deltaDays, onDone ->
                    viewModel.adjustSuperUserLicenseTime(license, deltaDays, onDone)
                },
                onSetExactDays = { license, exactDays, onDone ->
                    viewModel.setSuperUserExactDaysFromNow(license, exactDays, onDone)
                },
                onForceExpire = { license, onDone ->
                    onRunWithMasterPinGuard("Akhiri Masa Aktif Super User") {
                        viewModel.forceExpireSuperUserLicense(license, onDone)
                    }
                },
                onResetPassword = { license, newPass, onDone ->
                    onRunWithMasterPinGuard("Reset Sandi Super User") {
                        viewModel.resetSuperUserLicensePassword(license, newPass, onDone)
                    }
                },
                onToggleActive = { licenseId, active, reason ->
                    viewModel.toggleSuperUserLicenseActive(licenseId, active, reason)
                },
                onDeleteLicense = { licenseId ->
                    onRunWithMasterPinGuard("Hapus Lisensi Super User") {
                        viewModel.deleteSuperUserLicense(licenseId)
                    }
                },
                onBulkExtend = { addDays, onlyActive, onDone ->
                    onRunWithMasterPinGuard("Perpanjang Massal Super User") {
                        viewModel.bulkExtendSuperUserLicenses(addDays, onlyActive, onDone)
                    }
                },
                onBulkDeactivateExpired = {
                    onRunWithMasterPinGuard("Nonaktifkan Semua Super User Habis") {
                        viewModel.bulkDeactivateExpiredSuperUsers()
                    }
                },
                onSendExpiryReminders = { withinDays ->
                    viewModel.sendExpiryRemindersToExpiringSuperUsers(withinDays)
                },
                onSaveBillingConfig = { bank, accNo, holder, other, priceNote, dailyPrice, wa, qris, onDone ->
                    onRunWithMasterPinGuard("Simpan Rekening & Tarif Sewa") {
                        viewModel.saveSuperUserBillingConfig(
                            bankName = bank,
                            accountNumber = accNo,
                            accountHolderName = holder,
                            otherPaymentMethods = other,
                            priceNote = priceNote,
                            dailyPriceRupiah = dailyPrice,
                            whatsappContact = wa,
                            qrisPhotoBase64 = qris,
                            onDone = onDone
                        )
                    }
                },
                onApproveRequest = { req, overrideDays ->
                    onRunWithMasterPinGuard("Setujui Pendaftaran Super User") {
                        viewModel.approveSuperUserRequest(req, overrideDays)
                    }
                },
                onRejectRequest = { req ->
                    onRunWithMasterPinGuard("Tolak Pendaftaran Super User") {
                        viewModel.rejectSuperUserRequest(req)
                    }
                },
                onDeleteRequest = { req ->
                    onRunWithMasterPinGuard("Hapus Riwayat Pendaftaran Super User") {
                        viewModel.deleteSuperUserRegistrationRequest(req)
                    }
                },
                onApproveRenewal = { req, overrideDays ->
                    onRunWithMasterPinGuard("Setujui Perpanjangan Sewa") {
                        viewModel.approveSuperUserRenewal(req, overrideDays)
                    }
                },
                onRejectRenewal = { req ->
                    onRunWithMasterPinGuard("Tolak Perpanjangan Sewa") {
                        viewModel.rejectSuperUserRenewal(req)
                    }
                },
                onDeleteRenewal = { req ->
                    onRunWithMasterPinGuard("Hapus Riwayat Perpanjangan Sewa") {
                        viewModel.deleteSuperUserRenewal(req)
                    }
                },
                onClearProcessedRenewals = {
                    onRunWithMasterPinGuard("Bersihkan Riwayat Sewa Selesai") {
                        viewModel.deleteProcessedSuperUserRenewals()
                    }
                },
                onSendBroadcast = { text, onSent ->
                    viewModel.sendSuperUserChat(
                        targetEmail = StaffAuthConstants.SUPER_USER_CHAT_ALL,
                        targetName = "Semua Super User",
                        messageText = text,
                        onSent = onSent
                    )
                },
                onSaveGlobalControls = { allowReg, trialDays, maintMode, maintMsg, announcement, warnDays ->
                    onRunWithMasterPinGuard("Simpan Kebijakan Global Super User") {
                        viewModel.saveSuperUserGlobalControls(
                            allowNewRegistrations = allowReg,
                            defaultTrialDays = trialDays,
                            maintenanceMode = maintMode,
                            maintenanceMessage = maintMsg,
                            globalAnnouncement = announcement,
                            expiryWarningDays = warnDays
                        )
                    }
                },
                onSaveAutoReply = { enabled, message ->
                    viewModel.saveMasterAutoReplyConfig(enabled = enabled, message = message)
                },
                onPublishAppUpdate = { verName, verCode, apkName, apkSize, url, notes, mandatory, active, onDone ->
                    onRunWithMasterPinGuard("Kirim Update APK v$verName") {
                        viewModel.publishAppUpdateRelease(
                            versionName = verName,
                            versionCode = verCode,
                            apkFileName = apkName,
                            apkFileSizeBytes = apkSize,
                            downloadUrl = url,
                            releaseNotes = notes,
                            mandatory = mandatory,
                            active = active,
                            onDone = onDone
                        )
                    }
                },
                onToggleAppUpdateActive = { rel, active ->
                    viewModel.updateAppUpdateReleaseStatus(rel, active = active, mandatory = rel.mandatory)
                },
                onToggleAppUpdateMandatory = { rel, mandatory ->
                    viewModel.updateAppUpdateReleaseStatus(rel, active = rel.active, mandatory = mandatory)
                },
                onDeleteAppUpdate = { rel ->
                    onRunWithMasterPinGuard("Hapus Riwayat APK v${rel.versionName}") {
                        viewModel.deleteAppUpdateRelease(rel)
                    }
                },
                onPublishOnlinePortalApk = { verName, verCode, apkName, apkSize, url, notes, active, onDone ->
                    onRunWithMasterPinGuard("Simpan APK Pengajuan Online v$verName") {
                        viewModel.publishOnlinePortalApkRelease(
                            versionName = verName,
                            versionCode = verCode,
                            apkFileName = apkName,
                            apkFileSizeBytes = apkSize,
                            downloadUrl = url,
                            releaseNotes = notes,
                            active = active,
                            onDone = onDone
                        )
                    }
                },
                onToggleOnlinePortalApkActive = { rel, active ->
                    viewModel.updateOnlinePortalApkReleaseActive(rel, active = active)
                },
                onResolvedOnlinePortalApkSize = { releaseId, sizeBytes ->
                    viewModel.updateOnlinePortalApkResolvedSize(releaseId, sizeBytes)
                },
                onDeleteOnlinePortalApk = { rel ->
                    onRunWithMasterPinGuard("Hapus Riwayat APK Pengajuan Online v${rel.versionName}") {
                        viewModel.deleteOnlinePortalApkRelease(rel)
                    }
                },
                onMessage = { msg -> viewModel.postMessage(msg) },
                onChangeMasterPassword = { curPass, newPass, onResult ->
                    viewModel.changeMasterPassword(curPass, newPass, onResult)
                },
                onConfigureMasterPin = { enable, newPin, onResult ->
                    viewModel.configureMasterPin(enable, newPin, onResult)
                },
                onUpdateSecurityToggles = { reqPin, autoLock, flagSecure ->
                    viewModel.updateMasterSecurityToggles(reqPin, autoLock, flagSecure)
                },
                onClearAuditLog = { viewModel.clearMasterAuditLog() },
                onUpdateSuperUserAiFeatures = { lic, features, onDone ->
                    viewModel.updateSuperUserAiFeatures(lic, features, onDone)
                },
                onBulkUpdateSuperUserAiFeatures = { features, onlyActive, onDone ->
                    viewModel.bulkUpdateSuperUserAiFeatures(features, onlyActive, onDone)
                },
                onUpdateSuperUserFirebaseAppCheckToken = { lic, token, onDone ->
                    viewModel.updateSuperUserFirebaseAppCheckToken(lic, token, onDone)
                },
                onBulkUpdateSuperUserFirebaseAppCheckToken = { token, onlyActive, onDone ->
                    viewModel.bulkUpdateSuperUserFirebaseAppCheckToken(token, onlyActive, onDone)
                },
                onOpenAiBusinessHub = { tab ->
                    saBusinessHubTab = tab
                    showSaBusinessHub = true
                },
                onOpenAiUxStudio = { tab ->
                    saUxStudioTab = tab
                    showSaUxStudio = true
                },
                onOpenHeatCalendar = { showSaHeatCalendar = true },
                onOpenPasteWaTransaction = { showSaPasteWa = true },
                onOpenPhotoToForm = { showSaPhotoToForm = true },
                onToggleHideBalances = { hide ->
                    onSaveAppearance(appearance.copy(hideBalancesOnDashboard = hide))
                },
                onApplyAppearance = onSaveAppearance,
                onRunLocalSelfHeal = { viewModel.runLocalSelfHealPass() },
                onConfigureTransactionPin = { enable, newPin, requireForSensitive, onResult ->
                    viewModel.configureTransactionPin(
                        enable = enable,
                        newPin = newPin,
                        requireForSensitive = requireForSensitive,
                        onResult = onResult
                    )
                },
                onToggleFullScreenAntiScreenshot = { enabled ->
                    viewModel.setFullScreenAntiScreenshot(enabled)
                }
            )

            if (showSaBusinessHub) {
                AiBusinessSuiteHubDialog(
                    data = adminData,
                    initialTab = saBusinessHubTab,
                    onDismiss = { showSaBusinessHub = false },
                    onQuickPayCredit = {
                        showSaBusinessHub = false
                        viewModel.setSuperAdminMode(false)
                    },
                    onDirectRecordPayment = { credit, amount, method, notes ->
                        viewModel.recordInstallmentPayment(
                            credit = credit,
                            amountPaid = amount,
                            paymentMethod = method,
                            notes = notes
                        )
                    },
                    onOpenDailyRemittance = {
                        showSaBusinessHub = false
                        viewModel.setSuperAdminMode(false)
                    },
                    onStartCreditForCustomer = {
                        showSaBusinessHub = false
                        viewModel.setSuperAdminMode(false)
                    },
                    onMessage = { msg -> viewModel.postMessage(msg) }
                )
            }

            if (showSaUxStudio) {
                AiUxStudioDialog(
                    data = adminData,
                    appearancePrefs = appearance,
                    receiptPrefs = receiptPrefs,
                    initialTab = saUxStudioTab,
                    onDismiss = { showSaUxStudio = false },
                    onSaveAppearance = onSaveAppearance,
                    onSaveReceiptPrefs = onSaveReceiptPrefs,
                    onApplyCustomerFix = { orig, fix ->
                        viewModel.saveCustomer(
                            customerId = orig.id,
                            name = fix.cleanedName,
                            ktpNumber = orig.ktpNumber,
                            phone = fix.cleanedPhone,
                            address = fix.cleanedAddress,
                            notes = orig.notes,
                            facePhotoBase64 = orig.facePhotoBase64,
                            ktpPhotoBase64 = orig.ktpPhotoBase64,
                            signatureBase64 = orig.signatureBase64,
                            regionCode = orig.regionCode
                        )
                    },
                    onApplyProductFix = { orig, fix ->
                        viewModel.saveProduct(
                            productId = orig.id,
                            name = fix.cleanedName,
                            category = fix.cleanedCategory,
                            cashPrice = orig.cashPrice,
                            creditMarginPercent = orig.creditMarginPercent,
                            defaultCreditPrice = orig.defaultCreditPrice,
                            stock = orig.stock,
                            photoBase64 = orig.photoBase64
                        )
                    },
                    onApplyCreditFix = { orig, fix ->
                        viewModel.applyCreditCleanup(
                            credit = orig,
                            customerName = fix.cleanedCustomerName,
                            customerPhone = fix.cleanedCustomerPhone,
                            customerKtpNumber = fix.cleanedCustomerKtp,
                            productName = fix.cleanedProductName,
                            witness1Name = fix.cleanedWitness1Name,
                            witness2Name = fix.cleanedWitness2Name
                        )
                    },
                    onNavigateGuideAction = { actionKey ->
                        if (actionKey == "RECEIPT_STYLE") {
                            saUxStudioTab = AiUxStudioTab.RECEIPT_STYLE
                            showSaUxStudio = true
                        } else {
                            showSaUxStudio = false
                            viewModel.setSuperAdminMode(false)
                        }
                    },
                    onMessage = { msg -> viewModel.postMessage(msg) }
                )
            }

            if (showSaHeatCalendar) {
                AiSmartHeatCalendarDialog(
                    data = adminData,
                    onQuickPayCredit = {
                        showSaHeatCalendar = false
                        viewModel.setSuperAdminMode(false)
                    },
                    onDismiss = { showSaHeatCalendar = false }
                )
            }

            if (showSaPasteWa) {
                AiPasteWhatsAppTransactionDialog(
                    data = adminData,
                    onDirectRecordPayment = { credit, amount, method, notes ->
                        viewModel.recordInstallmentPayment(
                            credit = credit,
                            amountPaid = amount,
                            paymentMethod = method,
                            notes = notes
                        )
                    },
                    onDismiss = { showSaPasteWa = false }
                )
            }

            if (showSaPhotoToForm) {
                AiPhotoToFormDialog(
                    isHutangMode = adminData.appMode == com.bukukredit.bukukredit.data.model.AppOperatingMode.HUTANG_PIUTANG,
                    onDismiss = { showSaPhotoToForm = false },
                    onSaveCashflow = { entryType, title, amount, method, notes ->
                        showSaPhotoToForm = false
                        viewModel.recordGeneralCashflow(
                            entryType = entryType,
                            title = title,
                            amount = amount,
                            paymentMethod = method,
                            notes = notes
                        )
                    }
                )
            }

            if (showSuperUserChatSheet) {
                SuperUserChatSheet(
                    data = adminData,
                    currentGoogleEmail = googleEmail,
                    initialRecipientEmail = chatInitialRecipientEmail,
                    onSendMessage = { targetEmail, targetName, text, media, onSent ->
                        viewModel.sendSuperUserChat(
                            targetEmail = targetEmail,
                            targetName = targetName,
                            messageText = text,
                            mediaType = media?.mediaType ?: ChatMediaType.NONE,
                            mediaBase64 = media?.mediaBase64.orEmpty(),
                            videoThumbBase64 = media?.videoThumbBase64.orEmpty(),
                            mediaFileName = media?.fileName.orEmpty(),
                            mediaDurationMs = media?.durationMs ?: 0L,
                            onSent = onSent
                        )
                    },
                    onMarkMessagesRead = { ids -> viewModel.markSuperUserChatsRead(ids) },
                    onDeleteMessage = { msgId -> viewModel.deleteSuperUserChat(msgId) },
                    onMessage = { msg -> viewModel.postMessage(msg) },
                    onDismiss = onDismissChat
                )
            }

            if (pendingPinProtectedAction != null) {
                MasterPinPromptDialog(
                    title = "Verifikasi PIN Keamanan",
                    subtitle = "Masukkan PIN 6 digit Super User Utama untuk melanjutkan: ${pendingPinProtectedAction.first}",
                    allowCancel = true,
                    onVerifyPin = { pin, onResult ->
                        viewModel.verifyMasterPin(pin) { ok, err ->
                            if (ok) {
                                val runBlock = pendingPinProtectedAction.second
                                onClearPendingPinAction()
                                runBlock()
                            }
                            onResult(ok, err)
                        }
                    },
                    onBiometricVerified = {
                        val runBlock = pendingPinProtectedAction.second
                        onClearPendingPinAction()
                        runBlock()
                    },
                    onDismiss = onClearPendingPinAction
                )
            }

            if (isMasterVaultLocked && masterSecurityPrefs.pinEnabled && StaffAuthConstants.isMasterGoogleAccount(googleEmail)) {
                MasterPinPromptDialog(
                    title = "Brankas Super User Terkunci",
                    subtitle = "Aplikasi dikunci otomatis demi keamanan. Masukkan PIN 6 digit Anda untuk membuka kembali.",
                    allowCancel = false,
                    onVerifyPin = { pin, onResult ->
                        viewModel.verifyMasterPin(pin) { ok, err ->
                            if (ok) onUnlockVault()
                            onResult(ok, err)
                        }
                    },
                    onBiometricVerified = onUnlockVault,
                    onDismiss = {}
                )
            }

            InAppSuperUserAlertOverlay(
                alert = activeInAppAlert,
                isMasterOwner = true,
                onOpen = onOpenNotificationAlert,
                onQuickReplyChat = onQuickReplyChat,
                onQuickAction = onQuickAction,
                onInteractionChanged = onAlertInteractionChanged,
                onDismiss = onDismissAlert,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * Modular, lazily-mounted host for Mode Bagi Data ke Wilayah.
 */
@Composable
fun RegionDivisionWorkspaceHost(
    regionModeData: LedgerWorkspaceData,
    appearance: AppAppearancePreferences,
    initialTab: RegionDivisionTab,
    snackbarHostState: SnackbarHostState,
    viewModel: MainViewModel,
    playAppSound: (SoundEvent) -> Unit,
    onExitMode: () -> Unit,
    onSelectFilterAndReturnDashboard: (String?) -> Unit
) {
    val safeTopDp = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    val topCurvedClearance = topCurvedBoundaryClearanceFor(safeTopDp)
    CompositionLocalProvider(
        LocalAppSoundPlayer provides playAppSound,
        LocalTopCurvedBoundaryClearance provides topCurvedClearance
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedAmbientBackdrop(appearance = appearance)
            RegionDivisionModeScreen(
                data = regionModeData,
                initialTab = initialTab,
                onExitMode = onExitMode,
                onSelectDashboardRegionFilterAndExit = onSelectFilterAndReturnDashboard,
                onSaveRegion = { editingRegion, name, shortLabel, description, colorIndex, onDone ->
                    viewModel.saveCustomRegion(
                        editingRegion = editingRegion,
                        name = name,
                        shortLabel = shortLabel,
                        description = description,
                        colorIndex = colorIndex,
                        onDone = onDone
                    )
                },
                onDeleteRegion = { region, reassignToRegionCode, onDone ->
                    viewModel.deleteCustomRegion(
                        region = region,
                        reassignToRegionCode = reassignToRegionCode,
                        onDone = onDone
                    )
                },
                onAssignDataToRegion = { targetCode, custIds, prodIds, credIds, includeLinked, onDone ->
                    viewModel.assignDataToRegion(
                        targetRegionCode = targetCode,
                        customerIds = custIds,
                        productIds = prodIds,
                        creditIds = credIds,
                        includeLinkedCustomerData = includeLinked,
                        onDone = onDone
                    )
                },
                onReassignStaffRegions = { staff, newCodes, syncOwned, onDone ->
                    viewModel.reassignStaffRegions(
                        staffAccount = staff,
                        newRegionCodes = newCodes,
                        syncOwnedData = syncOwned,
                        onDone = onDone
                    )
                },
                onMoveAllRegionData = { fromCode, toCode, includeStaff, onDone ->
                    viewModel.moveAllRegionData(
                        fromRegionCode = fromCode,
                        toRegionCode = toCode,
                        includeStaff = includeStaff,
                        onDone = onDone
                    )
                },
                onUpdateRegionPolicySettings = { defaultCode, kolektorFollows, sharedProducts, strictIso, onDone ->
                    viewModel.updateRegionPolicySettings(
                        defaultRegionCodeForNewData = defaultCode,
                        kolektorFollowsParentRegion = kolektorFollows,
                        allowSharedUnassignedProducts = sharedProducts,
                        strictRegionIsolation = strictIso,
                        onDone = onDone
                    )
                }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
            )
        }
    }
}
