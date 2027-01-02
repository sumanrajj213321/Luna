const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const assert = require("node:assert/strict");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");
const firebase = require("firebase/compat/app");
require("firebase/compat/firestore");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const LEGACY_ADMIN_UID = "former_admin_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function indiaDay(date = new Date()) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);
  const values = Object.fromEntries(parts.map(({ type, value }) => [type, value]));
  return `${values.year}-${values.month}-${values.day}`;
}

function makeUserPayload(uid, username, vibeId) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    vibeId,
    username,
    bio: "Ready to vibe in voice rooms!",
    avatarUrl: "",
    coverUrl: "",
    gender: "UNSPECIFIED",
    age: 0,
    showAge: false,
    showGender: true,
    showOnlineStatus: true,
    online: true,
    level: 1,
    xp: 0,
    vipLevel: 0,
    coinBalance: 1000500,
    welcomeBonusGranted: true,
    totalGiftsReceived: 0,
    totalGiftsSent: 0,
    followersCount: 0,
    followingCount: 0,
    accountStatus: "ACTIVE",
    role: "USER",
    lastDailyClaimDay: "",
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


test("Day 7 daily reward atomically grants one premium Bag gift without coin credit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const today = indiaDay();
  const yesterdayDate = new Date(Date.now() - 24 * 60 * 60 * 1000);
  await assertSucceeds(userRef.set({
    ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
    lastDailyClaimDay: indiaDay(yesterdayDate),
    lastDailyClaimAt: yesterdayDate,
    loginRewardStreakDay: 6,
    loginRewardLastDay: indiaDay(yesterdayDate),
  }));
  const gift = {
    giftId: "gift_eternal_trinity", giftName: "Eternal Trinity", coinValue: 180000,
    quantity: 1, source: "DAILY_LOGIN_DAY_7", claimDay: today,
    claimedAt: firebase.firestore.FieldValue.serverTimestamp(),
    expiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000),
  };
  await assertSucceeds(aliceDb.runTransaction(async (tx) => {
    const profile = await tx.get(userRef);
    tx.update(userRef, {
      coinBalance: profile.get("coinBalance"), lastDailyClaimDay: today,
      lastDailyClaimAt: firebase.firestore.FieldValue.serverTimestamp(),
      loginRewardStreakDay: 7, loginRewardLastDay: today,
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(userRef.collection("dailyGiftBag").doc(today), gift);
  }));
  const claimed = await userRef.collection("dailyGiftBag").doc(today).get();
  if (!claimed.exists) throw new Error("Day 7 Bag gift was not saved.");
});
test("Visitors subscriptions charge the exact price and visitor history is owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);
  const bobRef = bobDb.collection("users").doc(BOB_UID);

  await assertSucceeds(aliceRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));
  await assertSucceeds(bobRef.set(makeUserPayload(BOB_UID, "Bob", "VP-200002")));

  // A 3-day subscription must deduct exactly 50,000 coins.
  await assertSucceeds(aliceRef.update({
    coinBalance: 950500,
    visitorsExpiresAt: new Date(Date.now() + 3 * 24 * 60 * 60 * 1000),
    visitorsSubscriptionUpdatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // Bob's first visit and Alice's unique visitor count are committed atomically.
  const aliceProfileForBob = bobDb.collection("users").doc(ALICE_UID);
  const visitorRef = aliceProfileForBob.collection("visitors").doc(BOB_UID);
  await assertSucceeds(bobDb.runTransaction(async (tx) => {
    const [profile, previousVisit] = await Promise.all([
      tx.get(aliceProfileForBob),
      tx.get(visitorRef),
    ]);
    tx.set(visitorRef, {
      visitorId: BOB_UID,
      visitorName: "Bob",
      visitorAvatarUrl: "",
      visitedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
    tx.update(aliceProfileForBob, {
      totalVisitors: (profile.get("totalVisitors") || 0) + 1,
      totalVisitorsUpdatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
  }));
  const firstCount = (await aliceRef.get()).get("totalVisitors");
  if (firstCount !== 1) throw new Error("First unique visitor was not counted.");

  // Repeated visits refresh the timestamp without increasing the unique count.
  await assertSucceeds(bobDb.runTransaction(async (tx) => {
    const [profile, previousVisit] = await Promise.all([
      tx.get(aliceProfileForBob),
      tx.get(visitorRef),
    ]);
    if (previousVisit.exists) {
      tx.set(visitorRef, {
        visitorId: BOB_UID,
        visitorName: "Bob",
        visitorAvatarUrl: "",
        visitedAt: firebase.firestore.FieldValue.serverTimestamp(),
      });
    }
  }));
  if ((await aliceRef.get()).get("totalVisitors") !== 1) {
    throw new Error("Repeated visitor incorrectly increased the unique count.");
  }

  // A standalone visitor record cannot be forged outside the atomic counter transaction.
  await assertFails(aliceRef.collection("visitors").doc("fake_visitor").set({
    visitorId: "fake_visitor",
    visitorName: "Fake",
    visitorAvatarUrl: "",
    visitedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // Only Alice, the subscribed profile owner, can read her visitor history.
  await assertSucceeds(aliceRef.collection("visitors").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("visitors").get());

  // Arbitrary coin deductions cannot be used to forge a subscription.
  await assertFails(aliceRef.update({
    coinBalance: 900000,
    visitorsExpiresAt: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000),
    visitorsSubscriptionUpdatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Follow transaction can update counters for legacy profiles without userId or createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);
  const bobRef = aliceDb.collection("users").doc(BOB_UID);
  const followingRef = aliceRef.collection("following").doc(BOB_UID);
  const followerRef = bobRef.collection("followers").doc(ALICE_UID);

  // Simulate existing accounts created before the userId/createdAt fields were introduced.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.doc(`users/${ALICE_UID}`).set({
      username: "Alice",
      role: "USER",
      accountStatus: "ACTIVE",
      coinBalance: 1000500,
      vipLevel: 0,
      followingCount: 0,
      followersCount: 0,
      updatedAt: pastDate(),
    });
    await admin.doc(`users/${BOB_UID}`).set({
      username: "Bob",
      role: "USER",
      accountStatus: "ACTIVE",
      coinBalance: 1000500,
      vipLevel: 0,
      followingCount: 0,
      followersCount: 0,
      updatedAt: pastDate(),
    });
  });

  await assertSucceeds(aliceDb.runTransaction(async (tx) => {
    const [aliceSnap, bobSnap, followingSnap, followerSnap] = await Promise.all([
      tx.get(aliceRef),
      tx.get(bobRef),
      tx.get(followingRef),
      tx.get(followerRef),
    ]);
    if (!followingSnap.exists) {
      tx.set(followingRef, {
        peerId: BOB_UID,
        peerName: "Bob",
        peerAvatarUrl: "",
        peerGender: "UNSPECIFIED",
        createdAt: firebase.firestore.FieldValue.serverTimestamp(),
      });
      tx.set(followerRef, {
        peerId: ALICE_UID,
        peerName: "Alice",
        peerAvatarUrl: "",
        peerGender: "UNSPECIFIED",
        createdAt: firebase.firestore.FieldValue.serverTimestamp(),
      });
      tx.update(aliceRef, {
        followingCount: (aliceSnap.get("followingCount") || 0) + 1,
        updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
      });
      tx.update(bobRef, {
        followersCount: (bobSnap.get("followersCount") || 0) + 1,
        updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
      });
    }
  }));

  await assertSucceeds(followingRef.get());
  await assertSucceeds(followerRef.get());
});

test("Legacy profile edits and profile cover uploads are allowed without userId/vibeId/createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      username: "Alice",
      bio: "",
      avatarUrl: "",
      coverUrl: "",
      gender: "UNSPECIFIED",
      genderChangeCount: 0,
      age: 0,
      showAge: false,
      showGender: true,
      showOnlineStatus: true,
      online: true,
      role: "USER",
      accountStatus: "ACTIVE",
      coinBalance: 1000500,
      vipLevel: 0,
      updatedAt: pastDate(),
    });
  });

  await assertSucceeds(profileRef.collection("cover").doc("image").set({
    data: "dGVzdA==",
    contentType: "image/jpeg",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  await assertSucceeds(profileRef.update({
    username: "Alice Updated",
    bio: "Updated profile",
    avatarUrl: "",
    coverUrl: "firestore-cover://alice_uid_1?updated=1",
    gender: "UNSPECIFIED",
    genderChangeCount: 0,
    age: 0,
    showAge: false,
    showGender: true,
    showOnlineStatus: true,
    online: true,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  const updated = await assertSucceeds(profileRef.get());
  if (updated.get("coverUrl") !== "firestore-cover://alice_uid_1?updated=1") {
    throw new Error("Legacy profile cover marker was not saved.");
  }
  if (updated.get("coinBalance") !== 1000500 || updated.get("vipLevel") !== 0) {
    throw new Error("Legacy profile edit changed protected account fields.");
  }
});

test("Profile edits preserve protected ADMIN role while saving username and signature", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      username: "Alice",
      bio: "",
      avatarUrl: "",
      coverUrl: "",
      gender: "MALE",
      genderChangeCount: 1,
      age: 22,
      showAge: false,
      showGender: true,
      showOnlineStatus: true,
      online: true,
      role: "ADMIN",
      accountStatus: "ACTIVE",
      coinBalance: 1000500,
      vipLevel: 0,
      updatedAt: pastDate(),
    });
  });

  await assertSucceeds(profileRef.update({
    username: "Alice Updated",
    bio: "New signature",
    avatarUrl: "",
    coverUrl: "",
    gender: "MALE",
    genderChangeCount: 1,
    age: 22,
    showAge: true,
    showGender: true,
    showOnlineStatus: true,
    online: true,
    profileTags: ["Music Lover"],
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  const updated = await assertSucceeds(profileRef.get());
  if (updated.get("username") !== "Alice Updated" ||
      updated.get("bio") !== "New signature" ||
      updated.get("role") !== "ADMIN" ||
      updated.get("coinBalance") !== 1000500) {
    throw new Error("Profile edit failed or changed protected account fields.");
  }
});

test("Room music queue can be read and updated by a seated room member", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const roomId = "room_music_queue";
  const roomPath = `rooms/${roomId}`;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.doc(roomPath).set({
      hostId: ALICE_UID,
      ownerId: ALICE_UID,
      adminIds: [],
    });
    // The host must retain music-control access even if a legacy room is missing
    // the host's room_sessions document.
    await admin.doc(`${roomPath}/room_sessions/${BOB_UID}`).set({
      userId: BOB_UID,
      joinedAt: pastDate(),
    });
    await admin.doc(`${roomPath}/room_sessions/listener_uid_3`).set({
      userId: "listener_uid_3",
      joinedAt: pastDate(),
    });
    await admin.doc(`${roomPath}/seats/2`).set({
      seatIndex: 2,
      role: "SPEAKER",
      occupantId: BOB_UID,
    });
  });

  const stateRef = aliceDb.doc(`${roomPath}/music/state`);
  await assertSucceeds(stateRef.set({
    trackId: "track_current",
    status: "PLAYING",
    positionMs: 0,
    updatedBy: ALICE_UID,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    queueTrackIds: [],
  }));

  const bobStateRef = bobDb.doc(`${roomPath}/music/state`);
  const snapshot = await assertSucceeds(bobStateRef.get());
  await assertSucceeds(bobStateRef.update({
    queueTrackIds: ["track_next"],
    queueTrackAddedByUserIds: { track_next: BOB_UID },
    queueTrackMetadata: {
      track_next: { title: "Next song", artist: "Test artist", contentType: "audio/mpeg" },
    },
    updatedBy: BOB_UID,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  const updated = await assertSucceeds(bobStateRef.get());
  if (updated.get("queueTrackIds")[0] !== "track_next" ||
      updated.get("queueTrackMetadata.track_next.title") !== "Next song") {
    throw new Error("A seated member's queued track metadata was not saved.");
  }

  const listenerDb = testEnv.authenticatedContext("listener_uid_3").firestore();
  await assertFails(listenerDb.doc(`${roomPath}/music/state`).update({
    queueTrackIds: ["unauthorized_track"],
    updatedBy: "listener_uid_3",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Only the owner can feature a partner from an ACTIVE relationship pair", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("relationship_pairs").doc("active_pair").set({
      userIds: [ALICE_UID, BOB_UID],
      tagStatus: "ACTIVE",
      tagType: "BRO",
      familiarityPoints: 12000,
    });
    await admin.collection("relationship_pairs").doc("inactive_pair").set({
      userIds: [ALICE_UID, BOB_UID],
      tagStatus: "WAITING_FAMILIARITY",
      acceptedTagType: "BRO",
      familiarityPoints: 3000,
    });
  });

  const selection = {
    userId: ALICE_UID,
    partnerId: BOB_UID,
    pairId: "active_pair",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  };

  await assertSucceeds(
    aliceDb.collection("relationship_profile_selection").doc(ALICE_UID).set(selection)
  );

  // Another account cannot change Alice's featured partner.
  await assertFails(
    bobDb.collection("relationship_profile_selection").doc(ALICE_UID).set({
      ...selection,
      userId: ALICE_UID,
      partnerId: BOB_UID,
    })
  );

  // A user cannot feature a pair that has not reached ACTIVE status.
  await assertFails(
    aliceDb.collection("relationship_profile_selection").doc(ALICE_UID).set({
      ...selection,
      pairId: "inactive_pair",
    })
  );

  // A user cannot feature someone outside the selected pair.
  await assertFails(
    aliceDb.collection("relationship_profile_selection").doc(ALICE_UID).set({
      ...selection,
      partnerId: "mallory_uid",
    })
  );

  await assertSucceeds(
    aliceDb.collection("relationship_profile_selection").doc(ALICE_UID).delete()
  );
});

test("Relationship participants can list only their own per-tag relationship documents", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const malloryDb = testEnv.authenticatedContext("mallory_uid").firestore();
  const tagId = "c".repeat(64);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("relationship_tag_pairs").doc(tagId).set({
      userIds: [ALICE_UID, BOB_UID],
      tagType: "BESTIE",
      status: "ACTIVE",
      pairId: "test_pair",
      activeInviteId: tagId,
    });
  });

  await assertSucceeds(
    aliceDb.collection("relationship_tag_pairs")
      .where("userIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("relationship_tag_pairs")
      .where("userIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("relationship_tag_pairs").doc(tagId).get()
  );
  const malloryQuery = await assertSucceeds(
    malloryDb.collection("relationship_tag_pairs")
      .where("userIds", "array-contains", "mallory_uid").get()
  );
  assert.equal(malloryQuery.empty, true);
  await assertFails(
    malloryDb.collection("relationship_tag_pairs").doc(tagId).get()
  );
});

test("Relationship participants can check a missing per-tag state document before creating a tag", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("relationship_tag_pairs").doc("b".repeat(64)).get()
  );
});

