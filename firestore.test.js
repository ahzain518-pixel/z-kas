const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_labapro_1";
const BOB_UID = "bob_labapro_2";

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

test("Unauthenticated user cannot read or write any LabaPro collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      customerName: "Intruder",
      type: "SUBSCRIPTION",
      planTier: "PRO",
      paymentMethod: "QRIS",
      amountIdr: 49000,
      status: "BERHASIL",
      encryptedNote: "E2E_V1:abc:def",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update UserProfile; cross-user and ghost-field writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Toko Maju",
      email: "alice@labapro.id",
      monthlyTargetIdr: 2000000,
      activePlan: "PRO",
      adTargetingEnabled: true,
      e2eKeyFingerprint: "AB12-CD34",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyTargetIdr: 3000000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create transactions, list subcollection, and BERHASIL transactions are terminal-locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_pending_1").set({
      userId: ALICE_UID,
      customerName: "Budi Santoso",
      type: "SUBSCRIPTION",
      planTier: "PRO",
      paymentMethod: "QRIS",
      amountIdr: 49000,
      status: "TERTUNDA",
      encryptedNote: "E2E_V1:iv:cipher",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Transition TERTUNDA -> BERHASIL succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_pending_1").update({
      status: "BERHASIL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subsequent tampering after BERHASIL must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_pending_1").update({
      status: "GAGAL",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId "id" key in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_id").set({
      id: "tx_bad_id",
      userId: ALICE_UID,
      customerName: "Bad",
      type: "SUBSCRIPTION",
      planTier: "PRO",
      paymentMethod: "QRIS",
      amountIdr: 49000,
      status: "BERHASIL",
      encryptedNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner list succeeds; cross-user list fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("Ad campaigns, analytics events, and E2E support messages enforce ownership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ad_campaigns").doc("ad_1").set({
      userId: ALICE_UID,
      name: "Promo QRIS Pro",
      segment: "UMKM",
      impressions: 10000,
      clicks: 420,
      conversions: 15,
      revenueIdr: 735000,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("analytics_events").doc("evt_1").set({
      userId: ALICE_UID,
      eventName: "checkout_QRIS",
      funnelStage: "CONVERTED",
      screenName: "Monetisasi",
      durationMs: 2400,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("support_messages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "USER",
      channel: "AI_CHATBOT",
      encryptedBody: "E2E_V1:iv:encryptedText",
      previewText: "Strategi target 2 juta",
      createdAt: ts,
    })
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("analytics_events").doc("evt_future").set({
      userId: ALICE_UID,
      eventName: "spoof",
      funnelStage: "CONVERTED",
      screenName: "Dashboard",
      durationMs: 100,
      createdAt: new Date(Date.now() + 120000),
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("support_messages").get()
  );
});

test("KasSaku ledger_entries and products enforce owner isolation, debt settling, and strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2500);

  // Unauthenticated read/write denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ledger_entries").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").get()
  );

  // Create INCOME ledger entry
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledger_entries").doc("le_inc_1").set({
      userId: ALICE_UID,
      title: "3x Kopi Susu Gula Aren",
      category: "Penjualan Harian",
      entryType: "INCOME",
      paymentMethod: "QRIS",
      amountIdr: 54000,
      costIdr: 24000,
      settled: true,
      encryptedNote: "E2E_V1:iv:cipher",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create DEBT (Kasbon) ledger entry and mark it settled
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledger_entries").doc("le_debt_1").set({
      userId: ALICE_UID,
      title: "Pak Budi (Sembako)",
      category: "Kasbon Pelanggan",
      entryType: "DEBT",
      paymentMethod: "TUNAI",
      amountIdr: 75000,
      costIdr: 0,
      settled: false,
      encryptedNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledger_entries").doc("le_debt_1").update({
      settled: true,
      paymentMethod: "QRIS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field or @DocumentId "id" key in ledger_entries
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledger_entries").doc("le_bad").set({
      id: "le_bad",
      userId: ALICE_UID,
      title: "Invalid",
      category: "Penjualan Harian",
      entryType: "INCOME",
      paymentMethod: "TUNAI",
      amountIdr: 10000,
      costIdr: 0,
      settled: true,
      encryptedNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create & update catalog product
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      userId: ALICE_UID,
      name: "Es Kopi Susu 250ml",
      category: "Minuman",
      sellPriceIdr: 18000,
      costPriceIdr: 8000,
      stockCount: 25,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      stockCount: 24,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Cross-user read & write denied on ledger_entries and products
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ledger_entries").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      stockCount: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

