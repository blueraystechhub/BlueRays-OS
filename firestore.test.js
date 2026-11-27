const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_123";
const BOB_UID = "bob_bursar_456";
const TENANT_A = "tenant_baptist_heritage";
const TENANT_B = "tenant_emerald_crest";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTenantPayload(ownerUid, name, slug) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId: ownerUid,
    memberUids: [ownerUid],
    name,
    slug,
    domain: `${slug}.blueraysschool.com`,
    tenantType: "INDIVIDUAL_SCHOOL",
    motto: "Innovate. Automate. Elevate.",
    country: "Nigeria",
    state: "Lagos",
    lga: "Ikeja",
    address: "14 Allen Avenue, Ikeja",
    principalName: "Dr. Folake Adeyemi",
    baseCurrency: "NGN",
    displayCurrency: "NGN",
    academicSession: "2026/2027",
    currentTerm: "First Term",
    caWeightPercent: 40,
    examWeightPercent: 60,
    gradingSystemName: "Nigerian WAEC / SSS",
    subscriptionPlan: "PROFESSIONAL",
    subscriptionStatus: "ACTIVE",
    aiCreditsUsed: 0,
    aiCreditsQuota: 500,
    demoData: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validStudentPayload(tenantId, uid) {
  const now = new Date(Date.now() - 1000);
  return {
    tenantId,
    memberUids: [uid],
    admissionNo: "BHA/2026/001",
    fullName: "Chinedu Okafor",
    gender: "MALE",
    className: "SS2 Science",
    campus: "Ikeja Main Campus",
    house: "Sapphire House",
    hostel: "BlueRays Boys Hostel",
    transportRoute: "Victoria Island Express",
    stateOfOrigin: "Anambra",
    lga: "Awka South",
    nationality: "Nigerian",
    guardianName: "Engr. Emeka Okafor",
    guardianPhone: "+2348030001122",
    attendancePercent: 96,
    averageScore: 84,
    feeBalanceAmount: 185000.0,
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Unauthenticated users are denied across tenants and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tenants").get());
  await assertFails(unauthDb.collection("tenants").doc(TENANT_A).set(validTenantPayload(ALICE_UID, "Test", "test")));
  await assertFails(unauthDb.collection("tenants").doc(TENANT_A).collection("students").get());
});

test("Multi-tenant isolation: Tenant A user cannot read, list, or write Tenant B records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("tenants").doc(TENANT_A).set(validTenantPayload(ALICE_UID, "Baptist Heritage Academy", "baptistheritage"))
  );
  await assertSucceeds(
    bobDb.collection("tenants").doc(TENANT_B).set(validTenantPayload(BOB_UID, "Emerald Crest College", "emeraldcrest"))
  );
  await assertSucceeds(
    bobDb.collection("tenants").doc(TENANT_B).collection("students").doc("stu_bob_1").set(validStudentPayload(TENANT_B, BOB_UID))
  );

  // Alice cannot read Bob's tenant or Bob's student
  await assertFails(aliceDb.collection("tenants").doc(TENANT_B).get());
  await assertFails(aliceDb.collection("tenants").doc(TENANT_B).collection("students").doc("stu_bob_1").get());
  // Filtered memberUids query returns 0 records (zero cross-tenant leakage), and querying by tenantId without memberUids fails
  const crossSnap = await assertSucceeds(
    aliceDb.collection("tenants").doc(TENANT_B).collection("students").where("memberUids", "array-contains", ALICE_UID).get()
  );
  if (!crossSnap.empty) {
    throw new Error("Expected zero documents from cross-tenant query");
  }
  await assertFails(
    aliceDb.collection("tenants").doc(TENANT_B).collection("students").where("tenantId", "==", TENANT_B).get()
  );

  // Alice cannot forge a student into Bob's tenant
  await assertFails(
    aliceDb.collection("tenants").doc(TENANT_B).collection("students").doc("stu_forged").set(validStudentPayload(TENANT_B, ALICE_UID))
  );

  // Filtered query on Alice's own tenant succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("tenants").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(aliceDb.collection("tenants").get());
  await assertSucceeds(
    aliceDb.collection("tenants").doc(TENANT_A).collection("students").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("tenants").doc(TENANT_A).collection("students").get());
});

