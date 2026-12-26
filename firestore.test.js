const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_producer_1";
const BOB_UID = "bob_producer_2";
const CHARLIE_UID = "charlie_intruder_3";
const FORMER_PRIVILEGED_UID = "former_privileged_user";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function buildProjectPayload(ownerUid, ownerName, collabEnabled = true, ts = new Date(Date.now() - 5000)) {
  return {
    ownerId: ownerUid,
    ownerName,
    memberUids: [ownerUid],
    collabEnabled,
    name: "Neon Horizon",
    bpm: 124,
    timeSigNumerator: 4,
    timeSigDenominator: 4,
    timeDivision: 4,
    loopEnabled: true,
    loopEndBeat: 16,
    drumStepCount: 16,
    drumSwing: 0.08,
    masterVolume: 0.92,
    masterSuite: {
      eqLowGainDb: 1.2,
      compThresholdDb: -14.0,
      targetLufs: -11.0,
    },
    visualizerConfig: {
      style: "AVEE_MIRROR",
      barCount: 48,
    },
    songMetadata: {
      songTitle: "Neon Horizon",
      artistName: ownerName,
      albumName: "Instrumentallity",
      genre: "Electronic",
      releaseYear: "2026",
      albumArtUrl: "",
      shareLink: "",
      releaseNotes: "",
    },
    patcherNodes: [
      { id: "pn_1", title: "Synth Out", type: "SYNTH_SOURCE" },
    ],
    patcherCables: [
      { id: "cab_1", fromNodeId: "pn_1", toNodeId: "pn_2", signalType: "AUDIO" },
    ],
    tracks: [
      { id: "trk_lead", name: "Aurora Lead", type: "SYNTH", volume: 0.85 },
    ],
    trackCount: 1,
    revision: 1,
    lastEditorUid: ownerUid,
    lastEditorName: ownerName,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated access: all reads and writes are denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("projects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("admins").doc(FORMER_PRIVILEGED_UID).get());
  await assertFails(
    unauthDb.collection("projects").doc("proj_1").set(buildProjectPayload(ALICE_UID, "Alice"))
  );
});

test("User profile: owner-only get/create/update and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Synth",
      preferredStyle: "Club / EDM Loud (-8 LUFS)",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Producer",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & list & write blocked (PII protection)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self-assigned role/privilege shadow field rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      role: "ADMIN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Projects: owner create, partial update, filtered list succeed; unfiltered list and shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payload = buildProjectPayload(ALICE_UID, "Alice");

  await assertSucceeds(aliceDb.collection("projects").doc("proj_neon").set(payload));

  // Partial update by owner
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_neon").update({
      bpm: 128,
      timeDivision: 8,
      revision: 2,
      lastEditorUid: ALICE_UID,
      lastEditorName: "Alice",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered client query matching repository (whereArrayContains("memberUids", uid))
  await assertSucceeds(
    aliceDb.collection("projects").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered query rejected for regular producer
  await assertFails(aliceDb.collection("projects").get());

  // Shadow field ("id" or ghost field) rejected on create
  await assertFails(
    aliceDb.collection("projects").doc("proj_shadow").set({
      ...buildProjectPayload(ALICE_UID, "Alice"),
      id: "proj_shadow",
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("projects").doc("proj_future").set(
      buildProjectPayload(ALICE_UID, "Alice", true, new Date(Date.now() + 120000))
    )
  );

  // Immutable createdAt or ownerId mutation rejected
  await assertFails(
    aliceDb.collection("projects").doc("proj_neon").update({
      ownerId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("projects").doc("proj_neon").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Multi-producer collaboration: join open session, edit together, block private join & non-owner delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_collab").set(buildProjectPayload(ALICE_UID, "Alice", true))
  );
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_private").set(buildProjectPayload(ALICE_UID, "Alice", false))
  );

  // Bob cannot join private project
  await assertFails(
    bobDb.collection("projects").doc("proj_private").update({
      memberUids: [ALICE_UID, BOB_UID],
      lastEditorUid: BOB_UID,
      lastEditorName: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob joins open collaborative session by projectId
  await assertSucceeds(
    bobDb.collection("projects").doc("proj_collab").update({
      memberUids: [ALICE_UID, BOB_UID],
      lastEditorUid: BOB_UID,
      lastEditorName: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob edits BPM & tracks on joined collaborative project
  await assertSucceeds(
    bobDb.collection("projects").doc("proj_collab").update({
      bpm: 132,
      revision: 2,
      lastEditorUid: BOB_UID,
      lastEditorName: "Bob",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot add Charlie via content edit or delete Alice's project
  await assertFails(
    bobDb.collection("projects").doc("proj_collab").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      lastEditorUid: BOB_UID,
      lastEditorName: "Bob",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(bobDb.collection("projects").doc("proj_collab").delete());

  // Charlie (non-member) cannot read or edit
  await assertFails(charlieDb.collection("projects").doc("proj_collab").get());

  // Owner Alice can delete
  await assertSucceeds(aliceDb.collection("projects").doc("proj_collab").delete());
});

test("Verified Studio Admins: allowlisted verified accounts manage /admins, inspect users/projects, moderate collab, and delete; non-admins and unverified claims are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const spoofedUnverifiedDb = testEnv.authenticatedContext("spoof_uid", {
    email: "linstrumentallity@gmail.com",
    email_verified: false,
  }).firestore();

  const adminOneDb = testEnv.authenticatedContext("admin_inst_uid", {
    email: "linstrumentallity@gmail.com",
    email_verified: true,
  }).firestore();

  const adminTwoDb = testEnv.authenticatedContext("admin_dan_uid", {
    email: "danloxatgd@gmail.com",
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Synth",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("projects").doc("proj_alice_priv").set({
      ...buildProjectPayload(ALICE_UID, "Alice", false),
      loopEndBeat: 1080000, // 150-hour timeline support
    })
  );

  // Regular user & unverified email spoofing admin email are denied
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      adminUid: ALICE_UID,
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      grantedBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    spoofedUnverifiedDb.collection("admins").doc("spoof_uid").set({
      adminUid: "spoof_uid",
      email: "linstrumentallity@gmail.com",
      role: "SUPER_ADMIN",
      grantedBy: "spoof_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(spoofedUnverifiedDb.collection("users").get());
  await assertFails(spoofedUnverifiedDb.collection("projects").get());
  await assertFails(spoofedUnverifiedDb.collection("projects").doc("proj_alice_priv").delete());

  // Verified studio admins can register own /admins record (but not delete it)
  await assertSucceeds(
    adminOneDb.collection("admins").doc("admin_inst_uid").set({
      adminUid: "admin_inst_uid",
      email: "linstrumentallity@gmail.com",
      displayName: "Instrumentallity Admin",
      role: "SUPER_ADMIN",
      grantedBy: "admin_inst_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminTwoDb.collection("admins").doc("admin_dan_uid").set({
      adminUid: "admin_dan_uid",
      email: "danloxatgd@gmail.com",
      displayName: "Studio Co-Admin",
      role: "STUDIO_ADMIN",
      grantedBy: "admin_dan_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(adminOneDb.collection("admins").get());
  await assertFails(adminOneDb.collection("admins").doc("admin_inst_uid").delete());

  // Verified admins can list/inspect users and projects
  await assertSucceeds(adminOneDb.collection("users").get());
  await assertSucceeds(adminOneDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(adminTwoDb.collection("projects").get());
  await assertSucceeds(adminTwoDb.collection("projects").doc("proj_alice_priv").get());

  // Verified admins cannot mutate another user's profile directly
  await assertFails(
    adminOneDb.collection("users").doc(ALICE_UID).update({
      displayName: "Edited By Admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admins can toggle collabEnabled and delete projects for moderation
  await assertSucceeds(
    adminOneDb.collection("projects").doc("proj_alice_priv").update({
      collabEnabled: true,
      lastEditorUid: "admin_inst_uid",
      lastEditorName: "Instrumentallity Admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(adminTwoDb.collection("projects").doc("proj_alice_priv").delete());
});
