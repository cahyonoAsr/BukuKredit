const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "alice_super_1";
const OWNER_EMAIL = "alice@example.com";
const USER_UID = "bob_user_2";
const USER_EMAIL = "bob@example.com";
const COLLECTOR_UID = "charlie_collector_3";
const COLLECTOR_EMAIL = "charlie@example.com";
const OUTSIDER_UID = "mallory_outsider_4";
const OUTSIDER_EMAIL = "mallory@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function sampleProfile(uid, email, now) {
  return {
    userId: uid,
    displayName: "Toko Maju Jaya",
    email,
    storeName: "Toko Maju Jaya",
    storePhone: "08123456789",
    storeAddress: "Jl. Merdeka No. 10",
    activeWorkspaceId: "",
    autoBackupEnabled: false,
    reminderEnabled: true,
    lastBackupAtMillis: 0,
    lastBackupFileName: "",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleCustomer(workspaceId, now) {
  return {
    userId: workspaceId,
    name: "Budi Santoso",
    phone: "08129876543",
    address: "Jl. Melati No. 5",
    notes: "Pelanggan tetap",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleProduct(workspaceId, now) {
  return {
    userId: workspaceId,
    name: "Kulkas 2 Pintu",
    category: "Elektronik",
    cashPrice: 3000000,
    defaultCreditPrice: 3600000,
    stock: 5,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleCredit(workspaceId, now, status = "ACTIVE") {
  return {
    userId: workspaceId,
    customerId: "cust_1",
    customerName: "Budi Santoso",
    customerPhone: "08129876543",
    productId: "prod_1",
    productName: "Kulkas 2 Pintu",
    totalPrice: 3600000,
    downPayment: 600000,
    principalFinanced: 3000000,
    frequency: "MONTHLY",
    totalInstallments: 10,
    installmentAmount: 300000,
    paidInstallments: 0,
    paidInstallmentsAmount: 0,
    remainingBalance: 3000000,
    startDateMillis: Date.now() - 86400000,
    nextDueDateMillis: Date.now() + 86400000 * 29,
    status,
    createdAt: now,
    updatedAt: now,
  };
}

function samplePayment(workspaceId, now, entryType = "INSTALLMENT", direction = "IN", recordedByUid = workspaceId) {
  return {
    userId: workspaceId,
    receiptNumber: "KW-20261120-001",
    entryType,
    direction,
    creditId: entryType === "INSTALLMENT" ? "cred_1" : "",
    customerId: entryType === "INSTALLMENT" ? "cust_1" : "",
    customerName: entryType === "INSTALLMENT" ? "Budi Santoso" : "",
    productName: entryType === "INSTALLMENT" ? "Kulkas 2 Pintu" : "Biaya Bensin",
    installmentNumber: entryType === "INSTALLMENT" ? 1 : 0,
    totalInstallments: entryType === "INSTALLMENT" ? 10 : 0,
    amount: 300000,
    remainingAfterPayment: entryType === "INSTALLMENT" ? 2700000 : 0,
    paymentMethod: "TUNAI",
    notes: "Catatan",
    paidAtMillis: Date.now() - 5000,
    nextDueDateMillis: entryType === "INSTALLMENT" ? Date.now() + 86400000 * 30 : 0,
    recordedByUid,
    recordedByName: "Petugas",
    createdAt: now,
    updatedAt: now,
  };
}

async function seedWorkspaceAndMembers(now) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(OWNER_UID).set(sampleProfile(OWNER_UID, OWNER_EMAIL, now));
    await db.collection("users").doc(OWNER_UID).collection("customers").doc("cust_1").set(sampleCustomer(OWNER_UID, now));
    await db.collection("users").doc(OWNER_UID).collection("products").doc("prod_1").set(sampleProduct(OWNER_UID, now));
    await db.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").set(sampleCredit(OWNER_UID, now));

    await db.collection("users").doc(OWNER_UID).collection("members").doc(USER_UID).set({
      workspaceId: OWNER_UID,
      memberUid: USER_UID,
      email: USER_EMAIL,
      displayName: "Bob Kasir",
      role: "USER",
      inviteId: "inv_user",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(OWNER_UID).collection("members").doc(COLLECTOR_UID).set({
      workspaceId: OWNER_UID,
      memberUid: COLLECTOR_UID,
      email: COLLECTOR_EMAIL,
      displayName: "Charlie Kolektor",
      role: "COLEKTOR",
      inviteId: "inv_col",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated and outsider requests are denied across all collections", async () => {
  const now = new Date(Date.now() - 2000);
  await seedWorkspaceAndMembers(now);

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(unauthDb.collection("workspaceInvites").get());

  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).get());
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").get());
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("members").get());
});

test("Super User can invite member and verified email can atomically accept without role escalation", async () => {
  const now = new Date(Date.now() - 5000);
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).set(sampleProfile(OWNER_UID, OWNER_EMAIL, now)));

  // Super User creates invite for COLEKTOR
  await assertSucceeds(
    ownerDb.collection("workspaceInvites").doc("inv_charlie").set({
      workspaceId: OWNER_UID,
      workspaceName: "Toko Maju Jaya",
      invitedByUid: OWNER_UID,
      invitedByEmail: OWNER_EMAIL,
      adminUids: [OWNER_UID],
      targetEmail: COLLECTOR_EMAIL,
      targetName: "Charlie Lapangan",
      role: "COLEKTOR",
      status: "PENDING",
      acceptedUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Super User query via array-contains works
  await assertSucceeds(
    ownerDb.collection("workspaceInvites").where("adminUids", "array-contains", OWNER_UID).get()
  );

  // Spoofed unverified email cannot read or accept invite
  const unverifiedDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: false }).firestore();
  await assertFails(unverifiedDb.collection("workspaceInvites").where("targetEmail", "==", COLLECTOR_EMAIL).get());

  // Verified collector can query their own pending invite
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(collectorDb.collection("workspaceInvites").where("targetEmail", "==", COLLECTOR_EMAIL).get());

  // Reject role escalation (trying to accept COLEKTOR invite as SUPER_USER)
  const escalateBatch = collectorDb.batch();
  escalateBatch.update(collectorDb.collection("workspaceInvites").doc("inv_charlie"), {
    status: "ACCEPTED",
    acceptedUid: COLLECTOR_UID,
    updatedAt: new Date(Date.now() - 1000),
  });
  escalateBatch.set(collectorDb.collection("users").doc(OWNER_UID).collection("members").doc(COLLECTOR_UID), {
    workspaceId: OWNER_UID,
    memberUid: COLLECTOR_UID,
    email: COLLECTOR_EMAIL,
    displayName: "Charlie Lapangan",
    role: "SUPER_USER",
    inviteId: "inv_charlie",
    active: true,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(escalateBatch.commit());

  // Atomic valid acceptance succeeds
  const acceptBatch = collectorDb.batch();
  acceptBatch.update(collectorDb.collection("workspaceInvites").doc("inv_charlie"), {
    status: "ACCEPTED",
    acceptedUid: COLLECTOR_UID,
    updatedAt: new Date(Date.now() - 1000),
  });
  acceptBatch.set(collectorDb.collection("users").doc(OWNER_UID).collection("members").doc(COLLECTOR_UID), {
    workspaceId: OWNER_UID,
    memberUid: COLLECTOR_UID,
    email: COLLECTOR_EMAIL,
    displayName: "Charlie Lapangan",
    role: "COLEKTOR",
    inviteId: "inv_charlie",
    active: true,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  acceptBatch.set(collectorDb.collection("users").doc(COLLECTOR_UID).collection("joinedWorkspaces").doc(OWNER_UID), {
    userId: COLLECTOR_UID,
    workspaceId: OWNER_UID,
    workspaceName: "Toko Maju Jaya",
    role: "COLEKTOR",
    inviteId: "inv_charlie",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(acceptBatch.commit());
});

test("USER role can manage customers/products/credits and cashflow, but cannot delete or manage team/store", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();

  // Allowed: read, create/update customer, product, credit, general cashflow
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_2").set(sampleCustomer(OWNER_UID, now)));
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).collection("products").doc("prod_2").set(sampleProduct(OWNER_UID, now)));
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_2").set(sampleCredit(OWNER_UID, now)));
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_exp").set(samplePayment(OWNER_UID, now, "EXPENSE", "OUT", USER_UID)));

  // Denied: delete customer, product, credit, payment; update store profile; manage members
  await assertFails(userDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_1").delete());
  await assertFails(userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").delete());
  await assertFails(userDb.collection("users").doc(OWNER_UID).update({ storeName: "Hijacked", updatedAt: now }));
  await assertFails(userDb.collection("users").doc(OWNER_UID).collection("members").doc(COLLECTOR_UID).update({ role: "SUPER_USER", updatedAt: now }));
});

test("COLEKTOR role can view credits/customers and collect installments, but cannot create credits/expenses/customers or delete", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  // Allowed: read customers/credits and record installment payment
  await assertSucceeds(collectorDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertSucceeds(collectorDb.collection("users").doc(OWNER_UID).collection("credits").get());

  const payBatch = collectorDb.batch();
  payBatch.update(collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1"), {
    paidInstallments: 1,
    paidInstallmentsAmount: 300000,
    remainingBalance: 2700000,
    nextDueDateMillis: Date.now() + 86400000 * 59,
    status: "ACTIVE",
    updatedAt: new Date(Date.now() - 1000),
  });
  payBatch.set(collectorDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_col_1"), samplePayment(OWNER_UID, now, "INSTALLMENT", "IN", COLLECTOR_UID));
  await assertSucceeds(payBatch.commit());

  // Denied: create customer, product, credit, expense, or delete anything
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_bad").set(sampleCustomer(OWNER_UID, now)));
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("products").doc("prod_bad").set(sampleProduct(OWNER_UID, now)));
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_bad").set(sampleCredit(OWNER_UID, now)));
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_exp").set(samplePayment(OWNER_UID, now, "EXPENSE", "OUT", COLLECTOR_UID)));
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").delete());

  // Denied: inflating remainingBalance backwards
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").update({
      paidInstallments: 0,
      paidInstallmentsAmount: 0,
      remainingBalance: 9999999,
      nextDueDateMillis: Date.now(),
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Super User can change roles, revoke access immediately, and delete records", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  // Promote Charlie to USER -> Charlie can now create customer
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc(COLLECTOR_UID).update({
      role: "USER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(collectorDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_new").set(sampleCustomer(OWNER_UID, now)));

  // Revoke Charlie (active = false) -> Charlie immediately loses read/write access
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("members").doc(COLLECTOR_UID).update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).collection("credits").get());

  // Super User can delete records
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").delete());
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).collection("members").doc(USER_UID).delete());
});

test("Customers support bounded face photo, KTP photo, and signature attachments", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  const custWithDocs = {
    ...sampleCustomer(OWNER_UID, now),
    facePhotoBase64: "ZmFjZV9waG90b19iYXNlNjQ=",
    ktpPhotoBase64: "a3RwX3Bob3RvX2Jhc2U2NA==",
    signatureBase64: "c2lnbmF0dXJlX2Jhc2U2NA==",
  };
  await assertSucceeds(
    userDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_kyc").set(custWithDocs)
  );

  // Oversized KTP (>300k chars) or signature (>120k chars) rejected
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_kyc").update({
      signatureBase64: "a".repeat(120001),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Colektor cannot alter customer KYC attachments
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_kyc").update({
      facePhotoBase64: "aGFja2Vk",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Credits store signed credit agreements and editable agreement templates securely", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  // Super User can update default credit agreement template
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      agreementTemplate: "Perjanjian Kredit {{TOKO}} dengan {{PELANGGAN}} untuk {{BARANG}}.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // USER cannot overwrite store default agreement template, but CAN create & edit contract agreement
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).update({
      agreementTemplate: "Diubah kasir",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const creditWithAgreement = {
    ...sampleCredit(OWNER_UID, now),
    agreementText: "Saya Budi Santoso setuju membayar cicilan tepat waktu.",
    customerSignatureBase64: "c2lnX2NyZWRpdF8x",
    agreementSignedAtMillis: Date.now() - 2000,
  };
  await assertSucceeds(
    userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_agr").set(creditWithAgreement)
  );

  // Operator (USER) can edit the credit agreement text on a contract
  await assertSucceeds(
    userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_agr").update({
      agreementText: "Perjanjian kredit diperbarui sesuai kesepakatan baru.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Collector CANNOT alter credit agreement wording or signature
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_agr").update({
      agreementText: "Diubah kolektor",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Oversized agreement (>6000 chars) rejected
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_agr").update({
      agreementText: "x".repeat(6001),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Direct StaffAccounts and Installment Payment Cancellation follow role boundaries", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  // Super User creates direct StaffAccount (USER) without invite
  const staffPayload = {
    userId: OWNER_UID,
    username: "kasir_andi",
    passwordHash: "a".repeat(64),
    displayName: "Andi Kasir",
    role: "USER",
    parentAccountId: "SUPER_USER",
    phone: "081234567890",
    ktpNumber: "3201012345670001",
    address: "Jl. Raya No. 12",
    facePhotoBase64: "ZmFjZQ==",
    ktpPhotoBase64: "a3Rw",
    active: true,
    canCreateCustomer: true,
    canEditCustomer: true,
    canCreateProduct: true,
    canCreateCredit: true,
    canEditAgreement: true,
    canCancelPayment: true,
    canViewReports: true,
    canExportBackup: false,
    canAddCollector: true,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_andi").set(staffPayload)
  );

  // Collector CANNOT create staff accounts
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_bad").set({
      ...staffPayload,
      username: "bad_actor",
    })
  );

  // Record an installment payment first
  const payBatch = userDb.batch();
  payBatch.update(userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1"), {
    paidInstallments: 1,
    paidInstallmentsAmount: 300000,
    remainingBalance: 2700000,
    nextDueDateMillis: Date.now() + 86400000 * 59,
    status: "ACTIVE",
    updatedAt: new Date(Date.now() - 2000),
  });
  payBatch.set(
    userDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_inst_1"),
    samplePayment(OWNER_UID, now, "INSTALLMENT", "IN", USER_UID)
  );
  await assertSucceeds(payBatch.commit());

  // Collector CANNOT cancel/delete the installment payment
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_inst_1").delete()
  );

  // USER CAN atomically cancel the installment payment and revert credit balance
  const cancelBatch = userDb.batch();
  cancelBatch.update(userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1"), {
    paidInstallments: 0,
    paidInstallmentsAmount: 0,
    remainingBalance: 3000000,
    nextDueDateMillis: Date.now() + 86400000 * 29,
    status: "ACTIVE",
    updatedAt: new Date(Date.now() - 1000),
  });
  cancelBatch.delete(userDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_inst_1"));
  await assertSucceeds(cancelBatch.commit());

  // Super User can update store logo & receipt footer
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      storeLogoBase64: "bG9nbw==",
      receiptFooterNote: "Terima kasih atas kepercayaan Anda.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Multi-tenant assignedCollectorId, recordedByAccountId, and User collector deletion rules", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  const baseStaff = {
    userId: OWNER_UID,
    passwordHash: "b".repeat(64),
    phone: "081200001111",
    ktpNumber: "3201012345670002",
    address: "Jl. Mawar No. 3",
    facePhotoBase64: "",
    ktpPhotoBase64: "",
    active: true,
    canCreateCustomer: false,
    canEditCustomer: false,
    canCreateProduct: false,
    canCreateCredit: false,
    canEditAgreement: false,
    canCancelPayment: false,
    canViewReports: true,
    canExportBackup: false,
    canAddCollector: false,
    createdAt: now,
    updatedAt: now,
  };

  // Super User creates another USER account
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_user_2").set({
      ...baseStaff,
      username: "user_dua",
      displayName: "User Dua",
      role: "USER",
      parentAccountId: "SUPER_USER",
    })
  );

  // USER can create their own COLEKTOR and delete that COLEKTOR, but CANNOT delete another USER
  await assertSucceeds(
    userDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_col_own").set({
      ...baseStaff,
      username: "col_milik_bob",
      displayName: "Kolektor Bob",
      role: "COLEKTOR",
      parentAccountId: "staff_bob",
    })
  );
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_user_2").delete()
  );
  await assertSucceeds(
    userDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_col_own").delete()
  );

  // Credits accept assignedCollectorId and payments accept recordedByAccountId
  await assertSucceeds(
    userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_assigned").set({
      ...sampleCredit(OWNER_UID, now),
      ownerAccountId: "staff_bob",
      assignedCollectorId: "staff_col_own",
    })
  );
  await assertSucceeds(
    collectorDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_col_tracked").set({
      ...samplePayment(OWNER_UID, now, "INSTALLMENT", "IN", COLLECTOR_UID),
      ownerAccountId: "staff_bob",
      recordedByAccountId: "staff_col_own",
    })
  );
});

