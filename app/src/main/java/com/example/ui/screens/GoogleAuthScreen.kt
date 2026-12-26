package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.AuthProviderKind
import com.example.data.AuthProvidersManager
import com.example.data.EmailAuthResult
import com.example.data.ExternalAuthSession
import com.example.data.OAuthLaunchOutcome
import com.example.ui.components.InstrumentallityLogoPlate
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val AUTH_TAG = "GoogleAuth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun safeCreateCredentialManager(context: Context): CredentialManager? {
    return try {
        CredentialManager.create(context)
    } catch (t: Throwable) {
        Log.w(AUTH_TAG, "CredentialManager unavailable on this device: ${t.message}")
        null
    }
}

private fun Activity.isAlive(): Boolean = !isFinishing && !isDestroyed

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
    isStillActive: () -> Boolean = { true }
) {
    val existingUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existingUser != null) {
        if (isStillActive()) onAuthSuccess()
        return
    }
    if (credentialManager == null) {
        if (isStillActive()) onUnauthenticated()
        return
    }
    val activity = context.findActivity()?.takeIf { it.isAlive() } ?: run {
        if (isStillActive()) onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }
    if (clientId == null) {
        if (isStillActive()) onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            if (!isStillActive() || !activity.isAlive()) {
                if (isStillActive()) onUnauthenticated()
                return@launch
            }
            val credResult = withTimeoutOrNull(2500L) {
                credentialManager.getCredential(activity, request)
            }
            if (!isStillActive()) return@launch
            val cred = credResult?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = withTimeoutOrNull(12_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                if (!isStillActive()) return@launch
                if (authResult != null) {
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(AUTH_TAG, "Silent auto sign-in skipped: ${t.message}")
            if (isStillActive()) onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    isStillActive: () -> Boolean = { true }
) {
    if (credentialManager == null) {
        onAuthError("Google Sign-In is unavailable on this device. Please use E-mail Sign-In or Offline Mode.")
        return
    }
    val activity = context.findActivity()?.takeIf { it.isAlive() } ?: run {
        onAuthError("Unable to launch Google Sign-In without an active screen. Please try again.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }
    if (clientId == null) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val credResult = withTimeoutOrNull(60_000L) {
                credentialManager.getCredential(activity, request)
            }
            if (!isStillActive()) return@launch
            if (credResult == null) {
                onAuthError("Google Sign-In timed out. Check your connection or try E-mail Sign-In.")
                return@launch
            }
            val cred = credResult.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = withTimeoutOrNull(15_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                if (!isStillActive()) return@launch
                if (authResult != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("Sign-in timed out contacting Firebase. Please check your internet and try again.")
                }
            } else {
                onAuthError("Unexpected credential type returned by Google.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}")
            if (isStillActive()) onAuthCancelled()
        } catch (_: NoCredentialException) {
            if (isStillActive()) {
                onAuthError("No Google account available on this device. Add an account in Settings, use E-mail Sign-In, or continue Offline.")
            }
        } catch (e: GetCredentialException) {
            Log.e(AUTH_TAG, "Google Credential error: ${e.type} ${e.message}", e)
            if (isStillActive()) {
                onAuthError(e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: "Google Sign-In is unavailable on this device. Try E-mail Sign-In or Offline Mode.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.e(AUTH_TAG, "Google Sign-In failed", t)
            if (isStillActive()) {
                onAuthError(t.localizedMessage?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed. Please try again.")
            }
        }
    }
}

fun signOutFromGoogle(
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                withTimeoutOrNull(3_000L) { onBeforeSignOut() }
                if (credentialManager != null) {
                    withTimeoutOrNull(3_000L) {
                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    }
                }
            } catch (t: Throwable) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${t.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                withContext(Dispatchers.Main.immediate) {
                    onSignOutComplete()
                }
            }
        }
    }
}

@Composable
fun GoogleAuthScreen(
    externalError: String? = null,
    allowAutoSignIn: Boolean = true,
    onDismissExternalError: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    onExternalAuthSuccess: (ExternalAuthSession) -> Unit = {},
    onSkipSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studioColors = LocalStudioColors.current
    val credentialManager = remember(context) { safeCreateCredentialManager(context) }

    var isCheckingSession by remember { mutableStateOf(false) }
    var activeAuthProvider by remember { mutableStateOf<AuthProviderKind?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var didRunAutoSignIn by remember { mutableStateOf(false) }
    var isScreenActive by remember { mutableStateOf(true) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { isScreenActive = false }
    }

    // Inline E-mail sign-in / registration form state
    var showEmailForm by remember { mutableStateOf(false) }
    var isCreateAccountMode by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var producerNameInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Inline setup info card when Discord / Root OAuth client ID is not yet set in AI Studio Secrets
    var setupNotice by remember { mutableStateOf<OAuthLaunchOutcome.NeedsSetup?>(null) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

    LaunchedEffect(externalError) {
        if (!externalError.isNullOrBlank()) {
            errorMessage = externalError
            activeAuthProvider = null
        }
    }

    LaunchedEffect(allowAutoSignIn) {
        if (!allowAutoSignIn || didRunAutoSignIn || activeAuthProvider != null) return@LaunchedEffect
        didRunAutoSignIn = true
        // Only perform instant synchronous check; avoid popping a One-Tap dialog automatically
        // on cold start (which can deadlock/crash emulators and devices without Play Services).
        if (runCatching { Firebase.auth.currentUser }.getOrNull() != null) {
            onAuthSuccess()
        }
    }

    val isBusy = activeAuthProvider != null || isCheckingSession
    val outerScrollState = rememberScrollState()
    val showcaseScrollState = rememberScrollState()
    val authMenuScrollState = rememberScrollState()
    val scrollbarColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val wideLayout = maxWidth >= 620.dp
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .then(
                    if (wideLayout) Modifier.fillMaxHeight()
                    else Modifier
                )
                .border(1.dp, studioColors.gridLine, RoundedCornerShape(6.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (wideLayout) Modifier.fillMaxHeight() else Modifier)
                    .padding(18.dp)
            ) {
                val showcaseContent: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                InstrumentallityLogoPlate(
                                    logoHeight = 28.dp,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.testTag("auth_brand_logo")
                                )
                                Text(
                                    text = "PRO MOBILE DAW • 90+90+90 + 400 BREAKS",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (!wideLayout) {
                                OutlinedButton(
                                    onClick = onSkipSignIn,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("header_skip_sign_in_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Work Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Sign in with Google, Discord, E-mail, or Root to connect your producer identity, Cloud Project Backup, and Live Collaboration.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        AuthFeatureBadge(
                            icon = Icons.Default.CloudDone,
                            title = "Firestore Cloud Sync",
                            subtitle = "Cross-device project storage & instant snapshots"
                        )
                        AuthFeatureBadge(
                            icon = Icons.Default.Group,
                            title = "Live Co-Production",
                            subtitle = "Edit arrangements, MIDI, and mixes together in real time"
                        )
                        AuthFeatureBadge(
                            icon = Icons.Default.AutoAwesome,
                            title = "Gemini AI Mastering",
                            subtitle = "Streamed loudness, 5-band EQ & bus dynamics analysis"
                        )
                        AuthFeatureBadge(
                            icon = Icons.Default.Hub,
                            title = "Virtual Eurorack & HyperPatcher",
                            subtitle = "20 modular racks, 200 modules & Overpower routing"
                        )
                    }
                }

                val authCardContent: @Composable (Modifier, Boolean) -> Unit = { mod, scrollInside ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = mod.border(1.dp, studioColors.borderSubtle, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (scrollInside) Modifier.fillMaxHeight() else Modifier)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // --- 1. PINNED CARD HEADER ---
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "STUDIO WORKSPACE ACCESS",
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Sign in to cloud or continue in offline mode.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (wideLayout) {
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onSkipSignIn,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("quick_offline_mode_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // --- 2. SCROLLABLE MIDDLE CONTAINER ---
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (scrollInside) Modifier.weight(1f) else Modifier)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (scrollInside) {
                                                Modifier
                                                    .drawWithContent {
                                                        drawContent()
                                                        val maxScroll = authMenuScrollState.maxValue
                                                        if (maxScroll > 0 && size.height > 0f) {
                                                            val barWidth = 3.dp.toPx()
                                                            val trackHeight = size.height - 8.dp.toPx()
                                                            if (trackHeight > 0f) {
                                                                val viewportRatio = (size.height / (size.height + maxScroll)).coerceIn(0.18f, 1f)
                                                                val thumbHeight = (trackHeight * viewportRatio).coerceIn(24.dp.toPx().coerceAtMost(trackHeight), trackHeight)
                                                                val progress = (authMenuScrollState.value.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)
                                                                val topOffset = 4.dp.toPx() + (trackHeight - thumbHeight) * progress
                                                                drawRoundRect(
                                                                    color = scrollbarColor,
                                                                    topLeft = Offset(size.width - barWidth - 2.dp.toPx(), topOffset),
                                                                    size = Size(barWidth, thumbHeight),
                                                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    .verticalScroll(authMenuScrollState)
                                                    .testTag("login_menu_scroll")
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(end = if (scrollInside && authMenuScrollState.maxValue > 0) 6.dp else 0.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (errorMessage != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = errorMessage.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    if (infoMessage != null) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = infoMessage.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    // 1. Sign in with Google (Primary full-width button)
                                    Button(
                                        onClick = {
                                            onDismissExternalError()
                                            errorMessage = null
                                            infoMessage = null
                                            setupNotice = null
                                            activeAuthProvider = AuthProviderKind.GOOGLE
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    activeAuthProvider = null
                                                    onAuthSuccess()
                                                },
                                                onAuthError = { msg ->
                                                    activeAuthProvider = null
                                                    errorMessage = msg
                                                },
                                                scope = scope,
                                                onAuthCancelled = {
                                                    activeAuthProvider = null
                                                },
                                                isStillActive = { isScreenActive }
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("google_sign_in_button")
                                    ) {
                                        if (activeAuthProvider == AuthProviderKind.GOOGLE || isCheckingSession) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (isCheckingSession) "Checking Studio Session..." else "Signing in with Google...")
                                        } else {
                                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    // 2 & 3. Discord & Root in clean side-by-side row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onDismissExternalError()
                                                errorMessage = null
                                                infoMessage = null
                                                setupNotice = null
                                                val activity = context.findActivity()
                                                if (activity == null) {
                                                    errorMessage = "Unable to launch Discord Sign-In without an Activity context."
                                                    return@OutlinedButton
                                                }
                                                activeAuthProvider = AuthProviderKind.DISCORD
                                                scope.launch {
                                                    when (val res = AuthProvidersManager.launchDiscordSignIn(activity)) {
                                                        is OAuthLaunchOutcome.LaunchedBrowser -> {
                                                            activeAuthProvider = null
                                                            infoMessage = "Complete authorization in Discord, then return to Instrumentallity."
                                                        }
                                                        is OAuthLaunchOutcome.FirebaseSignedIn -> {
                                                            activeAuthProvider = null
                                                            onAuthSuccess()
                                                        }
                                                        is OAuthLaunchOutcome.NeedsSetup -> {
                                                            activeAuthProvider = null
                                                            setupNotice = res
                                                        }
                                                        is OAuthLaunchOutcome.Error -> {
                                                            activeAuthProvider = null
                                                            errorMessage = res.message
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("discord_sign_in_button")
                                        ) {
                                            if (activeAuthProvider == AuthProviderKind.DISCORD) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Discord...", style = MaterialTheme.typography.labelSmall)
                                            } else {
                                                Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Discord", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                onDismissExternalError()
                                                errorMessage = null
                                                infoMessage = null
                                                setupNotice = null
                                                val activity = context.findActivity()
                                                if (activity == null) {
                                                    errorMessage = "Unable to launch Root Sign-In without an Activity context."
                                                    return@OutlinedButton
                                                }
                                                activeAuthProvider = AuthProviderKind.ROOT
                                                scope.launch {
                                                    when (val res = AuthProvidersManager.launchRootSignIn(activity)) {
                                                        is OAuthLaunchOutcome.LaunchedBrowser -> {
                                                            activeAuthProvider = null
                                                            infoMessage = "Complete authorization in Root, then return to Instrumentallity."
                                                        }
                                                        is OAuthLaunchOutcome.FirebaseSignedIn -> {
                                                            activeAuthProvider = null
                                                            onAuthSuccess()
                                                        }
                                                        is OAuthLaunchOutcome.NeedsSetup -> {
                                                            activeAuthProvider = null
                                                            setupNotice = res
                                                        }
                                                        is OAuthLaunchOutcome.Error -> {
                                                            activeAuthProvider = null
                                                            errorMessage = res.message
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("root_sign_in_button")
                                        ) {
                                            if (activeAuthProvider == AuthProviderKind.ROOT) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Root...", style = MaterialTheme.typography.labelSmall)
                                            } else {
                                                Image(
                                                    painter = painterResource(id = R.drawable.ic_root_logo),
                                                    contentDescription = stringResource(R.string.root_logo_content_description),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("Root", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }

                                    // 4. Sign in with E-mail Toggle
                                    OutlinedButton(
                                        onClick = {
                                            onDismissExternalError()
                                            errorMessage = null
                                            infoMessage = null
                                            setupNotice = null
                                            showEmailForm = !showEmailForm
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("email_sign_in_toggle_button")
                                    ) {
                                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (showEmailForm) "Hide E-mail Sign-In" else "Sign in with E-mail",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    // Expandable E-mail & Password Form
                                    AnimatedVisibility(visible = showEmailForm) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (isCreateAccountMode) "CREATE E-MAIL ACCOUNT" else "E-MAIL SIGN IN",
                                                        fontFamily = ReadexProFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            isCreateAccountMode = !isCreateAccountMode
                                                            errorMessage = null
                                                            infoMessage = null
                                                        }
                                                    ) {
                                                        Text(
                                                            text = if (isCreateAccountMode) "Use Existing Account" else "Create Account",
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                }

                                                if (isCreateAccountMode) {
                                                    OutlinedTextField(
                                                        value = producerNameInput,
                                                        onValueChange = { producerNameInput = it },
                                                        label = { Text("Producer Name") },
                                                        singleLine = true,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("email_producer_name_input")
                                                    )
                                                }

                                                OutlinedTextField(
                                                    value = emailInput,
                                                    onValueChange = { emailInput = it },
                                                    label = { Text("E-mail Address") },
                                                    leadingIcon = {
                                                        Icon(Icons.Default.AlternateEmail, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("email_address_input")
                                                )

                                                OutlinedTextField(
                                                    value = passwordInput,
                                                    onValueChange = { passwordInput = it },
                                                    label = { Text("Password (6+ chars)") },
                                                    singleLine = true,
                                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                                    trailingIcon = {
                                                        IconButton(onClick = { showPassword = !showPassword }) {
                                                            Icon(
                                                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                                contentDescription = if (showPassword) "Hide password" else "Show password"
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("email_password_input")
                                                )

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (!isCreateAccountMode) {
                                                        TextButton(
                                                            onClick = {
                                                                errorMessage = null
                                                                infoMessage = null
                                                                activeAuthProvider = AuthProviderKind.EMAIL
                                                                scope.launch {
                                                                    when (val res = AuthProvidersManager.sendPasswordReset(emailInput)) {
                                                                        is EmailAuthResult.MessageSuccess -> infoMessage = res.message
                                                                        is EmailAuthResult.Failure -> errorMessage = res.message
                                                                        EmailAuthResult.Success -> Unit
                                                                    }
                                                                    activeAuthProvider = null
                                                                }
                                                            },
                                                            enabled = !isBusy
                                                        ) {
                                                            Text("Forgot Password?", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    Spacer(Modifier.weight(1f))
                                                    Button(
                                                        onClick = {
                                                            errorMessage = null
                                                            infoMessage = null
                                                            activeAuthProvider = AuthProviderKind.EMAIL
                                                            scope.launch {
                                                                val res = if (isCreateAccountMode) {
                                                                    AuthProvidersManager.createAccountWithEmail(
                                                                        email = emailInput,
                                                                        password = passwordInput,
                                                                        producerName = producerNameInput
                                                                    )
                                                                } else {
                                                                    AuthProvidersManager.signInWithEmail(
                                                                        email = emailInput,
                                                                        password = passwordInput
                                                                    )
                                                                }
                                                                activeAuthProvider = null
                                                                when (res) {
                                                                    EmailAuthResult.Success -> onAuthSuccess()
                                                                    is EmailAuthResult.MessageSuccess -> infoMessage = res.message
                                                                    is EmailAuthResult.Failure -> errorMessage = res.message
                                                                }
                                                            }
                                                        },
                                                        enabled = !isBusy && emailInput.isNotBlank() && passwordInput.isNotBlank(),
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .testTag("email_submit_button")
                                                    ) {
                                                        if (activeAuthProvider == AuthProviderKind.EMAIL) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(16.dp),
                                                                color = MaterialTheme.colorScheme.onPrimary,
                                                                strokeWidth = 2.dp
                                                            )
                                                            Spacer(Modifier.width(6.dp))
                                                        }
                                                        Text(if (isCreateAccountMode) "Create & Enter" else "Sign In")
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Inline Setup Action Card when Discord / Root OAuth Client ID is unconfigured
                                    setupNotice?.let { notice ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "${notice.provider.label} OAuth Setup Needed",
                                                    fontFamily = ReadexProFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = notice.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (notice.provider == AuthProviderKind.ROOT) {
                                                        OutlinedButton(
                                                            onClick = { AuthProvidersManager.openRootAppOrPlayStore(context) },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("root_app_or_play_button")
                                                        ) {
                                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                text = if (notice.rootAppInstalled) "Open Root App" else "Get Root (Play Store)",
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        }
                                                        OutlinedButton(
                                                            onClick = { AuthProvidersManager.openUrlExternally(context, AuthProvidersManager.ROOT_DEV_PORTAL_URL) },
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Root Dev Portal", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    } else {
                                                        OutlinedButton(
                                                            onClick = { AuthProvidersManager.openUrlExternally(context, AuthProvidersManager.DISCORD_DEV_PORTAL_URL) },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("discord_dev_portal_button")
                                                        ) {
                                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("Discord Dev Portal", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    TextButton(onClick = { setupNotice = null }) {
                                                        Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Scroll helper / chevrons if content overflows
                                    if (scrollInside && authMenuScrollState.maxValue > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (authMenuScrollState.value > 0) {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            authMenuScrollState.animateScrollTo((authMenuScrollState.value - 120).coerceAtLeast(0))
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("login_scroll_up_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowUp,
                                                        contentDescription = "Scroll up",
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (authMenuScrollState.value < authMenuScrollState.maxValue) "More options below" else "End of options",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (authMenuScrollState.value < authMenuScrollState.maxValue) {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            authMenuScrollState.animateScrollTo((authMenuScrollState.value + 120).coerceAtMost(authMenuScrollState.maxValue))
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("login_scroll_down_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Scroll down",
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Legal links: EULA, Privacy Policy, and Terms of Service
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = stringResource(R.string.legal_notice_prefix),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            LegalDocumentType.entries.forEachIndexed { idx, doc ->
                                                if (idx > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .padding(horizontal = 1.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "·",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                val labelRes = when (doc) {
                                                    LegalDocumentType.EULA -> R.string.legal_eula
                                                    LegalDocumentType.PRIVACY_POLICY -> R.string.legal_privacy_policy
                                                    LegalDocumentType.TERMS_OF_SERVICE -> R.string.legal_terms_of_service
                                                }
                                                val btnTag = when (doc) {
                                                    LegalDocumentType.EULA -> "login_eula_button"
                                                    LegalDocumentType.PRIVACY_POLICY -> "login_privacy_policy_button"
                                                    LegalDocumentType.TERMS_OF_SERVICE -> "login_terms_of_service_button"
                                                }
                                                TextButton(
                                                    onClick = { activeLegalDoc = doc },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag(btnTag)
                                                ) {
                                                    Text(
                                                        text = stringResource(labelRes),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = ReadexProFontFamily,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = studioColors.borderSubtle)

                            // --- 3. PINNED ALWAYS-VISIBLE BOTTOM OFFLINE BUTTON ---
                            Button(
                                onClick = onSkipSignIn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("skip_sign_in_button")
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Skip Sign In (Offline Mode)",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Community Invite: Join Our Root Server (below Offline Sign-In)
                            OutlinedButton(
                                onClick = {
                                    AuthProvidersManager.openUrlExternally(
                                        context,
                                        AuthProvidersManager.ROOT_SERVER_INVITE_URL
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("login_join_root_server_button")
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_root_logo),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.join_root_server),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (wideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        showcaseContent(
                            Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .verticalScroll(showcaseScrollState)
                        )
                        authCardContent(
                            Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            true
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(outerScrollState)
                            .testTag("login_menu_scroll"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        showcaseContent(Modifier.fillMaxWidth())
                        authCardContent(Modifier.fillMaxWidth(), false)
                    }
                }
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentsDialog(
            initialDocument = doc,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

@Composable
private fun AuthFeatureBadge(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
