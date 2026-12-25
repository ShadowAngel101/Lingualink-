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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

const past = () => new Date(Date.now() - 2000);
const nowSafe = () => new Date(Date.now() - 500);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("publicProfiles").where("discoverable", "==", true).get());
  await assertFails(unauth.collection("chatRooms").where("discoverable", "==", true).get());
  await assertFails(unauth.collection("communityPosts").where("publicVisible", "==", true).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("User settings are strictly owner-only and reject ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      country: "USA",
      bio: "Learning Spanish and Japanese!",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      interests: ["Travel", "Art"],
      plusMember: false,
      themePreset: "SEA",
      darkMode: false,
      notificationsEnabled: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Bob cannot read or update Alice's settings
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: nowSafe(),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowSafe(),
    })
  );
});

test("Public profiles allow filtered discoverable list queries only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      country: "USA",
      bio: "Coffee & languages",
      nativeLanguage: "English",
      targetLanguage: "Japanese",
      interests: ["Travel", "Coffee"],
      avatarColorIndex: 0,
      plusMember: false,
      discoverable: true,
      online: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Bob's aligned list query succeeds
  await assertSucceeds(
    bobDb.collection("publicProfiles").where("discoverable", "==", true).get()
  );

  // Unfiltered list query fails
  await assertFails(bobDb.collection("publicProfiles").get());

  // Bob cannot overwrite Alice's profile
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      displayName: "Bob",
      updatedAt: nowSafe(),
    })
  );
});

test("Chat rooms and messages support direct member chats and discoverable native rooms", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create public native speaker room
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("native_spanish_1").set({
      title: "Spanish Cafe",
      roomType: "NATIVE",
      language: "Spanish",
      topic: "Daily expressions",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      discoverable: true,
      lastMessage: "Hola!",
      lastSenderName: "Alice",
      videoActiveCount: 1,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Public room query succeeds
  await assertSucceeds(
    bobDb.collection("chatRooms").where("discoverable", "==", true).get()
  );

  // Bob sends a translated message in the public room
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("native_spanish_1").collection("messages").doc("msg_1").set({
      roomId: "native_spanish_1",
      senderId: BOB_UID,
      senderName: "Bob",
      senderNativeLang: "English",
      englishText: "Good morning everyone!",
      translatedText: "¡Buenos días a todos!",
      targetLanguage: "Spanish",
      pronunciationNote: "BWEH-nohs DEE-ahs",
      memberUids: [ALICE_UID, BOB_UID],
      discoverable: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Aligned message query succeeds
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("native_spanish_1").collection("messages")
      .where("discoverable", "==", true).get()
  );

  // Create private direct chat
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("direct_alice_bob").set({
      title: "Alice & Bob",
      roomType: "DIRECT",
      language: "Japanese",
      topic: "Direct Practice",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      discoverable: false,
      lastMessage: "",
      lastSenderName: "",
      videoActiveCount: 0,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Aligned direct room query succeeds
  await assertSucceeds(
    bobDb.collection("chatRooms").where("memberUids", "array-contains", BOB_UID).get()
  );
});

test("Community posts allow public viewing and like toggling while blocking arbitrary mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorLang: "English",
      caption: "Kyoto watercolor sketch",
      translatedCaption: "京都の水彩スケッチ",
      mediaType: "ART",
      drawableKey: "art_showcase_1",
      likesCount: 0,
      likedByUids: [],
      publicVisible: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Public gallery query succeeds
  await assertSucceeds(
    bobDb.collection("communityPosts").where("publicVisible", "==", true).get()
  );

  // Bob likes the post
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_1").update({
      likesCount: 1,
      likedByUids: [BOB_UID],
      updatedAt: nowSafe(),
    })
  );

  // Bob cannot jump likesCount by +100
  await assertFails(
    bobDb.collection("communityPosts").doc("post_1").update({
      likesCount: 101,
      likedByUids: [BOB_UID],
      updatedAt: nowSafe(),
    })
  );

  // Bob cannot edit Alice's caption
  await assertFails(
    bobDb.collection("communityPosts").doc("post_1").update({
      caption: "Tampered",
      updatedAt: nowSafe(),
    })
  );
});