test("SuperUserLicenses: only master owner saputragadel@gmail.com can manage; other Google accounts can only read their own license", async () => {
  const now = new Date(Date.now() - 2000);
  const masterDb = testEnv
    .authenticatedContext("master_uid_1", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branchADb = testEnv
    .authenticatedContext("branch_a_uid", { email: "cabang1@gmail.com", email_verified: true })
    .firestore();
  const branchBDb = testEnv
    .authenticatedContext("branch_b_uid", { email: "cabang2@gmail.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const licenseA = {
    email: "cabang1@gmail.com",
    displayName: "Super User Cabang 1",
    passwordHash: "",
    phone: "081234567890",
    notes: "Paket 30 hari",
    durationDays: 30,
    expiresAtMillis: Date.now() + 30 * 86400000,
    active: true,
    managedByEmail: "saputragadel@gmail.com",
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated and non-master accounts cannot create licenses
  await assertFails(unauthDb.collection("superUserLicenses").doc("lic_a").set(licenseA));
  await assertFails(branchADb.collection("superUserLicenses").doc("lic_a").set(licenseA));

  // Master owner can create, list all, update/extend time, and delete
  await assertSucceeds(masterDb.collection("superUserLicenses").doc("lic_a").set(licenseA));
  await assertSucceeds(masterDb.collection("superUserLicenses").get());
  await assertSucceeds(
    masterDb.collection("superUserLicenses").doc("lic_a").update({
      durationDays: 60,
      expiresAtMillis: Date.now() + 60 * 86400000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Branch A can query ONLY its own license (matching Kotlin whereEqualTo("email", email))
  await assertSucceeds(
    branchADb.collection("superUserLicenses").where("email", "==", "cabang1@gmail.com").get()
  );

  // Branch A CANNOT list all licenses, cannot read Branch B's email, cannot self-extend or delete
  await assertFails(branchADb.collection("superUserLicenses").get());
  await assertFails(
    branchBDb.collection("superUserLicenses").where("email", "==", "cabang1@gmail.com").get()
  );
  await assertFails(
    branchADb.collection("superUserLicenses").doc("lic_a").update({
      expiresAtMillis: Date.now() + 999 * 86400000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(branchADb.collection("superUserLicenses").doc("lic_a").delete());

  // Branch B querying its own non-existent email cleanly succeeds with 0 results
  await assertSucceeds(
    branchBDb.collection("superUserLicenses").where("email", "==", "cabang2@gmail.com").get()
  );

  // Master owner can delete the license
  await assertSucceeds(masterDb.collection("superUserLicenses").doc("lic_a").delete());
});

test("SuperUserRequests: applicants can submit & view own request only; only saputragadel@gmail.com can list all, approve, or reject", async () => {
  const now = new Date(Date.now() - 2000);
  const masterDb = testEnv
    .authenticatedContext("master_uid_1", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const applicantDb = testEnv
    .authenticatedContext("applicant_uid_1", { email: "pendaftar1@gmail.com", email_verified: true })
    .firestore();
  const otherDb = testEnv
    .authenticatedContext("other_uid_2", { email: "pendaftar2@gmail.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const validRequest = {
    requesterUid: "applicant_uid_1",
    email: "pendaftar1@gmail.com",
    displayName: "Toko Cabang Surabaya",
    passwordHash: "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4",
    requestedDays: 30,
    whatsappNumber: "081234567890",
    status: "PENDING",
    reviewedByEmail: "",
    reviewedAtMillis: 0,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated or spoofed email/UID cannot submit
  await assertFails(unauthDb.collection("superUserRequests").doc("req_1").set(validRequest));
  await assertFails(
    otherDb.collection("superUserRequests").doc("req_spoof").set(validRequest)
  );
  // Applicant cannot self-approve on create
  await assertFails(
    applicantDb.collection("superUserRequests").doc("req_cheat").set({
      ...validRequest,
      status: "APPROVED",
    })
  );

  // Applicant submits valid PENDING request
  await assertSucceeds(applicantDb.collection("superUserRequests").doc("req_1").set(validRequest));

  // Applicant can query ONLY own requests; cannot list all or read another user's request
  await assertSucceeds(
    applicantDb.collection("superUserRequests").where("requesterUid", "==", "applicant_uid_1").get()
  );
  await assertFails(applicantDb.collection("superUserRequests").get());
  await assertFails(otherDb.collection("superUserRequests").doc("req_1").get());

  // Applicant CANNOT self-approve via update
  await assertFails(
    applicantDb.collection("superUserRequests").doc("req_1").update({
      status: "APPROVED",
      reviewedByEmail: "saputragadel@gmail.com",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Master owner (saputragadel@gmail.com) can list all requests and approve or reject
  await assertSucceeds(masterDb.collection("superUserRequests").get());
  await assertSucceeds(
    masterDb.collection("superUserRequests").doc("req_1").update({
      status: "APPROVED",
      reviewedByEmail: "saputragadel@gmail.com",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("SuperUserChats: only saputragadel@gmail.com can broadcast or message all Super Users; others can only receive and reply privately to master", async () => {
  const now = new Date(Date.now() - 2000);
  const masterDb = testEnv
    .authenticatedContext("master_uid_1", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branch1Db = testEnv
    .authenticatedContext("branch_1_uid", { email: "cabang1@gmail.com", email_verified: true })
    .firestore();
  const branch2Db = testEnv
    .authenticatedContext("branch_2_uid", { email: "cabang2@gmail.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const masterBroadcast = {
    senderUid: "master_uid_1",
    senderEmail: "saputragadel@gmail.com",
    senderName: "Admin Utama",
    targetEmail: "ALL",
    targetName: "Semua Super User",
    visibleToEmails: ["saputragadel@gmail.com", "ALL"],
    messageText: "Halo semua Super User, pastikan laporan bulanan selesai hari ini.",
    sentAtMillis: Date.now() - 1500,
    createdAt: now,
    updatedAt: now,
  };

  const masterDirectToBranch1 = {
    senderUid: "master_uid_1",
    senderEmail: "saputragadel@gmail.com",
    senderName: "Admin Utama",
    targetEmail: "cabang1@gmail.com",
    targetName: "Cabang 1",
    visibleToEmails: ["saputragadel@gmail.com", "cabang1@gmail.com"],
    messageText: "Halo Cabang 1, masa aktif sudah diperpanjang.",
    sentAtMillis: Date.now() - 1200,
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("superUserChats").doc("msg_unauth").set(masterBroadcast));
  await assertFails(unauthDb.collection("superUserChats").get());

  // Non-master CANNOT broadcast to ALL
  await assertFails(
    branch1Db.collection("superUserChats").doc("msg_bad_broadcast").set({
      senderUid: "branch_1_uid",
      senderEmail: "cabang1@gmail.com",
      senderName: "Cabang 1",
      targetEmail: "ALL",
      targetName: "Semua Super User",
      visibleToEmails: ["cabang1@gmail.com", "ALL"],
      messageText: "Saya mencoba broadcast",
      sentAtMillis: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-master CANNOT message another Super User directly
  await assertFails(
    branch1Db.collection("superUserChats").doc("msg_bad_peer").set({
      senderUid: "branch_1_uid",
      senderEmail: "cabang1@gmail.com",
      senderName: "Cabang 1",
      targetEmail: "cabang2@gmail.com",
      targetName: "Cabang 2",
      visibleToEmails: ["cabang1@gmail.com", "cabang2@gmail.com"],
      messageText: "Halo sesama cabang",
      sentAtMillis: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-master CANNOT spoof ALL in visibleToEmails even when targeting master
  await assertFails(
    branch1Db.collection("superUserChats").doc("msg_bad_spoof").set({
      senderUid: "branch_1_uid",
      senderEmail: "cabang1@gmail.com",
      senderName: "Cabang 1",
      targetEmail: "saputragadel@gmail.com",
      targetName: "Admin Utama",
      visibleToEmails: ["saputragadel@gmail.com", "ALL"],
      messageText: "Spoof ALL visibility",
      sentAtMillis: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Master sends broadcast & direct message to cabang1
  await assertSucceeds(masterDb.collection("superUserChats").doc("msg_broadcast").set(masterBroadcast));
  await assertSucceeds(masterDb.collection("superUserChats").doc("msg_direct_1").set(masterDirectToBranch1));

  // Master can list all chat messages
  await assertSucceeds(masterDb.collection("superUserChats").get());

  // Branch 1 can query broadcasts AND direct messages addressed to cabang1@gmail.com
  await assertSucceeds(
    branch1Db.collection("superUserChats").where("visibleToEmails", "array-contains", "ALL").get()
  );
  await assertSucceeds(
    branch1Db.collection("superUserChats").where("visibleToEmails", "array-contains", "cabang1@gmail.com").get()
  );

  // Branch 2 CANNOT list unscoped collection, CANNOT query cabang1's messages, CANNOT get cabang1's direct doc
  await assertFails(branch2Db.collection("superUserChats").get());
  await assertFails(
    branch2Db.collection("superUserChats").where("visibleToEmails", "array-contains", "cabang1@gmail.com").get()
  );
  await assertFails(branch2Db.collection("superUserChats").doc("msg_direct_1").get());
  // Branch 2 CAN read broadcasts
  await assertSucceeds(
    branch2Db.collection("superUserChats").where("visibleToEmails", "array-contains", "ALL").get()
  );

  // Branch 1 CAN reply privately to saputragadel@gmail.com
  await assertSucceeds(
    branch1Db.collection("superUserChats").doc("msg_reply_1").set({
      senderUid: "branch_1_uid",
      senderEmail: "cabang1@gmail.com",
      senderName: "Cabang 1",
      targetEmail: "saputragadel@gmail.com",
      targetName: "Admin Utama",
      visibleToEmails: ["saputragadel@gmail.com", "cabang1@gmail.com"],
      messageText: "Siap Admin Utama, terima kasih informasinya.",
      sentAtMillis: Date.now() - 800,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updates are immutable (denied for everyone)
  await assertFails(
    masterDb.collection("superUserChats").doc("msg_broadcast").update({
      messageText: "Edited",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Branch 2 CANNOT delete master's or branch 1's messages; master CAN delete any message
  await assertFails(branch2Db.collection("superUserChats").doc("msg_broadcast").delete());
  await assertFails(branch2Db.collection("superUserChats").doc("msg_reply_1").delete());
  await assertSucceeds(masterDb.collection("superUserChats").doc("msg_broadcast").delete());
});

test("SuperUserBillingConfig & SuperUserRenewalRequests: master manages editable payment config & reviews proof photos; non-master reads config & submits isolated renewal proofs", async () => {
  const now = new Date(Date.now() - 2000);
  const masterDb = testEnv
    .authenticatedContext("master_uid_1", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branch1Db = testEnv
    .authenticatedContext("branch_1_uid", { email: "cabang1@gmail.com", email_verified: true })
    .firestore();
  const branch2Db = testEnv
    .authenticatedContext("branch_2_uid", { email: "cabang2@gmail.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const billingConfig = {
    bankName: "BCA",
    accountNumber: "1234567890",
    accountHolderName: "Saputra Gadel",
    otherPaymentMethods: "DANA: 081234567890 | OVO: 081234567890",
    priceNote: "30 Hari: Rp 50.000 | 90 Hari: Rp 135.000",
    whatsappContact: "081234567890",
    qrisPhotoBase64: "",
    managedByEmail: "saputragadel@gmail.com",
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated and non-master CANNOT create/modify billing config
  await assertFails(unauthDb.collection("superUserBillingConfig").doc("default").set(billingConfig));
  await assertFails(branch1Db.collection("superUserBillingConfig").doc("default").set(billingConfig));

  // Master owner CAN create and update billing config
  await assertSucceeds(masterDb.collection("superUserBillingConfig").doc("default").set(billingConfig));
  await assertSucceeds(
    masterDb.collection("superUserBillingConfig").doc("default").update({
      bankName: "BRI",
      accountNumber: "9876543210",
      accountHolderName: "Saputra Gadel",
      otherPaymentMethods: "DANA / GoPay: 081234567890",
      priceNote: "30 Hari: Rp 55.000",
      whatsappContact: "081234567890",
      qrisPhotoBase64: "cXJpc19pbWFnZQ==",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Any signed-in user CAN read billing config, but unauthenticated CANNOT
  await assertSucceeds(branch1Db.collection("superUserBillingConfig").doc("default").get());
  await assertFails(unauthDb.collection("superUserBillingConfig").doc("default").get());
  // Non-master CANNOT update or delete billing config
  await assertFails(
    branch1Db.collection("superUserBillingConfig").doc("default").update({
      accountNumber: "0000000000",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  const validRenewal = {
    requesterUid: "branch_1_uid",
    email: "cabang1@gmail.com",
    displayName: "Toko Cabang 1",
    requestedDays: 30,
    amountPaid: 55000,
    paymentMethod: "Transfer BRI",
    senderAccountName: "Budi Cabang 1",
    notes: "Perpanjangan 1 bulan",
    proofPhotoBase64: "YnVrdGlfdHJhbnNmZXJfYmFzZTY0",
    status: "PENDING",
    reviewedByEmail: "",
    reviewedAtMillis: 0,
    createdAt: now,
    updatedAt: now,
  };

  // Proof photo is mandatory (empty proof rejected)
  await assertFails(
    branch1Db.collection("superUserRenewalRequests").doc("ren_no_photo").set({
      ...validRenewal,
      proofPhotoBase64: "",
    })
  );
  // Spoofed requester or self-approved status rejected
  await assertFails(branch2Db.collection("superUserRenewalRequests").doc("ren_spoof").set(validRenewal));
  await assertFails(
    branch1Db.collection("superUserRenewalRequests").doc("ren_cheat").set({
      ...validRenewal,
      status: "APPROVED",
    })
  );

  // Branch 1 submits valid renewal with payment proof photo
  await assertSucceeds(branch1Db.collection("superUserRenewalRequests").doc("ren_1").set(validRenewal));

  // Branch 1 can query ONLY its own renewals; branch 2 CANNOT read branch 1's renewal or list all
  await assertSucceeds(
    branch1Db.collection("superUserRenewalRequests").where("requesterUid", "==", "branch_1_uid").get()
  );
  await assertFails(branch1Db.collection("superUserRenewalRequests").get());
  await assertFails(branch2Db.collection("superUserRenewalRequests").doc("ren_1").get());

  // Branch 1 CANNOT self-approve
  await assertFails(
    branch1Db.collection("superUserRenewalRequests").doc("ren_1").update({
      status: "APPROVED",
      reviewedByEmail: "saputragadel@gmail.com",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Master CAN list all renewal requests and approve
  await assertSucceeds(masterDb.collection("superUserRenewalRequests").get());
  await assertSucceeds(
    masterDb.collection("superUserRenewalRequests").doc("ren_1").update({
      status: "APPROVED",
      reviewedByEmail: "saputragadel@gmail.com",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("CreditContract supports contractType HUTANG with identical lifecycle and permissions", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  // Valid HUTANG contract succeeds
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("hutang_1").set({
      ...sampleCredit(OWNER_UID, now),
      productId: "HUTANG_TUNAI",
      productName: "Pinjaman Tunai Modal Usaha",
      contractType: "HUTANG",
    })
  );

  // Invalid contractType rejected
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("hutang_bad").set({
      ...sampleCredit(OWNER_UID, now),
      contractType: "UNKNOWN_TYPE",
    })
  );

  // Collector can still record installment payment on HUTANG contract
  await assertSucceeds(
    collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("hutang_1").update({
      paidInstallments: 1,
      paidInstallmentsAmount: 300000,
      remainingBalance: 2700000,
      nextDueDateMillis: Date.now() + 86400000 * 59,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("App mode separation: appMode on core collections & allowedAppMode on staffAccounts", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  // StaffAccount with valid allowedAppMode (KREDIT, HUTANG_PIUTANG, BOTH) succeeds and can be updated
  const staffRef = ownerDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_mode_1");
  await assertSucceeds(
    staffRef.set({
      userId: OWNER_UID,
      username: "kasir_hutang",
      passwordHash: "a".repeat(64),
      displayName: "Kasir Hutang",
      role: "USER",
      parentAccountId: "SUPER_USER",
      phone: "08123456789",
      ktpNumber: "3201010101010001",
      address: "Jl. Mawar No 1",
      active: true,
      canCreateCustomer: true,
      canEditCustomer: true,
      canCreateProduct: true,
      canCreateCredit: true,
      canEditAgreement: true,
      canCancelPayment: false,
      canViewReports: true,
      canExportBackup: false,
      canAddCollector: true,
      allowedAppMode: "HUTANG_PIUTANG",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    staffRef.update({
      allowedAppMode: "BOTH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Invalid allowedAppMode rejected
  await assertFails(
    staffRef.update({
      allowedAppMode: "INVALID_MODE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer with appMode HUTANG_PIUTANG succeeds; invalid appMode rejected; appMode immutable on update
  const custRef = ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("deb_1");
  await assertSucceeds(
    custRef.set({
      userId: OWNER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "HUTANG_PIUTANG",
      name: "Budi Debitur",
      ktpNumber: "3201010101019999",
      phone: "081299998888",
      address: "Jl. Merdeka",
      notes: "Debitur Harian",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("deb_bad").set({
      userId: OWNER_UID,
      appMode: "WRONG",
      name: "Bad",
      phone: "",
      address: "",
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    custRef.update({
      appMode: "KREDIT",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // ProductItem (Paket Pinjaman) with appMode HUTANG_PIUTANG succeeds; invalid rejected
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("products").doc("paket_1").set({
      userId: OWNER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "HUTANG_PIUTANG",
      name: "Pinjaman Modal 1 Juta",
      category: "Harian",
      cashPrice: 1000000,
      creditMarginPercent: 20,
      defaultCreditPrice: 1200000,
      stock: 10,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("products").doc("paket_bad").set({
      userId: OWNER_UID,
      appMode: "OTHER",
      name: "Invalid",
      category: "Umum",
      cashPrice: 100000,
      defaultCreditPrice: 120000,
      stock: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // CreditContract & Payment with appMode HUTANG_PIUTANG succeed; invalid rejected
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("hp_1").set({
      ...sampleCredit(OWNER_UID, now),
      contractType: "HUTANG",
      appMode: "HUTANG_PIUTANG",
      frequency: "DAILY",
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("hp_bad").set({
      ...sampleCredit(OWNER_UID, now),
      appMode: "INVALID",
    })
  );

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_hp_1").set({
      userId: OWNER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "HUTANG_PIUTANG",
      receiptNumber: "HP-0001",
      entryType: "INSTALLMENT",
      direction: "IN",
      creditId: "hp_1",
      customerId: "deb_1",
      customerName: "Budi Debitur",
      productName: "Pinjaman Modal 1 Juta",
      installmentNumber: 1,
      totalInstallments: 30,
      amount: 40000,
      remainingAfterPayment: 1160000,
      paymentMethod: "TUNAI",
      notes: "Angsuran harian 1",
      paidAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_hp_bad").set({
      userId: OWNER_UID,
      appMode: "UNKNOWN",
      receiptNumber: "HP-0002",
      entryType: "INSTALLMENT",
      direction: "IN",
      creditId: "hp_1",
      customerId: "deb_1",
      customerName: "Budi Debitur",
      productName: "Pinjaman",
      installmentNumber: 1,
      totalInstallments: 10,
      amount: 50000,
      remainingAfterPayment: 450000,
      paymentMethod: "TUNAI",
      notes: "",
      paidAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Super Admin controls: master manages per-license restrictions and global policies; non-master denied writes & invalid values rejected", async () => {
  const now = new Date(Date.now() - 2000);
  const masterDb = testEnv
    .authenticatedContext("master_uid_1", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branchDb = testEnv
    .authenticatedContext("branch_1_uid", { email: "cabang1@gmail.com", email_verified: true })
    .firestore();

  // Master creates Super User license with full Super Admin control fields
  const controlledLicense = {
    email: "cabang1@gmail.com",
    displayName: "Cabang Kontrol",
    passwordHash: "a".repeat(64),
    phone: "081234567890",
    notes: "Paket bisnis",
    durationDays: 30,
    expiresAtMillis: Date.now() + 30 * 86400000,
    active: true,
    managedByEmail: "saputragadel@gmail.com",
    allowedAppMode: "KREDIT",
    maxStaffAccounts: 5,
    canExportBackup: false,
    canUseCalculator: true,
    suspendReason: "",
    adminTag: "VIP",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(masterDb.collection("superUserLicenses").doc("lic_ctrl").set(controlledLicense));

  // Master updates control fields (mode, quota, suspendReason, tag)
  await assertSucceeds(
    masterDb.collection("superUserLicenses").doc("lic_ctrl").update({
      allowedAppMode: "HUTANG_PIUTANG",
      maxStaffAccounts: 10,
      canExportBackup: true,
      canUseCalculator: false,
      active: false,
      suspendReason: "Menunggu konfirmasi sewa bulan ini",
      adminTag: "Menunggak",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-master cannot modify control fields
  await assertFails(
    branchDb.collection("superUserLicenses").doc("lic_ctrl").update({
      allowedAppMode: "BOTH",
      maxStaffAccounts: 0,
      active: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Invalid values rejected even for master
  await assertFails(
    masterDb.collection("superUserLicenses").doc("lic_ctrl").update({
      allowedAppMode: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    masterDb.collection("superUserLicenses").doc("lic_ctrl").update({
      maxStaffAccounts: 999,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Master saves global Super Admin policy controls in superUserBillingConfig
  const policyDoc = {
    bankName: "BCA",
    accountNumber: "1234567890",
    accountHolderName: "Saputra Gadel",
    otherPaymentMethods: "DANA",
    priceNote: "Rp 2.000 / hari",
    dailyPriceRupiah: 2000,
    whatsappContact: "081234567890",
    qrisPhotoBase64: "",
    managedByEmail: "saputragadel@gmail.com",
    allowNewRegistrations: false,
    defaultTrialDays: 14,
    maintenanceMode: true,
    maintenanceMessage: "Pemeliharaan server sementara sampai pukul 22.00 WIB",
    globalAnnouncement: "Pastikan laporan mingguan dikirim setiap Jumat.",
    expiryWarningDays: 5,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(masterDb.collection("superUserBillingConfig").doc("default").set(policyDoc));

  // Non-master can read global policy config, but cannot edit
  await assertSucceeds(branchDb.collection("superUserBillingConfig").doc("default").get());
  await assertFails(
    branchDb.collection("superUserBillingConfig").doc("default").update({
      maintenanceMode: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Invalid policy ranges rejected
  await assertFails(
    masterDb.collection("superUserBillingConfig").doc("default").update({
      defaultTrialDays: 999,
      updatedAt: new Date(Date.now() - 150),
    })
  );
  await assertFails(
    masterDb.collection("superUserBillingConfig").doc("default").update({
      expiryWarningDays: 90,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("17. App update releases: master publishes/toggles/deletes, non-master read-only, HTTPS enforced", async () => {
  const masterDb = testEnv
    .authenticatedContext("master_uid_upd", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branchDb = testEnv
    .authenticatedContext("uid_branch_upd", { email: "branch.upd@example.com", email_verified: true })
    .firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const now = Date.now();
  const releaseRef = masterDb.collection("appUpdateReleases").doc("rel_v2");

  // Master can publish a valid HTTPS APK release
  await assertSucceeds(
    releaseRef.set({
      versionName: "2.0.0",
      versionCode: 2,
      apkFileName: "kredit-ku-v2.0.0.apk",
      apkFileSizeBytes: 18500000,
      downloadUrl: "https://drive.google.com/uc?export=download&id=abc123",
      releaseNotes: "Perbaikan performa dan fitur baru",
      mandatory: false,
      active: true,
      publishedByEmail: "saputragadel@gmail.com",
      publishedAtMillis: now,
      createdAt: new Date(now - 200),
      updatedAt: new Date(now - 200),
    })
  );

  // Unauthenticated cannot read or write
  await assertFails(anonDb.collection("appUpdateReleases").doc("rel_v2").get());
  await assertFails(anonDb.collection("appUpdateReleases").get());

  // Signed-in non-master Super User can read and list
  await assertSucceeds(branchDb.collection("appUpdateReleases").doc("rel_v2").get());
  await assertSucceeds(branchDb.collection("appUpdateReleases").get());

  // Non-master cannot create, update, or delete
  await assertFails(
    branchDb.collection("appUpdateReleases").doc("rel_fake").set({
      versionName: "9.9.9",
      versionCode: 99,
      apkFileName: "fake.apk",
      apkFileSizeBytes: 1000,
      downloadUrl: "https://example.com/fake.apk",
      releaseNotes: "Fake",
      mandatory: true,
      active: true,
      publishedByEmail: "saputragadel@gmail.com",
      publishedAtMillis: now,
      createdAt: new Date(now - 100),
      updatedAt: new Date(now - 100),
    })
  );
  await assertFails(
    branchDb.collection("appUpdateReleases").doc("rel_v2").update({
      active: false,
      updatedAt: new Date(now - 100),
    })
  );
  await assertFails(branchDb.collection("appUpdateReleases").doc("rel_v2").delete());

  // Non-HTTPS downloadUrl is rejected even for master
  await assertFails(
    masterDb.collection("appUpdateReleases").doc("rel_http").set({
      versionName: "2.1.0",
      versionCode: 3,
      apkFileName: "insecure.apk",
      apkFileSizeBytes: 5000,
      downloadUrl: "http://insecure.example.com/app.apk",
      releaseNotes: "Insecure",
      mandatory: false,
      active: true,
      publishedByEmail: "saputragadel@gmail.com",
      publishedAtMillis: now,
      createdAt: new Date(now - 100),
      updatedAt: new Date(now - 100),
    })
  );

  // Master can update active/mandatory flags and delete release history
  await assertSucceeds(
    releaseRef.update({
      active: false,
      mandatory: true,
      updatedAt: new Date(now - 50),
    })
  );
  await assertSucceeds(releaseRef.delete());
});

test("18. Chat read receipts, photo/video media attachments, and master auto-reply config", async () => {
  const masterDb = testEnv
    .authenticatedContext("master_uid_chat2", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branchDb = testEnv
    .authenticatedContext("branch_uid_chat2", { email: "branch.chat2@example.com", email_verified: true })
    .firestore();
  const otherDb = testEnv
    .authenticatedContext("other_uid_chat2", { email: "other.chat2@example.com", email_verified: true })
    .firestore();
  const now = Date.now();

  // Branch sends a photo-only chat message (empty text allowed when mediaBase64 present)
  const photoMsgRef = branchDb.collection("superUserChats").doc("chat_photo_1");
  await assertSucceeds(
    photoMsgRef.set({
      senderUid: "branch_uid_chat2",
      senderEmail: "branch.chat2@example.com",
      senderName: "Cabang Foto",
      targetEmail: "saputragadel@gmail.com",
      targetName: "Admin Utama",
      visibleToEmails: ["saputragadel@gmail.com", "branch.chat2@example.com"],
      messageText: "",
      mediaType: "IMAGE",
      mediaBase64: "data_base64_photo_payload_sample_12345",
      videoThumbBase64: "",
      mediaFileName: "foto.jpg",
      mediaDurationMs: 0,
      readByEmails: [],
      readAtMillis: 0,
      isAutoReply: false,
      sentAtMillis: now,
      createdAt: new Date(now - 200),
      updatedAt: new Date(now - 200),
    })
  );

  // Sender cannot mark their own message read or edit messageText
  await assertFails(
    photoMsgRef.update({
      readByEmails: ["branch.chat2@example.com"],
      readAtMillis: now,
      updatedAt: new Date(now - 100),
    })
  );
  await assertFails(
    masterDb.collection("superUserChats").doc("chat_photo_1").update({
      messageText: "Edited",
      readByEmails: ["saputragadel@gmail.com"],
      readAtMillis: now,
      updatedAt: new Date(now - 100),
    })
  );

  // Unrelated Super User cannot mark another private thread's message read
  await assertFails(
    otherDb.collection("superUserChats").doc("chat_photo_1").update({
      readByEmails: ["other.chat2@example.com"],
      readAtMillis: now,
      updatedAt: new Date(now - 100),
    })
  );

  // Master recipient marks incoming message read (readByEmails + readAtMillis + updatedAt)
  await assertSucceeds(
    masterDb.collection("superUserChats").doc("chat_photo_1").update({
      readByEmails: ["saputragadel@gmail.com"],
      readAtMillis: now,
      updatedAt: new Date(now - 100),
    })
  );

  // Master sends video message + auto-reply message
  await assertSucceeds(
    masterDb.collection("superUserChats").doc("chat_video_auto").set({
      senderUid: "master_uid_chat2",
      senderEmail: "saputragadel@gmail.com",
      senderName: "Admin Utama",
      targetEmail: "branch.chat2@example.com",
      targetName: "Cabang Foto",
      visibleToEmails: ["saputragadel@gmail.com", "branch.chat2@example.com"],
      messageText: "Balasan otomatis: sedang di luar aplikasi",
      mediaType: "VIDEO",
      mediaBase64: "data_base64_video_payload_sample_12345",
      videoThumbBase64: "data_base64_thumb_12345",
      mediaFileName: "clip.mp4",
      mediaDurationMs: 5200,
      readByEmails: [],
      readAtMillis: 0,
      isAutoReply: true,
      sentAtMillis: now + 100,
      createdAt: new Date(now - 50),
      updatedAt: new Date(now - 50),
    })
  );

  // Branch recipient marks master message read
  await assertSucceeds(
    branchDb.collection("superUserChats").doc("chat_video_auto").update({
      readByEmails: ["branch.chat2@example.com"],
      readAtMillis: now + 200,
      updatedAt: new Date(now - 20),
    })
  );

  // Master configures autoReplyEnabled & autoReplyMessage in superUserBillingConfig/default
  await assertSucceeds(
    masterDb.collection("superUserBillingConfig").doc("default").set({
      bankName: "BCA",
      accountNumber: "123456",
      accountHolderName: "Admin",
      otherPaymentMethods: "",
      priceNote: "",
      dailyPriceRupiah: 2000,
      whatsappContact: "",
      qrisPhotoBase64: "",
      managedByEmail: "saputragadel@gmail.com",
      autoReplyEnabled: true,
      autoReplyMessage: "Halo, Admin Utama sedang tidak membuka aplikasi. Mohon tunggu sebentar.",
      createdAt: new Date(now - 100),
      updatedAt: new Date(now - 100),
    })
  );

  // Non-master cannot edit autoReply config
  await assertFails(
    branchDb.collection("superUserBillingConfig").doc("default").update({
      autoReplyEnabled: false,
      updatedAt: new Date(now - 50),
    })
  );
});

test("Region division (WILAYAH_1..4): accepted on staffAccounts, customers, products, credits, payments; invalid rejected", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  const staffRef = ownerDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_wil_1");
  await assertSucceeds(
    staffRef.set({
      userId: OWNER_UID,
      username: "user_w1",
      passwordHash: "b".repeat(64),
      displayName: "User Wilayah 1",
      role: "USER",
      parentAccountId: "SUPER_USER",
      phone: "08123400001",
      ktpNumber: "3201010101010011",
      address: "Wilayah 1",
      active: true,
      allowedAppMode: "KREDIT",
      regionCode: "WILAYAH_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    staffRef.update({
      regionCode: "WILAYAH_5",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    staffRef.update({
      regionCode: "WILAYAH BAD!@#",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const custRef = ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_wil_2");
  await assertSucceeds(
    custRef.set({
      userId: OWNER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "KREDIT",
      regionCode: "WILAYAH_2",
      name: "Siti Wilayah 2",
      phone: "08123400002",
      address: "Jl. Dua",
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    custRef.update({
      regionCode: "REG_UTARA_1",
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    custRef.update({
      regionCode: "INVALID REGION WITH SPACE",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  const prodRef = ownerDb.collection("users").doc(OWNER_UID).collection("products").doc("prod_wil_1");
  await assertSucceeds(
    prodRef.set({
      userId: OWNER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "KREDIT",
      regionCode: "WILAYAH_1",
      name: "TV LED 32",
      category: "Elektronik",
      cashPrice: 2000000,
      defaultCreditPrice: 2400000,
      stock: 5,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    prodRef.update({
      regionCode: "WILAYAH_2",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  const creditRef = ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_wil_3");
  await assertSucceeds(
    creditRef.set({
      ...sampleCredit(OWNER_UID, now),
      regionCode: "WILAYAH_3",
    })
  );
  await assertSucceeds(
    creditRef.update({
      regionCode: "WILAYAH_4",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  const payRef = ownerDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_wil_4");
  await assertSucceeds(
    payRef.set({
      userId: OWNER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "KREDIT",
      regionCode: "WILAYAH_4",
      receiptNumber: "KW-WIL-001",
      entryType: "INSTALLMENT",
      direction: "IN",
      creditId: "cred_wil_3",
      customerId: "cust_wil_2",
      customerName: "Siti Wilayah 2",
      productName: "TV LED 32",
      installmentNumber: 1,
      totalInstallments: 10,
      amount: 240000,
      remainingAfterPayment: 2160000,
      paymentMethod: "TUNAI",
      notes: "",
      paidAtMillis: Date.now() - 5000,
      recordedByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    payRef.update({
      regionCode: "WILAYAH_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Daily remittances: USER & COLEKTOR submit PENDING, cannot self-verify; SUPER_USER verifies/rejects; outsider denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const baseRemit = (senderUid, senderId, senderName, senderRole, regionCode) => ({
    userId: OWNER_UID,
    ownerAccountId: "user_acc_1",
    appMode: "KREDIT",
    regionCode,
    senderAccountId: senderId,
    senderName,
    senderRole,
    remittanceDateMillis: Date.now() - 10000,
    submittedAtMillis: Date.now() - 5000,
    expectedCollectionAmount: 500000,
    amountSubmitted: 500000,
    differenceAmount: 0,
    paymentMethod: "TUNAI",
    notes: "Setoran harian wilayah 1",
    proofPhotoBase64: "",
    status: "PENDING",
    verifiedByName: "",
    verifiedAtMillis: 0,
    rejectionNote: "",
    recordedByUid: senderUid,
    createdAt: now,
    updatedAt: now,
  });

  const colRemitRef = collectorDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").doc("remit_col_1");
  await assertSucceeds(colRemitRef.set(baseRemit(COLLECTOR_UID, "col_acc_1", "Kolektor Agus", "COLEKTOR", "WILAYAH_1")));

  const userRemitRef = userDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").doc("remit_user_1");
  await assertSucceeds(userRemitRef.set(baseRemit(USER_UID, "user_acc_1", "User Budi", "USER", "WILAYAH_2")));

  // Cannot self-verify on create
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").doc("remit_cheat").set({
      ...baseRemit(COLLECTOR_UID, "col_acc_1", "Kolektor Agus", "COLEKTOR", "WILAYAH_1"),
      status: "VERIFIED",
      verifiedByName: "Cheat",
      verifiedAtMillis: Date.now(),
    })
  );

  // User & Collector cannot verify via update
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").doc("remit_col_1").update({
      status: "VERIFIED",
      verifiedByName: "User Budi",
      verifiedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    colRemitRef.update({
      status: "VERIFIED",
      verifiedByName: "Kolektor Agus",
      verifiedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Super User verifies collector remittance
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").doc("remit_col_1").update({
      status: "VERIFIED",
      verifiedByName: "Super User Toko",
      verifiedAtMillis: Date.now() - 500,
      rejectionNote: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Collector cannot delete VERIFIED remittance
  await assertFails(colRemitRef.delete());

  // User can cancel/delete own PENDING remittance
  await assertSucceeds(userRemitRef.delete());

  // Outsider & unauthenticated denied
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("dailyRemittances").get());
});

test("Custom regions CRUD: SUPER_USER adds/edits/deletes; USER & COLEKTOR read-only; outsider & unauth denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const regionRef = ownerDb.collection("users").doc(OWNER_UID).collection("regions").doc("WILAYAH_5");
  await assertSucceeds(
    regionRef.set({
      userId: OWNER_UID,
      code: "WILAYAH_5",
      name: "Wilayah Utara",
      shortLabel: "UTR",
      description: "Area kecamatan utara",
      colorIndex: 4,
      sortOrder: 4,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Super User can mark customRegionsInitialized on profile
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      customRegionsInitialized: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Super User can edit region name, shortLabel, description, colorIndex
  await assertSucceeds(
    regionRef.update({
      name: "Wilayah Utara Baru",
      shortLabel: "UTB",
      description: "Pasar & pusat kota",
      colorIndex: 5,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Super User cannot mutate immutable code
  await assertFails(
    regionRef.update({
      code: "WILAYAH_CHANGED",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // USER & COLEKTOR can read regions, but CANNOT create, update, or delete
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).collection("regions").doc("WILAYAH_5").get());
  await assertSucceeds(collectorDb.collection("users").doc(OWNER_UID).collection("regions").get());
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).collection("regions").doc("WILAYAH_HACK").set({
      userId: OWNER_UID,
      code: "WILAYAH_HACK",
      name: "Hack",
      shortLabel: "HK",
      description: "",
      colorIndex: 0,
      sortOrder: 9,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).collection("regions").doc("WILAYAH_5").update({
      name: "Edited by User",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("regions").doc("WILAYAH_5").delete()
  );

  // Super User can delete region
  await assertSucceeds(regionRef.delete());

  // Outsider & unauthenticated denied
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("regions").get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("regions").get());
});

test("Super User edits existing credit financial & schedule details; USER and COLEKTOR strictly denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  const creditRef = ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_edit_1");
  await assertSucceeds(creditRef.set(sampleCredit(OWNER_UID, now)));

  const editPayload = {
    productName: "Kulkas 2 Pintu Sharp",
    customerPhone: "081299998888",
    customerKtpNumber: "3201010101010002",
    totalPrice: 4000000,
    downPayment: 500000,
    principalFinanced: 3500000,
    frequency: "WEEKLY",
    totalInstallments: 20,
    installmentAmount: 175000,
    remainingBalance: 3500000,
    nextDueDateMillis: Date.now() + 7 * 86400000,
    finalDueDateMillis: Date.now() + 140 * 86400000,
    status: "ACTIVE",
    regionCode: "WILAYAH_2",
    assignedCollectorId: "col_1",
    updatedAt: new Date(Date.now() - 500),
  };

  // USER cannot edit financial/schedule terms on an existing credit
  await assertFails(
    userDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_edit_1").update(editPayload)
  );
  // COLEKTOR cannot edit financial/schedule terms on an existing credit
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_edit_1").update(editPayload)
  );

  // SUPER_USER CAN edit existing credit details
  await assertSucceeds(creditRef.update(editPayload));

  // Even SUPER_USER cannot mutate immutable customerId or productId
  await assertFails(
    creditRef.update({
      customerId: "other_customer",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Super User updates workspace region policy controls on users/{userId}; USER and COLEKTOR denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  const policyUpdate = {
    defaultRegionCodeForNewData: "WILAYAH_1",
    kolektorFollowsParentRegion: true,
    allowSharedUnassignedProducts: true,
    strictRegionIsolation: true,
    updatedAt: new Date(Date.now() - 500),
  };

  // USER and COLEKTOR cannot change workspace region policy controls
  await assertFails(userDb.collection("users").doc(OWNER_UID).update(policyUpdate));
  await assertFails(collectorDb.collection("users").doc(OWNER_UID).update(policyUpdate));

  // Invalid regionCode rejected
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      defaultRegionCodeForNewData: "BAD REGION WITH SPACES!",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // SUPER_USER succeeds
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).update(policyUpdate));
});

test("StaffAccounts multi-region allowedRegionCodes: Super User assigns multiple regions to USER and COLEKTOR; invalid values and collectors denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();

  const staffRef = ownerDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_multi_1");
  const baseStaff = {
    userId: OWNER_UID,
    username: "agen_multi",
    passwordHash: "0123456789abcdef0123456789abcdef",
    displayName: "Agen Multi Wilayah",
    role: "USER",
    parentAccountId: "SUPER_USER",
    phone: "08123456789",
    ktpNumber: "3201010101010001",
    address: "Jl. Merdeka 10",
    active: true,
    allowedAppMode: "BOTH",
    regionCode: "WILAYAH_1",
    allowedRegionCodes: ["WILAYAH_1", "WILAYAH_2", "WILAYAH_3"],
    createdAt: now,
    updatedAt: now,
  };

  // Super User can create a staff account with multiple allowedRegionCodes
  await assertSucceeds(staffRef.set(baseStaff));

  // Super User can update allowedRegionCodes for User or Kolektor
  await assertSucceeds(
    staffRef.update({
      regionCode: "WILAYAH_2",
      allowedRegionCodes: ["WILAYAH_2", "WILAYAH_4"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Super User can also clear allowedRegionCodes to empty list
  await assertSucceeds(
    staffRef.update({
      regionCode: "",
      allowedRegionCodes: [],
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Invalid allowedRegionCodes (non-list, bad region code, or > 30 items) rejected
  await assertFails(
    staffRef.update({
      allowedRegionCodes: "WILAYAH_1",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    staffRef.update({
      allowedRegionCodes: ["BAD CODE!"],
      updatedAt: new Date(Date.now() - 250),
    })
  );
  await assertFails(
    staffRef.update({
      allowedRegionCodes: Array.from({ length: 31 }, (_, i) => `WILAYAH_${i + 1}`),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // COLEKTOR cannot modify staffAccounts allowedRegionCodes
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).collection("staffAccounts").doc("staff_multi_1").update({
      regionCode: "WILAYAH_1",
      allowedRegionCodes: ["WILAYAH_1"],
      updatedAt: new Date(Date.now() - 150),
    })
  );
});

test("FCM Tokens subcollection: owner can create/update/read/delete own device token; outsider and tampered writes denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const deviceId = "android_device_001";
  const tokenRef = ownerDb.collection("users").doc(OWNER_UID).collection("fcmTokens").doc(deviceId);

  await assertSucceeds(
    tokenRef.set({
      userId: OWNER_UID,
      deviceId,
      email: OWNER_EMAIL,
      token: "fcm_token_sample_1234567890abcdef",
      platform: "ANDROID",
      appVersion: "2.15.0",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(tokenRef.get());
  await assertSucceeds(ownerDb.collection("users").doc(OWNER_UID).collection("fcmTokens").get());

  // Valid partial update (mirrors FcmTokenSyncManager.uploadTokenToFirestore)
  await assertSucceeds(
    tokenRef.update({
      email: OWNER_EMAIL,
      token: "fcm_token_refreshed_9876543210fedcba",
      appVersion: "2.15.0",
      notificationsEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    tokenRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Short invalid token rejected
  await assertFails(
    tokenRef.update({
      token: "short",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Unauthenticated and outsider reads/writes rejected
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).collection("fcmTokens").doc(deviceId).get());
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("fcmTokens").doc(deviceId).get());
  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).collection("fcmTokens").get());
  await assertFails(
    outsiderDb.collection("users").doc(OWNER_UID).collection("fcmTokens").doc("evil_dev").set({
      userId: OWNER_UID,
      deviceId: "evil_dev",
      email: OUTSIDER_EMAIL,
      token: "fcm_hijacked_token_1234567890",
      platform: "ANDROID",
      appVersion: "2.15.0",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can delete own device token
  await assertSucceeds(tokenRef.delete());
});

test("Online Customer Portal: store directory, customer limit isolation, scoped reads, and application workflow", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const CUST_UID = "customer_portal_1";
  const CUST_EMAIL = "pelanggan@example.com";
  const OTHER_CUST_UID = "customer_portal_2";
  const OTHER_CUST_EMAIL = "pelanggan2@example.com";

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUST_UID, { email: CUST_EMAIL, email_verified: true }).firestore();
  const otherCustDb = testEnv.authenticatedContext(OTHER_CUST_UID, { email: OTHER_CUST_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // 1. Store Super User publishes onlineStoreDirectory; outsider cannot publish/modify
  const storePayload = {
    workspaceId: OWNER_UID,
    storeCode: "BK-MAJU01",
    storeName: "Toko Maju Jaya",
    storePhone: "08123456789",
    storeAddress: "Jl. Merdeka No. 10",
    storeDescription: "Kredit elektronik & pinjaman cepat",
    storeLogoBase64: "",
    acceptingOnlineApplications: true,
    allowCreditOnline: true,
    allowLoanOnline: true,
    defaultCustomerLimitRupiah: 5000000,
    maxTenorInstallments: 24,
    loanAdminMarginPercent: 15,
    calcDailyPercentPerDay: 0.75,
    calcWeeklyPercentPer7Days: 5.5,
    calcMonthlyPercentPer30Days: 14.0,
    calcMarginBasis: "FROM_CASH_PRICE",
    calcRoundToThousand: true,
    agreementNote: "Wajib KTP asli",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(custDb.collection("onlineStoreDirectory").doc(OWNER_UID).set(storePayload));
  await assertSucceeds(ownerDb.collection("onlineStoreDirectory").doc(OWNER_UID).set(storePayload));
  // Owner can sync updated calculator rates; invalid basis or customer update must fail
  await assertSucceeds(
    ownerDb.collection("onlineStoreDirectory").doc(OWNER_UID).update({
      calcDailyPercentPerDay: 1.0,
      calcWeeklyPercentPer7Days: 6.0,
      calcMonthlyPercentPer30Days: 18.0,
      calcMarginBasis: "FROM_FINANCED_PRINCIPAL",
      calcRoundToThousand: false,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    ownerDb.collection("onlineStoreDirectory").doc(OWNER_UID).update({
      calcMarginBasis: "INVALID_BASIS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    custDb.collection("onlineStoreDirectory").doc(OWNER_UID).update({
      calcDailyPercentPerDay: 0.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(custDb.collection("onlineStoreDirectory").get());
  await assertFails(unauthDb.collection("onlineStoreDirectory").get());

  // 2. Customer portal account registration enforces store default limit (cannot forge higher limit)
  const forgedAccount = {
    uid: CUST_UID,
    email: CUST_EMAIL,
    workspaceId: OWNER_UID,
    storeCode: "BK-MAJU01",
    storeName: "Toko Maju Jaya",
    linkedCustomerId: "",
    name: "Siti Rahma",
    ktpNumber: "3201010101990001",
    phone: "081233344455",
    address: "Jl. Mawar No. 9",
    notes: "",
    facePhotoBase64: "",
    ktpPhotoBase64: "",
    signatureBase64: "",
    creditLimitRupiah: 999999999,
    portalStatus: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(custDb.collection("customerPortalAccounts").doc(CUST_UID).set(forgedAccount));

  const validAccount = { ...forgedAccount, creditLimitRupiah: 5000000 };
  await assertSucceeds(custDb.collection("customerPortalAccounts").doc(CUST_UID).set(validAccount));
  await assertSucceeds(custDb.collection("customerPortalAccounts").doc(CUST_UID).get());
  await assertFails(otherCustDb.collection("customerPortalAccounts").doc(CUST_UID).get());

  // Customer CANNOT directly edit own biodata or self-increase creditLimitRupiah
  await assertFails(
    custDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      address: "Jl. Melati No. 12",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    custDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      creditLimitRupiah: 50000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Store operator CAN update customer's limit, linkedCustomerId, and approved biodata
  await assertSucceeds(
    ownerDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      creditLimitRupiah: 8000000,
      linkedCustomerId: "cust_portal_linked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 3. Customer can read published store's product catalog and ONLY their own customer/credit/payment docs
  await assertSucceeds(custDb.collection("users").doc(OWNER_UID).collection("products").get());

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_portal_linked").set({
      ...sampleCustomer(OWNER_UID, now),
      name: "Siti Rahma",
      googleEmail: CUST_EMAIL,
      googleUid: CUST_UID,
      creditLimitRupiah: 8000000,
      onlinePortalEnabled: true,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_portal_1").set({
      ...sampleCredit(OWNER_UID, now),
      customerId: "cust_portal_linked",
      customerName: "Siti Rahma",
      customerGoogleEmail: CUST_EMAIL,
      customerGoogleUid: CUST_UID,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("payments").doc("pay_portal_1").set({
      ...samplePayment(OWNER_UID, now),
      creditId: "cred_portal_1",
      customerId: "cust_portal_linked",
      customerName: "Siti Rahma",
      customerGoogleEmail: CUST_EMAIL,
      customerGoogleUid: CUST_UID,
    })
  );

  // Customer queries own records via email filter -> succeeds
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("customers")
      .where("googleEmail", "==", CUST_EMAIL).get()
  );
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("credits")
      .where("customerGoogleEmail", "==", CUST_EMAIL).get()
  );
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("payments")
      .where("customerGoogleEmail", "==", CUST_EMAIL).get()
  );

  // Unfiltered list or reading another customer's docs -> strictly denied
  await assertFails(custDb.collection("users").doc(OWNER_UID).collection("customers").get());
  await assertFails(custDb.collection("users").doc(OWNER_UID).collection("credits").get());
  await assertFails(custDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_1").get());
  await assertFails(otherCustDb.collection("users").doc(OWNER_UID).collection("credits").doc("cred_portal_1").get());

  // 4. Online credit application submission, self-approval blocked, owner approval succeeds
  const appPayload = {
    workspaceId: OWNER_UID,
    applicantUid: CUST_UID,
    applicantEmail: CUST_EMAIL,
    linkedCustomerId: "cust_portal_linked",
    applicantName: "Siti Rahma",
    applicantKtpNumber: "3201010101990001",
    applicantPhone: "081233344455",
    applicantAddress: "Jl. Melati No. 12",
    applicantFacePhotoBase64: "",
    applicantKtpPhotoBase64: "",
    applicantSignatureBase64: "",
    contractType: "KREDIT",
    productId: "prod_1",
    productName: "Kulkas 2 Pintu",
    requestedPrice: 3600000,
    downPayment: 600000,
    principalFinanced: 3000000,
    frequency: "MONTHLY",
    totalInstallments: 10,
    estimatedInstallmentAmount: 300000,
    purposeNote: "Kebutuhan rumah tangga",
    agreementAccepted: true,
    status: "PENDING",
    reviewNote: "",
    reviewedByName: "",
    reviewedAtMillis: 0,
    approvedCreditId: "",
    createdAt: now,
    updatedAt: now,
  };
  const appRef = custDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_1");
  await assertSucceeds(appRef.set(appPayload));
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("onlineApplications")
      .where("applicantUid", "==", CUST_UID).get()
  );
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_1").get()
  );
  // Customer cannot self-approve
  await assertFails(
    appRef.update({
      status: "APPROVED",
      approvedCreditId: "cred_fake",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Store operator approves application
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_1").update({
      status: "APPROVED",
      reviewNote: "Disetujui limit mencukupi",
      reviewedByName: "Toko Maju Jaya",
      reviewedAtMillis: Date.now(),
      approvedCreditId: "cred_new_1",
      linkedCustomerId: "cust_portal_linked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 5. Customer portal self-registration auto-creates BOTH KREDIT & HUTANG_PIUTANG records with store default limit
  const basePortalCustomerPayload = {
    userId: OWNER_UID,
    ownerAccountId: "SUPER_USER",
    regionCode: "",
    name: "Siti Rahma",
    ktpNumber: "3201010101990001",
    phone: "081233344455",
    address: "Jl. Mawar No. 9",
    notes: "Terdaftar otomatis via Portal Pelanggan Online",
    facePhotoBase64: "",
    ktpPhotoBase64: "",
    signatureBase64: "",
    googleEmail: CUST_EMAIL,
    googleUid: CUST_UID,
    creditLimitRupiah: 5000000,
    onlinePortalEnabled: true,
    createdAt: now,
    updatedAt: now,
  };

  // Valid KREDIT & HUTANG_PIUTANG deterministic docs succeed
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_kredit_${CUST_UID}`)
      .set({ ...basePortalCustomerPayload, appMode: "KREDIT" })
  );
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_hutang_${CUST_UID}`)
      .set({ ...basePortalCustomerPayload, appMode: "HUTANG_PIUTANG" })
  );

  // Forged limit, mismatched appMode, or arbitrary docId strictly fail
  await assertFails(
    custDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc("random_customer_id")
      .set({ ...basePortalCustomerPayload, appMode: "KREDIT" })
  );
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_kredit_${OTHER_CUST_UID}`)
      .set({
        ...basePortalCustomerPayload,
        googleUid: OTHER_CUST_UID,
        googleEmail: OTHER_CUST_EMAIL,
        appMode: "HUTANG_PIUTANG", // mismatched with portal_kredit_ prefix
      })
  );
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_hutang_${OTHER_CUST_UID}`)
      .set({
        ...basePortalCustomerPayload,
        googleUid: OTHER_CUST_UID,
        googleEmail: OTHER_CUST_EMAIL,
        appMode: "HUTANG_PIUTANG",
        creditLimitRupiah: 99999999, // forged higher limit
      })
  );

  // Customer can read store regions, but CANNOT directly edit own biodata on customerPortalAccounts or customers
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("regions").get()
  );
  await assertFails(
    custDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      regionCode: "UTARA",
      updatedAt: new Date(Date.now() - 450),
    })
  );
  await assertFails(
    custDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_hutang_${CUST_UID}`)
      .update({
        address: "Jl. Melati Baru No. 88",
        regionCode: "UTARA",
        updatedAt: new Date(Date.now() - 400),
      })
  );
  await assertFails(
    custDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_hutang_${CUST_UID}`)
      .update({
        creditLimitRupiah: 99999999,
        updatedAt: new Date(Date.now() - 300),
      })
  );
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_hutang_${CUST_UID}`)
      .update({
        address: "Hijacked",
        updatedAt: new Date(Date.now() - 200),
      })
  );

  // 6. Immutable Biodata Change Requests: mandatory fields, no direct editing, store approve/reject workflow
  const validChangePayload = {
    workspaceId: OWNER_UID,
    customerUid: CUST_UID,
    customerEmail: CUST_EMAIL,
    oldName: "Siti Rahma",
    oldKtpNumber: "3201010101990001",
    oldPhone: "081233344455",
    oldAddress: "Jl. Mawar No. 9",
    oldRegionCode: "",
    oldNotes: "Wiraswasta",
    oldFacePhotoChanged: false,
    oldKtpPhotoChanged: true,
    oldSignatureChanged: false,
    newName: "Siti Rahmawati",
    newKtpNumber: "3201010101990001",
    newPhone: "081299988877",
    newAddress: "Jl. Melati Baru No. 88",
    newRegionCode: "UTARA",
    newNotes: "Pegawai Swasta",
    newFacePhotoBase64: "face_b64_sample",
    newKtpPhotoBase64: "ktp_b64_sample_updated",
    newSignatureBase64: "sig_b64_sample",
    changeSummary: "Nama, No. HP, Alamat, Wilayah, Pekerjaan, Foto KTP",
    status: "PENDING",
    reviewNote: "",
    reviewedByName: "",
    reviewedAtMillis: 0,
    createdAt: now,
    updatedAt: now,
  };

  const reqRef1 = custDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_1");
  // Missing mandatory fields (blank newRegionCode / blank KYC) strictly denied
  await assertFails(reqRef1.set({ ...validChangePayload, newRegionCode: "" }));
  await assertFails(reqRef1.set({ ...validChangePayload, newFacePhotoBase64: "" }));
  await assertFails(reqRef1.set({ ...validChangePayload, newKtpNumber: "12345" }));

  // Complete mandatory biodata change request succeeds
  await assertSucceeds(reqRef1.set(validChangePayload));
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests")
      .where("customerUid", "==", CUST_UID).get()
  );
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_1").get()
  );

  // Neither customer nor store admin can edit the submitted biodata payload ("edit perubahan data tidak di ijinkan")
  await assertFails(
    reqRef1.update({
      newName: "Edited By Customer",
      updatedAt: new Date(Date.now() - 180),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_1").update({
      newName: "Edited By Admin",
      status: "APPROVED",
      reviewNote: "Disetujui",
      reviewedByName: "Toko Maju Jaya",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 160),
    })
  );
  // Customer cannot self-approve
  await assertFails(
    reqRef1.update({
      status: "APPROVED",
      reviewNote: "Self approved",
      reviewedByName: "Siti",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Store operator approves request and updates customerPortalAccounts + both KREDIT & HUTANG_PIUTANG customer docs
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_1").update({
      status: "APPROVED",
      reviewNote: "Biodata diverifikasi dan disetujui",
      reviewedByName: "Toko Maju Jaya",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 140),
    })
  );
  await assertSucceeds(
    ownerDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      name: validChangePayload.newName,
      ktpNumber: validChangePayload.newKtpNumber,
      phone: validChangePayload.newPhone,
      address: validChangePayload.newAddress,
      regionCode: validChangePayload.newRegionCode,
      notes: validChangePayload.newNotes,
      facePhotoBase64: validChangePayload.newFacePhotoBase64,
      ktpPhotoBase64: validChangePayload.newKtpPhotoBase64,
      signatureBase64: validChangePayload.newSignatureBase64,
      updatedAt: new Date(Date.now() - 130),
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("customers")
      .doc(`portal_hutang_${CUST_UID}`)
      .update({
        name: validChangePayload.newName,
        address: validChangePayload.newAddress,
        regionCode: validChangePayload.newRegionCode,
        updatedAt: new Date(Date.now() - 120),
      })
  );

  // Second request can be rejected by store operator; third can be cancelled by customer
  const reqRef2 = custDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_2");
  await assertSucceeds(reqRef2.set(validChangePayload));
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_2").update({
      status: "REJECTED",
      reviewNote: "Foto KTP kurang jelas",
      reviewedByName: "Toko Maju Jaya",
      reviewedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  const reqRef3 = custDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_3");
  await assertSucceeds(reqRef3.set(validChangePayload));
  await assertSucceeds(
    reqRef3.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 80),
    })
  );

  // 7. Deleting customer from Data Pelanggan revokes portal account (portalStatus = REMOVED);
  //    removed customer cannot self-reactivate, while store operator can restore to ACTIVE
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust_portal_linked").delete()
  );
  await assertSucceeds(
    ownerDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      linkedCustomerId: "",
      portalStatus: "REMOVED",
      updatedAt: new Date(Date.now() - 60),
    })
  );
  // Removed customer cannot self-reactivate back to ACTIVE
  await assertFails(
    custDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      workspaceId: OWNER_UID,
      storeCode: "BK-MAJU01",
      storeName: "Toko Maju Jaya",
      linkedCustomerId: "",
      regionCode: "REG_01",
      creditLimitRupiah: 5000000,
      portalStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 40),
    })
  );
  // Store operator can restore portalStatus back to ACTIVE once re-registered in Data Pelanggan
  await assertSucceeds(
    ownerDb.collection("customerPortalAccounts").doc(CUST_UID).update({
      linkedCustomerId: "cust_portal_readded",
      portalStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 20),
    })
  );

  // 8. Tahap 3 & 4: Owning customer & store operator can delete biodata change history & online application history (any status);
  //    unrelated customers are strictly denied
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_1").delete()
  );
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_3").delete()
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_1").delete()
  );

  const approvedAppPayload = {
    workspaceId: OWNER_UID,
    applicantUid: CUST_UID,
    applicantEmail: CUST_EMAIL,
    linkedCustomerId: "cust_portal_readded",
    applicantName: "Siti Rahmawati",
    applicantKtpNumber: "3201010101990001",
    applicantPhone: "081299988877",
    applicantAddress: "Jl. Melati Baru No. 88",
    applicantFacePhotoBase64: "face_b64_sample",
    applicantKtpPhotoBase64: "ktp_b64_sample_updated",
    applicantSignatureBase64: "sig_b64_sample",
    contractType: "KREDIT",
    productId: "prod_1",
    productName: "Kulkas 2 Pintu",
    requestedPrice: 3000000,
    downPayment: 300000,
    principalFinanced: 2700000,
    frequency: "MONTHLY",
    totalInstallments: 10,
    estimatedInstallmentAmount: 270000,
    purposeNote: "Pengajuan barang rumah tangga",
    agreementAccepted: true,
    status: "PENDING",
    reviewNote: "",
    reviewedByName: "",
    reviewedAtMillis: 0,
    approvedCreditId: "",
    createdAt: new Date(Date.now() - 1500),
    updatedAt: new Date(Date.now() - 1500),
  };
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_del_cust").set(approvedAppPayload)
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_del_cust").update({
      status: "APPROVED",
      reviewNote: "Disetujui",
      reviewedByName: "Toko Maju Jaya",
      reviewedAtMillis: Date.now(),
      approvedCreditId: "credit_1",
      linkedCustomerId: "cust_portal_readded",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    otherCustDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_del_cust").delete()
  );
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_del_cust").delete()
  );

  // Store operator can delete pending/approved application history and Super User can cascade-delete unfinished records
  await assertSucceeds(
    custDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_del_store").set(approvedAppPayload)
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("onlineApplications").doc("app_del_store").delete()
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("profileChangeRequests").doc("pcr_2").delete()
  );
});

test("27. Online Portal APK Releases: master-owner publish/toggle/delete, signed-in read, HTTPS enforced", async () => {
  const masterDb = testEnv
    .authenticatedContext("master_uid_portal_apk", { email: "saputragadel@gmail.com", email_verified: true })
    .firestore();
  const branchDb = testEnv
    .authenticatedContext("uid_branch_portal_apk", { email: "branch.apk@example.com", email_verified: true })
    .firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const now = Date.now();
  const relRef = masterDb.collection("onlinePortalApkReleases").doc("portal_apk_v1");

  await assertSucceeds(
    relRef.set({
      versionName: "1.0.0",
      versionCode: 1,
      apkFileName: "PengajuanOnline-v1.0.0.apk",
      apkFileSizeBytes: 14500000,
      downloadUrl: "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz/view?usp=sharing",
      releaseNotes: "APK khusus pengajuan kredit online pelanggan",
      active: true,
      publishedByEmail: "saputragadel@gmail.com",
      publishedAtMillis: now,
      createdAt: new Date(now - 200),
      updatedAt: new Date(now - 200),
    })
  );

  // Unauthenticated denied
  await assertFails(anonDb.collection("onlinePortalApkReleases").doc("portal_apk_v1").get());
  await assertFails(anonDb.collection("onlinePortalApkReleases").get());

  // Signed-in Super User can read and list
  await assertSucceeds(branchDb.collection("onlinePortalApkReleases").doc("portal_apk_v1").get());
  await assertSucceeds(branchDb.collection("onlinePortalApkReleases").get());

  // Non-master cannot create, update, or delete
  await assertFails(
    branchDb.collection("onlinePortalApkReleases").doc("portal_apk_fake").set({
      versionName: "9.0.0",
      versionCode: 9,
      apkFileName: "fake.apk",
      apkFileSizeBytes: 1000,
      downloadUrl: "https://drive.google.com/file/d/fake/view",
      releaseNotes: "Fake",
      active: true,
      publishedByEmail: "saputragadel@gmail.com",
      publishedAtMillis: now,
      createdAt: new Date(now - 100),
      updatedAt: new Date(now - 100),
    })
  );
  await assertFails(
    branchDb.collection("onlinePortalApkReleases").doc("portal_apk_v1").update({
      active: false,
      updatedAt: new Date(now - 100),
    })
  );
  await assertFails(branchDb.collection("onlinePortalApkReleases").doc("portal_apk_v1").delete());

  // Non-HTTPS URL rejected even for master
  await assertFails(
    masterDb.collection("onlinePortalApkReleases").doc("portal_apk_http").set({
      versionName: "1.1.0",
      versionCode: 2,
      apkFileName: "insecure.apk",
      apkFileSizeBytes: 5000,
      downloadUrl: "http://drive.google.com/file/d/abc/view",
      releaseNotes: "Insecure",
      active: true,
      publishedByEmail: "saputragadel@gmail.com",
      publishedAtMillis: now,
      createdAt: new Date(now - 100),
      updatedAt: new Date(now - 100),
    })
  );

  // Master can update active status/file size and delete history
  await assertSucceeds(
    relRef.update({
      active: false,
      apkFileSizeBytes: 15200000,
      updatedAt: new Date(now - 50),
    })
  );
  await assertSucceeds(relRef.delete());
});

test("Super User license firebaseAppCheckDebugToken: master-only write, owner self-read, others denied", async () => {
  const now = Date.now();
  const masterDb = testEnv.authenticatedContext("master_uid_tok", {
    email: "saputragadel@gmail.com",
    email_verified: true,
  }).firestore();
  const branchDb = testEnv.authenticatedContext("branch_uid_tok", {
    email: "cabang_ai@gmail.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext("other_uid_tok", {
    email: "oranglain@gmail.com",
    email_verified: true,
  }).firestore();

  const licRef = masterDb.collection("superUserLicenses").doc("lic_ai_token_1");
  await assertSucceeds(
    licRef.set({
      email: "cabang_ai@gmail.com",
      displayName: "Cabang AI",
      passwordHash: "",
      phone: "081234567890",
      notes: "Test AI token",
      durationDays: 30,
      expiresAtMillis: now + 86400000 * 30,
      active: true,
      managedByEmail: "saputragadel@gmail.com",
      allowedAiFeatures: ["AI_BUSINESS_HUB", "AI_INTELLIGENCE_GUARDIAN"],
      firebaseAppCheckDebugToken: "12345678-1234-5678-9abc-1234567890ab",
      createdAt: new Date(now - 200),
      updatedAt: new Date(now - 200),
    })
  );

  // Target verified Super User can read own license with token
  await assertSucceeds(branchDb.collection("superUserLicenses").doc("lic_ai_token_1").get());

  // Other signed-in user cannot read target Super User's license/token
  await assertFails(otherDb.collection("superUserLicenses").doc("lic_ai_token_1").get());

  // Target Super User cannot tamper with own token
  await assertFails(
    branchDb.collection("superUserLicenses").doc("lic_ai_token_1").update({
      firebaseAppCheckDebugToken: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
      updatedAt: new Date(now - 100),
    })
  );

  // Master can update token to new UUID or clear it
  await assertSucceeds(
    licRef.update({
      firebaseAppCheckDebugToken: "abcdef12-3456-7890-abcd-ef1234567890",
      updatedAt: new Date(now - 80),
    })
  );
  await assertSucceeds(
    licRef.update({
      firebaseAppCheckDebugToken: "",
      updatedAt: new Date(now - 60),
    })
  );

  // Oversized token (> 64 chars, e.g., FCM token) rejected even for master
  await assertFails(
    licRef.update({
      firebaseAppCheckDebugToken: "x".repeat(80),
      updatedAt: new Date(now - 40),
    })
  );
});

test("29. Active portal storeCode propagation across Super User, User, Kolektor, and linked customerPortalAccounts", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(USER_UID, { email: USER_EMAIL, email_verified: true }).firestore();
  const collectorDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();
  const customerUid = "cust_portal_sync_1";
  const customerDb = testEnv.authenticatedContext(customerUid, { email: "cust.sync@example.com", email_verified: true }).firestore();

  const dirRef = ownerDb.collection("onlineStoreDirectory").doc(OWNER_UID);
  await assertSucceeds(
    dirRef.set({
      workspaceId: OWNER_UID,
      storeCode: "BK-AWAL01",
      storeName: "Toko Maju",
      storePhone: "08123456789",
      storeAddress: "Jl. Merdeka 1",
      storeDescription: "Kredit resmi",
      storeLogoBase64: "",
      acceptingOnlineApplications: true,
      allowCreditOnline: true,
      allowLoanOnline: true,
      defaultCustomerLimitRupiah: 3000000,
      maxTenorInstallments: 24,
      loanAdminMarginPercent: 15,
      agreementNote: "Wajib KTP",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    customerDb.collection("customerPortalAccounts").doc(customerUid).set({
      uid: customerUid,
      email: "cust.sync@example.com",
      workspaceId: OWNER_UID,
      storeCode: "BK-AWAL01",
      storeName: "Toko Maju",
      linkedCustomerId: "",
      name: "Budi Pelanggan",
      ktpNumber: "3201010101010001",
      phone: "081299988877",
      address: "Jl. Pelanggan 1",
      creditLimitRupiah: 3000000,
      portalStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  const t2 = new Date(Date.now() - 1000);
  await assertSucceeds(
    dirRef.update({
      storeCode: "MAJU-BARU99",
      storeName: "Toko Maju Jaya",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).update({
      activePortalStoreCode: "MAJU-BARU99",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    ownerDb.collection("customerPortalAccounts").doc(customerUid).update({
      storeCode: "MAJU-BARU99",
      storeName: "Toko Maju Jaya",
      updatedAt: t2,
    })
  );

  await assertSucceeds(userDb.collection("onlineStoreDirectory").doc(OWNER_UID).get());
  await assertSucceeds(collectorDb.collection("onlineStoreDirectory").doc(OWNER_UID).get());
  await assertSucceeds(userDb.collection("users").doc(OWNER_UID).get());
  await assertSucceeds(collectorDb.collection("users").doc(OWNER_UID).get());

  await assertFails(
    userDb.collection("onlineStoreDirectory").doc(OWNER_UID).update({
      storeCode: "HACK-01",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    collectorDb.collection("users").doc(OWNER_UID).update({
      activePortalStoreCode: "HACK-02",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).update({
      activePortalStoreCode: "invalid code!",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("30. Midtrans Core API & isolated customer paymentCode: Master (saputragadel@gmail.com) + linked User/Kolektor allowed, non-master denied", async () => {
  const now = new Date(Date.now() - 5000);
  await seedWorkspaceAndMembers(now);

  const MASTER_UID = "master_saputra_uid";
  const MASTER_EMAIL = "saputragadel@gmail.com";
  const MASTER_USER_UID = "master_user_uid";
  const MASTER_COL_UID = "master_col_uid";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(MASTER_UID).set(sampleProfile(MASTER_UID, MASTER_EMAIL, now));
    await db.collection("users").doc(MASTER_UID).collection("members").doc(MASTER_USER_UID).set({
      workspaceId: MASTER_UID,
      memberUid: MASTER_USER_UID,
      email: "kasir.utama@example.com",
      displayName: "Kasir Utama",
      role: "USER",
      inviteId: "inv_mu",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(MASTER_UID).collection("members").doc(MASTER_COL_UID).set({
      workspaceId: MASTER_UID,
      memberUid: MASTER_COL_UID,
      email: "kolektor.utama@example.com",
      displayName: "Kolektor Utama",
      role: "COLEKTOR",
      inviteId: "inv_mc",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const masterDb = testEnv.authenticatedContext(MASTER_UID, { email: MASTER_EMAIL, email_verified: true }).firestore();
  const masterUserDb = testEnv.authenticatedContext(MASTER_USER_UID, { email: "kasir.utama@example.com", email_verified: true }).firestore();
  const masterColDb = testEnv.authenticatedContext(MASTER_COL_UID, { email: "kolektor.utama@example.com", email_verified: true }).firestore();
  const nonMasterOwnerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const nonMasterColDb = testEnv.authenticatedContext(COLLECTOR_UID, { email: COLLECTOR_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // 1. Customer with isolated per-customer paymentCode & permanent fixed VA/QR
  await assertSucceeds(
    masterDb.collection("users").doc(MASTER_UID).collection("customers").doc("cust_mt_1").set({
      userId: MASTER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "KREDIT",
      regionCode: "",
      name: "Siti Aminah",
      ktpNumber: "3201015505900002",
      phone: "081234567890",
      address: "Jl. Kenanga 12",
      notes: "",
      facePhotoBase64: "",
      ktpPhotoBase64: "",
      signatureBase64: "",
      paymentCode: "BK-K-84920173",
      fixedVaNumber: "880812345678",
      fixedVaChannel: "bca",
      fixedQrPayload: "BUKUKREDIT|PAY|BK-K-84920173|VA:880812345678|NAMA:Siti Aminah",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    masterUserDb.collection("users").doc(MASTER_UID).collection("customers").doc("cust_mt_1").update({
      paymentCode: "BK-K-84920174",
      fixedVaNumber: "014880812345678",
      fixedVaChannel: "bca",
      fixedQrPayload: "BUKUKREDIT|PAY|BK-K-84920174|VA:014880812345678|NAMA:Siti Aminah",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    masterUserDb.collection("users").doc(MASTER_UID).collection("customers").doc("cust_mt_1").update({
      fixedQrPayload: "Q".repeat(1025),
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // 2. Payment with VA method + customerPaymentCode + midtransOrderId
  const payPayload = {
    ...samplePayment(MASTER_UID, now, "INSTALLMENT", "IN", MASTER_USER_UID),
    paymentMethod: "VA",
    customerPaymentCode: "BK-K-84920174",
    midtransOrderId: "BK-84920174-1734321000",
  };
  await assertSucceeds(
    masterUserDb.collection("users").doc(MASTER_UID).collection("payments").doc("mt_BK-84920174-1734321000").set(payPayload)
  );

  // 3. DailyRemittance with VA payment method
  await assertSucceeds(
    masterColDb.collection("users").doc(MASTER_UID).collection("dailyRemittances").doc("remit_va_1").set({
      userId: MASTER_UID,
      ownerAccountId: "SUPER_USER",
      appMode: "KREDIT",
      regionCode: "",
      senderAccountId: MASTER_COL_UID,
      senderName: "Kolektor Utama",
      senderRole: "COLEKTOR",
      remittanceDateMillis: Date.now() - 10000,
      submittedAtMillis: Date.now() - 5000,
      expectedCollectionAmount: 300000,
      amountSubmitted: 300000,
      differenceAmount: 0,
      paymentMethod: "VA",
      notes: "Setor VA",
      status: "PENDING",
      verifiedByName: "",
      verifiedAtMillis: 0,
      rejectionNote: "",
      recordedByUid: MASTER_COL_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. MidtransTransaction create & lifecycle updates
  const orderId = "BK-K84920174-1734329999";
  const makeTxPayload = (wsId, actorUid) => ({
    userId: wsId,
    ownerAccountId: "SUPER_USER",
    appMode: "KREDIT",
    regionCode: "",
    customerId: "cust_mt_1",
    customerName: "Siti Aminah",
    customerPaymentCode: "BK-K-84920174",
    creditId: "cred_1",
    productName: "Kulkas 2 Pintu",
    orderId,
    midtransTransactionId: "mt_tx_abc123",
    paymentMethod: "VA",
    channel: "bca",
    grossAmount: 300000,
    status: "PENDING",
    vaNumber: "1234567890123456",
    billerCode: "",
    billKey: "",
    qrString: "",
    qrUrl: "",
    expiryMillis: Date.now() + 86400000,
    settledAtMillis: 0,
    settledPaymentId: "",
    settledRecorded: false,
    notes: "Cicilan ke-1",
    createdAtMillis: Date.now() - 4000,
    updatedAtMillis: Date.now() - 4000,
    createdByUid: actorUid,
    createdByAccountId: actorUid,
    createdByName: "Petugas",
    createdAt: now,
    updatedAt: now,
  });

  // Unauthenticated, outsider, AND non-master Super User / Kolektor workspaces are rejected
  await assertFails(
    unauthDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).set(makeTxPayload(MASTER_UID, MASTER_COL_UID))
  );
  await assertFails(
    outsiderDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).set(makeTxPayload(MASTER_UID, OUTSIDER_UID))
  );
  await assertFails(
    nonMasterOwnerDb.collection("users").doc(OWNER_UID).collection("midtransTransactions").doc(orderId).set(makeTxPayload(OWNER_UID, OWNER_UID))
  );
  await assertFails(
    nonMasterColDb.collection("users").doc(OWNER_UID).collection("midtransTransactions").doc(orderId).set(makeTxPayload(OWNER_UID, COLLECTOR_UID))
  );

  // Master Kolektor & Master User can create/read/update Midtrans transactions in Master workspace
  await assertSucceeds(
    masterColDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).set(makeTxPayload(MASTER_UID, MASTER_COL_UID))
  );
  await assertSucceeds(masterUserDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").get());
  await assertFails(outsiderDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").get());

  // Status update + settlement recording allowed
  await assertSucceeds(
    masterColDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).update({
      status: "SETTLEMENT",
      settledRecorded: true,
      settledPaymentId: "mt_" + orderId,
      settledAtMillis: Date.now() - 1000,
      updatedAtMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering immutable customerPaymentCode / grossAmount must fail
  await assertFails(
    masterUserDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).update({
      customerPaymentCode: "BK-K-00000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    masterUserDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).update({
      grossAmount: 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Only Master Super User (saputragadel@gmail.com) can delete Midtrans transaction logs
  await assertFails(masterColDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).delete());
  await assertFails(masterUserDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).delete());
  await assertSucceeds(masterDb.collection("users").doc(MASTER_UID).collection("midtransTransactions").doc(orderId).delete());
});







