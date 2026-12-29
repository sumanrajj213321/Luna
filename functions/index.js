const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue, FieldPath } = require("firebase-admin/firestore");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { defineSecret } = require("firebase-functions/params");
const { Timestamp } = require("firebase-admin/firestore");
const logger = require("firebase-functions/logger");
const { createHash } = require("node:crypto");

initializeApp();
const db = getFirestore();
// Preserve Firestore int64 values exactly in Node. This is required for the
// wallet cap migration and prevents JS Number rounding near the int64 ceiling.
db.settings({ useBigInt: true });
const BFF_D1_SYNC_SECRET = defineSecret("BFF_D1_SYNC_SECRET");

const MAX_WALLET_BALANCE = 9223372036854775807n;

function walletBalanceAboveLimit(rawBalance) {
  if (typeof rawBalance === "bigint") return rawBalance > MAX_WALLET_BALANCE;
  if (typeof rawBalance === "string" && /^\\d+$/.test(rawBalance)) {
    return BigInt(rawBalance) > MAX_WALLET_BALANCE;
  }
  if (typeof rawBalance === "number" && Number.isFinite(rawBalance) && rawBalance >= 0) {
    // Number(MAX_WALLET_BALANCE) rounds to 2^63. Values at that boundary
    // cannot be represented as a valid signed Firestore int64 and are capped.
    return rawBalance >= Number(MAX_WALLET_BALANCE);
  }
  return false;
}

// Admin-only, paginated wallet repair. Includes every users/{uid} document,
// including admin accounts. Dry-run is the default; pass {dryRun:false} to apply.
exports.capAllUserWalletBalances = onCall(
  { region: "asia-south1", timeoutSeconds: 540, memory: "512MiB" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
    const caller = await db.collection("users").doc(request.auth.uid).get();
    if (!["ADMIN", "SUPER_ADMIN"].includes(String(caller.get("role") || "").toUpperCase())) {
      throw new HttpsError("permission-denied", "Admin access required.");
    }

    const dryRun = request.data?.dryRun !== false;
    let cursor = null;
    let scanned = 0;
    let wouldCap = 0;
    let capped = 0;
    const sample = [];

    while (true) {
      let query = db.collection("users").orderBy(FieldPath.documentId()).limit(400);
      if (cursor) query = query.startAfter(cursor);
      const page = await query.get();
      if (page.empty) break;

      const updates = [];
      for (const user of page.docs) {
        scanned += 1;
        const raw = user.get("coinBalance");
        if (!walletBalanceAboveLimit(raw)) continue;
        wouldCap += 1;
        if (sample.length < 20) sample.push(user.id);
        updates.push(user.ref);
      }

      if (!dryRun && updates.length) {
        // Firestore batches are capped at 500 writes; each page is <=400.
        const batch = db.batch();
        for (const ref of updates) {
          batch.update(ref, {
            coinBalance: MAX_WALLET_BALANCE,
            walletBalanceCappedAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp()
          });
        }
        await batch.commit();
        capped += updates.length;
      }

      cursor = page.docs[page.docs.length - 1];
      if (page.size < 400) break;
    }

    logger.info("Wallet balance cap scan finished", {
      scanned, wouldCap, capped, dryRun, by: request.auth.uid
    });
    return {
      success: true,
      dryRun,
      limit: MAX_WALLET_BALANCE.toString(),
      scanned,
      wouldCap,
      capped,
      sampleUserIds: sample
    };
  }
);


// Frame purchases are executed with Admin SDK so client profile rules cannot
// accidentally block a valid purchase or allow a client to alter coin balances.
const { validateShopFramePurchase, SHOP_FRAME_PRICES } = require("./frame-purchase-validation");
const { calculateDailyReward, istDateKey } = require("./daily-reward");

// One-time migration for the six legacy public IDs explicitly approved for update.
const LEGACY_PUBLIC_IDS = ["743042", "310009", "515724", "563741", "875064", "102033"];

exports.migrateApprovedLegacyVibeIds = onCall({ region: "asia-south1", timeoutSeconds: 120 }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const caller = await db.collection("users").doc(request.auth.uid).get();
  const role = String(caller.get("role") || "").toUpperCase();
  if (!["ADMIN", "SUPER_ADMIN"].includes(role)) {
    throw new HttpsError("permission-denied", "Admin access required.");
  }

  const dryRun = request.data?.dryRun !== false;
  const users = db.collection("users");
  const matches = await Promise.all(LEGACY_PUBLIC_IDS.map(async (oldId) => {
    const snap = await users.where("vibeId", "==", oldId).limit(2).get();
    if (snap.size !== 1) {
      throw new HttpsError("failed-precondition",
        `Expected exactly one user for legacy ID ${oldId}; found ${snap.size}. No IDs were changed.`);
    }
    return { oldId, ref: snap.docs[0].ref };
  }));

  const plans = matches.map(({ oldId, ref }) => ({
    oldId, uid: ref.id,
    newId: oldId + String(Math.floor(Math.random() * 90) + 10)
  }));
  const newIds = plans.map((p) => p.newId);
  if (new Set(newIds).size !== newIds.length) {
    throw new HttpsError("aborted", "Generated duplicate IDs. Run again.");
  }

  // Check collisions against every current public ID before writing anything.
  for (const plan of plans) {
    const collision = await users.where("vibeId", "==", plan.newId).limit(1).get();
    if (!collision.empty) {
      throw new HttpsError("already-exists", `Generated ID collision for ${plan.newId}. Run again.`);
    }
  }

  if (dryRun) {
    return { dryRun: true, planned: plans.map(({ oldId, newId }) => ({ oldId, newId })) };
  }

  await db.runTransaction(async (tx) => {
    const snapshots = await Promise.all(plans.map((p) => tx.get(p.ref)));
    const collisionSnapshots = await Promise.all(plans.map((p) =>
      tx.get(users.where("vibeId", "==", p.newId).limit(1))
    ));
    for (let i = 0; i < plans.length; i += 1) {
      if (!snapshots[i].exists || String(snapshots[i].get("vibeId") || "") !== plans[i].oldId) {
        throw new HttpsError("aborted", "A legacy ID changed during migration. No updates applied.");
      }
      if (!collisionSnapshots[i].empty) {
        throw new HttpsError("already-exists", `Generated ID collision for ${plans[i].newId}. Run again.`);
      }
    }
    for (const plan of plans) {
      tx.update(plan.ref, {
        vibeId: plan.newId,
        updatedAt: FieldValue.serverTimestamp()
      });
    }
  });

  logger.info("Approved legacy public IDs migrated", { count: plans.length });
  return { dryRun: false, updated: plans.map(({ oldId, newId }) => ({ oldId, newId })) };
});


const NEWCOMER_FRAME_ID = "newcomer_frame";
const NEWCOMER_FRAME_MS = 7 * 24 * 60 * 60 * 1000;

async function grantNewcomerFrame(userRef) {
  const now = Timestamp.now();
  const expiry = Timestamp.fromMillis(now.toMillis() + NEWCOMER_FRAME_MS);
  return db.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    if (!snap.exists || snap.get("newcomerFrameGrantedAt")) return false;
    const data = snap.data();
    const owned = Array.isArray(data.ownedFrameIds) ? data.ownedFrameIds : [];
    const expiries = data.frameExpiresAt && typeof data.frameExpiresAt === "object" ? data.frameExpiresAt : {};
    tx.update(userRef, {
      ownedFrameIds: owned.includes(NEWCOMER_FRAME_ID) ? owned : [...owned, NEWCOMER_FRAME_ID],
      frameExpiresAt: { ...expiries, [NEWCOMER_FRAME_ID]: expiry },
      activeFrameId: NEWCOMER_FRAME_ID,
      newcomerFrameGrantedAt: now,
      newcomerFrameExpiresAt: expiry,
      newcomerFrameWelcomeSeen: false,
      updatedAt: FieldValue.serverTimestamp()
    });
    return true;
  });
}

exports.grantNewcomerFrameOnUserCreated = onDocumentCreated(
  { document: "users/{userId}", region: "asia-south1", retry: true },
  async (event) => { if (event.data) await grantNewcomerFrame(event.data.ref); }
);

exports.grantNewcomerFramesToExistingUsers = onCall(
  { region: "asia-south1", timeoutSeconds: 540, memory: "512MiB" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
    const caller = await db.collection("users").doc(request.auth.uid).get();
    if (!["ADMIN", "SUPER_ADMIN"].includes(String(caller.get("role") || "").toUpperCase())) {
      throw new HttpsError("permission-denied", "Admin access required.");
    }
    let granted = 0, skipped = 0, cursor = null;
    while (true) {
      let query = db.collection("users").orderBy(FieldPath.documentId()).limit(400);
      if (cursor) query = query.startAfter(cursor);
      const page = await query.get();
      if (page.empty) break;
      for (const doc of page.docs) {
        if (doc.get("newcomerFrameGrantedAt")) { skipped++; continue; }
        if (await grantNewcomerFrame(doc.ref)) granted++; else skipped++;
      }
      cursor = page.docs[page.docs.length - 1];
      if (page.size < 400) break;
    }
    logger.info("Newcomer frame rollout finished", { granted, skipped, by: request.auth.uid });
    return { success: true, granted, skipped };
  }
);

exports.markNewcomerFrameWelcomeSeen = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const ref = db.collection("users").doc(request.auth.uid);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (!snap.exists) throw new HttpsError("not-found", "Profile not found.");
    if (!snap.get("newcomerFrameGrantedAt")) {
      throw new HttpsError("failed-precondition", "No Newcomer frame grant exists.");
    }
    tx.update(ref, {
      newcomerFrameWelcomeSeen: true,
      updatedAt: FieldValue.serverTimestamp()
    });
  });
  return { success: true };
});