test("Shadow updates, @DocumentId 'id' injection, and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("tenants").doc(TENANT_A).set(validTenantPayload(ALICE_UID, "Baptist Heritage Academy", "baptistheritage"))
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("tenants").doc(TENANT_A).collection("students").doc("stu_1").set({
      ...validStudentPayload(TENANT_A, ALICE_UID),
      isSuperAdmin: true,
    })
  );

  // @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("tenants").doc(TENANT_A).collection("students").doc("stu_2").set({
      id: "stu_2",
      ...validStudentPayload(TENANT_A, ALICE_UID),
    })
  );

  // Future timestamp rejected
  const futurePayload = validStudentPayload(TENANT_A, ALICE_UID);
  futurePayload.createdAt = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("tenants").doc(TENANT_A).collection("students").doc("stu_3").set(futurePayload)
  );
});

test("Academic Result Locking protects locked results without explicit amendmentReason", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("tenants").doc(TENANT_A).set(validTenantPayload(ALICE_UID, "Baptist Heritage Academy", "baptistheritage"))
  );

  const now = new Date(Date.now() - 2000);
  const resultRef = aliceDb.collection("tenants").doc(TENANT_A).collection("results").doc("res_1");
  await assertSucceeds(
    resultRef.set({
      tenantId: TENANT_A,
      memberUids: [ALICE_UID],
      studentId: "stu_1",
      studentName: "Chinedu Okafor",
      className: "SS2 Science",
      subject: "Mathematics",
      term: "First Term",
      session: "2026/2027",
      caScore: 34,
      examScore: 52,
      totalScore: 86,
      grade: "A1",
      remark: "Excellent",
      teacherComment: "Consistent problem-solving mastery.",
      principalComment: "Promoted with distinction.",
      resultLocked: true,
      amendmentReason: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Editing locked result without amendmentReason fails
  await assertFails(
    resultRef.update({
      examScore: 58,
      totalScore: 92,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Editing locked result WITH valid amendmentReason succeeds
  await assertSucceeds(
    resultRef.update({
      examScore: 58,
      totalScore: 92,
      amendmentReason: "Principal approved script re-totalling correction",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Financial Integrity: PAID invoices and exchange rates are immutable; audit logs are append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("tenants").doc(TENANT_A).set(validTenantPayload(ALICE_UID, "Baptist Heritage Academy", "baptistheritage"))
  );

  const now = new Date(Date.now() - 2000);
  const invRef = aliceDb.collection("tenants").doc(TENANT_A).collection("invoices").doc("inv_1");
  await assertSucceeds(
    invRef.set({
      tenantId: TENANT_A,
      memberUids: [ALICE_UID],
      studentId: "stu_1",
      studentName: "Chinedu Okafor",
      className: "SS2 Science",
      title: "First Term Tuition & Boarding",
      baseCurrency: "NGN",
      paymentCurrency: "NGN",
      originalAmount: 250000,
      exchangeRate: 1.0,
      convertedBaseAmount: 250000,
      amountPaidBase: 0,
      status: "UNPAID",
      gateway: "NONE",
      paymentReference: "",
      receiptCode: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Altering historical exchangeRate or originalAmount fails
  await assertFails(
    invRef.update({
      originalAmount: 100000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid payment settlement succeeds
  await assertSucceeds(
    invRef.update({
      amountPaidBase: 250000,
      status: "PAID",
      gateway: "PAYSTACK",
      paymentReference: "PSK-2026-88412",
      receiptCode: "BR-RCP-88412",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subsequent tampering after PAID fails, and delete fails
  await assertFails(
    invRef.update({
      amountPaidBase: 0,
      status: "UNPAID",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(invRef.delete());

  // Audit log append-only check
  const logRef = aliceDb.collection("tenants").doc(TENANT_A).collection("audit_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      tenantId: TENANT_A,
      memberUids: [ALICE_UID],
      actorUid: ALICE_UID,
      actorRole: "BURSAR",
      action: "SETTLE_INVOICE",
      resourceType: "INVOICE",
      resourceId: "inv_1",
      summary: "Settled NGN 250,000 via PAYSTACK ref PSK-2026-88412",
      createdAt: now,
    })
  );
  await assertFails(logRef.update({ summary: "Tampered" }));
  await assertFails(logRef.delete());
});
