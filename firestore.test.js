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
  await assertFails(unauth.collection("withdraw_requests").where("userId", "==", ALICE_UID).get());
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

  // Watch Party YouTube / TikTok update inside active room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      watchPlatform: "YOUTUBE",
      watchUrl: "https://www.youtube.com/watch?v=jfKfPfyJRdk",
      watchTitle: "Lofi Beats Radio",
      watchStartedBy: "Bob",
      watchUpdatedAtMs: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Rejects unsupported watchPlatform
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      watchPlatform: "UNKNOWN_APP",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Private room supports 64-char SHA-256 hashed passcode (never plaintext) and rejects oversized passcodes
  const hashedPasscode = "a".repeat(64);
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_private_1").set({
      ...validRoomPayload(ALICE_UID),
      privateRoom: true,
      passcode: hashedPasscode,
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc("room_private_bad").set({
      ...validRoomPayload(ALICE_UID),
      privateRoom: true,
      passcode: "a".repeat(65),
    })
  );
});

test("Friends 1-on-1 Direct Chat enforces participant-only read/write isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();

  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const participants = [ALICE_UID, BOB_UID];
  const now = new Date(Date.now() - 1500);

  // Atomic create of chat thread + first DM message
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("chats").doc(chatId), {
    participants,
    user1Id: ALICE_UID,
    user1Name: "Alice Vibe",
    user1Emoji: "🎙️",
    user2Id: BOB_UID,
    user2Name: "Bob",
    user2Emoji: "🎧",
    lastMessage: "Salam Bob! Join my room",
    lastSenderId: ALICE_UID,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("dm_1"),
    {
      chatId,
      participants,
      senderId: ALICE_UID,
      senderName: "Alice Vibe",
      text: "Salam Bob! Join my room",
      createdAt: now,
    }
  );
  await assertSucceeds(batch.commit());

  // Both Alice & Bob can list their chats and read messages
  await assertSucceeds(aliceDb.collection("chats").where("participants", "array-contains", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("chats").doc(chatId).collection("messages").where("participants", "array-contains", BOB_UID).get());

  // Charlie cannot read, list, or inject messages into Alice & Bob's chat
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").doc("dm_1").get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").where("participants", "array-contains", ALICE_UID).get());
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("dm_hack").set({
      chatId,
      participants,
      senderId: "charlie_789",
      senderName: "Charlie",
      text: "Sneak in",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob replies cleanly
  const replyBatch = bobDb.batch();
  replyBatch.update(bobDb.collection("chats").doc(chatId), {
    lastMessage: "Coming right now!",
    lastSenderId: BOB_UID,
    updatedAt: new Date(Date.now() - 300),
  });
  replyBatch.set(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("dm_2"),
    {
      chatId,
      participants,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Coming right now!",
      createdAt: new Date(Date.now() - 300),
    }
  );
  await assertSucceeds(replyBatch.commit());
});

test("WebRTC voice_peers & voice_signals signaling enforces participant isolation and valid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 1000);

  // Create room first
  await assertSucceeds(aliceDb.collection("rooms").doc("room_voice").set(validRoomPayload(ALICE_UID)));

  // Alice and Bob join voice_peers under their own UIDs
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_voice").collection("voice_peers").doc(ALICE_UID).set({
      roomId: "room_voice",
      userId: ALICE_UID,
      roomActive: true,
      muted: false,
      joinedAtMs: Date.now(),
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_voice").collection("voice_peers").doc(BOB_UID).set({
      roomId: "room_voice",
      userId: BOB_UID,
      roomActive: true,
      muted: true,
      joinedAtMs: Date.now(),
      updatedAt: now,
    })
  );

  // Bob cannot impersonate Alice's voice_peer doc
  await assertFails(
    bobDb.collection("rooms").doc("room_voice").collection("voice_peers").doc(ALICE_UID).update({
      muted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered voice_peers list succeeds
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_voice").collection("voice_peers").where("roomActive", "==", true).get()
  );

  // Alice sends WebRTC OFFER to Bob
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_voice").collection("voice_signals").doc("sig_1").set({
      roomId: "room_voice",
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      type: "OFFER",
      sessionTag: "sess_1",
      sdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      createdAt: now,
    })
  );

  // Charlie cannot read Alice->Bob signal or spoof fromUid == ALICE_UID
  await assertFails(
    charlieDb.collection("rooms").doc("room_voice").collection("voice_signals").doc("sig_1").get()
  );
  await assertFails(
    charlieDb.collection("rooms").doc("room_voice").collection("voice_signals").doc("sig_spoof").set({
      roomId: "room_voice",
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      type: "ICE",
      sessionTag: "sess_1",
      candidate: "candidate:1",
      sdpMid: "0",
      sdpMLineIndex: 0,
      createdAt: now,
    })
  );

  // Bob queries incoming signals to his UID and deletes processed signal
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_voice").collection("voice_signals").where("toUid", "==", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_voice").collection("voice_signals").doc("sig_1").delete()
  );

  // Bob cleans up his own voice_peer doc on leave
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_voice").collection("voice_peers").doc(BOB_UID).delete()
  );
});