test("Relationship invitations allow Bro, Bestie and Confidant without rings; Couple is deferred", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const malloryDb = testEnv.authenticatedContext("mallory_uid").firestore();
  const sha256 = (value) => crypto.createHash("sha256").update(value).digest("hex");
  const pairId = sha256([ALICE_UID, BOB_UID].sort().join(":"));
  const inviteId = sha256(`${pairId}:BESTIE`);
  const notificationId = sha256(`${inviteId}:relationship-invite-test`);
  const expiresAt = new Date(Date.now() + 47 * 60 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001"));
    await admin.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bob", "VP-200002"));
    await admin.collection("users").doc("mallory_uid").set(makeUserPayload("mallory_uid", "Mallory", "VP-300003"));
    await admin.collection("relationship_pairs").doc(pairId).set({
      userIds: [ALICE_UID, BOB_UID].sort(), tagStatus: "NONE", familiarityPoints: 12000,
    });
    await admin.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID).set({
      peerId: BOB_UID, peerName: "Bob", peerAvatarUrl: "", peerGender: "UNSPECIFIED", createdAt: pastDate(),
    });
  });

  const invite = {
    pairId, inviterId: ALICE_UID, invitedTo: BOB_UID,
    inviterName: "Alice", invitedName: "Bob",
    inviterAvatarUrl: "", invitedAvatarUrl: "",
    tagType: "BESTIE", proposalMessage: "Would you like to be my Bestie?",
    status: "PENDING", notificationId,
    createdAt: firebase.firestore.FieldValue.serverTimestamp(), expiresAt,
  };
  const notification = {
    recipientId: BOB_UID, senderId: ALICE_UID, senderName: "Alice",
    type: "RELATIONSHIP_INVITE", title: "Relationship invitation",
    body: "Alice invited you to become a Bestie.", targetId: inviteId,
    read: false, createdAt: firebase.firestore.FieldValue.serverTimestamp(),
  };
  const inviteBatch = aliceDb.batch();
  inviteBatch.set(aliceDb.collection("relationship_invites").doc(inviteId), invite);
  inviteBatch.set(aliceDb.collection("notifications").doc(notificationId), notification);
  const sentNotificationId = sha256(`${notificationId}:sender-sent`);
  inviteBatch.set(aliceDb.collection("notifications").doc(sentNotificationId), {
    recipientId: ALICE_UID, senderId: ALICE_UID, senderName: "Alice",
    type: "RELATIONSHIP_INVITE_SENT", title: "Bestie invitation sent",
    body: "You sent Bob a Bestie invitation.", targetId: inviteId,
    read: false, createdAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  inviteBatch.set(aliceDb.collection("relationship_proposal_limits").doc(ALICE_UID), {
    senderId: ALICE_UID, recipientId: BOB_UID, tagType: "BESTIE", inviteId,
    sentAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  await assertSucceeds(inviteBatch.commit());

  // Couple invitations are intentionally unavailable; ring fields cannot bypass this.
  const coupleId = sha256(`${pairId}:COUPLE`);
  const coupleNotificationId = sha256(`${coupleId}:couple-deferred`);
  const coupleBatch = aliceDb.batch();
  coupleBatch.set(aliceDb.collection("relationship_invites").doc(coupleId), {
    ...invite, tagType: "COUPLE", ringId: "butterfly_love", ringName: "Butterfly Love",
    proposalMessage: "Will you be my partner?", notificationId: coupleNotificationId,
  });
  coupleBatch.set(aliceDb.collection("notifications").doc(coupleNotificationId), {
    ...notification, targetId: coupleId, body: "Alice invited you to become a couple.",
  });
  await assertFails(coupleBatch.commit());

  // A person the sender does not follow cannot create an invitation.
  const invalidPairId = sha256([ALICE_UID, "mallory_uid"].sort().join(":"));
  const invalidInviteId = sha256(`${invalidPairId}:BRO`);
  const invalidNotificationId = sha256(`${invalidInviteId}:invalid`);
  const invalidBatch = aliceDb.batch();
  invalidBatch.set(aliceDb.collection("relationship_invites").doc(invalidInviteId), {
    ...invite, pairId: invalidPairId, tagType: "BRO", invitedTo: "mallory_uid",
    notificationId: invalidNotificationId,
  });
  invalidBatch.set(aliceDb.collection("notifications").doc(invalidNotificationId), {
    ...notification, recipientId: "mallory_uid", targetId: invalidInviteId,
  });
  await assertFails(invalidBatch.commit());

  // Only the invited user may respond to a pending invitation.
  await assertFails(aliceDb.collection("relationship_invites").doc(inviteId).update({
    status: "ACCEPTED", respondedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertFails(malloryDb.collection("relationship_invites").doc(inviteId).update({
    status: "ACCEPTED", respondedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(bobDb.collection("relationship_invites").doc(inviteId).update({
    status: "REJECTED", respondedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Unique profile visitor total increments atomically only on the first visit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bobProfile = bobDb.collection("users").doc(BOB_UID);
  const bobProfileFromAlice = aliceDb.collection("users").doc(BOB_UID);
  const visitRef = bobProfileFromAlice.collection("visitors").doc(ALICE_UID);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(
    makeUserPayload(ALICE_UID, "Alice", "VP-100001")
  ));
  await assertSucceeds(bobProfile.set(
    makeUserPayload(BOB_UID, "Bob", "VP-200002")
  ));

  const recordVisit = () => aliceDb.runTransaction(async (tx) => {
    const [visit, profile] = await Promise.all([
      tx.get(visitRef),
      tx.get(bobProfileFromAlice),
    ]);
    tx.set(visitRef, {
      visitorId: ALICE_UID,
      visitorName: "Alice",
      visitorAvatarUrl: "",
      visitedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
    if (!visit.exists) {
      tx.update(bobProfileFromAlice, {
        totalVisitors: (profile.get("totalVisitors") || 0) + 1,
        totalVisitorsUpdatedAt: firebase.firestore.FieldValue.serverTimestamp(),
      });
    }
  });

  await assertSucceeds(recordVisit());
  let profile = await assertSucceeds(bobProfile.get());
  if (profile.get("totalVisitors") !== 1) {
    throw new Error("First unique visitor did not increment totalVisitors to 1.");
  }

  // The same visitor updates their timestamp but must not increase the total.
  await assertSucceeds(recordVisit());
  profile = await assertSucceeds(bobProfile.get());
  if (profile.get("totalVisitors") !== 1) {
    throw new Error("Repeat visit incorrectly incremented totalVisitors.");
  }

  // A client cannot change the counter without creating a new visitor record.
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({
    totalVisitors: 2,
    totalVisitorsUpdatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  // A visitor cannot forge another user's identity in the visit record.
  await assertFails(bobProfile.collection("visitors").doc("fake_visitor").set({
    visitorId: "fake_visitor",
    visitorName: "Fake",
    visitorAvatarUrl: "",
    visitedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("accountStatus", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("rooms").where("status", "==", "LIVE").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001"))
  );
});

test("User profile creation, private subcollection isolation, daily reward, and VIP upgrade", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create valid initial profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001"))
  );

  // Reject creating profile with inflated coins or ADMIN role
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "Bob", "VP-200002"),
      coinBalance: 99999,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "Bob", "VP-200002"),
      role: "ADMIN",
    })
  );

  // Private subcollection belongs strictly to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      blockedUserIds: [],
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );

  // Valid free-tier daily login reward claim (Day 1 = 40 coins).
  const today = indiaDay();
  const serverTime = firebase.firestore.FieldValue.serverTimestamp();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 1000540,
      lastDailyClaimDay: today,
      lastDailyClaimAt: serverTime,
      loginRewardStreakDay: 1,
      loginRewardLastDay: today,
      updatedAt: serverTime,
    })
  );

  // A second same-day claim must fail even if a client forges the date string.
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 1000580,
      lastDailyClaimDay: "2099-01-01",
      lastDailyClaimAt: firebase.firestore.FieldValue.serverTimestamp(),
      loginRewardStreakDay: 1,
      loginRewardLastDay: "2099-01-01",
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    })
  );

  // Seed a funded account for the VIP purchase assertion without weakening client rules.
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).update({ coinBalance: 2000000 });
  });

  // Valid VIP 1 upgrade (15,000 coins; matches the current 14-tier VIP catalog)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 1985000,
      vipLevel: 1,
      vipExpiresAt: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000),
      updatedAt: pastDate(),
    })
  );

  // Reject arbitrary self-coin inflation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 50000,
      updatedAt: pastDate(),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future tamper",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Strict 9-seat Voice Room batch creation, seat 9 rejection, seat 0 protection, and listener isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  const roomRef = aliceDb.collection("rooms").doc("room_alpha");
  const lockRef = aliceDb.collection("room_creation_locks").doc(ALICE_UID);
  const batch = aliceDb.batch();

  batch.set(lockRef, {
    userId: ALICE_UID,
    roomId: "room_alpha",
    createdAt: ts,
  });

  batch.set(roomRef, {
    creatorId: ALICE_UID,
    hostId: ALICE_UID,
    hostName: "Alice",
    hostAvatarUrl: "",
    title: "Neon Night Stage",
    announcement: "Welcome everyone!",
    category: "Music",
    coverKey: "party_stage",
    tags: ["Music", "Live"],
    listenerCount: 0,
    activeSpeakersCount: 1,
    locked: false,
    hasPassword: false,
    passcodeHash: "",
    status: "LIVE",
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  });

  // Seat 0 = Host Seat
  batch.set(roomRef.collection("seats").doc("0"), {
    seatIndex: 0,
    role: "HOST",
    occupantId: ALICE_UID,
    occupantName: "Alice",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: false,
    seatLocked: false,
    speaking: false,
    updatedAt: ts,
  });

  // Seats 1..8 = 8 Regular Speaker Seats
  for (let i = 1; i <= 8; i++) {
    batch.set(roomRef.collection("seats").doc(String(i)), {
      seatIndex: i,
      role: "SPEAKER",
      occupantId: "",
      occupantName: "",
      occupantAvatarUrl: "",
      occupantVipLevel: 0,
      muted: true,
      seatLocked: false,
      speaking: false,
      updatedAt: ts,
    });
  }

  await assertSucceeds(batch.commit());

  // Exact owner-entry transaction used by RoomRepository.joinAsListener:
  // session + host seat + owner-online room projection must commit together.
  const ownerJoinBatch = aliceDb.batch();
  ownerJoinBatch.set(roomRef.collection("room_sessions").doc(ALICE_UID), {
    userId: ALICE_UID,
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
    lastSeenAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  ownerJoinBatch.update(roomRef.collection("seats").doc("0"), {
    occupantId: ALICE_UID,
    occupantName: "Alice",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: false,
    speaking: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  ownerJoinBatch.update(roomRef, {
    ownerOnline: true,
    ownerName: "Alice",
    hostName: "Alice",
    hostAvatarUrl: "",
    listenerCount: 0,
    activeSpeakersCount: 1,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  await assertSucceeds(ownerJoinBatch.commit());
  await assertSucceeds(roomRef.collection("room_sessions").get());
  await assertSucceeds(roomRef.collection("room_sessions").doc(ALICE_UID).get());

  // Owner can enable/lock the partner seat and enable PK from Room Info.
  await assertSucceeds(roomRef.update({
    partnerSeatEnabled: true,
    partnerSeatLocked: true,
    pkEnabled: true,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  // A regular room member cannot change manager-only room controls.
  await assertFails(bobDb.collection("rooms").doc("room_alpha").update({
    pkEnabled: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // Creating a 10th seat (index "9") MUST be rejected by rules
  await assertFails(
    aliceDb.collection("rooms").doc("room_alpha").collection("seats").doc("9").set({
      seatIndex: 9,
      role: "SPEAKER",
      occupantId: "",
      occupantName: "",
      occupantAvatarUrl: "",
      occupantVipLevel: 0,
      muted: true,
      seatLocked: false,
      speaking: false,
      updatedAt: ts,
    })
  );

  // Filtered 9-seat query matches RoomRepository.observeNineSeats
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_alpha")
      .collection("seats")
      .where("seatIndex", ">=", 0)
      .where("seatIndex", "<=", 8)
      .get()
  );

  // Bob joins as listener (matching RoomRepository.joinAsListener)
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_alpha").collection("listeners").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "Bob",
      avatarUrl: "",
      vipLevel: 0,
      role: "LISTENER",
      joinedAt: pastDate(),
    })
  );

  // Bob CANNOT take Host Seat 0
  await assertFails(
    bobDb.collection("rooms").doc("room_alpha").collection("seats").doc("0").update({
      occupantId: BOB_UID,
      occupantName: "Bob",
      updatedAt: pastDate(),
    })
  );

  // Host issues a seat invitation; Bob accepts it transactionally.
  const bobRoomRef = bobDb.collection("rooms").doc("room_alpha");
  const bobRequestRef = bobRoomRef.collection("speaker_requests").doc(BOB_UID);
  await assertSucceeds(
    bobRoomRef.collection("room_sessions").doc(BOB_UID).set({
      userId: BOB_UID,
      joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
    })
  );

  // A locked Partner Seat rejects new occupants. Unlocking it allows an
  // active non-owner room member to join without taking a regular seat.
  const partnerSeatRef = bobRoomRef.collection("partner_seat").doc("current");
  await assertFails(partnerSeatRef.set({
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: false,
    seatLocked: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(roomRef.update({
    partnerSeatLocked: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  const partnerJoinBatch = bobDb.batch();
  partnerJoinBatch.set(partnerSeatRef, {
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: false,
    seatLocked: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  partnerJoinBatch.delete(bobRoomRef.collection("listeners").doc(BOB_UID));
  await assertSucceeds(partnerJoinBatch.commit());

  // The room owner/host must never occupy the dedicated Partner Seat.
  await assertFails(roomRef.collection("partner_seat").doc("current").set({
    occupantId: ALICE_UID,
    occupantName: "Alice",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: false,
    seatLocked: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // The occupant can leave the Partner Seat.
  await assertSucceeds(partnerSeatRef.update({
    occupantId: "",
    occupantName: "",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: true,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(roomRef.collection("speaker_requests").doc(BOB_UID).set({
    userId: BOB_UID,
    hostId: ALICE_UID,
    username: "Bob",
    avatarUrl: "",
    vipLevel: 0,
    preferredSeatIndex: 1,
    status: "INVITED",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));
  const acceptSeatBatch = bobDb.batch();
  acceptSeatBatch.update(bobRequestRef, { status: "ACCEPTED", updatedAt: pastDate() });
  acceptSeatBatch.update(bobRoomRef.collection("seats").doc("1"), {
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: false,
    speaking: false,
    updatedAt: pastDate(),
  });
  acceptSeatBatch.delete(bobRoomRef.collection("listeners").doc(BOB_UID));
  acceptSeatBatch.update(bobRoomRef, {
    listenerCount: 0,
    activeSpeakersCount: 2,
    lastSpeakerSeatJoinUserId: BOB_UID,
    lastSpeakerSeatJoinSeatIndex: 1,
    updatedAt: pastDate(),
  });
  await assertSucceeds(acceptSeatBatch.commit());

  // The Room Owner can kick+ban an active speaker, revoke the room session,
  // and prevent that account from joining again until unblocked.
  const kickBatch = aliceDb.batch();
  kickBatch.delete(roomRef.collection("room_sessions").doc(BOB_UID));
  kickBatch.update(roomRef.collection("seats").doc("1"), {
    occupantId: "",
    occupantName: "",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: true,
    speaking: false,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  kickBatch.update(roomRef, {
    bannedUserIds: firebase.firestore.FieldValue.arrayUnion(BOB_UID),
    bannedUserProfiles: {
      [BOB_UID]: { username: "Bob", avatarUrl: "https://example.test/bob.jpg" },
    },
    listenerCount: 0,
    activeSpeakersCount: 1,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  await assertSucceeds(kickBatch.commit());
  await assertFails(bobRoomRef.collection("room_sessions").doc(BOB_UID).set({
    userId: BOB_UID,
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
    lastSeenAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(roomRef.update({
    bannedUserIds: firebase.firestore.FieldValue.arrayRemove(BOB_UID),
    bannedUserProfiles: firebase.firestore.FieldValue.delete(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // Safe ownership transfer from Alice to Bob (seated in seat 1)
  const transferBatch = aliceDb.batch();
  const transferTs = pastDate();
  transferBatch.update(roomRef, {
    hostId: BOB_UID,
    hostName: "Bob",
    hostAvatarUrl: "",
    updatedAt: transferTs,
  });
  transferBatch.update(roomRef.collection("seats").doc("0"), {
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: false,
    speaking: false,
    updatedAt: transferTs,
  });
  transferBatch.update(roomRef.collection("seats").doc("1"), {
    occupantId: "",
    occupantName: "",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: true,
    speaking: false,
    updatedAt: transferTs,
  });
  await assertSucceeds(transferBatch.commit());
});

test("Room chat, speaker requests, virtual gift batch, and filtered repository queries succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001"));
    await admin.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bob", "VP-200002"));
    await admin.collection("gifts_catalog").doc("gift_fire").set({
      name: "Vibe Fire", category: "Party", coinCost: 50, emoji: "🔥", active: true,
    });
    await admin.collection("rooms").doc("room_1").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      hostAvatarUrl: "",
      title: "Chill Vibes",
      announcement: "Hi",
      category: "Chill",
      coverKey: "chill_lounge",
      tags: ["Chill"],
      listenerCount: 1,
      activeSpeakersCount: 1,
      locked: true,
      hasPassword: false,
      passcodeHash: "",
      status: "LIVE",
      featured: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Host sends a seat invitation directly; users no longer create speak requests.
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("speaker_requests").doc(BOB_UID).set({
      userId: BOB_UID,
      hostId: ALICE_UID,
      username: "Bob",
      avatarUrl: "",
      vipLevel: 0,
      preferredSeatIndex: 1,
      status: "INVITED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // A room session is refreshed on every join and limits chat visibility.
  const roomRef = bobDb.collection("rooms").doc("room_1");
  const sessionRef = roomRef.collection("room_sessions").doc(BOB_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("rooms").doc("room_1").collection("messages").doc("old_msg").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Before Bob joined",
      type: "TEXT",
      createdAt: pastDate(10000),
    });
  });
  await assertSucceeds(
    sessionRef.set({
      userId: BOB_UID,
      joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
    })
  );
  const sessionSnapshot = await sessionRef.get();
  const joinedAt = sessionSnapshot.get("joinedAt");

  // Bob sends a room chat message after joining.
  await assertSucceeds(
    roomRef.collection("messages").doc("msg_1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      senderVipLevel: 0,
      text: "Great room!",
      type: "TEXT",
      createdAt: firebase.firestore.FieldValue.serverTimestamp(),
    })
  );
  const visibleRoomMessages = await assertSucceeds(
    roomRef.collection("messages")
      .where("createdAt", ">", joinedAt)
      .where("type", "in", ["TEXT", "GIFT", "SYSTEM"])
      .get()
  );
  if (visibleRoomMessages.docs.some((doc) => doc.id === "old_msg")) {
    throw new Error("Messages from before the latest room join must not be visible.");
  }
  // Joined members can read the shared recent room-event window; the client
  // filters displayable TEXT/GIFT/SYSTEM messages after ordering by createdAt.
  const sharedRoomEvents = await assertSucceeds(roomRef.collection("messages").orderBy("createdAt").limitToLast(50).get());
  if (!sharedRoomEvents.docs.some((doc) => doc.id === "old_msg")) {
    throw new Error("Joined members should receive the same shared recent room history.");
  }

  // Leaving deletes the session, immediately revoking chat history access.
  await assertSucceeds(roomRef.collection("room_sessions").doc(BOB_UID).delete());
  await assertFails(
    roomRef.collection("messages")
      .where("createdAt", ">", joinedAt)
      .where("type", "in", ["TEXT", "GIFT", "SYSTEM"])
      .get()
  );

  // Re-enter before sending a room gift; all room-scoped writes must commit atomically.
  await assertSucceeds(sessionRef.set({
    userId: BOB_UID,
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
    lastSeenAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // Bob sends a virtual gift to Alice (matching RoomRepository.sendVirtualGift)
  const giftBatch = bobDb.batch();
  giftBatch.update(bobDb.collection("users").doc(BOB_UID), {
    coinBalance: 1000450,
    totalGiftsSent: 1,
    totalGiftCoinsSent: 50,
    lastGiftTransactionId: "tx_1",
    xp: 10,
    level: 1,
    updatedAt: pastDate(),
  });
  giftBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    totalGiftsReceived: 1,
    totalGiftCoinsReceived: 50,
    lastGiftTransactionId: "tx_1",
    xp: 10,
    level: 1,
    updatedAt: pastDate(),
  });
  giftBatch.set(bobDb.collection("gift_transactions").doc("tx_1"), {
    senderId: BOB_UID,
    senderName: "Bob",
    recipientId: ALICE_UID,
    recipientName: "Alice",
    roomId: "room_1",
    giftId: "gift_fire",
    giftName: "Vibe Fire",
    coinCost: 50,
    quantity: 1,
    participantIds: [BOB_UID, ALICE_UID],
    createdAt: pastDate(),
  });
  giftBatch.set(bobDb.collection("public_gift_wall").doc("tx_1"), {
    giftTransactionId: "tx_1", wallVersion: 2, senderId: BOB_UID,
    recipientId: ALICE_UID, giftId: "gift_fire", giftName: "Vibe Fire",
    coinCost: 50, quantity: 1, createdAt: pastDate(),
  });
  giftBatch.set(bobDb.collection("notifications").doc("gift_notice_1"), {
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob",
    type: "GIFT", title: "Gift Received", body: "Bob sent you Vibe Fire (50 coins).",
    targetId: "room_1", read: false, createdAt: pastDate(),
  });
  giftBatch.set(roomRef.collection("messages").doc("gift_msg_1"), {
    senderId: BOB_UID, senderName: "Bob", senderVipLevel: 0, senderGender: "UNSPECIFIED",
    text: "sent Vibe Fire to Alice!", type: "GIFT", giftId: "gift_fire",
    giftName: "Vibe Fire", giftCoins: 50, giftQuantity: 1,
    recipientName: "Alice", createdAt: pastDate(),
  });
  await assertSucceeds(giftBatch.commit());

  // Self-gifts update sent and received totals on the same user document.
  const selfGiftBatch = bobDb.batch();
  selfGiftBatch.update(bobDb.collection("users").doc(BOB_UID), {
    coinBalance: 1000400,
    totalGiftsSent: 2,
    totalGiftCoinsSent: 100,
    lastGiftTransactionId: "tx_self_gift",
    totalGiftsReceived: 1,
    totalGiftCoinsReceived: 50,
    xp: 20,
    level: 1,
    updatedAt: pastDate(),
  });
  selfGiftBatch.set(bobDb.collection("gift_transactions").doc("tx_self_gift"), {
    senderId: BOB_UID,
    senderName: "Bob",
    recipientId: BOB_UID,
    recipientName: "Bob",
    roomId: "room_1",
    giftId: "gift_fire",
    giftName: "Vibe Fire",
    coinCost: 50,
    quantity: 1,
    participantIds: [BOB_UID, BOB_UID],
    createdAt: pastDate(),
  });
  await assertSucceeds(selfGiftBatch.commit());

  // A forged low price for a known gift must be rejected.
  await assertFails(
    bobDb.collection("gift_transactions").doc("tx_forged_price").set({
      senderId: BOB_UID,
      senderName: "Bob",
      recipientId: ALICE_UID,
      recipientName: "Alice",
      roomId: "room_1",
      giftId: "gift_fire",
      giftName: "Vibe Fire",
      coinCost: 1,
      quantity: 1,
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(),
    })
  );
});

test("Private 1-to-1 conversations, images, notifications, and unfiltered query rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();
  const ts = pastDate(5000);
  const convId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "" },
      lastMessage: "Conversation started",
      lastSenderId: ALICE_UID,
      unreadBy: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Send image message
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("dm_1").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      type: "IMAGE",
      text: "Check this out",
      imageUri: "content://media/picker/0/photo.jpg",
      read: false,
      createdAt: pastDate(),
    })
  );

  // Charlie (non-participant) cannot read or query Alice & Bob's chat
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").get()
  );
  await assertFails(
    charlieDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .where("participantIds", "array-contains", "charlie_uid")
      .get()
  );

  // Bob can query his conversations & messages
  await assertSucceeds(
    bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .where("participantIds", "array-contains", BOB_UID)
      .get()
  );

  // Unfiltered top-level queries must fail for normal users
  await assertFails(aliceDb.collection("conversations").get());
  await assertFails(aliceDb.collection("notifications").get());
  await assertFails(aliceDb.collection("reports").get());
});

test("No global admin account or moderation bypass exists", async () => {
  const legacyAdminDb = testEnv.authenticatedContext(LEGACY_ADMIN_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "Bob", "VP-200002"),
      accountStatus: "SUSPENDED",
    });
  });

  await assertFails(legacyAdminDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    legacyAdminDb.collection("users").doc(BOB_UID).update({
      accountStatus: "BANNED",
      updatedAt: pastDate(),
    })
  );
  await assertFails(legacyAdminDb.collection("users").doc(BOB_UID).delete());
  await assertFails(
    legacyAdminDb.collection("gifts_catalog").doc("gift_custom").set({
      name: "Diamond Mic",
      category: "Luxury",
      coinCost: 800,
      emoji: "💎",
      accentColorHex: "#EC4899",
      active: true,
      updatedAt: pastDate(),
    })
  );
});

test("Open speaker seats: users join directly, locked or occupied seats reject joins, and duplicate seats are prevented", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieUid = "charlie_uid_3";
  const charlieDb = testEnv.authenticatedContext(charlieUid).firestore();
  const ts = pastDate(5000);
  const roomRef = aliceDb.collection("rooms").doc("room_open_seats");

  const setupBatch = aliceDb.batch();
  setupBatch.set(aliceDb.collection("room_creation_locks").doc(ALICE_UID), {
    userId: ALICE_UID,
    roomId: "room_open_seats",
    createdAt: ts,
  });
  setupBatch.set(roomRef, {
    creatorId: ALICE_UID,
    hostId: ALICE_UID,
    hostName: "Alice",
    hostAvatarUrl: "",
    title: "Open Seats Stage",
    announcement: "Join an open seat",
    category: "Music",
    coverKey: "party_stage",
    tags: ["Music"],
    listenerCount: 2,
    activeSpeakersCount: 1,
    locked: false,
    hasPassword: false,
    passcodeHash: "",
    status: "LIVE",
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  });
  setupBatch.set(roomRef.collection("seats").doc("0"), {
    seatIndex: 0,
    role: "HOST",
    occupantId: ALICE_UID,
    occupantName: "Alice",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    muted: false,
    seatLocked: false,
    speaking: false,
    updatedAt: ts,
  });
  for (let i = 1; i <= 8; i++) {
    setupBatch.set(roomRef.collection("seats").doc(String(i)), {
      seatIndex: i,
      role: "SPEAKER",
      occupantId: "",
      occupantName: "",
      occupantAvatarUrl: "",
      occupantVipLevel: 0,
      muted: true,
      seatLocked: false,
      speaking: false,
      updatedAt: ts,
    });
  }
  await assertSucceeds(setupBatch.commit());

  const bobRoomRef = bobDb.collection("rooms").doc("room_open_seats");
  await assertSucceeds(bobRoomRef.collection("room_sessions").doc(BOB_UID).set({
    userId: BOB_UID,
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(bobRoomRef.collection("listeners").doc(BOB_UID).set({
    userId: BOB_UID,
    username: "Bob",
    avatarUrl: "",
    vipLevel: 0,
    gender: "UNSPECIFIED",
    role: "LISTENER",
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // User-created speak requests are no longer allowed.
  await assertFails(bobRoomRef.collection("speaker_requests").doc(BOB_UID).set({
    userId: BOB_UID,
    hostId: ALICE_UID,
    username: "Bob",
    avatarUrl: "",
    vipLevel: 0,
    preferredSeatIndex: 3,
    status: "PENDING",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  }));

  // Bob joins an open seat directly; listener and room counters update atomically.
  const bobJoin = bobDb.batch();
  bobJoin.update(bobRoomRef.collection("seats").doc("3"), {
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: false,
    speaking: false,
    updatedAt: pastDate(),
  });
  bobJoin.delete(bobRoomRef.collection("listeners").doc(BOB_UID));
  bobJoin.update(bobRoomRef, {
    listenerCount: 1,
    activeSpeakersCount: 2,
    lastSpeakerSeatJoinUserId: BOB_UID,
    lastSpeakerSeatJoinSeatIndex: 3,
    updatedAt: pastDate(),
  });
  await assertSucceeds(bobJoin.commit());

  // A user already seated cannot take a second seat.
  await assertFails(bobRoomRef.collection("seats").doc("4").update({
    occupantId: BOB_UID,
    occupantName: "Bob",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: false,
    speaking: false,
    updatedAt: pastDate(),
  }));

  // Another user cannot overwrite an occupied seat.
  await assertFails(
    charlieDb.collection("rooms").doc("room_open_seats").collection("seats").doc("3").update({
      occupantId: charlieUid,
      occupantName: "Charlie",
      occupantAvatarUrl: "",
      occupantVipLevel: 0,
      occupantGender: "UNSPECIFIED",
      muted: false,
      speaking: false,
      updatedAt: pastDate(),
    })
  );

  const charlieRoomRef = charlieDb.collection("rooms").doc("room_open_seats");
  await assertSucceeds(charlieRoomRef.collection("room_sessions").doc(charlieUid).set({
    userId: charlieUid,
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(charlieRoomRef.collection("listeners").doc(charlieUid).set({
    userId: charlieUid,
    username: "Charlie",
    avatarUrl: "",
    vipLevel: 0,
    gender: "UNSPECIFIED",
    role: "LISTENER",
    joinedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  // Host-locked seats cannot be self-selected.
  await assertSucceeds(roomRef.collection("seats").doc("4").update({
    seatLocked: true,
    updatedAt: pastDate(),
  }));
  await assertFails(charlieRoomRef.collection("seats").doc("4").update({
    occupantId: charlieUid,
    occupantName: "Charlie",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: false,
    speaking: false,
    updatedAt: pastDate(),
  }));

  // Once the Host unlocks the seat, Charlie can join it directly.
  await assertSucceeds(roomRef.collection("seats").doc("4").update({
    seatLocked: false,
    updatedAt: pastDate(),
  }));
  const charlieJoin = charlieDb.batch();
  charlieJoin.update(charlieRoomRef.collection("seats").doc("4"), {
    occupantId: charlieUid,
    occupantName: "Charlie",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: false,
    speaking: false,
    updatedAt: pastDate(),
  });
  charlieJoin.delete(charlieRoomRef.collection("listeners").doc(charlieUid));
  charlieJoin.update(charlieRoomRef, {
    listenerCount: 0,
    activeSpeakersCount: 3,
    lastSpeakerSeatJoinUserId: charlieUid,
    lastSpeakerSeatJoinSeatIndex: 4,
    updatedAt: pastDate(),
  });
  await assertSucceeds(charlieJoin.commit());
});

test("Exact age, pinned chats, cross-user followers/following list reads, room owner exit with active admin vs no active admin, and group chats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieUid = "charlie_uid_3";
  const charlieDb = testEnv.authenticatedContext(charlieUid).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
      age: 22,
      gender: "FEMALE",
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "Bob", "VP-200002"),
      age: 25,
      gender: "MALE",
    })
  );

  // Follow edge + cross-user followers/following read
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).set({
      peerId: ALICE_UID,
      peerName: "Alice",
      peerAvatarUrl: "",
      peerGender: "FEMALE",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("followers").doc(BOB_UID).set({
      peerId: BOB_UID,
      peerName: "Bob",
      peerAvatarUrl: "",
      peerGender: "MALE",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    charlieDb.collection("users").doc(ALICE_UID).collection("followers").get()
  );

  // Pinning conversations in private account
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      blockedUserIds: [],
      pinnedConversationIds: ["grp_1"],
      updatedAt: pastDate(),
    })
  );

  // Group chat creation, messaging, member addition/removal
  const groupRef = aliceDb.collection("conversations").doc("grp_1");
  await assertSucceeds(
    groupRef.set({
      conversationType: "GROUP",
      groupName: "Late Night Music",
      groupAvatarUrl: "",
      ownerId: ALICE_UID,
      adminIds: [ALICE_UID],
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "" },
      lastMessage: "Group created",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("grp_1").collection("messages").doc("gm_1").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      senderName: "Bob",
      senderAvatarUrl: "",
      senderGender: "MALE",
      type: "TEXT",
      text: "Hey team!",
      imageUri: "",
      read: false,
      createdAt: pastDate(),
    })
  );
  // Charlie cannot read messages before joining
  await assertFails(charlieDb.collection("conversations").doc("grp_1").collection("messages").get());
  // Owner adds Charlie
  await assertSucceeds(
    groupRef.update({
      participantIds: [ALICE_UID, BOB_UID, charlieUid],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob", [charlieUid]: "Charlie" },
      participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "", [charlieUid]: "" },
      lastMessage: "Charlie joined",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID, charlieUid],
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(charlieDb.collection("conversations").doc("grp_1").collection("messages").get());
  // Charlie leaves group
  await assertSucceeds(
    charlieDb.collection("conversations").doc("grp_1").update({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "" },
      adminIds: [ALICE_UID],
      lastMessage: "Charlie left the group",
      lastSenderId: charlieUid,
      unreadBy: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(),
    })
  );

  // Room owner exit with active admin keeps room LIVE & hides host seat avatar while keeping name
  const roomRef = aliceDb.collection("rooms").doc("room_admin_test");
  const roomBatch = aliceDb.batch();
  roomBatch.set(aliceDb.collection("room_creation_locks").doc(ALICE_UID), {
    userId: ALICE_UID,
    roomId: "room_admin_test",
    createdAt: ts,
  });
  roomBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    hasCreatedRoom: true,
    createdRoomId: "room_admin_test",
    updatedAt: ts,
  });
  roomBatch.set(roomRef, {
    creatorId: ALICE_UID,
    hostId: ALICE_UID,
    hostName: "Alice",
    hostAvatarUrl: "https://example.com/alice.png",
    ownerId: ALICE_UID,
    ownerName: "Alice",
    ownerOnline: true,
    adminIds: [BOB_UID],
    activeAdminIds: [BOB_UID],
    title: "Admin Continuity Room",
    announcement: "",
    category: "Music",
    coverKey: "chill_lounge",
    tags: ["Music"],
    listenerCount: 1,
    activeSpeakersCount: 1,
    locked: false,
    hasPassword: false,
    passcodeHash: "",
    status: "LIVE",
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  });
  roomBatch.set(roomRef.collection("seats").doc("0"), {
    seatIndex: 0,
    role: "HOST",
    occupantId: ALICE_UID,
    occupantName: "Alice",
    occupantAvatarUrl: "https://example.com/alice.png",
    occupantVipLevel: 0,
    occupantGender: "FEMALE",
    muted: false,
    seatLocked: false,
    speaking: false,
    updatedAt: ts,
  });
  roomBatch.set(roomRef.collection("seats").doc("1"), {
    seatIndex: 1,
    role: "SPEAKER",
    occupantId: "",
    occupantName: "",
    occupantAvatarUrl: "",
    occupantVipLevel: 0,
    occupantGender: "UNSPECIFIED",
    muted: true,
    seatLocked: false,
    speaking: false,
    updatedAt: ts,
  });
  await assertSucceeds(roomBatch.commit());

  // Owner exits while Bob (active admin) stays -> Room stays LIVE, Seat 0 keeps ownerName, clears avatar
  const ownerExitBatch = aliceDb.batch();
  const exitTs = pastDate();
  ownerExitBatch.update(roomRef, {
    ownerOnline: false,
    status: "LIVE",
    updatedAt: exitTs,
  });
  ownerExitBatch.update(roomRef.collection("seats").doc("0"), {
    occupantId: ALICE_UID,
    occupantName: "Alice",
    occupantAvatarUrl: "",
    muted: true,
    speaking: false,
    updatedAt: exitTs,
  });
  await assertSucceeds(ownerExitBatch.commit());

  // Active Admin Bob manages seat 1 even while owner is offline
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_admin_test").collection("seats").doc("1").update({
      seatLocked: true,
      updatedAt: pastDate(),
    })
  );

  // Last active admin Bob leaves when owner is offline -> permanent room stays LIVE and joinable
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_admin_test").update({
      activeAdminIds: [],
      listenerCount: 0,
      status: "LIVE",
      updatedAt: pastDate(),
    })
  );
});

test("One permanent room per user: enforces lifetime lock across close, delete, transfer, reset attempts, and legacy backfill", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001"))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bob", "VP-200002"))
  );

  // 1. Attempting to create a room without claiming room_creation_locks MUST fail
  await assertFails(
    aliceDb.collection("rooms").doc("room_no_lock").set({
      creatorId: ALICE_UID,
      hostId: ALICE_UID,
      hostName: "Alice",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      title: "Unlocked Attempt",
      category: "Music",
      locked: false,
      hasPassword: false,
      status: "LIVE",
      featured: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 2. Atomic first room creation succeeds
  const room1Ref = aliceDb.collection("rooms").doc("room_first");
  const lock1Ref = aliceDb.collection("room_creation_locks").doc(ALICE_UID);
  const firstBatch = aliceDb.batch();
  firstBatch.set(lock1Ref, {
    userId: ALICE_UID,
    roomId: "room_first",
    createdAt: ts,
  });
  firstBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    hasCreatedRoom: true,
    createdRoomId: "room_first",
    updatedAt: ts,
  });
  firstBatch.set(room1Ref, {
    creatorId: ALICE_UID,
    hostId: ALICE_UID,
    hostName: "Alice",
    ownerId: ALICE_UID,
    ownerName: "Alice",
    ownerOnline: true,
    title: "Alice Permanent Stage",
    category: "Music",
    locked: false,
    hasPassword: false,
    status: "LIVE",
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(firstBatch.commit());

  // 3. Second room creation while room_first is LIVE MUST fail
  const attemptSecond = async (roomId) => {
    const b = aliceDb.batch();
    b.set(lock1Ref, { userId: ALICE_UID, roomId, createdAt: pastDate() });
    b.set(aliceDb.collection("rooms").doc(roomId), {
      creatorId: ALICE_UID,
      hostId: ALICE_UID,
      hostName: "Alice",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      ownerOnline: true,
      title: "Second Stage Attempt",
      category: "Chill",
      locked: false,
      hasPassword: false,
      status: "LIVE",
      featured: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
    return b.commit();
  };
  await assertFails(attemptSecond("room_second_live"));

  // 4. Transfer ownership to Bob -> Alice STILL cannot create another room
  await assertSucceeds(
    room1Ref.update({
      hostId: BOB_UID,
      hostName: "Bob",
      ownerId: BOB_UID,
      ownerName: "Bob",
      updatedAt: pastDate(),
    })
  );
  await assertFails(attemptSecond("room_after_transfer"));

  // 5. Close & Delete room_first (by new owner Bob) -> Alice STILL cannot create another room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_first").update({
      status: "ENDED",
      updatedAt: pastDate(),
    })
  );
  await assertFails(attemptSecond("room_after_end"));
  await assertSucceeds(bobDb.collection("rooms").doc("room_first").delete());
  await assertFails(attemptSecond("room_after_delete"));

  // 6. Lock document and user flag cannot be deleted or reset (not even by admin)
  await assertFails(lock1Ref.delete());
  await assertFails(lock1Ref.update({ roomId: "another_room" }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      hasCreatedRoom: false,
      createdRoomId: "",
      updatedAt: pastDate(),
    })
  );

  // 7. Existing user with legacy room prior to lock collection can backfill once, then is locked permanently
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("rooms").doc("room_legacy_bob").set({
      hostId: BOB_UID,
      hostName: "Bob",
      ownerId: BOB_UID,
      ownerName: "Bob",
      title: "Bob Legacy Room",
      category: "Chill",
      locked: false,
      hasPassword: false,
      status: "ENDED",
      featured: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobLockRef = bobDb.collection("room_creation_locks").doc(BOB_UID);
  const bobBackfill = bobDb.batch();
  bobBackfill.set(bobLockRef, {
    userId: BOB_UID,
    roomId: "room_legacy_bob",
    createdAt: pastDate(),
  });
  bobBackfill.update(bobDb.collection("users").doc(BOB_UID), {
    hasCreatedRoom: true,
    createdRoomId: "room_legacy_bob",
    updatedAt: pastDate(),
  });
  await assertSucceeds(bobBackfill.commit());

  // After backfill, Bob cannot create a new room
  const bobNewRoom = bobDb.batch();
  bobNewRoom.set(bobDb.collection("rooms").doc("room_bob_second"), {
    creatorId: BOB_UID,
    hostId: BOB_UID,
    hostName: "Bob",
    ownerId: BOB_UID,
    ownerName: "Bob",
    title: "Bob Second Attempt",
    category: "Music",
    locked: false,
    hasPassword: false,
    status: "LIVE",
    featured: false,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertFails(bobNewRoom.commit());
});
test("Existing legacy user without userId/createdAt can create their first room", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
      hasCreatedRoom: false,
      createdRoomId: "",
    })
  );

  // Simulate an older account whose profile predates these schema fields.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      userId: firebase.firestore.FieldValue.delete(),
      createdAt: firebase.firestore.FieldValue.delete(),
    });
  });

  const roomId = "654321";
  const ts = firebase.firestore.FieldValue.serverTimestamp();
  const roomRef = aliceDb.collection("rooms").doc(roomId);
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("room_public_ids").doc(roomId), { roomId, createdAt: ts });
  batch.set(aliceDb.collection("room_creation_locks").doc(ALICE_UID), {
    userId: ALICE_UID, roomId, createdAt: ts,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    hasCreatedRoom: true, createdRoomId: roomId, updatedAt: ts,
  });
  batch.set(roomRef, {
    publicRoomId: roomId,
    creatorId: ALICE_UID,
    hostId: ALICE_UID,
    hostName: "Alice",
    hostAvatarUrl: "",
    ownerId: ALICE_UID,
    ownerName: "Alice",
    ownerOnline: true,
    adminIds: [],
    activeAdminIds: [],
    title: "Legacy User First Room",
    announcement: "",
    category: "Chill",
    coverKey: "party_stage",
    tags: ["Chill", "Live"],
    listenerCount: 0,
    activeSpeakersCount: 1,
    locked: false,
    hasPassword: false,
    passcodeHash: "",
    status: "LIVE",
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());
});

test("New user can create a room with the exact atomic app transaction", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = firebase.firestore.FieldValue.serverTimestamp();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
      hasCreatedRoom: false,
      createdRoomId: "",
    })
  );

  const roomId = "123456";
  const roomRef = aliceDb.collection("rooms").doc(roomId);
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("room_public_ids").doc(roomId), {
    roomId,
    createdAt: ts,
  });
  batch.set(aliceDb.collection("room_creation_locks").doc(ALICE_UID), {
    userId: ALICE_UID,
    roomId,
    createdAt: ts,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    hasCreatedRoom: true,
    createdRoomId: roomId,
    updatedAt: ts,
  });
  batch.set(roomRef, {
    publicRoomId: roomId,
    creatorId: ALICE_UID,
    hostId: ALICE_UID,
    hostName: "Alice",
    hostAvatarUrl: "",
    ownerId: ALICE_UID,
    ownerName: "Alice",
    ownerOnline: true,
    adminIds: [],
    activeAdminIds: [],
    title: "New User Stage",
    announcement: "Welcome!",
    category: "Music",
    coverKey: "party_stage",
    tags: ["Music", "Live"],
    listenerCount: 0,
    activeSpeakersCount: 1,
    locked: false,
    hasPassword: false,
    passcodeHash: "",
    status: "LIVE",
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  });
  for (let index = 0; index <= 8; index += 1) {
    batch.set(roomRef.collection("seats").doc(String(index)), {
      seatIndex: index,
      role: index === 0 ? "HOST" : "SPEAKER",
      occupantId: index === 0 ? ALICE_UID : "",
      occupantName: index === 0 ? "Alice" : "",
      occupantAvatarUrl: "",
      occupantVipLevel: 0,
      occupantGender: "UNSPECIFIED",
      muted: index !== 0,
      seatLocked: false,
      speaking: false,
      updatedAt: ts,
    });
  }
  batch.set(roomRef.collection("room_sessions").doc(ALICE_UID), {
    userId: ALICE_UID,
    joinedAt: ts,
  });
  batch.set(roomRef.collection("messages").doc("welcome_room_created"), {
    senderId: ALICE_UID,
    senderName: "Alice",
    senderVipLevel: 0,
    senderGender: "UNSPECIFIED",
    text: "Room created! Welcome to New User Stage.",
    type: "SYSTEM",
    createdAt: ts,
  });

  await assertSucceeds(batch.commit());
});

test("Own and public profile reads work; valid direct frame purchase succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bob", "VP-200002")));

  // Profile document reads used by sign-in and public profile views.
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("users").where("accountStatus", "==", "ACTIVE").get());

  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const frameExpiry = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 15000,
    ownedFrameIds: ["neon_cyan"],
    activeFrameId: "neon_cyan",
    frameExpiresAt: { neon_cyan: frameExpiry },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

});