exports.equipShopFrame = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Please sign in before equipping a frame.");
  }
  const frameId = request.data && request.data.frameId;
  if (frameId !== null && frameId !== "" &&
      frameId !== "super_admin_frame" && frameId !== "__unequip_super_admin_frame" && frameId !== NEWCOMER_FRAME_ID &&
      (typeof frameId !== "string" || !Object.prototype.hasOwnProperty.call(SHOP_FRAME_PRICES, frameId))) {
    throw new HttpsError("invalid-argument", "Invalid frame item.");
  }

  const userRef = db.collection("users").doc(request.auth.uid);
  let resultFrameId = "";
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    if (!snap.exists) throw new HttpsError("not-found", "Profile not found.");
    const profile = snap.data();
    if (frameId === "super_admin_frame") {
      throw new HttpsError("failed-precondition", "The official pink frame has been retired.");
    }
    if (frameId === "__unequip_super_admin_frame") {
      const vibeId = String(profile.vibeId || "").trim().toUpperCase().replace(/^VP-/, "");
      if (vibeId !== "102033") {
        throw new HttpsError("permission-denied", "This frame is reserved for the official account.");
      }
      tx.update(userRef, {
        officialFrameEquipped: frameId === "super_admin_frame",
        updatedAt: FieldValue.serverTimestamp()
      });
    } else if (frameId === null || frameId === "") {
      tx.update(userRef, {
        activeFrameId: "",
        updatedAt: FieldValue.serverTimestamp()
      });
    } else {
      const owned = Array.isArray(profile.ownedFrameIds) ? profile.ownedFrameIds : [];
      const expiry = profile.frameExpiresAt && profile.frameExpiresAt[frameId];
      if (frameId === NEWCOMER_FRAME_ID) {
        const grantExpiry = profile.newcomerFrameExpiresAt;
        if (!profile.newcomerFrameGrantedAt || !grantExpiry ||
            typeof grantExpiry.toMillis !== "function" || grantExpiry.toMillis() <= Date.now()) {
          throw new HttpsError("failed-precondition", "Your Newcomer frame has expired.");
        }
      } else if (!owned.includes(frameId) || !expiry || typeof expiry.toMillis !== "function" ||
          expiry.toMillis() <= Date.now()) {
        throw new HttpsError("failed-precondition", "This item has expired. Purchase it again.");
      }
      tx.update(userRef, {
        activeFrameId: frameId,
        updatedAt: FieldValue.serverTimestamp()
      });
    }
    resultFrameId = frameId || "";
  });
  return { success: true, activeFrameId: resultFrameId };
});


// Re-publish the title purchase callable with the current shop catalog.
const SHOP_TITLE_PRICES = Object.freeze({
  boss: 1000,
  diamond_duchess: 2000,
  elite_ruler: 3000,
  pk_king: 4000,
  pk_queen: 5000,
  pure_love: 6000,
  royal_phantom: 7000,
  singer: 8000,
  super_rich: 9000,
  vibe_master: 10000,
  vip_member: 11000
});

exports.purchaseShopTitle = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Please sign in before purchasing a title.");
  }
  const titleId = request.data && request.data.titleId;
  if (typeof titleId !== "string" ||
      !Object.prototype.hasOwnProperty.call(SHOP_TITLE_PRICES, titleId)) {
    throw new HttpsError("invalid-argument", "Invalid title item.");
  }

  const uid = request.auth.uid;
  const userRef = db.collection("users").doc(uid);
  const price = SHOP_TITLE_PRICES[titleId];
  const now = Timestamp.now();
  const expiresAt = Timestamp.fromMillis(now.toMillis() + 3 * 24 * 60 * 60 * 1000);

  await db.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    if (!snap.exists) throw new HttpsError("not-found", "Profile not found.");
    const profile = snap.data();
    const coins = profile.coinBalance;
    if (!Number.isSafeInteger(coins) || coins < 0) {
      throw new HttpsError("failed-precondition", "Coin balance is invalid.");
    }

    const expiryMap = profile.titleExpiresAt && typeof profile.titleExpiresAt === "object"
      ? profile.titleExpiresAt
      : {};
    const currentExpiry = expiryMap[titleId];
    if (currentExpiry && typeof currentExpiry.toMillis === "function" &&
        currentExpiry.toMillis() > now.toMillis()) {
      throw new HttpsError("already-exists", "You already own this title. It expires first.");
    }
    if (coins < price) {
      throw new HttpsError("failed-precondition", `Not enough coins. Need ${price} coins.`);
    }

    const owned = Array.isArray(profile.ownedTitleIds) ? profile.ownedTitleIds : [];
    tx.update(userRef, {
      coinBalance: coins - price,
      ownedTitleIds: owned.includes(titleId) ? owned : [...owned, titleId],
      titleExpiresAt: { ...expiryMap, [titleId]: expiresAt },
      lastTitlePurchaseAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    });
  });

  logger.info("Title purchase completed", { uid, titleId, price });
  return { success: true, titleId, price, expiresAt: expiresAt.toMillis() };
});



const SHOP_CHAT_BUBBLE_PRICES = Object.freeze({
  star_witch: 1500,
  fire_dragon: 2000,
  neon_diamonds: 2500,
  cute_chick_kitty: 1500,
  cyber_mecha: 2500,
  steampunk_brass: 2000
});

exports.purchaseShopChatBubble = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Please sign in before purchasing a chat bubble.");
  }
  const bubbleId = request.data && request.data.bubbleId;
  if (typeof bubbleId !== "string" ||
      !Object.prototype.hasOwnProperty.call(SHOP_CHAT_BUBBLE_PRICES, bubbleId)) {
    throw new HttpsError("invalid-argument", "Invalid chat bubble item.");
  }

  const uid = request.auth.uid;
  const userRef = db.collection("users").doc(uid);
  const price = SHOP_CHAT_BUBBLE_PRICES[bubbleId];
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    if (!snap.exists) throw new HttpsError("not-found", "Profile not found.");
    const profile = snap.data();
    const coins = profile.coinBalance;
    if (!Number.isSafeInteger(coins) || coins < 0) {
      throw new HttpsError("failed-precondition", "Coin balance is invalid.");
    }
    const owned = Array.isArray(profile.ownedChatBubbleIds) ? profile.ownedChatBubbleIds : [];
    if (owned.includes(bubbleId)) {
      throw new HttpsError("already-exists", "You already own this chat bubble.");
    }
    if (coins < price) {
      throw new HttpsError("failed-precondition", `Not enough coins. Need ${price} coins.`);
    }
    tx.update(userRef, {
      coinBalance: coins - price,
      ownedChatBubbleIds: [...owned, bubbleId],
      updatedAt: FieldValue.serverTimestamp()
    });
  });

  logger.info("Chat bubble purchase completed", { uid, bubbleId, price });
  return { success: true, bubbleId, price };
});

exports.purchaseShopFrame = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Please sign in before purchasing a frame.");
  }
  const frameId = request.data && request.data.frameId;
  const uid = request.auth.uid;
  const userRef = db.collection("users").doc(uid);
  const now = Timestamp.now();
  let finalPrice = 0;
  let finalExpiryMillis = 0;

  try {
    await db.runTransaction(async (tx) => {
      const snap = await tx.get(userRef);
      if (!snap.exists) {
        throw new HttpsError("not-found", "Profile not found.");
      }
      const profile = snap.data();
      const coins = profile.coinBalance;
      if (!Number.isSafeInteger(coins) || coins < 0) {
        throw new HttpsError("failed-precondition", "Coin balance is invalid.");
      }
      const expiryMap = profile.frameExpiresAt && typeof profile.frameExpiresAt === "object"
        ? profile.frameExpiresAt
        : {};
      const currentExpiry = expiryMap[frameId];
      if (currentExpiry && typeof currentExpiry.toMillis === "function" &&
          currentExpiry.toMillis() > now.toMillis()) {
        throw new HttpsError("already-exists", "You already own this frame. It expires first.");
      }

      let purchase;
      try {
        purchase = validateShopFramePurchase(frameId, profile, now.toMillis());
      } catch (validationError) {
        const code = validationError.code === "invalid-argument" ? "invalid-argument" : "failed-precondition";
        throw new HttpsError(code, validationError.message);
      }
      const price = purchase.price;
      const frameExpiresAt = Timestamp.fromMillis(purchase.expiresAtMillis);
      finalPrice = price;
      finalExpiryMillis = purchase.expiresAtMillis;

      if (coins < price) {
        throw new HttpsError("failed-precondition", `Not enough coins. Need ${price} coins.`);
      }
      const owned = Array.isArray(profile.ownedFrameIds) ? profile.ownedFrameIds : [];
      tx.update(userRef, {
        coinBalance: coins - price,
        ownedFrameIds: owned.includes(frameId) ? owned : [...owned, frameId],
        frameExpiresAt: { ...expiryMap, [frameId]: frameExpiresAt },
        activeFrameId: frameId,
        lastFramePurchaseAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
    });
    logger.info("Frame purchase completed", { uid, frameId, price: finalPrice });
    return { success: true, frameId, price: finalPrice, expiresAt: finalExpiryMillis };
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    logger.error("Frame purchase failed", { uid, frameId, error: error.message });
    throw new HttpsError("internal", "Frame purchase failed. Please try again.");
  }
});

const LEVELS = [
  10000, 30000, 60000, 100000, 150000,
  220000, 300000, 400000, 550000, 750000
];

function pairKey(uidA, uidB) {
  return createHash("sha256").update([uidA, uidB].sort().join(":")).digest("hex");
}

function familiarityRequiredFor(tagType) {
  return tagType === "COUPLE" ? 10000 : 5000;
}

function levelFor(points) {
  let level = 0;
  for (let i = 0; i < LEVELS.length; i += 1) {
    if (points >= LEVELS[i]) level = i + 1;
    else break;
  }
  return level;
}

