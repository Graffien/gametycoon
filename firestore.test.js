const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dev_123";
const BOB_UID = "bob_rival_456";
const VALID_CHECKSUM_A = "0123456789abcdef0123456789abcdef";
const VALID_CHECKSUM_B = "fedcba9876543210fedcba9876543210";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleCareerMap() {
  return {
    foundedYear: 1984,
    lastMonthNet: 0,
    expoAttendedYear: 0,
    awardsHeldYear: 0,
    unlockedResearchIds: ["res_8bit_sprites"],
    licensedPlatformIds: ["plat_homepc_dos"],
    rooms: [{ type: "DEV_FLOOR", unlocked: true, level: 1, perkIds: [] }],
    staff: [{ id: "founder", name: "Alex Pixel", autoTask: "NONE" }],
    customEngines: [],
    releasedGames: [],
    customConsoles: [],
    trophies: [],
    unlockedTopics: ["Fantasy", "Space", "Racing", "Mystery"],
    studioPrestige: 0,
    tutorialStep: 0,
    tutorialCompleted: false,
    completedContractsCount: 0,
    lastRandomEventWeek: 0,
    availableContracts: [],
    discoveredSynergies: {},
    newsFeed: [],
    decorTheme: "COZY_WALNUT",
    unlockedDecorThemes: ["COZY_WALNUT"],
    placedFurniture: [],
    rivalStudios: [],
    rivalGames: [],
    creditScore: 720,
    communityLaunchBoostPct: 0,
    streamsHostedCount: 0,
    lastStreamWeek: 0,
    activeLoans: [],
    ventureInvestments: [],
    fanFeedbackInbox: [],
    highestUnlockedStage: 0,
    autoReassignStaff: false,
    floorPalette: "COZY_WALNUT",
    dailyMissionDateKey: "2026-12-23",
    dailyMissionStreak: 0,
    lastStreakDateKey: "",
    streakBonusClaimedToday: false,
    dailyMissions: [],
    activeProject: { id: "proj_1", title: "Test" },
    activeTrend: { id: "tr_1" },
    activeContract: { id: "ctr_1" },
  };
}

