"use strict";

// One-time, read-only Firestore -> D1 projection export.
// Writes SQL to stdout; never mutates Firestore or D1.
const admin = require("firebase-admin");

const PAGE_SIZE = 250;
const ALLOWED_TAGS = new Set(["COUPLE", "BRO", "BESTIE", "CONFIDANT"]);

function loadServiceAccount() {
  const raw = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
  if (!raw) throw new Error("FIREBASE_SERVICE_ACCOUNT_JSON is required.");
  const account = JSON.parse(raw);
  if (account.project_id !== "vibeplay-anshu") throw new Error("Unexpected Firebase project.");
  return account;
}
function sql(value) {
  if (value === null || value === undefined) return "NULL";
  if (typeof value === "number" && Number.isFinite(value)) return String(Math.trunc(value));
  return "'" + String(value).replace(/'/g, "''").replace(/\\0/g, "") + "'";
}
function timestamp(value) {
  if (!value || typeof value.toMillis !== "function") return null;
  return Math.floor(value.toMillis() / 1000);
}
function safeId(value) {
  return typeof value === "string" && /^[A-Za-z0-9_-]{1,160}$/.test(value);
}

async function main() {
  const account = loadServiceAccount();
  admin.initializeApp({ credential: admin.credential.cert(account) });
  const db = admin.firestore();
  const profiles = new Map();
  const tags = [];
  let last = null;

  while (true) {
    let query = db.collection("relationship_public_tags")
      .orderBy(admin.firestore.FieldPath.documentId()).limit(PAGE_SIZE);
    if (last) query = query.startAfter(last);
    const page = await query.get();
    if (page.empty) break;
    for (const doc of page.docs) {
      const data = doc.data();
      const ids = Array.isArray(data.userIds) ? data.userIds.filter(x => typeof x === "string") : [];
      const type = String(data.tagType || "").toUpperCase();
      const status = String(data.status || "ACTIVE").toUpperCase();
      if (!safeId(doc.id) || ids.length !== 2 || ids[0] === ids[1] ||
          !ids.every(safeId) || !ALLOWED_TAGS.has(type) || status !== "ACTIVE") continue;
      const a = ids[0] < ids[1] ? ids[0] : ids[1];
      const b = ids[0] < ids[1] ? ids[1] : ids[0];
      const points = Number.isSafeInteger(data.intimacyPoints) ? Math.max(0, data.intimacyPoints) :
        Number.isSafeInteger(data.familiarityPoints) ? Math.max(0, data.familiarityPoints) : 0;
      const started = timestamp(data.tagStartedAt) ?? timestamp(data.createdAt);
      tags.push({ id: doc.id, a, b, type, status, points, started });
      for (const uid of [a, b]) if (!profiles.has(uid)) profiles.set(uid, null);
    }
    last = page.docs[page.docs.length - 1];
    if (page.size < PAGE_SIZE) break;
  }

  const userIds = [...profiles.keys()];
  for (let i = 0; i < userIds.length; i += 100) {
    const chunk = userIds.slice(i, i + 100);
    const refs = chunk.map(uid => db.collection("users").doc(uid));
    const snaps = await db.getAll(...refs);
    for (const snap of snaps) {
      if (!snap.exists) continue;
      const d = snap.data() || {};
      profiles.set(snap.id, {
        username: String(d.username || d.displayName || "Yuna user").slice(0, 60),
        avatar: String(d.avatarUrl || "").slice(0, 2048),
        status: String(d.accountStatus || "ACTIVE").toUpperCase()
      });
    }
  }

  console.log("BEGIN TRANSACTION;");
  for (const [uid, p] of profiles) {
    if (!p) continue;
    console.log(
      "INSERT INTO public_profiles(user_id,username,avatar_url,account_status,updated_at) VALUES (" +
      [sql(uid), sql(p.username), sql(p.avatar), sql(p.status), Math.floor(Date.now() / 1000)].join(",") +
      ") ON CONFLICT(user_id) DO UPDATE SET username=excluded.username,avatar_url=excluded.avatar_url," +
      "account_status=excluded.account_status,updated_at=excluded.updated_at;"
    );
  }
  for (const t of tags) {
    if (!profiles.get(t.a) || !profiles.get(t.b)) continue;
    console.log(
      "INSERT INTO relationship_public_tags(tag_id,user_a,user_b,tag_type,status,intimacy_points,started_at,updated_at) VALUES (" +
      [sql(t.id), sql(t.a), sql(t.b), sql(t.type), sql(t.status), t.points, t.started ?? "NULL", Math.floor(Date.now() / 1000)].join(",") +
      ") ON CONFLICT(tag_id) DO UPDATE SET user_a=excluded.user_a,user_b=excluded.user_b," +
      "tag_type=excluded.tag_type,status=excluded.status,intimacy_points=excluded.intimacy_points," +
      "started_at=excluded.started_at,updated_at=excluded.updated_at;"
    );
  }
  console.log("COMMIT;");
  console.error(JSON.stringify({ exportedTags: tags.length, profileIds: profiles.size,
    profilesFound: [...profiles.values()].filter(Boolean).length }));
  await admin.app().delete();
}
main().catch(async error => {
  console.error(error && error.stack ? error.stack : String(error));
  if (admin.apps.length) await admin.app().delete();
  process.exitCode = 1;
});
