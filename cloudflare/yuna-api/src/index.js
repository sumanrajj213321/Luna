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
      "access-control-allow-methods": "GET, OPTIONS",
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

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return json({ ok: true });
    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, service: "yuna-api", d1Configured: Boolean(env.DB) });
    }
    if (request.method !== "GET") return json({ error: "Method not allowed" }, 405);
    if (url.pathname !== "/v1/bff-space") return json({ error: "Not found" }, 404);
    if (!env.DB) return json({ error: "D1 binding is not configured" }, 503);

    try {
      const uid = await authenticate(request, env.FIREBASE_PROJECT_ID || PROJECT_ID);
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