exports.recordRelationshipFamiliarity = onDocumentCreated(
  {
    document: "gift_transactions/{giftId}",
    region: "asia-south1",
    retry: true,
    secrets: [BFF_D1_SYNC_SECRET]
  },
  async (event) => {
    const gift = event.data && event.data.data();
    if (!gift) return;

    const senderId = gift.senderId;
    const recipientId = gift.recipientId;
    const coinCost = gift.coinCost;

    // Self-gifts and malformed gift records never build relationship familiarity.
    if (typeof senderId !== "string" || typeof recipientId !== "string" ||
        !senderId || !recipientId || senderId === recipientId ||
        !Number.isSafeInteger(coinCost) || coinCost <= 0) {
      return;
    }

    const pairId = pairKey(senderId, recipientId);
    const pairRef = db.collection("relationship_pairs").doc(pairId);
    const eventRef = db.collection("relationship_gift_events").doc(event.params.giftId);

    await db.runTransaction(async (tx) => {
      const [processed, pair] = await Promise.all([
        tx.get(eventRef),
        tx.get(pairRef)
      ]);
      if (processed.exists) return;

      const pairData = pair.exists ? pair.data() : {};
      const previousCoins = Number(pairData.totalGiftCoins || 0);
      const totalGiftCoins = previousCoins + coinCost;
      const familiarityPoints = Math.floor(totalGiftCoins / 10);
      const pairUpdate = {
        userIds: [senderId, recipientId].sort(),
        totalGiftCoins,
        familiarityPoints,
        level: levelFor(familiarityPoints),
        updatedAt: FieldValue.serverTimestamp()
      };

      // An accepted tag remains locked until the pair reaches 10,000 familiarity.
      const activatesTag = pairData.tagStatus === "WAITING_FAMILIARITY" &&
        familiarityPoints >= familiarityRequiredFor(pairData.acceptedTagType) &&
        ["COUPLE", "BRO", "CONFIDANT", "BESTIE"].includes(pairData.acceptedTagType);
      if (activatesTag) {
        pairUpdate.tagStatus = "ACTIVE";
        pairUpdate.tagType = pairData.acceptedTagType;
        pairUpdate.tagStartedAt = FieldValue.serverTimestamp();
        pairUpdate.activatedAtFamiliarity = familiarityPoints;
        pairUpdate.acceptedTagType = FieldValue.delete();
        const [senderProfile, recipientProfile] = await Promise.all([
          tx.get(db.collection("users").doc(senderId)),
          tx.get(db.collection("users").doc(recipientId))
        ]);
        const tagType = pairData.acceptedTagType;
        tx.set(db.collection("relationship_links").doc(senderId), {
          partnerId: recipientId,
          partnerName: recipientProfile.get("username") || recipientProfile.get("displayName") || "VibePlay user",
          partnerAvatarUrl: recipientProfile.get("avatarUrl") || "",
          tagType,
          updatedAt: FieldValue.serverTimestamp()
        });
        tx.set(db.collection("relationship_links").doc(recipientId), {
          partnerId: senderId,
          partnerName: senderProfile.get("username") || senderProfile.get("displayName") || "VibePlay user",
          partnerAvatarUrl: senderProfile.get("avatarUrl") || "",
          tagType,
          updatedAt: FieldValue.serverTimestamp()
        });
        const [userAId, userBId] = [senderId, recipientId].sort();
        const userAProfile = userAId === senderId ? senderProfile : recipientProfile;
        const userBProfile = userBId === senderId ? senderProfile : recipientProfile;
        tx.set(db.collection("relationship_public_tags").doc(pairId), {
          userIds: [userAId, userBId],
          userAName: userAProfile.get("username") || userAProfile.get("displayName") || "VibePlay user",
          userAAvatarUrl: userAProfile.get("avatarUrl") || "",
          userBName: userBProfile.get("username") || userBProfile.get("displayName") || "VibePlay user",
          userBAvatarUrl: userBProfile.get("avatarUrl") || "",
          tagType,
          updatedAt: FieldValue.serverTimestamp()
        });
      }

      tx.set(pairRef, pairUpdate, { merge: true });

      tx.create(eventRef, {
        giftId: event.params.giftId,
        pairId,
        coinCost,
        processedAt: FieldValue.serverTimestamp()
      });
    });

    // D1 is updated from this trusted server trigger, never from client-supplied
    // gift values. If the API is unavailable, throw so Firebase retries safely.
    const latestPair = await pairRef.get();
    const latest = latestPair.exists ? latestPair.data() : {};
    const syncResponse = await fetch(
      "https://yuna-api.sumanrajj213321.workers.dev/internal/v1/relationship-gifts/sync",
      {
        method: "POST",
        headers: {
          "content-type": "application/json",
          "x-yuna-sync-secret": BFF_D1_SYNC_SECRET.value()
        },
        body: JSON.stringify({
          giftId: event.params.giftId,
          senderId,
          recipientId,
          coinCost,
          totalGiftCoins: Number(latest.totalGiftCoins || 0),
          familiarityPoints: Number(latest.familiarityPoints || 0),
          level: Number(latest.level || 0),
          tagStatus: String(latest.tagStatus || "NONE"),
          tagType: String(latest.tagType || ""),
          acceptedTagType: String(latest.acceptedTagType || ""),
          ringId: String(latest.ringId || ""),
          cooldownUntil: latest.cooldownUntil && typeof latest.cooldownUntil.toMillis === "function"
            ? Math.floor(latest.cooldownUntil.toMillis() / 1000)
            : Number.isSafeInteger(latest.cooldownUntil) ? latest.cooldownUntil : null
        })
      }
    );
    if (!syncResponse.ok) {
      const detail = await syncResponse.text().catch(() => "");
      throw new Error("D1 relationship gift sync failed: HTTP " + syncResponse.status + " " + detail.slice(0, 200));
    }

    logger.info("Relationship familiarity updated and synced to D1", {
      pairId,
      giftId: event.params.giftId,
      coinCost
    });
  }
);



const FAMILY_LEVEL_EXP_REQUIREMENTS = [8000,16000,30000,60000,100000,140000,180000,240000,310000,400000,510000,650000,820000,1040000,1310000,1650000,2070000,2600000,3260000,4080000,5110000,6400000,8010000,10020000,12540000,15680000,19610000,24520000,30660000];
function familyLevelForTotalExp(totalExp) {
  let remaining = Math.max(0, Number(totalExp) || 0);
  let level = 1;
  for (const required of FAMILY_LEVEL_EXP_REQUIREMENTS) {
    if (remaining < required) break;
    remaining -= required;
    level += 1;
  }
  return { level: Math.min(30, level), levelExp: remaining,
    levelRequiredExp: level >= 30 ? 0 : FAMILY_LEVEL_EXP_REQUIREMENTS[level - 1] };
}

// Persist voice-room progression from the canonical gift ledger. The per-gift
// marker makes this trigger safe to retry; the first processed room gift also
// backfills the room total from its complete existing transaction history.
exports.recordVoiceRoomGiftExp = onDocumentCreated(
  { document: "gift_transactions/{giftId}", region: "asia-south1", retry: true },
  async (event) => {
    const gift = event.data && event.data.data();
    const roomId = gift && gift.roomId;
    const coinCost = gift && gift.coinCost;
    if (typeof roomId !== "string" || !roomId ||
        !Number.isSafeInteger(coinCost) || coinCost <= 0) return;

    const roomRef = db.collection("rooms").doc(roomId);
    const processedRef = db.collection("room_gift_processed").doc(event.params.giftId);
    await db.runTransaction(async (tx) => {
      const [processed, room] = await Promise.all([
        tx.get(processedRef),
        tx.get(roomRef)
      ]);
      if (processed.exists || !room.exists) return;

      // Treat zeroed legacy aggregates as uninitialized. A room can have a
      // long gift history even when an older client/function wrote 0 into these
      // fields; in that case rebuild from the canonical ledger (which includes
      // the newly-created gift) instead of incrementing from zero and resetting
      // a previously-earned room level.
      const storedCoins = room.get("roomGiftCoinsTotal");
      const storedExp = room.get("roomExpTotal");
      const hasAggregate = Number.isSafeInteger(storedCoins) && storedCoins > 0 &&
        Number.isSafeInteger(storedExp) && storedExp > 0;
      let totalCoins;
      if (hasAggregate) {
        totalCoins = room.get("roomGiftCoinsTotal") + coinCost;
      } else {
        const history = await tx.get(
          db.collection("gift_transactions").where("roomId", "==", roomId)
        );
        totalCoins = history.docs.reduce((sum, doc) => {
          const value = Number(doc.get("coinCost") || 0);
          return Number.isSafeInteger(value) && value > 0 ? sum + value : sum;
        }, 0);
      }

      const totalExp = Math.floor(totalCoins / 10);
      const level = Math.min(20, Math.floor(totalExp / 100000) + 1);
      tx.set(roomRef, {
        roomGiftCoinsTotal: totalCoins,
        roomExpTotal: totalExp,
        roomLevel: level,
        roomGiftProgressUpdatedAt: FieldValue.serverTimestamp()
      }, { merge: true });
      tx.create(processedRef, {
        giftId: event.params.giftId,
        roomId,
        coinCost,
        processedAt: FieldValue.serverTimestamp()
      });
    });

    logger.info("Voice room gift EXP processed", {
      giftId: event.params.giftId, roomId, coinCost
    });
  }
);

function currentFamilyWeekKey() {
  const istNow = new Date(Date.now() + 330 * 60 * 1000);
  const day = istNow.getUTCDay();
  const daysFromMonday = (day + 6) % 7;
  istNow.setUTCDate(istNow.getUTCDate() - daysFromMonday);
  return istNow.toISOString().slice(0, 10);
}

