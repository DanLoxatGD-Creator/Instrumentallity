package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.catalog.StudioCatalog
import com.example.data.AuthProvidersManager
import com.example.data.DrumsetStorage
import com.example.data.EmailAuthResult
import com.example.data.ExternalAuthSession
import com.example.data.FirestoreProjectRepository
import com.example.data.NetworkConnectivityMonitor
import com.example.data.ProfileCustomizationStorage
import com.example.data.ResendVerificationManager
import com.example.data.TexturePackStorage
import com.example.data.UserProfileCustomization
import com.example.firebase.configureAppCheck
import com.example.model.CustomDrumset
import com.example.model.DrumVoiceRole
import com.example.model.ExportFormat
import com.example.model.StudioTab
import com.example.model.SyncMode
import com.example.model.TrackType
import com.example.ui.components.DawLaunchSplashOverlay
import com.example.ui.screens.AdminConsoleDialog
import com.example.ui.screens.AiMasterScreen
import com.example.ui.screens.ArrangementScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DrumSequencerScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.LoginVerificationScreen
import com.example.ui.screens.MixerScreen
import com.example.ui.screens.MultiFormatExportDialog
import com.example.ui.screens.NewProjectDialog
import com.example.ui.screens.PatcherScreen
import com.example.ui.screens.PianoRollScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SlicerScreen
import com.example.ui.screens.SongMakerScreen
import com.example.ui.screens.SoundfontPlayerScreen
import com.example.ui.screens.StudioNavigationRail
import com.example.ui.screens.StudioTransportBar
import com.example.ui.screens.VisualizerScreen
import com.example.ui.screens.signOutFromGoogle
import com.example.ui.theme.PulseDawTheme
import com.example.ui.theme.StudioThemePreset
import com.example.ui.viewmodel.CloudCollabViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var incomingProjectUri by mutableStateOf<Uri?>(null)
    private var incomingOAuthUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            )
        }
        // Step 1: Configure App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        captureIncomingUri(intent)
        runCatching { enableEdgeToEdge() }
        setContent {
            InstrumentallityRoot(
                incomingFileUri = incomingProjectUri,
                onConsumeIncomingFileUri = { incomingProjectUri = null },
                incomingOAuthUri = incomingOAuthUri,
                onConsumeIncomingOAuthUri = { incomingOAuthUri = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIncomingUri(intent)
    }

    private fun captureIncomingUri(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                if (uri.scheme == "instrumentallity" && uri.host == "oauth") {
                    incomingOAuthUri = uri
                } else {
                    incomingProjectUri = uri
                }
            }
        }
    }
}

@Composable
fun InstrumentallityRoot(
    incomingFileUri: Uri? = null,
    onConsumeIncomingFileUri: () -> Unit = {},
    incomingOAuthUri: Uri? = null,
    onConsumeIncomingOAuthUri: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    val authPrefs = remember(context) {
        context.getSharedPreferences("auth_prefs", android.content.Context.MODE_PRIVATE)
    }
    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var externalSession by remember {
        mutableStateOf(runCatching { AuthProvidersManager.loadExternalSession(context) }.getOrNull())
    }
    var externalAuthError by remember { mutableStateOf<String?>(null) }
    var skippedSignIn by remember {
        mutableStateOf(authPrefs.getBoolean("skip_sign_in", false))
    }
    var verifiedSessionKey by remember {
        mutableStateOf(ResendVerificationManager.loadVerifiedSessionKey(context))
    }

    LaunchedEffect(incomingOAuthUri) {
        val oauthUri = incomingOAuthUri ?: return@LaunchedEffect
        val result = AuthProvidersManager.handleOAuthRedirectUri(context, oauthUri)
        result.fold(
            onSuccess = { session ->
                // Every fresh external login requires a new 8-digit Resend code
                ResendVerificationManager.clearVerifiedSession(context)
                verifiedSessionKey = null
                externalSession = session
                externalAuthError = null
                skippedSignIn = false
                authPrefs.edit().putBoolean("skip_sign_in", false).apply()
            },
            onFailure = { err ->
                externalAuthError = err.localizedMessage ?: "OAuth sign-in callback failed."
            }
        )
        onConsumeIncomingOAuthUri()
    }

    DisposableEffect(Unit) {
        val authInstance = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = runCatching { auth.currentUser }.getOrNull()
            currentUser = user
            if (user != null) {
                skippedSignIn = false
                externalAuthError = null
                authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                if (verifiedSessionKey != null && verifiedSessionKey != user.uid) {
                    ResendVerificationManager.clearVerifiedSession(context)
                    verifiedSessionKey = null
                }
            } else if (externalSession == null && verifiedSessionKey != null) {
                ResendVerificationManager.clearVerifiedSession(context)
                verifiedSessionKey = null
            }
        }
        authInstance?.addAuthStateListener(listener)
        onDispose { authInstance?.removeAuthStateListener(listener) }
    }

    var showDawLaunchOverlay by rememberSaveable { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        val ext = externalSession
        val isFirebaseSignedIn = user != null
        val isAuthenticatedAccount = isFirebaseSignedIn || ext != null
        val uid = user?.uid.orEmpty()
        val authProviderLabel = when {
            user != null -> if (runCatching { user.providerData.any { it.providerId == "password" } }.getOrDefault(false)) "E-mail" else "Google"
            ext != null -> ext.provider.label
            else -> "Offline"
        }
        val sessionKey = when {
            isFirebaseSignedIn -> uid
            ext != null -> ext.userId
            else -> "offline_guest"
        }
        val resolvedDisplayName = runCatching { user?.displayName?.takeIf { it.isNotBlank() } }.getOrNull()
            ?: runCatching { user?.email?.substringBefore("@") }.getOrNull()
            ?: ext?.displayName
            ?: "Offline Producer"
        val resolvedEmail = runCatching { user?.email }.getOrNull() ?: ext?.email ?: ext?.handle
        val verifiedTargetEmail = runCatching { user?.email?.takeIf { ResendVerificationManager.isValidEmail(it) } }.getOrNull()
            ?: ext?.email?.takeIf { ResendVerificationManager.isValidEmail(it) }

        if (!isAuthenticatedAccount && !skippedSignIn) {
            PulseDawTheme {
                GoogleAuthScreen(
                    externalError = externalAuthError,
                    allowAutoSignIn = !showDawLaunchOverlay,
                    onDismissExternalError = { externalAuthError = null },
                    onAuthSuccess = {
                        val nextUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                        val nextUid = nextUser?.uid
                        if (nextUid != null && verifiedSessionKey != null && verifiedSessionKey != nextUid) {
                            ResendVerificationManager.clearVerifiedSession(context)
                            verifiedSessionKey = null
                        }
                        skippedSignIn = false
                        externalAuthError = null
                        authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                        currentUser = nextUser
                    },
                    onExternalAuthSuccess = { session ->
                        if (verifiedSessionKey != null && verifiedSessionKey != session.userId) {
                            ResendVerificationManager.clearVerifiedSession(context)
                            verifiedSessionKey = null
                        }
                        externalSession = session
                        externalAuthError = null
                        skippedSignIn = false
                        authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                    },
                    onSkipSignIn = {
                        skippedSignIn = true
                        authPrefs.edit().putBoolean("skip_sign_in", true).apply()
                    }
                )
            }
        } else if (isAuthenticatedAccount && verifiedSessionKey != sessionKey) {
            PulseDawTheme {
                LoginVerificationScreen(
                    sessionKey = sessionKey,
                    providerLabel = authProviderLabel,
                    displayName = resolvedDisplayName,
                    initialEmail = verifiedTargetEmail,
                    onVerified = {
                        ResendVerificationManager.markSessionVerified(context, sessionKey)
                        verifiedSessionKey = sessionKey
                    },
                    onCancelSignOut = {
                        ResendVerificationManager.clearVerifiedSession(context)
                        verifiedSessionKey = null
                        AuthProvidersManager.clearExternalSession(context)
                        externalSession = null
                        externalAuthError = null
                        if (isFirebaseSignedIn) {
                            signOutFromGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    skippedSignIn = false
                                    authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                                    currentUser = Firebase.auth.currentUser
                                }
                            )
                        } else {
                            skippedSignIn = false
                            authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                        }
                    }
                )
            }
        } else {
            key(sessionKey) {
                val studioViewModel: StudioViewModel = viewModel(key = "studio_$sessionKey")
                val cloudViewModel: CloudCollabViewModel = viewModel(
                    key = "cloud_$sessionKey",
                    factory = viewModelFactory {
                        initializer {
                            val safeIsAdmin = if (isFirebaseSignedIn) {
                                runCatching {
                                    AuthProvidersManager.isVerifiedAdmin(Firebase.auth.currentUser)
                                }.getOrDefault(false)
                            } else {
                                false
                            }
                            CloudCollabViewModel(
                                cloudRepo = FirestoreProjectRepository(context.applicationContext),
                                currentUserId = uid,
                                hybridPrefs = context.applicationContext.getSharedPreferences(
                                    "hybrid_sync_prefs",
                                    android.content.Context.MODE_PRIVATE
                                ),
                                isVerifiedAdmin = safeIsAdmin
                            )
                        }
                    }
                )
                PulseDawApp(
                    viewModel = studioViewModel,
                    cloudViewModel = cloudViewModel,
                    currentUserId = uid,
                    userDisplayName = resolvedDisplayName,
                    userEmail = resolvedEmail,
                    isSignedIn = isFirebaseSignedIn,
                    authProviderLabel = authProviderLabel,
                    launchSplashActive = showDawLaunchOverlay,
                    incomingFileUri = incomingFileUri,
                    onConsumeIncomingFileUri = onConsumeIncomingFileUri,
                    onSignOut = {
                        ResendVerificationManager.clearVerifiedSession(context)
                        verifiedSessionKey = null
                        AuthProvidersManager.clearExternalSession(context)
                        externalSession = null
                        externalAuthError = null
                        if (isFirebaseSignedIn) {
                            signOutFromGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeSignOut = { cloudViewModel.detachActiveCollab() },
                                onSignOutComplete = {
                                    skippedSignIn = false
                                    authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                                    currentUser = Firebase.auth.currentUser
                                }
                            )
                        } else {
                            skippedSignIn = false
                            authPrefs.edit().putBoolean("skip_sign_in", false).apply()
                        }
                    }
                )
            }
        }

        if (showDawLaunchOverlay) {
            PulseDawTheme {
                DawLaunchSplashOverlay(
                    onFinished = { showDawLaunchOverlay = false }
                )
            }
        }
    }
}