test("Open feed supports global/local-only writings, explicit reports, and 1-week bans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates a location-only writing post
  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("writing_local_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorLang: "English",
      caption: "Great coffee spot downtown!",
      translatedCaption: "¡Buen café en el centro!",
      mediaType: "TEXT",
      authorLocation: "Seattle, USA",
      locationScope: "LOCAL_ONLY",
      locationKey: "seattle_usa",
      likesCount: 0,
      likedByUids: [],
      reportCount: 0,
      reported: false,
      publicVisible: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice updates locationOnlyPosts preference on her user settings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      country: "Seattle, USA",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      locationOnlyPosts: true,
      themePreset: "TEAL",
      darkMode: false,
      notificationsEnabled: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Bob files an explicit content report against Alice's post
  const reportRef = bobDb.collection("contentReports").doc("report_1");
  await assertSucceeds(
    reportRef.set({
      reporterId: BOB_UID,
      targetType: "POST",
      targetId: "writing_local_1",
      targetAuthorId: ALICE_UID,
      reason: "Explicit or adult content",
      snippet: "Flagged snippet",
      status: "ACTIONED",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Bob immediately hides the reported post
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("writing_local_1").update({
      publicVisible: false,
      reported: true,
      reportCount: 1,
      hiddenReason: "Explicit or adult content",
      updatedAt: nowSafe(),
    })
  );

  // First-time ban creation (check whether update() on missing doc returns NOT_FOUND)
  const oneWeekLater = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
  await assertSucceeds(
    bobDb.collection("userModeration").doc(ALICE_UID).set({
      userId: ALICE_UID,
      bannedUntil: oneWeekLater,
      reason: "Reported post: Explicit or adult content",
      violationCount: 1,
      reportedBy: BOB_UID,
      lastReportId: "report_1",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice can read her own ban, cannot delete or clear it
  await assertSucceeds(aliceDb.collection("userModeration").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("userModeration").doc(ALICE_UID).delete());
  await assertFails(
    aliceDb.collection("userModeration").doc(ALICE_UID).update({
      bannedUntil: past(),
      violationCount: 2,
      reportedBy: ALICE_UID,
      reason: "Try to clear",
      updatedAt: nowSafe(),
    })
  );

  // Banned Alice is blocked server-side from posting new content
  await assertFails(
    aliceDb.collection("communityPosts").doc("writing_blocked").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorLang: "English",
      caption: "Trying to post while banned",
      mediaType: "TEXT",
      authorLocation: "Seattle, USA",
      locationScope: "GLOBAL",
      locationKey: "global",
      likesCount: 0,
      likedByUids: [],
      reportCount: 0,
      reported: false,
      publicVisible: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Second report increments violationCount cleanly
  await assertSucceeds(
    bobDb.collection("userModeration").doc(ALICE_UID).update({
      bannedUntil: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000 + 5000),
      reason: "Second violation",
      violationCount: 2,
      reportedBy: BOB_UID,
      lastReportId: "report_1",
      updatedAt: nowSafe(),
    })
  );
});

test("Account deletion query works for owner posts/profile while bans cannot be deleted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      interests: ["Books"],
      discoverable: true,
      online: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("alice_own_post").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      caption: "Hello world",
      mediaType: "TEXT",
      likesCount: 0,
      likedByUids: [],
      publicVisible: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice can query her own posts by authorId and delete her own profile/data
  await assertSucceeds(
    aliceDb.collection("communityPosts").where("authorId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("communityPosts").where("authorId", "==", ALICE_UID).get()
  );
  await assertSucceeds(aliceDb.collection("communityPosts").doc("alice_own_post").delete());
  await assertSucceeds(aliceDb.collection("publicProfiles").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("E2EE userKeys enforce owner writes, anti-scraping list, and encrypted DM envelopes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const samplePubKey = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA" + "A".repeat(320);

  // Alice publishes her own public key
  await assertSucceeds(
    aliceDb.collection("userKeys").doc(ALICE_UID).set({
      userId: ALICE_UID,
      publicKeyBase64: samplePubKey,
      keyFingerprint: "ABCD-1234-EF56-7890",
      keyAlgorithm: "RSA-2048-OAEP-SHA256",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Bob can get Alice's key by ID, but cannot list/scrape userKeys or overwrite Alice's key
  await assertSucceeds(bobDb.collection("userKeys").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("userKeys").get());
  await assertFails(
    bobDb.collection("userKeys").doc(ALICE_UID).update({
      publicKeyBase64: samplePubKey,
      keyFingerprint: "HIJACK",
      updatedAt: nowSafe(),
    })
  );

  // Alice cannot publish an unsupported weak algorithm
  await assertFails(
    aliceDb.collection("userKeys").doc(ALICE_UID).update({
      keyAlgorithm: "RSA-1024",
      updatedAt: nowSafe(),
    })
  );

  // Create direct room and send E2EE encrypted envelope
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("dm_e2ee_1").set({
      title: "Alice & Bob",
      roomType: "DIRECT",
      language: "Spanish",
      topic: "Private E2EE",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      discoverable: false,
      lastMessage: "Encrypted message (E2EE)",
      lastSenderName: "Alice",
      videoActiveCount: 0,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("dm_e2ee_1").collection("messages").doc("enc_msg_1").set({
      roomId: "dm_e2ee_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderNativeLang: "English",
      englishText: "[Encrypted message]",
      targetLanguage: "Spanish",
      encrypted: true,
      encryptionAlgo: "AES-256-GCM+RSA-OAEP-256",
      ciphertextBase64: "c2VjcmV0X2NpcGhlcnRleHQ=",
      ivBase64: "MTIzNDU2Nzg5MDEy",
      wrappedKeys: {
        [ALICE_UID]: "d3JhcHBlZF9hbGljZQ==",
        [BOB_UID]: "d3JhcHBlZF9ib2I=",
      },
      senderKeyFingerprint: "ABCD-1234-EF56-7890",
      memberUids: [ALICE_UID, BOB_UID],
      discoverable: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Bob (a participant) can read the encrypted message; Alice can delete her own key on account deletion
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("dm_e2ee_1").collection("messages").doc("enc_msg_1").get()
  );
  await assertSucceeds(aliceDb.collection("userKeys").doc(ALICE_UID).delete());
});

test("Shared private chat rooms support invite-code lookup, joining, prior messages, and revocation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates a private invite-only group room
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("shared_private_1").set({
      title: "Book Club Espanol",
      roomType: "NATIVE",
      language: "Spanish",
      topic: "Weekly reading",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      discoverable: false,
      inviteCode: "BOOK2026",
      lastMessage: "Welcome!",
      lastSenderName: "Alice",
      videoActiveCount: 0,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice sends a message before Bob joins
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("shared_private_1").collection("messages").doc("msg_pre_1").set({
      roomId: "shared_private_1",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderNativeLang: "English",
      englishText: "First chapter starts Monday!",
      targetLanguage: "Spanish",
      memberUids: [ALICE_UID],
      discoverable: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice publishes the invite code lookup record
  await assertSucceeds(
    aliceDb.collection("roomInvites").doc("BOOK2026").set({
      inviteCode: "BOOK2026",
      roomId: "shared_private_1",
      title: "Book Club Espanol",
      roomType: "NATIVE",
      language: "Spanish",
      discoverable: false,
      createdBy: ALICE_UID,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Anti-scraping: Bob cannot list /roomInvites, but can fetch the exact code he received
  await assertFails(bobDb.collection("roomInvites").get());
  await assertSucceeds(bobDb.collection("roomInvites").doc("BOOK2026").get());

  // Before joining, Bob cannot read private messages
  await assertFails(
    bobDb.collection("chatRooms").doc("shared_private_1").collection("messages")
      .where("roomId", "==", "shared_private_1").get()
  );

  // Bob joins by adding ONLY his own UID to memberUids
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("shared_private_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: nowSafe(),
    })
  );

  // After joining, Bob can read Alice's earlier message in the shared room
  await assertSucceeds(
    bobDb.collection("chatRooms").doc("shared_private_1").collection("messages")
      .where("roomId", "==", "shared_private_1").get()
  );

  // Cannot create a /roomInvite pointing to a DIRECT E2EE chat room
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("direct_locked_1").set({
      title: "Private DM",
      roomType: "DIRECT",
      language: "Spanish",
      topic: "1:1",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID],
      discoverable: false,
      inviteCode: "NOINVITE",
      lastMessage: "",
      lastSenderName: "Alice",
      videoActiveCount: 0,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(
    aliceDb.collection("roomInvites").doc("NOINVITE").set({
      inviteCode: "NOINVITE",
      roomId: "direct_locked_1",
      title: "Private DM",
      roomType: "DIRECT",
      language: "Spanish",
      discoverable: false,
      createdBy: ALICE_UID,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Creator can revoke the invite code
  await assertSucceeds(aliceDb.collection("roomInvites").doc("BOOK2026").delete());
});

test("Recovery vaults enforce owner writes, anti-scraping list, and strong PBKDF2 params", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const validVault = {
    vaultId: "REC7K3MP",
    ownerUid: ALICE_UID,
    recoveryType: "CODE",
    kdfAlgo: "PBKDF2-HMAC-SHA256",
    kdfIterations: 120000,
    verifierSaltBase64: "c2FsdF8xNl9ieXRlc19hYmM=",
    verifierHashBase64: "aGFzaF8zMl9ieXRlc19hYmNkZWZnaGlqa2xtbm9wcXJzdHV2",
    backupSaltBase64: "YmFja3VwX3NhbHRfMTZfYnl0ZQ==",
    backupIvBase64: "MTIzNDU2Nzg5MDEy",
    encryptedBackupBase64: "ZW5jcnlwdGVkX2pzb25fcGF5bG9hZA==",
    recoveryHint: "Notebook inside desk",
    createdAt: past(),
    updatedAt: past(),
  };

  // Alice creates her recovery vault
  await assertSucceeds(aliceDb.collection("recoveryVaults").doc("REC7K3MP").set(validVault));

  // Bob can fetch by exact vault ID (to decrypt with secret), but CANNOT list/scrape or overwrite/delete
  await assertSucceeds(bobDb.collection("recoveryVaults").doc("REC7K3MP").get());
  await assertFails(bobDb.collection("recoveryVaults").get());
  await assertFails(
    bobDb.collection("recoveryVaults").doc("REC7K3MP").update({
      recoveryHint: "Hijacked",
      updatedAt: nowSafe(),
    })
  );
  await assertFails(bobDb.collection("recoveryVaults").doc("REC7K3MP").delete());

  // Weak PBKDF2 iteration count rejected
  await assertFails(
    aliceDb.collection("recoveryVaults").doc("REC7K3MP").update({
      kdfIterations: 1000,
      updatedAt: nowSafe(),
    })
  );

  // Alice can store recovery metadata on her own settings & delete her vault
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      recoveryVaultId: "REC7K3MP",
      recoveryType: "CODE",
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(aliceDb.collection("recoveryVaults").doc("REC7K3MP").delete());
});

test("Verified app controller (analyistai@gmail.com) gets moderation oversight without private data access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const controllerDb = testEnv
    .authenticatedContext("controller_uid", {
      email: "analyistai@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unverifiedControllerDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "analyistai@gmail.com",
      email_verified: false,
    })
    .firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      createdAt: past(),
      updatedAt: past(),
    });
    await db.collection("communityPosts").doc("post_ctrl_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      caption: "Needs moderation review",
      mediaType: "TEXT",
      likesCount: 0,
      likedByUids: [],
      publicVisible: false,
      reported: true,
      reportCount: 1,
      hiddenReason: "Reported",
      createdAt: past(),
      updatedAt: past(),
    });
    await db.collection("contentReports").doc("rep_ctrl_1").set({
      reporterId: BOB_UID,
      targetType: "POST",
      targetId: "post_ctrl_1",
      targetAuthorId: ALICE_UID,
      reason: "Explicit content",
      status: "OPEN",
      createdAt: past(),
      updatedAt: past(),
    });
    await db.collection("userModeration").doc(ALICE_UID).set({
      userId: ALICE_UID,
      bannedUntil: new Date(Date.now() + 3 * 24 * 60 * 60 * 1000),
      reason: "Explicit content",
      violationCount: 1,
      reportedBy: BOB_UID,
      createdAt: past(),
      updatedAt: past(),
    });
  });

  // Unverified spoofed email is blocked
  await assertFails(unverifiedControllerDb.collection("contentReports").doc("rep_ctrl_1").get());
  await assertFails(unverifiedControllerDb.collection("communityPosts").doc("post_ctrl_1").delete());

  // Verified controller can review reports, list moderation, and action/delete reported posts
  await assertSucceeds(controllerDb.collection("contentReports").get());
  await assertSucceeds(
    controllerDb.collection("contentReports").doc("rep_ctrl_1").update({
      status: "ACTIONED",
      updatedAt: nowSafe(),
    })
  );
  await assertSucceeds(controllerDb.collection("userModeration").get());
  await assertSucceeds(controllerDb.collection("communityPosts").doc("post_ctrl_1").get());
  await assertSucceeds(controllerDb.collection("communityPosts").doc("post_ctrl_1").delete());

  // Verified controller CANNOT read private user settings
  await assertFails(controllerDb.collection("users").doc(ALICE_UID).get());
  // Alice still cannot list all reports
  await assertFails(aliceDb.collection("contentReports").get());
});

test("Ordinary users cannot self-grant plusMember; receipts are append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const controllerDb = testEnv
    .authenticatedContext("controller_uid", {
      email: "analyistai@gmail.com",
      email_verified: true,
    })
    .firestore();

  // Alice cannot create her profile with plusMember: true
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice creates free profile normally
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Alice cannot self-escalate plusMember to true
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plusMember: true,
      updatedAt: nowSafe(),
    })
  );

  // Verified controller can grant plusMember (mirroring server RTDN webhook)
  await assertSucceeds(
    controllerDb.collection("users").doc(ALICE_UID).update({
      plusMember: true,
      updatedAt: nowSafe(),
    })
  );

  // Alice can log her Google Play subscription receipt once, but cannot modify or delete it
  const receiptRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subscriptionReceipts")
    .doc("rcpt_hash_123456");
  await assertSucceeds(
    receiptRef.set({
      userId: ALICE_UID,
      productId: "lingualink_plus_monthly",
      purchaseToken: "play_token_abcdef1234567890",
      orderId: "GPA.1234-5678-9012",
      acknowledged: true,
      autoRenewing: true,
      purchaseTimeMillis: Date.now(),
      createdAt: past(),
    })
  );
  await assertFails(receiptRef.update({ autoRenewing: false }));
  await assertFails(receiptRef.delete());
});

test("Saved profiles and saved posts are strictly owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const savedProfileRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("savedProfiles")
    .doc(BOB_UID);
  await assertSucceeds(
    savedProfileRef.set({
      userId: ALICE_UID,
      peerId: BOB_UID,
      displayName: "Bob",
      country: "Japan",
      bio: "Practice English & Japanese",
      nativeLanguage: "Japanese",
      targetLanguage: "English",
      interests: ["Travel"],
      avatarColorIndex: 2,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(savedProfileRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedProfiles").doc(BOB_UID).get());
  await assertSucceeds(savedProfileRef.delete());

  const savedPostRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("savedPosts")
    .doc("post_saved_1");
  await assertSucceeds(
    savedPostRef.set({
      userId: ALICE_UID,
      postId: "post_saved_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorLang: "Japanese",
      caption: "Great study tip!",
      mediaType: "TEXT",
      locationScope: "GLOBAL",
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(savedPostRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_saved_1").get());
  await assertFails(savedPostRef.update({ caption: "Tampered" }));
  await assertSucceeds(savedPostRef.delete());
});

test("Friends list is owner-only, reposts increment safely, and socialLinks validate keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner-only friends subcollection
  const friendRef = aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID);
  await assertSucceeds(
    friendRef.set({
      userId: ALICE_UID,
      peerId: BOB_UID,
      displayName: "Bob",
      country: "Japan",
      bio: "Language buddy",
      nativeLanguage: "Japanese",
      targetLanguage: "English",
      interests: ["Travel"],
      avatarColorIndex: 1,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(friendRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).get());
  await assertFails(friendRef.update({ displayName: "Edited" }));
  await assertSucceeds(friendRef.delete());

  // Repost metadata & +1 counter increment
  const origPostRef = aliceDb.collection("communityPosts").doc("post_orig_1");
  await assertSucceeds(
    origPostRef.set({
      authorId: ALICE_UID,
      authorName: "Alice",
      caption: "Morning phrase practice!",
      mediaType: "TEXT",
      likesCount: 0,
      likedByUids: [],
      repostsCount: 0,
      publicVisible: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_repost_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      caption: "Morning phrase practice!",
      mediaType: "TEXT",
      repostedFromPostId: "post_orig_1",
      repostedFromAuthorName: "Alice",
      likesCount: 0,
      likedByUids: [],
      repostsCount: 0,
      publicVisible: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_orig_1").update({
      repostsCount: 1,
      updatedAt: nowSafe(),
    })
  );
  await assertFails(
    bobDb.collection("communityPosts").doc("post_orig_1").update({
      repostsCount: 5,
      updatedAt: nowSafe(),
    })
  );

  // socialLinks allowed keys validation
  const aliceUserRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(
    aliceUserRef.set({
      userId: ALICE_UID,
      displayName: "Alice",
      nativeLanguage: "English",
      targetLanguage: "Spanish",
      plusMember: false,
      socialLinks: { instagram: "https://instagram.com/alice" },
      showSocialLinksPublic: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(
    aliceUserRef.update({
      socialLinks: { unknownplatform: "https://evil.example/x" },
      updatedAt: nowSafe(),
    })
  );
});