// Gift transactions are shared by Family Chat, Inbox and Voice Rooms.
exports.recordFamilyGiftExp = onDocumentCreated(
  { document: "gift_transactions/{giftId}", region: "asia-south1", retry: true },
  async (event) => {
    const gift = event.data && event.data.data();
    if (!gift) return;
    const senderId = gift.senderId;
    const recipientId = gift.recipientId;
    const coinCost = Number(gift.coinCost);
    if (typeof senderId !== "string" || !senderId ||
        typeof recipientId !== "string" || !recipientId ||
        !Number.isSafeInteger(coinCost) || coinCost <= 0) return;

    const senderRef = db.collection("users").doc(senderId).collection("family").doc("current");
    const recipientRef = db.collection("users").doc(recipientId).collection("family").doc("current");
    const processedRef = db.collection("family_gift_exp_events").doc(event.params.giftId);
    await db.runTransaction(async (tx) => {
      const [processed, sender, recipient] = await Promise.all([
        tx.get(processedRef), tx.get(senderRef), tx.get(recipientRef)
      ]);
      if (processed.exists || !sender.exists || !recipient.exists) return;
      const familyId = String(sender.get("familyId") || "");
      if (!familyId || familyId !== String(recipient.get("familyId") || "")) return;
      const familyRef = db.collection("families").doc(familyId);
      const senderMemberRef = familyRef.collection("members").doc(senderId);
      const recipientMemberRef = familyRef.collection("members").doc(recipientId);
      const [familySnap, senderMember, recipientMember] = await Promise.all([
        tx.get(familyRef), tx.get(senderMemberRef), tx.get(recipientMemberRef)
      ]);
      if (!familySnap.exists || !senderMember.exists || !recipientMember.exists) return;
      const family = familySnap.data() || {};
      const remainder = Number(family.familyExpRemainderCoins || 0);
      const oldTotal = Number(family.familyExpTotal || 0);
      if (!Number.isSafeInteger(remainder) || remainder < 0 || remainder > 9 ||
          !Number.isSafeInteger(oldTotal) || oldTotal < 0) throw new Error("Invalid Family EXP state.");
      const coinPool = remainder + coinCost;
      const earnedExp = Math.floor(coinPool / 10);
      const nextTotal = oldTotal + earnedExp;
      const progression = familyLevelForTotalExp(nextTotal);
      const weekKey = currentFamilyWeekKey();
      const previousWeeklyExp = String(family.weeklyExpWeekKey || "") === weekKey
        ? Number(family.weeklyExp || 0) : 0;
      tx.update(familyRef, {
        familyExpTotal: nextTotal,
        weeklyExp: previousWeeklyExp + earnedExp,
        weeklyExpWeekKey: weekKey,
        familyExpRemainderCoins: coinPool % 10,
        familyLevel: progression.level,
        familyLevelExp: progression.levelExp,
        familyLevelRequiredExp: progression.levelRequiredExp,
        lastFamilyGiftAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
      tx.create(processedRef, {
        giftId: event.params.giftId, familyId, senderId, recipientId,
        coinCost, earnedExp, source: String(gift.source || (gift.roomId ? "VOICE_ROOM" : "INBOX")),
        processedAt: FieldValue.serverTimestamp()
      });
    });
    logger.info("Family gift EXP processed", {
      giftId: event.params.giftId, senderId, recipientId, coinCost,
      source: String(gift.source || (gift.roomId ? "VOICE_ROOM" : "INBOX"))
    });
  }
);

// Backfill public cards for active tags created before public-profile publishing existed.
exports.syncActiveRelationshipPublicTags = onSchedule(
  {
    schedule: "every 60 minutes",
    timeZone: "Asia/Kolkata",
    region: "asia-south1"
  },
  async () => {
    const activePairs = await db.collection("relationship_pairs")
      .where("tagStatus", "==", "ACTIVE")
      .get();
    let batch = db.batch();
    let writes = 0;
    let total = 0;

    for (const pairDoc of activePairs.docs) {
      const pair = pairDoc.data();
      const userIds = Array.isArray(pair.userIds)
        ? [...new Set(pair.userIds.filter((id) => typeof id === "string" && id))]
        : [];
      if (userIds.length !== 2) continue;

      const [userAId, userBId] = userIds.sort();
      const [userA, userB] = await Promise.all([
        db.collection("users").doc(userAId).get(),
        db.collection("users").doc(userBId).get()
      ]);
      if (!userA.exists || !userB.exists) continue;

      batch.set(db.collection("relationship_public_tags").doc(pairDoc.id), {
        userIds: [userAId, userBId],
        userAName: userA.get("username") || userA.get("displayName") || "VibePlay user",
        userAAvatarUrl: userA.get("avatarUrl") || "",
        userBName: userB.get("username") || userB.get("displayName") || "VibePlay user",
        userBAvatarUrl: userB.get("avatarUrl") || "",
        tagType: pair.tagType || "",
        updatedAt: FieldValue.serverTimestamp()
      }, { merge: true });
      writes += 1;
      total += 1;

      if (writes === 450) {
        await batch.commit();
        batch = db.batch();
        writes = 0;
      }
    }

    if (writes > 0) await batch.commit();
    logger.info("Active relationship public-tag sync completed", {
      activePairsScanned: activePairs.size,
      publicTagsWritten: total
    });
  }
);


// Select which active relationship partner is featured on the user's main profile.
exports.setMainRelationshipPartner = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Please sign in first.");
    const userId = request.auth.uid;
    const partnerId = request.data && request.data.partnerId;
    if (typeof partnerId !== "string" || !partnerId || partnerId === userId || partnerId.length > 128) {
      throw new HttpsError("invalid-argument", "Choose a valid relationship partner.");
    }

    const pairId = pairKey(userId, partnerId);
    const pairRef = db.collection("relationship_pairs").doc(pairId);
    const pairSnap = await pairRef.get();
    if (!pairSnap.exists) throw new HttpsError("not-found", "Relationship tag was not found.");
    const pair = pairSnap.data();
    if (pair.tagStatus !== "ACTIVE" || !Array.isArray(pair.userIds) ||
        !pair.userIds.includes(userId) || !pair.userIds.includes(partnerId)) {
      throw new HttpsError("failed-precondition", "Only an active relationship tag can be featured.");
    }

    await db.collection("relationship_profile_selection").doc(userId).set({
      userId,
      partnerId,
      pairId,
      updatedAt: FieldValue.serverTimestamp()
    });
    return { success: true, partnerId };
  }
);


// Break an active relationship tag without deleting or resetting familiarity.
// The pair remains locked from creating another tag for seven full days.
exports.breakRelationshipTag = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Please sign in first.");
    }

    const userId = request.auth.uid;
    const otherUserId = request.data && request.data.otherUserId;
    if (typeof otherUserId !== "string" || !otherUserId ||
        otherUserId === userId || otherUserId.length > 128) {
      throw new HttpsError("invalid-argument", "A valid other user is required.");
    }

    const pairId = pairKey(userId, otherUserId);
    const pairRef = db.collection("relationship_pairs").doc(pairId);
    const cooldownUntil = Timestamp.fromMillis(Date.now() + 7 * 24 * 60 * 60 * 1000);

    await db.runTransaction(async (tx) => {
      const pairSnap = await tx.get(pairRef);
      if (!pairSnap.exists) {
        throw new HttpsError("not-found", "Relationship pair was not found.");
      }

      const pair = pairSnap.data();
      if (!Array.isArray(pair.userIds) || !pair.userIds.includes(userId) ||
          !pair.userIds.includes(otherUserId)) {
        throw new HttpsError("permission-denied", "You are not part of this relationship.");
      }
      if (pair.tagStatus !== "ACTIVE") {
        throw new HttpsError("failed-precondition", "There is no active tag to break.");
      }

      tx.update(pairRef, {
        tagStatus: "BROKEN",
        tagBrokenAt: FieldValue.serverTimestamp(),
        tagBrokenBy: userId,
        tagCooldownUntil: cooldownUntil
      });
      tx.delete(db.collection("relationship_links").doc(userId));
      tx.delete(db.collection("relationship_links").doc(otherUserId));
      tx.delete(db.collection("relationship_public_tags").doc(pairId));
      tx.delete(db.collection("relationship_couple_locks").doc(userId));
      tx.delete(db.collection("relationship_couple_locks").doc(otherUserId));
    });

    return {
      success: true,
      cooldownUntil: cooldownUntil.toDate().toISOString(),
      familiarityPreserved: true
    };
  }
);


// Buy a Couple ring securely and add it to the user's private ring inventory.
exports.buyRelationshipRing = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Please sign in first.");
    const userId = request.auth.uid;
    const ringId = request.data && request.data.ringId;
    const catalog = {
      "butterfly_love": { name: "Butterfly Love", price: 10000, asset: "butterfly_love_ring" }
    };
    const ring = catalog[ringId];
    if (!ring) throw new HttpsError("invalid-argument", "Choose a valid Couple ring.");
    const userRef = db.collection("users").doc(userId);
    let balance = 0;
    await db.runTransaction(async (tx) => {
      const snap = await tx.get(userRef);
      if (!snap.exists || snap.get("accountStatus") !== "ACTIVE") {
        throw new HttpsError("failed-precondition", "Your account is unavailable.");
      }
      const owned = Array.isArray(snap.get("ownedRelationshipRingIds"))
        ? snap.get("ownedRelationshipRingIds") : [];
      if (owned.includes(ringId)) {
        balance = Number(snap.get("coinBalance") || 0);
        return;
      }
      balance = Number(snap.get("coinBalance") || 0);
      if (!Number.isSafeInteger(balance) || balance < ring.price) {
        throw new HttpsError("failed-precondition", "Not enough coins to buy this ring.");
      }
      tx.update(userRef, {
        coinBalance: balance - ring.price,
        ownedRelationshipRingIds: FieldValue.arrayUnion(ringId),
        updatedAt: FieldValue.serverTimestamp()
      });
      balance -= ring.price;
    });
    return { success: true, ringId, owned: true, coinBalance: balance, price: ring.price };
  }
);


