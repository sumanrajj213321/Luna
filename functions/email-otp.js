const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, Timestamp, FieldValue } = require("firebase-admin/firestore");
const { randomInt, randomBytes, createHmac, timingSafeEqual } = require("node:crypto");

const resendApiKey = defineSecret("RESEND_API_KEY");
const emailFrom = defineSecret("EMAIL_FROM");
const db = getFirestore();

const REGION = "asia-south1";
const OTP_TTL_MS = 10 * 60 * 1000;
const VERIFIED_TTL_MS = 10 * 60 * 1000;
const RESEND_WAIT_MS = 60 * 1000;
const MAX_ATTEMPTS = 5;

function normalizeEmail(value) {
  if (typeof value !== "string") throw new HttpsError("invalid-argument", "Enter a valid email address.");
  const email = value.trim().toLowerCase();
  if (email.length > 254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new HttpsError("invalid-argument", "Enter a valid email address.");
  }
  return email;
}
function otpHash(email, otp, salt) {
  return createHmac("sha256", salt).update(email + ":" + otp).digest("hex");
}
function safeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  return timingSafeEqual(Buffer.from(a, "hex"), Buffer.from(b, "hex"));
}
async function sendOtpEmail(email, otp) {
  const response = await fetch("https://api.resend.com/emails", {
    method: "POST",
    headers: {
      Authorization: "Bearer " + resendApiKey.value(),
      "Content-Type": "application/json"
    },
    body: JSON.stringify({
      from: emailFrom.value(),
      to: [email],
      subject: "Your Yuna verification code",
      text: "Your Yuna verification code is " + otp + ". It expires in 10 minutes. If you did not request this code, ignore this email.",
      html: "<div style=\"font-family:Arial,sans-serif;background:#10071f;color:#fff;padding:28px;border-radius:18px\"><h2 style=\"color:#f0abfc\">Yuna email verification</h2><p>Use this code to verify your email address:</p><div style=\"font-size:32px;font-weight:700;letter-spacing:8px;color:#fbbf24;padding:18px 0\">" + otp + "</div><p>This code expires in 10 minutes. If you did not request it, ignore this email.</p></div>"
    })
  });
  if (!response.ok) {
    const detail = await response.text().catch(() => "");
    console.error("Resend rejected OTP email", response.status, detail.slice(0, 500));
    throw new HttpsError("unavailable", "We could not send the email right now. Please try again later.");
  }
}

exports.sendYunaSignupOtp = onCall(
  { region: REGION, secrets: [resendApiKey, emailFrom], enforceAppCheck: false },
  async (request) => {
    const email = normalizeEmail(request.data && request.data.email);
    try {
      await getAuth().getUserByEmail(email);
      throw new HttpsError("already-exists", "An account already exists for this email. Please sign in instead.");
    } catch (error) {
      if (error instanceof HttpsError) throw error;
      if (error.code !== "auth/user-not-found") throw new HttpsError("internal", "Could not check this email. Try again.");
    }

    const docId = createHmac("sha256", resendApiKey.value()).update(email).digest("hex");
    const ref = db.collection("yuna_email_signup_otps").doc(docId);
    const now = Date.now();
    const previous = await ref.get();
    if (previous.exists && previous.get("lastSentAt") &&
        now - previous.get("lastSentAt").toMillis() < RESEND_WAIT_MS) {
      throw new HttpsError("resource-exhausted", "Please wait one minute before requesting another code.");
    }

    const otp = String(randomInt(0, 1000000)).padStart(6, "0");
    const salt = randomBytes(16).toString("hex");
    await ref.set({
      email,
      otpHash: otpHash(email, otp, salt),
      salt,
      attempts: 0,
      verified: false,
      verificationTokenHash: FieldValue.delete(),
      expiresAt: Timestamp.fromMillis(now + OTP_TTL_MS),
      lastSentAt: Timestamp.fromMillis(now),
      createdAt: FieldValue.serverTimestamp()
    });

    try {
      await sendOtpEmail(email, otp);
    } catch (error) {
      await ref.delete().catch(() => {});
      throw error;
    }
    return { success: true, message: "Verification code sent. Check your email." };
  }
);

