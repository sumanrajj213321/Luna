import { jwtVerify, createRemoteJWKSet, SignJWT, importPKCS8 } from "jose";
import { RtcTokenBuilder } from "agora-token";

const PROJECT_ID = "vibeplay-anshu";
const DATABASE_ID = "(default)";
const FIREBASE_JWKS = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
);
const JOIN_TOKEN_TTL = 3600;
const AUDIO_PUBLISH_TTL = JOIN_TOKEN_TTL;

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "POST, OPTIONS",
      "access-control-allow-headers": "authorization, content-type"
    }
  });
}
function getField(doc, name) { return doc?.fields?.[name]; }
function stringField(doc, name) { return getField(doc, name)?.stringValue ?? ""; }
function boolField(doc, name, fallback = false) {
  const value = getField(doc, name)?.booleanValue;
  return typeof value === "boolean" ? value : fallback;
}
async function firestoreGet(path, idToken) {
  const url = "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID +
    "/databases/" + encodeURIComponent(DATABASE_ID) + "/documents/" +
    path.split("/").map(encodeURIComponent).join("/");
  const response = await fetch(url, { headers: { authorization: "Bearer " + idToken } });
  if (response.status === 404) return null;
  if (!response.ok) throw new Error("Firestore read failed: " + response.status);
  return response.json();
}
async function authenticate(request) {
  const header = request.headers.get("authorization") || "";
  if (!header.startsWith("Bearer ")) throw new Response("Authentication required", { status: 401 });
  const idToken = header.slice(7).trim();
  if (!idToken || idToken.length > 8192) throw new Response("Invalid authentication token", { status: 401 });
  const { payload } = await jwtVerify(idToken, FIREBASE_JWKS, {
    algorithms: ["RS256"],
    issuer: "https://securetoken.google.com/" + PROJECT_ID,
    audience: PROJECT_ID
  });
  const now = Math.floor(Date.now() / 1000);
  if (typeof payload.sub !== "string" || !payload.sub ||
      typeof payload.iat !== "number" || payload.iat > now + 60 ||
      typeof payload.auth_time !== "number" || payload.auth_time > now + 60) {
    throw new Response("Invalid Firebase identity", { status: 401 });
  }
  return { uid: payload.sub, idToken };
}
async function sendChatTextPush(env, uid, body) {
  const scope = body?.scope;
  const parentId = typeof body?.parentId === "string" ? body.parentId : "";
  const messageId = typeof body?.messageId === "string" ? body.messageId : "";
  if (!["conversation", "family"].includes(scope) ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(parentId) ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(messageId)) return json({ error: "Invalid message reference" }, 400);
  let account;
  try { account = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT_JSON || "{}"); }
  catch { return json({ error: "Firebase push credentials are invalid" }, 503); }
  if (account.project_id !== PROJECT_ID || !account.client_email || !account.private_key) {
    return json({ error: "Firebase push credentials are not configured correctly" }, 503);
  }
  const now = Math.floor(Date.now() / 1000);
  const key = await importPKCS8(account.private_key, "RS256");
  const assertion = await new SignJWT({
    scope: "https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging"
  }).setProtectedHeader({ alg: "RS256", typ: "JWT" })
    .setIssuer(account.client_email).setAudience("https://oauth2.googleapis.com/token")
    .setIssuedAt(now).setExpirationTime(now + 3600).sign(key);
  const authResponse = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST", headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion })
  });
  const authData = await authResponse.json().catch(() => ({}));
  if (!authResponse.ok || !authData.access_token) return json({ error: "Firebase push authorization failed" }, 502);
  const accessToken = authData.access_token;
  const base = "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID +
    "/databases/" + encodeURIComponent(DATABASE_ID) + "/documents/";
  async function getDoc(path) {
    const response = await fetch(base + path.split("/").map(encodeURIComponent).join("/"), {
      headers: { authorization: "Bearer " + accessToken }
    });
    if (response.status === 404) return null;
    if (!response.ok) throw new Error("Firestore lookup failed");
    return response.json();
  }
  const parentPath = (scope === "family" ? "families/" : "conversations/") + parentId;
  const [parent, message] = await Promise.all([
    getDoc(parentPath), getDoc(parentPath + "/messages/" + messageId)
  ]);
  if (!parent || !message) return json({ error: "Message not found" }, 404);
  const mf = message.fields || {};
  const senderId = mf.senderId?.stringValue || "";
  const type = mf.type?.stringValue || "TEXT";
  const messageText = mf.text?.stringValue || "";
  if (senderId !== uid || type !== "TEXT" || !messageText.trim()) return json({ success: true, sent: 0 });
  const readArray = field => (field?.arrayValue?.values || []).map(v => v.stringValue).filter(Boolean);
  const recipients = scope === "family" ? readArray(parent.fields?.memberIds) : readArray(parent.fields?.participantIds);
  const senderName = mf.senderName?.stringValue || "New message";
  const title = scope === "family"
    ? (parent.fields?.name?.stringValue || "Family") + " · " + senderName
    : (parent.fields?.conversationType?.stringValue === "GROUP"
      ? (parent.fields?.groupName?.stringValue || "Group") + " · " + senderName : senderName);
  let sent = 0;
  for (const recipientId of [...new Set(recipients)].filter(id => id !== uid).slice(0, 49)) {
    const devicesResponse = await fetch(base + "push_tokens/" + encodeURIComponent(recipientId) + "/devices?pageSize=100", {
      headers: { authorization: "Bearer " + accessToken }
    });
    if (!devicesResponse.ok) continue;
    const devices = await devicesResponse.json().catch(() => ({}));
    for (const device of devices.documents || []) {
      const df = device.fields || {};
      const token = df.token?.stringValue || "";
      if (!token || df.messagesEnabled?.booleanValue !== true) continue;
      const pushed = await fetch("https://fcm.googleapis.com/v1/projects/" + PROJECT_ID + "/messages:send", {
        method: "POST",
        headers: { authorization: "Bearer " + accessToken, "content-type": "application/json" },
        body: JSON.stringify({ message: {
          token,
          notification: { title: title.slice(0, 100), body: messageText.slice(0, 240) },
          data: { type: "CHAT_TEXT", scope, parentId, messageId },
          android: { priority: "HIGH", notification: { channel_id: "yuna_messages", sound: "default" } }
        } })
      });
      if (pushed.ok) sent++;
    }
  }
  return json({ success: true, sent });
}
async function numericAgoraUid(firebaseUid) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(firebaseUid));
  return (new DataView(digest).getUint32(0, false) & 0x7fffffff) || 1;
}
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, service: "vibeplay-agora-token", version: 1 });
    }
    if (request.method === "OPTIONS") return json({ ok: true });
    if (url.pathname.startsWith("/auth/")) {
      if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);
      let payload;
      try { payload = await request.json(); } catch { return json({ error: "Expected JSON body" }, 400); }
      const email = typeof payload?.email === "string" ? payload.email.trim().toLowerCase() : "";
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || email.length > 254) return json({ error: "Enter a valid email address." }, 400);
      const id = env.OTP_STORE.idFromName(email);
      const stub = env.OTP_STORE.get(id);
      return stub.fetch("https://otp.internal" + url.pathname, {
        method: "POST", headers: { "content-type": "application/json" },
        body: JSON.stringify({ ...payload, email })
      });
    }
    if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);
    try {
      if (url.pathname === "/notifications/send") {
        const { uid } = await authenticate(request);
        let notificationBody;
        try { notificationBody = await request.json(); }
        catch { return json({ error: "Expected JSON body" }, 400); }
        return await sendChatTextPush(env, uid, notificationBody);
      }
      if (!env.AGORA_APP_ID || !env.AGORA_APP_CERTIFICATE) {
        return json({ error: "Agora Worker secrets are not configured" }, 503);
      }
      const { uid, idToken } = await authenticate(request);
      let body;
      try { body = await request.json(); } catch { return json({ error: "Expected JSON body" }, 400); }
      const roomId = typeof body?.roomId === "string" ? body.roomId.trim() : "";
      if (!/^[A-Za-z0-9_-]{1,64}$/.test(roomId)) return json({ error: "Invalid roomId" }, 400);

      const roomPath = "rooms/" + roomId;
      const [room, session] = await Promise.all([
        firestoreGet(roomPath, idToken),
        firestoreGet(roomPath + "/room_sessions/" + uid, idToken)
      ]);
      if (!room || stringField(room, "status") !== "LIVE" || !session) {
        return json({ error: "Active membership in a LIVE room is required" }, 403);
      }

      const [seats, partnerSeat] = await Promise.all([
        Promise.all(Array.from({ length: 9 }, (_, index) =>
          firestoreGet(roomPath + "/seats/" + index, idToken)
        )),
        firestoreGet(roomPath + "/partner_seat/current", idToken)
      ]);
      let seatIndex = -1;
      let muted = true;
      let locked = true;
      let partnerSeatActive = false;
      for (let index = 0; index < seats.length; index++) {
        if (stringField(seats[index], "occupantId") === uid) {
          seatIndex = index;
          muted = boolField(seats[index], "muted", true);
          locked = boolField(seats[index], "seatLocked", true);
          break;
        }
      }
      // Partner Seat is a separate stage position, available to any room member
      // except this room's owner/host. Never infer publishing rights from UI state.
      const roomOwnerId = stringField(room, "ownerId") || stringField(room, "hostId");
      if (seatIndex < 0 &&
          stringField(partnerSeat, "occupantId") === uid &&
          boolField(room, "partnerSeatEnabled", false) &&
          // Lock prevents new joins; it must not revoke audio from the current occupant.
          uid !== roomOwnerId &&
          uid !== stringField(room, "hostId")) {
        partnerSeatActive = true;
        muted = boolField(partnerSeat, "muted", true);
        locked = boolField(partnerSeat, "seatLocked", true);
      }
      const canPublishAudio = (seatIndex >= 0 || partnerSeatActive) && !muted && !locked;
      const rtcUid = await numericAgoraUid(uid);
      const channelName = "vp_" + roomId;
      // Use an explicit subscriber-role token for listeners. This omits publish
      // privileges entirely instead of relying on a zero-duration privilege entry.
      const token = canPublishAudio
        ? RtcTokenBuilder.buildTokenWithUidAndPrivilege(
            env.AGORA_APP_ID, env.AGORA_APP_CERTIFICATE, channelName, rtcUid,
            JOIN_TOKEN_TTL, JOIN_TOKEN_TTL, AUDIO_PUBLISH_TTL, 0, 0
          )
        : RtcTokenBuilder.buildTokenWithUid(
            env.AGORA_APP_ID, env.AGORA_APP_CERTIFICATE, channelName, rtcUid,
            2, JOIN_TOKEN_TTL, JOIN_TOKEN_TTL
          );
      if (!token) return json({ error: "Agora token generation failed" }, 500);
      return json({
        appId: env.AGORA_APP_ID,
        channelName,
        uid: rtcUid,
        token,
        role: canPublishAudio ? "speaker" : "listener",
        seatIndex: canPublishAudio && !partnerSeatActive ? seatIndex : null,
        partnerSeat: canPublishAudio && partnerSeatActive,
        expiresIn: JOIN_TOKEN_TTL,
        publishPrivilegeExpiresIn: canPublishAudio ? AUDIO_PUBLISH_TTL : 0
      });
    } catch (error) {
      if (error instanceof Response) return json({ error: await error.text() }, error.status);
      console.error("Agora token request failed", error?.message || "unknown error");
      return json({ error: "Unable to authorize voice room access" }, 401);
    }
  }
};


