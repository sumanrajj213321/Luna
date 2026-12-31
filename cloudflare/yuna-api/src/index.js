import { createRemoteJWKSet, jwtVerify } from "jose";

const PROJECT_ID = "vibeplay-anshu";
const FIREBASE_JWKS = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
);

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "GET, POST, OPTIONS",
      "access-control-allow-headers": "authorization, content-type"
    }
  });
}

async function authenticate(request, projectId) {
  const header = request.headers.get("authorization") || "";
  if (!header.startsWith("Bearer ")) throw new Response("Authentication required", { status: 401 });
  const token = header.slice(7).trim();
  if (!token || token.length > 8192) throw new Response("Invalid authentication token", { status: 401 });
  const { payload } = await jwtVerify(token, FIREBASE_JWKS, {
    algorithms: ["RS256"],
    issuer: "https://securetoken.google.com/" + projectId,
    audience: projectId
  });
  const now = Math.floor(Date.now() / 1000);
  if (typeof payload.sub !== "string" || !payload.sub ||
      typeof payload.iat !== "number" || payload.iat > now + 60 ||
      typeof payload.auth_time !== "number" || payload.auth_time > now + 60) {
    throw new Response("Invalid Firebase identity", { status: 401 });
  }
  return payload.sub;
}

async function activeCoupleForUser(env, uid) {
  const own = await env.DB.prepare(
    `SELECT c.pair_id, c.partner_id
     FROM relationship_couple_locks c
     JOIN relationship_links l
       ON l.user_id = c.user_id
      AND l.partner_id = c.partner_id
      AND l.tag_type = 'COUPLE'
     WHERE c.user_id = ? AND c.partner_id <> ?
     LIMIT 1`
  ).bind(uid, uid).first();
  if (!own?.partner_id) return null;
  const reciprocal = await env.DB.prepare(
    `SELECT 1 AS ok
     FROM relationship_couple_locks c
     JOIN relationship_links l
       ON l.user_id = c.user_id
      AND l.partner_id = c.partner_id
      AND l.tag_type = 'COUPLE'
     WHERE c.user_id = ? AND c.partner_id = ?
     LIMIT 1`
  ).bind(own.partner_id, uid).first();
  if (!reciprocal) return null;
  return { pair_id: own.pair_id, user_a: uid < own.partner_id ? uid : own.partner_id,
    user_b: uid < own.partner_id ? own.partner_id : uid, partner_id: own.partner_id };
}

async function pairIdFor(a, b) {
  const ordered = [a, b].sort().join(":");
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(ordered));
  return [...new Uint8Array(digest)].map(byte => byte.toString(16).padStart(2, "0")).join("");
}

async function constantTimeSecretMatch(expected, supplied) {
  if (typeof expected !== "string" || !expected || typeof supplied !== "string" || !supplied) return false;
  const [a, b] = await Promise.all([
    crypto.subtle.digest("SHA-256", new TextEncoder().encode(expected)),
    crypto.subtle.digest("SHA-256", new TextEncoder().encode(supplied))
  ]);
  const left = new Uint8Array(a), right = new Uint8Array(b);
  let diff = 0;
  for (let i = 0; i < left.length; i += 1) diff |= left[i] ^ right[i];
  return diff === 0;
}