function validSaveSlotSummary(
  uid,
  slotIndex = 1,
  created = new Date(Date.now() - 10000),
  overrides = {}
) {
  return {
    userId: uid,
    slotIndex,
    studioName: "Amber Forge Games",
    founderName: "Alex Pixel",
    currentYear: 1984,
    currentMonth: 1,
    currentWeek: 1,
    cash: 75000,
    fans: 250,
    fanLoyalty: 60,
    researchPoints: 20,
    gamesReleased: 0,
    trophiesCount: 0,
    studioTier: 1,
    saveVersion: 2,
    tryKurus: 25000000,
    usdCents: 7500000,
    stateChecksum: VALID_CHECKSUM_A,
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

function validSaveSlotPayloadDoc(
  uid,
  slotIndex = 1,
  created = new Date(Date.now() - 10000),
  overrides = {}
) {
  return {
    userId: uid,
    slotIndex,
    saveVersion: 2,
    stateChecksum: VALID_CHECKSUM_A,
    careerMap: sampleCareerMap(),
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

function validHallOfFamePayload(
  uid,
  genre = "RPG",
  reviewScore = 9.25,
  unitsSold = 125000,
  created = new Date(Date.now() - 10000),
  overrides = {}
) {
  return {
    userId: uid,
    studioName: "Amber Forge Games",
    gameTitle: "Chrono Forge",
    genre,
    topic: "Fantasy",
    reviewScore,
    unitsSold,
    releaseYear: 1986,
    awardTitle: "Game of the Year 1986",
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

async function createSlotAtomically(db, uid, slotIndex = 1, created = new Date(Date.now() - 10000), summaryOverrides = {}, payloadOverrides = {}) {
  const slotId = `slot_${slotIndex}`;
  const slotRef = db.collection("users").doc(uid).collection("saveSlots").doc(slotId);
  const payloadRef = db.collection("users").doc(uid).collection("saveSlotPayloads").doc(slotId);
  const batch = db.batch();
  batch.set(slotRef, validSaveSlotSummary(uid, slotIndex, created, summaryOverrides));
  batch.set(payloadRef, validSaveSlotPayloadDoc(uid, slotIndex, created, payloadOverrides));
  await batch.commit();
  return { slotRef, payloadRef };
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

test("Zero-Trust Default Deny: unauthenticated and arbitrary/unknown paths are strictly denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saveSlots").limit(3).get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saveSlotPayloads").doc("slot_1").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("hallOfFame").limit(10).get()
  );
  // Unknown root and user subcollection paths denied even for signed-in owner
  await assertFails(aliceDb.collection("admin").doc("config").get());
  await assertFails(aliceDb.collection("admin").doc("config").set({ role: "admin" }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("shadowWallet").doc("cash").set({ amount: 999999 })
  );
});

test("Atomic Batch Coupling & Legacy Bloat Guard: uncoupled creates and saveSlots.careerMap injection fail; atomic batch & legacy cleanup succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const slotsCol = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots");
  const payloadsCol = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlotPayloads");

  // Uncoupled standalone summary create rejected (requires paired saveSlotPayloads doc)
  await assertFails(slotsCol.doc("slot_1").set(validSaveSlotSummary(ALICE_UID, 1)));

  // Uncoupled standalone payload create rejected (requires paired saveSlots doc)
  await assertFails(payloadsCol.doc("slot_1").set(validSaveSlotPayloadDoc(ALICE_UID, 1)));

  // Injecting legacy careerMap bloat into saveSlots on atomic create rejected
  const bloatBatch = aliceDb.batch();
  bloatBatch.set(slotsCol.doc("slot_1"), {
    ...validSaveSlotSummary(ALICE_UID, 1),
    careerMap: sampleCareerMap(),
  });
  bloatBatch.set(payloadsCol.doc("slot_1"), validSaveSlotPayloadDoc(ALICE_UID, 1));
  await assertFails(bloatBatch.commit());

  // Valid atomic WriteBatch create succeeds
  await assertSucceeds(createSlotAtomically(aliceDb, ALICE_UID, 1));

  // Injecting careerMap into saveSlots on update rejected
  await assertFails(
    slotsCol.doc("slot_1").update({
      careerMap: sampleCareerMap(),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Legacy migration cleanup: pre-v5 slot_2 seeded with careerMap can be cleaned via full summary replace without careerMap
  const t0 = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saveSlots")
      .doc("slot_2")
      .set({
        ...validSaveSlotSummary(ALICE_UID, 2, t0),
        careerMap: sampleCareerMap(),
      });
  });

  const migrateBatch = aliceDb.batch();
  migrateBatch.set(
    slotsCol.doc("slot_2"),
    validSaveSlotSummary(ALICE_UID, 2, t0, {
      currentWeek: 2,
      updatedAt: new Date(Date.now() - 1000),
      stateChecksum: VALID_CHECKSUM_B,
    })
  );
  migrateBatch.set(
    payloadsCol.doc("slot_2"),
    validSaveSlotPayloadDoc(ALICE_UID, 2, new Date(Date.now() - 1000), {
      stateChecksum: VALID_CHECKSUM_B,
    })
  );
  await assertSucceeds(migrateBatch.commit());
});

test("SaveSlots Queries & Strict ID/Schema Validation: ordered limit<=3 succeeds; unbounded/over-limit/mismatched IDs/bad checksum fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const slotsCol = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots");
  const payloadsCol = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlotPayloads");

  await assertSucceeds(createSlotAtomically(aliceDb, ALICE_UID, 1));

  // Ordered & bounded slot query (matching CloudSaveRepository.observeSaveSlots) succeeds
  await assertSucceeds(slotsCol.orderBy("slotIndex", "asc").limit(3).get());

  // Unbounded or over-limit list queries denied
  await assertFails(slotsCol.get());
  await assertFails(slotsCol.limit(4).get());

  // Mismatched doc ID vs slotIndex rejected
  const mismatchBatch = aliceDb.batch();
  mismatchBatch.set(slotsCol.doc("slot_2"), validSaveSlotSummary(ALICE_UID, 1));
  mismatchBatch.set(payloadsCol.doc("slot_2"), validSaveSlotPayloadDoc(ALICE_UID, 1));
  await assertFails(mismatchBatch.commit());

  // Arbitrary doc ID outside slot_1..slot_3 rejected
  const arbBatch = aliceDb.batch();
  arbBatch.set(slotsCol.doc("slot_9"), validSaveSlotSummary(ALICE_UID, 9));
  arbBatch.set(payloadsCol.doc("slot_9"), validSaveSlotPayloadDoc(ALICE_UID, 9));
  await assertFails(arbBatch.commit());

  // Extra @DocumentId 'id' field rejected
  const extraIdBatch = aliceDb.batch();
  extraIdBatch.set(slotsCol.doc("slot_2"), { ...validSaveSlotSummary(ALICE_UID, 2), id: "slot_2" });
  extraIdBatch.set(payloadsCol.doc("slot_2"), validSaveSlotPayloadDoc(ALICE_UID, 2));
  await assertFails(extraIdBatch.commit());

  // Invalid stateChecksum (non-hex or wrong length) rejected
  const badCsBatch = aliceDb.batch();
  badCsBatch.set(slotsCol.doc("slot_2"), validSaveSlotSummary(ALICE_UID, 2, new Date(Date.now() - 5000), { stateChecksum: "not-a-valid-32-hex-checksum!!" }));
  badCsBatch.set(payloadsCol.doc("slot_2"), validSaveSlotPayloadDoc(ALICE_UID, 2));
  await assertFails(badCsBatch.commit());

  // Oversized studioName (>40 chars) rejected
  const bigNameBatch = aliceDb.batch();
  bigNameBatch.set(slotsCol.doc("slot_3"), validSaveSlotSummary(ALICE_UID, 3, new Date(Date.now() - 5000), { studioName: "A".repeat(45) }));
  bigNameBatch.set(payloadsCol.doc("slot_3"), validSaveSlotPayloadDoc(ALICE_UID, 3));
  await assertFails(bigNameBatch.commit());
});

test("Anti-Save-Scum, Anti-Stat-Inflation & Monotonic Timestamps on saveSlots updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t0 = new Date(Date.now() - 10000);
  const t1 = new Date(Date.now() - 5000);
  const t2 = new Date(Date.now() - 2000);
  const { slotRef } = await createSlotAtomically(aliceDb, ALICE_UID, 1, t0);

  // Legitimate monotonic progression update succeeds
  await assertSucceeds(
    slotRef.update({
      currentYear: 1986,
      currentMonth: 6,
      currentWeek: 3,
      cash: 250000,
      fans: 12000,
      researchPoints: 180,
      gamesReleased: 2,
      trophiesCount: 1,
      studioTier: 2,
      tryKurus: 45000000,
      usdCents: 25000000,
      stateChecksum: VALID_CHECKSUM_B,
      updatedAt: t1,
    })
  );

  // Attack 1: Save-scum time rollback (1986/6/3 -> 1985/2/1) denied
  await assertFails(
    slotRef.update({
      currentYear: 1985,
      currentMonth: 2,
      currentWeek: 1,
      updatedAt: t2,
    })
  );

  // Attack 2: Cash inflation (+$600M in a single sync exceeds $500M cap) denied
  await assertFails(
    slotRef.update({
      cash: 600250001,
      updatedAt: t2,
    })
  );

  // Attack 3: Research points inflation (+60,000 RP exceeds 50,000 cap) denied
  await assertFails(
    slotRef.update({
      researchPoints: 60181,
      updatedAt: t2,
    })
  );

  // Attack 4: Fans inflation (+6M fans exceeds 5M cap) denied
  await assertFails(
    slotRef.update({
      fans: 6012001,
      updatedAt: t2,
    })
  );

  // Attack 5: Tier skip (tier 2 -> tier 4 in one write) denied
  await assertFails(
    slotRef.update({
      studioTier: 4,
      updatedAt: t2,
    })
  );

  // Attack 6: Decrementing gamesReleased denied
  await assertFails(
    slotRef.update({
      gamesReleased: 1,
      updatedAt: t2,
    })
  );

  // Attack 7: TRY kurus inflation (+600B kurus exceeds 500B cap) denied
  await assertFails(
    slotRef.update({
      tryKurus: 645000000000,
      updatedAt: t2,
    })
  );

  // Attack 8: USD cents inflation (+60B cents exceeds 50B cap) denied
  await assertFails(
    slotRef.update({
      usdCents: 60025000001,
      updatedAt: t2,
    })
  );

  // Attack 9: Timestamp rollback (updatedAt < existing.updatedAt) denied
  await assertFails(
    slotRef.update({
      currentWeek: 4,
      updatedAt: t0,
    })
  );

  // Attack 10: Future timestamp tampering denied
  await assertFails(
    slotRef.update({
      currentWeek: 4,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Attack 11: Immutable field mutation (slotIndex, createdAt) & ghost field denied
  await assertFails(slotRef.update({ slotIndex: 2, updatedAt: t2 }));
  await assertFails(slotRef.update({ createdAt: t2, updatedAt: t2 }));
  await assertFails(slotRef.update({ isAdmin: true, updatedAt: t2 }));

  // Legitimate Action Branch 2: Clean Day-1 Fresh Career Reset in existing slot succeeds
  await assertSucceeds(
    slotRef.update({
      studioName: "New Horizon Games",
      founderName: "Deniz Kaya",
      currentYear: 1984,
      currentMonth: 1,
      currentWeek: 1,
      cash: 75000,
      fans: 250,
      fanLoyalty: 60,
      researchPoints: 20,
      gamesReleased: 0,
      trophiesCount: 0,
      studioTier: 1,
      tryKurus: 25000000,
      usdCents: 7500000,
      stateChecksum: VALID_CHECKSUM_A,
      updatedAt: t2,
    })
  );
});

test("SaveSlotPayloads: point-read get succeeds, bulk list forbidden, careerMap poisoning & timestamp rollback rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payloadsCol = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlotPayloads");
  const t0 = new Date(Date.now() - 10000);
  const t1 = new Date(Date.now() - 4000);
  const t2 = new Date(Date.now() - 1000);
  const { payloadRef } = await createSlotAtomically(aliceDb, ALICE_UID, 1, t0);

  // Single point-read get() succeeds
  await assertSucceeds(payloadRef.get());

  // Bulk list strictly forbidden even for owner
  await assertFails(payloadsCol.limit(3).get());
  await assertFails(payloadsCol.get());

  // Valid update with nested economy map and new checksum succeeds
  const v2Map = {
    ...sampleCareerMap(),
    studioPrestige: 24,
    economy: {
      saveVersion: 2,
      tryKurus: 34250000,
      usdCents: 8120000,
      fxRateKurusPerUsd: 3250,
      fxDeltaBps: 45,
      officeStage: "BODRUM_OGRENCI",
      supporterCosmeticIds: [],
    },
  };
  await assertSucceeds(
    payloadRef.update({
      saveVersion: 2,
      stateChecksum: VALID_CHECKSUM_B,
      careerMap: v2Map,
      updatedAt: t1,
    })
  );

  // Attack 1: Oversized staff array (41 > 40) rejected
  const poisonedStaff = {
    ...sampleCareerMap(),
    staff: Array.from({ length: 41 }, (_, i) => ({ id: `s_${i}`, name: `Dev ${i}` })),
  };
  await assertFails(payloadRef.update({ careerMap: poisonedStaff, updatedAt: t2 }));

  // Attack 2: Oversized rooms array (17 > 16) rejected
  const poisonedRooms = {
    ...sampleCareerMap(),
    rooms: Array.from({ length: 17 }, (_, i) => ({ type: `R_${i}`, level: 1 })),
  };
  await assertFails(payloadRef.update({ careerMap: poisonedRooms, updatedAt: t2 }));

  // Attack 3: Negative studioPrestige rejected
  await assertFails(
    payloadRef.update({
      careerMap: { ...sampleCareerMap(), studioPrestige: -5 },
      updatedAt: t2,
    })
  );

  // Attack 4: Out-of-range creditScore (< 300 or > 900) rejected
  await assertFails(
    payloadRef.update({
      careerMap: { ...sampleCareerMap(), creditScore: 999 },
      updatedAt: t2,
    })
  );
  await assertFails(
    payloadRef.update({
      careerMap: { ...sampleCareerMap(), creditScore: 100 },
      updatedAt: t2,
    })
  );

  // Attack 5: Timestamp rollback (t0 < t1) rejected
  await assertFails(payloadRef.update({ careerMap: sampleCareerMap(), updatedAt: t0 }));

  // Attack 6: Out-of-range saveVersion rejected
  await assertFails(payloadRef.update({ saveVersion: 150, updatedAt: t2 }));
});

test("Atomic WriteBatch: saveSlots + saveSlotPayloads + hallOfFame create, update, and dual-delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const slotRef = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1");
  const payloadRef = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlotPayloads").doc("slot_1");
  const hofRef = aliceDb.collection("users").doc(ALICE_UID).collection("hallOfFame").doc("hof_1986_game_1");

  const t0 = new Date(Date.now() - 8000);
  const t1 = new Date(Date.now() - 2000);

  const createBatch = aliceDb.batch();
  createBatch.set(slotRef, validSaveSlotSummary(ALICE_UID, 1, t0));
  createBatch.set(payloadRef, validSaveSlotPayloadDoc(ALICE_UID, 1, t0));
  const initialHof = validHallOfFamePayload(ALICE_UID, "RPG", 9.1, 150000, t0);
  delete initialHof.awardTitle;
  createBatch.set(hofRef, initialHof);
  await assertSucceeds(createBatch.commit());

  // Atomic Golden Cartridge update batch (sets awardTitle once when previously absent)
  const updateBatch = aliceDb.batch();
  updateBatch.update(slotRef, {
    trophiesCount: 1,
    stateChecksum: VALID_CHECKSUM_B,
    updatedAt: t1,
  });
  updateBatch.update(payloadRef, {
    careerMap: { ...sampleCareerMap(), studioPrestige: 15 },
    stateChecksum: VALID_CHECKSUM_B,
    updatedAt: t1,
  });
  updateBatch.update(hofRef, {
    unitsSold: 220000,
    awardTitle: "Game of the Year 1986",
    updatedAt: t1,
  });
  await assertSucceeds(updateBatch.commit());

  // Atomic dual-delete batch cleans up both summary and payload
  const deleteBatch = aliceDb.batch();
  deleteBatch.delete(slotRef);
  deleteBatch.delete(payloadRef);
  await assertSucceeds(deleteBatch.commit());
});

