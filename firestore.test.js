const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rv_123";
const BOB_UID = "bob_rv_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSavePayload(uid, timestampDate) {
  return {
    userId: uid,
    routeProgressMiles: 4.5,
    currentBiomeId: "PINEWOOD_VALLEY",
    fuelLevel: 88.5,
    vehicleCondition: 95.0,
    tyreCondition: 98.0,
    adrianCalm: 74.0,
    timeOfDayHours: 16.5,
    dayNumber: 1,
    weatherType: "CLEAR",
    interiorLightsOn: true,
    headlightsOn: false,
    radioStationIndex: 0,
    discoveredJournalIds: ["journal_01"],
    completedEventIds: ["evt_viewpoint_pine"],
    collectedKeepsakes: ["brass_compass"],
    graphicsQuality: "MEDIUM",
    controlScheme: "WHEEL",
    journeyCompleted: false,
    createdAt: timestampDate,
    updatedAt: timestampDate,
  };
}

function validPostcardPayload(uid, timestampDate) {
  return {
    userId: uid,
    title: "Golden Pines Overlook",
    caption: "Dad wrote about this curve in the road.",
    biomeId: "PINEWOOD_VALLEY",
    timeOfDayLabel: "Golden Hour",
    weatherLabel: "Clear Skies",
    filterStyle: "GOLDEN_FILM",
    mileMarker: 6.2,
    createdAt: timestampDate,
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

test("Unauthenticated user cannot read or write saves or postcards", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("main").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saves")
      .doc("main")
      .set(validSavePayload(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("postcards").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("postcards")
      .doc("pc_1")
      .set(validPostcardPayload(ALICE_UID, past))
  );
});

test("Authenticated owner can create, read, partially update, and delete journey save", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const saveRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saves")
    .doc("main");

  await assertSucceeds(saveRef.set(validSavePayload(ALICE_UID, created)));
  await assertSucceeds(saveRef.get());

  // Mirror Kotlin partial update (createdAt preserved, only mutable keys)
  await assertSucceeds(
    saveRef.update({
      routeProgressMiles: 14.2,
      currentBiomeId: "SUNCREST_PASS",
      fuelLevel: 76.0,
      weatherType: "MISTY",
      discoveredJournalIds: ["journal_01", "journal_02"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    saveRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    saveRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid biome enum
  await assertFails(
    saveRef.update({
      currentBiomeId: "MARS_COLONY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saves")
      .doc("slot2")
      .set({
        ...validSavePayload(ALICE_UID, created),
        id: "slot2",
      })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saves")
      .doc("slot3")
      .set(validSavePayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  await assertSucceeds(saveRef.delete());
});

test("Authenticated owner can create, list, update caption, and delete postcards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const postcardsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("postcards");

  // Empty subcollection list must succeed
  await assertSucceeds(postcardsCol.orderBy("createdAt", "desc").get());

  await assertSucceeds(
    postcardsCol.doc("pc_01").set(validPostcardPayload(ALICE_UID, created))
  );
  await assertSucceeds(postcardsCol.orderBy("createdAt", "desc").get());

  // Allowed caption/title update
  await assertSucceeds(
    postcardsCol.doc("pc_01").update({
      caption: "Updated reflection beside the lake.",
    })
  );

  // Reject modifying immutable mileMarker on postcard
  await assertFails(
    postcardsCol.doc("pc_01").update({
      mileMarker: 49.0,
    })
  );

  await assertSucceeds(postcardsCol.doc("pc_01").delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's saves and postcards", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("saves")
      .doc("main")
      .set(validSavePayload(ALICE_UID, created));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("postcards")
      .doc("pc_01")
      .set(validPostcardPayload(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saves").doc("main").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saves")
      .doc("main")
      .update({ fuelLevel: 0, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("postcards").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("postcards")
      .doc("pc_01")
      .delete()
  );
});

test("Extended 120-mile saves and postcards pass rules while out-of-bounds miles are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const saveRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("saves")
    .doc("extended_trip");
  const postcardRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("postcards")
    .doc("pc_homeward");

  await assertSucceeds(
    saveRef.set({
      ...validSavePayload(ALICE_UID, created),
      routeProgressMiles: 118.5,
      currentBiomeId: "HOMEWARD_HOLLOW",
    })
  );

  await assertSucceeds(
    postcardRef.set({
      ...validPostcardPayload(ALICE_UID, created),
      biomeId: "HOMEWARD_HOLLOW",
      mileMarker: 112.4,
    })
  );

  await assertFails(
    saveRef.update({
      routeProgressMiles: 250.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

