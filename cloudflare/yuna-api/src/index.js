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

async function pairIdFor(a, b) {
  const ordered = [a, b].sort().join(":");
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(ordered));
  return [...new Uint8Array(digest)].map(byte => byte.toString(16).padStart(2, "0")).join("");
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
  if (tagType === "COUPLE" && ringId !== "butterfly_love") return json({ error: "The Couple ring is required." }, 400);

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
  const expiresAt = now + 48 * 60 * 60;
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

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return json({ ok: true });
    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, service: "yuna-api", d1Configured: Boolean(env.DB) });
    }
    if (!env.DB) return json({ error: "D1 binding is not configured" }, 503);
    try {
      const uid = await authenticate(request, env.FIREBASE_PROJECT_ID || PROJECT_ID);
      if (request.method === "POST" && url.pathname === "/v1/bff/invites") {
        return await createInvite(request, env, uid);
      }
      if (request.method !== "GET") return json({ error: "Method not allowed" }, 405);
      if (url.pathname !== "/v1/bff-space") return json({ error: "Not found" }, 404);
      const profile = await env.DB.prepare("SELECT user_id, username, avatar_url FROM public_profiles WHERE user_id = ? AND account_status = 'ACTIVE' LIMIT 1").bind(uid).first();
      if (!profile) return json({ error: "BFF profile is not available in D1 yet" }, 404);
      const rows = await env.DB.prepare(
        `SELECT t.tag_id, t.tag_type, t.status, t.intimacy_points, t.started_at,
                CASE WHEN t.user_a = ? THEN t.user_b ELSE t.user_a END AS partner_id,
                p.username AS partner_name, p.avatar_url AS partner_avatar_url
         FROM relationship_public_tags t
         LEFT JOIN public_profiles p
           ON p.user_id = CASE WHEN t.user_a = ? THEN t.user_b ELSE t.user_a END
         WHERE (t.user_a = ? OR t.user_b = ?)
           AND t.status = 'ACTIVE'
           AND p.account_status = 'ACTIVE'
         ORDER BY CASE WHEN t.tag_type = 'COUPLE' THEN 0 ELSE 1 END,
                  t.intimacy_points DESC
         LIMIT 20`
      ).bind(uid, uid, uid, uid).all();
      return json({ user: { id: profile.user_id, name: profile.username || "Yuna user", avatarUrl: profile.avatar_url || "" }, tags: rows.results || [] });
    } catch (error) {
      if (error instanceof Response) return error;
      return json({ error: "Relationship data is temporarily unavailable" }, 503);
    }
  }
};