// Create a pending relationship invitation and enforce pair cooldown server-side.
exports.sendRelationshipInvite = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Please sign in first.");
    const senderId = request.auth.uid;
    const otherUserId = request.data && request.data.otherUserId;
    const tagType = request.data && request.data.tagType;
    const ringId = request.data && request.data.ringId;
    const proposalMessage = typeof (request.data && request.data.proposalMessage) === "string"
      ? request.data.proposalMessage.trim().slice(0, 300) : "";
    const allowedTags = ["COUPLE", "BRO", "BESTIE", "CONFIDANT"];
    if (typeof otherUserId !== "string" || !otherUserId || otherUserId === senderId ||
        otherUserId.length > 128 || !allowedTags.includes(tagType) ||
        (tagType === "COUPLE" && ringId !== "butterfly_love")) {
      throw new HttpsError("invalid-argument", "Choose a valid user, relationship tag, and Couple ring.");
    }

    const senderRef = db.collection("users").doc(senderId);
    const recipientRef = db.collection("users").doc(otherUserId);
    const pairId = pairKey(senderId, otherUserId);
    const pairRef = db.collection("relationship_pairs").doc(pairId);
    const inviteRef = db.collection("relationship_invites").doc();
    const notificationRef = db.collection("notifications").doc();

    await db.runTransaction(async (tx) => {
      const senderFollowingRef = senderRef.collection("following").doc(otherUserId);
      const [senderSnap, recipientSnap, pairSnap, followingSnap] = await Promise.all([
        tx.get(senderRef), tx.get(recipientRef), tx.get(pairRef), tx.get(senderFollowingRef)
      ]);
      // Older valid profiles may not have accountStatus populated yet.
      // Treat a missing status as active; block only explicitly disabled accounts.
      if (!senderSnap.exists || !recipientSnap.exists ||
          (senderSnap.get("accountStatus") != null && senderSnap.get("accountStatus") !== "ACTIVE") ||
          (recipientSnap.get("accountStatus") != null && recipientSnap.get("accountStatus") !== "ACTIVE")) {
        throw new HttpsError("not-found", "The selected user is unavailable.");
      }
      if (!followingSnap.exists) {
        throw new HttpsError("permission-denied", "You can invite only users you follow.");
      }
      const pair = pairSnap.exists ? pairSnap.data() : {};
      if (tagType === "COUPLE") {
        const [senderPairs, recipientPairs] = await Promise.all([
          tx.get(db.collection("relationship_pairs").where("userIds", "array-contains", senderId)),
          tx.get(db.collection("relationship_pairs").where("userIds", "array-contains", otherUserId))
        ]);
        const hasExistingCouple = [...senderPairs.docs, ...recipientPairs.docs]
          .filter((doc) => doc.id !== pairId)
          .some((doc) => {
            const data = doc.data();
            return data.tagType === "COUPLE" ||
              data.acceptedTagType === "COUPLE" ||
              data.pendingTagType === "COUPLE";
          });
        if (hasExistingCouple) {
          throw new HttpsError("failed-precondition", "Each user can have only one Couple relationship tag.");
        }
      }
      const requiredFamiliarity = familiarityRequiredFor(tagType);
      const currentFamiliarity = Number(pair.familiarityPoints || 0);
      if (!Number.isSafeInteger(currentFamiliarity) || currentFamiliarity < requiredFamiliarity) {
        throw new HttpsError(
          "failed-precondition",
          "You need " + requiredFamiliarity.toLocaleString("en-IN") + " familiarity for this relationship tag."
        );
      }
      if (pair.tagStatus === "ACTIVE") {
        throw new HttpsError("already-exists", "You already have an active relationship tag with this user.");
      }
      if (pair.pendingInviteId) {
        const oldInviteRef = db.collection("relationship_invites").doc(pair.pendingInviteId);
        const oldInviteSnap = await tx.get(oldInviteRef);
        const oldInvite = oldInviteSnap.exists ? oldInviteSnap.data() : null;
        const oldExpiry = oldInvite && oldInvite.expiresAt && typeof oldInvite.expiresAt.toMillis === "function"
          ? oldInvite.expiresAt.toMillis()
          : oldInvite && oldInvite.createdAt && typeof oldInvite.createdAt.toMillis === "function"
            ? oldInvite.createdAt.toMillis() + 48 * 60 * 60 * 1000
            : Date.now() + 48 * 60 * 60 * 1000;
        if (oldInvite && oldInvite.status === "PENDING" && oldExpiry > Date.now()) {
          throw new HttpsError("already-exists", "A relationship invitation is already pending.");
        }
        if (oldInvite && oldInvite.status === "PENDING") {
          tx.update(oldInviteRef, {
            status: "REJECTED", autoRejected: true, rejectionReason: "NO_RESPONSE_48_HOURS",
            respondedAt: FieldValue.serverTimestamp()
          });
          if (oldInvite.notificationId) {
            tx.set(db.collection("notifications").doc(oldInvite.notificationId), { read: true }, { merge: true });
          }
        }
        tx.set(pairRef, {
          tagStatus: "NONE", pendingInviteId: FieldValue.delete(),
          pendingTagType: FieldValue.delete(), invitedBy: FieldValue.delete(),
          invitedTo: FieldValue.delete(), pendingAt: FieldValue.delete()
        }, { merge: true });
      }
      if (pair.tagCooldownUntil && pair.tagCooldownUntil.toMillis() > Date.now()) {
        throw new HttpsError("failed-precondition", "You can invite this user again after the seven-day cooldown.");
      }

      const senderName = String(senderSnap.get("username") || "VibeUser").slice(0, 60);
      const recipientName = String(recipientSnap.get("username") || "VibeUser").slice(0, 60);
      if (tagType === "COUPLE") {
        const ownedRings = Array.isArray(senderSnap.get("ownedRelationshipRingIds"))
          ? senderSnap.get("ownedRelationshipRingIds") : [];
        if (!ownedRings.includes(ringId)) {
          throw new HttpsError("failed-precondition", "Buy the selected Couple ring before proposing.");
        }
      }
      const ringName = ringId === "butterfly_love" ? "Butterfly Love" : "";
      const senderAvatar = String(senderSnap.get("avatarUrl") || "");
      const recipientAvatar = String(recipientSnap.get("avatarUrl") || "");
      tx.create(inviteRef, {
        pairId, inviterId: senderId, invitedTo: otherUserId,
        inviterName: senderName, invitedName: recipientName,
        inviterAvatarUrl: senderAvatar, invitedAvatarUrl: recipientAvatar,
        tagType, ringId: tagType === "COUPLE" ? ringId : "",
        ringName, proposalMessage: tagType === "COUPLE"
          ? (proposalMessage || "A little ring, a special promise. Will you be my partner?")
          : "",
        status: "PENDING", notificationId: notificationRef.id,
        createdAt: FieldValue.serverTimestamp(),
        expiresAt: Timestamp.fromMillis(Date.now() + 48 * 60 * 60 * 1000)
      });
      tx.set(pairRef, {
        userIds: [senderId, otherUserId].sort(),
        userDisplayNames: { [senderId]: senderName, [otherUserId]: recipientName },
        userAvatarUrls: { [senderId]: senderAvatar, [otherUserId]: recipientAvatar },
        tagStatus: "PENDING", pendingInviteId: inviteRef.id,
        pendingTagType: tagType, invitedBy: senderId, invitedTo: otherUserId,
        pendingAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp()
      }, { merge: true });
      tx.create(notificationRef, {
        recipientId: otherUserId, senderId, senderName,
        type: "RELATIONSHIP_INVITE", title: "Relationship invitation",
        body: tagType === "COUPLE"
          ? senderName + " sent you a Couple proposal with " + ringName + "."
          : senderName + " invited you to become " + tagType.toLowerCase() + ".",
        targetId: inviteRef.id, read: false, createdAt: FieldValue.serverTimestamp()
      });
    });
    return { success: true, inviteId: inviteRef.id };
  }
);

