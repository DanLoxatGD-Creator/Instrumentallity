"use strict";

const crypto = require("node:crypto");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

if (getApps().length === 0) {
  initializeApp();
}

const RESEND_API_KEY = defineSecret("RESEND_API_KEY");
const RESEND_FROM_EMAIL = defineSecret("RESEND_FROM_EMAIL");

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-pulsedaw-3a604895-1138-4f5d-baa9-70ad8b5e919a";

const CODE_LENGTH = 8;
const CODE_EXPIRY_MS = 10 * 60 * 1000;
const RESEND_COOLDOWN_MS = 30 * 1000;
const MAX_ATTEMPTS = 5;
const RESEND_EMAILS_ENDPOINT = "https://api.resend.com/emails";
const DEFAULT_FROM_EMAIL = "onboarding@resend.dev";
const DEFAULT_SENDER_NAME = "Instrumentallity DAW";
const CHALLENGES_COLLECTION = "otp_challenges";
const VERIFIED_SESSIONS_COLLECTION = "otp_verified_sessions";

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const CODE_RE = /^\d{8}$/;

function getDb() {
  return DATABASE_ID ? getFirestore(DATABASE_ID) : getFirestore();
}

function setSecurityHeaders(res) {
  res.set("Cache-Control", "no-store, no-cache, must-revalidate, private");
  res.set("Pragma", "no-cache");
  res.set("X-Content-Type-Options", "nosniff");
}

function rejectIfWrongMethod(req, res) {
  if (req.method !== "POST") {
    res.set("Allow", "POST");
    res.status(405).json({ error: "Method not allowed. Use POST." });
    return true;
  }
  return false;
}

function readBearerToken(req) {
  const header = req.get("Authorization") || "";
  if (!header.startsWith("Bearer ")) return null;
  const token = header.slice("Bearer ".length).trim();
  return token.length > 0 ? token : null;
}

async function authenticateRequest(req, res) {
  const token = readBearerToken(req);
  if (!token) {
    res.status(401).json({ error: "Missing Authorization bearer token." });
    return null;
  }
  try {
    return await getAuth().verifyIdToken(token, true);
  } catch {
    res.status(401).json({ error: "Invalid or expired Firebase ID token." });
    return null;
  }
}

function parseJsonBody(req) {
  if (req.body && typeof req.body === "object" && !Buffer.isBuffer(req.body)) {
    return req.body;
  }
  if (typeof req.body === "string" && req.body.length > 0 && req.body.length <= 8192) {
    return JSON.parse(req.body);
  }
  return {};
}

function maskEmail(email) {
  const trimmed = String(email || "").trim();
  const atIdx = trimmed.indexOf("@");
  if (atIdx <= 0 || atIdx === trimmed.length - 1) return trimmed;
  const local = trimmed.slice(0, atIdx);
  const domain = trimmed.slice(atIdx + 1);
  if (local.length <= 2) return `${local[0]}*@${domain}`;
  const stars = "*".repeat(Math.min(5, Math.max(1, local.length - 3)));
  return `${local.slice(0, 2)}${stars}${local[local.length - 1]}@${domain}`;
}

