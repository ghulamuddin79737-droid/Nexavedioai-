const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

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

function buildProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Creator Alice",
    email: "alice@example.com",
    planTier: "FREE",
    dailyCreditsUsed: 0,
    dailyLimit: 3,
    lastResetDate: "2026-12-07",
    totalVideosCreated: 0,
    bonusCredits: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildVideoPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Cyberpunk Rain Walk",
    prompt: "Neon Tokyo street in heavy rain, cinematic 4k dolly zoom",
    mode: "TEXT_TO_VIDEO",
    style: "Cinematic",
    aspectRatio: "9:16",
    durationSec: 10,
    voiceLanguage: "Urdu",
    voiceGender: "Female",
    voiceoverScript: "Raat ke sannate mein neon shehar jagmaga raha hai.",
    scenesJson: '[{"title":"Intro","durationSec":5}]',
    previewSummary: "2-scene cinematic rain sequence with Urdu female narration.",
    watermarkRemoved: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write user profiles or videos", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("videos").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("videos").doc("vid_1").set(buildVideoPayload(ALICE_UID))
  );
});

test("Owner can create, update credits/tier, and read own profile; ghost fields and createdAt mutation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(buildProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Valid partial update (consume 1 credit)
  await assertSucceeds(
    profileRef.update({
      dailyCreditsUsed: 1,
      totalVideosCreated: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid planTier enum
  await assertFails(
    profileRef.update({
      planTier: "ADMIN_FREE",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner can create, list, update watermark, and delete own videos", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const videosCol = aliceDb.collection("users").doc(ALICE_UID).collection("videos");

  // List empty subcollection must succeed
  await assertSucceeds(videosCol.get());

  // Create valid video (without @DocumentId "id" key)
  await assertSucceeds(videosCol.doc("vid_1").set(buildVideoPayload(ALICE_UID)));

  // List populated subcollection must succeed
  await assertSucceeds(videosCol.get());

  // Update watermarkRemoved via rewarded ad
  await assertSucceeds(
    videosCol.doc("vid_1").update({
      watermarkRemoved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject including @DocumentId "id" field on create
  await assertFails(
    videosCol.doc("vid_2").set(buildVideoPayload(ALICE_UID, { id: "vid_2" }))
  );

  // Reject invalid duration
  await assertFails(
    videosCol.doc("vid_3").set(buildVideoPayload(ALICE_UID, { durationSec: 45 }))
  );

  // Reject future tampered timestamp
  await assertFails(
    videosCol.doc("vid_4").set(
      buildVideoPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Delete own video succeeds
  await assertSucceeds(videosCol.doc("vid_1").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("videos").doc("alice_vid").set(buildVideoPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ planTier: "PREMIUM", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("videos").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("videos").doc("alice_vid").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("videos").doc("bob_inject").set(buildVideoPayload(BOB_UID)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("videos").doc("alice_vid").delete());
});
