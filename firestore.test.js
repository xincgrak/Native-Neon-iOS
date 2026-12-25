const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require("@firebase/rules-unit-testing");
const { describe, it, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "user-alice";
const BOB_UID = "user-bob";
const SAVE_ID = "primary";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function buildValidSavePayload(userId, overrides = {}) {
  const nowMinus1s = new Date(Date.now() - 1000);
  return {
    userId,
    saveVersion: 1,
    coins: 450,
    gems: 22,
    selectedWeaponId: "pulse_pistol",
    selectedPlayerSkinId: "default_cyan",
    totalKills: 120,
    totalRuns: 8,
    playerStats: {
      healthLevel: 3,
      speedLevel: 2,
      staminaRecoveryLevel: 2,
      boostLevel: 1,
      fieldMagnetLevel: 1,
      overdriveLevel: 1,
      nanoRegenLevel: 1,
      critModuleLevel: 2,
      overdriveUnlocked: false
    },
    weapons: {
      pulse_pistol: {
        unlocked: true,
        fireRateLevel: 2,
        magSizeLevel: 2,
        damageLevel: 3,
        reloadSpeedLevel: 1,
        recoilControlLevel: 1,
        bulletVelocityLevel: 1,
        equippedSkinId: "factory_steel"
      }
    },
    stages: {
      "1": {
        unlocked: true,
        completed: true,
        bestStars: 3,
        highScore: 2800
      }
    },
    challenges: {
      daily_blitz: {
        completedCount: 1,
        bestScore: 1900
      }
    },
    watchedFilmIds: ["act1_intro"],
    claimedAchievementIds: ["first_blood"],
    unlockedSkinIds: ["default_cyan", "factory_steel"],
    customRooms: [
      {
        roomId: "room_starter_1",
        name: "Vanguard Sandbox",
        themePreset: "CYBER_CYAN",
        floorPattern: "TACTICAL_GRID",
        playerSpawnCol: 8,
        playerSpawnRow: 6,
        blocks: [{ col: 3, row: 2, cols: 2, rows: 1 }],
        enemyPortals: [{ col: 1, row: 1 }],
        waveCount: 4,
        enemiesPerWave: 9,
        enemyHpScale: 1.0,
        enemySpeedScale: 1.0,
        enabledEnemies: ["GRUNT", "SWARMER"],
        mutators: [],
        updatedAtMs: 1700000000000
      }
    ],
    deviceLabel: "Pixel 9",
    createdAt: nowMinus1s,
    updatedAt: nowMinus1s,
    ...overrides
  };
}

describe("Neon Striker Cloud Save Firestore Security Rules", () => {
  before(async () => {
    const rules = fs.readFileSync("./firestore.rules", "utf8");
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: emulatorHost,
        port: emulatorPort,
        rules
      }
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

  it("allows owner to create, read, list, partial update, and delete their own cloud save", async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
    const saveRef = aliceDb.collection("users").doc(ALICE_UID).collection("cloud_saves").doc(SAVE_ID);

    // Create matching Kotlin create map (no @DocumentId id field)
    await assertSucceeds(saveRef.set(buildValidSavePayload(ALICE_UID)));

    // Single read & subcollection list
    const snap = await assertSucceeds(saveRef.get());
    assert.equal(snap.exists, true);
    assert.equal(snap.data().coins, 450);

    const listSnap = await assertSucceeds(
      aliceDb.collection("users").doc(ALICE_UID).collection("cloud_saves").get()
    );
    assert.equal(listSnap.size, 1);

    // Partial update mutable fields only (preserving immutable userId and createdAt)
    await assertSucceeds(
      saveRef.update({
        coins: 900,
        gems: 40,
        totalKills: 185,
        deviceLabel: "Galaxy S25",
        updatedAt: new Date(Date.now() - 500)
      })
    );

    const updatedSnap = await assertSucceeds(saveRef.get());
    assert.equal(updatedSnap.data().coins, 900);

    // Delete
    await assertSucceeds(saveRef.delete());
  });

  it("denies unauthenticated users from reading or writing any cloud save", async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      await ctx.firestore()
        .collection("users").doc(ALICE_UID)
        .collection("cloud_saves").doc(SAVE_ID)
        .set(buildValidSavePayload(ALICE_UID));
    });

    const anonDb = testEnv.unauthenticatedContext().firestore();
    const aliceSaveRef = anonDb.collection("users").doc(ALICE_UID).collection("cloud_saves").doc(SAVE_ID);

    await assertFails(aliceSaveRef.get());
    await assertFails(aliceSaveRef.set(buildValidSavePayload(ALICE_UID)));
    await assertFails(aliceSaveRef.update({ coins: 999, updatedAt: new Date(Date.now() - 500) }));
    await assertFails(aliceSaveRef.delete());
  });

  it("denies another authenticated user from reading, listing, creating, updating, or deleting Alice's save", async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      await ctx.firestore()
        .collection("users").doc(ALICE_UID)
        .collection("cloud_saves").doc(SAVE_ID)
        .set(buildValidSavePayload(ALICE_UID));
    });

    const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
    const aliceSaveRef = bobDb.collection("users").doc(ALICE_UID).collection("cloud_saves").doc(SAVE_ID);

    await assertFails(aliceSaveRef.get());
    await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloud_saves").get());
    await assertFails(
      bobDb.collection("users").doc(ALICE_UID).collection("cloud_saves").doc("secondary")
        .set(buildValidSavePayload(BOB_UID))
    );
    await assertFails(aliceSaveRef.update({ coins: 9999, updatedAt: new Date(Date.now() - 500) }));
    await assertFails(aliceSaveRef.delete());
  });

  it("rejects mismatched userId, ghost keys, future timestamps, negative currency, and immutable mutations", async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    const saveRef = aliceDb.collection("users").doc(ALICE_UID).collection("cloud_saves").doc(SAVE_ID);

    // Mismatched userId
    await assertFails(saveRef.set(buildValidSavePayload(BOB_UID)));

    // Ghost extra field (including accidental @DocumentId "id")
    await assertFails(saveRef.set(buildValidSavePayload(ALICE_UID, { id: SAVE_ID })));
    await assertFails(saveRef.set(buildValidSavePayload(ALICE_UID, { adminOverride: true })));

    // Negative coins
    await assertFails(saveRef.set(buildValidSavePayload(ALICE_UID, { coins: -5 })));

    // Tampered future timestamp
    await assertFails(saveRef.set(buildValidSavePayload(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) })));

    // Invalid playerStats level
    await assertFails(
      saveRef.set(
        buildValidSavePayload(ALICE_UID, {
          playerStats: {
            healthLevel: 99,
            speedLevel: 2,
            staminaRecoveryLevel: 2,
            boostLevel: 1,
            fieldMagnetLevel: 1,
            overdriveLevel: 1,
            nanoRegenLevel: 1,
            critModuleLevel: 2
          }
        })
      )
    );

    // Create valid doc first, then attempt to mutate immutable createdAt or userId
    await assertSucceeds(saveRef.set(buildValidSavePayload(ALICE_UID)));
    await assertFails(saveRef.update({ userId: BOB_UID, updatedAt: new Date(Date.now() - 500) }));
    await assertFails(
      saveRef.update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500)
      })
    );
  });

  it("denies reads and writes outside /users/{userId}/cloud_saves/{saveId}", async () => {
    const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
    await assertFails(aliceDb.collection("global_leaderboard").doc("entry1").set({ score: 5000 }));
    await assertFails(aliceDb.collection("users").doc(ALICE_UID).get());
  });
});