exports.verifyYunaSignupOtp = onCall(
  { region: REGION, secrets: [resendApiKey] },
  async (request) => {
    const email = normalizeEmail(request.data && request.data.email);
    const otp = request.data && request.data.otp;
    if (typeof otp !== "string" || !/^\d{6}$/.test(otp)) {
      throw new HttpsError("invalid-argument", "Enter the 6-digit verification code.");
    }
    const docId = createHmac("sha256", resendApiKey.value()).update(email).digest("hex");
    const ref = db.collection("yuna_email_signup_otps").doc(docId);
    const snap = await ref.get();
    if (!snap.exists) throw new HttpsError("not-found", "Request a new verification code.");
    const data = snap.data();
    if (!data.expiresAt || data.expiresAt.toMillis() <= Date.now()) {
      await ref.delete();
      throw new HttpsError("deadline-exceeded", "The code expired. Request a new one.");
    }
    if (data.attempts >= MAX_ATTEMPTS) {
      await ref.delete();
      throw new HttpsError("resource-exhausted", "Too many attempts. Request a new code.");
    }
    const matches = safeEqualHex(data.otpHash, otpHash(email, otp, data.salt));
    if (!matches) {
      await ref.update({ attempts: FieldValue.increment(1) });
      throw new HttpsError("permission-denied", "Incorrect code. Please try again.");
    }
    const verificationToken = randomBytes(32).toString("hex");
    await ref.update({
      verified: true,
      verificationTokenHash: createHmac("sha256", resendApiKey.value()).update(verificationToken).digest("hex"),
      verifiedAt: FieldValue.serverTimestamp(),
      verifiedExpiresAt: Timestamp.fromMillis(Date.now() + VERIFIED_TTL_MS),
      otpHash: FieldValue.delete(),
      salt: FieldValue.delete()
    });
    return { success: true, verificationToken };
  }
);

exports.completeYunaEmailSignup = onCall(
  { region: REGION, secrets: [resendApiKey] },
  async (request) => {
    const email = normalizeEmail(request.data && request.data.email);
    const username = typeof request.data.username === "string" ? request.data.username.trim() : "";
    const password = request.data && request.data.password;
    const verificationToken = request.data && request.data.verificationToken;
    if (!username || username.length < 3 || username.length > 24) {
      throw new HttpsError("invalid-argument", "Username must be 3 to 24 characters.");
    }
    if (typeof password !== "string" || password.length < 8 || password.length > 128) {
      throw new HttpsError("invalid-argument", "Password must be at least 8 characters.");
    }
    if (typeof verificationToken !== "string" || verificationToken.length !== 64) {
      throw new HttpsError("permission-denied", "Verify your email before creating an account.");
    }

    const docId = createHmac("sha256", resendApiKey.value()).update(email).digest("hex");
    const ref = db.collection("yuna_email_signup_otps").doc(docId);
    const snap = await ref.get();
    if (!snap.exists) throw new HttpsError("permission-denied", "Email verification expired. Verify again.");
    const data = snap.data();
    const suppliedHash = createHmac("sha256", resendApiKey.value()).update(verificationToken).digest("hex");
    if (data.email !== email || data.verified !== true ||
        !data.verifiedExpiresAt || data.verifiedExpiresAt.toMillis() <= Date.now() ||
        !safeEqualHex(data.verificationTokenHash, suppliedHash)) {
      throw new HttpsError("permission-denied", "Email verification expired. Verify again.");
    }

    try {
      const existing = await getAuth().getUserByEmail(email);
      if (existing) throw new HttpsError("already-exists", "An account already exists for this email.");
    } catch (error) {
      if (error instanceof HttpsError) throw error;
      if (error.code !== "auth/user-not-found") throw new HttpsError("internal", "Could not create your account.");
    }

    let user;
    try {
      user = await getAuth().createUser({ email, password, displayName: username, emailVerified: true });
    } catch (error) {
      if (error.code === "auth/email-already-exists") throw new HttpsError("already-exists", "An account already exists for this email.");
      throw new HttpsError("internal", "Account creation failed. Please try again.");
    }
    const customToken = await getAuth().createCustomToken(user.uid);
    await ref.delete().catch(() => {});
    return { success: true, customToken, uid: user.uid };
  }
);
