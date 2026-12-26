package com.example.ui.viewmodel

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminUserSummary
import com.example.data.AuthProvidersManager
import com.example.data.FirestoreProjectRepository
import com.example.data.USERNAME_TAKEN_MESSAGE
import com.example.data.UserProfileCustomization
import com.example.data.UsernameAlreadyTakenException
import com.example.firebase.CloudProjectRecord
import com.example.model.DawProject
import com.example.model.SyncMode
import com.google.firebase.Firebase
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface CloudProjectsUiState {
    data object SignedOut : CloudProjectsUiState
    data object Loading : CloudProjectsUiState
    data class Success(val projects: List<CloudProjectRecord>) : CloudProjectsUiState
    data class Error(val message: String) : CloudProjectsUiState
}

sealed interface AdminProjectsUiState {
    data object Hidden : AdminProjectsUiState
    data object Loading : AdminProjectsUiState
    data class Success(val projects: List<CloudProjectRecord>) : AdminProjectsUiState
    data class Error(val message: String) : AdminProjectsUiState
}

sealed interface AdminUsersUiState {
    data object Hidden : AdminUsersUiState
    data object Loading : AdminUsersUiState
    data class Success(val users: List<AdminUserSummary>) : AdminUsersUiState
    data class Error(val message: String) : AdminUsersUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class CloudCollabViewModel(
    private val cloudRepo: FirestoreProjectRepository,
    val currentUserId: String,
    private val hybridPrefs: SharedPreferences? = null,
    val isVerifiedAdmin: Boolean = runCatching {
        AuthProvidersManager.isVerifiedAdmin(Firebase.auth.currentUser)
    }.getOrDefault(false)
) : ViewModel() {

    val isSignedIn: Boolean = currentUserId.isNotBlank()

    private val _pendingSyncIds = MutableStateFlow(loadPendingIds())
    val pendingSyncIds: StateFlow<Set<String>> = _pendingSyncIds.asStateFlow()

    private val _lastCloudSyncMs = MutableStateFlow(0L)
    val lastCloudSyncMs: StateFlow<Long> = _lastCloudSyncMs.asStateFlow()

    private val _autoOfflineTrigger = MutableStateFlow(0)
    val autoOfflineTrigger: StateFlow<Int> = _autoOfflineTrigger.asStateFlow()

    val cloudProjectsState: StateFlow<CloudProjectsUiState> = if (!isSignedIn) {
        MutableStateFlow<CloudProjectsUiState>(CloudProjectsUiState.SignedOut).asStateFlow()
    } else {
        cloudRepo.observeUserProjects(currentUserId)
            .map<List<CloudProjectRecord>, CloudProjectsUiState> { CloudProjectsUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(CloudProjectsUiState.Error(rootError.message ?: "Failed to load cloud projects"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudProjectsUiState.Loading
            )
    }

    private val _activeCloudProjectId = MutableStateFlow<String?>(null)
    val activeCloudProjectId: StateFlow<String?> = _activeCloudProjectId.asStateFlow()

    val activeLiveProject: StateFlow<CloudProjectRecord?> = _activeCloudProjectId
        .flatMapLatest { projectId ->
            if (!isSignedIn || projectId.isNullOrBlank()) {
                flowOf(null)
            } else {
                cloudRepo.observeProject(projectId, currentUserId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        _cloudStatus.value = firestoreError?.localizedMessage
                            ?: error.localizedMessage
                            ?: "Real-time collaboration stream interrupted"
                        emit(null)
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val adminProjectsState: StateFlow<AdminProjectsUiState> = if (!isSignedIn || !isVerifiedAdmin) {
        MutableStateFlow<AdminProjectsUiState>(AdminProjectsUiState.Hidden).asStateFlow()
    } else {
        cloudRepo.observeAllProjectsForAdmin()
            .map<List<CloudProjectRecord>, AdminProjectsUiState> { AdminProjectsUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(AdminProjectsUiState.Error(rootError.message ?: "Failed to load admin project registry"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = AdminProjectsUiState.Loading
            )
    }

    val adminUsersState: StateFlow<AdminUsersUiState> = if (!isSignedIn || !isVerifiedAdmin) {
        MutableStateFlow<AdminUsersUiState>(AdminUsersUiState.Hidden).asStateFlow()
    } else {
        cloudRepo.observeAllUsersForAdmin()
            .map<List<AdminUserSummary>, AdminUsersUiState> { AdminUsersUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(AdminUsersUiState.Error(rootError.message ?: "Failed to load registered producers"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = AdminUsersUiState.Loading
            )
    }

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _cloudStatus = MutableStateFlow<String?>(null)
    val cloudStatus: StateFlow<String?> = _cloudStatus.asStateFlow()

    init {
        if (isSignedIn) {
            viewModelScope.launch {
                cloudRepo.ensureUserProfile()
                if (isVerifiedAdmin) {
                    cloudRepo.ensureAdminRecord()
                }
            }
        }
    }

    fun clearCloudStatus() {
        _cloudStatus.value = null
    }

    fun updateDisplayName(newName: String, onUpdated: (String) -> Unit = {}) {
        val clean = newName.trim().take(80)
        if (!isSignedIn || clean.isEmpty()) return
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            runCatching {
                user.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(clean)
                        .build()
                ).await()
                cloudRepo.ensureUserProfile()
            }.onSuccess {
                _cloudStatus.value = "Updated producer name to '$clean'"
                onUpdated(clean)
            }.onFailure { err ->
                _cloudStatus.value = "Failed to update name: ${err.localizedMessage}"
            }
        }
    }

    suspend fun checkUsernameAvailable(rawUsername: String): Boolean {
        if (!isSignedIn || rawUsername.isBlank()) return true
        return cloudRepo.checkUsernameAvailable(rawUsername).getOrDefault(true)
    }

    fun saveProfileCustomization(
        profile: UserProfileCustomization,
        previousUsername: String? = null,
        onSaved: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (!isSignedIn) {
            onSaved()
            return
        }
        val cleanName = profile.displayName.trim().take(80)
        val user = Firebase.auth.currentUser
        viewModelScope.launch {
            val saveRes = cloudRepo.saveUserCustomization(profile, previousUsername)
            if (saveRes.isFailure) {
                val err = saveRes.exceptionOrNull()
                if (err is UsernameAlreadyTakenException) {
                    _cloudStatus.value = USERNAME_TAKEN_MESSAGE
                    onError(USERNAME_TAKEN_MESSAGE)
                } else {
                    val msg = err?.localizedMessage ?: "Failed to save profile"
                    _cloudStatus.value = "Could not save profile: $msg"
                    onError(msg)
                }
                return@launch
            }
            if (user != null && cleanName.isNotEmpty()) {
                runCatching {
                    user.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                    ).await()
                }
            }
            _cloudStatus.value = "Profile customization saved & synced"
            onSaved()
        }
    }

    fun saveProjectToCloud(
        project: DawProject,
        collabEnabled: Boolean = true,
        onSaved: (CloudProjectRecord) -> Unit = {}
    ) {
        if (!isSignedIn) {
            _cloudStatus.value = "Sign in with Google to use Cloud Sync & Collaboration"
            return
        }
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = cloudRepo.saveProject(project, collabEnabled)
            _isSyncing.value = false
            result.onSuccess { record ->
                _activeCloudProjectId.value = record.id
                _lastCloudSyncMs.value = System.currentTimeMillis()
                clearPendingSync(record.id)
                _cloudStatus.value = "Hybrid synced '${record.dawProject.name}' (rev ${record.revision}) • Local + Cloud"
                onSaved(record)
            }.onFailure { err ->
                queuePendingSync(project.id)
                _autoOfflineTrigger.value += 1
                _cloudStatus.value = "Connection lost — switched to Offline & saved locally (${err.localizedMessage ?: "Offline"})"
            }
        }
    }

    fun openCloudProject(projectId: String, onLoaded: (CloudProjectRecord) -> Unit) {
        if (!isSignedIn) {
            _cloudStatus.value = "Sign in with Google to open cloud projects"
            return
        }
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = cloudRepo.loadProject(projectId)
            _isSyncing.value = false
            result.onSuccess { record ->
                _activeCloudProjectId.value = record.id
                _cloudStatus.value = "Live collab active on '${record.dawProject.name}' (${record.memberUids.size} producer${if (record.memberUids.size == 1) "" else "s"})"
                onLoaded(record)
            }.onFailure { err ->
                _cloudStatus.value = "Failed to open cloud project: ${err.localizedMessage}"
            }
        }
    }

    fun joinCollabSession(rawSessionId: String, onJoined: (CloudProjectRecord) -> Unit) {
        if (!isSignedIn) {
            _cloudStatus.value = "Sign in with Google to join collaboration sessions"
            return
        }
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = cloudRepo.joinCollabSession(rawSessionId)
            _isSyncing.value = false
            result.onSuccess { record ->
                _activeCloudProjectId.value = record.id
                _cloudStatus.value = "Joined live collab '${record.dawProject.name}' with ${record.ownerName}"
                onJoined(record)
            }.onFailure { err ->
                _cloudStatus.value = "Could not join session '${rawSessionId.trim()}': ${err.localizedMessage}"
            }
        }
    }

    fun toggleCollabOpen(projectId: String, enabled: Boolean) {
        if (!isSignedIn) {
            _cloudStatus.value = "Sign in with Google to manage collaboration"
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.setCollabEnabled(projectId, enabled)
            res.onSuccess {
                _cloudStatus.value = if (enabled) {
                    "Collaboration opened — share Session ID '$projectId'"
                } else {
                    "Collaboration locked to current members"
                }
            }.onFailure { err ->
                _cloudStatus.value = "Collab toggle failed: ${err.localizedMessage}"
            }
        }
    }

    fun pushRealtimeEditIfActive(project: DawProject) {
        if (!isSignedIn) return
        val activeId = _activeCloudProjectId.value ?: return
        if (activeId != project.id) return
        viewModelScope.launch {
            val result = cloudRepo.saveProject(project)
            result.onSuccess { record ->
                _lastCloudSyncMs.value = System.currentTimeMillis()
                clearPendingSync(record.id)
            }.onFailure {
                queuePendingSync(project.id)
                _autoOfflineTrigger.value += 1
                _cloudStatus.value = "Internet dropped — auto-switched to Offline Mode"
            }
        }
    }

    fun deleteCloudProject(projectId: String) {
        if (!isSignedIn) return
        viewModelScope.launch {
            val res = cloudRepo.deleteProject(projectId)
            res.onSuccess {
                if (_activeCloudProjectId.value == projectId) {
                    _activeCloudProjectId.value = null
                }
                _cloudStatus.value = "Removed cloud project '$projectId'"
            }.onFailure { err ->
                _cloudStatus.value = "Delete failed: ${err.localizedMessage}"
            }
        }
    }

    fun adminToggleCollab(projectId: String, enabled: Boolean) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            val res = cloudRepo.adminSetCollabEnabled(projectId, enabled)
            res.onSuccess {
                _cloudStatus.value = if (enabled) {
                    "Admin: Opened collaboration for '$projectId'"
                } else {
                    "Admin: Locked collaboration for '$projectId'"
                }
            }.onFailure { err ->
                _cloudStatus.value = "Admin collab update failed: ${err.localizedMessage}"
            }
        }
    }

    fun adminDeleteProject(projectId: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            val res = cloudRepo.adminDeleteProject(projectId)
            res.onSuccess {
                if (_activeCloudProjectId.value == projectId) {
                    _activeCloudProjectId.value = null
                }
                _cloudStatus.value = "Admin: Deleted cloud project '$projectId'"
            }.onFailure { err ->
                _cloudStatus.value = "Admin delete failed: ${err.localizedMessage}"
            }
        }
    }

    fun detachActiveCollab() {
        _activeCloudProjectId.value = null
    }

    fun queuePendingSync(projectId: String) {
        if (projectId.isBlank()) return
        val next = _pendingSyncIds.value + projectId
        _pendingSyncIds.value = next
        savePendingIds(next)
    }

    fun clearPendingSync(projectId: String) {
        if (projectId !in _pendingSyncIds.value) return
        val next = _pendingSyncIds.value - projectId
        _pendingSyncIds.value = next
        savePendingIds(next)
    }

    fun flushPendingSyncIfNeeded(currentProject: DawProject, isOnline: Boolean, syncMode: SyncMode) {
        if (!isSignedIn || !isOnline || syncMode == SyncMode.OFFLINE_ONLY) return
        if (currentProject.id in _pendingSyncIds.value && !_isSyncing.value) {
            saveProjectToCloud(currentProject)
        }
    }

    private fun loadPendingIds(): Set<String> =
        hybridPrefs?.getStringSet("pending_sync_ids", emptySet())?.toSet() ?: emptySet()

    private fun savePendingIds(ids: Set<String>) {
        hybridPrefs?.edit()?.putStringSet("pending_sync_ids", ids)?.apply()
    }
}

