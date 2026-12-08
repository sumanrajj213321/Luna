export interface Env {
  FAMILY_COVERS: KVNamespace;
  FIREBASE_PROJECT_ID: string;
  MUSIC_BUCKET: R2Bucket;
  DBBYTE_API_KEY?: string;
  DBBYTE_BUCKET?: string;
  MAX_STORAGE_BYTES?: string;
  MAX_UPLOAD_BYTES?: string;
  ALLOWED_ORIGINS?: string;
}

const DEFAULT_MAX_STORAGE = 4.5 * 1024 * 1024 * 1024;
const DEFAULT_MAX_UPLOAD = 15 * 1024 * 1024;
const TYPES = new Set(["audio/mpeg","audio/mp3","audio/x-mp3","audio/mp4","audio/aac","audio/ogg","audio/wav","audio/x-wav","audio/wave","audio/vnd.wave","audio/flac","audio/x-flac","audio/x-aac","audio/m4a","audio/x-m4a","audio/opus","audio/x-opus+ogg","application/ogg","video/mp4","application/mp4","application/octet-stream"]);

function cors(request: Request, env: Env): Headers {
  const origin = request.headers.get("Origin") || "";
  const allowed = (env.ALLOWED_ORIGINS || "*").split(",").map(v => v.trim());
  const h = new Headers();
  h.set("Access-Control-Allow-Origin", allowed.includes("*") ? "*" : allowed.includes(origin) ? origin : "null");
  h.set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
  h.set("Access-Control-Allow-Headers", "Authorization, Content-Type, Range");
  h.set("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges, ETag");
  h.set("Vary", "Origin");
  return h;
}
function reply(data: unknown, status: number, h: Headers): Response {
  const headers = new Headers(h);
  headers.set("Content-Type", "application/json; charset=utf-8");
  headers.set("Cache-Control", "no-store");
  return new Response(JSON.stringify(data), { status, headers });
}
function b64(value: string): Uint8Array {
  const s = value.replace(/-/g, "+").replace(/_/g, "/");
  const raw = atob(s.padEnd(Math.ceil(s.length / 4) * 4, "="));
  return Uint8Array.from(raw, c => c.charCodeAt(0));
}
async function verify(request: Request, env: Env): Promise<string> {
  const auth = request.headers.get("Authorization") || "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7) : "";
  const p = token.split(".");
  if (p.length !== 3) throw new Error("Sign in is required.");
  const head = JSON.parse(new TextDecoder().decode(b64(p[0])));
  const claims = JSON.parse(new TextDecoder().decode(b64(p[1])));
  const now = Math.floor(Date.now() / 1000), project = env.FIREBASE_PROJECT_ID;
  if (head.alg !== "RS256" || !head.kid || claims.aud !== project ||
      claims.iss !== "https://securetoken.google.com/" + project ||
      typeof claims.sub !== "string" || !claims.sub ||
      typeof claims.exp !== "number" || claims.exp <= now ||
      typeof claims.iat !== "number" || claims.iat > now + 60) {
    throw new Error("Invalid or expired sign-in token.");
  }
  const response = await fetch("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com", {
    cf: { cacheTtl: 3600, cacheEverything: true }
  });
  if (!response.ok) throw new Error("Could not verify sign-in.");
  const jwks = await response.json() as { keys: (JsonWebKey & { kid?: string })[] };
  const jwk = jwks.keys.find(k => k.kid === head.kid);
  if (!jwk) throw new Error("Sign-in key not found.");
  const key = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, b64(p[2]), new TextEncoder().encode(p[0] + "." + p[1]));
  if (!ok) throw new Error("Invalid sign-in token.");
  return claims.sub;
}
function safeName(value: string): string {
  return value.replace(/[^a-zA-Z0-9._-]/g, "_").slice(0, 100);
}
function encodeName(value: string): string {
  return Array.from(new TextEncoder().encode(value), byte => byte.toString(16).padStart(2, "0")).join("");
}
function decodeName(value: string): string {
  try {
    if (!value || value.length % 2 !== 0 || !/^[0-9a-f]+$/i.test(value)) return value || "Untitled";
    const bytes = new Uint8Array(value.match(/.{2}/g)!.map(pair => parseInt(pair, 16)));
    return new TextDecoder().decode(bytes);
  } catch {
    return value || "Untitled";
  }
}
function apiUrl(env: Env, path: string): string {
  return "https://api.dbbyte.com/storage/" + encodeURIComponent(env.DBBYTE_BUCKET || "") + path;
}
async function dbbyte(env: Env, path: string, init: RequestInit = {}): Promise<Response> {
  if (!env.DBBYTE_API_KEY || !env.DBBYTE_BUCKET) throw new Error("Legacy music storage is not configured.");
  const headers = new Headers(init.headers);
  headers.set("Authorization", "Bearer " + env.DBBYTE_API_KEY);
  return fetch(apiUrl(env, path), { ...init, headers });
}
async function listFiles(env: Env): Promise<any[]> {
  const all: any[] = [];
  let cursor: string | undefined;
  do {
    const page = await env.MUSIC_BUCKET.list({ limit: 1000, cursor });
    all.push(...page.objects.map(object => ({ name: object.key, size: object.size, storage: "r2" })));
    cursor = page.truncated ? page.cursor : undefined;
  } while (cursor);
  // Optional read/delete compatibility for older tracks already stored in DBByte.
  if (env.DBBYTE_API_KEY && env.DBBYTE_BUCKET) {
    let legacyCursor = "";
    do {
      const query = legacyCursor ? "&cursor=" + encodeURIComponent(legacyCursor) : "";
      const response = await dbbyte(env, "/list?limit=1000" + query);
      if (!response.ok) throw new Error("Legacy music library could not be listed (" + response.status + ").");
      const data = await response.json() as { files?: any[]; nextCursor?: string | null; hasMore?: boolean };
      if (Array.isArray(data.files)) all.push(...data.files.map(file => ({ ...file, storage: "dbbyte" })));
      legacyCursor = data.hasMore && data.nextCursor ? data.nextCursor : "";
    } while (legacyCursor);
  }
  return all;
}
async function storeTrack(env: Env, file: File, key: string, contentType: string, metadata: Record<string, string> = {}): Promise<void> {
  await env.MUSIC_BUCKET.put(key, file.stream(), {
    httpMetadata: { contentType },
    customMetadata: metadata
  });
}
async function deleteTrack(env: Env, key: string): Promise<boolean> {
  if (await env.MUSIC_BUCKET.head(key)) {
    await env.MUSIC_BUCKET.delete(key);
    return true;
  }
  if (env.DBBYTE_API_KEY && env.DBBYTE_BUCKET) {
    const response = await dbbyte(env, "/delete/" + encodeURIComponent(key), { method: "DELETE" });
    return response.ok || response.status === 404;
  }
  return false;
}
async function streamTrack(env: Env, key: string, request: Request, h: Headers): Promise<Response> {
  const rangeHeader = request.headers.get("Range");
  const head = await env.MUSIC_BUCKET.head(key);
  if (head) {
    const size = head.size;
    let offset = 0, length = size, status = 200;
    if (rangeHeader) {
      const match = /^bytes=(\d*)-(\d*)$/.exec(rangeHeader.trim());
      if (!match) return new Response(null, { status: 416, headers: { ...Object.fromEntries(h), "Content-Range": "bytes */" + size } });
      if (!match[1]) {
        const suffix = Number(match[2]);
        if (!Number.isFinite(suffix) || suffix <= 0) return new Response(null, { status: 416, headers: { ...Object.fromEntries(h), "Content-Range": "bytes */" + size } });
        offset = Math.max(0, size - suffix);
        length = size - offset;
      } else {
        offset = Number(match[1]);
        const end = match[2] ? Number(match[2]) : size - 1;
        if (!Number.isSafeInteger(offset) || !Number.isSafeInteger(end) || offset >= size || end < offset) {
          return new Response(null, { status: 416, headers: { ...Object.fromEntries(h), "Content-Range": "bytes */" + size } });
        }
        length = Math.min(end, size - 1) - offset + 1;
      }
      status = 206;
    }
    const object = await env.MUSIC_BUCKET.get(key, status === 206 ? { range: { offset, length } } : undefined);
    if (!object) return new Response(null, { status: 404, headers: h });
    const headers = new Headers(h);
    object.writeHttpMetadata(headers);
    headers.set("Accept-Ranges", "bytes");
    headers.set("Content-Length", String(length));
    headers.set("ETag", object.httpEtag);
    if (status === 206) headers.set("Content-Range", "bytes " + offset + "-" + (offset + length - 1) + "/" + size);
    headers.set("Cache-Control", "private, no-store");
    return new Response(object.body, { status, headers });
  }
  if (env.DBBYTE_API_KEY && env.DBBYTE_BUCKET) {
    const legacy = await dbbyte(env, "/download/" + encodeURIComponent(key), {
      method: "GET", headers: rangeHeader ? { Range: rangeHeader } : {}
    });
    const headers = new Headers(h);
    for (const name of ["Content-Type", "Content-Length", "Content-Range", "Accept-Ranges", "ETag"]) {
      const value = legacy.headers.get(name); if (value) headers.set(name, value);
    }
    headers.set("Cache-Control", "private, no-store");
    return new Response(legacy.body, { status: legacy.status, headers });
  }
  return new Response(null, { status: 404, headers: h });
}
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const h = cors(request, env);
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: h });
    const url = new URL(request.url);
    if (url.pathname === "/health" && request.method === "GET") return reply({ ok: true, service: "yuna-music-r2" }, 200, h);
    const publicRoomBackground = url.pathname.match(/^\/v1\/room-backgrounds\/([a-z0-9_-]{1,48})$/i);
    if (publicRoomBackground && request.method === "GET") {
      const stored = await env.FAMILY_COVERS.getWithMetadata<ArrayBuffer>("room-background:" + publicRoomBackground[1], "arrayBuffer");
      if (!stored.value) return reply({ error: "Room background not found." }, 404, h);
      const headers = new Headers(h);
      headers.set("Content-Type", stored.metadata?.contentType || "video/mp4");
      headers.set("Cache-Control", "public, max-age=3600");
      headers.set("Accept-Ranges", "none");
      return new Response(stored.value, { status: 200, headers });
    }
    const publicFamilyCover = url.pathname.match(/^\/v1\/family-covers\/([0-9]{4})$/);
    if (publicFamilyCover && request.method === "GET") {
      const stored = await env.FAMILY_COVERS.getWithMetadata<ArrayBuffer>("family-cover:" + publicFamilyCover[1], "arrayBuffer");
      if (!stored.value) return reply({ error: "Family cover not found." }, 404, h);
      const headers = new Headers(h);
      headers.set("Content-Type", stored.metadata?.contentType || "image/jpeg");
      headers.set("Cache-Control", "public, max-age=3600");
      return new Response(stored.value, { status: 200, headers });
    }
    try {
      const uid = await verify(request, env);

      // Curated room background videos share the existing KV namespace using an isolated key prefix.
      // The 2 MB supplied clip fits within Cloudflare KV's per-value limit.
      if (url.pathname === "/v1/room-backgrounds/purple_animation" && request.method === "POST") {
        const adminUid = "1fLIHgOyAJV6LNbHBXNeVg9JR6v1";
        if (uid !== adminUid) return reply({ error: "Admin access required." }, 403, h);
        const contentType = (request.headers.get("Content-Type") || "").toLowerCase().split(";")[0].trim();
        const declaredLength = Number(request.headers.get("Content-Length") || "0");
        if (contentType !== "video/mp4") return reply({ error: "Upload an MP4 video." }, 415, h);
        if (!Number.isFinite(declaredLength) || declaredLength <= 0 || declaredLength > 10 * 1024 * 1024) {
          return reply({ error: "Room background video must be 10 MB or smaller." }, 413, h);
        }
        const bytes = await request.arrayBuffer();
        if (bytes.byteLength === 0 || bytes.byteLength > 10 * 1024 * 1024) {
          return reply({ error: "Invalid room background video size." }, 413, h);
        }
        await env.FAMILY_COVERS.put("room-background:purple_animation", bytes, {
          metadata: { contentType: "video/mp4", uploadedBy: uid }
        });
        return reply({ ok: true, id: "purple_animation", url: url.origin + "/v1/room-backgrounds/purple_animation" }, 200, h);
      }

      // Family covers use the existing R2 bucket; this path does not depend on DBByte.
      const familyCoverMatch = url.pathname.match(/^\/v1\/family-covers\/([0-9]{4})$/);
      if (familyCoverMatch) {
        const familyId = familyCoverMatch[1];
        const objectKey = "family-covers/" + familyId + "/cover";
        if (request.method === "POST") {
          const contentType = (request.headers.get("Content-Type") || "").toLowerCase().split(";")[0].trim();
          const allowedTypes = new Set(["image/jpeg", "image/png", "image/webp"]);
          const declaredLength = Number(request.headers.get("Content-Length") || "0");
          if (!allowedTypes.has(contentType)) return reply({ error: "Choose a JPG, PNG or WebP image." }, 415, h);
          if (!Number.isFinite(declaredLength) || declaredLength <= 0 || declaredLength > 5 * 1024 * 1024) {
            return reply({ error: "Family cover must be smaller than 5 MB." }, 413, h);
          }
          const firestoreUrl = "https://firestore.googleapis.com/v1/projects/" +
            encodeURIComponent(env.FIREBASE_PROJECT_ID) + "/databases/(default)/documents/families/" +
            encodeURIComponent(familyId);
          const familyResponse = await fetch(firestoreUrl, {
            headers: { Authorization: request.headers.get("Authorization") || "" }
          });
          if (!familyResponse.ok) return reply({ error: "Could not verify Family ownership." }, 403, h);
          const familyDoc = await familyResponse.json() as { fields?: { ownerId?: { stringValue?: string } } };
          if (familyDoc.fields?.ownerId?.stringValue !== uid) return reply({ error: "Only the Family owner can change its cover." }, 403, h);
          const bytes = await request.arrayBuffer();
          if (bytes.byteLength === 0 || bytes.byteLength > 5 * 1024 * 1024) return reply({ error: "Invalid Family cover size." }, 413, h);
          await env.FAMILY_COVERS.put("family-cover:" + familyId, bytes, {
            metadata: { contentType, ownerId: uid }
          });
          return reply({ ok: true, url: url.origin + "/v1/family-covers/" + familyId }, 200, h);
        }
        if (request.method === "GET") {
          const stored = await env.FAMILY_COVERS.getWithMetadata<ArrayBuffer>("family-cover:" + familyId, "arrayBuffer");
          if (!stored.value) return reply({ error: "Family cover not found." }, 404, h);
          const headers = new Headers(h);
          headers.set("Content-Type", stored.metadata?.contentType || "image/jpeg");
          headers.set("Cache-Control", "public, max-age=3600");
          return new Response(stored.value, { status: 200, headers });
        }
        return reply({ error: "Method not allowed." }, 405, h);
      }

      if (!env.MUSIC_BUCKET) return reply({ error: "Free music storage is not configured." }, 503, h);

      // Admin-only purge of legacy uploaded audio files. Never delete unrelated bucket objects.
      if (url.pathname === "/admin/purge-old-music" && request.method === "POST") {
        const purgeAdminUid = "1fLIHgOyAJV6LNbHBXNeVg9JR6v1";
        if (uid !== purgeAdminUid) return reply({ error: "Admin access required." }, 403, h);
        const files = await listFiles(env);
        const isSongFile = (name: string) =>
          /^music_[A-Za-z0-9_-]{1,32}_[A-Fa-f0-9-]{36}_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+\.(mp3|m4a|mp4|aac|ogg|oga|opus|flac|wav)$/i.test(name);
        const songs = files.filter(file => typeof file?.name === "string" && isSongFile(file.name));
        const deleted: string[] = [];
        const failed: { name: string; status: number }[] = [];
        for (const file of songs) {
          const name = file.name as string;
          const ok = await deleteTrack(env, name);
          if (ok) deleted.push(name);
          else failed.push({ name, status: 502 });
        }
        const remaining = (await listFiles(env)).filter(file => typeof file?.name === "string" && isSongFile(file.name));
        return reply({
          ok: failed.length === 0 && remaining.length === 0,
          deletedCount: deleted.length,
          failed,
          remainingCount: remaining.length,
          remainingNames: remaining.slice(0, 50).map(file => file.name)
        }, failed.length === 0 && remaining.length === 0 ? 200 : 502, h);
      }

      if (url.pathname === "/v1/music/room-user-tracks" && request.method === "DELETE") {
        const roomId = url.searchParams.get("roomId") || "";
        if (!/^[A-Za-z0-9_-]{1,128}$/.test(roomId)) return reply({ error: "Invalid room." }, 400, h);
        const firestoreBase = "https://firestore.googleapis.com/v1/projects/" +
          encodeURIComponent(env.FIREBASE_PROJECT_ID) + "/databases/(default)/documents/rooms/" +
          encodeURIComponent(roomId);
        const authHeader = { Authorization: request.headers.get("Authorization") || "" };
        const [sessionResponse, stateResponse] = await Promise.all([
          fetch(firestoreBase + "/room_sessions/" + encodeURIComponent(uid), { headers: authHeader }),
          fetch(firestoreBase + "/music/state", { headers: authHeader })
        ]);
        if (!sessionResponse.ok) return reply({ error: "Only an active room member can clean up their room tracks." }, 403, h);
        if (stateResponse.status === 404) return reply({ ok: true, deleted: [] }, 200, h);
        if (!stateResponse.ok) return reply({ error: "Could not verify this room's music state." }, 403, h);
        const state = await stateResponse.json() as { fields?: {
          trackId?: { stringValue?: string };
          trackAddedByUserId?: { stringValue?: string };
          queueTrackIds?: { arrayValue?: { values?: { stringValue?: string }[] } };
          queueTrackAddedByUserIds?: { mapValue?: { fields?: Record<string, { stringValue?: string }> } };
        } };
        const ownerMap = state.fields?.queueTrackAddedByUserIds?.mapValue?.fields || {};
        const ownedIds = [
          state.fields?.trackAddedByUserId?.stringValue === uid ? state.fields?.trackId?.stringValue || "" : "",
          ...(state.fields?.queueTrackIds?.arrayValue?.values || [])
            .map(v => v.stringValue || "")
            .filter(id => ownerMap[id]?.stringValue === uid)
        ];
        const ids = Array.from(new Set(ownedIds.filter(Boolean)));
        const validTrack = /^music_[A-Za-z0-9_-]{1,32}_[A-Fa-f0-9-]{36}_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+\.(mp3|m4a|mp4|aac|ogg|oga|opus|flac|wav)$/i;
        if (ids.some(id => !validTrack.test(id) || id.includes("..") || id.includes("/"))) {
          return reply({ error: "Room state contains an invalid track reference; nothing was deleted." }, 409, h);
        }
        const deleted: string[] = [];
        for (const id of ids) {
          if (!id.startsWith("music_" + uid.slice(0, 32) + "_")) {
            return reply({ error: "Track ownership does not match the signed-in user." }, 403, h);
          }
          const ok = await deleteTrack(env, id);
          if (!ok) return reply({ error: "Could not delete all of your room tracks.", deleted }, 502, h);
          deleted.push(id);
        }
        return reply({ ok: true, deleted }, 200, h);
      }

      // Public community catalogue. Tracks are visible to every signed-in user.
      if (url.pathname === "/v1/community-music" && request.method === "GET") {
        const query = (url.searchParams.get("q") || "").trim().toLocaleLowerCase();
        const files = await listFiles(env);
        const tracks = files.filter(f => typeof f.name === "string" &&
          /^community_[A-Za-z0-9_-]{1,32}_[A-Fa-f0-9-]{36}_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+\.(mp3|m4a|aac|ogg|oga|opus|flac|wav)$/i.test(f.name))
          .map(f => {
            const parts = f.name.replace(/\.[^.]+$/, "").split("_");
            const extension = f.name.split(".").pop()?.toLowerCase();
            const contributorName = decodeName(parts[3] || "") || "Yuna user";
            const artist = decodeName(parts[4] || "") || "Unknown artist";
            const title = decodeName(parts.slice(5).join("_")) || "Untitled";
            const contentType = extension === "mp3" ? "audio/mpeg" : extension === "m4a" ? "audio/mp4" :
              extension === "aac" ? "audio/aac" : ["ogg", "oga", "opus"].includes(extension || "") ? "audio/ogg" :
              extension === "flac" ? "audio/flac" : "audio/wav";
            return { id: f.name, title, artist, contributorName, size: Number(f.size || 0), contentType, uploadedBy: parts[1] || "" };
          })
          .filter(t => !query || (t.title + " " + t.artist).toLocaleLowerCase().includes(query))
          .slice(0, 250);
        return reply({ tracks }, 200, h);
      }

      if (url.pathname === "/v1/community-music" && request.method === "POST") {
        const incoming = await request.formData();
        const file = incoming.get("file");
        if (!(file instanceof File)) return reply({ error: "Choose an audio file." }, 400, h);
        const extension = (file.name.split(".").pop() || "").toLowerCase();
        const extensionType: Record<string, string> = {
          mp3: "audio/mpeg", m4a: "audio/mp4", aac: "audio/aac",
          ogg: "audio/ogg", oga: "audio/ogg", opus: "audio/ogg",
          flac: "audio/flac", wav: "audio/wav"
        };
        const type = extensionType[extension];
        const reportedType = (file.type || "").toLowerCase().split(";")[0].trim();
        if (!type || (reportedType && reportedType !== "application/octet-stream" &&
            reportedType !== type && !(type === "audio/ogg" && reportedType === "application/ogg"))) {
          return reply({ error: "Only MP3, M4A, AAC, OGG, WAV and FLAC audio files are supported." }, 415, h);
        }
        const maxUpload = Number(env.MAX_UPLOAD_BYTES || DEFAULT_MAX_UPLOAD);
        if (file.size <= 0 || file.size > maxUpload) return reply({ error: "Maximum upload size is 15 MB." }, 413, h);
        const title = String(incoming.get("title") || file.name).trim().slice(0, 120) || "Untitled";
        const artist = String(incoming.get("artist") || "Unknown artist").trim().slice(0, 80) || "Unknown artist";
        const userResponse = await fetch("https://firestore.googleapis.com/v1/projects/" +
          encodeURIComponent(env.FIREBASE_PROJECT_ID) + "/databases/(default)/documents/users/" + encodeURIComponent(uid), {
            headers: { Authorization: request.headers.get("Authorization") || "" }
          });
        const userDocument = userResponse.ok ? await userResponse.json() as { fields?: Record<string, { stringValue?: string }> } : {};
        const userFields = userDocument.fields || {};
        const contributorName = (userFields.displayName?.stringValue || userFields.name?.stringValue ||
          userFields.username?.stringValue || "Yuna user").trim().slice(0, 80) || "Yuna user";
        const storedName = "community_" + uid.slice(0, 32) + "_" + crypto.randomUUID() + "_" +
          encodeName(contributorName) + "_" + encodeName(artist) + "_" + encodeName(title) + "." + extension;
        const files = await listFiles(env);
        const used = files.reduce((sum, item) => sum + Number(item.size || 0), 0);
        if (used + file.size > Number(env.MAX_STORAGE_BYTES || 9000000000)) {
          return reply({ error: "Free music storage limit reached. Remove an older track before uploading." }, 507, h);
        }
        await storeTrack(env, file, storedName, type, { title, artist, contributorName, uploadedBy: uid, visibility: "community" });
        return reply({ id: storedName, title, artist, contributorName, size: file.size, contentType: type, uploadedBy: uid }, 201, h);
      }

      if (url.pathname === "/v1/music" && request.method === "GET") {
        const files = await listFiles(env);
        // The library endpoint is private: only return tracks owned by this signed-in user.
        // Room playback can still request a known track ID through the authenticated stream endpoint.
        const ownerPrefix = "music_" + uid.slice(0, 32) + "_";
        const tracks = files.filter(f => typeof f.name === "string" && f.name.startsWith(ownerPrefix))
          .map(f => {
            const parts = f.name.replace(/\.[^.]+$/, "").split("_");
            const extension = f.name.split(".").pop()?.toLowerCase();
            const title = decodeName(parts.slice(4).join("_")) || "Untitled";
            const artist = decodeName(parts[3] || "") || "Unknown artist";
            const contentType = extension === "mp3" ? "audio/mpeg" : extension === "m4a" ? "audio/mp4" :
              extension === "aac" ? "audio/aac" : ["ogg", "oga", "opus"].includes(extension || "") ? "audio/ogg" :
              extension === "flac" ? "audio/flac" : extension === "mp4" ? "audio/mp4" : "audio/wav";
            return { id: f.name, title, artist, size: Number(f.size || 0), contentType, uploadedBy: parts[1] || "" };
          });
        return reply({ tracks, truncated: false }, 200, h);
      }

      if (url.pathname === "/v1/music" && request.method === "POST") {
        const incoming = await request.formData();
        const file = incoming.get("file");
        if (!(file instanceof File)) return reply({ error: "Choose an audio file." }, 400, h);
        const reportedType = (file.type || "").toLowerCase().split(";")[0].trim();
        const extension = (file.name.split(".").pop() || "").toLowerCase();
        const extensionType = extension === "mp3" ? "audio/mpeg" :
          extension === "m4a" || extension === "mp4" ? "audio/mp4" :
          extension === "aac" ? "audio/aac" :
          ["ogg", "oga", "opus"].includes(extension) ? "audio/ogg" :
          extension === "flac" ? "audio/flac" : extension === "wav" ? "audio/wav" : "";
        const aliases: Record<string, string> = {
          "video/mp4": "audio/mp4", "application/mp4": "audio/mp4", "audio/mp3": "audio/mpeg", "audio/x-mp3": "audio/mpeg",
          "audio/m4a": "audio/mp4", "audio/x-m4a": "audio/mp4",
          "audio/x-wav": "audio/wav", "audio/wave": "audio/wav", "audio/vnd.wave": "audio/wav",
          "audio/x-flac": "audio/flac", "audio/x-aac": "audio/aac",
          "application/ogg": "audio/ogg", "audio/opus": "audio/ogg", "audio/x-opus+ogg": "audio/ogg"
        };
        const type = aliases[reportedType] || (reportedType === "application/octet-stream" || !reportedType
          ? extensionType : reportedType);
        if ((reportedType !== "" && !TYPES.has(reportedType)) || !["audio/mpeg","audio/mp4","audio/aac","audio/ogg","audio/wav","audio/flac"].includes(type)) {
          return reply({ error: "Unsupported audio format. Choose MP3, M4A, AAC, OGG, WAV or FLAC." }, 415, h);
        }
        const maxUpload = Number(env.MAX_UPLOAD_BYTES || DEFAULT_MAX_UPLOAD);
        if (file.size <= 0 || file.size > maxUpload) return reply({ error: "Maximum upload size is 15 MB." }, 413, h);
        const files = await listFiles(env);
        const used = files.reduce((sum, f) => sum + Number(f.size || 0), 0);
        if (used + file.size > Number(env.MAX_STORAGE_BYTES || DEFAULT_MAX_STORAGE)) {
          return reply({ error: "Music storage is full. Remove a track before uploading." }, 507, h);
        }
        const ext = type === "audio/mpeg" ? "mp3" : type === "audio/mp4" ? (extension === "mp4" ? "mp4" : "m4a") :
          type === "audio/aac" ? "aac" : type === "audio/ogg" ? (["oga","opus"].includes(extension) ? extension : "ogg") :
          type === "audio/flac" ? "flac" : "wav";
        const title = String(incoming.get("title") || file.name).trim().slice(0, 120) || "Untitled";
        const artist = String(incoming.get("artist") || "Unknown artist").trim().slice(0, 80) || "Unknown artist";
        const storedName = "music_" + uid.slice(0, 32) + "_" + crypto.randomUUID() + "_" + encodeName(artist) + "_" + encodeName(title) + "." + ext;
        await storeTrack(env, file, storedName, type, { title, artist, uploadedBy: uid, visibility: "private" });
        return reply({ id: storedName, title, artist, size: file.size, contentType: type, uploadedBy: uid }, 201, h);
      }

      if (url.pathname.startsWith("/v1/music/") && request.method === "GET") {
        const requestedName = decodeURIComponent(url.pathname.slice("/v1/music/".length));
        const isCommunityTrack = /^community_[A-Za-z0-9_-]{1,32}_[A-Fa-f0-9-]{36}_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+\.(mp3|m4a|aac|ogg|oga|opus|flac|wav)$/i.test(requestedName);
        if (isCommunityTrack) {
          const roomId = url.searchParams.get("roomId") || "";
          if (!/^[A-Za-z0-9_-]{1,128}$/.test(roomId)) return reply({ error: "Join the room to listen to its music." }, 403, h);
          const firestoreBase = "https://firestore.googleapis.com/v1/projects/" +
            encodeURIComponent(env.FIREBASE_PROJECT_ID) + "/databases/(default)/documents/rooms/" + encodeURIComponent(roomId);
          const authHeader = { Authorization: request.headers.get("Authorization") || "" };
          const [sessionResponse, stateResponse] = await Promise.all([
            fetch(firestoreBase + "/room_sessions/" + encodeURIComponent(uid), { headers: authHeader }),
            fetch(firestoreBase + "/music/state", { headers: authHeader })
          ]);
          if (!sessionResponse.ok || !stateResponse.ok) return reply({ error: "You must be an active member of this room to hear its music." }, 403, h);
          const roomState = await stateResponse.json() as { fields?: { trackId?: { stringValue?: string }; status?: { stringValue?: string } } };
          if (roomState.fields?.trackId?.stringValue !== requestedName || !["PLAYING", "PAUSED"].includes(roomState.fields?.status?.stringValue || "")) {
            return reply({ error: "This track is not currently playing in this room." }, 403, h);
          }
          return await streamTrack(env, requestedName, request, h);
        }
        const name = decodeURIComponent(url.pathname.slice("/v1/music/".length));
        if (!/^music_[A-Za-z0-9_-]{1,32}_[A-Fa-f0-9-]{36}_[A-Za-z0-9._-]+_[A-Za-z0-9._-]+\.(mp3|m4a|mp4|aac|ogg|oga|opus|flac|wav)$/i.test(name) || name.includes("..")) return reply({ error: "Invalid track." }, 400, h);
        // A private library track is streamable only while it is the active track
        // in a room where this exact Firebase user has an active room session.
        const roomId = url.searchParams.get("roomId") || "";
        if (!/^[A-Za-z0-9_-]{1,128}$/.test(roomId)) return reply({ error: "Join the room to listen to its music." }, 403, h);
        const firestoreBase = "https://firestore.googleapis.com/v1/projects/" +
          encodeURIComponent(env.FIREBASE_PROJECT_ID) + "/databases/(default)/documents/rooms/" +
          encodeURIComponent(roomId);
        const authHeader = { Authorization: request.headers.get("Authorization") || "" };
        const [sessionResponse, stateResponse] = await Promise.all([
          fetch(firestoreBase + "/room_sessions/" + encodeURIComponent(uid), { headers: authHeader }),
          fetch(firestoreBase + "/music/state", { headers: authHeader })
        ]);
        if (!sessionResponse.ok || !stateResponse.ok) return reply({ error: "You must be an active member of this room to hear its music." }, 403, h);
        const roomState = await stateResponse.json() as { fields?: { trackId?: { stringValue?: string }; status?: { stringValue?: string } } };
        if (roomState.fields?.trackId?.stringValue !== name ||
            !["PLAYING", "PAUSED"].includes(roomState.fields?.status?.stringValue || "")) {
          return reply({ error: "This track is not currently playing in this room." }, 403, h);
        }
        return await streamTrack(env, name, request, h);
      }

      if (url.pathname.startsWith("/v1/music/") && request.method === "DELETE") {
        const name = decodeURIComponent(url.pathname.slice("/v1/music/".length));
        if (!name.startsWith("music_" + uid.slice(0, 32) + "_") || name.includes("..") || name.includes("/")) {
          return reply({ error: "Only the uploader can remove this track." }, 403, h);
        }
        const deleted = await deleteTrack(env, name);
        return reply(deleted ? { ok: true } : { error: "Delete failed." }, deleted ? 200 : 502, h);
      }
      return reply({ error: "Not found." }, 404, h);
    } catch (e) {
      const message = e instanceof Error ? e.message : "Request failed.";
      const authError = message.toLowerCase().includes("sign-in") || message.toLowerCase().includes("token") || message.toLowerCase().includes("key");
      return reply({ error: message }, authError ? 401 : 500, h);
    }
  }
} satisfies ExportedHandler<Env>;