async function syncRelationshipGift(request, env) {
  if (!await constantTimeSecretMatch(env.BFF_D1_SYNC_SECRET, request.headers.get("x-yuna-sync-secret") || "")) {
    return json({ error: "Unauthorized internal sync." }, 401);
  }
  let body;
  try { body = await request.json(); } catch { return json({ error: "Invalid JSON body" }, 400); }
  const giftId = typeof body.giftId === "string" ? body.giftId.trim() : "";
  const senderId = typeof body.senderId === "string" ? body.senderId.trim() : "";
  const recipientId = typeof body.recipientId === "string" ? body.recipientId.trim() : "";
  const coinCost = Number(body.coinCost);
  const giftName = typeof body.giftName === "string" ? body.giftName.trim().slice(0, 100) : "Gift";
  const giftImageUrl = typeof body.giftImageUrl === "string" && /^https:\/\//i.test(body.giftImageUrl) ? body.giftImageUrl.slice(0, 2048) : "";
  const totalGiftCoins = Number(body.totalGiftCoins);
  const familiarityPoints = Number(body.familiarityPoints);
  const level = Number(body.level);
  const tagStatus = String(body.tagStatus || "NONE").toUpperCase();
  const tagType = String(body.tagType || "").toUpperCase();
  const acceptedTagType = String(body.acceptedTagType || "").toUpperCase();
  const ringId = typeof body.ringId === "string" ? body.ringId : "";
  const cooldownUntil = Number.isSafeInteger(body.cooldownUntil) ? body.cooldownUntil : null;
  if (!giftId || giftId.length > 160 || !senderId || !recipientId || senderId === recipientId ||
      !Number.isSafeInteger(coinCost) || coinCost <= 0 ||
      !Number.isSafeInteger(totalGiftCoins) || totalGiftCoins < coinCost ||
      !Number.isSafeInteger(familiarityPoints) || familiarityPoints < 0 ||
      !Number.isSafeInteger(level) || level < 0 ||
      !["NONE", "PENDING", "WAITING_FAMILIARITY", "ACTIVE", "ENDED"].includes(tagStatus) ||
      (tagType && !["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(tagType)) ||
      (acceptedTagType && !["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(acceptedTagType))) {
    return json({ error: "Invalid relationship gift sync payload." }, 400);
  }
  const [userA, userB] = [senderId, recipientId].sort();
  const pairId = await pairIdFor(userA, userB);
  const now = Math.floor(Date.now() / 1000);
  const activeType = tagStatus === "ACTIVE" ? (tagType || acceptedTagType) : null;
  const statements = [
    env.DB.prepare(
      `INSERT INTO relationship_pairs
       (pair_id, user_a, user_b, total_gift_coins, familiarity_points, intimacy_level,
        active_tag_type, tag_status, accepted_tag_type, ring_id, cooldown_until, updated_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT(pair_id) DO UPDATE SET
        total_gift_coins = excluded.total_gift_coins,
        familiarity_points = excluded.familiarity_points,
        intimacy_level = excluded.intimacy_level,
        active_tag_type = excluded.active_tag_type,
        tag_status = excluded.tag_status,
        accepted_tag_type = excluded.accepted_tag_type,
        ring_id = excluded.ring_id,
        cooldown_until = excluded.cooldown_until,
        updated_at = excluded.updated_at`
    ).bind(pairId, userA, userB, totalGiftCoins, familiarityPoints, level,
      activeType, tagStatus, acceptedTagType || null, ringId || null, cooldownUntil, now),
    env.DB.prepare(
      `INSERT OR IGNORE INTO relationship_gift_events
       (gift_id, pair_id, sender_id, recipient_id, coin_cost, processed_at, gift_name, gift_image_url)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
    ).bind(giftId, pairId, senderId, recipientId, coinCost, now, giftName, giftImageUrl)
  ];
  if (activeType) {
    statements.push(
      env.DB.prepare(
        `INSERT INTO relationship_links (user_id, partner_id, tag_type, ring_id, started_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?)
         ON CONFLICT(user_id, partner_id, tag_type) DO UPDATE SET ring_id = excluded.ring_id, updated_at = excluded.updated_at`
      ).bind(userA, userB, activeType, ringId || null, now, now),
      env.DB.prepare(
        `INSERT INTO relationship_links (user_id, partner_id, tag_type, ring_id, started_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?)
         ON CONFLICT(user_id, partner_id, tag_type) DO UPDATE SET ring_id = excluded.ring_id, updated_at = excluded.updated_at`
      ).bind(userB, userA, activeType, ringId || null, now, now),
      env.DB.prepare(
        `INSERT INTO relationship_public_tags
         (tag_id, user_a, user_b, tag_type, status, intimacy_points, started_at, updated_at)
         VALUES (?, ?, ?, ?, 'ACTIVE', ?, ?, ?)
         ON CONFLICT(tag_id) DO UPDATE SET tag_type = excluded.tag_type,
          status = 'ACTIVE', intimacy_points = excluded.intimacy_points, updated_at = excluded.updated_at`
      ).bind(pairId, userA, userB, activeType, familiarityPoints, now, now)
    );
  }
  // Blessing is based on every gift received by either member of an active
  // couple, including gifts sent by visitors. It is kept separate from CP EXP.
  const recipientCouple = await env.DB.prepare(
    "SELECT pair_id FROM relationship_couple_locks WHERE user_id = ? LIMIT 1"
  ).bind(recipientId).first();
  // Blessing only counts gifts received by a couple member, never gifts
  // that a couple member sends to an unrelated user.
  const couplePairId = recipientCouple?.pair_id || null;
  await env.DB.batch(statements);
  if (couplePairId) {
    await env.DB.prepare(
      `INSERT OR IGNORE INTO couple_blessing_events
       (gift_id, pair_id, sender_id, recipient_id, coin_cost, gift_name, gift_image_url, processed_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
    ).bind(giftId, couplePairId, senderId, recipientId, coinCost, giftName, giftImageUrl, now).run();
  }
  return json({ ok: true, pairId, giftId, couplePairId });
}

async function createInvite(request, env, uid) {
  let body;
  try { body = await request.json(); } catch { return json({ error: "Invalid JSON body" }, 400); }
  const recipientId = typeof body.recipientId === "string" ? body.recipientId.trim() : "";
  const tagType = typeof body.tagType === "string" ? body.tagType.trim().toUpperCase() : "";
  const ringId = typeof body.ringId === "string" ? body.ringId.trim() : "";
  const proposalMessage = typeof body.proposalMessage === "string" ? body.proposalMessage.trim().slice(0, 300) : "";
  if (!recipientId || recipientId === uid || recipientId.length > 128) return json({ error: "This user cannot receive an invitation." }, 400);
  if (!["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(tagType)) return json({ error: "Unsupported relationship type." }, 400);
  if (tagType === "COUPLE" && !["butterfly_love", "new_cp_ring"].includes(ringId)) return json({ error: "Choose a valid Couple ring." }, 400);

  const pairId = await pairIdFor(uid, recipientId);
  const [sender, recipient, follow, pair, limit] = await Promise.all([
    env.DB.prepare("SELECT user_id FROM public_profiles WHERE user_id = ? AND account_status = 'ACTIVE'").bind(uid).first(),
    env.DB.prepare("SELECT user_id FROM public_profiles WHERE user_id = ? AND account_status = 'ACTIVE'").bind(recipientId).first(),
    env.DB.prepare("SELECT 1 AS ok FROM user_follows WHERE follower_id = ? AND followed_id = ?").bind(uid, recipientId).first(),
    env.DB.prepare("SELECT * FROM relationship_pairs WHERE pair_id = ?").bind(pairId).first(),
    env.DB.prepare("SELECT sent_at FROM relationship_proposal_limits WHERE inviter_id = ? AND invited_to = ?").bind(uid, recipientId).first()
  ]);
  if (!sender || !recipient) return json({ error: "The selected user is unavailable." }, 404);
  if (!follow) return json({ error: "You can invite only users you follow." }, 403);
  if (!pair) return json({ error: "Build familiarity with this friend first." }, 409);
  const now = Math.floor(Date.now() / 1000);
  const threshold = tagType === "COUPLE" ? 10000 : 5000;
  if ((pair.familiarity_points || 0) < threshold) return json({ error: "Not enough familiarity for this tag." }, 409);
  if (pair.tag_status === "ACTIVE") return json({ error: "You already have an active relationship tag with this user." }, 409);
  if (pair.pending_invite_id) return json({ error: "A relationship invitation is already pending for this friend." }, 409);
  if (pair.cooldown_until && pair.cooldown_until > now) return json({ error: "This relationship is temporarily on cooldown." }, 409);
  if (limit && limit.sent_at > now - 7 * 24 * 60 * 60) return json({ error: "You can send another relationship proposal after the cooldown." }, 429);

  if (tagType === "COUPLE") {
    const [senderLock, recipientLock, ring] = await Promise.all([
      env.DB.prepare("SELECT 1 AS ok FROM relationship_couple_locks WHERE user_id = ?").bind(uid).first(),
      env.DB.prepare("SELECT 1 AS ok FROM relationship_couple_locks WHERE user_id = ?").bind(recipientId).first(),
      env.DB.prepare("SELECT 1 AS ok FROM user_relationship_rings WHERE user_id = ? AND ring_id = ?").bind(uid, ringId).first()
    ]);
    if (senderLock || recipientLock) return json({ error: "One of these users already has a Couple relationship." }, 409);
    if (!ring) return json({ error: "You must own the Couple ring before inviting." }, 403);
  }

  const inviteId = crypto.randomUUID().replaceAll("-", "");
  const notificationId = crypto.randomUUID().replaceAll("-", "");
  const expiresAt = now + 7 * 24 * 60 * 60;
  const write = await env.DB.batch([
    env.DB.prepare(
      "UPDATE relationship_pairs SET tag_status = 'PENDING', pending_invite_id = ?, pending_inviter_id = ?, pending_invited_to = ?, accepted_tag_type = ?, ring_id = ?, updated_at = ? WHERE pair_id = ? AND tag_status <> 'ACTIVE' AND pending_invite_id IS NULL AND (cooldown_until IS NULL OR cooldown_until <= ?)"
    ).bind(inviteId, uid, recipientId, tagType, tagType === "COUPLE" ? ringId : null, now, pairId, now),
    env.DB.prepare(
      "INSERT INTO relationship_invites (invite_id, pair_id, inviter_id, invited_to, tag_type, ring_id, proposal_message, status, created_at, expires_at) SELECT ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ? WHERE EXISTS (SELECT 1 FROM relationship_pairs WHERE pair_id = ? AND pending_invite_id = ?)"
    ).bind(inviteId, pairId, uid, recipientId, tagType, tagType === "COUPLE" ? ringId : null, proposalMessage, now, expiresAt, pairId, inviteId),
    env.DB.prepare(
      "INSERT INTO relationship_proposal_limits (inviter_id, invited_to, invite_id, sent_at) SELECT ?, ?, ?, ? WHERE EXISTS (SELECT 1 FROM relationship_pairs WHERE pair_id = ? AND pending_invite_id = ?) ON CONFLICT(inviter_id, invited_to) DO UPDATE SET invite_id = excluded.invite_id, sent_at = excluded.sent_at"
    ).bind(uid, recipientId, inviteId, now, pairId, inviteId),
    env.DB.prepare(
      "INSERT INTO relationship_notification_outbox (notification_id, recipient_id, sender_id, notification_type, payload_json, created_at) SELECT ?, ?, ?, 'RELATIONSHIP_INVITE', ?, ? WHERE EXISTS (SELECT 1 FROM relationship_invites WHERE invite_id = ?)"
    ).bind(notificationId, recipientId, uid, JSON.stringify({ inviteId, tagType, proposalMessage }), now, inviteId)
  ]);
  if (!write[0]?.meta?.changes) return json({ error: "Invitation state changed. Refresh and try again." }, 409);
  return json({ ok: true, inviteId, expiresAt });
}



async function purchaseCoupleRing(request, env, uid) {
  let body;
  try { body = await request.json(); } catch { return json({ error: "Invalid JSON body." }, 400); }
  const ringId = typeof body.ringId === "string" && body.ringId.trim()
    ? body.ringId.trim() : "butterfly_love";
  const prices = { butterfly_love: 10000, new_cp_ring: 20000 };
  const price = prices[ringId];
  if (!price) return json({ error: "This Couple ring is not available for purchase." }, 400);

  const existing = await env.DB.prepare(
    "SELECT 1 AS ok FROM user_relationship_rings WHERE user_id = ? AND ring_id = ? LIMIT 1"
  ).bind(uid, ringId).first();
  if (existing) return json({ error: "You already own this Couple ring." }, 409);

  const now = Math.floor(Date.now() / 1000);
  const reservation = await env.DB.prepare(
    "INSERT OR IGNORE INTO user_relationship_rings (user_id, ring_id, purchased_at) VALUES (?, ?, ?)"
  ).bind(uid, ringId, now).run();
  if (!reservation.meta?.changes) return json({ error: "This ring is already owned. Refresh your Ring Box." }, 409);

  try {
    // Firestore users.coinBalance is the app's spendable wallet. D1's wallet
    // row is only a relationship-side mirror, so never trust it as the source.
    const token = await firestoreServiceToken(env);
    const project = env.FIREBASE_PROJECT_ID || PROJECT_ID;
    const docUrl = "https://firestore.googleapis.com/v1/projects/" + project +
      "/databases/(default)/documents/users/" + encodeURIComponent(uid);
    const read = await fetch(docUrl, { headers: { authorization: "Bearer " + token } });
    if (!read.ok) throw new Error(read.status === 404
      ? "Your Yuna wallet is not available. Please reopen the app and try again."
      : "Could not verify your Yuna coin balance.");
    const doc = await read.json();
    const balanceField = doc.fields?.coinBalance;
    const rawBalance = balanceField?.integerValue ??
      balanceField?.doubleValue ??
      balanceField?.stringValue;
    if (rawBalance === undefined || rawBalance === null || rawBalance === "") {
      throw new Error("Your Yuna wallet coinBalance field is missing. No coins were deducted; please refresh your wallet.");
    }
    // Firestore integerValue is a signed 64-bit integer encoded as text.
    // Use BigInt throughout: Number() silently rounds balances above 2^53.
    const normalizedBalance = String(rawBalance).trim().replace(/,/g, "");
    if (!/^\d+$/.test(normalizedBalance)) {
      throw new Error("Your Yuna wallet balance is not a valid whole-coin amount. No coins were deducted.");
    }
    const current = BigInt(normalizedBalance);
    const maxFirestoreInteger = 9223372036854775807n;
    if (current < 0n || current > maxFirestoreInteger) {
      throw new Error("Your Yuna wallet balance is outside Firestore's supported range. No coins were deducted; the wallet needs a verified balance repair.");
    }
    const priceBigInt = BigInt(price);
    if (current < priceBigInt) {
      throw new Error("Insufficient coins: your wallet has " + current.toString() +
        " coins, but this ring costs " + price.toLocaleString("en-IN") + " coins.");
    }
    if (!doc.updateTime) throw new Error("Wallet changed. Please retry the purchase.");

    const nextBalance = current - priceBigInt;
    const patchUrl = docUrl + "?updateMask.fieldPaths=coinBalance&currentDocument.updateTime=" +
      encodeURIComponent(doc.updateTime);
    const patch = await fetch(patchUrl, {
      method: "PATCH",
      headers: { authorization: "Bearer " + token, "content-type": "application/json" },
      body: JSON.stringify({ fields: { coinBalance: { integerValue: nextBalance.toString() } } })
    });
    if (patch.status === 409 || patch.status === 412) {
      throw new Error("Your coin balance changed. Refresh your wallet and try again.");
    }
    if (!patch.ok) throw new Error("Could not deduct coins from your Yuna wallet. No ring was purchased.");

    return json({ ok: true, ringId, price, coinBalance: nextBalance.toString() });
  } catch (error) {
    await env.DB.prepare(
      "DELETE FROM user_relationship_rings WHERE user_id = ? AND ring_id = ?"
    ).bind(uid, ringId).run();
    return json({ error: String(error?.message || "Ring purchase failed.").slice(0, 240) }, 409);
  }
}

async function listInvites(env, uid) {
  const now = Math.floor(Date.now() / 1000);
  // Persist expiry before listing so the chat can keep the invitation card
  // and render its final EXPIRED state instead of silently losing the invite.
  const expired = await env.DB.prepare(
    "SELECT invite_id, pair_id FROM relationship_invites WHERE (invited_to = ? OR inviter_id = ?) AND status = 'PENDING' AND expires_at <= ? LIMIT 100"
  ).bind(uid, uid, now).all();
  if (expired.results?.length) {
    const updates = [];
    for (const invite of expired.results) {
      updates.push(
        env.DB.prepare(
          "UPDATE relationship_invites SET status = 'EXPIRED', responded_at = ? WHERE invite_id = ? AND status = 'PENDING' AND expires_at <= ?"
        ).bind(now, invite.invite_id, now),
        env.DB.prepare(
          "UPDATE relationship_pairs SET tag_status = 'NONE', pending_invite_id = NULL, pending_inviter_id = NULL, pending_invited_to = NULL, accepted_tag_type = NULL, ring_id = NULL, updated_at = ? WHERE pair_id = ? AND pending_invite_id = ?"
        ).bind(now, invite.pair_id, invite.invite_id)
      );
    }
    await env.DB.batch(updates);
  }

  const rows = await env.DB.prepare(
    `SELECT i.invite_id, i.pair_id, i.inviter_id, i.invited_to, i.tag_type,
            i.ring_id, i.proposal_message, i.status, i.created_at, i.expires_at,
            p.familiarity_points,
            sender.username AS inviter_name
     FROM relationship_invites i
     JOIN relationship_pairs p ON p.pair_id = i.pair_id
     LEFT JOIN public_profiles sender ON sender.user_id = i.inviter_id
     WHERE (i.invited_to = ? OR i.inviter_id = ?)
     ORDER BY i.created_at DESC LIMIT 100`
  ).bind(uid, uid).all();
  return json({ invites: rows.results || [] });
}

async function respondInvite(request, env, uid) {
  let body;
  try { body = await request.json(); } catch { return json({ error: "Invalid JSON body" }, 400); }
  const inviteId = typeof body.inviteId === "string" ? body.inviteId.trim() : "";
  const decision = typeof body.decision === "string" ? body.decision.trim().toUpperCase() : "";
  if (!inviteId || inviteId.length > 128 || !["ACCEPT", "REJECT"].includes(decision)) {
    return json({ error: "A valid inviteId and ACCEPT/REJECT decision are required." }, 400);
  }
  const invite = await env.DB.prepare(
    "SELECT i.*, p.familiarity_points, p.tag_status, p.pending_invite_id, p.user_a, p.user_b FROM relationship_invites i JOIN relationship_pairs p ON p.pair_id = i.pair_id WHERE i.invite_id = ? LIMIT 1"
  ).bind(inviteId).first();
  if (!invite) return json({ error: "Invitation not found." }, 404);
  if (invite.invited_to !== uid) return json({ error: "Only the invited user can respond." }, 403);
  const now = Math.floor(Date.now() / 1000);
  if (invite.status !== "PENDING" || invite.pending_invite_id !== inviteId) {
    return json({ error: "This invitation is no longer pending." }, 409);
  }
  if (invite.expires_at <= now) {
    await env.DB.batch([
      env.DB.prepare("UPDATE relationship_invites SET status = 'EXPIRED', responded_at = ? WHERE invite_id = ? AND status = 'PENDING'").bind(now, inviteId),
      env.DB.prepare("UPDATE relationship_pairs SET tag_status = 'NONE', pending_invite_id = NULL, pending_inviter_id = NULL, pending_invited_to = NULL, accepted_tag_type = NULL, updated_at = ? WHERE pair_id = ? AND pending_invite_id = ?").bind(now, invite.pair_id, inviteId)
    ]);
    return json({ error: "This invitation has expired." }, 410);
  }
  if (decision === "REJECT") {
    const result = await env.DB.batch([
      env.DB.prepare("UPDATE relationship_invites SET status = 'REJECTED', responded_at = ? WHERE invite_id = ? AND status = 'PENDING'").bind(now, inviteId),
      env.DB.prepare("UPDATE relationship_pairs SET tag_status = 'NONE', pending_invite_id = NULL, pending_inviter_id = NULL, pending_invited_to = NULL, accepted_tag_type = NULL, ring_id = NULL, updated_at = ? WHERE pair_id = ? AND pending_invite_id = ?").bind(now, invite.pair_id, inviteId),
      env.DB.prepare("INSERT INTO relationship_notification_outbox (notification_id, recipient_id, sender_id, notification_type, payload_json, created_at) VALUES (?, ?, ?, 'RELATIONSHIP_INVITE_REJECTED', ?, ?)").bind(crypto.randomUUID().replaceAll("-", ""), invite.inviter_id, uid, JSON.stringify({ inviteId }), now)
    ]);
    if (!result[0]?.meta?.changes) return json({ error: "Invitation was already answered." }, 409);
    return json({ ok: true, status: "REJECTED" });
  }

  const threshold = invite.tag_type === "COUPLE" ? 10000 : 5000;
  const activated = (invite.familiarity_points || 0) >= threshold;
  if (invite.tag_type === "COUPLE") {
    const [aLock, bLock] = await Promise.all([
      env.DB.prepare("SELECT user_id FROM relationship_couple_locks WHERE user_id = ?").bind(invite.user_a).first(),
      env.DB.prepare("SELECT user_id FROM relationship_couple_locks WHERE user_id = ?").bind(invite.user_b).first()
    ]);
    if (aLock || bLock) return json({ error: "One of these users already has a Couple relationship." }, 409);
  }

  const statements = [];
  if (invite.tag_type === "COUPLE") {
    statements.push(
      env.DB.prepare("INSERT INTO relationship_couple_locks (user_id, partner_id, pair_id, created_at) SELECT ?, ?, ?, ? WHERE EXISTS (SELECT 1 FROM relationship_invites WHERE invite_id = ? AND status = 'PENDING')").bind(invite.user_a, invite.user_b, invite.pair_id, now, inviteId),
      env.DB.prepare("INSERT INTO relationship_couple_locks (user_id, partner_id, pair_id, created_at) SELECT ?, ?, ?, ? WHERE EXISTS (SELECT 1 FROM relationship_invites WHERE invite_id = ? AND status = 'PENDING')").bind(invite.user_b, invite.user_a, invite.pair_id, now, inviteId)
    );
  }
  statements.push(
    env.DB.prepare("UPDATE relationship_invites SET status = 'ACCEPTED', responded_at = ? WHERE invite_id = ? AND status = 'PENDING'").bind(now, inviteId),
    env.DB.prepare("UPDATE relationship_pairs SET tag_status = ?, active_tag_type = ?, accepted_tag_type = ?, ring_id = CASE WHEN ? = 'COUPLE' THEN ? ELSE NULL END, pending_invite_id = NULL, pending_inviter_id = NULL, pending_invited_to = NULL, updated_at = ? WHERE pair_id = ? AND pending_invite_id = ?")
      .bind(activated ? "ACTIVE" : "WAITING_FAMILIARITY", activated ? invite.tag_type : null, invite.tag_type, invite.tag_type, invite.ring_id || null, now, invite.pair_id, inviteId)
  );
  if (activated) {
    if (invite.tag_type === "COUPLE") {
      statements.push(
        env.DB.prepare("UPDATE relationship_pairs SET total_gift_coins = 0, familiarity_points = 0, intimacy_level = 0 WHERE pair_id = ?").bind(invite.pair_id),
        env.DB.prepare("DELETE FROM couple_blessing_events WHERE pair_id = ?").bind(invite.pair_id)
      );
    }
    statements.push(
      env.DB.prepare("INSERT INTO relationship_links (user_id, partner_id, tag_type, ring_id, started_at, updated_at) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(user_id, partner_id, tag_type) DO UPDATE SET ring_id = excluded.ring_id, started_at = excluded.started_at, updated_at = excluded.updated_at")
        .bind(invite.user_a, invite.user_b, invite.tag_type, invite.ring_id, now, now),
      env.DB.prepare("INSERT INTO relationship_links (user_id, partner_id, tag_type, ring_id, started_at, updated_at) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(user_id, partner_id, tag_type) DO UPDATE SET ring_id = excluded.ring_id, started_at = excluded.started_at, updated_at = excluded.updated_at")
        .bind(invite.user_b, invite.user_a, invite.tag_type, invite.ring_id, now, now),
      env.DB.prepare(
        `INSERT INTO relationship_public_tags
         (tag_id, user_a, user_b, tag_type, status, intimacy_points, started_at, updated_at)
         VALUES (?, ?, ?, ?, 'ACTIVE', ?, ?, ?)
         ON CONFLICT(tag_id) DO UPDATE SET
          tag_type = excluded.tag_type,
          status = 'ACTIVE',
          intimacy_points = excluded.intimacy_points,
          started_at = excluded.started_at,
          updated_at = excluded.updated_at`
      ).bind(invite.pair_id, invite.user_a, invite.user_b, invite.tag_type,
        invite.familiarity_points || 0, now, now)
    );
  }
  statements.push(
    env.DB.prepare("INSERT INTO relationship_notification_outbox (notification_id, recipient_id, sender_id, notification_type, payload_json, created_at) VALUES (?, ?, ?, 'RELATIONSHIP_INVITE_ACCEPTED', ?, ?)")
      .bind(crypto.randomUUID().replaceAll("-", ""), invite.inviter_id, uid, JSON.stringify({ inviteId, activated }), now)
  );
  const result = await env.DB.batch(statements);
  const inviteUpdateIndex = invite.tag_type === "COUPLE" ? 2 : 0;
  if (!result[inviteUpdateIndex]?.meta?.changes) return json({ error: "Invitation was already answered." }, 409);
  return json({ ok: true, status: activated ? "ACTIVE" : "WAITING_FAMILIARITY" });
}


async function breakRelationship(request, env, uid) {
  let body;
  try { body = await request.json(); } catch { return json({ error: "Invalid JSON body." }, 400); }
  const partnerId = typeof body.partnerId === "string" ? body.partnerId.trim() : "";
  if (!partnerId || partnerId === uid || partnerId.length > 128) {
    return json({ error: "A valid relationship partner is required." }, 400);
  }
  const pairId = await pairIdFor(uid, partnerId);
  const pair = await env.DB.prepare(
    "SELECT pair_id, user_a, user_b, active_tag_type, tag_status FROM relationship_pairs WHERE pair_id = ? LIMIT 1"
  ).bind(pairId).first();
  if (!pair || pair.tag_status !== "ACTIVE" || ![pair.user_a, pair.user_b].includes(uid) ||
      ![pair.user_a, pair.user_b].includes(partnerId)) {
    return json({ error: "No active relationship with this user was found." }, 404);
  }
  const tagType = String(pair.active_tag_type || "CONFIDANT").toUpperCase();
  if (!["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(tagType)) {
    return json({ error: "Unsupported relationship type." }, 409);
  }
  const [actor, partner] = await Promise.all([
    env.DB.prepare("SELECT username FROM public_profiles WHERE user_id = ? LIMIT 1").bind(uid).first(),
    env.DB.prepare("SELECT username FROM public_profiles WHERE user_id = ? LIMIT 1").bind(partnerId).first()
  ]);
  const actorName = String(actor?.username || "A participant").slice(0, 60);
  const partnerName = String(partner?.username || "your partner").slice(0, 60);
  const tagLabel = tagType === "COUPLE" ? "Couple" : tagType[0] + tagType.slice(1).toLowerCase();
  const message = tagType === "COUPLE"
    ? "Every connection has its own journey. Your Couple relationship with " + actorName +
      " has now come to an end. This tag was ended by " + actorName +
      ". The relationship tag and its associated profile card have been removed. We wish you both happiness and peace. 💜"
    : "A relationship update: Your " + tagLabel + " relationship with " + actorName +
      " has been ended by " + actorName +
      ". This relationship tag is no longer active, and its card has been removed from both profiles. Thank you for the memories. We wish you both the best ahead. 💜";
  const now = Math.floor(Date.now() / 1000);
  const officialBotId = String(env.OFFICIAL_BOT_USER_ID || "VIBEPLAY_OFFICIAL_BOT").slice(0, 128);
  const statements = [
    env.DB.prepare(
      "UPDATE relationship_pairs SET tag_status = 'ENDED', active_tag_type = NULL, accepted_tag_type = NULL, ring_id = NULL, total_gift_coins = CASE WHEN active_tag_type = 'COUPLE' THEN 0 ELSE total_gift_coins END, familiarity_points = CASE WHEN active_tag_type = 'COUPLE' THEN 0 ELSE familiarity_points END, intimacy_level = CASE WHEN active_tag_type = 'COUPLE' THEN 0 ELSE intimacy_level END, pending_invite_id = NULL, pending_inviter_id = NULL, pending_invited_to = NULL, updated_at = ? WHERE pair_id = ? AND tag_status = 'ACTIVE'"
    ).bind(now, pairId),
    env.DB.prepare("DELETE FROM relationship_links WHERE (user_id = ? AND partner_id = ?) OR (user_id = ? AND partner_id = ?)").bind(uid, partnerId, partnerId, uid),
    env.DB.prepare("UPDATE relationship_public_tags SET status = 'ENDED', updated_at = ? WHERE tag_id = ? AND status = 'ACTIVE'").bind(now, pairId),
    env.DB.prepare("DELETE FROM relationship_couple_locks WHERE pair_id = ?").bind(pairId),
    ...(tagType === "COUPLE" ? [env.DB.prepare("DELETE FROM couple_blessing_events WHERE pair_id = ?").bind(pairId)] : []),
    env.DB.prepare("DELETE FROM relationship_proposal_limits WHERE (inviter_id = ? AND invited_to = ?) OR (inviter_id = ? AND invited_to = ?)").bind(uid, partnerId, partnerId, uid),
    env.DB.prepare(
      "INSERT INTO relationship_notification_outbox (notification_id, recipient_id, sender_id, notification_type, payload_json, created_at) VALUES (?, ?, ?, 'RELATIONSHIP_ENDED', ?, ?)"
    ).bind(crypto.randomUUID().replaceAll("-", ""), partnerId, officialBotId,
      JSON.stringify({ tagType, partnerName: actorName, endedBy: actorName, message }), now)
  ];
  const result = await env.DB.batch(statements);
  if (!result[0]?.meta?.changes) return json({ error: "This relationship has already ended. Refresh BFF Space." }, 409);
  return json({ ok: true, tagType, endedBy: actorName, notifiedUserId: partnerId });
}

async function firestoreServiceToken(env) {
  const account = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON || "{}");
  if (!account.client_email || !account.private_key) throw new Error("Firebase service account secret missing");
  const enc = value => btoa(String.fromCharCode(...new TextEncoder().encode(value))).split("+").join("-").split("/").join("_").split("=").join("");
  const now = Math.floor(Date.now()/1000);
  const unsigned = enc(JSON.stringify({alg:"RS256",typ:"JWT"}))+"."+enc(JSON.stringify({
    iss:account.client_email,scope:"https://www.googleapis.com/auth/datastore",
    aud:account.token_uri || "https://oauth2.googleapis.com/token",iat:now,exp:now+3600
  }));
  const normalizedPrivateKey = String(account.private_key).replace(/\\r\\n/g, "\n").replace(/\\n/g, "\n").replace(/\r\n/g, "\n").trim();
  const pem = normalizedPrivateKey.split("-----BEGIN PRIVATE KEY-----").join("").split("-----END PRIVATE KEY-----").join("").split(String.fromCharCode(10)).join("").split(String.fromCharCode(13)).join("");
  const keyData = Uint8Array.from(atob(pem),c=>c.charCodeAt(0));
  const key = await crypto.subtle.importKey("pkcs8",keyData,{name:"RSASSA-PKCS1-v1_5",hash:"SHA-256"},false,["sign"]);
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5",key,new TextEncoder().encode(unsigned));
  const signatureBytes = new Uint8Array(sig);
  const signatureBase64Url = btoa(Array.from(signatureBytes, byte => String.fromCharCode(byte)).join(""))
    .split("+").join("-").split("/").join("_").split("=").join("");
  const assertion = unsigned+"."+signatureBase64Url;
  const tokenResponse = await fetch(account.token_uri || "https://oauth2.googleapis.com/token",{
    method:"POST",headers:{"content-type":"application/x-www-form-urlencoded"},
    body:new URLSearchParams({grant_type:"urn:ietf:params:oauth:grant-type:jwt-bearer",assertion})
  });
  if(!tokenResponse.ok) {
    const oauthError = await tokenResponse.json().catch(() => ({}));
    const reason = [oauthError.error, oauthError.error_description].filter(Boolean).join(": ");
    throw new Error("Google OAuth token exchange failed: " + tokenResponse.status + (reason ? " (" + reason.slice(0, 180) + ")" : ""));
  }
  const tokenPayload = await tokenResponse.json();
  if (!tokenPayload.access_token) throw new Error("Google OAuth response did not contain an access token.");
  return tokenPayload.access_token;
}

function firestoreValue(fields,key) {
  const value=fields && fields[key];
  if(!value) return null;
  if(value.stringValue !== undefined) return value.stringValue;
  if(value.integerValue !== undefined) return Number(value.integerValue);
  return null;
}

async function pollRecentRelationshipGifts(env) {
  const token=await firestoreServiceToken(env);
  // A wider overlap protects against brief cron/network outages; D1 event IDs
  // make already-processed transactions idempotent.
  const cutoff=new Date(Date.now()-24*3600000).toISOString();
  const response=await fetch("https://firestore.googleapis.com/v1/projects/"+(env.FIREBASE_PROJECT_ID || PROJECT_ID)+"/databases/(default)/documents:runQuery",{
    method:"POST",headers:{authorization:"Bearer "+token,"content-type":"application/json"},
    body:JSON.stringify({structuredQuery:{
      from:[{collectionId:"gift_transactions"}],
      where:{fieldFilter:{field:{fieldPath:"createdAt"},op:"GREATER_THAN_OR_EQUAL",value:{timestampValue:cutoff}}},
      orderBy:[{field:{fieldPath:"createdAt"},direction:"ASCENDING"}],limit:1000
    }})
  });
  if(!response.ok) throw new Error("Firestore query failed: "+response.status);
  const rows=await response.json();
  let synced=0;
  for(const row of rows){
    const doc=row.document;
    if(!doc || !doc.name || !doc.fields) continue;
    const giftId=doc.name.split("/").pop();
    const senderId=firestoreValue(doc.fields,"senderId");
    const recipientId=firestoreValue(doc.fields,"recipientId");
    const coinCost=firestoreValue(doc.fields,"coinCost");
    const giftName=firestoreValue(doc.fields,"giftName") || firestoreValue(doc.fields,"name") || "Gift";
    const giftImageUrl=firestoreValue(doc.fields,"giftImageUrl") || firestoreValue(doc.fields,"imageUrl") || "";
    if(!giftId || !senderId || !recipientId || senderId===recipientId || !Number.isSafeInteger(coinCost) || coinCost<=0) continue;
    const done=await env.DB.prepare("SELECT 1 AS ok FROM relationship_gift_events WHERE gift_id=? LIMIT 1").bind(giftId).first();
    if(done) continue;
    const pairId=await pairIdFor(senderId,recipientId);
    const pair=await env.DB.prepare("SELECT * FROM relationship_pairs WHERE pair_id=?").bind(pairId).first();
    const totalGiftCoins=Number(pair && pair.total_gift_coins || 0)+coinCost;
    const familiarityPoints=Math.floor(totalGiftCoins/10);
    const accepted=String(pair && pair.accepted_tag_type || "").toUpperCase();
    const threshold=accepted==="COUPLE"?10000:5000;
    const activate=String(pair && pair.tag_status || "NONE")==="WAITING_FAMILIARITY" &&
      ["COUPLE","BRO","BESTIE","CONFIDANT"].includes(accepted) && familiarityPoints>=threshold;
    const level=[10000,30000,60000,100000,150000,220000,300000,400000,550000,750000].filter(n=>familiarityPoints>=n).length;
    const payload={giftId,senderId,recipientId,coinCost,giftName,giftImageUrl,totalGiftCoins,familiarityPoints,level,
      tagStatus:activate?"ACTIVE":String(pair && pair.tag_status || "NONE"),
      tagType:activate?accepted:String(pair && pair.active_tag_type || ""),
      acceptedTagType:activate?"":accepted,ringId:String(pair && pair.ring_id || ""),
      cooldownUntil:pair && pair.cooldown_until || null};
    const internalRequest=new Request("https://internal.yuna/relationship-gifts/sync",{
      method:"POST",headers:{"content-type":"application/json","x-yuna-sync-secret":env.BFF_D1_SYNC_SECRET},
      body:JSON.stringify(payload)
    });
    const result=await syncRelationshipGift(internalRequest,env);
    if(!result.ok) throw new Error("D1 gift sync failed: "+result.status);
    synced++;
  }
  return synced;
}


async function deliverRelationshipEndedOutbox(env) {
  const pending = await env.DB.prepare(
    "SELECT notification_id, recipient_id, sender_id, payload_json, created_at FROM relationship_notification_outbox WHERE notification_type = 'RELATIONSHIP_ENDED' AND delivered_at IS NULL ORDER BY created_at ASC LIMIT 50"
  ).all();
  const rows = pending.results || [];
  if (!rows.length) return 0;
  const token = await firestoreServiceToken(env);
  const project = env.FIREBASE_PROJECT_ID || PROJECT_ID;
  const base = "https://firestore.googleapis.com/v1/projects/" + project + "/databases/(default)/documents";
  const headers = { authorization: "Bearer " + token, "content-type": "application/json" };
  const str = value => ({ stringValue: String(value ?? "") });
  const bool = value => ({ booleanValue: Boolean(value) });
  const arr = values => ({ arrayValue: { values: values.map(str) } });
  const map = values => ({ mapValue: { fields: Object.fromEntries(Object.entries(values).map(([k,v]) => [k,str(v)])) } });
  let delivered = 0;
  for (const row of rows) {
    const payload = JSON.parse(row.payload_json || "{}");
    const recipientId = String(row.recipient_id || "");
    const botId = String(env.OFFICIAL_BOT_USER_ID || "VIBEPLAY_OFFICIAL_BOT").slice(0, 128);
    // Match InboxRepository.conversationIdFor(): lexicographically sort both UIDs.
    const conversationId = [recipientId, botId].sort().join("_");
    const messageId = "relationship_ended_" + String(row.notification_id);
    const message = String(payload.message || "Your relationship tag has ended.").slice(0, 4000);
    if (!recipientId || String(row.sender_id) !== botId) throw new Error("Relationship outbox sender/recipient validation failed");
    const now = new Date().toISOString();
    const conversationUrl = base + "/conversations/" + encodeURIComponent(conversationId);
    const conversationGet = await fetch(conversationUrl, { headers });
    if (!conversationGet.ok && conversationGet.status !== 404) throw new Error("Firestore conversation lookup failed: " + conversationGet.status);
    const conversationFields = {
      conversationType: str("DIRECT"), groupName: str(""), groupAvatarUrl: str(""),
      ownerId: str(""), adminIds: { arrayValue: { values: [] } },
      participantIds: arr([recipientId, botId]),
      participantNames: map({ [recipientId]: "Yuna user", [botId]: "VibePlay Official" }),
      participantAvatars: map({ [recipientId]: "", [botId]: "" }),
      lastMessage: str(message), lastSenderId: str(botId), unreadBy: arr([recipientId]),
      updatedAt: { timestampValue: now }
    };
    if (conversationGet.status === 404) {
      conversationFields.createdAt = { timestampValue: now };
      const create = await fetch(base + "/conversations?documentId=" + encodeURIComponent(conversationId), {
        method: "POST", headers, body: JSON.stringify({ fields: conversationFields })
      });
      if (!create.ok && create.status !== 409) throw new Error("Firestore conversation create failed: " + create.status);
    } else {
      const patch = await fetch(conversationUrl + "?updateMask.fieldPaths=conversationType&updateMask.fieldPaths=participantIds&updateMask.fieldPaths=participantNames&updateMask.fieldPaths=participantAvatars&updateMask.fieldPaths=lastMessage&updateMask.fieldPaths=lastSenderId&updateMask.fieldPaths=unreadBy&updateMask.fieldPaths=updatedAt", {
        method: "PATCH", headers, body: JSON.stringify({ fields: conversationFields })
      });
      if (!patch.ok) throw new Error("Firestore conversation update failed: " + patch.status);
    }
    const messageFields = {
      participantIds: arr([recipientId, botId]), senderId: str(botId),
      senderName: str("VibePlay Official"), senderAvatarUrl: str(""),
      senderGender: str("UNSPECIFIED"), type: str("SYSTEM"), text: str(message),
      recipientId: str(recipientId), read: bool(false), deletedFor: arr([]),
      recalled: bool(false), createdAt: { timestampValue: now }
    };
    const messageUrl = conversationUrl + "/messages/" + encodeURIComponent(messageId);
    const messageWrite = await fetch(messageUrl, { method: "PATCH", headers, body: JSON.stringify({ fields: messageFields }) });
    if (!messageWrite.ok) throw new Error("Firestore relationship DM write failed: " + messageWrite.status);
    const notificationFields = {
      recipientId: str(recipientId), senderId: str(botId), senderName: str("VibePlay Official"),
      senderAvatarUrl: str(""), type: str("MESSAGE"), title: str("Relationship update"),
      body: str(message.slice(0, 240)), targetId: str(conversationId), read: bool(false),
      createdAt: { timestampValue: now }
    };
    const notificationWrite = await fetch(base + "/notifications/" + encodeURIComponent(String(row.notification_id)), {
      method: "PATCH", headers, body: JSON.stringify({ fields: notificationFields })
    });
    if (!notificationWrite.ok) throw new Error("Firestore relationship notification write failed: " + notificationWrite.status);
    await env.DB.prepare("UPDATE relationship_notification_outbox SET delivered_at = ? WHERE notification_id = ? AND delivered_at IS NULL")
      .bind(Math.floor(Date.now() / 1000), row.notification_id).run();
    delivered++;
  }
  return delivered;
}

export default {
  async scheduled(controller, env, ctx) {
    ctx.waitUntil((async () => {
      const startedAt = Math.floor(Date.now() / 1000);
      try {
        await env.DB.prepare(
          "UPDATE relationship_gift_sync_state SET last_attempt_at = ?, last_error = NULL WHERE id = 'singleton'"
        ).bind(startedAt).run();
        const synced = await pollRecentRelationshipGifts(env);
        const relationshipMessages = await deliverRelationshipEndedOutbox(env);
        await env.DB.prepare(
          "UPDATE relationship_gift_sync_state SET last_success_at = ?, last_synced_count = ?, last_error = NULL WHERE id = 'singleton'"
        ).bind(Math.floor(Date.now() / 1000), synced).run();
        console.log("Scheduled D1 gift sync completed:", synced, "relationship DMs delivered:", relationshipMessages);
      } catch (error) {
        const message = String(error?.message || "Unknown sync error").slice(0, 240);
        try {
          await env.DB.prepare(
            "UPDATE relationship_gift_sync_state SET last_error = ? WHERE id = 'singleton'"
          ).bind(message).run();
        } catch (stateError) {
          console.error("Could not persist D1 gift sync status:", stateError?.message || stateError);
        }
        console.error("Scheduled D1 gift sync failed:", message);
      }
    })());
  },
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return json({ ok: true });
    if (request.method === "GET" && url.pathname === "/health") {
      let giftSync = null;
      if (env.DB) {
        try {
          giftSync = await env.DB.prepare(
            "SELECT last_attempt_at, last_success_at, last_synced_count, last_error FROM relationship_gift_sync_state WHERE id = 'singleton'"
          ).first();
        } catch { giftSync = { status: "not_initialized" }; }
      }
      return json({ ok: true, service: "yuna-api", d1Configured: Boolean(env.DB), giftSync });
    }
    if (!env.DB) return json({ error: "D1 binding is not configured" }, 503);
    if (request.method === "POST" && url.pathname === "/internal/v1/relationship-gifts/sync") {
      try { return await syncRelationshipGift(request, env); }
      catch { return json({ error: "Relationship gift sync failed." }, 503); }
    }
    try {
      const uid = await authenticate(request, env.FIREBASE_PROJECT_ID || PROJECT_ID);
      if (request.method === "POST" && url.pathname === "/v1/bff/profile/sync") {
        let body;
        try { body = await request.json(); } catch { return json({ error: "Invalid JSON body" }, 400); }
        const username = typeof body.username === "string" ? body.username.trim().slice(0, 80) : "";
        const requestedAvatarUrl = typeof body.avatarUrl === "string" ? body.avatarUrl.trim().slice(0, 2048) : "";
        if (!username) return json({ error: "A valid profile name is required." }, 400);
        // Ignore legacy non-HTTPS avatar values without blocking the profile sync.
        const avatarUrl = /^https:\/\//i.test(requestedAvatarUrl) ? requestedAvatarUrl : "";
        const now = Math.floor(Date.now() / 1000);
        await env.DB.prepare(
          "INSERT INTO public_profiles (user_id, username, avatar_url, account_status, updated_at) VALUES (?, ?, ?, 'ACTIVE', ?) ON CONFLICT(user_id) DO UPDATE SET username = excluded.username, avatar_url = excluded.avatar_url, updated_at = excluded.updated_at"
        ).bind(uid, username, avatarUrl, now).run();
        return json({ ok: true });
      }
      if (request.method === "GET" && url.pathname === "/v1/bff/friend") {
        const peerId = (url.searchParams.get("peerId") || "").trim();
        if (!peerId || peerId === uid || peerId.length > 128) return json({ error: "Invalid friend." }, 400);
        const follows = await env.DB.prepare(
          "SELECT 1 AS ok FROM user_follows WHERE follower_id = ? AND followed_id = ? LIMIT 1"
        ).bind(uid, peerId).first();
        if (!follows) return json({ error: "This user is not in your following list." }, 403);
        const [profile, pair] = await Promise.all([
          env.DB.prepare("SELECT user_id, username, avatar_url FROM public_profiles WHERE user_id = ? AND account_status = 'ACTIVE' LIMIT 1").bind(peerId).first(),
          env.DB.prepare("SELECT familiarity_points FROM relationship_pairs WHERE (user_a = ? AND user_b = ?) OR (user_a = ? AND user_b = ?) LIMIT 1").bind(uid, peerId, peerId, uid).first()
        ]);
        if (!profile) return json({ error: "Friend profile is not available in D1 yet." }, 404);
        return json({
          friend: {
            id: profile.user_id,
            name: profile.username || "Yuna user",
            avatarUrl: profile.avatar_url || "",
            
            familiarityPoints: pair?.familiarity_points || 0
          }
        });
      }
      if (url.pathname === "/v1/bff/couple-cover") {
        // Resolve the active couple from the canonical directional relationship
        // links, not the legacy relationship_pairs projection. Both members must
        // have the reciprocal COUPLE link before sharing the same cover record.
        const ownLink = await env.DB.prepare(
          "SELECT partner_id FROM relationship_links WHERE user_id = ? AND tag_type = 'COUPLE' LIMIT 1"
        ).bind(uid).first();
        if (!ownLink?.partner_id || ownLink.partner_id === uid) {
          return json({ error: "Active couple relationship not found." }, 404);
        }
        const reciprocal = await env.DB.prepare(
          "SELECT 1 AS ok FROM relationship_links WHERE user_id = ? AND partner_id = ? AND tag_type = 'COUPLE' LIMIT 1"
        ).bind(ownLink.partner_id, uid).first();
        if (!reciprocal) return json({ error: "Couple relationship is not synchronized yet." }, 409);
        const pairId = await pairIdFor(uid, ownLink.partner_id);
        if (request.method === "GET") {
          const settings = await env.DB.prepare(
            "SELECT cover_image_url FROM couple_home_settings WHERE pair_id = ? LIMIT 1"
          ).bind(pairId).first();
          return json({ coverImageUrl: settings?.cover_image_url || "" });
        }
        if (request.method === "PUT") {
          let body;
          try { body = await request.json(); } catch { return json({ error: "Invalid JSON body." }, 400); }
          const coverImageUrl = typeof body.coverImageUrl === "string" ? body.coverImageUrl.trim().slice(0, 2048) : "";
          if (!/^https:\/\//i.test(coverImageUrl)) return json({ error: "Cover URL must use HTTPS." }, 400);
          const now = Math.floor(Date.now() / 1000);
          await env.DB.prepare(
            "INSERT INTO couple_home_settings (pair_id, cover_image_url, updated_by, updated_at) VALUES (?, ?, ?, ?) ON CONFLICT(pair_id) DO UPDATE SET cover_image_url = excluded.cover_image_url, updated_by = excluded.updated_by, updated_at = excluded.updated_at"
          ).bind(pairId, coverImageUrl, uid, now).run();
          return json({ ok: true, coverImageUrl });
        }
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/relationship/break") {
        return await breakRelationship(request, env, uid);
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/couple-gifts/bag") {
        let body;
        try { body = await request.json(); } catch { return json({ error: "Invalid JSON body." }, 400); }
        const itemId = typeof body.itemId === "string" ? body.itemId.trim() : "";
        if (!itemId || itemId.length > 180) return json({ error: "Invalid Bag item." }, 400);
        const pair = await activeCoupleForUser(env, uid);
        if (!pair) return json({ error: "An active Couple relationship is required." }, 403);
        const recipientId = pair.user_a === uid ? pair.user_b : pair.user_a;
        const token = await firestoreServiceToken(env);
        const project = env.FIREBASE_PROJECT_ID || PROJECT_ID;
        const itemDocumentName = "projects/" + project + "/databases/(default)/documents/users/" + encodeURIComponent(uid) + "/dailyGiftBag/" + encodeURIComponent(itemId);
        const markerDocumentName = "projects/" + project + "/databases/(default)/documents/couple_blessing_requests/" + encodeURIComponent("dailybag_" + uid + "_" + itemId);
        const itemUrl = "https://firestore.googleapis.com/v1/" + itemDocumentName;
        const itemResponse = await fetch(itemUrl, { headers: { authorization: "Bearer " + token } });
        if (itemResponse.status === 404) return json({ error: "This Bag gift is no longer available." }, 404);
        if (!itemResponse.ok) return json({ error: "Could not verify your Bag gift." }, 503);
        const itemDoc = await itemResponse.json();
        const fields = itemDoc.fields || {};
        const giftId = fields.giftId?.stringValue || "";
        const giftName = fields.giftName?.stringValue || "";
        const coinValue = Number(fields.coinValue?.integerValue || 0);
        const expiresAt = Date.parse(fields.expiresAt?.timestampValue || "");
        const allowed = {
          gift_eternal_trinity: ["Eternal Trinity", 180000],
          gift_royal_vows: ["Royal Vows", 99999],
          gift_ocean_mermaid: ["Ocean Mermaid", 70000],
          gift_royal_cruise: ["Royal Cruise", 69999],
          gift_royal_romance: ["Royal Romance", 55000]
        };
        const expected = allowed[giftId];
        if (!expected || giftName !== expected[0] || coinValue !== expected[1] ||
            fields.source?.stringValue !== "DAILY_LOGIN_DAY_7" ||
            !Number.isFinite(expiresAt) || expiresAt <= Date.now()) {
          return json({ error: "Bag gift validation failed." }, 409);
        }
        const requestId = "dailybag_" + uid + "_" + itemId;
        const markerUrl = "https://firestore.googleapis.com/v1/" + markerDocumentName;
        const prior = await fetch(markerUrl, { headers: { authorization: "Bearer " + token } });
        if (prior.ok) return json({ error: "This Bag gift was already sent." }, 409);
        if (prior.status !== 404) return json({ error: "Could not verify Bag gift status." }, 503);
        const commitUrl = "https://firestore.googleapis.com/v1/projects/" + project + "/databases/(default)/documents:commit";
        const commit = await fetch(commitUrl, {
          method: "POST",
          headers: { authorization: "Bearer " + token, "content-type": "application/json" },
          body: JSON.stringify({ writes: [
            { delete: itemDocumentName, currentDocument: { updateTime: itemDoc.updateTime } },
            { update: { name: markerDocumentName, fields: {
              senderId: { stringValue: uid }, pairId: { stringValue: pair.pair_id },
              recipientId: { stringValue: recipientId }, giftName: { stringValue: giftName },
              coinCost: { integerValue: String(coinValue) }, source: { stringValue: "DAILY_LOGIN_DAY_7" }
            } }, currentDocument: { exists: false } }
          ] })
        });
        if (!commit.ok) return json({ error: "Bag gift was not consumed or delivered. Refresh and try again." }, 409);
        const now = Math.floor(Date.now() / 1000);
        await env.DB.prepare(
          "INSERT OR IGNORE INTO couple_blessing_events (gift_id, pair_id, sender_id, recipient_id, coin_cost, gift_name, gift_image_url, processed_at) VALUES (?, ?, ?, ?, ?, ?, '', ?)"
        ).bind(requestId, pair.pair_id, uid, recipientId, coinValue, giftName, now).run();
        return json({ ok: true, giftId: requestId, recipientId, coinDeducted: 0, bagItemConsumed: true });
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/couple-gifts") {
        let body;
        try { body = await request.json(); } catch { return json({ error: "Invalid JSON body." }, 400); }
        const giftId = typeof body.giftId === "string" ? body.giftId.trim() : "";
        const giftName = typeof body.giftName === "string" ? body.giftName.trim().slice(0, 60) : "Gift";
        const coinCost = Number(body.coinCost);
        const giftImageUrl = typeof body.giftImageUrl === "string" && /^https:\/\//i.test(body.giftImageUrl) ? body.giftImageUrl.slice(0, 2048) : "";
        if (!giftId || giftId.length > 160 || !Number.isSafeInteger(coinCost) || coinCost <= 0) {
          return json({ error: "Invalid couple blessing gift." }, 400);
        }
        const pair = await activeCoupleForUser(env, uid);
        if (!pair) return json({ error: "An active Couple relationship is required." }, 403);
        const existing = await env.DB.prepare(
          "SELECT gift_id FROM couple_blessing_events WHERE gift_id = ? AND pair_id = ? LIMIT 1"
        ).bind(giftId, pair.pair_id).first();
        if (existing) return json({ ok: true, alreadyProcessed: true });
        const token = await firestoreServiceToken(env);
        const project = env.FIREBASE_PROJECT_ID || PROJECT_ID;
        const userDocumentName = "projects/" + project + "/databases/(default)/documents/users/" + encodeURIComponent(uid);
        const markerDocumentName = "projects/" + project + "/databases/(default)/documents/couple_blessing_requests/" + encodeURIComponent(giftId);
        const userUrl = "https://firestore.googleapis.com/v1/" + userDocumentName;
        const markerUrl = "https://firestore.googleapis.com/v1/" + markerDocumentName;

        // Retry a stale-wallet precondition once or twice. The marker and wallet
        // debit are committed atomically, so retrying cannot charge twice.
        let paymentConfirmed = false;
        for (let attempt = 0; attempt < 3 && !paymentConfirmed; attempt++) {
          const markerCheck = await fetch(markerUrl, { headers: { authorization: "Bearer " + token } });
          if (!markerCheck.ok && markerCheck.status !== 404) {
            return json({ error: "Could not verify the previous gift request." }, 503);
          }
          if (markerCheck.status !== 404) {
            const marker = await markerCheck.json();
            if (marker.fields?.senderId?.stringValue !== uid ||
                marker.fields?.pairId?.stringValue !== pair.pair_id ||
                Number(marker.fields?.coinCost?.integerValue) !== coinCost) {
              return json({ error: "Gift request ID has already been used." }, 409);
            }
            paymentConfirmed = true;
            break;
          }

          const userResponse = await fetch(userUrl, { headers: { authorization: "Bearer " + token } });
          if (!userResponse.ok) return json({ error: "Could not load your coin balance." }, 503);
          const userDoc = await userResponse.json();
          const balanceRaw = userDoc.fields?.coinBalance?.integerValue ??
            userDoc.fields?.coinBalance?.doubleValue ??
            userDoc.fields?.coinBalance?.stringValue ?? "0";
          let balance;
          try { balance = BigInt(String(balanceRaw)); }
          catch { return json({ error: "Your coin balance could not be verified. Please refresh and try again." }, 503); }
          const cost = BigInt(coinCost);
          if (balance < cost) return json({ error: "Not enough coins." }, 400);

          const toBigInt = (value) => {
            try { return BigInt(String(value ?? "0")); } catch { return 0n; }
          };
          const totalGiftsSent = toBigInt(userDoc.fields?.totalGiftsSent?.integerValue);
          const totalGiftCoinsSent = toBigInt(userDoc.fields?.totalGiftCoinsSent?.integerValue);
          const maxFirestoreInt = BigInt("9223372036854775807");
          if (balance < 0n || balance > maxFirestoreInt || totalGiftsSent < 0n ||
              totalGiftsSent >= maxFirestoreInt || totalGiftCoinsSent < 0n ||
              totalGiftCoinsSent > maxFirestoreInt - cost) {
            return json({ error: "Your wallet or gift totals exceed the supported coin range. Please contact support; no coins were deducted." }, 409);
          }
          const commitUrl = "https://firestore.googleapis.com/v1/projects/" + project + "/databases/(default)/documents:commit";
          const commitResponse = await fetch(commitUrl, {
            method: "POST",
            headers: { authorization: "Bearer " + token, "content-type": "application/json" },
            body: JSON.stringify({ writes: [
              { update: { name: userDocumentName, fields: {
                coinBalance: { integerValue: String(balance - cost) },
                totalGiftsSent: { integerValue: String(totalGiftsSent + 1n) },
                totalGiftCoinsSent: { integerValue: String(totalGiftCoinsSent + cost) },
                lastGiftTransactionId: { stringValue: giftId },
                updatedAt: { timestampValue: new Date().toISOString() }
              } }, updateMask: { fieldPaths: ["coinBalance", "totalGiftsSent", "totalGiftCoinsSent", "lastGiftTransactionId", "updatedAt"] }, currentDocument: { updateTime: userDoc.updateTime } },
              { update: { name: markerDocumentName, fields: {
                senderId: { stringValue: uid }, pairId: { stringValue: pair.pair_id },
                coinCost: { integerValue: String(coinCost) }, giftName: { stringValue: giftName }
              } }, currentDocument: { exists: false } }
            ] })
          });
          if (commitResponse.ok) {
            paymentConfirmed = true;
          } else if (![409, 412].includes(commitResponse.status)) {
            const failureBody = await commitResponse.text();
            console.error("Couple gift Firestore commit rejected", commitResponse.status, failureBody.slice(0, 1200));
            return json({ error: "Gift payment could not be confirmed. Please try again later." }, 409);
          }
        }
        if (!paymentConfirmed) {
          return json({ error: "Your coin balance changed during payment. Please refresh and try again." }, 409);
        }
        const nowSeconds = Math.floor(Date.now() / 1000);
        await env.DB.prepare(
          "INSERT OR IGNORE INTO couple_blessing_events (gift_id, pair_id, sender_id, recipient_id, coin_cost, gift_name, gift_image_url, processed_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        ).bind(giftId, pair.pair_id, uid, pair.user_a === uid ? pair.user_b : pair.user_a, coinCost, giftName, giftImageUrl, nowSeconds).run();
        return json({ ok: true, blessingAdded: coinCost });
      }
      if (request.method === "GET" && url.pathname === "/v1/bff/couple-gifts") {
        const pair = await activeCoupleForUser(env, uid);
        if (!pair) return json({ gifts: [] });
        const [gifts, totals] = await Promise.all([
          env.DB.prepare(
            `SELECT e.gift_id, e.sender_id, e.recipient_id, e.coin_cost, e.gift_name, e.gift_image_url, e.processed_at,
                    p.username AS sender_name, p.avatar_url AS sender_avatar_url
             FROM couple_blessing_events e
             LEFT JOIN public_profiles p ON p.user_id = e.sender_id
             WHERE e.pair_id = ?
             ORDER BY e.processed_at DESC LIMIT 50`
          ).bind(pair.pair_id).all(),
          env.DB.prepare(
            "SELECT COALESCE(SUM(coin_cost), 0) AS blessing_total, COUNT(*) AS gift_count FROM couple_blessing_events WHERE pair_id = ?"
          ).bind(pair.pair_id).first()
        ]);
        return json({ gifts: gifts.results || [], blessingTotal: totals?.blessing_total || 0, blessingGiftCount: totals?.gift_count || 0 });
      }
      if (request.method === "GET" && url.pathname === "/v1/bff/wallet") {
        const token = await firestoreServiceToken(env);
        const project = env.FIREBASE_PROJECT_ID || PROJECT_ID;
        const walletUrl = "https://firestore.googleapis.com/v1/projects/" + project +
          "/databases/(default)/documents/users/" + encodeURIComponent(uid);
        const [walletResponse, rings] = await Promise.all([
          fetch(walletUrl, { headers: { authorization: "Bearer " + token } }),
          env.DB.prepare("SELECT ring_id FROM user_relationship_rings WHERE user_id = ? ORDER BY purchased_at DESC").bind(uid).all()
        ]);
        if (!walletResponse.ok) return json({ error: "Could not load the authoritative Yuna wallet." }, 503);
        const walletDoc = await walletResponse.json();
        const walletField = walletDoc.fields?.coinBalance;
        const coinBalance = walletField?.integerValue ?? walletField?.doubleValue ?? walletField?.stringValue ?? null;
        return json({ coinBalance: coinBalance === null ? null : String(coinBalance), rings: (rings.results || []).map(row => row.ring_id) });
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/rings/equip") {
        let body;
        try { body = await request.json(); } catch { return json({ error: "Invalid JSON body." }, 400); }
        const coupleId = typeof body.coupleId === "string" ? body.coupleId.trim() : "";
        const ringId = typeof body.ringId === "string" ? body.ringId.trim() : "";
        if (!coupleId || !ringId || ringId.length > 120) return json({ error: "Invalid ring selection." }, 400);
        const pair = await activeCoupleForUser(env, uid);
        if (!pair || pair.pair_id !== coupleId) return json({ error: "Active Couple relationship not found." }, 403);
        const owned = await env.DB.prepare(
          "SELECT ring_id FROM user_relationship_rings WHERE user_id = ? AND ring_id = ? LIMIT 1"
        ).bind(uid, ringId).first();
        if (!owned) return json({ error: "This ring is not in your collection." }, 403);
        const now = Math.floor(Date.now() / 1000);
        await env.DB.batch([
          env.DB.prepare(
            "UPDATE relationship_links SET ring_id = ?, updated_at = ? WHERE user_id = ? AND partner_id = ? AND tag_type = 'COUPLE'"
          ).bind(ringId, now, uid, pair.partner_id),
          env.DB.prepare(
            "UPDATE relationship_links SET ring_id = ?, updated_at = ? WHERE user_id = ? AND partner_id = ? AND tag_type = 'COUPLE'"
          ).bind(ringId, now, pair.partner_id, uid)
        ]);
        return json({ ok: true, ringId });
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/rings/purchase") {
        return await purchaseCoupleRing(request, env, uid);
      }
      if (request.method === "GET" && url.pathname === "/v1/bff/invites") {
        return await listInvites(env, uid);
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/invites") {
        return await createInvite(request, env, uid);
      }
      if (request.method === "POST" && url.pathname === "/v1/bff/invites/respond") {
        return await respondInvite(request, env, uid);
      }
      if (request.method !== "GET") return json({ error: "Method not allowed" }, 405);
      if (url.pathname !== "/v1/bff-space") return json({ error: "Not found" }, 404);
      // The authenticated viewer may load another user's public BFF cards for Profile View.
      // Only public profile and active relationship fields are returned below.
      const profileUserId = (url.searchParams.get("userId") || uid).trim().slice(0, 128);
      if (!profileUserId) return json({ error: "Profile user is required" }, 400);
      const profile = await env.DB.prepare("SELECT user_id, username, avatar_url FROM public_profiles WHERE user_id = ? AND account_status = 'ACTIVE' LIMIT 1").bind(profileUserId).first();
      if (!profile) return json({ error: "BFF profile is not available in D1 yet" }, 404);
      // relationship_links is the canonical active-tag table. Do not make the
      // profile read depend on the older relationship_pairs/public_tags projection:
      // those tables may be incomplete for relationships created before D1 cutover.
      const rows = await env.DB.prepare(
        `SELECT
                (l.user_id || ':' || l.partner_id || ':' || l.tag_type) AS tag_id,
                l.tag_type AS tag_type,
                'ACTIVE' AS status,
                COALESCE(t.intimacy_points, 0) AS intimacy_points,
                l.started_at AS started_at,
                l.ring_id AS ring_id,
                l.partner_id AS partner_id,
                p.username AS partner_name,
                p.avatar_url AS partner_avatar_url
         FROM relationship_links l
         LEFT JOIN public_profiles p
           ON p.user_id = l.partner_id AND p.account_status = 'ACTIVE'
         LEFT JOIN relationship_public_tags t
           ON t.user_a = CASE WHEN l.user_id < l.partner_id THEN l.user_id ELSE l.partner_id END
          AND t.user_b = CASE WHEN l.user_id < l.partner_id THEN l.partner_id ELSE l.user_id END
          AND t.tag_type = l.tag_type AND t.status = 'ACTIVE'
         WHERE l.user_id = ?
           AND l.tag_type IN ('COUPLE','BRO','BESTIE','CONFIDANT')
         ORDER BY CASE WHEN l.tag_type = 'COUPLE' THEN 0 ELSE 1 END,
                  COALESCE(t.intimacy_points, 0) DESC,
                  l.updated_at DESC
         LIMIT 20`
      ).bind(profileUserId).all();
      return json({ user: { id: profile.user_id, name: profile.username || "Yuna user", avatarUrl: profile.avatar_url || "" }, tags: rows.results || [] });
    } catch (error) {
      if (error instanceof Response) return error;
      console.error("GET /v1/bff-space failed", error);
      return json({ error: "Relationship data is temporarily unavailable" }, 503);
    }
  }
};