function escapeHtml(raw) {
  return String(raw)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function resolveFromHeader(rawFrom) {
  const cleaned = String(rawFrom || "").trim().replace(/^"|"$/g, "");
  const candidate =
    cleaned &&
    cleaned.toLowerCase() !== "unknown" &&
    !cleaned.toUpperCase().startsWith("YOUR_")
      ? cleaned
      : DEFAULT_FROM_EMAIL;
  if (candidate.includes("<") && candidate.includes(">")) return candidate;
  return `${DEFAULT_SENDER_NAME} <${candidate}>`;
}

function generateEightDigitCode() {
  return String(crypto.randomInt(0, 100_000_000)).padStart(CODE_LENGTH, "0");
}

function hashCode(saltHex, code) {
  return crypto.scryptSync(code, Buffer.from(saltHex, "hex"), 32);
}

function safeEqualHex(expectedHex, actualBuf) {
  const expectedBuf = Buffer.from(expectedHex, "hex");
  if (expectedBuf.length !== actualBuf.length) return false;
  return crypto.timingSafeEqual(expectedBuf, actualBuf);
}

function sanitizeLabel(value, fallback, maxLen = 48) {
  const cleaned = String(value || "").replace(/[\r\n\t]+/g, " ").trim();
  return (cleaned || fallback).slice(0, maxLen);
}

exports.sendVerificationCode = onRequest(
  {
    region: "us-central1",
    secrets: [RESEND_API_KEY, RESEND_FROM_EMAIL],
    maxInstances: 20,
    timeoutSeconds: 30,
  },
  async (req, res) => {
    setSecurityHeaders(res);
    if (rejectIfWrongMethod(req, res)) return;

    const decoded = await authenticateRequest(req, res);
    if (!decoded) return;

    let body;
    try {
      body = parseJsonBody(req);
    } catch {
      res.status(400).json({ error: "Invalid JSON request body." });
      return;
    }

    const tokenEmail = typeof decoded.email === "string" ? decoded.email.trim().toLowerCase() : "";
    const requestedEmail = typeof body.email === "string" ? body.email.trim().toLowerCase() : "";
    const recipientEmail = tokenEmail || requestedEmail;

    if (!EMAIL_RE.test(recipientEmail) || recipientEmail.length > 254) {
      res.status(400).json({ error: "Enter a valid e-mail address to receive your 8-digit code." });
      return;
    }

    const apiKey = (RESEND_API_KEY.value() || process.env.RESEND_API_KEY || "").trim();
    if (
      !apiKey ||
      apiKey.toLowerCase() === "unknown" ||
      apiKey.toUpperCase().startsWith("YOUR_")
    ) {
      res.status(503).json({
        needsConfig: true,
        error: "Server RESEND_API_KEY secret is not configured yet.",
      });
      return;
    }

    const uid = decoded.uid;
    const providerLabel = sanitizeLabel(body.providerLabel, "Studio", 32);
    const displayName = sanitizeLabel(body.displayName || decoded.name, "Producer", 64);
    const now = Date.now();
    const challengeRef = getDb().collection(CHALLENGES_COLLECTION).doc(uid);

    // Reserve cooldown slot atomically before contacting Resend to prevent concurrent send races.
    const cooldownResult = await getDb().runTransaction(async (tx) => {
      const snap = await tx.get(challengeRef);
      const existingData = snap.exists ? snap.data() || {} : {};
      if (snap.exists) {
        const lastSentAt = Number(existingData.lastSentAtMs || 0);
        const cooldownUntil = lastSentAt + RESEND_COOLDOWN_MS;
        if (now < cooldownUntil) {
          return { blocked: true, waitSec: Math.max(1, Math.ceil((cooldownUntil - now) / 1000)) };
        }
      }
      tx.set(
        challengeRef,
        {
          uid,
          email: recipientEmail,
          lastSentAtMs: now,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      return { blocked: false, prevLastSentAtMs: Number(existingData.lastSentAtMs || 0) };
    });

    if (cooldownResult.blocked) {
      res.status(429).json({
        error: `Please wait ${cooldownResult.waitSec}s before requesting another code.`,
      });
      return;
    }

    async function releaseCooldownReservation() {
      try {
        await challengeRef.set(
          { lastSentAtMs: cooldownResult.prevLastSentAtMs || 0, updatedAt: FieldValue.serverTimestamp() },
          { merge: true }
        );
      } catch {
        // Best-effort rollback only
      }
    }

    const code = generateEightDigitCode();
    const saltHex = crypto.randomBytes(16).toString("hex");
    const hashHex = hashCode(saltHex, code).toString("hex");
    const expiresAtMs = now + CODE_EXPIRY_MS;
    const cooldownUntilMs = now + RESEND_COOLDOWN_MS;

    const formattedCode = `${code.slice(0, 4)} ${code.slice(4, 8)}`;
    const safeName = escapeHtml(displayName);
    const safeProvider = escapeHtml(providerLabel);

    const textBody = [
      "Instrumentallity DAW Login Verification",
      "",
      `Hi ${displayName},`,
      `Use this 8-digit verification code to complete your ${providerLabel} sign-in:`,
      "",
      code,
      "",
      "This code expires in 10 minutes. If you did not try to sign in, you can safely ignore this e-mail.",
    ].join("\n");

    const htmlBody = `<!DOCTYPE html>
<html>
<body style="margin:0;padding:24px;background:#0F1117;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#F3F4F6;">
  <div style="max-width:480px;margin:0 auto;background:#181B24;border:1px solid #2A3040;border-radius:14px;padding:28px;">
    <div style="font-size:12px;letter-spacing:1.4px;text-transform:uppercase;color:#60A5FA;font-weight:700;margin-bottom:8px;">Instrumentallity DAW</div>
    <h1 style="margin:0 0 12px 0;font-size:20px;line-height:1.3;color:#FFFFFF;">Verify your ${safeProvider} login</h1>
    <p style="margin:0 0 20px 0;font-size:14px;line-height:1.5;color:#CBD5E1;">Hi ${safeName}, enter this 8-digit code in the app to finish signing in:</p>
    <div style="background:#0F1117;border:1px solid #3B82F6;border-radius:10px;padding:18px 16px;text-align:center;margin-bottom:20px;">
      <span style="font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:32px;font-weight:700;letter-spacing:6px;color:#FFFFFF;">${formattedCode}</span>
    </div>
    <p style="margin:0 0 8px 0;font-size:12px;color:#94A3B8;">This code expires in 10 minutes and can only be used once.</p>
    <p style="margin:0;font-size:12px;color:#64748B;">If you didn't request this sign-in, you can ignore this message.</p>
  </div>
</body>
</html>`;

    const fromHeader = resolveFromHeader(
      RESEND_FROM_EMAIL.value() || process.env.RESEND_FROM_EMAIL
    );

    let resendRes;
    try {
      resendRes = await fetch(RESEND_EMAILS_ENDPOINT, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiKey}`,
          "Content-Type": "application/json",
          Accept: "application/json",
          "Idempotency-Key": `${uid}-${now}`,
        },
        body: JSON.stringify({
          from: fromHeader,
          to: [recipientEmail],
          subject: "Your Instrumentallity verification code",
          html: htmlBody,
          text: textBody,
        }),
      });
    } catch {
      await releaseCooldownReservation();
      res.status(502).json({ error: "Network error while contacting Resend." });
      return;
    }

    if (!resendRes.ok) {
      await releaseCooldownReservation();
      let apiMessage = "";
      try {
        const errJson = await resendRes.json();
        apiMessage = String(errJson.message || errJson.name || "");
      } catch {
        apiMessage = "";
      }
      const isDomainRestriction =
        resendRes.status === 403 &&
        /domain|testing emails|verify a domain/i.test(apiMessage);
      const status = resendRes.status === 401 ? 502 : resendRes.status;
      res.status(status).json({
        isDomainRestriction: isDomainRestriction || resendRes.status === 422,
        error: isDomainRestriction
          ? "Resend test mode only allows sending to your verified Resend account e-mail until a sender domain is verified."
          : resendRes.status === 401
            ? "Resend rejected the server API key."
            : resendRes.status === 429
              ? "Too many verification e-mails sent. Please wait a moment and try again."
              : apiMessage || `Failed to send verification code (HTTP ${resendRes.status}).`,
      });
      return;
    }

    await challengeRef.set({
      uid,
      email: recipientEmail,
      saltHex,
      hashHex,
      expiresAtMs,
      lastSentAtMs: now,
      attempts: 0,
      updatedAt: FieldValue.serverTimestamp(),
    });

    res.status(200).json({
      sent: true,
      recipientEmail,
      maskedEmail: maskEmail(recipientEmail),
      expiresAtMs,
      cooldownUntilMs,
    });
  }
);

exports.resendVerificationCode = exports.sendVerificationCode;

exports.resendVerificationCode = exports.sendVerificationCode;

exports.verifyVerificationCode = onRequest(
  {
    region: "us-central1",
    maxInstances: 20,
    timeoutSeconds: 15,
  },
  async (req, res) => {
    setSecurityHeaders(res);
    if (rejectIfWrongMethod(req, res)) return;

    const decoded = await authenticateRequest(req, res);
    if (!decoded) return;

    let body;
    try {
      body = parseJsonBody(req);
    } catch {
      res.status(400).json({ error: "Invalid JSON request body." });
      return;
    }

    const digits = String(body.code || "").replace(/\D/g, "");
    if (!CODE_RE.test(digits)) {
      res.status(400).json({
        status: "invalid",
        error: "Enter all 8 digits from your verification e-mail.",
      });
      return;
    }

    const uid = decoded.uid;
    const now = Date.now();
    const db = getDb();
    const challengeRef = db.collection(CHALLENGES_COLLECTION).doc(uid);
    const verifiedRef = db.collection(VERIFIED_SESSIONS_COLLECTION).doc(uid);

    const outcome = await db.runTransaction(async (tx) => {
      const snap = await tx.get(challengeRef);
      if (!snap.exists) {
        return {
          http: 410,
          payload: {
            status: "expired",
            error: "No active verification code found. Tap Resend Code to get a new one.",
          },
        };
      }

      const data = snap.data() || {};
      const expiresAtMs = Number(data.expiresAtMs || 0);
      const attempts = Number(data.attempts || 0);

      if (now > expiresAtMs) {
        tx.delete(challengeRef);
        return {
          http: 410,
          payload: {
            status: "expired",
            error: "This code has expired. Tap Resend Code to send a fresh 8-digit code.",
          },
        };
      }

      if (attempts >= MAX_ATTEMPTS) {
        tx.delete(challengeRef);
        return {
          http: 429,
          payload: {
            status: "locked",
            error: "Too many incorrect attempts. Tap Resend Code to request a new code.",
          },
        };
      }

      const saltHex = String(data.saltHex || "");
      const hashHex = String(data.hashHex || "");
      if (!saltHex || !hashHex) {
        tx.delete(challengeRef);
        return {
          http: 410,
          payload: {
            status: "expired",
            error: "Verification challenge is unavailable. Please resend a new code.",
          },
        };
      }

      const actualHash = hashCode(saltHex, digits);
      if (safeEqualHex(hashHex, actualHash)) {
        tx.delete(challengeRef);
        tx.set(verifiedRef, {
          uid,
          email: String(data.email || decoded.email || ""),
          verifiedAtMs: now,
          verifiedAt: FieldValue.serverTimestamp(),
        });
        return {
          http: 200,
          payload: {
            status: "verified",
            verified: true,
            verifiedAtMs: now,
          },
        };
      }

      const nextAttempts = attempts + 1;
      if (nextAttempts >= MAX_ATTEMPTS) {
        tx.delete(challengeRef);
        return {
          http: 429,
          payload: {
            status: "locked",
            error: "Too many incorrect attempts. Request a new 8-digit code.",
          },
        };
      }

      tx.update(challengeRef, {
        attempts: nextAttempts,
        updatedAt: FieldValue.serverTimestamp(),
      });
      const remaining = Math.max(1, MAX_ATTEMPTS - nextAttempts);
      return {
        http: 400,
        payload: {
          status: "invalid",
          attemptsRemaining: remaining,
          error: `Incorrect code. ${remaining} attempt${remaining === 1 ? "" : "s"} remaining.`,
        },
      };
    });

    res.status(outcome.http).json(outcome.payload);
  }
);
