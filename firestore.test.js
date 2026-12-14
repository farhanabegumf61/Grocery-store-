const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";
const ADMIN_UID = "admin_super_habib";
const ADMIN_EMAIL = "mahosanhabib894@gmail.com";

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

// --- SECURITY TESTS ---

test("Unauthenticated user: cannot read products or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("orders").get());
});

test("Customer registration: cannot set role to admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      role: "admin",
      createdAt: new Date(),
    })
  );
});

test("Customer registration: can register with customer role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@test.com",
      role: "customer",
      createdAt: new Date(),
    })
  );
});

test("Customer: cannot read another customer's order", async () => {
  // Seed Bob's order as admin
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("orders").doc("order_bob_1").set({
      orderNumber: "ORD-1001",
      customerId: BOB_UID,
      totalAmount: 450,
      orderStatus: "pending",
      paymentMethod: "cod",
      createdAt: new Date(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("orders").doc("order_bob_1").get());
});

test("Customer: can read and query own orders", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("orders").doc("order_alice_1").set({
      orderNumber: "ORD-1002",
      customerId: ALICE_UID,
      totalAmount: 850,
      orderStatus: "pending",
      paymentMethod: "cod",
      createdAt: new Date(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("orders").doc("order_alice_1").get());
  await assertSucceeds(
    aliceDb.collection("orders").where("customerId", "==", ALICE_UID).get()
  );
});

test("Customer: cannot create product (Admin only)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("products").doc("prod_1").set({
      nameEn: "Rice Miniket",
      nameBn: "মিনিকেট চাল",
      sellingPrice: 75,
      unit: "kg",
      stockQuantity: 100,
      createdAt: new Date(),
    })
  );
});

test("Admin: can create product and manage stock", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL }).firestore();
  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").set({
      nameEn: "Rice Miniket",
      nameBn: "মিনিকেট চাল",
      sellingPrice: 75,
      unit: "kg",
      stockQuantity: 100,
      createdAt: new Date(),
    })
  );
});