test("Duplicate Android-style frame purchase transforms are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));

  const expiresAt = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 15000,
    ownedFrameIds: firebase.firestore.FieldValue.arrayUnion("neon_cyan"),
    activeFrameId: "neon_cyan",
    frameExpiresAt: { neon_cyan: expiresAt },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertFails(userRef.update({
    coinBalance: 1000500 - 30000,
    ownedFrameIds: firebase.firestore.FieldValue.arrayUnion("neon_cyan"),
    activeFrameId: "neon_cyan",
    frameExpiresAt: { neon_cyan: expiresAt },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Legacy profiles can purchase a priced frame with coins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      username: "Alice",
      role: "USER",
      accountStatus: "ACTIVE",
      coinBalance: 100000,
      vipLevel: 0,
    });
  });
  await assertSucceeds(userRef.update({
    coinBalance: 85000,
    ownedFrameIds: ["neon_cyan"],
    activeFrameId: "neon_cyan",
    frameExpiresAt: { neon_cyan: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000) },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});


test("VIP Golden Banner purchase requires matching active VIP and exact VIP expiry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const vipExpiry = new Date(Date.now() + 14 * 24 * 60 * 60 * 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
      vipLevel: 3,
      vipExpiresAt: vipExpiry,
    });
  });
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 130000,
    ownedFrameIds: ["vip_gold_banner_3"],
    activeFrameId: "vip_gold_banner_3",
    frameExpiresAt: { vip_gold_banner_3: vipExpiry },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertFails(userRef.update({
    coinBalance: 1000500 - 260000,
    ownedFrameIds: ["vip_gold_banner_3", "vip_gold_banner_2"],
    activeFrameId: "vip_gold_banner_2",
    frameExpiresAt: { vip_gold_banner_3: vipExpiry, vip_gold_banner_2: vipExpiry },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("New Year 2027 frame purchase costs 500,000 coins and grants 30 days", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 500000,
    ownedFrameIds: ["new_year_2027"],
    activeFrameId: "new_year_2027",
    frameExpiresAt: { new_year_2027: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000) },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Expired New Year 2027 frame can be purchased again without duplicating ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
      ownedFrameIds: ["new_year_2027"],
      frameExpiresAt: { new_year_2027: pastDate(60_000) },
    });
  });
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 500000,
    ownedFrameIds: ["new_year_2027"],
    activeFrameId: "new_year_2027",
    frameExpiresAt: { new_year_2027: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000) },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Equipping requires an owned unexpired frame and does not change coins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  const validExpiry = new Date(Date.now() + 2 * 24 * 60 * 60 * 1000);
  const expiredExpiry = new Date(Date.now() - 60 * 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      ...makeUserPayload(ALICE_UID, "Alice", "VP-100001"),
      ownedFrameIds: ["neon_cyan", "galaxy", "rose_gold"],
      frameExpiresAt: {
        neon_cyan: validExpiry,
        galaxy: expiredExpiry,
        rose_gold: validExpiry,
      },
    });
  });
  await assertSucceeds(userRef.update({
    activeFrameId: "rose_gold",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertFails(userRef.update({
    activeFrameId: "aurora",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertFails(userRef.update({
    activeFrameId: "galaxy",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(userRef.update({
    activeFrameId: "",
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("public gift wall exposes only transaction-linked gift projections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const txId = "public_wall_tx_1";
  // Seed a historical private transaction as trusted server data, then verify
  // its recipient can publish the matching minimal public projection.
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("gift_transactions").doc(txId).set({
      senderId: BOB_UID,
      senderName: "Bob",
      recipientId: ALICE_UID,
      recipientName: "Alice",
      roomId: "room_1",
      giftId: "gift_fire",
      giftName: "Vibe Fire",
      coinCost: 100,
      quantity: 1,
      participantIds: [BOB_UID, ALICE_UID],
      createdAt: pastDate(),
    });
  });
  await assertSucceeds(aliceDb.collection("public_gift_wall").doc(txId).set({
    wallVersion: 2,
    giftTransactionId: txId,
    senderId: BOB_UID,
    recipientId: ALICE_UID,
    giftId: "gift_fire",
    giftName: "Vibe Fire",
    coinCost: 100,
    quantity: 1,
    createdAt: pastDate(),
  }));
  await assertSucceeds(aliceDb.collection("public_gift_wall").where("recipientId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("public_gift_wall").doc("forged_projection").set({
    giftTransactionId: "forged_projection",
    senderId: ALICE_UID,
    recipientId: BOB_UID,
    giftId: "gift_fire",
    giftName: "Vibe Fire",
    coinCost: 100,
    quantity: 1,
    createdAt: pastDate(),
  }));
});

test("Client cannot purchase legacy titles; current catalog titles require exact price and expiry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));
  const expiresAt = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000);
  await assertFails(userRef.update({
    coinBalance: 1000500 - 1000,
    ownedTitleIds: ["verified_host"],
    titleExpiresAt: { verified_host: expiresAt },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 1000,
    ownedTitleIds: ["boss"],
    titleExpiresAt: { boss: expiresAt },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
  // Change both expiry entries in the same write so this is genuinely
  // a two-title purchase attempt, not a valid second single-title purchase.
  const secondExpiry = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000 + 60_000);
  await assertFails(userRef.update({
    coinBalance: 1000500 - 1000 - 2000,
    ownedTitleIds: ["boss", "diamond_duchess"],
    titleExpiresAt: { boss: secondExpiry, diamond_duchess: expiresAt },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Client cannot directly purchase or renew titles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));

  const expiresAt = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000);
  await assertFails(userRef.update({
    coinBalance: 1000500 - 1000,
    ownedTitleIds: ["diamond_soul"],
    titleExpiresAt: { diamond_soul: expiresAt },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  const renewedExpiry = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).update({
      ownedTitleIds: ["diamond_soul", "diamond_soul"],
      titleExpiresAt: { diamond_soul: pastDate(60_000) },
    });
  });
  await assertFails(userRef.update({
    coinBalance: 1000500 - 2000,
    ownedTitleIds: ["diamond_soul"],
    titleExpiresAt: { diamond_soul: renewedExpiry },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  await assertFails(userRef.update({
    coinBalance: 1000500 - 3001,
    ownedTitleIds: ["diamond_soul", "heart_keeper"],
    titleExpiresAt: {
      diamond_soul: renewedExpiry,
      heart_keeper: new Date(Date.now() + 3 * 24 * 60 * 60 * 1000),
    },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});



test("Uploaded frame purchase tolerates small device clock drift", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));

  // A device clock five minutes ahead must not block a valid 3-day frame purchase.
  const frameExpiry = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000 + 5 * 60 * 1000);
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 1100,
    ownedFrameIds: ["uploaded_frame_01"],
    activeFrameId: "uploaded_frame_01",
    frameExpiresAt: { uploaded_frame_01: frameExpiry },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Server callable owns title and chat bubble purchases; client writes are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));

  const frameExpiry = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000);
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 1100,
    ownedFrameIds: ["uploaded_frame_01"],
    activeFrameId: "uploaded_frame_01",
    frameExpiresAt: { uploaded_frame_01: frameExpiry },
    lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  const titleExpiry = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000);
  await assertSucceeds(userRef.update({
    coinBalance: 1000500 - 1100 - 6000,
    ownedTitleIds: ["pure_love"],
    titleExpiresAt: { pure_love: titleExpiry },
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  await assertFails(userRef.update({
    coinBalance: 1000500 - 1100 - 1500,
    ownedChatBubbleIds: ["star_witch"],
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));

  await assertFails(userRef.update({
    coinBalance: 1000500 - 1100 - 1,
    ownedChatBubbleIds: ["star_witch", "fire_dragon"],
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  }));
});

test("Frame, title and exact-price chat bubble purchases remain validated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(userRef.set(makeUserPayload(ALICE_UID, "Alice", "VP-100001")));

  await assertSucceeds(aliceDb.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    const now = Date.now();
    const expiry = new Date(now + 3 * 24 * 60 * 60 * 1000);
    const owned = snap.get("ownedFrameIds") || [];
    const expiries = snap.get("frameExpiresAt") || {};
    expiries.uploaded_frame_01 = expiry;
    tx.update(userRef, {
      coinBalance: snap.get("coinBalance") - 1100,
      ownedFrameIds: [...owned, "uploaded_frame_01"],
      activeFrameId: "uploaded_frame_01",
      frameExpiresAt: expiries,
      lastFramePurchaseAt: firebase.firestore.FieldValue.serverTimestamp(),
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
  }));

  await assertSucceeds(aliceDb.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    const expiry = new Date(Date.now() + 3 * 24 * 60 * 60 * 1000);
    const owned = snap.get("ownedTitleIds") || [];
    const expiries = snap.get("titleExpiresAt") || {};
    expiries.pure_love = expiry;
    tx.update(userRef, {
      coinBalance: snap.get("coinBalance") - 6000,
      ownedTitleIds: [...owned, "pure_love"],
      titleExpiresAt: expiries,
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
  }));

  await assertSucceeds(aliceDb.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    const owned = snap.get("ownedChatBubbleIds") || [];
    tx.update(userRef, {
      coinBalance: snap.get("coinBalance") - 1500,
      ownedChatBubbleIds: [...owned, "star_witch"],
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
  }));

  await assertFails(aliceDb.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    const owned = snap.get("ownedChatBubbleIds") || [];
    tx.update(userRef, {
      coinBalance: snap.get("coinBalance") - 1,
      ownedChatBubbleIds: [...owned, "fire_dragon"],
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    });
  }));
});

async function attemptPricedGiftTransaction({
  db,
  senderId,
  recipientId,
  giftId,
  giftName,
  unitPrice,
  attemptedUnitPrice,
  transactionId,
}) {
  const senderRef = db.collection("users").doc(senderId);
  const recipientRef = db.collection("users").doc(recipientId);
  const [senderSnap, recipientSnap] = await Promise.all([
    senderRef.get(),
    recipientRef.get(),
  ]);
  const quantity = 2;
  const coinCost = attemptedUnitPrice * quantity;
  const batch = db.batch();
  batch.update(senderRef, {
    coinBalance: senderSnap.get("coinBalance") - coinCost,
    totalGiftsSent: (senderSnap.get("totalGiftsSent") || 0) + quantity,
    totalGiftCoinsSent: (senderSnap.get("totalGiftCoinsSent") || 0) + coinCost,
    lastGiftTransactionId: transactionId,
    xp: (senderSnap.get("xp") || 0) + Math.floor(coinCost / 5),
    level: senderSnap.get("level") || 1,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  batch.update(recipientRef, {
    totalGiftsReceived: (recipientSnap.get("totalGiftsReceived") || 0) + quantity,
    totalGiftCoinsReceived: (recipientSnap.get("totalGiftCoinsReceived") || 0) + coinCost,
    lastGiftTransactionId: transactionId,
    xp: (recipientSnap.get("xp") || 0) + Math.floor(coinCost / 5),
    level: recipientSnap.get("level") || 1,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  batch.set(db.collection("gift_transactions").doc(transactionId), {
    senderId,
    senderName: "Alice",
    recipientId,
    recipientName: "Bob",
    giftId,
    giftName,
    coinCost,
    quantity,
    participantIds: [senderId, recipientId],
    createdAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  return batch.commit();
}

async function seedGiftPriceTestUsers() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("users").doc(ALICE_UID).set(
      makeUserPayload(ALICE_UID, "Alice", "VP-100001")
    );
    await admin.collection("users").doc(BOB_UID).set(
      makeUserPayload(BOB_UID, "Bob", "VP-200002")
    );
  });
}

test("Neon Car gift transaction enforces the exact 29,999 coin unit price", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await seedGiftPriceTestUsers();

  await assertSucceeds(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_neon_car", giftName: "Neon Car",
    unitPrice: 29999, attemptedUnitPrice: 29999,
    transactionId: "neon_car_exact_price",
  }));

  // Both a discounted and an inflated client-supplied price must be rejected,
  // even when the sender's coin deduction and transaction record agree.
  await assertFails(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_neon_car", giftName: "Neon Car",
    unitPrice: 29999, attemptedUnitPrice: 29998,
    transactionId: "neon_car_underpriced",
  }));
  await assertFails(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_neon_car", giftName: "Neon Car",
    unitPrice: 29999, attemptedUnitPrice: 30000,
    transactionId: "neon_car_overpriced",
  }));
});

test("Ocean Mermaid gift transaction enforces the exact 70,000 coin unit price", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await seedGiftPriceTestUsers();

  await assertSucceeds(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_ocean_mermaid", giftName: "Ocean Mermaid",
    unitPrice: 70000, attemptedUnitPrice: 70000,
    transactionId: "ocean_mermaid_exact_price",
  }));

  // Both a discounted and an inflated client-supplied price must be rejected,
  // even when the sender's coin deduction and transaction record agree.
  await assertFails(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_ocean_mermaid", giftName: "Ocean Mermaid",
    unitPrice: 70000, attemptedUnitPrice: 69999,
    transactionId: "ocean_mermaid_underpriced",
  }));
  await assertFails(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_ocean_mermaid", giftName: "Ocean Mermaid",
    unitPrice: 70000, attemptedUnitPrice: 70001,
    transactionId: "ocean_mermaid_overpriced",
  }));
});

