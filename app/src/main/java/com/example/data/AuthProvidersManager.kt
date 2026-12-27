package com.example.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Patterns
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

enum class AuthProviderKind(val label: String) {
    GOOGLE("Google"),
    DISCORD("Discord"),
    EMAIL("E-mail"),
    ROOT("Root"),
    OFFLINE("Offline")
}

@Immutable
data class ExternalAuthSession(
    val provider: AuthProviderKind,
    val userId: String,
    val displayName: String,
    val email: String? = null,
    val handle: String? = null
)

sealed interface OAuthLaunchOutcome {
    data object LaunchedBrowser : OAuthLaunchOutcome
    data class FirebaseSignedIn(val provider: AuthProviderKind) : OAuthLaunchOutcome
    data class NeedsSetup(
        val provider: AuthProviderKind,
        val message: String,
        val rootAppInstalled: Boolean = false
    ) : OAuthLaunchOutcome
    data class Error(val message: String) : OAuthLaunchOutcome
}

sealed interface EmailAuthResult {
    data object Success : EmailAuthResult
    data class MessageSuccess(val message: String) : EmailAuthResult
    data class Failure(val message: String) : EmailAuthResult
}

object AuthProvidersManager {

    const val DISCORD_REDIRECT_URI = "instrumentallity://oauth/discord"
    const val ROOT_REDIRECT_URI = "instrumentallity://oauth/root"

    const val ROOT_PACKAGE_NAME = "com.rootapp.mobile"
    const val ROOT_PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.rootapp.mobile"
    const val ROOT_DEV_PORTAL_URL = "https://dev.rootapp.com"
    const val ROOT_SERVER_INVITE_URL = "https://rootapp.gg/ADNQ6D7WggqM29oUq72e5g"
    const val DISCORD_DEV_PORTAL_URL = "https://discord.com/developers/applications"

    const val SUPER_ADMIN_EMAIL = "linstrumentallity@gmail.com"
    val ADMIN_EMAILS: Set<String> = setOf(
        "linstrumentallity@gmail.com",
        "danloxatgd@gmail.com"
    )

