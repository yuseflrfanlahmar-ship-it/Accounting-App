const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any workspace data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("customers").doc("cu_1").set({
      name: "Test",
      openingBalance: 0,
      sampleData: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can CRUD settings, customers, products, invoices, vouchers, and journal entries", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);
  const root = db.collection("users").doc(ALICE_UID);

  // Settings
  await assertSucceeds(
    root.collection("settings").doc("profile").set({
      companyName: "شركة المحاسب الذكي",
      currency: "ر.س",
      taxRate: 15,
      adminUsername: "مدير",
      adminPasswordHash: "a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3",
      requireAppPin: false,
      phone: "",
      address: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Customer create + partial update
  await assertSucceeds(
    root.collection("customers").doc("cu_1").set({
      name: "مؤسسة الأفق",
      phone: "0501234567",
      email: "",
      address: "الرياض",
      openingBalance: 500,
      notes: "",
      sampleData: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    root.collection("customers").doc("cu_1").update({
      name: "مؤسسة الأفق المحدثة",
      updatedAt: now,
    })
  );
  await assertSucceeds(root.collection("customers").get());

  // Product
  await assertSucceeds(
    root.collection("products").doc("pr_1").set({
      name: "حاسوب محمول",
      sku: "SKU-1",
      category: "تقنية",
      unit: "جهاز",
      buyPrice: 2000,
      sellPrice: 2800,
      stockQty: 10,
      minStock: 2,
      sampleData: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Invoice
  await assertSucceeds(
    root.collection("invoices").doc("inv_1").set({
      invoiceNumber: "SAL-1001",
      invoiceType: "SALE",
      partyId: "cu_1",
      partyName: "مؤسسة الأفق",
      paymentMethod: "CASH",
      status: "PAID",
      subtotal: 2800,
      discount: 0,
      taxAmount: 420,
      totalAmount: 3220,
      paidAmount: 3220,
      items: [{ productId: "pr_1", productName: "حاسوب محمول", qty: 1, unitPrice: 2800, total: 2800 }],
      notes: "",
      dateMillis: Date.now(),
      sampleData: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Journal entry
  await assertSucceeds(
    root.collection("journalEntries").doc("je_1").set({
      entryNumber: "JE-1001",
      description: "إثبات مبيعات",
      debitAccount: "الصندوق",
      creditAccount: "إيرادات المبيعات",
      amount: 3220,
      reference: "SAL-1001",
      dateMillis: Date.now(),
      sampleData: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user access and invalid payloads are strictly rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("customers").doc("cu_bob").set({
      name: "عميل بوب",
      openingBalance: 100,
      sampleData: false,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("customers").doc("cu_bob").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("customers").get());

  // Reject ghost 'id' field and future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cu_bad").set({
      id: "cu_bad",
      name: "غير صالح",
      openingBalance: 0,
      sampleData: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cu_future").set({
      name: "تاريخ مستقبلي",
      openingBalance: 0,
      sampleData: false,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});
