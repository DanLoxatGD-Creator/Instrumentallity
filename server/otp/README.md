# Server-Side 8-Digit Verification Code (Firebase Cloud Functions v2)

This folder implements the server-side backend for Instrumentallity's 8-digit Resend login verification codes so the secret code and `RESEND_API_KEY` never ship inside the Android APK.

## What Stays Strictly on the Server
- `RESEND_API_KEY` and `RESEND_FROM_EMAIL` (stored in Firebase Secret Manager, never bundled in the APK).
- Cryptographically random 8-digit code generation (`crypto.randomInt`), per-challenge random salt, and `scrypt` hashing.
- Transactional enforcement in Firestore (`otp_challenges/{uid}`, denied to all clients by `firestore.rules` default-deny):
  - 30-second resend cooldown
  - 10-minute expiration
  - 5-attempt brute-force lockout
  - Single-use deletion immediately after verification
- Constant-time comparison (`crypto.timingSafeEqual`) and Firebase ID token verification (`Authorization: Bearer <token>`).

## Deploy Steps
1. Install dependencies:
   ```bash
   cd server/otp
   npm install
   ```
2. Set the server secrets in Firebase Secret Manager:
   ```bash
   firebase functions:secrets:set RESEND_API_KEY
   firebase functions:secrets:set RESEND_FROM_EMAIL
   ```
3. Deploy the three HTTPS functions:
   ```bash
   firebase deploy --only functions:sendVerificationCode,functions:resendVerificationCode,functions:verifyVerificationCode
   ```
   *(If deploying via a separate `firebase.json`, point `"functions": [{ "source": "server/otp" }]`.)*
4. Copy the HTTPS base URL (for example `https://us-central1-<PROJECT_ID>.cloudfunctions.net`) into **AI Studio Secrets** as:
   ```
   VERIFICATION_API_BASE_URL=https://us-central1-<PROJECT_ID>.cloudfunctions.net
   ```
5. The Android app no longer uses `RESEND_API_KEY` or `RESEND_FROM_EMAIL`—both stay strictly on the server in Firebase Secret Manager.
