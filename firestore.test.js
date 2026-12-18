const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rust_123";
const BOB_UID = "bob_cargo_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("servers").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("servers").doc("srv_1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "Rust HQ",
      shortTag: "RS",
      description: "Systems guild",
      accentColorKey: "RUST",
      officialSeed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile & direct messages enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Crab",
      handle: "@alice_rs",
      status: "ONLINE",
      customActivity: "cargo test --all",
      roleTitle: "Async Maintainer",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // User-scoped DM list query succeeds for owner, fails for other user
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("directMessages").doc("dm_1").set({
      peerName: "Ferris Bot",
      peerHandle: "@ferris",
      peerStatus: "ONLINE",
      peerAvatarKey: "FERRIS",
      lastMessage: "Welcome to CrateChat!",
      unreadCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("directMessages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("directMessages").get()
  );
});

test("Servers, channels, and messages enforce membership, schema, and Kotlin query parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Create server without @DocumentId `id` field
  await assertSucceeds(
    aliceDb.collection("servers").doc("srv_rust").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "Rust Lang HQ",
      shortTag: "RS",
      description: "Borrow checker survivors",
      accentColorKey: "RUST",
      officialSeed: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost field / @DocumentId `id` field
  await assertFails(
    aliceDb.collection("servers").doc("srv_bad").set({
      id: "srv_bad",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "Bad Server",
      shortTag: "BD",
      description: "Has id field",
      accentColorKey: "RUST",
      officialSeed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered Kotlin query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("servers").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("servers").get());

  // Non-member Bob cannot read Alice's server
  await assertFails(bobDb.collection("servers").doc("srv_rust").get());
  await assertFails(
    bobDb.collection("servers").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Create channel under server
  await assertSucceeds(
    aliceDb.collection("servers").doc("srv_rust").collection("channels").doc("ch_general").set({
      serverId: "srv_rust",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "borrow-checker",
      category: "CRATE CHANNELS",
      topic: "Lifetimes, Pin<Box<T>>, and zero-cost abstractions",
      kind: "TEXT",
      unreadCount: 0,
      sortOrder: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    aliceDb.collection("servers").doc("srv_rust").collection("channels").get()
  );

  // Create message under channel
  await assertSucceeds(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .doc("ch_general").collection("messages").doc("msg_1").set({
        serverId: "srv_rust",
        channelId: "ch_general",
        ownerId: ALICE_UID,
        memberUids: [ALICE_UID],
        authorName: "Alice Crab",
        authorRole: "OWNER",
        authorAvatarKey: "USER",
        content: "Check out `tokio::spawn` for async tasks!",
        pinned: false,
        edited: false,
        crabCount: 1,
        fireCount: 0,
        rocketCount: 0,
        checkCount: 0,
        userReactions: ["CRAB"],
        createdAt: past,
        updatedAt: past,
      })
  );

  // Partial reaction update succeeds
  await assertSucceeds(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .doc("ch_general").collection("messages").doc("msg_1").update({
        fireCount: 1,
        userReactions: ["CRAB", "FIRE"],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .doc("ch_general").collection("messages").doc("msg_future").set({
        serverId: "srv_rust",
        channelId: "ch_general",
        ownerId: ALICE_UID,
        memberUids: [ALICE_UID],
        authorName: "Alice Crab",
        authorRole: "OWNER",
        authorAvatarKey: "USER",
        content: "Tampered timestamp",
        pinned: false,
        edited: false,
        crabCount: 0,
        fireCount: 0,
        rocketCount: 0,
        checkCount: 0,
        userReactions: [],
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .doc("ch_general").collection("messages").doc("msg_1").update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Filtered messages query succeeds; unfiltered fails
  await assertSucceeds(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .doc("ch_general").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    aliceDb.collection("servers").doc("srv_rust").collection("channels")
      .doc("ch_general").collection("messages").get()
  );
});
