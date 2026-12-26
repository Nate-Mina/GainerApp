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

function validSummaryPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Athlete",
    mode: "BULK",
    weightCount: 12,
    workoutSetCount: 48,
    foodLogCount: 30,
    groceryCount: 24,
    activityCount: 7,
    snapshotVersion: 1,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validBackupPayload(uid, bucket, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    bucket,
    recordsJson: JSON.stringify({ items: [{ dateIso: "2026-12-25", weightLbs: 118.4 }] }),
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

test("Unauthenticated user cannot read or write user summary or backups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validSummaryPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backups")
      .doc("weights")
      .set(validBackupPayload(ALICE_UID, "weights"))
  );
});

test("Authenticated owner can create, read, update, and delete summary and backup buckets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(userRef.set(validSummaryPayload(ALICE_UID)));
  await assertSucceeds(userRef.get());

  // Partial update mirroring CloudSyncRepository (omits userId & createdAt)
  await assertSucceeds(
    userRef.update({
      displayName: "Alex",
      mode: "CUT",
      weightCount: 15,
      workoutSetCount: 60,
      foodLogCount: 40,
      groceryCount: 25,
      activityCount: 9,
      snapshotVersion: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Backup buckets
  const weightsRef = userRef.collection("backups").doc("weights");
  await assertSucceeds(weightsRef.set(validBackupPayload(ALICE_UID, "weights")));
  await assertSucceeds(
    weightsRef.update({
      recordsJson: JSON.stringify({ items: [{ dateIso: "2026-12-26", weightLbs: 119.0 }] }),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subcollection list (empty or populated) succeeds for owner
  await assertSucceeds(userRef.collection("backups").get());

  // Cleanup delete allowed for owner
  await assertSucceeds(weightsRef.delete());
  await assertSucceeds(userRef.delete());
});

test("Cross-user isolation blocks reading, listing, writing, or deleting another user's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validSummaryPayload(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("backups")
      .doc("weights")
      .set(validBackupPayload(BOB_UID, "weights"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      mode: "CUT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("backups").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("backups").doc("weights").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("backups").doc("weights").delete()
  );
});

test("Rejects immutable field mutation, ghost fields, future timestamps, and invalid bucket IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(validSummaryPayload(ALICE_UID)));

  // Immutable createdAt mutation on summary update
  await assertFails(
    userRef.update({
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable userId spoofing on summary update
  await assertFails(
    userRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .set(validSummaryPayload(BOB_UID, { isAdmin: true }))
  );

  // Ghost field on owner summary update
  await assertFails(
    userRef.update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid mode enum
  await assertFails(
    userRef.update({
      mode: "RECOMP",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp
  await assertFails(
    userRef.update({
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Invalid backup bucket ID and bucket mismatch
  await assertFails(
    userRef
      .collection("backups")
      .doc("arbitrary")
      .set(validBackupPayload(ALICE_UID, "arbitrary"))
  );
  await assertFails(
    userRef
      .collection("backups")
      .doc("sets")
      .set(validBackupPayload(ALICE_UID, "weights"))
  );

  // Valid create then immutable bucket mutation attempt
  const setsRef = userRef.collection("backups").doc("sets");
  await assertSucceeds(setsRef.set(validBackupPayload(ALICE_UID, "sets")));
  await assertFails(
    setsRef.update({
      bucket: "nutrition",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects invalid doc IDs and unmodeled collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bad.id!").get()
  );
  await assertFails(
    aliceDb.collection("secret_admin").doc("config").get()
  );
});
