const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_worker_1";
const BOB_UID = "bob_worker_2";
const TEAM_CODE = "main-team";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSqftPayload(uid, extra = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    teamCode: TEAM_CODE,
    userId: uid,
    createdBy: "Alice Sharma",
    date: "2026-12-30",
    driverName: "Ramesh",
    sqftLoad: 500,
    loadingPlace: "Godown A",
    shopName: "Sharma Hardware",
    unloadingPlace: "Site B",
    ratePerSqft: 2,
    totalAmount: 1000,
    numberOfPeople: 4,
    perPersonWage: 250,
    createdAt: now,
    updatedAt: now,
    ...extra,
  };
}

function validTonPayload(uid, extra = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    teamCode: TEAM_CODE,
    userId: uid,
    createdBy: "Alice Sharma",
    date: "2026-12-30",
    driverName: "Suresh",
    weightTons: 2.5,
    ratePerTon: 400,
    loadingPlace: "",
    shopName: "",
    unloadingPlace: "Depot",
    totalAmount: 1000,
    numberOfPeople: 2,
    perPersonWage: 500,
    createdAt: now,
    updatedAt: now,
    ...extra,
  };
}

function validSlabPayload(uid, extra = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    teamCode: TEAM_CODE,
    userId: uid,
    createdBy: "Alice Sharma",
    date: "2026-12-30",
    driverName: "Mahesh",
    materialName: "Italian Marble",
    dimensionUnit: "in",
    width: 72,
    height: 48,
    slabCount: 3,
    areaPerSlabSqft: 24,
    totalSqft: 72,
    rateMode: "SQFT",
    manualRate: 15,
    loadingPlace: "Yard 1",
    shopName: "Royal Stones",
    unloadingPlace: "",
    totalAmount: 1080,
    numberOfPeople: 3,
    perPersonWage: 360,
    createdAt: now,
    updatedAt: now,
    ...extra,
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

test("Unauthenticated users cannot read or write any team collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const base = unauthDb.collection("teams").doc(TEAM_CODE);

  await assertFails(base.collection("sqftEntries").get());
  await assertFails(base.collection("tonEntries").get());
  await assertFails(base.collection("slabEntries").get());
  await assertFails(base.collection("sqftEntries").doc("e1").set(validSqftPayload(ALICE_UID)));
  await assertFails(base.collection("tonEntries").doc("e1").set(validTonPayload(ALICE_UID)));
  await assertFails(base.collection("slabEntries").doc("e1").set(validSlabPayload(ALICE_UID)));
});

test("Signed-in team members can create, list, edit, and delete Sq.ft entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = aliceDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries").doc("sq_1");

  await assertSucceeds(ref.set(validSqftPayload(ALICE_UID)));

  // Bob in same team can list & edit mutable fields while preserving immutable metadata
  await assertSucceeds(bobDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries").get());
  await assertSucceeds(
    bobDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries").doc("sq_1").update({
      driverName: "Ramesh Updated",
      sqftLoad: 600,
      totalAmount: 1200,
      perPersonWage: 300,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable field mutation
  await assertFails(
    bobDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries").doc("sq_1").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries").doc("sq_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete allowed for signed-in team member
  await assertSucceeds(
    bobDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries").doc("sq_1").delete()
  );
});

test("Rejects spoofed userId, future timestamp, extra id field, invalid teamCode, and missing places", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sqftCol = aliceDb.collection("teams").doc(TEAM_CODE).collection("sqftEntries");

  // Spoofed userId
  await assertFails(sqftCol.doc("bad_uid").set(validSqftPayload(BOB_UID)));
  // Future timestamp
  await assertFails(
    sqftCol.doc("bad_time").set(validSqftPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) }))
  );
  // Extra @DocumentId `id` field
  await assertFails(
    sqftCol.doc("bad_id").set(validSqftPayload(ALICE_UID, { id: "bad_id" }))
  );
  // Ghost field
  await assertFails(
    sqftCol.doc("bad_ghost").set(validSqftPayload(ALICE_UID, { isAdmin: true }))
  );
  // Both loading and unloading blank
  await assertFails(
    sqftCol.doc("bad_place").set(validSqftPayload(ALICE_UID, { loadingPlace: "", unloadingPlace: "" }))
  );
  // Short / invalid team code
  await assertFails(
    aliceDb.collection("teams").doc("ab").collection("sqftEntries").doc("s1").set(
      validSqftPayload(ALICE_UID, { teamCode: "ab" })
    )
  );
  // Mismatched teamCode inside doc vs path
  await assertFails(
    sqftCol.doc("bad_team").set(validSqftPayload(ALICE_UID, { teamCode: "other-team" }))
  );
});

