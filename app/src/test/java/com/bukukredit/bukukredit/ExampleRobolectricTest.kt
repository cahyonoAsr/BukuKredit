package com.bukukredit.bukukredit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.TenantIsolationEngine
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("BukuKredit", appName)
  }

  @Test
  fun `super user credential lock accepts only configured password hash`() {
    val masterHash = com.bukukredit.bukukredit.util.MasterSecurityManager.hashSecretPbkdf2("MasterBaru#2026")
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        "saputragadel@gmail.com",
        "MasterBaru#2026",
        null
      )
    )
    assertTrue(
      StaffAuthConstants.verifySuperUser(
        "saputragadel@gmail.com",
        "MasterBaru#2026",
        masterHash
      )
    )
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        "saputragadel@gmail.com",
        "wrong_password",
        masterHash
      )
    )
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        "other@gmail.com",
        "MasterBaru#2026",
        masterHash
      )
    )
  }

  @Test
  fun `ktp normalization strips spaces and dashes`() {
    assertEquals("3201123456780001", FormatUtils.normalizeKtp("3201-1234 5678 0001"))
  }

  @Test
  fun `strict multi tenant isolation separates Super User, User A, User B, and each Kolektor`() {
    val userA = StaffAccount(id = "user_a", username = "usera", displayName = "User A", role = "USER", parentAccountId = "SUPER_USER")
    val userB = StaffAccount(id = "user_b", username = "userb", displayName = "User B", role = "USER", parentAccountId = "SUPER_USER")
    val colA1 = StaffAccount(id = "col_a1", username = "cola1", displayName = "Kolektor A1", role = "COLEKTOR", parentAccountId = "user_a")
    val colA2 = StaffAccount(id = "col_a2", username = "cola2", displayName = "Kolektor A2", role = "COLEKTOR", parentAccountId = "user_a")
    val colB1 = StaffAccount(id = "col_b1", username = "colb1", displayName = "Kolektor B1", role = "COLEKTOR", parentAccountId = "user_b")
    val allStaff = listOf(userA, userB, colA1, colA2, colB1)

    val custSU = Customer(id = "c_su", ownerAccountId = "SUPER_USER", name = "Pelanggan SU")
    val custA1 = Customer(id = "c_a1", ownerAccountId = "user_a", name = "Pelanggan A1")
    val custA2 = Customer(id = "c_a2", ownerAccountId = "user_a", name = "Pelanggan A2")
    val custB1 = Customer(id = "c_b1", ownerAccountId = "user_b", name = "Pelanggan B1")
    val allCustomers = listOf(custSU, custA1, custA2, custB1)

    val prodSU = ProductItem(id = "p_su", ownerAccountId = "SUPER_USER", name = "Barang SU")
    val prodA = ProductItem(id = "p_a", ownerAccountId = "user_a", name = "Barang A")
    val prodB = ProductItem(id = "p_b", ownerAccountId = "user_b", name = "Barang B")
    val allProducts = listOf(prodSU, prodA, prodB)

    val credSU = CreditContract(id = "cr_su", ownerAccountId = "SUPER_USER", customerId = "c_su", customerName = "Pelanggan SU")
    val credA1 = CreditContract(id = "cr_a1", ownerAccountId = "user_a", assignedCollectorId = "col_a1", customerId = "c_a1", customerName = "Pelanggan A1")
    val credA2 = CreditContract(id = "cr_a2", ownerAccountId = "user_a", assignedCollectorId = "col_a2", customerId = "c_a2", customerName = "Pelanggan A2")
    val credB1 = CreditContract(id = "cr_b1", ownerAccountId = "user_b", assignedCollectorId = "col_b1", customerId = "c_b1", customerName = "Pelanggan B1")
    val allCredits = listOf(credSU, credA1, credA2, credB1)

    val paySU = CashflowEntry(id = "pay_su", ownerAccountId = "SUPER_USER", recordedByAccountId = "SUPER_USER", amount = 100_000)
    val payA1 = CashflowEntry(id = "pay_a1", ownerAccountId = "user_a", recordedByAccountId = "col_a1", amount = 200_000)
    val payA2 = CashflowEntry(id = "pay_a2", ownerAccountId = "user_a", recordedByAccountId = "col_a2", amount = 300_000)
    val payB1 = CashflowEntry(id = "pay_b1", ownerAccountId = "user_b", recordedByAccountId = "col_b1", amount = 400_000)
    val allPayments = listOf(paySU, payA1, payA2, payB1)

    // 1. SUPER_USER sees EVERYTHING
    val suView = TenantIsolationEngine.filterForRole(
      role = WorkspaceRole.SUPER_USER,
      actorAccountId = "SUPER_USER",
      actorDisplayName = "Super User",
      parentAccountId = "",
      requestedFilterId = null,
      allStaffAccounts = allStaff,
      allCustomers = allCustomers,
      allProducts = allProducts,
      allCredits = allCredits,
      allPayments = allPayments
    )
    assertEquals(4, suView.customers.size)
    assertEquals(4, suView.credits.size)
    assertEquals(4, suView.payments.size)
    assertEquals(5, suView.visibleStaffAccounts.size)
    assertEquals(5, suView.exposedAllStaffAccounts.size)

    // 2. USER A sees ONLY User A's customers, products, credits, payments, and User A's own Kolektors
    val userAView = TenantIsolationEngine.filterForRole(
      role = WorkspaceRole.USER,
      actorAccountId = "user_a",
      actorDisplayName = "User A",
      parentAccountId = "user_a",
      requestedFilterId = null,
      allStaffAccounts = allStaff,
      allCustomers = allCustomers,
      allProducts = allProducts,
      allCredits = allCredits,
      allPayments = allPayments
    )
    assertEquals(listOf("c_a1", "c_a2"), userAView.customers.map { it.id })
    assertEquals(listOf("p_a"), userAView.products.map { it.id })
    assertEquals(listOf("cr_a1", "cr_a2"), userAView.credits.map { it.id })
    assertEquals(listOf("pay_a1", "pay_a2"), userAView.payments.map { it.id })
    assertEquals(listOf("col_a1", "col_a2"), userAView.visibleStaffAccounts.map { it.id })
    assertTrue("User A must NOT receive raw allStaffAccounts", userAView.exposedAllStaffAccounts.isEmpty())

    // 3. USER B cannot see User A's data or User A's Kolektors (even if requesting User A's collector filter!)
    val userBView = TenantIsolationEngine.filterForRole(
      role = WorkspaceRole.USER,
      actorAccountId = "user_b",
      actorDisplayName = "User B",
      parentAccountId = "user_b",
      requestedFilterId = TenantIsolationEngine.collectorFilterKey("col_a1"),
      allStaffAccounts = allStaff,
      allCustomers = allCustomers,
      allProducts = allProducts,
      allCredits = allCredits,
      allPayments = allPayments
    )
    assertEquals(listOf("c_b1"), userBView.customers.map { it.id })
    assertEquals(listOf("cr_b1"), userBView.credits.map { it.id })
    assertEquals(listOf("pay_b1"), userBView.payments.map { it.id })
    assertEquals(listOf("col_b1"), userBView.visibleStaffAccounts.map { it.id })

    // 4. KOLEKTOR A1 sees ONLY A1's credit, A1's customer, User A's product, and A1's own payment
    //    NEVER sees Kolektor A2's assigned credit/payment or User B's data or any staff accounts
    val colA1View = TenantIsolationEngine.filterForRole(
      role = WorkspaceRole.COLEKTOR,
      actorAccountId = "col_a1",
      actorDisplayName = "Kolektor A1",
      parentAccountId = "user_a",
      requestedFilterId = null,
      allStaffAccounts = allStaff,
      allCustomers = allCustomers,
      allProducts = allProducts,
      allCredits = allCredits,
      allPayments = allPayments
    )
    assertEquals(listOf("c_a1"), colA1View.customers.map { it.id })
    assertEquals(listOf("p_a"), colA1View.products.map { it.id })
    assertEquals(listOf("cr_a1"), colA1View.credits.map { it.id })
    assertEquals(listOf("pay_a1"), colA1View.payments.map { it.id })
    assertTrue(colA1View.visibleStaffAccounts.isEmpty())
    assertTrue(colA1View.exposedAllStaffAccounts.isEmpty())
    assertEquals("User A", colA1View.parentUserDisplayName)

    // 5. FAIL-CLOSED: blank actor ID for USER or blank parent ID for COLEKTOR returns ZERO records
    val brokenUserView = TenantIsolationEngine.filterForRole(
      role = WorkspaceRole.USER,
      actorAccountId = "",
      actorDisplayName = "",
      parentAccountId = "",
      requestedFilterId = null,
      allStaffAccounts = allStaff,
      allCustomers = allCustomers,
      allProducts = allProducts,
      allCredits = allCredits,
      allPayments = allPayments
    )
    assertTrue(brokenUserView.customers.isEmpty())
    assertTrue(brokenUserView.credits.isEmpty())
    assertTrue(brokenUserView.payments.isEmpty())
    assertTrue(brokenUserView.visibleStaffAccounts.isEmpty())
  }

  @Test
  fun `any signed in google account can verify as super user for its isolated workspace while rejecting wrong id or password`() {
    val googleAccountB = "toko.cabang2@gmail.com"
    val licenseHash = StaffAuthConstants.sha256("SandiAwalCabang#1")

    // Unconfigured password hash must fail closed (no hardcoded default password)
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        inputId = googleAccountB,
        inputPassword = "SandiAwalCabang#1",
        customPasswordHash = null,
        activeGoogleEmail = googleAccountB
      )
    )
    // Account B authenticates using its own Google email + configured license password hash
    assertTrue(
      StaffAuthConstants.verifySuperUser(
        inputId = googleAccountB,
        inputPassword = "SandiAwalCabang#1",
        customPasswordHash = null,
        activeGoogleEmail = googleAccountB,
        licensePasswordHash = licenseHash
      )
    )
    // Account B can also authenticate using the master Super User ID + its configured password hash
    assertTrue(
      StaffAuthConstants.verifySuperUser(
        inputId = StaffAuthConstants.SUPER_USER_ID,
        inputPassword = "SandiAwalCabang#1",
        customPasswordHash = null,
        activeGoogleEmail = googleAccountB,
        licensePasswordHash = licenseHash
      )
    )
    // Account B with wrong password is rejected
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        inputId = googleAccountB,
        inputPassword = "password_salah",
        customPasswordHash = null,
        activeGoogleEmail = googleAccountB,
        licensePasswordHash = licenseHash
      )
    )
    // Unrelated third email is rejected even with valid password
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        inputId = "oranglain@gmail.com",
        inputPassword = "SandiAwalCabang#1",
        customPasswordHash = null,
        activeGoogleEmail = googleAccountB,
        licensePasswordHash = licenseHash
      )
    )
    // Custom Super User password per isolated Google account overrides initial license password
    val customHash = StaffAuthConstants.sha256("SandiKhususCabang2#99")
    assertTrue(
      StaffAuthConstants.verifySuperUser(
        inputId = googleAccountB,
        inputPassword = "SandiKhususCabang2#99",
        customPasswordHash = customHash,
        activeGoogleEmail = googleAccountB,
        licensePasswordHash = licenseHash
      )
    )
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        inputId = googleAccountB,
        inputPassword = "SandiAwalCabang#1",
        customPasswordHash = customHash,
        activeGoogleEmail = googleAccountB,
        licensePasswordHash = licenseHash
      )
    )
  }

  @Test
  fun `super user license expiry locks account until master owner adds more days`() {
    val now = 1_760_000_000_000L
    val branchEmail = "cabang.jogja@gmail.com"

    // Only saputragadel@gmail.com is recognized as Master Google Account
    assertTrue(StaffAuthConstants.isMasterGoogleAccount("saputragadel@gmail.com"))
    assertTrue(StaffAuthConstants.isMasterGoogleAccount("SAPUTRAGADEL@GMAIL.COM"))
    assertFalse(StaffAuthConstants.isMasterGoogleAccount(branchEmail))

    // Master owner always has unlimited permanent access
    assertTrue(
      StaffAuthConstants.evaluateSuperUserAccess("saputragadel@gmail.com", null, now)
        is com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.MasterUnlimited
    )

    // Unregistered non-master Google account is blocked
    assertTrue(
      StaffAuthConstants.evaluateSuperUserAccess(branchEmail, null, now)
        is com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.NotRegistered
    )

    // Active license with 10 days remaining is allowed
    val activeLicense = com.bukukredit.bukukredit.data.model.SuperUserLicense(
      id = StaffAuthConstants.licenseDocumentIdForEmail(branchEmail),
      email = branchEmail,
      displayName = "Cabang Jogja",
      durationDays = 10,
      expiresAtMillis = now + 10L * StaffAuthConstants.MILLIS_PER_DAY,
      active = true
    )
    val activeEval = StaffAuthConstants.evaluateSuperUserAccess(branchEmail, activeLicense, now)
    assertTrue(activeEval is com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.ActiveLicensed)
    assertEquals(10, (activeEval as com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.ActiveLicensed).remainingDays)

    // Once time passes expiresAtMillis, account is immediately locked (Expired)
    val afterExpiry = activeLicense.expiresAtMillis + 1_000L
    assertTrue(
      StaffAuthConstants.evaluateSuperUserAccess(branchEmail, activeLicense, afterExpiry)
        is com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.Expired
    )

    // Extending expired license by +30 days starts fresh from current time and unlocks login
    val extendedExpiry = StaffAuthConstants.computeExtendedExpiryMillis(
      currentExpiresAtMillis = activeLicense.expiresAtMillis,
      addDays = 30,
      nowMillis = afterExpiry
    )
    val unlockedLicense = activeLicense.copy(expiresAtMillis = extendedExpiry, durationDays = 30, active = true)
    val unlockedEval = StaffAuthConstants.evaluateSuperUserAccess(branchEmail, unlockedLicense, afterExpiry)
    assertTrue(unlockedEval is com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.ActiveLicensed)
    assertEquals(30, (unlockedEval as com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.ActiveLicensed).remainingDays)
  }

  @Test
  fun `super user registration request maps statuses and approved password hash unlocks super user login`() {
    val applicantEmail = "calon.superuser@gmail.com"
    val chosenPassword = "SandiDaftar#2026"
    val hashedPassword = StaffAuthConstants.sha256(chosenPassword)

    val pendingReq = com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest(
      id = "req_1",
      requesterUid = "uid_applicant",
      email = applicantEmail,
      displayName = "Toko Berkah",
      passwordHash = hashedPassword,
      requestedDays = 45,
      whatsappNumber = "081234567890",
      status = "PENDING"
    )
    assertEquals(com.bukukredit.bukukredit.data.model.SuperUserRequestStatus.PENDING, pendingReq.statusEnum())
    assertEquals(
      com.bukukredit.bukukredit.data.model.SuperUserRequestStatus.APPROVED,
      pendingReq.copy(status = "APPROVED").statusEnum()
    )
    assertEquals(
      com.bukukredit.bukukredit.data.model.SuperUserRequestStatus.REJECTED,
      pendingReq.copy(status = "REJECTED").statusEnum()
    )

    // When Master Owner clicks "Terima & Tambahkan", license inherits the applicant's passwordHash & requestedDays
    val now = 1_760_000_000_000L
    val grantedLicense = com.bukukredit.bukukredit.data.model.SuperUserLicense(
      id = StaffAuthConstants.licenseDocumentIdForEmail(pendingReq.email),
      email = pendingReq.email,
      displayName = pendingReq.displayName,
      passwordHash = pendingReq.passwordHash,
      phone = pendingReq.whatsappNumber,
      durationDays = pendingReq.requestedDays,
      expiresAtMillis = now + pendingReq.requestedDays.toLong() * StaffAuthConstants.MILLIS_PER_DAY,
      active = true
    )

    val accessStatus = StaffAuthConstants.evaluateSuperUserAccess(applicantEmail, grantedLicense, now)
    assertTrue(accessStatus is com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.ActiveLicensed)
    assertEquals(45, (accessStatus as com.bukukredit.bukukredit.data.model.SuperUserAccessStatus.ActiveLicensed).remainingDays)

    // Applicant can log in with their registered email + chosen password, while wrong password fails
    assertTrue(
      StaffAuthConstants.verifySuperUser(
        inputId = applicantEmail,
        inputPassword = chosenPassword,
        customPasswordHash = grantedLicense.passwordHash,
        activeGoogleEmail = applicantEmail
      )
    )
    assertFalse(
      StaffAuthConstants.verifySuperUser(
        inputId = applicantEmail,
        inputPassword = "salah_password",
        customPasswordHash = grantedLicense.passwordHash,
        activeGoogleEmail = applicantEmail
      )
    )
  }

  @Test
  fun `super user chat message helpers distinguish master broadcast and per-branch threads`() {
    val broadcast = com.bukukredit.bukukredit.data.model.SuperUserChatMessage(
      id = "msg_1",
      senderUid = "master_uid",
      senderEmail = StaffAuthConstants.SUPER_USER_ID,
      senderName = "Admin Utama",
      targetEmail = StaffAuthConstants.SUPER_USER_CHAT_ALL,
      targetName = "Semua Super User",
      visibleToEmails = listOf(StaffAuthConstants.SUPER_USER_ID, StaffAuthConstants.SUPER_USER_CHAT_ALL),
      messageText = "Pengumuman untuk semua Super User",
      sentAtMillis = 1_760_000_001_000L
    )
    assertTrue(broadcast.isBroadcastMessage())
    assertTrue(broadcast.isFromMaster())
    assertEquals(1_760_000_001_000L, broadcast.effectiveTimestampMillis())

    val directToBranch1 = com.bukukredit.bukukredit.data.model.SuperUserChatMessage(
      id = "msg_2",
      senderUid = "master_uid",
      senderEmail = StaffAuthConstants.SUPER_USER_ID,
      senderName = "Admin Utama",
      targetEmail = "cabang1@gmail.com",
      targetName = "Cabang 1",
      visibleToEmails = listOf(StaffAuthConstants.SUPER_USER_ID, "cabang1@gmail.com"),
      messageText = "Halo Cabang 1",
      sentAtMillis = 1_760_000_002_000L
    )
    assertFalse(directToBranch1.isBroadcastMessage())
    assertTrue(directToBranch1.isFromMaster())
    assertTrue(directToBranch1.belongsToThreadWith("cabang1@gmail.com"))
    assertFalse(directToBranch1.belongsToThreadWith("cabang2@gmail.com"))

    val replyFromBranch1 = com.bukukredit.bukukredit.data.model.SuperUserChatMessage(
      id = "msg_3",
      senderUid = "branch1_uid",
      senderEmail = "cabang1@gmail.com",
      senderName = "Cabang 1",
      targetEmail = StaffAuthConstants.SUPER_USER_ID,
      targetName = "Admin Utama",
      visibleToEmails = listOf(StaffAuthConstants.SUPER_USER_ID, "cabang1@gmail.com"),
      messageText = "Siap Admin Utama",
      sentAtMillis = 1_760_000_003_000L
    )
    assertFalse(replyFromBranch1.isBroadcastMessage())
    assertFalse(replyFromBranch1.isFromMaster())
    assertTrue(replyFromBranch1.belongsToThreadWith("cabang1@gmail.com"))
    assertFalse(replyFromBranch1.belongsToThreadWith("cabang2@gmail.com"))
  }

  @Test
  fun `device permission helper reports all five capability groups and builds app settings intent`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val summary = com.bukukredit.bukukredit.util.DevicePermissionHelper.inspectAll(context)
    assertEquals(5, summary.items.size)
    // Network/background and Photo Picker/SAF media groups are always compliant & active without broad storage permissions
    val networkGroup = summary.items.first { it.group == com.bukukredit.bukukredit.util.DevicePermissionGroup.NETWORK_AND_BACKGROUND }
    val mediaGroup = summary.items.first { it.group == com.bukukredit.bukukredit.util.DevicePermissionGroup.MEDIA_AND_BACKUP }
    assertTrue(networkGroup.granted)
    assertTrue(mediaGroup.granted)
    assertFalse(networkGroup.requiresRuntimeRequest)
    assertFalse(mediaGroup.requiresRuntimeRequest)

    val settingsIntent = com.bukukredit.bukukredit.util.DevicePermissionHelper.buildAppSettingsIntent(context)
    assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settingsIntent.action)
    assertEquals("package:${context.packageName}", settingsIntent.data?.toString())
  }

  @Test
  fun `contract type distinguishes Kredit Barang and Hutang cleanly`() {
    assertEquals(com.bukukredit.bukukredit.data.model.ContractType.KREDIT, com.bukukredit.bukukredit.data.model.ContractType.fromRaw(""))
    assertEquals(com.bukukredit.bukukredit.data.model.ContractType.KREDIT, com.bukukredit.bukukredit.data.model.ContractType.fromRaw("KREDIT"))
    assertEquals(com.bukukredit.bukukredit.data.model.ContractType.HUTANG, com.bukukredit.bukukredit.data.model.ContractType.fromRaw("HUTANG"))
    assertEquals(com.bukukredit.bukukredit.data.model.ContractType.HUTANG, com.bukukredit.bukukredit.data.model.ContractType.fromRaw("hutang"))

    val kredit = CreditContract(id = "k1", productName = "TV LED 43 Inch")
    val hutang = CreditContract(
      id = "h1",
      productId = com.bukukredit.bukukredit.data.model.ContractType.HUTANG_SYNTHETIC_PRODUCT_ID,
      productName = "Pinjaman Modal Usaha",
      contractType = com.bukukredit.bukukredit.data.model.ContractType.HUTANG.name
    )
    assertFalse(kredit.isHutang())
    assertTrue(hutang.isHutang())
    assertEquals(com.bukukredit.bukukredit.data.model.ContractType.HUTANG, hutang.contractTypeEnum())
  }

  @Test
  fun `super user billing config and renewal request helpers validate payment details and status`() {
    val emptyConfig = com.bukukredit.bukukredit.data.model.SuperUserBillingConfig()
    assertFalse(emptyConfig.hasPaymentDetails())

    val bankConfig = emptyConfig.copy(
      bankName = "BRI",
      accountNumber = "1234-01-000999-50-1",
      accountHolderName = "Budi Santoso",
      otherPaymentMethods = "DANA 08123456789"
    )
    assertTrue(bankConfig.hasPaymentDetails())

    val renewal = com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest(
      id = "ren_1",
      requesterUid = "uid_branch",
      email = "cabang@gmail.com",
      displayName = "Cabang Solo",
      requestedDays = 30,
      amountPaid = 50_000L,
      paymentMethod = "Transfer Bank",
      proofPhotoBase64 = "base64_img",
      status = "PENDING"
    )
    assertEquals(com.bukukredit.bukukredit.data.model.SuperUserRequestStatus.PENDING, renewal.statusEnum())
    assertEquals(com.bukukredit.bukukredit.data.model.SuperUserRequestStatus.APPROVED, renewal.copy(status = "APPROVED").statusEnum())
    assertEquals(com.bukukredit.bukukredit.data.model.SuperUserRequestStatus.REJECTED, renewal.copy(status = "REJECTED").statusEnum())
  }
}