@Composable
fun PulseDawApp(
    viewModel: StudioViewModel,
    cloudViewModel: CloudCollabViewModel,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    isSignedIn: Boolean = true,
    authProviderLabel: String = if (isSignedIn) "Google" else "Offline",
    launchSplashActive: Boolean = false,
    incomingFileUri: Uri? = null,
    onConsumeIncomingFileUri: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val project by viewModel.project.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedTrackId by viewModel.selectedTrackId.collectAsStateWithLifecycle()
    val patcherSubMode by viewModel.patcherSubMode.collectAsStateWithLifecycle()
    val hyperPatcherState by viewModel.hyperPatcherState.collectAsStateWithLifecycle()
    val chronoGateState by viewModel.chronoGateState.collectAsStateWithLifecycle()
    val beatWarpState by viewModel.beatWarpState.collectAsStateWithLifecycle()
    val activeEurorackPluginId by viewModel.activeEurorackPluginId.collectAsStateWithLifecycle()
    val highlightedEurorackModuleId by viewModel.highlightedEurorackModuleId.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val importedPlugins by viewModel.importedPlugins.collectAsStateWithLifecycle()
    val soundfontBanks by viewModel.soundfontBanks.collectAsStateWithLifecycle()
    val customDrumsets by viewModel.customDrumsets.collectAsStateWithLifecycle()
    val texturePacks by viewModel.texturePacks.collectAsStateWithLifecycle()
    val activeTexturePackId by viewModel.activeTexturePackId.collectAsStateWithLifecycle()

    val cloudProjectsState by cloudViewModel.cloudProjectsState.collectAsStateWithLifecycle()
    val adminProjectsState by cloudViewModel.adminProjectsState.collectAsStateWithLifecycle()
    val adminUsersState by cloudViewModel.adminUsersState.collectAsStateWithLifecycle()
    val isVerifiedAdmin = cloudViewModel.isVerifiedAdmin
    val activeCloudProjectId by cloudViewModel.activeCloudProjectId.collectAsStateWithLifecycle()
    val liveCollabProject by cloudViewModel.activeLiveProject.collectAsStateWithLifecycle()
    val isCloudSyncing by cloudViewModel.isSyncing.collectAsStateWithLifecycle()
    val cloudStatus by cloudViewModel.cloudStatus.collectAsStateWithLifecycle()
    val pendingSyncIds by cloudViewModel.pendingSyncIds.collectAsStateWithLifecycle()
    val autoOfflineTrigger by cloudViewModel.autoOfflineTrigger.collectAsStateWithLifecycle()
    val appCoroutineScope = rememberCoroutineScope()
    val profileSessionKey = currentUserId.ifBlank { authProviderLabel.lowercase() }
    var profileCustomization by remember(profileSessionKey, userDisplayName) {
        mutableStateOf(
            ProfileCustomizationStorage.load(
                context = context,
                sessionKey = profileSessionKey,
                fallbackDisplayName = userDisplayName
            )
        )
    }

    val hybridPrefs = remember(context) {
        context.applicationContext.getSharedPreferences(
            "hybrid_sync_prefs",
            android.content.Context.MODE_PRIVATE
        )
    }
    var autoOfflineRestoreMode by remember {
        mutableStateOf(
            hybridPrefs.getString("auto_offline_restore_mode", null)
                ?.let { name -> SyncMode.entries.firstOrNull { it.name == name } }
        )
    }

    val networkMonitor = remember(context) { NetworkConnectivityMonitor(context) }
    DisposableEffect(networkMonitor) {
        networkMonitor.start()
        onDispose { networkMonitor.stop() }
    }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
    val syncMode = SyncMode.entries.firstOrNull { it.name == settings.syncMode }
        ?: SyncMode.HYBRID_50_50
    val isAutoOffline = autoOfflineRestoreMode != null && syncMode == SyncMode.OFFLINE_ONLY

    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val playheadBeat by viewModel.playheadBeat.collectAsStateWithLifecycle()
    val masterPeakL by viewModel.masterPeakL.collectAsStateWithLifecycle()
    val masterPeakR by viewModel.masterPeakR.collectAsStateWithLifecycle()
    val trackMeters by viewModel.trackMeters.collectAsStateWithLifecycle()
    val spectrumBands by viewModel.spectrumBands.collectAsStateWithLifecycle()
    val waveformSnapshot by viewModel.waveformSnapshot.collectAsStateWithLifecycle()
    val signalLevelRms by viewModel.signalLevelRms.collectAsStateWithLifecycle()
    val measuredLatencyMs by viewModel.measuredLatencyMs.collectAsStateWithLifecycle()
    val recordingWaveform by viewModel.recordingWaveform.collectAsStateWithLifecycle()

    val connectedDevices by viewModel.connectedDevices.collectAsStateWithLifecycle()
    val lastMidiEvent by viewModel.lastMidiEvent.collectAsStateWithLifecycle()
    val exportState by viewModel.exportUiState.collectAsStateWithLifecycle()
    val masteringState by viewModel.masteringUiState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var showExportDialog by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showAdminConsole by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf<ExportFormat?>(null) }
    var pendingVideoExport by remember { mutableStateOf(false) }
    var lastSyncedRevision by remember(activeCloudProjectId) { mutableIntStateOf(0) }

    val localizedContext = remember(settings.languageCode, context) {
        runCatching {
            val tag = settings.languageCode.ifBlank { "en" }
            val locale = Locale.forLanguageTag(tag)
            val config = Configuration(context.resources.configuration).apply {
                setLocale(locale)
            }
            context.createConfigurationContext(config)
        }.getOrDefault(context)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleAudioRecording()
        } else {
            viewModel.showStatus("Microphone permission denied — recording disabled")
        }
    }

    var selectedSoundfontPlayerShortcut by remember { mutableStateOf<String?>(null) }
    var pendingSoundfontTargetPlayer by remember { mutableStateOf<String?>(null) }
    var selectedSlicerShortcut by remember { mutableStateOf<String?>(null) }
    var pendingSlicerTargetId by remember { mutableStateOf<String?>(null) }

    var openDrumsetEditorTrigger by remember { mutableIntStateOf(0) }
    var pendingPadSampleRole by remember { mutableStateOf<DrumVoiceRole?>(null) }
    var pickedPadSampleEvent by remember { mutableStateOf<Pair<DrumVoiceRole, String>?>(null) }
    var pendingExportDrumset by remember { mutableStateOf<CustomDrumset?>(null) }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importFromUri(it) }
    }

    val soundfontImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetPlayer = pendingSoundfontTargetPlayer
        pendingSoundfontTargetPlayer = null
        uri?.let { viewModel.importSoundfontFromUri(it, targetPlayer) }
    }

    val slicerAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetSlicer = pendingSlicerTargetId ?: com.example.catalog.SlicerCatalog.slicers.first().id
        pendingSlicerTargetId = null
        uri?.let { viewModel.importSlicerAudioFromUri(it, targetSlicer) }
    }

    val drumsetImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importDrumsetFromUri(it) }
    }

    val padSamplePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val role = pendingPadSampleRole
        pendingPadSampleRole = null
        if (uri != null && role != null) {
            viewModel.decodePadSampleFromUri(uri, role) { wavPath ->
                pickedPadSampleEvent = role to wavPath
            }
        }
    }

    val exportDrumsetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val ds = pendingExportDrumset
        pendingExportDrumset = null
        if (ds != null) {
            viewModel.exportDrumsetToUri(ds, uri)
        }
    }

    val albumArtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.setAlbumArtFromUri(it) }
    }

    val profileAvatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedUri ->
            appCoroutineScope.launch {
                ProfileCustomizationStorage.copyPickedImageToInternal(
                    context = context,
                    sessionKey = profileSessionKey,
                    sourceUri = pickedUri,
                    isBanner = false
                ).onSuccess { savedPath ->
                    val updated = profileCustomization.copy(avatarLocalPath = savedPath)
                    profileCustomization = updated
                    ProfileCustomizationStorage.save(context, profileSessionKey, updated)
                    viewModel.showStatus("Profile photo updated")
                }.onFailure {
                    viewModel.showStatus("Could not load selected profile photo")
                }
            }
        }
    }

    val profileBannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedUri ->
            appCoroutineScope.launch {
                ProfileCustomizationStorage.copyPickedImageToInternal(
                    context = context,
                    sessionKey = profileSessionKey,
                    sourceUri = pickedUri,
                    isBanner = true
                ).onSuccess { savedPath ->
                    val updated = profileCustomization.copy(bannerLocalPath = savedPath)
                    profileCustomization = updated
                    ProfileCustomizationStorage.save(context, profileSessionKey, updated)
                    viewModel.showStatus("Profile banner updated")
                }.onFailure {
                    viewModel.showStatus("Could not load selected profile banner")
                }
            }
        }
    }

    val texturePackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importTexturePackFromUri(it) }
    }

    val exportAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val fmt = pendingExportFormat
        pendingExportFormat = null
        if (fmt != null) {
            viewModel.exportAudio(fmt, uri)
        }
    }

    val exportVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        if (pendingVideoExport) {
            pendingVideoExport = false
            viewModel.export1440p60Video(uri)
        }
    }

    val exportBundleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        viewModel.exportProjectBundle(uri)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.flushAutosaveIfDirty()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(incomingFileUri) {
        incomingFileUri?.let { uri ->
            viewModel.importFromUri(uri)
            onConsumeIncomingFileUri()
        }
    }

    // Surface CloudCollab status updates into the studio status banner
    LaunchedEffect(cloudStatus) {
        cloudStatus?.let { msg ->
            viewModel.showStatus(msg)
            cloudViewModel.clearCloudStatus()
        }
    }

    // Receive live collaborative updates from other producers
    LaunchedEffect(liveCollabProject) {
        val live = liveCollabProject ?: return@LaunchedEffect
        if (live.id == project.id && live.revision > lastSyncedRevision) {
            lastSyncedRevision = live.revision
            if (live.lastEditorUid != currentUserId && live.dawProject != project) {
                viewModel.applyCloudOrCollabProject(
                    live.dawProject,
                    "Live sync from ${live.lastEditorName} (rev ${live.revision})"
                )
            }
        }
    }

    // Automatic failover to Offline Mode when internet dies while working in Online/Hybrid mode
    LaunchedEffect(isOnline, syncMode) {
        val pendingRestore = autoOfflineRestoreMode
        if (!isOnline && syncMode != SyncMode.OFFLINE_ONLY) {
            delay(400) // brief debounce against transient Wi-Fi <-> cellular handoffs
            if (!networkMonitor.isOnline.value) {
                autoOfflineRestoreMode = syncMode
                hybridPrefs.edit().putString("auto_offline_restore_mode", syncMode.name).apply()
                viewModel.saveCurrentProject()
                if (isSignedIn) {
                    cloudViewModel.queuePendingSync(project.id)
                }
                viewModel.updateSettings {
                    it.copy(
                        syncMode = SyncMode.OFFLINE_ONLY.name,
                        offlineModeEnabled = true
                    )
                }
                viewModel.showStatus("No internet — auto-switched to Offline Mode & saved locally")
            }
        } else if (isOnline && pendingRestore != null) {
            autoOfflineRestoreMode = null
            hybridPrefs.edit().remove("auto_offline_restore_mode").apply()
            viewModel.updateSettings {
                it.copy(
                    syncMode = pendingRestore.name,
                    offlineModeEnabled = false
                )
            }
            if (isSignedIn && project.id in pendingSyncIds) {
                cloudViewModel.flushPendingSyncIfNeeded(project, true, pendingRestore)
            }
            viewModel.showStatus("Back online — restored ${pendingRestore.label} mode")
        }
    }

    // Immediate fallback if a live cloud write fails before OS marks network lost (e.g. dead Wi-Fi)
    LaunchedEffect(autoOfflineTrigger) {
        if (autoOfflineTrigger > 0 && syncMode != SyncMode.OFFLINE_ONLY) {
            autoOfflineRestoreMode = syncMode
            hybridPrefs.edit().putString("auto_offline_restore_mode", syncMode.name).apply()
            viewModel.saveCurrentProject()
            viewModel.updateSettings {
                it.copy(
                    syncMode = SyncMode.OFFLINE_ONLY.name,
                    offlineModeEnabled = true
                )
            }
        }
    }

    // Automatically flush queued offline saves once connectivity returns in Hybrid/Online mode
    LaunchedEffect(isOnline, isSignedIn, syncMode, pendingSyncIds) {
        if (isOnline && isSignedIn && syncMode != SyncMode.OFFLINE_ONLY && project.id in pendingSyncIds) {
            cloudViewModel.flushPendingSyncIfNeeded(project, isOnline, syncMode)
        }
    }

    // Debounced auto-push when editing an active live cloud session (queues safely when offline)
    LaunchedEffect(project, activeCloudProjectId, isOnline, syncMode) {
        val activeId = activeCloudProjectId ?: return@LaunchedEffect
        if (activeId == project.id && liveCollabProject?.dawProject != project) {
            delay(1500)
            if (isSignedIn && syncMode != SyncMode.OFFLINE_ONLY) {
                if (isOnline) {
                    cloudViewModel.pushRealtimeEditIfActive(project)
                } else {
                    cloudViewModel.queuePendingSync(project.id)
                }
            }
        }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3200)
            viewModel.clearStatus()
        }
    }

    BackHandler(enabled = activeTab != StudioTab.ARRANGEMENT) {
        viewModel.selectTab(StudioTab.ARRANGEMENT)
    }

    val themePreset = StudioThemePreset.entries.firstOrNull { it.name == settings.themeName }
        ?: StudioThemePreset.WHITE_STUDIO
    val activeTexturePack = texturePacks.firstOrNull { it.id == activeTexturePackId }
    val bgTextureBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        activeTexturePack?.backgroundImagePath
    ) {
        val path = activeTexturePack?.backgroundImagePath
        value = if (!path.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                TexturePackStorage.decodeSampledBitmap(path, maxDimPx = 1440)?.asImageBitmap()
            }
        } else {
            null
        }
    }

    val transportReveal = remember { Animatable(0f) }
    val railReveal = remember { Animatable(0f) }
    val workspaceReveal = remember { Animatable(0f) }

    LaunchedEffect(launchSplashActive) {
        if (!launchSplashActive && workspaceReveal.value < 1f) {
            launch {
                transportReveal.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            }
            launch {
                delay(55)
                railReveal.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            }
            launch {
                delay(105)
                workspaceReveal.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
            }
        }
    }

    CompositionLocalProvider(LocalContext provides localizedContext) {
        PulseDawTheme(
            preset = themePreset,
            highContrast = settings.highContrastDark,
            activeTexturePack = activeTexturePack
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val texBmp = bgTextureBitmap
                if (texBmp != null && activeTexturePack != null) {
                    Image(
                        bitmap = texBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = activeTexturePack.textureOpacity.coerceIn(0.05f, 0.75f),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = transportReveal.value
                                translationY = (1f - transportReveal.value) * -28.dp.toPx()
                            }
                    ) {
                        StudioTransportBar(
                            project = project,
                            settings = settings,
                            isPlaying = isPlaying,
                            isRecording = isRecording,
                            playheadBeat = playheadBeat,
                            masterPeakL = masterPeakL,
                            masterPeakR = masterPeakR,
                            measuredLatencyMs = measuredLatencyMs,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onStop = { viewModel.stopTransport() },
                            onRecordClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    viewModel.toggleAudioRecording()
                                } else {
                                    showMicRationale = true
                                }
                            },
                            onToggleLoop = { viewModel.toggleLoop() },
                            onToggleMetronome = { viewModel.toggleMetronome() },
                            onBpmChange = { viewModel.setBpm(it) },
                            onNewProject = { showNewProjectDialog = true },
                            onUndo = { viewModel.undo() },
                            onRedo = { viewModel.redo() },
                            onSave = {
                                viewModel.saveCurrentProject()
                                if (isSignedIn && syncMode != SyncMode.OFFLINE_ONLY) {
                                    if (isOnline) {
                                        cloudViewModel.saveProjectToCloud(project)
                                    } else {
                                        cloudViewModel.queuePendingSync(project.id)
                                        viewModel.showStatus("Saved offline — queued for cloud sync")
                                    }
                                }
                            },
                            onCloudSave = {
                                viewModel.saveCurrentProject()
                                if (isSignedIn) {
                                    if (isOnline) {
                                        cloudViewModel.saveProjectToCloud(project)
                                    } else {
                                        cloudViewModel.queuePendingSync(project.id)
                                        viewModel.showStatus("Offline — saved locally & queued for cloud sync")
                                    }
                                } else {
                                    viewModel.showStatus("Saved offline — sign in with Google for cloud sync")
                                }
                            },
                            isCloudSyncing = isCloudSyncing,
                            isLiveCollabActive = activeCloudProjectId == project.id,
                            syncMode = syncMode,
                            isOnline = isOnline,
                            isSignedIn = isSignedIn,
                            pendingSyncCount = pendingSyncIds.size,
                            isAutoOffline = isAutoOffline,
                            onOpenExport = { showExportDialog = true }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .graphicsLayer {
                                    alpha = railReveal.value
                                    translationX = (1f - railReveal.value) * -28.dp.toPx()
                                }
                        ) {
                            StudioNavigationRail(
                                activeTab = activeTab,
                                onSelectTab = { viewModel.selectTab(it) }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    alpha = workspaceReveal.value
                                    val s = 0.965f + 0.035f * workspaceReveal.value
                                    scaleX = s
                                    scaleY = s
                                }
                        ) {
                            when (activeTab) {
                                StudioTab.ARRANGEMENT -> ArrangementScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    playheadBeat = playheadBeat,
                                    trackMeters = trackMeters,
                                    isRecording = isRecording,
                                    recordingWaveform = recordingWaveform,
                                    onSelectTrack = { viewModel.selectTrack(it) },
                                    onAddTrack = { viewModel.addTrack(it) },
                                    onDeleteTrack = { viewModel.deleteTrack(it) },
                                    onToggleMute = { viewModel.toggleMute(it) },
                                    onToggleSolo = { viewModel.toggleSolo(it) },
                                    onToggleArm = { viewModel.toggleArm(it) },
                                    onAddClip = { tId, beat -> viewModel.addClipToTrack(tId, beat) },
                                    onMoveClip = { tId, cId, beat -> viewModel.moveClip(tId, cId, beat) },
                                    onDuplicateClip = { tId, cId -> viewModel.duplicateClip(tId, cId) },
                                    onDeleteClip = { tId, cId -> viewModel.deleteClip(tId, cId) },
                                    onToggleAutoLane = { tId, p -> viewModel.toggleAutomationLaneExpanded(tId, p) },
                                    onAddAutoPoint = { tId, p, b, v -> viewModel.addOrUpdateAutomationPoint(tId, p, b, v) },
                                    onCycleCurveType = { tId, p -> viewModel.cycleAutomationCurveType(tId, p) },
                                    onSeekBeat = { viewModel.seekToBeat(it) },
                                    onToggleLoop = { viewModel.toggleLoop() },
                                    onSetLoopStart = { viewModel.setLoopStartBeat(it) },
                                    onSetLoopEnd = { viewModel.setLoopEndBeat(it) },
                                    onSetLoopRange = { s, e, en -> viewModel.setLoopRange(s, e, en) },
                                    onApplyLoopPreset = { beats -> viewModel.applyLoopLengthFromPlayhead(beats) },
                                    onImportStemsOrArchive = { importDocumentLauncher.launch(arrayOf("*/*")) },
                                    onOpenTrackEditor = { trk ->
                                        viewModel.selectTrack(trk.id)
                                        viewModel.selectTab(
                                            if (trk.type == TrackType.DRUMS) StudioTab.DRUM_SEQUENCER else StudioTab.PIANO_ROLL
                                        )
                                    }
                                )

                                StudioTab.PIANO_ROLL -> PianoRollScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    playheadBeat = playheadBeat,
                                    onSelectTrack = { viewModel.selectTrack(it) },
                                    onAddTrack = { viewModel.addTrack(it) },
                                    onAssignSynth = { tId, engine -> viewModel.assignSynthEngine(tId, engine) },
                                    onAssignInstrument = { tId, instId -> viewModel.assignInstrument(tId, instId) },
                                    onToggleMidiNote = { tId, pitch, step, len -> viewModel.toggleMidiNote(tId, pitch, step, len) },
                                    onPreviewNote = { pitch -> viewModel.previewPianoNote(pitch) },
                                    onReleaseNote = { pitch -> viewModel.releasePianoNote(pitch) },
                                    onImportMidi = { importDocumentLauncher.launch(arrayOf("*/*")) }
                                )

                                StudioTab.DRUM_SEQUENCER -> DrumSequencerScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    playheadBeat = playheadBeat,
                                    isPlaying = isPlaying,
                                    customDrumsets = customDrumsets,
                                    openEditorTrigger = openDrumsetEditorTrigger,
                                    pickedPadSampleEvent = pickedPadSampleEvent,
                                    onConsumePickedPadSample = { pickedPadSampleEvent = null },
                                    onSelectTrack = { viewModel.selectTrack(it) },
                                    onAddDrumTrack = { viewModel.addTrack(TrackType.DRUMS) },
                                    onAssignDrumKit = { tId, kId -> viewModel.assignDrumKit(tId, kId) },
                                    onToggleStep = { tId, role, s -> viewModel.toggleDrumStep(tId, role, s) },
                                    onSetStepGraphValue = { tId, role, s, mode, v -> viewModel.setDrumStepGraphValue(tId, role, s, mode, v) },
                                    onToggleChannelMute = { tId, role -> viewModel.toggleDrumChannelMute(tId, role) },
                                    onSetChannelVolume = { tId, role, v -> viewModel.setDrumChannelVolume(tId, role, v) },
                                    onSetChannelPan = { tId, role, p -> viewModel.setDrumChannelPan(tId, role, p) },
                                    onApplyChannelFill = { tId, role, mode -> viewModel.applyDrumChannelFill(tId, role, mode) },
                                    onApplyPatternTemplate = { tId, tplId -> viewModel.applyFlDrumPatternTemplate(tId, tplId) },
                                    onSetStepCount = { viewModel.setDrumStepCount(it) },
                                    onSetSwing = { viewModel.setDrumSwing(it) },
                                    onTriggerPad = { tId, role -> viewModel.triggerDrumPad(tId, role) },
                                    onSaveCustomDrumset = { ds, tId -> viewModel.saveCustomDrumset(ds, tId) },
                                    onImportDrumset = { drumsetImportLauncher.launch(arrayOf("*/*")) },
                                    onExportDrumset = { ds ->
                                        pendingExportDrumset = ds
                                        exportDrumsetLauncher.launch(DrumsetStorage.drumsetFileName(ds.name))
                                    },
                                    onPickPadSample = { role ->
                                        pendingPadSampleRole = role
                                        padSamplePickerLauncher.launch(arrayOf("audio/*", "*/*"))
                                    },
                                    onAuditionCustomPad = { ds, role -> viewModel.auditionCustomDrumPad(ds, role) },
                                    onLoadDrumbreakToDrumTrack = { tId, breakId ->
                                        viewModel.loadDrumbreakToDrumSequencer(tId, breakId)
                                    },
                                    onLoadDrumbreakToSlicer = { tId, breakId ->
                                        viewModel.loadDrumbreakToSlicer(tId, breakId, openSlicerTab = true)
                                    },
                                    onPreviewDrumbreak = { breakId -> viewModel.previewDrumbreak(breakId) },
                                    onStopDrumbreakPreview = { viewModel.stopDrumbreakPreview() }
                                )

                                StudioTab.MIXER -> MixerScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    trackMeters = trackMeters,
                                    masterPeakL = masterPeakL,
                                    masterPeakR = masterPeakR,
                                    onSelectTrack = { viewModel.selectTrack(it) },
                                    onVolumeChange = { tId, v -> viewModel.updateTrack(tId) { it.copy(volume = v) } },
                                    onPanChange = { tId, p -> viewModel.updateTrack(tId) { it.copy(pan = p) } },
                                    onToggleMute = { viewModel.toggleMute(it) },
                                    onToggleSolo = { viewModel.toggleSolo(it) },
                                    onToggleArm = { viewModel.toggleArm(it) },
                                    onAddEffect = { tId, fxId -> viewModel.addEffectToTrack(tId, fxId) },
                                    onToggleEffectBypass = { tId, sId -> viewModel.toggleEffectBypass(tId, sId) },
                                    onRemoveEffect = { tId, sId -> viewModel.removeEffectSlot(tId, sId) },
                                    onMasterVolumeChange = { viewModel.setMasterVolume(it) },
                                    onUpdateMasterSuite = { viewModel.updateMasterSuite(it) },
                                    importedPlugins = importedPlugins,
                                    onAddVstEffect = { tId, fxId, name ->
                                        viewModel.addEffectToTrack(tId, fxId, isVstBridge = true, customName = name)
                                    },
                                    onImportVstFile = { importDocumentLauncher.launch(arrayOf("*/*")) }
                                )

                                StudioTab.PATCHER -> PatcherScreen(
                                    project = project,
                                    subMode = patcherSubMode,
                                    activeEurorackPluginId = activeEurorackPluginId,
                                    highlightedEurorackModuleId = highlightedEurorackModuleId,
                                    onSetSubMode = { viewModel.setPatcherSubMode(it) },
                                    onSelectEurorackPlugin = { pId, mId -> viewModel.selectEurorackPlugin(pId, mId) },
                                    onAuditionEurorackPlugin = { p, knobs -> viewModel.auditionEurorackPlugin(p, knobs) },
                                    onLoadEurorackPluginToTrack = { p, knobs -> viewModel.loadEurorackPluginToTrack(p, knobs) },
                                    onSendEurorackPluginToPatcher = { p -> viewModel.sendEurorackPluginToPatcher(p) },
                                    onSendEurorackModuleToPatcher = { m -> viewModel.sendEurorackModuleToPatcher(m) },
                                    hyperPatcherState = hyperPatcherState,
                                    onToggleHyperOverpower = { viewModel.toggleHyperOverpower() },
                                    onToggleHyperSafetyLimiter = { viewModel.toggleHyperSafetyLimiter() },
                                    onHyperMacroChange = { m, v -> viewModel.updateHyperMacro(m, v) },
                                    onHyperXyChange = { x, y -> viewModel.updateHyperXyPad(x, y) },
                                    onSelectHyperChain = { viewModel.selectHyperChainPreset(it) },
                                    onDeployHyperChain = { viewModel.deployHyperChainToRouter(it) },
                                    onAutoWireRouter = { viewModel.autoWirePatcherRouter() },
                                    onMutateHyperPatch = { viewModel.mutateHyperPatch() },
                                    onAuditionHyperPatcher = { viewModel.auditionHyperPatcher() },
                                    onLoadHyperPatcherToTrack = { viewModel.loadHyperPatcherToTrack() },
                                    chronoGateState = chronoGateState,
                                    beatWarpState = beatWarpState,
                                    grossBeatPlayheadPhaseProvider = { viewModel.getGrossBeatPlayheadPhase() },
                                    onToggleGrossBeatEnabled = { viewModel.toggleGrossBeatEnabled(it) },
                                    onSetGrossBeatEnvelopeMode = { id, m -> viewModel.setGrossBeatEnvelopeMode(id, m) },
                                    onSelectGrossBeatSlot = { id, idx -> viewModel.selectGrossBeatSlot(id, idx) },
                                    onUpdateGrossBeatNodes = { id, nodes -> viewModel.updateGrossBeatNodes(id, nodes) },
                                    onUpdateGrossBeatFeature = { id, fId, v -> viewModel.updateGrossBeatFeature(id, fId, v) },
                                    onSetGrossBeatWetMix = { id, w -> viewModel.setGrossBeatWetMix(id, w) },
                                    onSetGrossBeatCategoryIndex = { id, cat -> viewModel.setGrossBeatCategoryIndex(id, cat) },
                                    onToggleGrossBeatBrake = { viewModel.toggleGrossBeatBrake(it) },
                                    onToggleGrossBeatReverse = { viewModel.toggleGrossBeatReverse(it) },
                                    onToggleGrossBeatStutter = { viewModel.toggleGrossBeatStutter(it) },
                                    onRandomizeGrossBeat = { viewModel.randomizeGrossBeat(it) },
                                    onResetGrossBeat = { viewModel.resetGrossBeat(it) },
                                    onMoveNode = { id, x, y -> viewModel.movePatcherNode(id, x, y) },
                                    onAddNode = { type, title -> viewModel.addPatcherNode(type, title) },
                                    onToggleBypass = { viewModel.togglePatcherNodeBypass(it) },
                                    onUpdateNodeParam = { id, v -> viewModel.updatePatcherNodeParam(id, v) },
                                    onConnectCable = { f, t, sig -> viewModel.connectPatcherCable(f, t, sig) },
                                    onRemoveCable = { viewModel.removePatcherCable(it) }
                                )

                                StudioTab.VISUALIZER -> VisualizerScreen(
                                    project = project,
                                    spectrumBands = spectrumBands,
                                    waveformSnapshot = waveformSnapshot,
                                    dawSignalRms = signalLevelRms,
                                    exportState = exportState,
                                    onUpdateConfig = { viewModel.updateVisualizerConfig(it) },
                                    onImportAveeViz = { importDocumentLauncher.launch(arrayOf("*/*")) },
                                    onExport1440p60 = {
                                        pendingVideoExport = true
                                        exportVideoLauncher.launch("${project.name.replace(" ", "_")}_1440p60.mp4")
                                    }
                                )

                                StudioTab.SONG_MAKER -> SongMakerScreen(
                                    project = project,
                                    isPlaying = isPlaying,
                                    isCloudSyncing = isCloudSyncing,
                                    isSignedIn = isSignedIn,
                                    currentUserId = currentUserId,
                                    activeCloudSessionId = activeCloudProjectId,
                                    hostedCollabEnabled = liveCollabProject?.collabEnabled ?: true,
                                    hostedMemberCount = liveCollabProject?.memberUids?.size ?: 1,
                                    hostedRevision = liveCollabProject?.revision ?: lastSyncedRevision.coerceAtLeast(1),
                                    hostedLastEditorName = liveCollabProject?.lastEditorName.orEmpty(),
                                    hostedOwnerId = liveCollabProject?.ownerId.orEmpty(),
                                    onTogglePlay = { viewModel.togglePlayPause() },
                                    onUpdateMetadata = { viewModel.updateSongMetadata(it) },
                                    onPickAlbumImage = {
                                        albumArtPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onClearAlbumImage = { viewModel.clearAlbumArt() },
                                    onSaveOffline = { viewModel.saveCurrentProject() },
                                    onCloudSave = {
                                        viewModel.saveCurrentProject()
                                        cloudViewModel.saveProjectToCloud(project)
                                    },
                                    onHostSong = {
                                        viewModel.saveCurrentProject()
                                        cloudViewModel.saveProjectToCloud(project, collabEnabled = true) { record ->
                                            lastSyncedRevision = record.revision
                                            if (!record.collabEnabled) {
                                                cloudViewModel.toggleCollabOpen(record.id, true)
                                            }
                                            viewModel.showStatus("Now hosting '${record.dawProject.name}' live • Session ID: ${record.id}")
                                        }
                                    },
                                    onToggleHostLock = { projId, enabled ->
                                        cloudViewModel.toggleCollabOpen(projId, enabled)
                                    },
                                    onStopHosting = {
                                        cloudViewModel.detachActiveCollab()
                                        viewModel.showStatus("Stopped live hosting session")
                                    },
                                    onRequestSignIn = onSignOut,
                                    onExportVideo1440p60 = {
                                        pendingVideoExport = true
                                        exportVideoLauncher.launch("${project.name.replace(" ", "_")}_1440p60.mp4")
                                    },
                                    onShowStatus = { viewModel.showStatus(it) }
                                )

                                StudioTab.SOUNDFONT -> SoundfontPlayerScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    soundfontBanks = soundfontBanks,
                                    initialSelectedPlayerId = selectedSoundfontPlayerShortcut,
                                    onImportSoundfontFile = { playerId ->
                                        pendingSoundfontTargetPlayer = playerId
                                        soundfontImportLauncher.launch(arrayOf("*/*"))
                                    },
                                    onAssignSoundfontPlayer = { tId, playerId, bankId, presetIdx ->
                                        selectedSoundfontPlayerShortcut = playerId
                                        viewModel.assignSoundfontPlayer(tId, playerId, bankId, presetIdx)
                                    },
                                    onSelectBankAndPreset = { tId, bankId, presetIdx ->
                                        viewModel.selectSoundfontBankAndPreset(tId, bankId, presetIdx)
                                    },
                                    onUpdateFeature = { tId, featId, v ->
                                        viewModel.updateSoundfontFeature(tId, featId, v)
                                    },
                                    onResetFeatures = { tId, playerId ->
                                        viewModel.resetSoundfontFeatures(tId, playerId)
                                    },
                                    onRemoveSoundfontBank = { bankId ->
                                        viewModel.removeSoundfontBank(bankId)
                                    },
                                    onPreviewNote = { pitch, playerId, bankId, presetIdx, feats ->
                                        viewModel.previewSoundfontNote(pitch, playerId, bankId, presetIdx, feats)
                                    },
                                    onReleasePreviewNote = { pitch ->
                                        viewModel.releaseSoundfontPreviewNote(pitch)
                                    }
                                )

                                StudioTab.SLICER -> SlicerScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    initialSelectedSlicerId = selectedSlicerShortcut,
                                    getWaveformPeaks = { samplePath, slicerId ->
                                        viewModel.getSlicerWaveformPeaks(samplePath, slicerId)
                                    },
                                    onImportSlicerAudio = { slicerId ->
                                        pendingSlicerTargetId = slicerId
                                        slicerAudioPickerLauncher.launch(arrayOf("audio/*", "*/*"))
                                    },
                                    onAssignSlicer = { tId, slicerId, sliceCount ->
                                        selectedSlicerShortcut = slicerId
                                        viewModel.assignSlicer(tId, slicerId, sliceCount)
                                    },
                                    onChangeSliceCount = { tId, sliceCount ->
                                        viewModel.updateSlicerSliceCount(tId, sliceCount)
                                    },
                                    onUpdateFeature = { tId, featId, v ->
                                        viewModel.updateSlicerFeature(tId, featId, v)
                                    },
                                    onResetFeatures = { tId, slicerId ->
                                        viewModel.resetSlicerFeatures(tId, slicerId)
                                    },
                                    onSendSlicesToMidi = { tId, slicerId, sliceCount ->
                                        viewModel.populateSlicerMidiChop(tId, slicerId, sliceCount)
                                    },
                                    onPreviewSlice = { sliceIdx, sliceCount, slicerId, samplePath, feats ->
                                        viewModel.previewSlicerSlice(sliceIdx, sliceCount, slicerId, samplePath, feats)
                                    },
                                    onReleasePreviewSlice = { sliceIdx ->
                                        viewModel.releaseSlicerSlice(sliceIdx)
                                    },
                                    onLoadDrumbreak = { tId, breakId, slicerId ->
                                        selectedSlicerShortcut = slicerId
                                        viewModel.loadDrumbreakToSlicer(tId, breakId, slicerId = slicerId, openSlicerTab = false)
                                    },
                                    onPreviewDrumbreak = { breakId -> viewModel.previewDrumbreak(breakId) },
                                    onStopDrumbreakPreview = { viewModel.stopDrumbreakPreview() }
                                )

                                StudioTab.BROWSER -> BrowserScreen(
                                    project = project,
                                    selectedTrackId = selectedTrackId,
                                    savedProjects = savedProjects,
                                    importedPlugins = importedPlugins,
                                    soundfontBanks = soundfontBanks,
                                    customDrumsets = customDrumsets,
                                    cloudProjectsState = cloudProjectsState,
                                    currentUserId = currentUserId,
                                    activeCloudSessionId = activeCloudProjectId,
                                    isCloudSyncing = isCloudSyncing,
                                    onAssignSynth = { tId, eng -> viewModel.assignSynthEngine(tId, eng) },
                                    onAssignInstrument = { tId, iId -> viewModel.assignInstrument(tId, iId) },
                                    onAssignSoundfontPlayer = { tId, playerId ->
                                        selectedSoundfontPlayerShortcut = playerId
                                        viewModel.assignSoundfontPlayer(tId, playerId)
                                    },
                                    onOpenSoundfontPlayer = { playerId ->
                                        if (playerId != null) selectedSoundfontPlayerShortcut = playerId
                                        viewModel.selectTab(StudioTab.SOUNDFONT)
                                    },
                                    onImportSoundfont = {
                                        pendingSoundfontTargetPlayer = selectedSoundfontPlayerShortcut
                                        soundfontImportLauncher.launch(arrayOf("*/*"))
                                    },
                                    onRemoveSoundfontBank = { bankId -> viewModel.removeSoundfontBank(bankId) },
                                    onAssignSlicer = { tId, slicerId ->
                                        selectedSlicerShortcut = slicerId
                                        viewModel.assignSlicer(tId, slicerId)
                                    },
                                    onOpenSlicer = { slicerId ->
                                        if (slicerId != null) selectedSlicerShortcut = slicerId
                                        viewModel.selectTab(StudioTab.SLICER)
                                    },
                                    onPreviewDrumbreak = { breakId -> viewModel.previewDrumbreak(breakId) },
                                    onLoadDrumbreakToSlicer = { tId, breakId ->
                                        viewModel.loadDrumbreakToSlicer(tId, breakId, openSlicerTab = true)
                                    },
                                    onLoadDrumbreakToDrumTrack = { tId, breakId ->
                                        viewModel.loadDrumbreakToDrumSequencer(tId, breakId, openDrumTab = true)
                                    },
                                    onAssignDrumKit = { tId, kId -> viewModel.assignDrumKit(tId, kId) },
                                    onOpenDrumsetEditor = {
                                        if (project.tracks.none { it.type == TrackType.DRUMS }) {
                                            viewModel.addTrack(TrackType.DRUMS)
                                        }
                                        openDrumsetEditorTrigger++
                                        viewModel.selectTab(StudioTab.DRUM_SEQUENCER)
                                    },
                                    onImportDrumset = { drumsetImportLauncher.launch(arrayOf("*/*")) },
                                    onExportDrumset = { ds ->
                                        pendingExportDrumset = ds
                                        exportDrumsetLauncher.launch(DrumsetStorage.drumsetFileName(ds.name))
                                    },
                                    onDeleteCustomDrumset = { dsId -> viewModel.deleteCustomDrumset(dsId) },
                                    onAddEffect = { tId, fxId, vst, name -> viewModel.addEffectToTrack(tId, fxId, vst, name) },
                                    onPreviewInstrument = { instId ->
                                        val preset = StudioCatalog.findPresetById(instId)
                                        viewModel.dspEngine.triggerLiveNote("aud_$instId", 60, 0.85f, preset)
                                    },
                                    onImportStemsOrArchive = { importDocumentLauncher.launch(arrayOf("*/*")) },
                                    onAddCustomVst = { name, formatTag, category, insertNow ->
                                        viewModel.addCustomVstPlugin(
                                            name = name,
                                            formatTag = formatTag,
                                            category = category,
                                            insertToTrackId = if (insertNow) selectedTrackId else null
                                        )
                                    },
                                    onRemoveImportedPlugin = { pluginId -> viewModel.removeImportedPlugin(pluginId) },
                                    onOpenEurorackPlugin = { pluginId -> viewModel.openEurorackPlugin(pluginId) },
                                    onLoadEurorackPlugin = { plugin -> viewModel.loadEurorackPluginToTrack(plugin) },
                                    onOpenHyperPatcher = { viewModel.openHyperPatcher() },
                                    onLoadHyperPatcher = { viewModel.loadHyperPatcherToTrack() },
                                    onNewProject = {
                                        showNewProjectDialog = true
                                    },
                                    onSaveLocalProject = {
                                        viewModel.saveCurrentProject()
                                    },
                                    onLoadProject = {
                                        cloudViewModel.detachActiveCollab()
                                        viewModel.loadSavedProject(it)
                                    },
                                    onLoadDemoSong = { demoId ->
                                        cloudViewModel.detachActiveCollab()
                                        viewModel.loadDemoSong(demoId)
                                    },
                                    onDeleteSavedProject = { projId ->
                                        viewModel.deleteSavedProject(projId)
                                    },
                                    onExportBundle = {
                                        val safeFileName = project.name.trim().ifBlank { "Untitled" }.replace(" ", "_")
                                        exportBundleLauncher.launch("$safeFileName.inst")
                                    },
                                    onCloudSave = {
                                        viewModel.saveCurrentProject()
                                        cloudViewModel.saveProjectToCloud(project)
                                    },
                                    onOpenCloudProject = { projId ->
                                        cloudViewModel.openCloudProject(projId) { record ->
                                            lastSyncedRevision = record.revision
                                            viewModel.applyCloudOrCollabProject(record.dawProject)
                                        }
                                    },
                                    onJoinCollabSession = { sessionId ->
                                        cloudViewModel.joinCollabSession(sessionId) { record ->
                                            lastSyncedRevision = record.revision
                                            viewModel.applyCloudOrCollabProject(record.dawProject)
                                        }
                                    },
                                    onToggleCollabOpen = { projId, enabled ->
                                        cloudViewModel.toggleCollabOpen(projId, enabled)
                                    },
                                    onDeleteCloudProject = { projId ->
                                        cloudViewModel.deleteCloudProject(projId)
                                    },
                                    isVerifiedAdmin = isVerifiedAdmin,
                                    onOpenAdminConsole = {
                                        if (isVerifiedAdmin) showAdminConsole = true
                                    },
                                    onRequestSignIn = onSignOut
                                )

                                StudioTab.AI_MASTER -> AiMasterScreen(
                                    project = project,
                                    masteringState = masteringState,
                                    onSelectStyle = { viewModel.selectMasteringStyle(it) },
                                    onAnalyze = { viewModel.analyzeMastering() },
                                    onApplyMastering = { viewModel.applySuggestedMastering() }
                                )

                                StudioTab.SETTINGS -> {
                                    SettingsScreen(
                                        settings = settings,
                                        texturePacks = texturePacks,
                                        activeTexturePackId = activeTexturePackId,
                                        measuredLatencyMs = measuredLatencyMs,
                                        cpuCoreCount = viewModel.cpuCoreCount,
                                        nativeSampleRateHz = viewModel.nativeSampleRateHz,
                                        nativeBurstFrames = viewModel.nativeBurstFrames,
                                        connectedDevices = connectedDevices,
                                        lastMidiEvent = lastMidiEvent,
                                        userDisplayName = profileCustomization.displayName.ifBlank { userDisplayName },
                                        userEmail = userEmail,
                                        currentUserId = currentUserId,
                                        profileCustomization = profileCustomization,
                                        isSignedIn = isSignedIn,
                                        authProviderLabel = authProviderLabel,
                                        isOnline = isOnline,
                                        pendingSyncCount = pendingSyncIds.size,
                                        isAutoOffline = isAutoOffline,
                                        onManualSelectSyncMode = {
                                            autoOfflineRestoreMode = null
                                            hybridPrefs.edit().remove("auto_offline_restore_mode").apply()
                                        },
                                        activeCloudSessionId = activeCloudProjectId,
                                        isCloudSyncing = isCloudSyncing,
                                        onUpdateSettings = { viewModel.updateSettings(it) },
                                        onImportTexturePack = { texturePackLauncher.launch(arrayOf("*/*")) },
                                        onSelectTexturePack = { packId -> viewModel.selectTexturePack(packId) },
                                        onUpdateTexturePackOpacity = { id, opacity -> viewModel.updateTexturePackOpacity(id, opacity) },
                                        onRemoveTexturePack = { packId -> viewModel.removeTexturePack(packId) },
                                        onRefreshHardware = { viewModel.refreshHardwareDevices() },
                                        onExportBundle = {
                                            val safeFileName = project.name.trim().ifBlank { "Untitled" }.replace(" ", "_")
                                            exportBundleLauncher.launch("$safeFileName.inst")
                                        },
                                        onCloudSave = {
                                            viewModel.saveCurrentProject()
                                            cloudViewModel.saveProjectToCloud(project)
                                        },
                                        onPickProfileAvatar = {
                                            profileAvatarPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onClearProfileAvatar = {
                                            val updated = profileCustomization.copy(avatarLocalPath = null)
                                            profileCustomization = updated
                                            ProfileCustomizationStorage.save(context, profileSessionKey, updated)
                                            viewModel.showStatus("Removed profile photo")
                                        },
                                        onPickProfileBanner = {
                                            profileBannerPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onClearProfileBanner = {
                                            val updated = profileCustomization.copy(bannerLocalPath = null)
                                            profileCustomization = updated
                                            ProfileCustomizationStorage.save(context, profileSessionKey, updated)
                                            viewModel.showStatus("Removed profile banner")
                                        },
                                        onCheckUsernameAvailable = { raw ->
                                            cloudViewModel.checkUsernameAvailable(raw)
                                        },
                                        onSaveProfileCustomization = { updated, onSuccess, onError ->
                                            val previousUsername = profileCustomization.username
                                            cloudViewModel.saveProfileCustomization(
                                                profile = updated,
                                                previousUsername = previousUsername,
                                                onSaved = {
                                                    profileCustomization = updated
                                                    ProfileCustomizationStorage.save(context, profileSessionKey, updated)
                                                    viewModel.showStatus("Profile saved")
                                                    onSuccess()
                                                },
                                                onError = { errMsg ->
                                                    viewModel.showStatus(errMsg)
                                                    onError(errMsg)
                                                }
                                            )
                                        },
                                        onShowStatus = { viewModel.showStatus(it) },
                                        isVerifiedAdmin = isVerifiedAdmin,
                                        onOpenAdminConsole = {
                                            if (isVerifiedAdmin) showAdminConsole = true
                                        },
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }
                }

                statusBanner?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .clickable { viewModel.clearStatus() }
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            }

            if (showNewProjectDialog) {
                NewProjectDialog(
                    defaultSongNumber = savedProjects.size + 1,
                    initialBpm = project.bpm,
                    initialTimeSigNumerator = project.timeSigNumerator,
                    initialTimeSigDenominator = project.timeSigDenominator,
                    initialTimeDivision = project.timeDivision,
                    onDismiss = { showNewProjectDialog = false },
                    onConfirm = { songName, bpm, timeSigNum, timeSigDen, timeDiv, templateId ->
                        showNewProjectDialog = false
                        cloudViewModel.detachActiveCollab()
                        viewModel.createNewProject(
                            songName = songName,
                            bpm = bpm,
                            timeSigNumerator = timeSigNum,
                            timeSigDenominator = timeSigDen,
                            timeDivision = timeDiv,
                            templateId = templateId
                        )
                    }
                )
            }

            if (showExportDialog) {
                MultiFormatExportDialog(
                    project = project,
                    exportState = exportState,
                    onDismiss = { showExportDialog = false },
                    onExportAudio = { fmt ->
                        pendingExportFormat = fmt
                        exportAudioLauncher.launch("${project.name.replace(" ", "_")}.${fmt.extension}")
                    },
                    onExportVideo1440p60 = {
                        pendingVideoExport = true
                        exportVideoLauncher.launch("${project.name.replace(" ", "_")}_1440p60.mp4")
                    }
                )
            }

            if (showMicRationale) {
                AlertDialog(
                    onDismissRequest = { showMicRationale = false },
                    title = { Text("Multi-Track Recording") },
                    text = { Text(stringResource(R.string.mic_permission_rationale)) },
                    confirmButton = {
                        TextButton(onClick = {
                            showMicRationale = false
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }) {
                            Text(stringResource(R.string.grant_permission))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showMicRationale = false }) { Text("Cancel") }
                    }
                )
            }

            if (showAdminConsole && isVerifiedAdmin) {
                AdminConsoleDialog(
                    adminEmail = userEmail,
                    adminProjectsState = adminProjectsState,
                    adminUsersState = adminUsersState,
                    onOpenProject = { projId ->
                        cloudViewModel.openCloudProject(projId) { record ->
                            lastSyncedRevision = record.revision
                            viewModel.applyCloudOrCollabProject(record.dawProject)
                        }
                    },
                    onToggleCollab = { projId, enabled ->
                        cloudViewModel.adminToggleCollab(projId, enabled)
                    },
                    onDeleteProject = { projId ->
                        cloudViewModel.adminDeleteProject(projId)
                    },
                    onDismiss = { showAdminConsole = false }
                )
            }
        }
    }
}
