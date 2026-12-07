const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CHARLIE_UID = "charlie_uid_003";
const FAMILY_ID = "family_minh_001";
const INVITE_CODE = "GD8492";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

async function seedFamilyWithAlice(db) {
  const ts = pastDate(10000);
  const batch = db.batch();
  batch.set(db.collection("families").doc(FAMILY_ID), {
    ownerId: ALICE_UID,
    name: "Gia đình An & Bình",
    inviteCode: INVITE_CODE,
    monthlyBudget: 20000000,
    memberUids: [ALICE_UID],
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(db.collection("familyInvites").doc(INVITE_CODE), {
    familyId: FAMILY_ID,
    familyName: "Gia đình An & Bình",
    ownerId: ALICE_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(db.collection("families").doc(FAMILY_ID).collection("members").doc(ALICE_UID), {
    userId: ALICE_UID,
    familyId: FAMILY_ID,
    displayName: "Nguyễn An",
    role: "OWNER",
    memberUids: [ALICE_UID],
    createdAt: ts,
    updatedAt: ts,
  });
  return batch.commit();
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("families").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("familyInvites").doc(INVITE_CODE).get());
  await assertFails(
    unauthDb.collection("families").doc(FAMILY_ID).set({
      ownerId: ALICE_UID,
      name: "Fake",
      inviteCode: INVITE_CODE,
      monthlyBudget: 1000000,
      memberUids: [ALICE_UID],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles enforce owner-only PII isolation and strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Nguyễn An",
      email: "an@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeFamilyId: FAMILY_ID,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate(500) }));

  // Ghost field & future timestamp blocked
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bình",
      isAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bình",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});

test("Family creation batch succeeds atomically; spoofed invite fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(seedFamilyWithAlice(aliceDb));

  // Unfiltered family list fails; filtered list succeeds
  await assertFails(aliceDb.collection("families").get());
  await assertSucceeds(aliceDb.collection("families").where("memberUids", "array-contains", ALICE_UID).get());

  // Non-member cannot read Alice's family
  await assertFails(bobDb.collection("families").doc(FAMILY_ID).get());

  // Spoofed invite without owning family fails
  await assertFails(
    bobDb.collection("familyInvites").doc("ZZ9999").set({
      familyId: FAMILY_ID,
      familyName: "Hijack",
      ownerId: BOB_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Listing familyInvites is strictly forbidden
  await assertFails(bobDb.collection("familyInvites").get());
});

test("Member can join via invite code atomically, cannot escalate role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(seedFamilyWithAlice(aliceDb));

  // Bob looks up invite by exact code
  await assertSucceeds(bobDb.collection("familyInvites").doc(INVITE_CODE).get());

  // Bob cannot escalate to OWNER when joining
  const badBatch = bobDb.batch();
  badBatch.update(bobDb.collection("families").doc(FAMILY_ID), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: pastDate(2000),
  });
  badBatch.set(bobDb.collection("families").doc(FAMILY_ID).collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    familyId: FAMILY_ID,
    displayName: "Trần Bình",
    role: "OWNER",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  });
  await assertFails(badBatch.commit());

  // Valid join batch with role = MEMBER succeeds
  const goodBatch = bobDb.batch();
  goodBatch.update(bobDb.collection("families").doc(FAMILY_ID), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: pastDate(1000),
  });
  goodBatch.set(bobDb.collection("families").doc(FAMILY_ID).collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    familyId: FAMILY_ID,
    displayName: "Trần Bình",
    role: "MEMBER",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(goodBatch.commit());

  // Charlie still cannot read the family
  await assertFails(charlieDb.collection("families").doc(FAMILY_ID).get());
});

test("Category budgets and expenses enforce membership, schema bounds, and author/owner edit rights", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(seedFamilyWithAlice(aliceDb));

  // Bob joins
  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("families").doc(FAMILY_ID), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: pastDate(3000),
  });
  joinBatch.set(bobDb.collection("families").doc(FAMILY_ID).collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    familyId: FAMILY_ID,
    displayName: "Trần Bình",
    role: "MEMBER",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: pastDate(3000),
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(joinBatch.commit());

  // Alice creates a CategoryBudget
  const ts = pastDate(2000);
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("categoryBudgets").doc("FOOD").set({
      familyId: FAMILY_ID,
      ownerId: ALICE_UID,
      category: "FOOD",
      limitAmount: 6000000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Both Alice and Bob can list categoryBudgets using memberUids filter
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("categoryBudgets")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  // Unfiltered query fails
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("categoryBudgets").get()
  );

  // Bob creates an expense (no @DocumentId `id` field, optional `note` omitted)
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_1").set({
      familyId: FAMILY_ID,
      userId: BOB_UID,
      memberName: "Trần Bình",
      type: "EXPENSE",
      amount: 250000,
      category: "FOOD",
      title: "Đi siêu thị tối",
      spentAtMillis: Date.now() - 10000,
      monthKey: "2026-12",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject extra `id` field or negative amount or mismatched category/type
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_bad_id").set({
      id: "exp_bad_id",
      familyId: FAMILY_ID,
      userId: BOB_UID,
      memberName: "Trần Bình",
      type: "EXPENSE",
      amount: 100000,
      category: "FOOD",
      title: "Extra id",
      spentAtMillis: Date.now(),
      monthKey: "2026-12",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_bad_cat").set({
      familyId: FAMILY_ID,
      userId: BOB_UID,
      memberName: "Trần Bình",
      type: "INCOME",
      amount: 100000,
      category: "FOOD",
      title: "Wrong type/cat",
      spentAtMillis: Date.now(),
      monthKey: "2026-12",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list query succeeds; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("expenses")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    aliceDb.collection("families").doc(FAMILY_ID).collection("expenses").get()
  );

  // Bob updates his own expense (partial update)
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_1").update({
      amount: 280000,
      title: "Đi siêu thị và mua sữa",
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_1").update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Charlie cannot read Alice/Bob's expense or query Alice's memberUids
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("expenses")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_1").get()
  );
  const charlieSnap = await assertSucceeds(
    charlieDb.collection("families").doc(FAMILY_ID).collection("expenses")
      .where("memberUids", "array-contains", CHARLIE_UID)
      .get()
  );
  if (charlieSnap.docs.length !== 0) {
    throw new Error("Expected 0 docs for Charlie");
  }

  // Alice (family owner) can delete Bob's expense
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("expenses").doc("exp_1").delete()
  );
});
