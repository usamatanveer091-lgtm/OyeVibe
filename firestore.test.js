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

function validUserPayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Alice Vibe",
    handle: "@alicevibe",
    bio: "Music & chill",
    avatarEmoji: "🎙️",
    gradientStartHex: 0xFF06B6D4,
    gradientEndHex: 0xFFEC4899,
    level: 1,
    followersCount: 0,
    followingCount: 0,
    coinsBalance: 1000,
    diamondsBalance: 0,
    hostVerified: false,
    createdAt: now,
    updatedAt: now,
  };
}

function validPublicProfilePayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Alice Vibe",
    handle: "@alicevibe",
    avatarEmoji: "🎙️",
    gradientStartHex: 0xFF06B6D4,
    gradientEndHex: 0xFFEC4899,
    level: 1,
    coinsSpent: 0,
    diamondsEarned: 0,
    hostVerified: false,
    publicVisible: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validSeats(hostUid) {
  const seats = [];
  for (let i = 0; i <= 8; i++) {
    seats.push({
      seatNumber: i,
      occupantId: i === 0 ? hostUid : "",
      occupantName: i === 0 ? "Alice Vibe" : "",
      occupantEmoji: i === 0 ? "🎙️" : "",
      occupantLevel: i === 0 ? 1 : 0,
      gradientStartHex: 0xFF06B6D4,
      gradientEndHex: 0xFFEC4899,
      muted: false,
      speaking: i === 0,
      locked: false,
    });
  }
  return seats;
}

function validRoomPayload(hostUid) {
  const now = new Date(Date.now() - 2000);
  return {
    hostId: hostUid,
    hostName: "Alice Vibe",
    hostHandle: "@alicevibe",
    hostEmoji: "🎙️",
    hostLevel: 1,
    hostGradientStartHex: 0xFF06B6D4,
    hostGradientEndHex: 0xFFEC4899,
    roomCode: "849201",
    title: "Late Night Music Room",
    category: "MUSIC",
    tag: "LIVE",
    wallpaperId: "neon_lounge",
    announcement: "Welcome to my room!",
    privateRoom: false,
    active: true,
    listenerCount: 1,
    seats: validSeats(hostUid),
    audience: [],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write users, public_profiles, or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("public_profiles").where("publicVisible", "==", true).get());
  await assertFails(unauth.collection("rooms").where("active", "==", true).get());
});

test("User account creation, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates her own profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Rejects self-assigned hostVerified=true or ghost field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), hostVerified: true })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), isAdmin: true })
  );

  // Alice updates her bio & coinsBalance cleanly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio!",
      coinsBalance: 2500,
      dailyBonusDay: "2026-12-06",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or update Alice's private user wallet
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coinsBalance: 999999 }));
});

test("Public profiles leaderboard query and diamond gift award", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID))
  );

  // Filtered query matches rule
  await assertSucceeds(aliceDb.collection("public_profiles").where("publicVisible", "==", true).get());
  // Unfiltered query fails
  await assertFails(aliceDb.collection("public_profiles").get());

  // Bob sends gift -> awards diamonds to Alice
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      diamondsEarned: 125,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot decrease Alice's diamonds or rename Alice
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      diamondsEarned: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      name: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rooms lifecycle, participant seat join, and room messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("rooms").doc("room_1").set(validRoomPayload(ALICE_UID)));

  // Active rooms query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("rooms").where("active", "==", true).get());
  await assertFails(bobDb.collection("rooms").get());

  // Bob can update seats & listenerCount when joining a seat
  const updatedSeats = validSeats(ALICE_UID);
  updatedSeats[1] = {
    ...updatedSeats[1],
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantEmoji: "🎧",
    occupantLevel: 1,
    speaking: true,
  };
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      seats: updatedSeats,
      listenerCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot close Alice's room (active: false) or change title
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob sends chat message into room_1
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("messages").doc("msg_1").set({
      roomId: "room_1",
      roomActive: true,
      senderId: BOB_UID,
      senderName: "Bob",
      senderLevel: 1,
      text: "Hello everyone!",
      type: "CHAT",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Filtered messages query succeeds
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("messages").where("roomActive", "==", true).get()
  );

  // Spoofed senderId fails
  await assertFails(
    bobDb.collection("rooms").doc("room_1").collection("messages").doc("msg_2").set({
      roomId: "room_1",
      roomActive: true,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderLevel: 1,
      text: "Spoof",
      type: "CHAT",
      createdAt: new Date(Date.now() - 500),
    })
  );
});