test("Ton and Slab entries enforce full schema validation and allow valid updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tonRef = aliceDb.collection("teams").doc(TEAM_CODE).collection("tonEntries").doc("t1");
  const slabRef = aliceDb.collection("teams").doc(TEAM_CODE).collection("slabEntries").doc("sl1");

  await assertSucceeds(tonRef.set(validTonPayload(ALICE_UID)));
  await assertFails(
    aliceDb.collection("teams").doc(TEAM_CODE).collection("tonEntries").doc("t_bad").set(
      validTonPayload(ALICE_UID, { weightTons: 0 })
    )
  );
  await assertSucceeds(
    tonRef.update({ weightTons: 3.0, totalAmount: 1200, perPersonWage: 600, updatedAt: new Date(Date.now() - 500) })
  );

  await assertSucceeds(slabRef.set(validSlabPayload(ALICE_UID)));
  await assertFails(
    aliceDb.collection("teams").doc(TEAM_CODE).collection("slabEntries").doc("sl_bad_unit").set(
      validSlabPayload(ALICE_UID, { dimensionUnit: "cm" })
    )
  );
  await assertFails(
    aliceDb.collection("teams").doc(TEAM_CODE).collection("slabEntries").doc("sl_bad_mode").set(
      validSlabPayload(ALICE_UID, { rateMode: "PIECE" })
    )
  );
  await assertSucceeds(
    slabRef.update({ slabCount: 4, totalSqft: 96, totalAmount: 1440, perPersonWage: 480, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Optional vehicleNumber works on create/update across all 3 collections and validates max length", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = aliceDb.collection("teams").doc(TEAM_CODE);

  // Create with valid vehicleNumber
  await assertSucceeds(base.collection("sqftEntries").doc("sq_veh").set(validSqftPayload(ALICE_UID, { vehicleNumber: "MH 12 AB 1234" })));
  await assertSucceeds(base.collection("tonEntries").doc("ton_veh").set(validTonPayload(ALICE_UID, { vehicleNumber: "KA 01 XY 9876" })));
  await assertSucceeds(base.collection("slabEntries").doc("slab_veh").set(validSlabPayload(ALICE_UID, { vehicleNumber: "GJ 05 PQ 4321" })));

  // Legacy doc without vehicleNumber can be created and later updated with vehicleNumber
  const legacyRef = base.collection("sqftEntries").doc("sq_legacy");
  await assertSucceeds(legacyRef.set(validSqftPayload(ALICE_UID)));
  await assertSucceeds(legacyRef.update({ vehicleNumber: "MH 14 CD 5678", updatedAt: new Date(Date.now() - 500) }));

  // Overlong (>40 chars) or non-string vehicleNumber rejected
  await assertFails(
    base.collection("sqftEntries").doc("sq_bad_veh").set(validSqftPayload(ALICE_UID, { vehicleNumber: "X".repeat(41) }))
  );
  await assertFails(
    base.collection("tonEntries").doc("ton_bad_veh").set(validTonPayload(ALICE_UID, { vehicleNumber: 12345 }))
  );
});

