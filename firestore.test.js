const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_tenant";
const BOB_UID = "bob_tenant";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all tenant collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("orders").doc("o1").set({
      userId: ALICE_UID,
      orderNumber: "PTQ-1",
      orderType: "DINE_IN",
      status: "NEW",
      paymentStatus: "PAID",
      total: 1000,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-tenant isolation blocks Bob from reading or writing Alice restaurant data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").set({
      userId: ALICE_UID,
      name: "Muamba de Galinha",
      category: "Tradicionais",
      price: 9500,
      station: "MAIN",
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").update({
      price: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Kotlin-mirrored order create, partial KDS update, and ID/immutable rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_100");

  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: "PTQ-100",
      idempotencyKey: "ord_100",
      orderType: "DINE_IN",
      status: "NEW",
      paymentStatus: "PAID",
      paymentMethod: "MULTICAIXA",
      total: 12000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    orderRef.update({ status: "PREPARING", updatedAt: new Date(Date.now() - 500) })
  );

  await assertFails(
    orderRef.update({ orderNumber: "PTQ-HACKED", updatedAt: new Date(Date.now() - 500) })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_bad").set({
      id: "ord_bad",
      userId: ALICE_UID,
      orderNumber: "PTQ-101",
      orderType: "DINE_IN",
      status: "NEW",
      paymentStatus: "PAID",
      total: 500,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Audit logs and stock movements are append-only (no update/delete)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      actorName: "Owner",
      action: "CREATE_ORDER",
      entity: "ORDER",
      createdAt: now,
    })
  );
  await assertFails(logRef.update({ action: "TAMPERED" }));
  await assertFails(logRef.delete());
});