test("JazzCash / EasyPaisa withdraw flow: balance deduction, forged PKR denial, admin payout & refund", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_w", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  // Admin credits 1000 Diamonds and 3000 Coins to Alice
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      diamondsBalance: 1000,
      coinsBalance: 3000,
      updatedAt: now,
    })
  );

  const validDiamondWithdraw = {
    userId: ALICE_UID,
    userName: "Alice Vibe",
    userHandle: "@alicevibe",
    method: "JAZZCASH",
    currencyType: "DIAMONDS",
    amount: 500,
    pkrAmount: 360,
    accountTitle: "Alice Khan",
    accountNumber: "03001234567",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  };

  // Rejects forged inflated PKR amount
  await assertFails(
    aliceDb.collection("withdraw_requests").doc("wd_forged").set({
      ...validDiamondWithdraw,
      pkrAmount: 50000,
    })
  );

  // Rejects self-approved withdraw creation
  await assertFails(
    aliceDb.collection("withdraw_requests").doc("wd_self").set({
      ...validDiamondWithdraw,
      status: "APPROVED",
    })
  );

  // Atomic batch: Alice deducts 500 Diamonds and creates PENDING JazzCash withdraw
  const submitBatch = aliceDb.batch();
  submitBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    diamondsBalance: 500,
    updatedAt: now,
  });
  submitBatch.set(aliceDb.collection("withdraw_requests").doc("wd_1"), validDiamondWithdraw);
  await assertSucceeds(submitBatch.commit());

  // Bob cannot read or approve Alice's withdraw request; spoofed admin cannot approve
  await assertFails(bobDb.collection("withdraw_requests").doc("wd_1").get());
  await assertFails(
    bobDb.collection("withdraw_requests").doc("wd_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    spoofedAdminDb.collection("withdraw_requests").doc("wd_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin marks wd_1 as APPROVED (Paid)
  await assertSucceeds(adminDb.collection("withdraw_requests").get());
  await assertSucceeds(
    adminDb.collection("withdraw_requests").doc("wd_1").update({
      status: "APPROVED",
      adminNote: "Paid JazzCash TID 778899",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: Admin cannot flip APPROVED withdraw back to REJECTED
  await assertFails(
    adminDb.collection("withdraw_requests").doc("wd_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Alice submits a second EasyPaisa Coins withdraw; Admin rejects & refunds Coins atomically
  const coinsWithdrawBatch = aliceDb.batch();
  coinsWithdrawBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 1500,
    updatedAt: new Date(Date.now() - 150),
  });
  coinsWithdrawBatch.set(aliceDb.collection("withdraw_requests").doc("wd_2"), {
    userId: ALICE_UID,
    userName: "Alice Vibe",
    userHandle: "@alicevibe",
    method: "EASYPAISA",
    currencyType: "COINS",
    amount: 1500,
    pkrAmount: 225,
    accountTitle: "Alice Khan",
    accountNumber: "03451234567",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(coinsWithdrawBatch.commit());

  const rejectBatch = adminDb.batch();
  rejectBatch.update(adminDb.collection("withdraw_requests").doc("wd_2"), {
    status: "REJECTED",
    adminNote: "Invalid EasyPaisa number - Coins refunded",
    updatedAt: new Date(Date.now() - 50),
  });
  rejectBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    coinsBalance: 3000,
    updatedAt: new Date(Date.now() - 50),
  });
  await assertSucceeds(rejectBatch.commit());
});


