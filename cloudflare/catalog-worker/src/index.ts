export interface Env {
  CATALOG_DB: D1Database;
  FIREBASE_PROJECT_ID: string;
  ALLOWED_ORIGINS?: string;
}

function cors(request: Request, env: Env): Headers {
  const origin = request.headers.get("Origin") || "";
  const allowed = (env.ALLOWED_ORIGINS || "").split(",").map(v => v.trim());
  const headers = new Headers();
  headers.set("Access-Control-Allow-Origin", allowed.includes("*") ? "*" : allowed.includes(origin) ? origin : "null");
  headers.set("Access-Control-Allow-Methods", "GET, OPTIONS");
  headers.set("Access-Control-Allow-Headers", "Authorization, Content-Type");
  headers.set("Vary", "Origin");
  return headers;
}
function json(data: unknown, status: number, headers: Headers): Response {
  headers.set("Content-Type", "application/json; charset=utf-8");
  headers.set("Cache-Control", "private, max-age=60, stale-while-revalidate=300");
  return new Response(JSON.stringify(data), { status, headers });
}
function decodeBase64Url(value: string): Uint8Array {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const raw = atob(normalized.padEnd(Math.ceil(normalized.length / 4) * 4, "="));
  return Uint8Array.from(raw, c => c.charCodeAt(0));
}
async function verifyFirebaseToken(request: Request, projectId: string): Promise<string> {
  const auth = request.headers.get("Authorization") || "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7) : "";
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Sign in is required.");
  let header: { alg?: string; kid?: string };
  let claims: { aud?: string; iss?: string; sub?: string; exp?: number; iat?: number };
  try {
    header = JSON.parse(new TextDecoder().decode(decodeBase64Url(parts[0])));
    claims = JSON.parse(new TextDecoder().decode(decodeBase64Url(parts[1])));
  } catch {
    throw new Error("Invalid or expired sign-in token.");
  }

  const now = Math.floor(Date.now() / 1000);
  if (header.alg !== "RS256" || typeof header.kid !== "string" ||
      claims.aud !== projectId || claims.iss !== "https://securetoken.google.com/" + projectId ||
      typeof claims.sub !== "string" || !claims.sub ||
      typeof claims.exp !== "number" || claims.exp <= now ||
      typeof claims.iat !== "number" || claims.iat > now + 60) {
    throw new Error("Invalid or expired sign-in token.");
  }
  const response = await fetch("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com", {
    cf: { cacheTtl: 3600, cacheEverything: true }
  });
  if (!response.ok) throw new Error("Could not verify sign-in.");
  const keys = await response.json() as { keys: (JsonWebKey & { kid?: string })[] };
  const jwk = keys.keys.find(key => key.kid === header.kid);
  if (!jwk) throw new Error("Sign-in key not found.");
  const key = await crypto.subtle.importKey("jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
  const valid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, decodeBase64Url(parts[2]), new TextEncoder().encode(parts[0] + "." + parts[1]));
  if (!valid) throw new Error("Invalid sign-in token.");
  return claims.sub;
}

const CATALOG_TYPES = new Set(["gift", "frame", "title", "badge", "charm", "room_cover", "room_background", "vip"]);
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const headers = cors(request, env);
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers });
    const url = new URL(request.url);
    if (url.pathname === "/health" && request.method === "GET") return json({ ok: true, service: "yuna-catalog" }, 200, headers);
    if (request.method !== "GET" || url.pathname !== "/v1/catalog") return json({ error: "Not found" }, 404, headers);
    try {
      await verifyFirebaseToken(request, env.FIREBASE_PROJECT_ID);
      const requestedTypes = (url.searchParams.get("types") || url.searchParams.get("type") || "")
        .split(",").map(value => value.trim()).filter(Boolean);
      const types = [...new Set(requestedTypes)];
      if (types.length === 0 || types.length > CATALOG_TYPES.size || types.some(type => !CATALOG_TYPES.has(type))) {
        return json({ error: "Unsupported catalog type" }, 400, headers);
      }
      const placeholders = types.map((_, index) => `?${index + 1}`).join(", ");
      const result = await env.CATALOG_DB.prepare(
        `SELECT id, catalog_type AS type, name, category, price, sort_order AS sortOrder, unlock_level AS unlockLevel, payload
         FROM catalog_items WHERE catalog_type IN (${placeholders}) AND active = 1
         ORDER BY catalog_type ASC, sort_order ASC, id ASC LIMIT 500`
      ).bind(...types).all();
      return json({ items: result.results || [] }, 200, headers);
    } catch (error) {
      const message = error instanceof Error ? error.message : "Request failed";
      const status = message.includes("Sign in") || message.includes("token") || message.includes("key") ? 401 : 500;
      return json({ error: status === 401 ? message : "Catalog unavailable" }, status, headers);
    }
  }
};