// Only the invited user can accept or reject a pending invitation.
exports.respondRelationshipInvite = onCall(
  { region: "asia-south1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Please sign in first.");
    const userId = request.auth.uid;
    const inviteId = request.data && request.data.inviteId;
    const accept = request.data && request.data.accept;
    if (typeof inviteId !== "string" || !inviteId || inviteId.length > 128 ||
        typeof accept !== "boolean") {
      throw new HttpsError("invalid-argument", "Invalid invitation response.");
    }
    const inviteRef = db.collection("relationship_invites").doc(inviteId);
    let inviterId = "";
    let pairId = "";
    let expired = false;
    let coupleLockRefs = null;
    await db.runTransaction(async (tx) => {
      const inviteSnap = await tx.get(inviteRef);
      if (!inviteSnap.exists) throw new HttpsError("not-found", "Invitation not found.");
      const invite = inviteSnap.data();
      if (invite.invitedTo !== userId) {
        throw new HttpsError("permission-denied", "Only the invited user can respond.");
      }
      if (invite.status !== "PENDING") {
        throw new HttpsError("failed-precondition", "This invitation has already been answered.");
      }
      pairId = invite.pairId;
      inviterId = invite.inviterId;
      if (typeof pairId !== "string" || !pairId || typeof inviterId !== "string" || !inviterId ||
          !["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(invite.tagType)) {
        throw new HttpsError("failed-precondition", "This invitation is invalid.");
      }
      const pairRef = db.collection("relationship_pairs").doc(pairId);
      const pairSnap = await tx.get(pairRef);
      if (!pairSnap.exists || pairSnap.get("pendingInviteId") !== inviteId ||
          pairSnap.get("invitedBy") !== inviterId || pairSnap.get("invitedTo") !== userId ||
          pairSnap.get("pendingTagType") !== invite.tagType) {
        throw new HttpsError("failed-precondition", "This invitation is no longer active.");
      }
      const expiryMs = invite.expiresAt && typeof invite.expiresAt.toMillis === "function"
        ? invite.expiresAt.toMillis()
        : invite.createdAt && typeof invite.createdAt.toMillis === "function"
          ? invite.createdAt.toMillis() + 48 * 60 * 60 * 1000
          : 0;
      const now = FieldValue.serverTimestamp();
      if (accept && invite.tagType === "COUPLE") {
        const [inviterPairs, recipientPairs] = await Promise.all([
          tx.get(db.collection("relationship_pairs").where("userIds", "array-contains", inviterId)),
          tx.get(db.collection("relationship_pairs").where("userIds", "array-contains", userId))
        ]);
        const hasExistingCouple = [...inviterPairs.docs, ...recipientPairs.docs]
          .filter((doc) => doc.id !== pairId)
          .some((doc) => {
            const data = doc.data();
            return data.tagType === "COUPLE" ||
              data.acceptedTagType === "COUPLE" ||
              data.pendingTagType === "COUPLE";
          });
        if (hasExistingCouple) {
          throw new HttpsError("failed-precondition", "Each user can have only one Couple relationship tag.");
        }
        const inviterLockRef = db.collection("relationship_couple_locks").doc(inviterId);
        const recipientLockRef = db.collection("relationship_couple_locks").doc(userId);
        const [inviterLock, recipientLock] = await Promise.all([
          tx.get(inviterLockRef), tx.get(recipientLockRef)
        ]);
        if (inviterLock.exists || recipientLock.exists) {
          throw new HttpsError("failed-precondition", "One of these users already has a Couple relationship.");
        }
        coupleLockRefs = { inviterLockRef, recipientLockRef };
      }
      if (expiryMs > 0 && expiryMs <= Date.now()) {
        tx.update(inviteRef, {
          status: "REJECTED", autoRejected: true,
          rejectionReason: "NO_RESPONSE_48_HOURS", respondedAt: now
        });
        if (invite.notificationId) {
          tx.set(db.collection("notifications").doc(invite.notificationId), { read: true }, { merge: true });
        }
        tx.update(pairRef, {
          tagStatus: "NONE", pendingInviteId: FieldValue.delete(),
          pendingTagType: FieldValue.delete(), invitedBy: FieldValue.delete(),
          invitedTo: FieldValue.delete(), pendingAt: FieldValue.delete(),
          updatedAt: now
        });
        expired = true;
        return;
      }
      const familiarityPoints = Number(pairSnap.get("familiarityPoints") || 0);
      const canActivate = accept && familiarityPoints >= familiarityRequiredFor(invite.tagType);
      let inviterProfile = null;
      let recipientProfile = null;
      if (canActivate) {
        [inviterProfile, recipientProfile] = await Promise.all([
          tx.get(db.collection("users").doc(inviterId)),
          tx.get(db.collection("users").doc(userId))
        ]);
      }
      tx.update(inviteRef, {
        status: accept ? "ACCEPTED" : "REJECTED",
        respondedAt: now
      });
      if (accept) {
        if (canActivate) {
          tx.set(db.collection("relationship_links").doc(inviterId), {
            partnerId: userId,
            partnerName: recipientProfile.get("username") || recipientProfile.get("displayName") || "VibePlay user",
            partnerAvatarUrl: recipientProfile.get("avatarUrl") || "",
            tagType: invite.tagType,
            ringId: invite.tagType === "COUPLE" ? (invite.ringId || "") : "",
            ringName: invite.tagType === "COUPLE" ? (invite.ringName || "") : "",
            updatedAt: now
          });
          tx.set(db.collection("relationship_links").doc(userId), {
            partnerId: inviterId,
            partnerName: inviterProfile.get("username") || inviterProfile.get("displayName") || "VibePlay user",
            partnerAvatarUrl: inviterProfile.get("avatarUrl") || "",
            tagType: invite.tagType,
            ringId: invite.tagType === "COUPLE" ? (invite.ringId || "") : "",
            ringName: invite.tagType === "COUPLE" ? (invite.ringName || "") : "",
            updatedAt: now
          });
          const [userAId, userBId] = [inviterId, userId].sort();
          const userAProfile = userAId === inviterId ? inviterProfile : recipientProfile;
          const userBProfile = userBId === inviterId ? inviterProfile : recipientProfile;
          tx.set(db.collection("relationship_public_tags").doc(pairId), {
            userIds: [userAId, userBId],
            userAName: userAProfile.get("username") || userAProfile.get("displayName") || "VibePlay user",
            userAAvatarUrl: userAProfile.get("avatarUrl") || "",
            userBName: userBProfile.get("username") || userBProfile.get("displayName") || "VibePlay user",
            userBAvatarUrl: userBProfile.get("avatarUrl") || "",
            tagType: invite.tagType,
            ringId: invite.tagType === "COUPLE" ? (invite.ringId || "") : "",
            ringName: invite.tagType === "COUPLE" ? (invite.ringName || "") : "",
            updatedAt: now
          });
          if (coupleLockRefs) {
            tx.create(coupleLockRefs.inviterLockRef, {
              userId: inviterId,
              partnerId: userId,
              pairId,
              createdAt: now
            });
            tx.create(coupleLockRefs.recipientLockRef, {
              userId,
              partnerId: inviterId,
              pairId,
              createdAt: now
            });
          }
        }
        tx.update(pairRef, {
          tagStatus: canActivate ? "ACTIVE" : "WAITING_FAMILIARITY",
          ...(canActivate ? {
            tagType: invite.tagType,
            ...(invite.tagType === "COUPLE" ? {
              ringId: invite.ringId || "",
              ringName: invite.ringName || ""
            } : {}),
            tagStartedAt: now,
            activatedAtFamiliarity: familiarityPoints
          } : {
            acceptedTagType: invite.tagType
          }),
          activeInviteId: inviteId,
          pendingInviteId: FieldValue.delete(),
          pendingTagType: FieldValue.delete(),
          invitedBy: FieldValue.delete(), invitedTo: FieldValue.delete(),
          pendingAt: FieldValue.delete(), updatedAt: now
        });
      } else {
        tx.update(pairRef, {
          tagStatus: "NONE",
          pendingInviteId: FieldValue.delete(),
          pendingTagType: FieldValue.delete(),
          invitedBy: FieldValue.delete(), invitedTo: FieldValue.delete(),
          pendingAt: FieldValue.delete(), updatedAt: now
        });
      }
    });

    if (expired) {
      throw new HttpsError("deadline-exceeded", "This invitation expired after 48 hours without a response.");
    }
    const responder = await db.collection("users").doc(userId).get();
    const responderName = String(responder.get("username") || "VibeUser").slice(0, 60);
    await db.collection("notifications").add({
      recipientId: inviterId, senderId: userId, senderName: responderName,
      type: "SYSTEM",
      title: accept ? "Relationship invitation accepted" : "Relationship invitation declined",
      body: responderName + (accept ? " accepted your relationship invitation." : " declined your relationship invitation."),
      targetId: pairId, read: false, createdAt: FieldValue.serverTimestamp()
    });
    return { success: true, status: accept ? "ACCEPTED" : "REJECTED" };
  }
);


// Automatically reject unanswered relationship invitations after 48 hours.
// Scan by document ID so legacy records without createdAt are not silently skipped.
exports.expireRelationshipInvites = onSchedule(
  {
    schedule: "every 15 minutes",
    timeZone: "Asia/Kolkata",
    region: "asia-south1",
    retryCount: 3
  },
  async () => {
    const nowMs = Date.now();
    const pageSize = 250;
    let cursor = null;
    let expiredCount = 0;

    while (true) {
      let query = db.collection("relationship_invites")
        .orderBy(FieldPath.documentId(), "asc")
        .limit(pageSize);
      if (cursor) query = query.startAfter(cursor);
      const page = await query.get();
      if (page.empty) break;

      for (const inviteDoc of page.docs) {
        const invite = inviteDoc.data();
        if (invite.status !== "PENDING") continue;
        const expiresAtMs = invite.expiresAt && typeof invite.expiresAt.toMillis === "function"
          ? invite.expiresAt.toMillis()
          : invite.createdAt && typeof invite.createdAt.toMillis === "function"
            ? invite.createdAt.toMillis() + 48 * 60 * 60 * 1000
            : 0;
        if (!expiresAtMs || expiresAtMs > nowMs) continue;

        const inviteRef = inviteDoc.ref;
        const pairRef = db.collection("relationship_pairs").doc(invite.pairId);
        const result = await db.runTransaction(async (tx) => {
          const [freshInvite, freshPair] = await Promise.all([tx.get(inviteRef), tx.get(pairRef)]);
          if (!freshInvite.exists || freshInvite.get("status") !== "PENDING") return null;
          const current = freshInvite.data();
          const currentExpiry = current.expiresAt && typeof current.expiresAt.toMillis === "function"
            ? current.expiresAt.toMillis()
            : current.createdAt && typeof current.createdAt.toMillis === "function"
              ? current.createdAt.toMillis() + 48 * 60 * 60 * 1000
              : 0;
          if (!currentExpiry || currentExpiry > Date.now()) return null;

          tx.update(inviteRef, {
            status: "REJECTED", autoRejected: true,
            rejectionReason: "NO_RESPONSE_48_HOURS",
            respondedAt: FieldValue.serverTimestamp()
          });
          if (current.notificationId) {
            tx.set(db.collection("notifications").doc(current.notificationId), { read: true }, { merge: true });
          }
          if (freshPair.exists && freshPair.get("pendingInviteId") === inviteDoc.id) {
            tx.update(pairRef, {
              tagStatus: "NONE", pendingInviteId: FieldValue.delete(),
              pendingTagType: FieldValue.delete(), invitedBy: FieldValue.delete(),
              invitedTo: FieldValue.delete(), pendingAt: FieldValue.delete(),
              updatedAt: FieldValue.serverTimestamp()
            });
          }
          return { inviterId: current.inviterId, invitedTo: current.invitedTo, pairId: current.pairId };
        });

        if (result && result.inviterId) {
          await db.collection("notifications").add({
            recipientId: result.inviterId,
            senderId: result.invitedTo || "VIBEPLAY_SYSTEM",
            senderName: "VibePlay",
            type: "SYSTEM",
            title: "Relationship invitation expired",
            body: "Your relationship invitation was automatically rejected because there was no response within 48 hours.",
            targetId: result.pairId || "",
            read: false,
            createdAt: FieldValue.serverTimestamp()
          });
          expiredCount += 1;
        }
      }

      cursor = page.docs[page.docs.length - 1];
      if (page.size < pageSize) break;
    }

    logger.info("Relationship invitation expiry scan completed", { expiredCount });
  }
);





