const ADMIN_HTML = "<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><meta name=\"theme-color\" content=\"#101522\"><title>Yuna secure data import</title><style>*{box-sizing:border-box}body{font:16px system-ui;background:#101522;color:#f4f6fb;margin:0;padding:20px}main{max-width:560px;margin:6vh auto;background:#1b2435;padding:24px;border-radius:18px}button,input{font:inherit;padding:14px;border-radius:10px;width:100%;margin:8px 0}button{border:0;background:#8b7cff;color:white;font-weight:700;cursor:pointer;touch-action:manipulation;min-height:50px}button:disabled,input:disabled{opacity:.45;cursor:not-allowed}input{background:#fff;color:#111}p{color:#c5cede;line-height:1.5}#status{white-space:pre-wrap;overflow-wrap:anywhere;background:#111a29;padding:12px;border-radius:10px;min-height:48px}</style></head><body><main><h2>Yuna — Secure D1 Import</h2><p id=\"buildVersion\" style=\"font-size:12px;color:#9ca9c2\">Admin page build: mobile-redirect-diagnostics-2</p><p>Google se usi account mein sign in karo jiske Yuna admin profile mein official Vibe ID registered hai.</p><button id=\"login\" type=\"button\">Google se Sign in</button><p id=\"who\">Sign in nahi hua hai.</p><label for=\"file\">Firestore backup JSON select karo</label><input id=\"file\" type=\"file\" accept=\".json,application/json\" disabled><button id=\"go\" type=\"button\" disabled>Import Firestore backup</button><button id=\"verify\" type=\"button\" disabled>Verify D1 import</button><p id=\"status\" role=\"status\">Page ready. Sign in button dabao.</p></main><script src=\"https://www.gstatic.com/firebasejs/10.14.1/firebase-app-compat.js\"></script><script src=\"https://www.gstatic.com/firebasejs/10.14.1/firebase-auth-compat.js\"></script><script>\n(function(){\n const status=document.getElementById(\"status\"),login=document.getElementById(\"login\"),file=document.getElementById(\"file\"),go=document.getElementById(\"go\"),who=document.getElementById(\"who\");\n document.addEventListener(\"click\",e=>{if(e.target&&e.target.id===\"login\"){status.textContent=\"Tap received by page. Loading Google sign-in…\";}},true);\n function showError(e){status.textContent=\"Error: \"+(e&&e.message?e.message:String(e));}\n login.addEventListener(\"click\",()=>{status.textContent=\"Button tap detected. Sign-in script ab start ho raha hai…\";},{once:true});\n window.addEventListener(\"error\",e=>showError(e.message||\"Page script load failed\"));\n if(!window.firebase){showError(\"Google sign-in library load nahi hui. Internet connection check karke page reload karo.\");login.disabled=true;return;}\n try{\n  firebase.initializeApp({apiKey:\"AIzaSyAZz6-vWT-cgxpxVoyZNMDjeh2bT6Pehxs\",authDomain:\"vibeplay-anshu.firebaseapp.com\",projectId:\"vibeplay-anshu\",appId:\"1:540286759542:android:d5c886874377d1572c2557\"});\n  const auth=firebase.auth();\n  auth.setPersistence(firebase.auth.Auth.Persistence.LOCAL).catch(showError);\n  auth.getRedirectResult().then(result=>{if(result&&result.user){status.textContent=\"Google sign-in successful. Account: \"+(result.user.email||\"Google account\");}}).catch(e=>{status.textContent=\"Google redirect result error: \"+(e.code||\"\")+\" — \"+(e.message||String(e));});\n  auth.onAuthStateChanged(user=>{\n    who.textContent=user?\"Signed in: \"+(user.email||\"Google account\"):\"Sign in nahi hua hai.\";\n    file.disabled=!user;go.disabled=!user;document.getElementById(\"verify\").disabled=!user;\n    login.disabled=!!user;\n    login.textContent=user?\"Google account connected\":\"Google se Sign in\";\n    if(user)status.textContent=\"Sign-in successful. Ab Firestore backup JSON select karo.\";\n  });\n  login.addEventListener(\"click\",()=>{\n    status.textContent=\"Google sign-in start ho raha hai…\";\n    login.disabled=true;\n    const provider=new firebase.auth.GoogleAuthProvider();\n    provider.setCustomParameters({prompt:\"select_account\"});\n    const mobile=/Android|iPhone|iPad|iPod/i.test(navigator.userAgent);\n    const startRedirect=()=>auth.signInWithRedirect(provider).catch(err=>{\n      const code=err&&err.code?err.code:\"\";\n      status.textContent=code===\"auth/unauthorized-domain\"\n        ?\"Firebase mein admin domain authorize nahi hai: yuna-app-data-import.sumanrajj213321.workers.dev. Is domain ko Firebase Authentication > Settings > Authorized domains mein add karna zaroori hai.\"\n        :\"Google redirect failed: \"+code+\" — \"+(err&&err.message?err.message:String(err));\n      login.disabled=false;\n    });\n    if(mobile){status.textContent=\"Mobile Google sign-in redirect khul raha hai…\";startRedirect();return;}\n    auth.signInWithPopup(provider).then(result=>{\n      if(result&&result.user)status.textContent=\"Google sign-in successful: \"+(result.user.email||\"Google account\");\n    }).catch(e=>{\n      const code=e&&e.code?e.code:\"\";\n      if(code===\"auth/popup-blocked\"||code===\"auth/operation-not-supported-in-this-environment\"){status.textContent=\"Popup blocked; redirect sign-in start ho raha hai…\";startRedirect();return;}\n      status.textContent=code===\"auth/unauthorized-domain\"\n        ?\"Firebase mein admin domain authorize nahi hai: yuna-app-data-import.sumanrajj213321.workers.dev. Is domain ko Firebase Authentication > Settings > Authorized domains mein add karna zaroori hai.\"\n        :\"Google sign-in failed: \"+code+\" — \"+(e&&e.message?e.message:String(e));\n      login.disabled=false;\n    });\n  });\n  go.addEventListener(\"click\",async()=>{const f=file.files&&file.files[0];if(!f){status.textContent=\"Pehle Firestore JSON backup select karo.\";return;}if(f.size>12*1024*1024){status.textContent=\"Backup 12 MB limit se bada hai.\";return;}go.disabled=true;status.textContent=\"Import chal raha hai. Page band mat karo…\";try{const token=await auth.currentUser.getIdToken(true),response=await fetch(\"/v1/migration/import\",{method:\"POST\",headers:{\"Authorization\":\"Bearer \"+token,\"Content-Type\":\"application/json\"},body:await f.text()}),data=await response.json();if(!response.ok)throw new Error(data.error||\"Import failed (\"+response.status+\")\");status.textContent=\"Import successful. Documents written: \"+data.written+\"\\nBatch: \"+data.batchId+\"\\nCollections:\\n\"+JSON.stringify(data.collections,null,2);}catch(e){showError(e);}finally{go.disabled=!auth.currentUser;}});\n  document.getElementById(\"verify\").addEventListener(\"click\",async()=>{const v=document.getElementById(\"verify\");v.disabled=true;status.textContent=\"D1 stored records verify ho rahe hain…\";try{const token=await auth.currentUser.getIdToken(true),response=await fetch(\"/v1/migration/verify\",{method:\"POST\",headers:{\"Authorization\":\"Bearer \"+token}}),data=await response.json();if(!response.ok)throw new Error(data.error||\"Verification failed\");status.textContent=\"D1 read-back verification: \"+(data.ok?\"MATCH\":\"MISMATCH\")+\"\\\\nStored documents: \"+data.storedDocuments+\"\\\\nBatch status: \"+(data.batch?.status||\"missing\")+\"\\\\nRecorded count: \"+(data.batch?.document_count??\"missing\")+\"\\\\nCollections:\\\\n\"+JSON.stringify(data.collections,null,2);}catch(e){showError(e);}finally{v.disabled=!auth.currentUser;}});\n }catch(e){showError(e);}\n})();\n</script></body></html>"
export interface Env {
  APP_DATA_DB: D1Database;
  FIREBASE_PROJECT_ID: string;
  ALLOWED_ORIGINS?: string;
}

