const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_painter_1";
const BOB_UID = "bob_painter_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt) {
  return {
    userId: uid,
    displayName: "Ana Clara",
    coins: 60,
    hints: 5,
    completedCount: 0,
    unlockedArtworkIds: [],
    claimedRewardArtworkIds: [],
    dailyRewardDate: "",
    streakDays: 0,
    createdAt,
    updatedAt: createdAt,
  };
}

function validArtworkPayload(uid, artworkId, createdAt, overrides = {}) {
  return {
    userId: uid,
    artworkId,
    filledRegionIds: [0, 1, 2],
    totalRegions: 25,
    status: "IN_PROGRESS",
    rewardClaimed: false,
    createdAt,
    updatedAt: createdAt,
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

test("Unauthenticated user: denied read and write on profiles and artworks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("artworks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("artworks")
      .doc("animal_forest_fox")
      .set(validArtworkPayload(ALICE_UID, "animal_forest_fox", now))
  );
});

test("Owner profile lifecycle: create, daily bonus, unlock, hints, completion reward", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create profile mirroring ensureProfileExists
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // List all users must fail (PII / isolation guard)
  await assertFails(aliceDb.collection("users").get());

  // Action: Claim daily reward
  await assertSucceeds(
    profileRef.update({
      coins: 110,
      hints: 7,
      dailyRewardDate: "2026-12-17",
      streakDays: 1,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Action: Unlock artwork with coins
  await assertSucceeds(
    profileRef.update({
      coins: 50,
      unlockedArtworkIds: ["cinema_lantern_castle"],
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Action: Consume hint
  await assertSucceeds(
    profileRef.update({
      hints: 6,
      updatedAt: new Date(Date.now() - 1200),
    })
  );

  // Action: Buy hint pack
  await assertSucceeds(
    profileRef.update({
      coins: 20,
      hints: 9,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action: Award completion reward
  await assertSucceeds(
    profileRef.update({
      coins: 80,
      hints: 11,
      completedCount: 1,
      claimedRewardArtworkIds: ["cinema_lantern_castle"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Profile security bounds: shadow fields, negative coins, future timestamp, immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject ghost/shadow field on create
  await assertFails(
    profileRef.set({
      ...validProfilePayload(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.set(validProfilePayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Create valid profile
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));

  // Reject negative coins
  await assertFails(
    profileRef.update({
      coins: -10,
      unlockedArtworkIds: ["cinema_lantern_castle"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    profileRef.update({
      displayName: "Novo Nome",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow field on update
  await assertFails(
    profileRef.update({
      displayName: "Novo Nome",
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Artwork progress lifecycle: list, create, paint update, complete terminal lock, delete reset", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const artworksCol = aliceDb.collection("users").doc(ALICE_UID).collection("artworks");
  const foxRef = artworksCol.doc("animal_forest_fox");

  // Empty subcollection list query (matches observeAllArtworkProgress) must succeed
  await assertSucceeds(artworksCol.get());

  // Create initial progress doc (NO @DocumentId `id` field)
  await assertSucceeds(
    foxRef.set(validArtworkPayload(ALICE_UID, "animal_forest_fox", created))
  );

  // Reject doc with redundant `@DocumentId` `id` field
  await assertFails(
    artworksCol.doc("mandala_lotus").set({
      id: "mandala_lotus",
      ...validArtworkPayload(ALICE_UID, "mandala_lotus", created),
    })
  );

  // Partial update while IN_PROGRESS
  await assertSucceeds(
    foxRef.update({
      filledRegionIds: [0, 1, 2, 3, 4],
      totalRegions: 25,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Complete artwork
  const all25 = Array.from({ length: 25 }, (_, i) => i);
  await assertSucceeds(
    foxRef.update({
      filledRegionIds: all25,
      totalRegions: 25,
      status: "COMPLETED",
      rewardClaimed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot update once COMPLETED
  await assertFails(
    foxRef.update({
      filledRegionIds: [0],
      totalRegions: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reset painting (delete) succeeds so user can repaint from scratch
  await assertSucceeds(foxRef.delete());

  // High-detail Hard artwork (740 regions, > 500 legacy cap) must succeed
  const hardRef = artworksCol.doc("mandala_cosmic_prism");
  const filled740 = Array.from({ length: 740 }, (_, i) => i);
  await assertSucceeds(
    hardRef.set(
      validArtworkPayload(ALICE_UID, "mandala_cosmic_prism", created, {
        filledRegionIds: filled740,
        totalRegions: 740,
        status: "COMPLETED",
        rewardClaimed: true,
      })
    )
  );

  // Exceeding 2500 regions ceiling must fail
  await assertFails(
    artworksCol.doc("oversized_art").set(
      validArtworkPayload(ALICE_UID, "oversized_art", created, {
        filledRegionIds: [0],
        totalRegions: 2501,
      })
    )
  );
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, created));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("artworks")
      .doc("animal_forest_fox")
      .set(validArtworkPayload(BOB_UID, "animal_forest_fox", created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      coins: 9999,
      hints: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("artworks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("artworks")
      .doc("animal_forest_fox")
      .delete()
  );
});
