package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.coroutines.resume

sealed interface VerificationSendResult {
    data class Sent(
        val maskedEmail: String,
        val recipientEmail: String,
        val expiresAtMs: Long,
        val cooldownUntilMs: Long
    ) : VerificationSendResult

    data class NeedsConfig(
        val message: String
    ) : VerificationSendResult

    data class Error(
        val message: String,
        val isDomainRestriction: Boolean = false
    ) : VerificationSendResult
}

sealed interface VerificationCheckResult {
    data object Verified : VerificationCheckResult
    data class Invalid(
        val attemptsRemaining: Int,
        val message: String
    ) : VerificationCheckResult
    data class Expired(val message: String) : VerificationCheckResult
    data class Locked(val message: String) : VerificationCheckResult
}

@Immutable
data class VerificationChallengeSnapshot(
    val recipientEmail: String,
    val maskedEmail: String,
    val expiresAtMs: Long,
    val cooldownUntilMs: Long,
    val attemptsUsed: Int,
    val maxAttempts: Int
)

/**
 * Server-only client for 8-digit one-time login verification codes.
 * All code generation, Resend API delivery, resending, cooldown enforcement,
 * scrypt hashing, attempt lockouts, and constant-time verification execute
 * exclusively on the backend (see server/otp/). No Resend API key, email
 * template, OTP code, salt, or hash ever lives on the Android device.
 */
object ResendVerificationManager {

    const val CODE_LENGTH = 8
    const val CODE_EXPIRY_MS = 10L * 60L * 1000L
    const val RESEND_COOLDOWN_MS = 30L * 1000L
    const val MAX_ATTEMPTS = 5

    const val RESEND_HOME_URL = "https://resend.com/"
    const val RESEND_API_KEYS_URL = "https://resend.com/api-keys"
    const val RESEND_DOMAINS_URL = "https://resend.com/domains"

    private const val SERVER_SEND_PATH = "/sendVerificationCode"
    private const val SERVER_RESEND_PATH = "/resendVerificationCode"
    private const val SERVER_VERIFY_PATH = "/verifyVerificationCode"

    private const val PREFS_NAME = "login_verification_prefs"
    private const val KEY_VERIFIED_SESSION = "verified_login_session_key"
    private const val KEY_CHALLENGE_SESSION = "challenge_session_key"
    private const val KEY_CHALLENGE_EMAIL = "challenge_email"
    private const val KEY_CHALLENGE_MASKED_EMAIL = "challenge_masked_email"
    private const val KEY_CHALLENGE_EXPIRES_AT = "challenge_expires_at"
    private const val KEY_CHALLENGE_COOLDOWN_UNTIL = "challenge_cooldown_until"

    fun isServerModeConfigured(): Boolean = readConfiguredServerUrl() != null

    fun isVerificationConfigured(): Boolean = isServerModeConfigured()

    fun readConfiguredServerUrl(): String? {
        val raw = runCatching { BuildConfig.VERIFICATION_API_BASE_URL }.getOrDefault("")
            .trim()
            .trim('"')
            .trimEnd('/')
        if (
            raw.isBlank() ||
            raw.equals("unknown", ignoreCase = true) ||
            raw.startsWith("YOUR_", ignoreCase = true)
        ) return null
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
        if (!"https".equals(uri.scheme, ignoreCase = true) || uri.host.isNullOrBlank()) return null
        return raw
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    fun maskEmail(email: String): String {
        val trimmed = email.trim()
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 0 || atIdx == trimmed.lastIndex) return trimmed
        val local = trimmed.substring(0, atIdx)
        val domain = trimmed.substring(atIdx + 1)
        val maskedLocal = when {
            local.length <= 2 -> "${local.first()}*"
            else -> "${local.take(2)}${"*".repeat((local.length - 3).coerceIn(1, 5))}${local.last()}"
        }
        return "$maskedLocal@$domain"
    }