// Yuna email OTP signup endpoints (EmailJS-backed).
Object.assign(exports, require("./email-otp"));


exports.claimDailyLoginReward = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Please sign in to claim your login reward.");
  }
  const uid = request.auth.uid;
  const userRef = db.collection("users").doc(uid);
  const today = istDateKey();
  let result;
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(userRef);
    if (!snap.exists) throw new HttpsError("not-found", "Profile not found.");
    const profile = snap.data();
    if (profile.accountStatus !== "ACTIVE") {
      throw new HttpsError("permission-denied", "This account cannot claim rewards.");
    }
    try {
      result = calculateDailyReward(
        profile.lastDailyClaimDay || "",
        profile.loginRewardStreakDay || 0,
        today
      );
    } catch (error) {
      throw new HttpsError(error.code || "already-exists", error.message);
    }
    const balance = profile.coinBalance;
    if (!Number.isSafeInteger(balance) || balance < 0) {
      throw new HttpsError("failed-precondition", "Coin balance is invalid.");
    }
    tx.update(userRef, {
      coinBalance: balance + result.coins,
      lastDailyClaimDay: today,
      lastDailyClaimAt: FieldValue.serverTimestamp(),
      loginRewardStreakDay: result.day,
      loginRewardLastDay: today,
      updatedAt: FieldValue.serverTimestamp()
    });
  });
  return { success: true, day: result.day, coins: result.coins, date: today };
});


// VibePlay Official Super Admin. This allowlist is enforced only on trusted server code.
const SUPER_ADMIN_UID = "u1FN0fPZ23TNt3wC8Yfed8tQ6tH3";

async function requireSuperAdmin(request) {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in with the VibePlay Official account.");
  }

  const uid = request.auth.uid;
  if (uid === SUPER_ADMIN_UID) return uid;

  // Also authorize the official Vibe ID after verifying it against the
  // authenticated user's own Firestore document (never trust a client payload).
  const userSnapshot = await db.collection("users").doc(uid).get();
  const storedVibeId = String(userSnapshot.get("vibeId") || "")
    .trim()
    .toUpperCase()
    .replace(/^VP-/, "");
  if (userSnapshot.exists && storedVibeId === "102033") return uid;

  throw new HttpsError("permission-denied", "Only the VibePlay Official account can manage events.");
}

function safeEventText(value, maxLength) {
  return typeof value === "string" ? value.trim().slice(0, maxLength) : "";
}

function eventMillis(value) {
  return Number.isSafeInteger(value) && value > 0 ? value : 0;
}

// Admin-only event management. Event writes never come directly from Android clients.
exports.adminManageEvent = onCall({ region: "asia-south1" }, async (request) => {
  const adminUid = await requireSuperAdmin(request);
  const data = request.data || {};
  const action = safeEventText(data.action, 24);
  const eventId = safeEventText(data.eventId, 128);

  if (action === "upsert") {
    const title = safeEventText(data.title, 70);
    const subtitle = safeEventText(data.subtitle, 100);
    const description = safeEventText(data.description, 1200);
    const bannerImageUrl = safeEventText(data.bannerImageUrl, 1000);
    const registrationUrl = safeEventText(data.registrationUrl, 1000);
    const startsAtMs = eventMillis(data.startsAtMillis);
    const endsAtMs = eventMillis(data.endsAtMillis);

    if (title.length < 3 || !startsAtMs || !endsAtMs || endsAtMs <= startsAtMs) {
      throw new HttpsError("invalid-argument", "Enter an event name and a valid start/end time.");
    }
    if (bannerImageUrl && !/^https:\/\/\S+$/i.test(bannerImageUrl)) {
      throw new HttpsError("invalid-argument", "Banner image must use an HTTPS URL.");
    }
    if (registrationUrl && !/^https:\/\/\S+$/i.test(registrationUrl)) {
      throw new HttpsError("invalid-argument", "Registration link must use an HTTPS URL.");
    }

    const ref = eventId ? db.collection("events").doc(eventId) : db.collection("events").doc();
    let existingStatus = "";
    if (eventId) {
      const existing = await ref.get();
      if (!existing.exists) throw new HttpsError("not-found", "Event not found.");
      existingStatus = existing.get("status") || "";
    }
    const now = Date.now();
    const computedStatus = startsAtMs > now ? "SCHEDULED" : (endsAtMs > now ? "ACTIVE" : "ENDED");
    const status = ["PAUSED", "CANCELLED", "ENDED"].includes(existingStatus) ? existingStatus : computedStatus;
    await ref.set({
      title,
      subtitle,
      description,
      bannerImageUrl,
      registrationUrl,
      startsAt: Timestamp.fromMillis(startsAtMs),
      endsAt: Timestamp.fromMillis(endsAtMs),
      status,
      leaderboardFrozen: ["ENDED", "CANCELLED"].includes(status),
      createdBy: adminUid,
      updatedAt: FieldValue.serverTimestamp(),
      ...(eventId ? {} : { createdAt: FieldValue.serverTimestamp(), totalGiftCoins: 0, giftTransactionCount: 0, participantCount: 0 })
    }, { merge: true });
    return { success: true, eventId: ref.id, status };
  }

  if (!eventId) throw new HttpsError("invalid-argument", "Event ID is required.");
  const ref = db.collection("events").doc(eventId);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpsError("not-found", "Event not found.");

  if (action === "end") {
    await ref.update({
      status: "ENDED",
      leaderboardFrozen: true,
      endedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    });
    return { success: true, eventId, status: "ENDED" };
  }
  if (action === "pause") {
    await ref.update({ status: "PAUSED", updatedAt: FieldValue.serverTimestamp() });
    return { success: true, eventId, status: "PAUSED" };
  }
  if (action === "resume") {
    const event = snap.data();
    const now = Date.now();
    const start = event.startsAt && event.startsAt.toMillis ? event.startsAt.toMillis() : 0;
    const end = event.endsAt && event.endsAt.toMillis ? event.endsAt.toMillis() : 0;
    if (!start || !end || end <= now) {
      throw new HttpsError("failed-precondition", "This event has already ended. Create a new event instead.");
    }
    const status = start > now ? "SCHEDULED" : "ACTIVE";
    await ref.update({ status, leaderboardFrozen: false, updatedAt: FieldValue.serverTimestamp() });
    return { success: true, eventId, status };
  }
  if (action === "cancel") {
    await ref.update({
      status: "CANCELLED",
      leaderboardFrozen: true,
      cancelledAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp()
    });
    return { success: true, eventId, status: "CANCELLED" };
  }
  throw new HttpsError("invalid-argument", "Unsupported event action.");
});

// Count only verified gift_transactions created inside an active event window.
// coinCost is the transaction's already-aggregated total (including gift quantity).
exports.recordEventGiftCoins = onDocumentCreated(
  { document: "gift_transactions/{giftId}", region: "asia-south1", retry: true },
  async (event) => {
    const gift = event.data && event.data.data();
    if (!gift) return;
    const senderId = gift.senderId;
    const coinCost = gift.coinCost;
    const createdAt = gift.createdAt;
    if (typeof senderId !== "string" || !senderId ||
        !Number.isSafeInteger(coinCost) || coinCost <= 0 ||
        !createdAt || typeof createdAt.toMillis !== "function") return;

    const createdAtMs = createdAt.toMillis();
    const events = await db.collection("events").get();
    for (const eventDoc of events.docs) {
      const eventData = eventDoc.data();
      const startsAtMs = eventData.startsAt && eventData.startsAt.toMillis ? eventData.startsAt.toMillis() : 0;
      const endsAtMs = eventData.endsAt && eventData.endsAt.toMillis ? eventData.endsAt.toMillis() : 0;
      if (!startsAtMs || !endsAtMs || createdAtMs < startsAtMs || createdAtMs >= endsAtMs ||
          eventData.leaderboardFrozen === true || ["PAUSED", "CANCELLED", "ENDED"].includes(eventData.status)) continue;
      if (eventData.status === "SCHEDULED" && createdAtMs >= startsAtMs) {
        await eventDoc.ref.update({ status: "ACTIVE", updatedAt: FieldValue.serverTimestamp() });
      }

      const entryRef = eventDoc.ref.collection("gift_entries").doc(event.params.giftId);
      const leaderboardRef = eventDoc.ref.collection("leaderboard").doc(senderId);
      await db.runTransaction(async (tx) => {
        const [entrySnap, leaderboardSnap, freshEventSnap] = await Promise.all([
          tx.get(entryRef), tx.get(leaderboardRef), tx.get(eventDoc.ref)
        ]);
        if (entrySnap.exists || !freshEventSnap.exists) return;
        const freshEvent = freshEventSnap.data();
        const freshStart = freshEvent.startsAt && freshEvent.startsAt.toMillis ? freshEvent.startsAt.toMillis() : 0;
        const freshEnd = freshEvent.endsAt && freshEvent.endsAt.toMillis ? freshEvent.endsAt.toMillis() : 0;
        if (!["ACTIVE", "SCHEDULED"].includes(freshEvent.status) || freshEvent.leaderboardFrozen === true ||
            createdAtMs < freshStart || createdAtMs >= freshEnd) return;

        const oldCoins = leaderboardSnap.exists ? Number(leaderboardSnap.get("eventGiftCoins") || 0) : 0;
        const oldGiftCount = leaderboardSnap.exists ? Number(leaderboardSnap.get("giftCount") || 0) : 0;
        const quantity = Number.isSafeInteger(gift.quantity) && gift.quantity > 0 ? gift.quantity : 1;
        tx.create(entryRef, {
          giftTransactionId: event.params.giftId,
          senderId,
          senderName: safeEventText(gift.senderName, 60) || "VibePlay user",
          recipientId: safeEventText(gift.recipientId, 128),
          coinCost,
          quantity,
          createdAt
        });
        tx.set(leaderboardRef, {
          userId: senderId,
          username: safeEventText(gift.senderName, 60) || "VibePlay user",
          eventGiftCoins: oldCoins + coinCost,
          giftCount: oldGiftCount + quantity,
          transactionCount: (leaderboardSnap.exists ? Number(leaderboardSnap.get("transactionCount") || 0) : 0) + 1,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });
        tx.update(eventDoc.ref, {
          totalGiftCoins: FieldValue.increment(coinCost),
          giftTransactionCount: FieldValue.increment(1),
          participantCount: FieldValue.increment(leaderboardSnap.exists ? 0 : 1),
          updatedAt: FieldValue.serverTimestamp()
        });
      });
    }
  }
);

