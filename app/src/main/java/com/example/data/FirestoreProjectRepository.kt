package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.firebase.CloudProjectMapper
import com.example.firebase.CloudProjectRecord
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.DawProject
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

const val USERNAME_TAKEN_MESSAGE = "This name already been taken by other user"

class UsernameAlreadyTakenException(message: String = USERNAME_TAKEN_MESSAGE) : IllegalStateException(message)

@Keep
@IgnoreExtraProperties
data class AdminUserSummary(
    val userId: String = "",
    val displayName: String = "",
    val preferredStyle: String? = null,
    val updatedAt: Timestamp? = null
)

class FirestoreProjectRepository private constructor(
    private val dbProvider: () -> FirebaseFirestore
) {
    private val db: FirebaseFirestore by lazy { dbProvider() }

    constructor(db: FirebaseFirestore) : this({ db })

    constructor(context: Context) : this({
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    })

    private val auth by lazy { Firebase.auth }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun currentDisplayName(): String {
        return auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Producer"
    }

    suspend fun ensureUserProfile(preferredStyle: String? = null): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val displayName = currentDisplayName().take(80)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                preferredStyle?.takeIf { it.isNotBlank() }?.let {
                    createMap["preferredStyle"] = it.take(64)
                }
                docRef.set(createMap).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                preferredStyle?.takeIf { it.isNotBlank() }?.let {
                    updateMap["preferredStyle"] = it.take(64)
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkUsernameAvailable(rawUsername: String): Result<Boolean> {
        val key = ProfileCustomizationStorage.sanitizeUsername(rawUsername).lowercase()
        if (key.isEmpty()) return Result.success(true)
        val docPath = "usernames/$key"
        return try {
            val uid = requireUserId()
            val snap = db.collection("usernames").document(key).get().await()
            if (!snap.exists()) {
                Result.success(true)
            } else {
                val ownerUid = snap.getString("ownerUid")
                Result.success(ownerUid == uid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveUserCustomization(
        profile: UserProfileCustomization,
        previousUsername: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val displayName = profile.displayName.trim().ifBlank { currentDisplayName() }.take(80)
            val username = ProfileCustomizationStorage.sanitizeUsername(profile.username).take(32)
            val newKey = username.lowercase()
            val oldKey = previousUsername?.let { ProfileCustomizationStorage.sanitizeUsername(it).lowercase() }.orEmpty()
            val bio = profile.bio.trim().take(240)
            val pronouns = profile.pronouns.trim().take(40)
            val fontKey = profile.usernameFontKey.trim().take(40)

            // Atomically verify & claim the unique username handle first
            if (newKey.isNotEmpty() || oldKey.isNotEmpty()) {
                docPath = "usernames/${newKey.ifEmpty { oldKey }}"
                db.runTransaction { tx ->
                    // All reads must happen before any writes in a Firestore transaction
                    val newRef = if (newKey.isNotEmpty()) db.collection("usernames").document(newKey) else null
                    val oldRef = if (oldKey.isNotEmpty() && oldKey != newKey) db.collection("usernames").document(oldKey) else null

                    val newSnap = newRef?.let { tx.get(it) }
                    val oldSnap = oldRef?.let { tx.get(it) }

                    if (newSnap != null && newSnap.exists()) {
                        val existingOwner = newSnap.getString("ownerUid")
                        if (existingOwner != uid) {
                            throw UsernameAlreadyTakenException(USERNAME_TAKEN_MESSAGE)
                        }
                    }

                    if (newRef != null) {
                        tx.set(
                            newRef,
                            mapOf(
                                "usernameKey" to newKey,
                                "ownerUid" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (oldRef != null && oldSnap != null && oldSnap.exists() && oldSnap.getString("ownerUid") == uid) {
                        tx.delete(oldRef)
                    }
                }.await()
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createMap = mapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to bio,
                    "pronouns" to pronouns,
                    "usernameFontKey" to fontKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            } else {
                val updateMap = mapOf<String, Any>(
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to bio,
                    "pronouns" to pronouns,
                    "usernameFontKey" to fontKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: UsernameAlreadyTakenException) {
            Result.failure(e)
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && docPath.startsWith("usernames/")) {
                Result.failure(UsernameAlreadyTakenException(USERNAME_TAKEN_MESSAGE))
            } else {
                handleFirestoreError(e, OperationType.WRITE, docPath)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProjects(uid: String): Flow<List<CloudProjectRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "projects"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { CloudProjectMapper.fromSnapshot(it) }
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProject(projectId: String, uid: String): Flow<CloudProjectRecord?> = flow {
        if (uid.isBlank() || projectId.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val safeId = CloudProjectMapper.sanitizeId(projectId)
        val path = "projects/$safeId"
        emitAll(
            db.collection("projects").document(safeId)
                .snapshots()
                .map { doc -> CloudProjectMapper.fromSnapshot(doc) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProject(
        project: DawProject,
        collabEnabled: Boolean = true
    ): Result<CloudProjectRecord> {
        val safeId = CloudProjectMapper.sanitizeId(project.id)
        val docPath = "projects/$safeId"
        return try {
            val uid = requireUserId()
            val editorName = currentDisplayName()
            require(project.tracks.isNotEmpty()) { "Project must contain at least one track" }

            val docRef = db.collection("projects").document(safeId)
            val existingSnap = try {
                docRef.get().await()
            } catch (_: FirebaseFirestoreException) {
                null
            }

            if (existingSnap != null && existingSnap.exists()) {
                val existingRecord = CloudProjectMapper.fromSnapshot(existingSnap)
                val nextRev = (existingRecord?.revision ?: 1) + 1
                val updateMap = CloudProjectMapper.toContentUpdateMap(
                    project = project.copy(id = safeId),
                    editorUid = uid,
                    editorName = editorName,
                    nextRevision = nextRev
                )
                docRef.update(updateMap).await()
                val updated = docRef.get().await()
                val record = CloudProjectMapper.fromSnapshot(updated)
                    ?: throw IllegalStateException("Failed to read updated cloud project")
                Result.success(record)
            } else {
                val createMap = CloudProjectMapper.toCreateMap(
                    project = project.copy(id = safeId),
                    ownerUid = uid,
                    ownerName = editorName,
                    collabEnabled = collabEnabled
                )
                docRef.set(createMap).await()
                val created = docRef.get().await()
                val record = CloudProjectMapper.fromSnapshot(created)
                    ?: CloudProjectRecord(
                        id = safeId,
                        ownerId = uid,
                        ownerName = editorName,
                        memberUids = listOf(uid),
                        collabEnabled = collabEnabled,
                        revision = 1,
                        lastEditorUid = uid,
                        lastEditorName = editorName,
                        dawProject = project.copy(id = safeId)
                    )
                Result.success(record)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadProject(projectId: String): Result<CloudProjectRecord> {
        val safeId = CloudProjectMapper.sanitizeId(projectId)
        val docPath = "projects/$safeId"
        return try {
            requireUserId()
            val doc = db.collection("projects").document(safeId).get().await()
            val record = CloudProjectMapper.fromSnapshot(doc)
                ?: throw IllegalStateException("Cloud project '$safeId' not found")
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinCollabSession(rawProjectId: String): Result<CloudProjectRecord> {
        val safeId = CloudProjectMapper.sanitizeId(rawProjectId)
        val docPath = "projects/$safeId"
        return try {
            val uid = requireUserId()
            val editorName = currentDisplayName().take(80)
            require(rawProjectId.trim().isNotEmpty()) { "Enter a valid session ID" }
            val docRef = db.collection("projects").document(safeId)

            // Server-side arrayUnion joins open session without requiring prior get() permission
            docRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "lastEditorUid" to uid,
                    "lastEditorName" to editorName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val joinedDoc = docRef.get().await()
            val record = CloudProjectMapper.fromSnapshot(joinedDoc)
                ?: throw IllegalStateException("Joined session could not be loaded")
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setCollabEnabled(projectId: String, enabled: Boolean): Result<Unit> {
        val safeId = CloudProjectMapper.sanitizeId(projectId)
        val docPath = "projects/$safeId"
        return try {
            val uid = requireUserId()
            val editorName = currentDisplayName().take(80)
            db.collection("projects").document(safeId).update(
                mapOf(
                    "collabEnabled" to enabled,
                    "lastEditorUid" to uid,
                    "lastEditorName" to editorName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val safeId = CloudProjectMapper.sanitizeId(projectId)
        val docPath = "projects/$safeId"
        return try {
            requireUserId()
            db.collection("projects").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- VERIFIED STUDIO ADMIN OPERATIONS (NEVER EXPOSED ON PUBLIC LOGIN UI) ---

    suspend fun ensureAdminRecord(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!AuthProvidersManager.isVerifiedAdmin(user)) {
            return Result.failure(SecurityException("Current account is not a verified studio admin"))
        }
        val uid = user.uid
        val email = user.email?.trim()?.lowercase().orEmpty()
        val displayName = currentDisplayName().take(80)
        val docPath = "admins/$uid"
        return try {
            val docRef = db.collection("admins").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createMap = mapOf(
                    "adminUid" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to AuthProvidersManager.adminRoleForEmail(email),
                    "grantedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<AdminUserSummary>> = flow {
        val user = auth.currentUser
        if (!AuthProvidersManager.isVerifiedAdmin(user)) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc: DocumentSnapshot ->
                            val userId = doc.getString("userId") ?: doc.id
                            val displayName = doc.getString("displayName") ?: "Producer"
                            AdminUserSummary(
                                userId = userId,
                                displayName = displayName,
                                preferredStyle = doc.getString("preferredStyle"),
                                updatedAt = doc.getTimestamp("updatedAt")
                            )
                        }
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllProjectsForAdmin(): Flow<List<CloudProjectRecord>> = flow {
        val user = auth.currentUser
        if (!AuthProvidersManager.isVerifiedAdmin(user)) {
            emit(emptyList())
            return@flow
        }
        val path = "projects"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { CloudProjectMapper.fromSnapshot(it) }
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun adminSetCollabEnabled(projectId: String, enabled: Boolean): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!AuthProvidersManager.isVerifiedAdmin(user)) {
            return Result.failure(SecurityException("Verified studio admin privileges required"))
        }
        return setCollabEnabled(projectId, enabled)
    }

    suspend fun adminDeleteProject(projectId: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!AuthProvidersManager.isVerifiedAdmin(user)) {
            return Result.failure(SecurityException("Verified studio admin privileges required"))
        }
        return deleteProject(projectId)
    }
}
