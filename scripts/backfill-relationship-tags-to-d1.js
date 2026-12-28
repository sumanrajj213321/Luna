#!/usr/bin/env node
"use strict";

// One-time, idempotent projection backfill from Firestore into Yuna D1.
// Dry-run is the default. Writes require RELATIONSHIP_D1_BACKFILL_MODE=apply.
const admin = require("firebase-admin");

const ACCOUNT_ID = process.env.CLOUDFLARE_ACCOUNT_ID;
const API_TOKEN = process.env.CLOUDFLARE_API_TOKEN;
const DATABASE_ID = "8d442ecd-11fd-4299-be0a-46a80b69098c";
const PROJECT_ID = "vibeplay-anshu";
const MODE = process.env.RELATIONSHIP_D1_BACKFILL_MODE || "dry-run";
if (!["dry-run", "apply"].includes(MODE)) throw new Error("Mode must be dry-run or apply.");
if (!process.env.FIREBASE_SERVICE_ACCOUNT_JSON) throw new Error("FIREBASE_SERVICE_ACCOUNT_JSON is required.");
const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT_JSON);
if (!admin.apps.length) admin.initializeApp({ credential: admin.credential.cert(serviceAccount), projectId: PROJECT_ID });
const db = admin.firestore();

function epoch(value) {
  if (!value) return null;
  if (typeof value.toMillis === "function") return Math.floor(value.toMillis() / 1000);
  const date = value instanceof Date ? value : new Date(value);
  return Number.isFinite(date.getTime()) ? Math.floor(date.getTime() / 1000) : null;
}
function safeText(value, fallback = "") {
  return typeof value === "string" ? value.trim().slice(0, 2048) : fallback;
}
async function d1(sql, params) {
  const response = await fetch(`https://api.cloudflare.com/client/v4/accounts/${ACCOUNT_ID}/d1/database/${DATABASE_ID}/query`, {
    method: "POST",
    headers: { Authorization: `Bearer ${API_TOKEN}`, "Content-Type": "application/json" },
    body: JSON.stringify({ sql, params })
  });
  const payload = await response.json();
  if (!response.ok || payload.success !== true) {
    throw new Error("D1 query failed: " + JSON.stringify(payload.errors || payload));
  }
  return payload;
}
async function main() {
  if (MODE === "apply" && (!ACCOUNT_ID || !API_TOKEN)) throw new Error("Cloudflare credentials are required for apply mode.");
  const profiles = new Map();
  let cursor = null, scannedProfiles = 0;
  while (true) {
    let query = db.collection("users").orderBy(admin.firestore.FieldPath.documentId()).limit(400);
    if (cursor) query = query.startAfter(cursor);
    const page = await query.get();
    if (page.empty) break;
    for (const doc of page.docs) {
      const p = doc.data();
      const status = safeText(p.accountStatus, "ACTIVE").toUpperCase();
      if (status !== "ACTIVE") continue;
      profiles.set(doc.id, {
        username: safeText(p.username || p.displayName, "Yuna user").slice(0, 80) || "Yuna user",
        avatar: /^https:\/\//i.test(safeText(p.avatarUrl)) ? safeText(p.avatarUrl) : "",
        updated: epoch(p.updatedAt) || Math.floor(Date.now() / 1000),
        coinBalance: Math.max(0, Number.isSafeInteger(p.coinBalance) ? p.coinBalance : 0),
        rings: Array.isArray(p.ownedRelationshipRingIds) ? [...new Set(p.ownedRelationshipRingIds.filter(x => typeof x === "string" && x.trim()))] : []
      });
    }
    scannedProfiles += page.size;
    cursor = page.docs[page.docs.length - 1];
    if (page.size < 400) break;
  }

  // Firestore's canonical follow edge is users/{uid}/following/{otherUid},
  // matching the existing sendRelationshipInvite authorization check.
  const followRows = [];
  for (const uid of profiles.keys()) {
    const following = await db.collection("users").doc(uid).collection("following").get();
    for (const edge of following.docs) {
      const followedId = edge.id;
      if (followedId !== uid && profiles.has(followedId)) {
        followRows.push({ follower: uid, followed: followedId, created: epoch(edge.get("createdAt")) || profiles.get(uid).updated });
      }
    }
  }

  const pairSnapshot = await db.collection("relationship_pairs").get();
  const pairRows = [];
  for (const doc of pairSnapshot.docs) {
    const pair = doc.data();
    const ids = Array.isArray(pair.userIds) ? [...new Set(pair.userIds.filter(x => typeof x === "string" && x))].sort() : [];
    if (ids.length !== 2 || ids[0] === ids[1] || !profiles.has(ids[0]) || !profiles.has(ids[1])) continue;
    const allowedStatuses = new Set(["NONE", "PENDING", "WAITING_FAMILIARITY", "ACTIVE", "ENDED"]);
    const rawStatus = safeText(pair.tagStatus, "NONE").toUpperCase();
    const status = allowedStatuses.has(rawStatus) ? rawStatus : "NONE";
    const tagType = safeText(pair.tagType, "").toUpperCase();
    const acceptedType = safeText(pair.acceptedTagType, "").toUpperCase();
    pairRows.push({
      id: doc.id, a: ids[0], b: ids[1],
      total: Math.max(0, Number(pair.totalGiftCoins || 0) || 0),
      familiarity: Math.max(0, Number(pair.familiarityPoints || 0) || 0),
      level: Math.max(0, Number(pair.level || 0) || 0),
      activeType: status === "ACTIVE" && ["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(tagType) ? tagType : null,
      status,
      acceptedType: ["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(acceptedType) ? acceptedType : null,
      ringId: safeText(pair.ringId, "") || null,
      cooldown: epoch(pair.cooldownUntil),
      updated: epoch(pair.updatedAt) || Math.floor(Date.now() / 1000)
    });
  }
  const tagSnapshot = await db.collection("relationship_public_tags").get();
  const rows = [];
  for (const doc of tagSnapshot.docs) {
    const tag = doc.data();
    const ids = Array.isArray(tag.userIds) ? [...new Set(tag.userIds.filter(x => typeof x === "string" && x))].sort() : [];
    const type = safeText(tag.tagType).toUpperCase();
    if (ids.length !== 2 || !["COUPLE", "BRO", "BESTIE", "CONFIDANT"].includes(type)) continue;
    const [a, b] = ids;
    if (!profiles.has(a) || !profiles.has(b)) continue;
    const pairSnap = await db.collection("relationship_pairs").doc(doc.id).get();
    const pair = pairSnap.exists ? pairSnap.data() : {};
    if (pair.tagStatus && pair.tagStatus !== "ACTIVE") continue;
    const started = epoch(pair.tagStartedAt || tag.updatedAt);
    const points = Math.max(0, Number(pair.familiarityPoints || pair.activatedAtFamiliarity || tag.intimacyPoints || 0) || 0);
    rows.push({ id: doc.id, a, b, type, points, started, updated: epoch(tag.updatedAt) || Math.floor(Date.now()/1000) });
  }

  console.log(JSON.stringify({ mode: MODE, usersScanned: scannedProfiles, followEdgesPrepared: followRows.length, relationshipPairsPrepared: pairRows.length, activeTagsPrepared: rows.length }, null, 2));
  if (MODE === "dry-run") {
    console.log("Dry-run only; no D1 writes performed.");
    return;
  }
  for (const [uid, profile] of profiles) {
    await d1(
      "INSERT INTO public_profiles (user_id, username, avatar_url, account_status, updated_at) VALUES (?, ?, ?, 'ACTIVE', ?) ON CONFLICT(user_id) DO UPDATE SET username=excluded.username, avatar_url=excluded.avatar_url, account_status='ACTIVE', updated_at=excluded.updated_at",
      [uid, profile.username, profile.avatar, profile.updated]
    );
  }
  // Seed only missing wallet rows; preserve any balance already managed in D1.
  for (const [uid, profile] of profiles) {
    await d1("INSERT OR IGNORE INTO user_wallets (user_id, coin_balance, updated_at) VALUES (?, ?, ?)", [uid, profile.coinBalance, profile.updated]);
    for (const ringId of profile.rings) {
      await d1("INSERT OR IGNORE INTO user_relationship_rings (user_id, ring_id, purchased_at) VALUES (?, ?, ?)", [uid, ringId, profile.updated]);
    }
  }
  // Preserve existing D1 follow edges while importing legacy Firestore follows.
  for (const edge of followRows) {
    await d1(
      "INSERT OR IGNORE INTO user_follows (follower_id, followed_id, created_at) VALUES (?, ?, ?)",
      [edge.follower, edge.followed, edge.created]
    );
  }
  for (const pair of pairRows) {
    await d1(
      "INSERT OR IGNORE INTO relationship_pairs (pair_id, user_a, user_b, total_gift_coins, familiarity_points, intimacy_level, active_tag_type, tag_status, accepted_tag_type, ring_id, cooldown_until, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
      [pair.id, pair.a, pair.b, pair.total, pair.familiarity, pair.level, pair.activeType, pair.status, pair.acceptedType, pair.ringId, pair.cooldown, pair.updated]
    );
  }
  for (const row of rows) {
    await d1(
      "INSERT INTO relationship_public_tags (tag_id, user_a, user_b, tag_type, status, intimacy_points, started_at, updated_at) VALUES (?, ?, ?, ?, 'ACTIVE', ?, ?, ?) ON CONFLICT(tag_id) DO UPDATE SET user_a=excluded.user_a, user_b=excluded.user_b, tag_type=excluded.tag_type, status='ACTIVE', intimacy_points=excluded.intimacy_points, started_at=excluded.started_at, updated_at=excluded.updated_at",
      [row.id, row.a, row.b, row.type, row.points, row.started, row.updated]
    );
  }
  console.log(JSON.stringify({ completed: true, profilesUpserted: profiles.size, walletsSeeded: profiles.size, relationshipPairsSeeded: pairRows.length, followEdgesSeeded: followRows.length, ringsSeeded: [...profiles.values()].reduce((count, profile) => count + profile.rings.length, 0), tagsUpserted: rows.length }));
}
main().catch(error => { console.error(error); process.exitCode = 1; });
