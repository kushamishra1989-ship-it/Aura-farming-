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

function baseProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Alex Rivera",
    currentRank: "BRONZE",
    highestRank: "BRONZE",
    currentSeasonKey: "2026-12",
    monthlyXp: 0,
    totalCompletions: 0,
    currentStreak: 0,
    bestStreak: 0,
    lastSeasonOutcome: "NONE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function baseHabit(uid, ts) {
  return {
    userId: uid,
    title: "Deep Focus 60m",
    category: "FOCUS",
    difficulty: "CORE",
    xpValue: 25,
    accentKey: "CYAN",
    targetPerWeek: 6,
    archived: false,
    sortOrder: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID, ts)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("logs").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("seasons").get());
});

test("UserProfile: owner create, partial update, immutable guards, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID, ts))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      monthlyXp: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyXp: 250,
      currentRank: "SILVER",
      highestRank: "SILVER",
      totalCompletions: 10,
      currentStreak: 3,
      bestStreak: 3,
      lastActiveDate: "2026-12-18",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyXp: 300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Habits: create, list, update, delete, reject invalid bounds and extra id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set(baseHabit(ALICE_UID, ts))
  );

  // List matches Kotlin repository unfiltered subcollection query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      title: "Deep Focus 90m",
      xpValue: 40,
      difficulty: "ELITE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' inside write body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_2").set({
      id: "habit_2",
      ...baseHabit(ALICE_UID, ts),
    })
  );

  // Reject invalid XP bound
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_3").set({
      ...baseHabit(ALICE_UID, ts),
      xpValue: 500,
    })
  );

  // Delete allowed by owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").delete()
  );
});

test("HabitLogs: deterministic ID create, toggle update, list query, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const logId = "habit_1_2026-12-18";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc(logId).set({
      userId: ALICE_UID,
      habitId: "habit_1",
      dateKey: "2026-12-18",
      seasonKey: "2026-12",
      xpEarned: 25,
      completed: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("logs").doc(logId).get()
  );

  // Toggle completed state
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc(logId).update({
      completed: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable dateKey cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc(logId).update({
      dateKey: "2026-12-17",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Seasons: active updates allowed, terminal closed season locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("seasons").doc("2026-12").set({
      userId: ALICE_UID,
      seasonKey: "2026-12",
      startingRank: "SILVER",
      endingRank: "SILVER",
      outcome: "ACTIVE",
      xpEarned: 150,
      completions: 6,
      targetXp: 400,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Update active season
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("seasons").doc("2026-12").update({
      xpEarned: 350,
      completions: 14,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Close season with DEMOTED outcome
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("seasons").doc("2026-12").update({
      endingRank: "BRONZE",
      outcome: "DEMOTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal lock prevents modifying closed season
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("seasons").doc("2026-12").update({
      endingRank: "MYTHIC",
      outcome: "PROMOTED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