test("Hall of Fame: paginated queries, 13-genre allowlist, monotonic unitsSold & immutable awardTitle", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const hofCol = aliceDb.collection("users").doc(ALICE_UID).collection("hallOfFame");
  const t0 = new Date(Date.now() - 10000);
  const t1 = new Date(Date.now() - 5000);
  const t2 = new Date(Date.now() - 2000);

  const recRef = hofCol.doc("hof_1986_1");
  const noAward = validHallOfFamePayload(ALICE_UID, "RPG", 9.25, 125000, t0);
  delete noAward.awardTitle;
  await assertSucceeds(recRef.set(noAward));

  // Expanded v2 genres allowed
  const newGenres = ["Tabletop", "Hyper-Casual", "Esports", "Horror", "Open World RP"];
  for (let i = 0; i < newGenres.length; i++) {
    await assertSucceeds(
      hofCol.doc(`hof_2026_new_${i}`).set(validHallOfFamePayload(ALICE_UID, newGenres[i], 8.9, 140000, t0))
    );
  }

  // Invalid genre rejected
  await assertFails(
    hofCol.doc("hof_1986_bad").set(validHallOfFamePayload(ALICE_UID, "UnknownGenre", 8.0, 50000, t0))
  );

  // Bounded paginated & genre-filtered queries succeed (limit <= 20)
  await assertSucceeds(
    hofCol.orderBy("reviewScore", "desc").orderBy("unitsSold", "desc").limit(10).get()
  );
  await assertSucceeds(
    hofCol
      .where("genre", "==", "RPG")
      .orderBy("reviewScore", "desc")
      .orderBy("unitsSold", "desc")
      .limit(20)
      .get()
  );

  // Unbounded or over-limit (>20) queries rejected
  await assertFails(hofCol.get());
  await assertFails(hofCol.limit(21).get());

  // Monotonic unitsSold increase + initial awardTitle assignment succeeds
  await assertSucceeds(
    recRef.update({
      unitsSold: 250000,
      awardTitle: "Game of the Year 1986",
      updatedAt: t1,
    })
  );

  // Attack 1: Overwriting an already-set awardTitle denied
  await assertFails(
    recRef.update({
      awardTitle: "Fake Lifetime Achievement",
      updatedAt: t2,
    })
  );

  // Attack 2: Decrementing unitsSold denied
  await assertFails(
    recRef.update({
      unitsSold: 100000,
      updatedAt: t2,
    })
  );

  // Attack 3: Inflating unitsSold by +60M in one update (>50M cap) denied
  await assertFails(
    recRef.update({
      unitsSold: 60250001,
      updatedAt: t2,
    })
  );

  // Attack 4: Tampering reviewScore on update denied
  await assertFails(
    recRef.update({
      reviewScore: 10,
      updatedAt: t2,
    })
  );

  // Attack 5: Timestamp rollback (t0 < t1) denied
  await assertFails(
    recRef.update({
      unitsSold: 260000,
      updatedAt: t0,
    })
  );
});

test("Cross-User Isolation: Bob cannot read, list, create, update, or delete Alice's data in any collection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await createSlotAtomically(aliceDb, ALICE_UID, 1);
  await aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("hallOfFame")
    .doc("hof_1986_1")
    .set(validHallOfFamePayload(ALICE_UID, "RPG", 9.25, 125000));

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceSlot = bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1");
  const alicePayload = bobDb.collection("users").doc(ALICE_UID).collection("saveSlotPayloads").doc("slot_1");
  const aliceHof = bobDb.collection("users").doc(ALICE_UID).collection("hallOfFame").doc("hof_1986_1");

  await assertFails(aliceSlot.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").limit(3).get());
  await assertFails(aliceSlot.update({ cash: 1, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceSlot.delete());

  await assertFails(alicePayload.get());
  await assertFails(alicePayload.update({ careerMap: sampleCareerMap(), updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(alicePayload.delete());

  await assertFails(aliceHof.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("hallOfFame").limit(10).get());
  await assertFails(aliceHof.update({ unitsSold: 300000, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceHof.delete());
});