    fun isAdminEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return email.trim().lowercase() in ADMIN_EMAILS
    }

    fun isVerifiedAdmin(user: FirebaseUser?): Boolean {
        if (user == null || !user.isEmailVerified) return false
        return isAdminEmail(user.email)
    }

    fun adminRoleForEmail(email: String?): String {
        return if (email?.trim()?.lowercase() == SUPER_ADMIN_EMAIL) "SUPER_ADMIN" else "STUDIO_ADMIN"
    }

    private const val PREFS_NAME = "auth_providers_prefs"
    private const val KEY_EXT_PROVIDER = "ext_provider"
    private const val KEY_EXT_UID = "ext_uid"
    private const val KEY_EXT_NAME = "ext_name"
    private const val KEY_EXT_EMAIL = "ext_email"
    private const val KEY_EXT_HANDLE = "ext_handle"
    private const val KEY_PENDING_PROVIDER = "pending_oauth_provider"
    private const val KEY_PENDING_VERIFIER = "pending_oauth_verifier"
    private const val KEY_PENDING_STATE = "pending_oauth_state"

    fun loadExternalSession(context: Context): ExternalAuthSession? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val providerName = prefs.getString(KEY_EXT_PROVIDER, null) ?: return null
        val uid = prefs.getString(KEY_EXT_UID, null)?.takeIf { it.isNotBlank() } ?: return null
        val name = prefs.getString(KEY_EXT_NAME, null)?.takeIf { it.isNotBlank() } ?: return null
        val provider = AuthProviderKind.entries.firstOrNull { it.name == providerName } ?: return null
        return ExternalAuthSession(
            provider = provider,
            userId = uid,
            displayName = name,
            email = prefs.getString(KEY_EXT_EMAIL, null),
            handle = prefs.getString(KEY_EXT_HANDLE, null)
        )
    }

    fun saveExternalSession(context: Context, session: ExternalAuthSession) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXT_PROVIDER, session.provider.name)
            .putString(KEY_EXT_UID, session.userId)
            .putString(KEY_EXT_NAME, session.displayName)
            .putString(KEY_EXT_EMAIL, session.email)
            .putString(KEY_EXT_HANDLE, session.handle)
            .apply()
    }

    fun clearExternalSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_EXT_PROVIDER)
            .remove(KEY_EXT_UID)
            .remove(KEY_EXT_NAME)
            .remove(KEY_EXT_EMAIL)
            .remove(KEY_EXT_HANDLE)
            .remove(KEY_PENDING_PROVIDER)
            .remove(KEY_PENDING_VERIFIER)
            .remove(KEY_PENDING_STATE)
            .apply()
    }

    fun isRootAppInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(ROOT_PACKAGE_NAME) != null
        }.getOrDefault(false)
    }

    fun openRootAppOrPlayStore(context: Context) {
        val pm = context.packageManager
        val launchIntent = runCatching { pm.getLaunchIntentForPackage(ROOT_PACKAGE_NAME) }.getOrNull()
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return
        }
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$ROOT_PACKAGE_NAME")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(ROOT_PLAY_STORE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(marketIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
    }

    fun openUrlExternally(context: Context, url: String) {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return
        if (parsed.scheme != "https" && parsed.scheme != "http") return
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun generateStateNonce(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun savePendingPkce(context: Context, provider: AuthProviderKind, verifier: String, state: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_PROVIDER, provider.name)
            .putString(KEY_PENDING_VERIFIER, verifier)
            .putString(KEY_PENDING_STATE, state)
            .apply()
    }

    private fun configuredClientId(rawValue: String, placeholder: String): String {
        val trimmed = rawValue.trim().trim('"')
        return if (
            trimmed.isBlank() ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed == placeholder ||
            trimmed.startsWith("YOUR_", ignoreCase = true)
        ) "" else trimmed
    }

    suspend fun launchDiscordSignIn(activity: Activity): OAuthLaunchOutcome {
        val discordClientId = configuredClientId(BuildConfig.DISCORD_CLIENT_ID, "YOUR_DISCORD_CLIENT_ID")
        if (discordClientId.isNotEmpty()) {
            val verifier = generateCodeVerifier()
            val challenge = generateCodeChallenge(verifier)
            val state = generateStateNonce()
            savePendingPkce(activity, AuthProviderKind.DISCORD, verifier, state)

            val authUri = Uri.parse("https://discord.com/oauth2/authorize").buildUpon()
                .appendQueryParameter("client_id", discordClientId)
                .appendQueryParameter("redirect_uri", DISCORD_REDIRECT_URI)
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("scope", "identify email")
                .appendQueryParameter("code_challenge", challenge)
                .appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("state", state)
                .appendQueryParameter("prompt", "consent")
                .build()
            return try {
                activity.startActivity(Intent(Intent.ACTION_VIEW, authUri))
                OAuthLaunchOutcome.LaunchedBrowser
            } catch (e: Exception) {
                OAuthLaunchOutcome.Error(e.localizedMessage ?: "Unable to open browser for Discord Sign-In.")
            }
        }

        return tryFirebaseOidcProvider(
            activity = activity,
            providerId = "oidc.discord",
            kind = AuthProviderKind.DISCORD,
            setupHint = "Add DISCORD_CLIENT_ID in AI Studio Secrets (Redirect URI: $DISCORD_REDIRECT_URI) or enable 'oidc.discord' in Firebase Authentication."
        )
    }

    suspend fun launchRootSignIn(activity: Activity): OAuthLaunchOutcome {
        val rootClientId = configuredClientId(BuildConfig.ROOT_CLIENT_ID, "YOUR_ROOT_CLIENT_ID")
        val rootInstalled = isRootAppInstalled(activity)
        if (rootClientId.isNotEmpty()) {
            val verifier = generateCodeVerifier()
            val challenge = generateCodeChallenge(verifier)
            val state = generateStateNonce()
            savePendingPkce(activity, AuthProviderKind.ROOT, verifier, state)

            val authUri = Uri.parse("https://rootapp.com/oauth2/authorize").buildUpon()
                .appendQueryParameter("client_id", rootClientId)
                .appendQueryParameter("redirect_uri", ROOT_REDIRECT_URI)
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("scope", "profile email")
                .appendQueryParameter("code_challenge", challenge)
                .appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("state", state)
                .build()
            return try {
                activity.startActivity(Intent(Intent.ACTION_VIEW, authUri))
                OAuthLaunchOutcome.LaunchedBrowser
            } catch (e: Exception) {
                OAuthLaunchOutcome.Error(e.localizedMessage ?: "Unable to launch Root OAuth flow.")
            }
        }

        val outcome = tryFirebaseOidcProvider(
            activity = activity,
            providerId = "oidc.root",
            kind = AuthProviderKind.ROOT,
            setupHint = "Add ROOT_CLIENT_ID in AI Studio Secrets (Redirect URI: $ROOT_REDIRECT_URI) via dev.rootapp.com or enable 'oidc.root' in Firebase Authentication."
        )
        return if (outcome is OAuthLaunchOutcome.NeedsSetup) {
            outcome.copy(rootAppInstalled = rootInstalled)
        } else outcome
    }

    private suspend fun tryFirebaseOidcProvider(
        activity: Activity,
        providerId: String,
        kind: AuthProviderKind,
        setupHint: String
    ): OAuthLaunchOutcome {
        if (activity.isFinishing || activity.isDestroyed) {
            return OAuthLaunchOutcome.Error("Unable to launch ${kind.label} sign-in without an active screen.")
        }
        return try {
            val pending = Firebase.auth.pendingAuthResult
            if (pending != null) {
                val res = withTimeoutOrNull(20_000L) { pending.await() }
                    ?: return OAuthLaunchOutcome.Error("${kind.label} sign-in timed out. Please try again.")
                if (res.user != null) {
                    return OAuthLaunchOutcome.FirebaseSignedIn(kind)
                }
            }
            val provider = OAuthProvider.newBuilder(providerId).build()
            val signInRes = withTimeoutOrNull(25_000L) {
                Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
            } ?: return OAuthLaunchOutcome.Error("${kind.label} sign-in timed out. Please check your connection or try E-mail Sign-In.")
            if (signInRes.user != null) {
                OAuthLaunchOutcome.FirebaseSignedIn(kind)
            } else {
                OAuthLaunchOutcome.Error("${kind.label} sign-in did not complete.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val code = e.errorCode
            if (code == "ERROR_OPERATION_NOT_ALLOWED" || code == "ERROR_INTERNAL_ERROR" ||
                e.message?.contains("not configured", ignoreCase = true) == true ||
                e.message?.contains("provider", ignoreCase = true) == true
            ) {
                OAuthLaunchOutcome.NeedsSetup(provider = kind, message = setupHint)
            } else {
                OAuthLaunchOutcome.Error(e.localizedMessage ?: "${kind.label} sign-in cancelled or failed.")
            }
        } catch (t: Throwable) {
            val msg = t.message.orEmpty()
            if (msg.contains("cancel", ignoreCase = true)) {
                OAuthLaunchOutcome.Error("${kind.label} sign-in cancelled.")
            } else {
                OAuthLaunchOutcome.NeedsSetup(provider = kind, message = setupHint)
            }
        }
    }

    suspend fun handleOAuthRedirectUri(context: Context, uri: Uri): Result<ExternalAuthSession> = withContext(Dispatchers.IO) {
        try {
            if (uri.scheme != "instrumentallity" || uri.host != "oauth") {
                return@withContext Result.failure(IllegalArgumentException("Unsupported OAuth redirect URI"))
            }
            val err = uri.getQueryParameter("error_description") ?: uri.getQueryParameter("error")
            if (!err.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("Authorization declined: $err"))
            }
            val code = uri.getQueryParameter("code")
                ?: return@withContext Result.failure(IllegalStateException("Missing OAuth authorization code"))
            val returnedState = uri.getQueryParameter("state")

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val expectedState = prefs.getString(KEY_PENDING_STATE, null)
            val verifier = prefs.getString(KEY_PENDING_VERIFIER, null)
            val pendingProviderName = prefs.getString(KEY_PENDING_PROVIDER, null)

            if (expectedState.isNullOrBlank() || returnedState != expectedState || verifier.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("OAuth session state mismatch — please try signing in again."))
            }

            prefs.edit()
                .remove(KEY_PENDING_STATE)
                .remove(KEY_PENDING_VERIFIER)
                .remove(KEY_PENDING_PROVIDER)
                .apply()

            val path = uri.path.orEmpty().lowercase()
            val provider = when {
                path.contains("discord") || pendingProviderName == AuthProviderKind.DISCORD.name -> AuthProviderKind.DISCORD
                path.contains("root") || pendingProviderName == AuthProviderKind.ROOT.name -> AuthProviderKind.ROOT
                else -> return@withContext Result.failure(IllegalStateException("Unknown OAuth provider path"))
            }

            val session = when (provider) {
                AuthProviderKind.DISCORD -> exchangeDiscordPkceToken(code, verifier)
                AuthProviderKind.ROOT -> exchangeRootPkceToken(code, verifier)
                else -> error("Unsupported OAuth provider")
            }
            saveExternalSession(context, session)
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun exchangeDiscordPkceToken(code: String, codeVerifier: String): ExternalAuthSession {
        val clientId = configuredClientId(BuildConfig.DISCORD_CLIENT_ID, "YOUR_DISCORD_CLIENT_ID")
        require(clientId.isNotEmpty()) { "DISCORD_CLIENT_ID is not configured." }

        val tokenBody = formPost(
            endpoint = "https://discord.com/api/oauth2/token",
            params = mapOf(
                "client_id" to clientId,
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to DISCORD_REDIRECT_URI,
                "code_verifier" to codeVerifier
            )
        )
        val tokenJson = JSONObject(tokenBody)
        val accessToken = tokenJson.optString("access_token").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Discord did not return an access token.")

        val userBody = authorizedGet("https://discord.com/api/users/@me", accessToken)
        val userJson = JSONObject(userBody)
        val userId = userJson.optString("id").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Unable to read Discord user profile.")
        val globalName = userJson.optString("global_name").takeIf { it.isNotBlank() }
        val username = userJson.optString("username").takeIf { it.isNotBlank() } ?: "Discord Producer"
        val email = userJson.optString("email").takeIf { it.isNotBlank() }

        return ExternalAuthSession(
            provider = AuthProviderKind.DISCORD,
            userId = "discord_$userId",
            displayName = globalName ?: username,
            email = email,
            handle = "@$username"
        )
    }

    private fun exchangeRootPkceToken(code: String, codeVerifier: String): ExternalAuthSession {
        val clientId = configuredClientId(BuildConfig.ROOT_CLIENT_ID, "YOUR_ROOT_CLIENT_ID")
        require(clientId.isNotEmpty()) { "ROOT_CLIENT_ID is not configured." }

        val tokenBody = formPost(
            endpoint = "https://rootapp.com/oauth2/token",
            params = mapOf(
                "client_id" to clientId,
                "grant_type" to "authorization_code",
                "code" to code,
                "redirect_uri" to ROOT_REDIRECT_URI,
                "code_verifier" to codeVerifier
            )
        )
        val tokenJson = JSONObject(tokenBody)
        val accessToken = tokenJson.optString("access_token").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Root did not return an access token.")

        val profileJson = runCatching {
            JSONObject(authorizedGet("https://api.rootapp.com/v1/users/@me", accessToken))
        }.getOrElse { tokenJson }

        val userId = profileJson.optString("id")
            .ifBlank { profileJson.optString("sub") }
            .ifBlank { "root_user" }
        val displayName = profileJson.optString("displayName")
            .ifBlank { profileJson.optString("username") }
            .ifBlank { "Root Producer" }
        val email = profileJson.optString("email").takeIf { it.isNotBlank() }
        val username = profileJson.optString("username").takeIf { it.isNotBlank() }

        return ExternalAuthSession(
            provider = AuthProviderKind.ROOT,
            userId = "root_$userId",
            displayName = displayName,
            email = email,
            handle = username?.let { "@$it" }
        )
    }

    private fun formPost(endpoint: String, params: Map<String, String>): String {
        val encoded = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(encoded) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("OAuth token exchange failed ($code)")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun authorizedGet(endpoint: String, accessToken: String): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("OAuth user profile fetch failed ($code)")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    suspend fun signInWithEmail(email: String, password: String): EmailAuthResult {
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return EmailAuthResult.Failure("Please enter a valid e-mail address.")
        }
        if (password.length < 6) {
            return EmailAuthResult.Failure("Password must be at least 6 characters.")
        }
        return try {
            val res = withTimeoutOrNull(15_000L) {
                Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            } ?: return EmailAuthResult.Failure("E-mail sign-in timed out. Check your internet connection and try again.")
            if (res.user != null) EmailAuthResult.Success
            else EmailAuthResult.Failure("E-mail sign-in did not complete.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            EmailAuthResult.Failure(mapFirebaseEmailError(e))
        } catch (t: Throwable) {
            EmailAuthResult.Failure(t.localizedMessage ?: "E-mail sign-in failed.")
        }
    }

    suspend fun createAccountWithEmail(
        email: String,
        password: String,
        producerName: String
    ): EmailAuthResult {
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return EmailAuthResult.Failure("Please enter a valid e-mail address.")
        }
        if (password.length < 6) {
            return EmailAuthResult.Failure("Password must be at least 6 characters.")
        }
        return try {
            val result = withTimeoutOrNull(15_000L) {
                Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            } ?: return EmailAuthResult.Failure("Account creation timed out. Check your internet connection and try again.")
            val resolvedName = producerName.trim().ifBlank { cleanEmail.substringBefore("@") }
            result.user?.let { user ->
                runCatching {
                    withTimeoutOrNull(5_000L) {
                        user.updateProfile(
                            UserProfileChangeRequest.Builder()
                                .setDisplayName(resolvedName)
                                .build()
                        ).await()
                    }
                }
            }
            EmailAuthResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            EmailAuthResult.Failure(mapFirebaseEmailError(e))
        } catch (t: Throwable) {
            EmailAuthResult.Failure(t.localizedMessage ?: "Account creation failed.")
        }
    }

    suspend fun sendPasswordReset(email: String): EmailAuthResult {
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return EmailAuthResult.Failure("Enter your e-mail address above to receive a reset link.")
        }
        return try {
            val sent = withTimeoutOrNull(15_000L) {
                Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
                true
            } ?: return EmailAuthResult.Failure("Password reset request timed out. Check your connection and try again.")
            if (sent) EmailAuthResult.MessageSuccess("Password reset e-mail sent to $cleanEmail.")
            else EmailAuthResult.Failure("Could not send password reset e-mail.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            EmailAuthResult.Failure(mapFirebaseEmailError(e))
        } catch (t: Throwable) {
            EmailAuthResult.Failure(t.localizedMessage ?: "Could not send password reset e-mail.")
        }
    }

    private fun mapFirebaseEmailError(e: FirebaseAuthException): String {
        return when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "E-mail sign-in is not yet enabled in Firebase Console -> Authentication -> Sign-in method -> Email/Password."
            "ERROR_INVALID_EMAIL" -> "Invalid e-mail address format."
            "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD" ->
                "Incorrect e-mail or password. Tap Create Account if you are new."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this e-mail already exists. Switch to Sign In."
            "ERROR_WEAK_PASSWORD" -> "Please choose a stronger password (at least 6 characters)."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
            else -> e.localizedMessage ?: "Authentication failed (${e.errorCode})."
        }
    }
}