    fun loadVerifiedSessionKey(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_VERIFIED_SESSION, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun isSessionVerified(context: Context, sessionKey: String): Boolean {
        if (sessionKey.isBlank()) return false
        return loadVerifiedSessionKey(context) == sessionKey
    }

    fun markSessionVerified(context: Context, sessionKey: String) {
        if (sessionKey.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_VERIFIED_SESSION, sessionKey)
            .remove(KEY_CHALLENGE_SESSION)
            .remove(KEY_CHALLENGE_EMAIL)
            .remove(KEY_CHALLENGE_MASKED_EMAIL)
            .remove(KEY_CHALLENGE_EXPIRES_AT)
            .remove(KEY_CHALLENGE_COOLDOWN_UNTIL)
            .apply()
    }

    fun clearVerifiedSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_VERIFIED_SESSION)
            .remove(KEY_CHALLENGE_SESSION)
            .remove(KEY_CHALLENGE_EMAIL)
            .remove(KEY_CHALLENGE_MASKED_EMAIL)
            .remove(KEY_CHALLENGE_EXPIRES_AT)
            .remove(KEY_CHALLENGE_COOLDOWN_UNTIL)
            .apply()
    }

    fun getChallengeSnapshot(context: Context, sessionKey: String): VerificationChallengeSnapshot? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedSession = prefs.getString(KEY_CHALLENGE_SESSION, null) ?: return null
        if (storedSession != sessionKey) return null
        val email = prefs.getString(KEY_CHALLENGE_EMAIL, null) ?: return null
        val masked = prefs.getString(KEY_CHALLENGE_MASKED_EMAIL, null) ?: maskEmail(email)
        val expiresAt = prefs.getLong(KEY_CHALLENGE_EXPIRES_AT, 0L)
        val cooldownUntil = prefs.getLong(KEY_CHALLENGE_COOLDOWN_UNTIL, 0L)
        return VerificationChallengeSnapshot(
            recipientEmail = email,
            maskedEmail = masked,
            expiresAtMs = expiresAt,
            cooldownUntilMs = cooldownUntil,
            attemptsUsed = 0,
            maxAttempts = MAX_ATTEMPTS
        )
    }

    fun openExternalUrl(context: Context, url: String) {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return
        if (!"https".equals(parsed.scheme, ignoreCase = true) &&
            !"http".equals(parsed.scheme, ignoreCase = true)
        ) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun sendVerificationCode(
        context: Context,
        sessionKey: String,
        recipientEmail: String,
        providerLabel: String,
        displayName: String,
        isResend: Boolean = false
    ): VerificationSendResult {
        val cleanEmail = recipientEmail.trim().lowercase(Locale.US)
        if (!isValidEmail(cleanEmail)) {
            return VerificationSendResult.Error(
                "Please enter a valid e-mail address to receive your 8-digit code."
            )
        }

        val serverBaseUrl = readConfiguredServerUrl()
            ?: return VerificationSendResult.NeedsConfig(
                "Verification and Resend run strictly on the server. Deploy server/otp/ and set VERIFICATION_API_BASE_URL in AI Studio Secrets."
            )

        val idToken = fetchFirebaseIdToken()
            ?: return VerificationSendResult.Error(
                "Sign in with a Firebase account to request a server-verified 8-digit code."
            )

        val endpointPath = if (isResend) SERVER_RESEND_PATH else SERVER_SEND_PATH
        val payload = JSONObject().apply {
            put("email", cleanEmail)
            put("providerLabel", providerLabel)
            put("displayName", displayName)
            put("isResend", isResend)
        }.toString()

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$serverBaseUrl$endpointPath").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $idToken")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }
                OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { it.write(payload) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = runCatching {
                    if (body.isNotBlank()) JSONObject(body) else JSONObject()
                }.getOrDefault(JSONObject())

                if (status in 200..299 && json.optBoolean("sent", false)) {
                    val now = System.currentTimeMillis()
                    val resolvedEmail = json.optString("recipientEmail").ifBlank { cleanEmail }
                    val masked = json.optString("maskedEmail").ifBlank { maskEmail(resolvedEmail) }
                    val expiresAt = json.optLong("expiresAtMs", now + CODE_EXPIRY_MS)
                    val cooldownUntil = json.optLong("cooldownUntilMs", now + RESEND_COOLDOWN_MS)
                    // Persist UI countdown metadata only; zero code/salt/hash ever touches the device.
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_CHALLENGE_SESSION, sessionKey)
                        .putString(KEY_CHALLENGE_EMAIL, resolvedEmail)
                        .putString(KEY_CHALLENGE_MASKED_EMAIL, masked)
                        .putLong(KEY_CHALLENGE_EXPIRES_AT, expiresAt)
                        .putLong(KEY_CHALLENGE_COOLDOWN_UNTIL, cooldownUntil)
                        .apply()
                    VerificationSendResult.Sent(
                        maskedEmail = masked,
                        recipientEmail = resolvedEmail,
                        expiresAtMs = expiresAt,
                        cooldownUntilMs = cooldownUntil
                    )
                } else if (json.optBoolean("needsConfig", false)) {
                    VerificationSendResult.NeedsConfig(
                        json.optString("error").ifBlank { "Server verification secret is not configured yet." }
                    )
                } else {
                    VerificationSendResult.Error(
                        message = json.optString("error")
                            .ifBlank { "Failed to send verification code (HTTP $status)." },
                        isDomainRestriction = json.optBoolean("isDomainRestriction", false)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                VerificationSendResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Network error while contacting the verification server."
                )
            } finally {
                connection?.disconnect()
            }
        }
    }

    suspend fun verifyCode(
        context: Context,
        sessionKey: String,
        inputCode: String
    ): VerificationCheckResult {
        val digits = inputCode.filter { it.isDigit() }
        if (digits.length != CODE_LENGTH) {
            return VerificationCheckResult.Invalid(
                attemptsRemaining = MAX_ATTEMPTS,
                message = "Enter all 8 digits from your verification e-mail."
            )
        }

        val serverBaseUrl = readConfiguredServerUrl()
            ?: return VerificationCheckResult.Expired(
                "Verification server is not configured. Set VERIFICATION_API_BASE_URL in AI Studio Secrets."
            )

        val idToken = fetchFirebaseIdToken()
            ?: return VerificationCheckResult.Expired("Authentication expired. Please sign in again.")

        val payload = JSONObject().put("code", digits).toString()

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$serverBaseUrl$SERVER_VERIFY_PATH").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $idToken")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }
                OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { it.write(payload) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = runCatching {
                    if (body.isNotBlank()) JSONObject(body) else JSONObject()
                }.getOrDefault(JSONObject())

                if (status in 200..299 && json.optBoolean("verified", false)) {
                    markSessionVerified(context, sessionKey)
                    return@withContext VerificationCheckResult.Verified
                }

                val errorMsg = json.optString("error")
                when (json.optString("status")) {
                    "expired" -> {
                        clearChallengeMetadata(context)
                        VerificationCheckResult.Expired(
                            errorMsg.ifBlank { "This code has expired. Tap Resend Code to request a fresh 8-digit code." }
                        )
                    }
                    "locked" -> {
                        clearChallengeMetadata(context)
                        VerificationCheckResult.Locked(
                            errorMsg.ifBlank { "Too many incorrect attempts. Tap Resend Code to request a new code." }
                        )
                    }
                    else -> {
                        val remaining = json.optInt("attemptsRemaining", MAX_ATTEMPTS).coerceAtLeast(0)
                        VerificationCheckResult.Invalid(
                            attemptsRemaining = remaining,
                            message = errorMsg.ifBlank { "Incorrect code. Please check your e-mail and try again." }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                VerificationCheckResult.Invalid(
                    attemptsRemaining = MAX_ATTEMPTS,
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Network error while verifying code with server."
                )
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun clearChallengeMetadata(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CHALLENGE_SESSION)
            .remove(KEY_CHALLENGE_EMAIL)
            .remove(KEY_CHALLENGE_MASKED_EMAIL)
            .remove(KEY_CHALLENGE_EXPIRES_AT)
            .remove(KEY_CHALLENGE_COOLDOWN_UNTIL)
            .apply()
    }

    private suspend fun fetchFirebaseIdToken(): String? = suspendCancellableCoroutine { cont ->
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        user.getIdToken(false).addOnCompleteListener { task ->
            if (cont.isActive) {
                cont.resume(if (task.isSuccessful) task.result?.token else null)
            }
        }
    }
}