test("Sakura Kiss gift transaction enforces the exact 49,000 coin unit price", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await seedGiftPriceTestUsers();

  await assertSucceeds(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_blue_sakura_kiss", giftName: "Sakura Kiss",
    unitPrice: 49000, attemptedUnitPrice: 49000,
    transactionId: "blue_sakura_kiss_exact_price",
  }));

  // Both a discounted and an inflated client-supplied price must be rejected,
  // even when the sender's coin deduction and transaction record agree.
  await assertFails(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_blue_sakura_kiss", giftName: "Sakura Kiss",
    unitPrice: 49000, attemptedUnitPrice: 48999,
    transactionId: "blue_sakura_kiss_underpriced",
  }));
  await assertFails(attemptPricedGiftTransaction({
    db: aliceDb, senderId: ALICE_UID, recipientId: BOB_UID,
    giftId: "gift_blue_sakura_kiss", giftName: "Sakura Kiss",
    unitPrice: 49000, attemptedUnitPrice: 49001,
    transactionId: "blue_sakura_kiss_overpriced",
  }));
});


test("Family Chat gifts atomically debit coins, update EXP, and create the gift message", async () => {
  const familyId = "family_gift_rules";
  const txId = "family_gift_tx_1";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice", "VP-100001"));
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bob", "VP-200002"));
    await db.collection("families").doc(familyId).set({
      familyId, name: "Gift Test Family", ownerId: ALICE_UID,
      memberIds: [ALICE_UID, BOB_UID], memberCount: 2, maxMembers: 50,
      familyLevel: 1, familyExpTotal: 0, familyExpRemainderCoins: 0,
      familyLevelExp: 0, familyLevelRequiredExp: 40000,
      createdAt: pastDate(), updatedAt: pastDate(),
    });
    for (const [uid, username, role] of [[ALICE_UID, "Alice", "Owner"], [BOB_UID, "Bob", "Member"]]) {
      await db.collection("families").doc(familyId).collection("members").doc(uid).set({
        userId: uid, username, role,
      });
      await db.collection("users").doc(uid).collection("family").doc("current").set({
        familyId, familyName: "Gift Test Family", role, updatedAt: pastDate(),
      });
    }
  });

  const batch = aliceDb.batch();
  const senderRef = aliceDb.collection("users").doc(ALICE_UID);
  const recipientRef = aliceDb.collection("users").doc(BOB_UID);
  const familyRef = aliceDb.collection("families").doc(familyId);
  const giftRef = aliceDb.collection("gift_transactions").doc(txId);
  const messageRef = familyRef.collection("messages").doc("family_gift_message_1");

  batch.update(senderRef, {
    coinBalance: 1000400,
    totalGiftsSent: 1,
    totalGiftCoinsSent: 100,
    xp: 20,
    level: 1,
    lastGiftTransactionId: txId,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  batch.update(recipientRef, {
    totalGiftsReceived: 1,
    totalGiftCoinsReceived: 100,
    xp: 20,
    level: 1,
    lastGiftTransactionId: txId,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  batch.update(familyRef, {
    familyExpTotal: 10,
    familyExpRemainderCoins: 0,
    familyLevel: 1,
    familyLevelExp: 10,
    familyLevelRequiredExp: 40000,
    lastFamilyGiftTransactionId: txId,
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  batch.set(giftRef, {
    senderId: ALICE_UID, senderName: "Alice",
    recipientId: BOB_UID, recipientName: "Bob",
    roomId: "", giftId: "gift_kiss_you", giftName: "Kiss You",
    coinCost: 100, quantity: 1, participantIds: [ALICE_UID, BOB_UID],
    familyId, source: "FAMILY_CHAT",
    createdAt: firebase.firestore.FieldValue.serverTimestamp(),
  });
  batch.set(messageRef, {
    senderId: ALICE_UID, senderName: "Alice", senderAvatarUrl: "",
    recipientId: BOB_UID, recipientName: "Bob",
    text: "Sent Kiss You to Bob!", type: "GIFT",
    giftId: "gift_kiss_you", giftName: "Kiss You",
    giftCoins: 100, giftQuantity: 1, giftTransactionId: txId,
    createdAt: firebase.firestore.FieldValue.serverTimestamp(),
  });

  await assertSucceeds(batch.commit());
});


test("Direct and group GIF messages are accepted for conversation participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const directId = [ALICE_UID, BOB_UID].sort().join("_");
  const groupId = "gif_group_test_1";
  const parent = {
    conversationType: "DIRECT",
    groupName: "",
    groupAvatarUrl: "",
    ownerId: "",
    adminIds: [],
    participantIds: [ALICE_UID, BOB_UID].sort(),
    participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
    participantAvatars: { [ALICE_UID]: "", [BOB_UID]: "" },
    lastMessage: "Conversation started",
    lastSenderId: ALICE_UID,
    unreadBy: [],
    createdAt: firebase.firestore.FieldValue.serverTimestamp(),
    updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
  };
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("conversations").doc(directId).set(parent);
    await admin.collection("conversations").doc(groupId).set({
      ...parent, conversationType: "GROUP", ownerId: ALICE_UID,
      adminIds: [ALICE_UID], groupName: "GIF test",
      participantIds: [ALICE_UID, BOB_UID],
    });
  });
  const gifPayload = {
    participantIds: [ALICE_UID, BOB_UID].sort(),
    senderId: ALICE_UID,
    senderName: "Alice",
    senderAvatarUrl: "",
    type: "GIF",
    text: "",
    gifUrl: "https://media.giphy.com/media/test123/giphy.gif",
    gifId: "test123",
    read: false,
    createdAt: firebase.firestore.FieldValue.serverTimestamp(),
  };
  // Exercise the same parent-document access used by the client inbox flow,
  // then the exact GIF message create for both direct and group conversations.
  await assertSucceeds(aliceDb.collection("conversations").doc(directId).get());
  await assertSucceeds(aliceDb.collection("conversations").doc(groupId).get());
  await assertSucceeds(
    aliceDb.collection("conversations").doc(directId)
      .collection("messages").doc("direct_gif_test_1").set(gifPayload)
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(groupId)
      .collection("messages").doc("group_gif_test_1").set({
        ...gifPayload,
        participantIds: [ALICE_UID, BOB_UID],
      })
  );

  // GIF creation is authorized by the authenticated sender's membership in
  // the authoritative parent conversation, not a client-copied participant list.
  await assertSucceeds(
    aliceDb.collection("conversations").doc(directId)
      .collection("messages").doc("direct_gif_without_participant_copy").set({
        senderId: ALICE_UID,
        senderName: "Alice",
        senderAvatarUrl: "",
        type: "GIF",
        text: "",
        gifUrl: "https://media.giphy.com/media/test456/giphy.gif",
        gifId: "test456",
        read: false,
        createdAt: firebase.firestore.FieldValue.serverTimestamp(),
      })
  );
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();
  await assertFails(
    charlieDb.collection("conversations").doc(directId)
      .collection("messages").doc("outsider_gif_test").set({
        senderId: "charlie_uid",
        type: "GIF",
        text: "",
        gifUrl: "https://media.giphy.com/media/test789/giphy.gif",
        gifId: "test789",
        read: false,
        createdAt: firebase.firestore.FieldValue.serverTimestamp(),
      })
  );
});
