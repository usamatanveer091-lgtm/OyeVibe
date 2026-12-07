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
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "tigergrajpoot7866@gmail.com";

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
    coinsBalance: 0,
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

function validDepositRequestPayload(uid, currencyType = "COINS") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    userName: "Alice Vibe",
    userHandle: "@alicevibe",
    method: currencyType === "DIAMONDS" ? "EASYPAISA" : "JAZZCASH",
    currencyType,
    coinsAmount: currencyType === "DIAMONDS" ? 750 : 3000,
    pkrAmount: 500,
    senderPhone: "03001234567",
    transactionId: currencyType === "DIAMONDS" ? "EP55443322" : "TID99887766",
    status: "PENDING",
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

test("Unauthenticated users cannot read or write users, public_profiles, rooms, or deposits", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("public_profiles").where("publicVisible", "==", true).get());
  await assertFails(unauth.collection("rooms").where("active", "==", true).get());
  await assertFails(unauth.collection("app_config").doc("deposit_methods").get());
  await assertFails(unauth.collection("deposit_requests").where("userId", "==", ALICE_UID).get());
});

test("User account creation forbids free coin minting and enforces owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates her own profile starting with 0 coins
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Rejects signup with free coinsBalance > 0 or self-assigned hostVerified=true
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), coinsBalance: 1000 })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...validUserPayload(BOB_UID), hostVerified: true })
  );

  // Alice cannot increment her own coinsBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinsBalance: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can update her bio cleanly while keeping coinsBalance <= existing
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or update Alice's private user wallet
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coinsBalance: 0 }));
});

test("JazzCash / EasyPaisa deposit flow: config, buyer request, spoofed admin rejection, and admin approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Non-admin & unverified-email spoofed admin cannot write deposit config
  const configPayload = {
    jazzcashTitle: "Usama Tanveer",
    jazzcashNumber: "03001112233",
    easypaisaTitle: "Usama Tanveer",
    easypaisaNumber: "03451112233",
    whatsappSupportNumber: "03001112233",
    instructions: "Send exact PKR and enter TID below.",
    updatedAt: new Date(Date.now() - 500),
  };
  await assertFails(aliceDb.collection("app_config").doc("deposit_methods").set(configPayload));
  await assertFails(spoofedAdminDb.collection("app_config").doc("deposit_methods").set(configPayload));

  // Real verified admin saves config; signed-in user reads it
  await assertSucceeds(adminDb.collection("app_config").doc("deposit_methods").set(configPayload));
  await assertSucceeds(aliceDb.collection("app_config").doc("deposit_methods").get());

  // Alice submits PENDING JazzCash deposit request; cannot self-approve
  await assertFails(
    aliceDb.collection("deposit_requests").doc("dep_bad").set({
      ...validDepositRequestPayload(ALICE_UID),
      status: "APPROVED",
    })
  );
  await assertSucceeds(
    aliceDb.collection("deposit_requests").doc("dep_1").set(validDepositRequestPayload(ALICE_UID))
  );

  // Bob cannot read or approve Alice's deposit request (PII isolation)
  await assertFails(bobDb.collection("deposit_requests").doc("dep_1").get());
  await assertFails(
    bobDb.collection("deposit_requests").doc("dep_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    spoofedAdminDb.collection("deposit_requests").doc("dep_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin lists all requests, approves dep_1, and credits Alice's coinsBalance
  await assertSucceeds(adminDb.collection("deposit_requests").get());
  await assertSucceeds(
    adminDb.collection("deposit_requests").doc("dep_1").update({
      status: "APPROVED",
      adminNote: "Verified JazzCash TID",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      coinsBalance: 3000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: even Admin cannot re-approve or flip an already APPROVED request
  await assertFails(
    adminDb.collection("deposit_requests").doc("dep_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Alice can now spend her purchased coins (decrementing coinsBalance)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinsBalance: 2500,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Alice also submits an EasyPaisa DIAMONDS deposit request, and admin approves & credits diamondsBalance
  await assertSucceeds(
    aliceDb.collection("deposit_requests").doc("dep_diamond_1").set(validDepositRequestPayload(ALICE_UID, "DIAMONDS"))
  );
  await assertSucceeds(
    adminDb.collection("deposit_requests").doc("dep_diamond_1").update({
      status: "APPROVED",
      adminNote: "Verified EasyPaisa Diamonds",
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      diamondsBalance: 750,
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Public profiles leaderboard query and diamond gift award", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID))
  );

  await assertSucceeds(aliceDb.collection("public_profiles").where("publicVisible", "==", true).get());
  await assertFails(aliceDb.collection("public_profiles").get());

  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      diamondsEarned: 125,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      diamondsEarned: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rooms lifecycle, atomic batch room creation, participant seat join, and room messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Atomic createRoom batch: room doc + initial system message created together
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("rooms").doc("room_1"), validRoomPayload(ALICE_UID));
  createBatch.set(
    aliceDb.collection("rooms").doc("room_1").collection("messages").doc("msg_init"),
    {
      roomId: "room_1",
      roomActive: true,
      senderId: ALICE_UID,
      senderName: "Alice Vibe",
      senderLevel: 1,
      text: "Room created! Share ID #849201 with friends.",
      type: "SYSTEM",
      createdAt: new Date(Date.now() - 1500),
    }
  );
  await assertSucceeds(createBatch.commit());

  await assertSucceeds(bobDb.collection("rooms").where("active", "==", true).get());
  await assertFails(bobDb.collection("rooms").get());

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

  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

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

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("messages").where("roomActive", "==", true).get()
  );
});