// Event start/end timestamps are enforced on each gift transaction and by admin actions.
// No scheduled Cloud Scheduler job is required for this feature.



// Family daily tasks: server-owned progress and idempotent reward claims.
const FAMILY_TASK_REWARDS = Object.freeze({ checkIn: 500, message: 500, gift: 500, room: 2000, interact: 500 });
function istDayKey(date = new Date()) {
  return new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Kolkata", year: "numeric", month: "2-digit", day: "2-digit" }).format(date);
}
async function incrementFamilyTask(familyId, userId, task, eventId) {
  if (!FAMILY_TASK_REWARDS[task]) return;
  const day = istDayKey();
  const progressRef = db.collection("families").doc(familyId).collection("dailyTaskProgress").doc(userId + "_" + day);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(progressRef);
    const data = snap.exists ? snap.data() : {};
    const eventIds = Array.isArray(data.eventIds) ? data.eventIds : [];
    if (eventIds.includes(eventId)) return;
    const counts = { ...(data.counts || {}) };
    counts[task] = Math.min(task === "room" ? 300 : 1, Number(counts[task] || 0) + 1);
    tx.set(progressRef, {
      userId, familyId, day, counts,
      eventIds: [...eventIds.slice(-99), eventId],
      updatedAt: FieldValue.serverTimestamp()
    }, { merge: true });
  });
}
exports.trackFamilyDailyMessage = onDocumentCreated(
  { document: "families/{familyId}/messages/{messageId}", region: "asia-south1", retry: true },
  async (event) => {
    const data = event.data?.data();
    if (!data || !data.senderId || !["TEXT", "GIFT"].includes(data.type || "TEXT")) return;
    await incrementFamilyTask(event.params.familyId, data.senderId, data.type === "GIFT" ? "gift" : "message", event.params.messageId);
    if (typeof data.replyToId === "string" && data.replyToId.length > 0) {
      await incrementFamilyTask(event.params.familyId, data.senderId, "interact", event.params.messageId + "_reply");
    }
  }
);
exports.recordFamilyDailyCheckIn = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const familyId = String(request.data?.familyId || "");
  if (!familyId || familyId.length > 128) throw new HttpsError("invalid-argument", "Invalid Family.");
  const familyRef = db.collection("families").doc(familyId);
  const memberRef = familyRef.collection("members").doc(request.auth.uid);
  const member = await memberRef.get();
  if (!member.exists) throw new HttpsError("permission-denied", "Join the Family first.");
  const day = istDayKey();
  const progressRef = familyRef.collection("dailyTaskProgress").doc(request.auth.uid + "_" + day);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(progressRef);
    const data = snap.exists ? snap.data() : {};
    const counts = { ...(data.counts || {}) };
    if (counts.checkIn) throw new HttpsError("already-exists", "Family check-in already completed today.");
    counts.checkIn = 1;
    tx.set(progressRef, { userId: request.auth.uid, familyId, day, counts, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
  });
  return { success: true, day };
});
exports.claimFamilyDailyTask = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const familyId = String(request.data?.familyId || "");
  const task = String(request.data?.task || "");
  const reward = FAMILY_TASK_REWARDS[task];
  if (!familyId || familyId.length > 128 || !reward) throw new HttpsError("invalid-argument", "Invalid task.");
  const uid = request.auth.uid;
  const familyRef = db.collection("families").doc(familyId);
  const memberRef = familyRef.collection("members").doc(uid);
  const day = istDayKey();
  const progressRef = familyRef.collection("dailyTaskProgress").doc(uid + "_" + day);
  const claimRef = familyRef.collection("dailyTaskClaims").doc(uid + "_" + day + "_" + task);
  const userRef = db.collection("users").doc(uid);
  await db.runTransaction(async (tx) => {
    const [member, progress, claim, user] = await Promise.all([tx.get(memberRef), tx.get(progressRef), tx.get(claimRef), tx.get(userRef)]);
    if (!member.exists || !user.exists) throw new HttpsError("permission-denied", "Family membership required.");
    if (claim.exists) throw new HttpsError("already-exists", "This task reward was already claimed today.");
    const count = Number(progress.data()?.counts?.[task] || 0);
    const target = task === "room" ? 5 : 1;
    if (count < target) throw new HttpsError("failed-precondition", "Complete the task before claiming.");
    const rawBalance = user.get("coinBalance");
    if (!Number.isSafeInteger(rawBalance) || rawBalance < 0 ||
        rawBalance > Number.MAX_SAFE_INTEGER - reward) {
      throw new HttpsError("failed-precondition", "Coin balance is invalid or exceeds the safe integer limit. No reward was credited.");
    }
    const balance = rawBalance;
    tx.update(userRef, { coinBalance: balance + reward, updatedAt: FieldValue.serverTimestamp() });
    tx.create(claimRef, { userId: uid, familyId, task, day, reward, claimedAt: FieldValue.serverTimestamp() });
  });
  return { success: true, reward, task, day };
});


exports.recordFamilyRoomSeatMinute = onCall({ region: "asia-south1" }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const uid = request.auth.uid;
  const roomId = String(request.data?.roomId || "");
  if (!roomId || roomId.length > 128) throw new HttpsError("invalid-argument", "Invalid room.");
  const membership = await db.collection("users").doc(uid).collection("family").doc("current").get();
  const familyId = String(membership.get("familyId") || "");
  if (!familyId) throw new HttpsError("failed-precondition", "Join a Family first.");
  const familyMember = await db.collection("families").doc(familyId).collection("members").doc(uid).get();
  if (!familyMember.exists) throw new HttpsError("permission-denied", "Family membership required.");
  const roomRef = db.collection("rooms").doc(roomId);
  const sessionRef = roomRef.collection("room_sessions").doc(uid);
  const [session, seats, partner] = await Promise.all([
    sessionRef.get(), roomRef.collection("seats").where("occupantId", "==", uid).limit(1).get(),
    roomRef.collection("partner_seat").doc("current").get()
  ]);
  const lastSeen = session.get("lastSeenAt");
  if (!session.exists || !lastSeen || Date.now() - lastSeen.toMillis() > 90_000) {
    throw new HttpsError("failed-precondition", "Active room session required.");
  }
  const seated = !seats.empty || (partner.exists && partner.get("occupantId") === uid);
  if (!seated) throw new HttpsError("failed-precondition", "You must be seated in the room.");
  const day = istDayKey();
  const progressRef = db.collection("families").doc(familyId).collection("dailyTaskProgress").doc(uid + "_" + day);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(progressRef);
    const data = snap.exists ? snap.data() : {};
    const previous = data.lastRoomMinuteAt?.toMillis?.() || 0;
    if (Date.now() - previous < 55_000) return;
    const counts = { ...(data.counts || {}) };
    counts.room = Math.min(5, Number(counts.room || 0) + 1);
    tx.set(progressRef, { userId: uid, familyId, day, counts, lastRoomMinuteAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() }, { merge: true });
  });
  return { success: true };
});


async function trackFamilyMemberMomentInteraction(ownerId, actorId, eventId) {
  if (!ownerId || !actorId || ownerId === actorId) return;
  const [ownerMembership, actorMembership] = await Promise.all([
    db.collection("users").doc(ownerId).collection("family").doc("current").get(),
    db.collection("users").doc(actorId).collection("family").doc("current").get()
  ]);
  const ownerFamilyId = String(ownerMembership.get("familyId") || "");
  const actorFamilyId = String(actorMembership.get("familyId") || "");
  if (!ownerFamilyId || ownerFamilyId !== actorFamilyId) return;
  const familyRef = db.collection("families").doc(actorFamilyId);
  const [ownerMember, actorMember] = await Promise.all([
    familyRef.collection("members").doc(ownerId).get(),
    familyRef.collection("members").doc(actorId).get()
  ]);
  if (!ownerMember.exists || !actorMember.exists) return;
  await incrementFamilyTask(actorFamilyId, actorId, "interact", eventId);
}

// Daily Interaction task: only interactions on another member's own Moment photo count.
exports.trackFamilyMemberMomentLike = onDocumentCreated(
  { document: "users/{ownerId}/moments/{momentId}/likes/{likeId}", region: "asia-south1", retry: true },
  async (event) => {
    const data = event.data?.data() || {};
    const actorId = String(data.userId || event.params.likeId || "");
    await trackFamilyMemberMomentInteraction(event.params.ownerId, actorId,
      "moment_like_" + event.params.ownerId + "_" + event.params.momentId + "_" + actorId);
  }
);
exports.trackFamilyMemberMomentComment = onDocumentCreated(
  { document: "users/{ownerId}/moments/{momentId}/comments/{commentId}", region: "asia-south1", retry: true },
  async (event) => {
    const data = event.data?.data() || {};
    const actorId = String(data.authorId || "");
    await trackFamilyMemberMomentInteraction(event.params.ownerId, actorId,
      "moment_comment_" + event.params.ownerId + "_" + event.params.momentId + "_" + event.params.commentId);
  }
);
exports.trackFamilyMemberMomentReply = onDocumentCreated(
  { document: "users/{ownerId}/moments/{momentId}/comments/{commentId}/replies/{replyId}", region: "asia-south1", retry: true },
  async (event) => {
    const data = event.data?.data() || {};
    const actorId = String(data.authorId || "");
    await trackFamilyMemberMomentInteraction(event.params.ownerId, actorId,
      "moment_reply_" + event.params.ownerId + "_" + event.params.momentId + "_" + event.params.commentId + "_" + event.params.replyId);
  }
);