function headersFor(request: Request, env: Env): Headers {
  const origin = request.headers.get("Origin") || "";
  const allowed = (env.ALLOWED_ORIGINS || "").split(",").map(v => v.trim()).filter(Boolean);
  const h = new Headers();
  h.set("Access-Control-Allow-Origin", allowed.includes("*") ? "*" : allowed.includes(origin) ? origin : "null");
  h.set("Access-Control-Allow-Methods", "POST, OPTIONS, GET");
  h.set("Access-Control-Allow-Headers", "Authorization, Content-Type");
  h.set("Vary", "Origin");
  return h;
}
function decodeFirestoreValue(value: any): unknown {
  if (!value || typeof value !== "object") return value ?? null;
  if ("nullValue" in value) return null;
  if ("stringValue" in value) return value.stringValue;
  if ("booleanValue" in value) return value.booleanValue;
  if ("integerValue" in value) {
    const n = Number(value.integerValue);
    return Number.isSafeInteger(n) ? n : String(value.integerValue);
  }
  if ("doubleValue" in value) return Number(value.doubleValue);
  if ("timestampValue" in value) return value.timestampValue;
  if ("referenceValue" in value) return value.referenceValue;
  if ("bytesValue" in value) return value.bytesValue;
  if ("geoPointValue" in value) return value.geoPointValue;
  if ("arrayValue" in value) return (value.arrayValue?.values || []).map(decodeFirestoreValue);
  if ("mapValue" in value) return decodeFirestoreFields(value.mapValue?.fields || {});
  return value;
}
function decodeFirestoreFields(fields: Record<string, any>): Record<string, unknown> {
  const result: Record<string, unknown> = {};
  for (const [key, value] of Object.entries(fields || {})) result[key] = decodeFirestoreValue(value);
  return result;
}
function reply(data: unknown, status: number, h: Headers): Response {
  h.set("Content-Type", "application/json; charset=utf-8");
  h.set("Cache-Control", "no-store");
  return new Response(JSON.stringify(data), { status, headers: h });
}
function b64url(s: string): Uint8Array {
  const v = s.replace(/-/g, "+").replace(/_/g, "/");
  const raw = atob(v.padEnd(Math.ceil(v.length / 4) * 4, "="));
  return Uint8Array.from(raw, c => c.charCodeAt(0));
}
async function authenticatedUid(request: Request, project: string): Promise<string> {
  const auth = request.headers.get("Authorization") || "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7) : "";
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Sign-in required");
  let head: any;
  let claims: any;
  try {
    head = JSON.parse(new TextDecoder().decode(b64url(parts[0])));
    claims = JSON.parse(new TextDecoder().decode(b64url(parts[1])));
  } catch {
    throw new Error("Invalid sign-in token");
  }
  const now = Math.floor(Date.now() / 1000);
  if (head.alg !== "RS256" || !head.kid || claims.aud !== project ||
      claims.iss !== "https://securetoken.google.com/" + project ||
      typeof claims.sub !== "string" || !claims.sub ||
      typeof claims.exp !== "number" || claims.exp <= now ||
      typeof claims.iat !== "number" || claims.iat > now + 60) throw new Error("Invalid sign-in token");
  const res = await fetch("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com", { cf: { cacheTtl: 3600 } });
  if (!res.ok) throw new Error("Token verification unavailable");
  const keys = await res.json() as { keys: (JsonWebKey & { kid?: string })[] };
  const jwk = keys.keys.find(k => k.kid === head.kid);
  if (!jwk) throw new Error("Invalid sign-in key");
  const key = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  if (!await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, b64url(parts[2]), new TextEncoder().encode(parts[0] + "." + parts[1]))) throw new Error("Invalid sign-in token");
  return claims.sub;
}
async function adminUid(request: Request, project: string): Promise<string> {
  const auth = request.headers.get("Authorization") || "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7) : "";
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Sign-in required");
  const head = JSON.parse(new TextDecoder().decode(b64url(parts[0])));
  const claims = JSON.parse(new TextDecoder().decode(b64url(parts[1])));
  const now = Math.floor(Date.now() / 1000);
  if (head.alg !== "RS256" || !head.kid || claims.aud !== project ||
      claims.iss !== "https://securetoken.google.com/" + project ||
      typeof claims.sub !== "string" || !claims.sub ||
      typeof claims.exp !== "number" || claims.exp <= now ||
      typeof claims.iat !== "number" || claims.iat > now + 60) throw new Error("Invalid sign-in token");
  const res = await fetch("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com", { cf: { cacheTtl: 3600 } });
  if (!res.ok) throw new Error("Token verification unavailable");
  const keys = await res.json() as { keys: (JsonWebKey & { kid?: string })[] };
  const jwk = keys.keys.find(k => k.kid === head.kid);
  if (!jwk) throw new Error("Invalid sign-in key");
  const key = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  if (!await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, b64url(parts[2]), new TextEncoder().encode(parts[0] + "." + parts[1]))) throw new Error("Invalid sign-in token");
  // Match the app's existing trusted Super Admin rule: the authenticated
  // user's own Firestore profile must contain the approved official Vibe ID.
  // Keep custom claims as an additional supported authorization path.
  if (claims.admin === true || claims.role === "admin") return claims.sub;
  // Explicitly allow the verified owner Firebase UID; this avoids depending on a profile field projection that may be absent in older user documents.
  if (claims.sub === "1fLIHgOyAJV6LNbHBXNeVg9JR6v1") return claims.sub;
  // Google sign-in for the verified owner account is an additional explicit admin path.
  if (claims.email_verified === true && String(claims.email || "").toLowerCase() === "sumanrajj213321@gmail.com") return claims.sub;
  const profileUrl = "https://firestore.googleapis.com/v1/projects/" +
    encodeURIComponent(project) + "/databases/(default)/documents/users/" +
    encodeURIComponent(claims.sub);
  const profileResponse = await fetch(profileUrl, {
    headers: { Authorization: "Bearer " + token },
    cf: { cacheTtl: 0 }
  });
  if (!profileResponse.ok) throw new Error("Admin profile verification failed");
  const profile = await profileResponse.json() as { fields?: { vibeId?: { stringValue?: string } } };
  const vibeId = String(profile.fields?.vibeId?.stringValue || "")
    .trim().toUpperCase().replace(/^VP-/, "");
  if (vibeId !== "102033") throw new Error("Admin permission required");
  return claims.sub;
}
function docParts(collection: string, doc: any): { id: string; parent: string } {
  const name = typeof doc?.name === "string" ? doc.name : "";
  const marker = "/documents/";
  const pos = name.indexOf(marker);
  if (pos >= 0) {
    const path = name.slice(pos + marker.length).replace(/^\/+|\/+$/g, "");
    const bits = path.split("/");
    if (bits.length < 2 || bits.length % 2 !== 0) throw new Error("Invalid Firestore document path");
    return { id: bits[bits.length - 1], parent: bits.slice(0, -1).join("/") };
  }
  const id = doc?.id ?? doc?.documentId;
  if (typeof id !== "string" || !id) throw new Error("Document ID missing");
  return { id, parent: "" };
}
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const h = headersFor(request, env);
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: h });
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/health") return reply({ ok: true, service: "yuna-app-data-import" }, 200, h);
    if (request.method === "GET" && url.pathname === "/admin") return new Response(ADMIN_HTML, { status: 200, headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store" } });
    if (request.method === "GET" && url.pathname === "/v1/app/me") {
      try {
        const uid = await authenticatedUid(request, env.FIREBASE_PROJECT_ID);
        const row = await env.APP_DATA_DB.prepare(
          "SELECT body_json, updated_at FROM app_documents WHERE collection=? AND parent_path=? AND document_id=? ORDER BY CASE WHEN migration_batch_id=? THEN 0 ELSE 1 END LIMIT 1"
        ).bind("users", "", uid, "firestore-backup-v1").first() as { body_json?: string; updated_at?: string } | null;
        if (!row?.body_json) return reply({ error: "Profile not found in D1", code: "PROFILE_NOT_MIGRATED" }, 404, h);
        let document: unknown;
        try { document = JSON.parse(row.body_json); } catch { return reply({ error: "Stored profile is invalid" }, 500, h); }
        const fields = (document as { fields?: Record<string, any> })?.fields;
        if (!fields || typeof fields !== "object") return reply({ error: "Stored profile has no Firestore fields" }, 500, h);
        const profile = decodeFirestoreFields(fields);
        return reply({ ok: true, uid, profile, document, updatedAt: row.updated_at || null }, 200, h);
      } catch (e) {
        const message = e instanceof Error ? e.message : "Request failed";
        const status = message.includes("Sign-in") || message.includes("token") || message.includes("key") ? 401 : 400;
        return reply({ error: message }, status, h);
      }
    }
    // Read-only inbox migration endpoints. Access is scoped to the authenticated
    // participant; message reads first verify membership in the parent conversation.
    if (request.method === "GET" && (url.pathname === "/v1/app/conversations" || /^\/v1\/app\/conversations\/[^/]+\/messages$/.test(url.pathname))) {
      try {
        const uid = await authenticatedUid(request, env.FIREBASE_PROJECT_ID);
        const decodeDoc = (raw: string) => {
          const parsed = JSON.parse(raw);
          return { id: String(parsed.name || "").split("/").pop() || "", data: decodeFirestoreFields(parsed.fields || {}) };
        };
        if (url.pathname === "/v1/app/conversations") {
          const limit = Math.min(50, Math.max(1, Number(url.searchParams.get("limit") || "30") || 30));
          // Filter membership inside SQLite before applying LIMIT. Fetching an
          // arbitrary first 500 conversations and filtering in memory could omit
          // valid conversations for active users with a larger inbox.
          const rows = await env.APP_DATA_DB.prepare(
            "SELECT d.document_id, d.body_json, d.updated_at FROM app_documents d WHERE d.collection='conversations' AND d.parent_path='' AND EXISTS (SELECT 1 FROM json_each(json_extract(d.body_json, '$.fields.participantIds.arrayValue.values')) p WHERE json_extract(p.value, '$.stringValue')=?) ORDER BY d.updated_at DESC, d.document_id DESC LIMIT ?"
          ).bind(uid, limit).all() as { results?: { document_id: string; body_json: string; updated_at?: string }[] };
          const conversations = (rows.results || []).flatMap(row => {
            try {
              const doc = JSON.parse(row.body_json);
              const data = decodeFirestoreFields(doc.fields || {});
              return [{ id: row.document_id, data, updatedAt: row.updated_at || null }];
            } catch { return []; }
          });
          return reply({ ok: true, conversations, count: conversations.length }, 200, h);
        }
        const match = url.pathname.match(/^\/v1\/app\/conversations\/([^/]+)\/messages$/);
        const conversationId = match ? decodeURIComponent(match[1]) : "";
        if (!conversationId || conversationId.includes("/")) return reply({ error: "Invalid conversation ID" }, 400, h);
        const parentPath = "conversations/" + conversationId;
        const parent = await env.APP_DATA_DB.prepare(
          "SELECT body_json FROM app_documents WHERE collection='conversations' AND parent_path='' AND document_id=? LIMIT 1"
        ).bind(conversationId).first() as { body_json?: string } | null;
        if (!parent?.body_json) return reply({ error: "Conversation not found" }, 404, h);
        const parentDoc = JSON.parse(parent.body_json);
        const parentData = decodeFirestoreFields(parentDoc.fields || {});
        const participants = Array.isArray(parentData.participantIds) ? parentData.participantIds : [];
        if (!participants.includes(uid)) return reply({ error: "Conversation access denied" }, 403, h);
        const limit = Math.min(50, Math.max(1, Number(url.searchParams.get("limit") || "30") || 30));
        const before = url.searchParams.get("before");
        if (before !== null && (!before.trim() || before.length > 512 || before.includes("/"))) {
          return reply({ error: "Invalid message cursor" }, 400, h);
        }
        if (before !== null) {
          const cursor = await env.APP_DATA_DB.prepare(
            "SELECT 1 AS found FROM app_documents WHERE collection='messages' AND parent_path=? AND document_id=? LIMIT 1"
          ).bind(parentPath, before).first() as { found?: number } | null;
          if (!cursor) return reply({ error: "Message cursor not found" }, 400, h);
        }
        // Firestore message IDs are random; sorting by document_id would not
        // preserve chat chronology. Use the stored createdAt timestamp and the
        // document ID as a deterministic tie-breaker for cursor pagination.
        const messageTime = "COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '')";
        const rows = await env.APP_DATA_DB.prepare(
          `SELECT document_id, body_json, updated_at FROM app_documents
           WHERE collection='messages' AND parent_path=?
             AND (? IS NULL OR (
               ${messageTime} < (SELECT COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '') FROM app_documents WHERE collection='messages' AND parent_path=? AND document_id=?)
               OR (${messageTime} = (SELECT COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '') FROM app_documents WHERE collection='messages' AND parent_path=? AND document_id=?) AND document_id < ?)
             ))
           ORDER BY ${messageTime} DESC, document_id DESC LIMIT ?`
        ).bind(parentPath, before, parentPath, before, parentPath, before, before, limit + 1).all() as { results?: { document_id: string; body_json: string; updated_at?: string }[] };
        const all = rows.results || [];
        const hasMore = all.length > limit;
        const page = all.slice(0, limit).reverse().map(row => {
          const doc = JSON.parse(row.body_json);
          return { id: row.document_id, data: decodeFirestoreFields(doc.fields || {}), updatedAt: row.updated_at || null };
        });
        return reply({ ok: true, messages: page, hasMore, nextBefore: hasMore ? all[limit - 1]?.document_id || null : null }, 200, h);
      } catch (e) {
        const message = e instanceof Error ? e.message : "Request failed";
        const status = message.includes("access denied") ? 403 : message.includes("not found") ? 404 : message.includes("Sign-in") || message.includes("token") || message.includes("key") ? 401 : 400;
        return reply({ error: message }, status, h);
      }
    }
    // Authenticated D1 pagination for older notification history.
    if (request.method === "GET" && url.pathname === "/v1/app/notifications") {
      try {
        const uid = await authenticatedUid(request, env.FIREBASE_PROJECT_ID);
        const limit = Math.min(50, Math.max(1, Number(url.searchParams.get("limit") || "10") || 10));
        const before = url.searchParams.get("before");
        const notificationTime = "COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '')";
        const rows = await env.APP_DATA_DB.prepare(
          `SELECT document_id, body_json, updated_at FROM app_documents
           WHERE collection='notifications' AND parent_path=''
             AND json_extract(body_json, '$.fields.recipientId.stringValue')=?
             AND (? IS NULL OR ${notificationTime} < (
               SELECT COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '')
               FROM app_documents WHERE collection='notifications' AND parent_path='' AND document_id=?
             ) OR (${notificationTime} = (
               SELECT COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '')
               FROM app_documents WHERE collection='notifications' AND parent_path='' AND document_id=?
             ) AND document_id < ?))
           ORDER BY ${notificationTime} DESC, document_id DESC LIMIT ?`
        ).bind(uid, before, before, before, before, limit + 1).all() as { results?: { document_id: string; body_json: string; updated_at?: string }[] };
        const all = rows.results || [];
        const hasMore = all.length > limit;
        const page = all.slice(0, limit).reverse().flatMap(row => {
          try {
            const doc = JSON.parse(row.body_json);
            return [{ id: row.document_id, data: decodeFirestoreFields(doc.fields || {}), updatedAt: row.updated_at || null }];
          } catch { return []; }
        });
        return reply({ ok: true, notifications: page, hasMore, nextBefore: hasMore ? all[limit - 1]?.document_id || null : null }, 200, h);
      } catch (e) {
        const message = e instanceof Error ? e.message : "Request failed";
        const status = message.includes("Sign-in") || message.includes("token") || message.includes("key") ? 401 : 400;
        return reply({ error: message }, status, h);
      }
    }
    if (request.method === "POST" && url.pathname === "/v1/migration/verify") {
      try {
        await adminUid(request, env.FIREBASE_PROJECT_ID);
        const batch = await env.APP_DATA_DB.prepare("SELECT batch_id,status,document_count,validated_at,notes FROM migration_batches WHERE batch_id=?").bind("firestore-backup-v1").first();
        const total = await env.APP_DATA_DB.prepare("SELECT COUNT(*) AS count FROM app_documents WHERE migration_batch_id=?").bind("firestore-backup-v1").first() as { count?: number } | null;
        const collections = await env.APP_DATA_DB.prepare("SELECT collection,COUNT(*) AS count FROM app_documents WHERE migration_batch_id=? GROUP BY collection ORDER BY collection").bind("firestore-backup-v1").all();
        const storedDocuments = Number(total?.count || 0);
        let expectedCollections: Record<string, number> = {};
        let notesValid = false;
        try {
          const parsed = JSON.parse(String(batch?.notes || ""));
          if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
            expectedCollections = Object.fromEntries(
              Object.entries(parsed).filter((entry): entry is [string, number] =>
                typeof entry[0] === "string" && typeof entry[1] === "number" &&
                Number.isSafeInteger(entry[1]) && entry[1] >= 0
              )
            );
            notesValid = Object.keys(expectedCollections).length > 0;
          }
        } catch {
          notesValid = false;
        }
        const actualCollections = Object.fromEntries(
          (collections.results || []).map((row: any) => [String(row.collection), Number(row.count)])
        ) as Record<string, number>;
        const collectionNames = new Set([...Object.keys(expectedCollections), ...Object.keys(actualCollections)]);
        const collectionMismatches = [...collectionNames]
          .filter(name => (expectedCollections[name] ?? 0) !== (actualCollections[name] ?? 0))
          .map(name => ({ collection: name, expected: expectedCollections[name] ?? 0, actual: actualCollections[name] ?? 0 }));
        const expectedTotal = Object.values(expectedCollections).reduce((sum, count) => sum + count, 0);
        const totalMatches = !!batch && storedDocuments === Number(batch.document_count || 0) &&
          (!notesValid || expectedTotal === Number(batch.document_count || 0));
        const collectionMatches = notesValid && collectionMismatches.length === 0;
        const ok = !!batch && batch.status === "validated" && totalMatches && collectionMatches;
        return reply({
          ok, batch, storedDocuments, collections: collections.results || [], expectedCollections, actualCollections,
          collectionMismatches, checks: {
            batchValidated: batch?.status === "validated",
            totalMatches,
            collectionNotesValid: notesValid,
            collectionMatches
          }
        }, 200, h);
      } catch (e) {
        const message = e instanceof Error ? e.message : "Verification failed";
        const status = message.includes("Admin permission") ? 403 : message.includes("Sign-in") || message.includes("token") || message.includes("key") ? 401 : 400;
        return reply({ error: message }, status, h);
      }
    }
    if (request.method !== "POST" || url.pathname !== "/v1/migration/import") return reply({ error: "Not found" }, 404, h);
    try {
      const uid = await adminUid(request, env.FIREBASE_PROJECT_ID);
      const maxBackupBytes = 12 * 1024 * 1024;
      const declaredLength = Number(request.headers.get("Content-Length") || "0");
      if (Number.isFinite(declaredLength) && declaredLength > maxBackupBytes) {
        return reply({ error: "Backup exceeds 12 MB limit" }, 413, h);
      }
      // Content-Length can be absent on streamed/chunked requests. Enforce the
      // same limit on the actual UTF-8 body before parsing JSON.
      const rawBody = await request.text();
      if (new TextEncoder().encode(rawBody).byteLength > maxBackupBytes) {
        return reply({ error: "Backup exceeds 12 MB limit" }, 413, h);
      }
      let source: { collections?: Record<string, any[]>; projectId?: string; [key: string]: any };
      try {
        source = JSON.parse(rawBody);
      } catch {
        return reply({ error: "Backup must contain valid JSON" }, 400, h);
      }
      if (!source || typeof source !== "object" || Array.isArray(source)) return reply({ error: "Expected a Firestore export object" }, 400, h);
      // Accept wrapped exports and the locally prepared top-level collection-map format.
      const collections = source.collections && typeof source.collections === "object" && !Array.isArray(source.collections)
        ? source.collections
        : Object.fromEntries(Object.entries(source).filter(([key, value]) => key !== "projectId" && Array.isArray(value)));
      if (Object.keys(collections).length === 0) return reply({ error: "No collection arrays found in Firestore export" }, 400, h);
      const rows: D1PreparedStatement[] = [];
      const counts: Record<string, number> = {};
      const sourceProject = typeof source.projectId === "string" && source.projectId ? source.projectId : "vibeplay-anshu";
      for (const [collection, docs] of Object.entries(collections)) {
        if (!Array.isArray(docs)) continue;
        counts[collection] = docs.length;
        for (const doc of docs) {
          const { id, parent } = docParts(collection, doc);
          const fields = doc?.fields ?? {};
          const owner = typeof fields?.uid?.stringValue === "string" ? fields.uid.stringValue :
            typeof fields?.userId?.stringValue === "string" ? fields.userId.stringValue : null;
          rows.push(env.APP_DATA_DB.prepare(
            "INSERT INTO app_documents (collection, parent_path, document_id, owner_uid, created_at, updated_at, body_json, source_update_time, migration_batch_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(collection, parent_path, document_id) DO UPDATE SET owner_uid=excluded.owner_uid, created_at=excluded.created_at, updated_at=excluded.updated_at, body_json=excluded.body_json, source_update_time=excluded.source_update_time, migration_batch_id=excluded.migration_batch_id"
          ).bind(collection, parent, id, owner, doc.createTime ?? null, doc.updateTime ?? null, JSON.stringify(doc), doc.updateTime ?? null, "firestore-backup-v1"));
        }
      }
      await env.APP_DATA_DB.prepare(
        "INSERT INTO migration_batches (batch_id, source_project, source_database, status, document_count, notes) VALUES (?, ?, '(default)', 'staged', ?, ?) ON CONFLICT(batch_id) DO UPDATE SET source_project=excluded.source_project, document_count=excluded.document_count, notes=excluded.notes"
      ).bind("firestore-backup-v1", sourceProject, rows.length, "Authenticated Firestore export import").run();
      let written = 0;
      for (let i = 0; i < rows.length; i += 75) {
        await env.APP_DATA_DB.batch(rows.slice(i, i + 75));
        written += Math.min(75, rows.length - i);
      }
      await env.APP_DATA_DB.prepare(
        "UPDATE migration_batches SET status='validated', document_count=?, validated_at=strftime('%Y-%m-%dT%H:%M:%fZ','now'), notes=? WHERE batch_id=?"
      ).bind(written, JSON.stringify(counts), "firestore-backup-v1").run();
      return reply({ ok: true, written, collections: counts, batchId: "firestore-backup-v1" }, 200, h);
    } catch (e) {
      const message = e instanceof Error ? e.message : "Import failed";
      const status = message.includes("Admin permission") ? 403 : message.includes("Sign-in") || message.includes("token") || message.includes("key") ? 401 : 400;
      return reply({ error: message }, status, h);
    }
  }
};