const OTP_TTL_MS = 10 * 60 * 1000;
const RESEND_WAIT_MS = 60 * 1000;
const VERIFIED_TTL_MS = 10 * 60 * 1000;
const MAX_OTP_ATTEMPTS = 5;

function randomHex(bytes = 32) {
  const value = new Uint8Array(bytes);
  crypto.getRandomValues(value);
  return Array.from(value, b => b.toString(16).padStart(2, "0")).join("");
}
async function hmacHex(secretHex, value) {
  const raw = Uint8Array.from(secretHex.match(/.{2}/g), x => parseInt(x, 16));
  const key = await crypto.subtle.importKey("raw", raw, { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(value)));
  return Array.from(sig, b => b.toString(16).padStart(2, "0")).join("");
}
function constantTimeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

export class SignupOtpStore {
  constructor(state, env) { this.state = state; this.env = env; }
  async secret() {
    let secret = await this.state.storage.get("hmacSecret");
    if (!secret) { secret = randomHex(32); await this.state.storage.put("hmacSecret", secret); }
    return secret;
  }
  async fetch(request) {
    const path = new URL(request.url).pathname;
    let body;
    try { body = await request.json(); } catch { return json({ error: "Expected JSON body" }, 400); }
    const email = body.email;
    if (typeof email !== "string" || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return json({ error: "Invalid email." }, 400);
    if (path === "/auth/send-otp") return this.sendOtp(email);
    if (path === "/auth/verify-otp") return this.verifyOtp(email, body.otp);
    if (path === "/auth/complete-signup") return this.completeSignup(email, body.password, body.verificationToken);
    return json({ error: "Not found" }, 404);
  }
  async isGoogleConnected(email) {
    const response = await fetch("https://identitytoolkit.googleapis.com/v1/accounts:createAuthUri?key=" + encodeURIComponent(this.env.FIREBASE_WEB_API_KEY), {
      method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ identifier: email, continueUri: "https://vibeplay.app" })
    });
    if (!response.ok) {
      console.error("Firebase provider lookup failed", response.status);
      return false;
    }
    const data = await response.json().catch(() => ({}));
    return Array.isArray(data.allProviders) && data.allProviders.includes("google.com");
  }
  async sendOtp(email) {
    if (await this.isGoogleConnected(email)) {
      return json({ error: "Already connected to Google. Please sign in with Google." }, 409);
    }
    const now = Date.now();
    const previous = await this.state.storage.get("challenge");
    if (previous && now - previous.lastSentAt < RESEND_WAIT_MS) {
      return json({ error: "Please wait one minute before requesting another code." }, 429);
    }
    const otp = String(crypto.getRandomValues(new Uint32Array(1))[0] % 1000000).padStart(6, "0");
    const salt = randomHex(16);
    const secret = await this.secret();
    const challenge = { email, otpHash: await hmacHex(secret, email + ":" + otp + ":" + salt), salt,
      attempts: 0, verified: false, expiresAt: now + OTP_TTL_MS, lastSentAt: now };
    await this.state.storage.put("challenge", challenge);
    const response = await fetch("https://api.emailjs.com/api/v1.0/email/send", {
      method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ service_id: this.env.EMAILJS_SERVICE_ID, template_id: this.env.EMAILJS_TEMPLATE_ID,
        user_id: this.env.EMAILJS_PUBLIC_KEY, template_params: { email, passcode: otp, time: "10 minutes" } })
    });
    if (!response.ok) {
      await this.state.storage.delete("challenge");
      const emailJsError = (await response.text().catch(() => "")).slice(0, 500);
      console.error("EmailJS send failed", response.status, emailJsError);
      const detail = emailJsError.replace(/<[^>]*>/g, " ").replace(/\\s+/g, " ").trim();
      return json({ error: detail ? "Email service rejected the request: " + detail : "Email service rejected the request (HTTP " + response.status + ")." }, 502);
    }
    return json({ success: true, message: "Verification code sent. Check your email." });
  }
  async verifyOtp(email, otp) {
    if (typeof otp !== "string" || !/^[0-9]{6}$/.test(otp)) return json({ error: "Enter the 6-digit verification code." }, 400);
    const challenge = await this.state.storage.get("challenge");
    if (!challenge || challenge.email !== email) return json({ error: "Request a new verification code." }, 404);
    if (challenge.expiresAt <= Date.now()) { await this.state.storage.delete("challenge"); return json({ error: "The code expired. Request a new one." }, 410); }
    if (challenge.attempts >= MAX_OTP_ATTEMPTS) { await this.state.storage.delete("challenge"); return json({ error: "Too many attempts. Request a new code." }, 429); }
    const expected = await hmacHex(await this.secret(), email + ":" + otp + ":" + challenge.salt);
    if (!constantTimeEqual(challenge.otpHash, expected)) {
      challenge.attempts += 1; await this.state.storage.put("challenge", challenge);
      return json({ error: "Incorrect code. Please try again." }, 400);
    }
    const verificationToken = randomHex(32);
    challenge.verified = true;
    challenge.verificationTokenHash = await hmacHex(await this.secret(), verificationToken);
    challenge.verifiedExpiresAt = Date.now() + VERIFIED_TTL_MS;
    delete challenge.otpHash; delete challenge.salt;
    await this.state.storage.put("challenge", challenge);
    return json({ success: true, verificationToken });
  }
  async completeSignup(email, password, verificationToken) {
    if (typeof password !== "string" || password.length < 8 || password.length > 128) return json({ error: "Password must be at least 8 characters." }, 400);
    if (typeof verificationToken !== "string" || verificationToken.length !== 64) return json({ error: "Verify your email before creating an account." }, 403);
    const challenge = await this.state.storage.get("challenge");
    const suppliedHash = await hmacHex(await this.secret(), verificationToken);
    if (!challenge || challenge.email !== email || challenge.verified !== true ||
        challenge.verifiedExpiresAt <= Date.now() || !constantTimeEqual(challenge.verificationTokenHash, suppliedHash)) {
      return json({ error: "Email verification expired. Verify again." }, 403);
    }
    const signup = await fetch("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=" + encodeURIComponent(this.env.FIREBASE_WEB_API_KEY), {
      method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ email, password, returnSecureToken: true })
    });
    const signupData = await signup.json().catch(() => ({}));
    if (!signup.ok) {
      const code = signupData?.error?.message || "";
      if (code.includes("EMAIL_EXISTS")) return json({ error: "An account already exists for this email. Please sign in instead." }, 409);
      console.error("Firebase signup failed", code);
      return json({ error: "Account creation failed. Please try again." }, 502);
    }
    const verified = await fetch("https://identitytoolkit.googleapis.com/v1/accounts:update?key=" + encodeURIComponent(this.env.FIREBASE_WEB_API_KEY), {
      method: "POST", headers: { "content-type": "application/json" },
      body: JSON.stringify({ idToken: signupData.idToken, emailVerified: true, returnSecureToken: false })
    });
    if (!verified.ok) {
      console.error("Firebase email verification flag update failed", verified.status);
      return json({ error: "Account was created but email verification could not be completed. Please contact support." }, 502);
    }
    await this.state.storage.delete("challenge");
    return json({ success: true, uid: signupData.localId });
  }
}
