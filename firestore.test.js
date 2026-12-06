const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_beatle_123";
const BOB_UID = "bob_walrus_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSessionPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    sessionName: "Official Beatles Run",
    includeOfficial: true,
    includeBbc: false,
    includeAnthology: false,
    includeLove: false,
    includeDuplicates: false,
    totalSongs: 213,
    completedComparisons: 0,
    currentChampionId: "ppm_01_i_saw_her_standing_there",
    currentChallengerId: "ppm_02_misery",
    currentStreak: 0,
    championBadgeTier: 0,
    remainingQueueIds: ["ppm_03_anna", "ppm_04_chains"],
    nowhereLandVaultSongIds: [],
    usedTriviaQuestionIds: [],
    unlockedBadgeIds: [],
    playerLevel: 0,
    highestEraGateShown: 1,
    phaseOverride: 0,
    inPlayoff: false,
    completed: false,
    songScores: {
      ppm_01_i_saw_her_standing_there: {
        rating: 1200,
        wins: 0,
        losses: 0,
        bestStreak: 0,
        championBonus: 0,
        hallOfChampions: false,
        giantSlayerWins: 0,
        earnedBadgeIds: [],
      },
    },
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: denied read, list, and write on sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("active").set(validSessionPayload(ALICE_UID))
  );
});

test("Authenticated owner: valid create, list, active gameplay update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("active");

  await assertSucceeds(ref.set(validSessionPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertSucceeds(ref.get());

  // Mirror Kotlin partial update after a vote + Nowhere Land Vault save
  await assertSucceeds(
    ref.update({
      completedComparisons: 16,
      currentChampionId: "ppm_02_misery",
      currentChallengerId: "ppm_03_anna",
      currentStreak: 1,
      championBadgeTier: 0,
      remainingQueueIds: ["ppm_04_chains"],
      nowhereLandVaultSongIds: ["ppm_01_i_saw_her_standing_there"],
      usedTriviaQuestionIds: ["trivia_01"],
      unlockedBadgeIds: ["badge_helter_skelter", "badge_maxwells_silver_hammer", "badge_hello_goodbye"],
      playerLevel: 1,
      highestEraGateShown: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Security bounds: reject >4 Nowhere Land Vault slots, ghost fields, @DocumentId id key, future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("sessions");

  // > 4 Nowhere Land Vault slots must fail
  await assertFails(
    col.doc("bad_vault").set(
      validSessionPayload(ALICE_UID, {
        nowhereLandVaultSongIds: ["s1", "s2", "s3", "s4", "s5"],
      })
    )
  );

  // Extra @DocumentId 'id' or ghost field must fail
  await assertFails(
    col.doc("bad_id_field").set(
      validSessionPayload(ALICE_UID, {
        id: "bad_id_field",
      })
    )
  );
  await assertFails(
    col.doc("bad_ghost").set(
      validSessionPayload(ALICE_UID, {
        isAdmin: true,
      })
    )
  );

  // Tampered future timestamp must fail
  await assertFails(
    col.doc("bad_time").set(
      validSessionPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );
});

test("Immutability & Terminal Lock: createdAt immutable and completed sessions lock scores", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("run_1");

  await assertSucceeds(ref.set(validSessionPayload(ALICE_UID)));

  // Reject mutating immutable createdAt
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mark session completed
  await assertSucceeds(
    ref.update({
      completed: true,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Once completed, cosmetic phaseOverride update is allowed
  await assertSucceeds(
    ref.update({
      phaseOverride: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Once completed, mutating scores or reverting completed is forbidden
  await assertFails(
    ref.update({
      completed: false,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    ref.update({
      completedComparisons: 999,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's sessions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("sessions").doc("active").set(validSessionPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRef = aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("active");

  await assertFails(bobRef.get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").get());
  await assertFails(bobRef.update({ sessionName: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobRef.delete());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("spoof").set(validSessionPayload(BOB_UID))
  );
});
