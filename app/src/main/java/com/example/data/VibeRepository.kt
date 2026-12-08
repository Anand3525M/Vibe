package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class PersistedAppState(
    val campusId: String,
    val finishedOnboarding: Boolean,
    val campusVerified: Boolean,
    val bannerDismissed: Boolean,
    val profile: StudentProfile,
    val votedPostIds: Set<String>,
    val joinedHubIds: Set<String>,
)

class VibeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "${fallbackPrefix}-${System.currentTimeMillis()}" }
    }

    // --- 1. Private User Workspace & Blocks ---

    fun observeAppState(userId: String): Flow<PersistedAppState?> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) return@map null
                val doc = snapshot.toObject(
                    UserWorkspaceDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@map null
                PersistedAppState(
                    campusId = doc.campusId.ifBlank { "northstar" },
                    finishedOnboarding = doc.finishedOnboarding,
                    campusVerified = doc.campusVerified,
                    bannerDismissed = doc.bannerDismissed,
                    profile = doc.profile,
                    votedPostIds = doc.votedPostIds.toSet(),
                    joinedHubIds = doc.joinedHubIds.toSet(),
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeBlocks(userId: String): Flow<List<BlockedItem>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/blocks"
        return db.collection("users").document(userId).collection("blocks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BlockedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    // --- 2. Shared Live Campus Streams ---

    fun observeCampusProfiles(campusId: String, limit: Long = 50): Flow<List<StudentProfile>> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/profiles"
        val campusName = SeedData.campusById(cleanCampus).name
        return db.collection("campuses").document(cleanCampus).collection("profiles")
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CampusProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toStudentProfile(campusName) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observePosts(campusId: String, limit: Long = 25): Flow<List<VibePost>> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/posts"
        return db.collection("campuses").document(cleanCampus).collection("posts")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VibePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeVibes(campusId: String, limit: Long = 50): Flow<List<CampusVibe>> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/vibes"
        return db.collection("campuses").document(cleanCampus).collection("vibes")
            .orderBy("expiresAtMillis", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CampusVibe::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.isExpired }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeHubs(campusId: String, limit: Long = 50): Flow<List<Hub>> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/hubs"
        return db.collection("campuses").document(cleanCampus).collection("hubs")
            .orderBy("members", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Hub::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeReports(campusId: String, limit: Long = 50): Flow<List<SafetyReport>> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/reports"
        return db.collection("campuses").document(cleanCampus).collection("reports")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    // --- 3. Two-Party Live Conversations ---

    fun observeConversations(userId: String, limit: Long = 50): Flow<List<Conversation>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "conversations"
        return db.collection("conversations")
            .whereArrayContains("memberUids", userId)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedOrder }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    // --- 4. Initialization & Seeding ---

    suspend fun ensureWorkspaceAndCampusSeeded(
        userId: String,
        googleDisplayName: String?,
        googleEmail: String?,
    ): Result<String> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing seed." }

            val now = System.currentTimeMillis()
            val cleanName = googleDisplayName?.trim()?.take(80)?.ifBlank { null } ?: SeedData.INITIAL_PROFILE.name
            val initials = cleanName.split(Regex("\\s+"))
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .take(2)
                .joinToString("")
                .ifBlank { "MR" }
            val handle = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').ifBlank { "student" }
            val cleanEmail = googleEmail?.trim()?.take(160)?.ifBlank { null }
            val resolvedEmail = cleanEmail ?: SeedData.INITIAL_PROFILE.email
            val isGoogleEmailCampusFormat = cleanEmail != null && Regex(
                "^[^\\s@]+@([^\\s@]+\\.(edu|ac\\.in)|coet\\.in)$",
                RegexOption.IGNORE_CASE
            ).matches(cleanEmail)
            val matchedCampus = SeedData.CAMPUSES.firstOrNull { c ->
                cleanEmail?.endsWith("@${c.domain}", ignoreCase = true) == true
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val resolvedCampusId: String

            if (!userSnap.exists()) {
                resolvedCampusId = matchedCampus?.id ?: "northstar"
                val campusInfo = matchedCampus ?: SeedData.campusById(resolvedCampusId)
                val seededProfile = SeedData.INITIAL_PROFILE.copy(
                    id = uid,
                    name = cleanName,
                    initials = initials,
                    handle = handle.take(60),
                    campusId = resolvedCampusId,
                    campus = campusInfo.name,
                    email = resolvedEmail,
                )
                val workspacePayload = mapOf(
                    "userId" to uid,
                    "campusId" to resolvedCampusId,
                    "finishedOnboarding" to false,
                    "campusVerified" to isGoogleEmailCampusFormat,
                    "bannerDismissed" to false,
                    "profile" to seededProfile.toMap(),
                    "votedPostIds" to emptyList<String>(),
                    "joinedHubIds" to listOf("tech", "music"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(workspacePayload).await()
            } else {
                val existingDoc = userSnap.toObject(UserWorkspaceDoc::class.java)
                resolvedCampusId = sanitizeDocId(existingDoc?.campusId ?: "northstar", "northstar")
                if (existingDoc != null && !existingDoc.campusVerified && isGoogleEmailCampusFormat) {
                    userRef.update(
                        mapOf(
                            "campusVerified" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            ensureCampusSeeded(uid, resolvedCampusId).getOrThrow()

            val existingConvos = db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .limit(1)
                .get()
                .await()
            if (existingConvos.isEmpty) {
                val convoBatch = db.batch()
                SeedData.initialConversations(uid, cleanName, resolvedCampusId).forEachIndexed { idx, convo ->
                    val convoId = sanitizeDocId(convo.id, "chat")
                    val adjusted = convo.copy(updatedOrder = now - idx * 60_000L)
                    convoBatch.set(db.collection("conversations").document(convoId), adjusted.toCreateMap(uid, resolvedCampusId))
                }
                convoBatch.commit().await()
            }

            Result.success(resolvedCampusId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureCampusSeeded(uid: String, campusId: String): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/hubs"
        return try {
            val campusRef = db.collection("campuses").document(cleanCampus)
            val existingHubs = campusRef.collection("hubs")
                .limit(1)
                .get()
                .await()

            if (!existingHubs.isEmpty) return Result.success(Unit)

            val now = System.currentTimeMillis()
            val batch = db.batch()

            SeedData.STUDENTS.forEach { student ->
                val profileId = sanitizeDocId("${cleanCampus}_${student.id}", "stu")
                val campusStudent = student.copy(id = profileId, campusId = cleanCampus, campus = SeedData.campusById(cleanCampus).name)
                batch.set(
                    campusRef.collection("profiles").document(profileId),
                    campusStudent.toPublicCampusProfileMap(ownerUid = uid, targetCampusId = cleanCampus, campusVerified = true, seeded = true)
                )
            }

            SeedData.HUBS.forEachIndexed { idx, hub ->
                val hubId = sanitizeDocId(hub.id, "hub")
                val adjustedHub = hub.copy(
                    id = hubId,
                    userId = uid,
                    campusId = cleanCampus,
                    createdAtMillis = now - idx * 60_000L,
                )
                batch.set(campusRef.collection("hubs").document(hubId), adjustedHub.toCreateMap(uid, cleanCampus))
            }

            SeedData.INITIAL_POSTS.forEachIndexed { idx, post ->
                val postId = sanitizeDocId("${post.id}_$cleanCampus", "post")
                val adjusted = post.copy(
                    id = postId,
                    campusId = cleanCampus,
                    createdAtMillis = now - idx * 60_000L,
                )
                batch.set(campusRef.collection("posts").document(postId), adjusted.toCreateMap(uid, cleanCampus))
            }

            SeedData.initialVibes(cleanCampus, now).forEach { vibe ->
                val vibeId = sanitizeDocId(vibe.id, "vibe")
                batch.set(campusRef.collection("vibes").document(vibeId), vibe.toCreateMap(uid, cleanCampus))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 5. Workspace & Profile Mutations ---

    suspend fun updateWorkspace(userId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPublicCampusProfile(
        userId: String,
        campusId: String,
        profile: StudentProfile,
        campusVerified: Boolean,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val path = "campuses/$cleanCampus/profiles/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing profile publish." }
            val docRef = db.collection("campuses").document(cleanCampus).collection("profiles").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(profile.toPublicCampusProfileMap(uid, cleanCampus, campusVerified, seeded = false)).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to profile.name.take(80).ifBlank { "Student" },
                        "pseudonym" to profile.pseudonym.take(60).ifBlank { "Quiet Comet" },
                        "initials" to profile.initials.take(4).ifBlank { "ST" },
                        "handle" to profile.handle.take(60).ifBlank { "student" },
                        "year" to profile.year.take(40).ifBlank { "2nd year" },
                        "major" to profile.major.take(80).ifBlank { "Undeclared" },
                        "bio" to profile.bio.take(300),
                        "lookingFor" to profile.lookingFor.take(200),
                        "avatarTone" to AvatarTone.fromKey(profile.avatarTone).key,
                        "interests" to profile.interests.take(20),
                        "activity" to profile.activity.take(200).ifBlank { "Active on Vibe" },
                        "campusVerified" to campusVerified,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 6. Shared Posts, Vibes & Hubs Mutations ---

    suspend fun createPost(campusId: String, post: VibePost): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val postId = sanitizeDocId(post.id, "post")
        val path = "campuses/$cleanCampus/posts/$postId"
        return try {
            val uid = requireUserId()
            require(post.body.isNotBlank() && post.body.length <= 1000) { "Post body must be 1..1000 chars." }
            db.collection("campuses").document(cleanCampus).collection("posts").document(postId)
                .set(post.toCreateMap(uid, cleanCampus)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostUpvote(userId: String, campusId: String, post: VibePost, nextVotedIds: List<String>, addingVote: Boolean): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val cleanPostId = sanitizeDocId(post.id, "post")
        val path = "campuses/$cleanCampus/posts/$cleanPostId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val nextUpvotedBy = if (addingVote) {
                (post.upvotedBy + uid).distinct().take(500)
            } else {
                post.upvotedBy.filter { it != uid }
            }
            val nextUpvotes = (post.upvotes + if (addingVote) 1L else -1L).coerceAtLeast(0L)

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "votedPostIds" to nextVotedIds.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("campuses").document(cleanCampus).collection("posts").document(cleanPostId),
                mapOf(
                    "upvotes" to nextUpvotes,
                    "upvotedBy" to nextUpvotedBy,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostComments(campusId: String, postId: String, comments: List<PostComment>): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val cleanId = sanitizeDocId(postId, "post")
        val path = "campuses/$cleanCampus/posts/$cleanId"
        return try {
            requireUserId()
            require(comments.size <= 100) { "Comments list exceeds 100 limit." }
            db.collection("campuses").document(cleanCampus).collection("posts").document(cleanId)
                .update(
                    mapOf(
                        "comments" to comments.map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createVibe(campusId: String, vibe: CampusVibe): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val vibeId = sanitizeDocId(vibe.id, "vibe")
        val path = "campuses/$cleanCampus/vibes/$vibeId"
        return try {
            val uid = requireUserId()
            require(vibe.title.isNotBlank() && vibe.title.length <= 120) { "Vibe title must be 1..120 chars." }
            db.collection("campuses").document(cleanCampus).collection("vibes").document(vibeId)
                .set(vibe.toCreateMap(uid, cleanCampus)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVibe(campusId: String, vibeId: String): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val cleanId = sanitizeDocId(vibeId, "vibe")
        val path = "campuses/$cleanCampus/vibes/$cleanId"
        return try {
            requireUserId()
            db.collection("campuses").document(cleanCampus).collection("vibes").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createHub(userId: String, campusId: String, hub: Hub, nextJoinedHubIds: List<String>): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val hubId = sanitizeDocId(hub.id, "hub")
        val path = "campuses/$cleanCampus/hubs/$hubId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(hub.name.isNotBlank() && hub.name.length <= 80) { "Hub name must be 1..80 chars." }
            val batch = db.batch()
            batch.set(
                db.collection("campuses").document(cleanCampus).collection("hubs").document(hubId),
                hub.toCreateMap(uid, cleanCampus)
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "joinedHubIds" to nextJoinedHubIds.take(50),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHubMembership(
        userId: String,
        campusId: String,
        hub: Hub,
        joining: Boolean,
        nextJoinedHubIds: List<String>,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val hubId = sanitizeDocId(hub.id, "hub")
        val path = "campuses/$cleanCampus/hubs/$hubId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val nextMemberUids = if (joining) {
                (hub.memberUids + uid).distinct().take(500)
            } else {
                hub.memberUids.filter { it != uid }
            }
            val nextMembers = (hub.members + if (joining) 1L else -1L).coerceAtLeast(0L)

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "joinedHubIds" to nextJoinedHubIds.take(50),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("campuses").document(cleanCampus).collection("hubs").document(hubId),
                mapOf(
                    "members" to nextMembers,
                    "memberUids" to nextMemberUids,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 7. Live 2-Party Conversations ---

    suspend fun createConversation(campusId: String, conversation: Conversation): Result<Unit> {
        val convoId = sanitizeDocId(conversation.id, "chat")
        val path = "conversations/$convoId"
        return try {
            val uid = requireUserId()
            val cleanCampus = sanitizeDocId(campusId, "northstar")
            db.collection("conversations").document(convoId)
                .set(conversation.toCreateMap(uid, cleanCampus)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversation(conversationId: String, fields: Map<String, Any>): Result<Unit> {
        val convoId = sanitizeDocId(conversationId, "chat")
        val path = "conversations/$convoId"
        return try {
            requireUserId()
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("conversations").document(convoId)
                .update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 8. Safety Reports & Personal Blocks ---

    suspend fun createReport(campusId: String, report: SafetyReport): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val reportId = sanitizeDocId(report.id, "rep")
        val path = "campuses/$cleanCampus/reports/$reportId"
        return try {
            val uid = requireUserId()
            db.collection("campuses").document(cleanCampus).collection("reports").document(reportId)
                .set(report.toCreateMap(uid, cleanCampus)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(campusId: String, reportId: String, status: String): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "northstar")
        val cleanId = sanitizeDocId(reportId, "rep")
        val path = "campuses/$cleanCampus/reports/$cleanId"
        return try {
            requireUserId()
            require(status in listOf("pending", "under_review", "actioned", "dismissed")) { "Invalid report status." }
            db.collection("campuses").document(cleanCampus).collection("reports").document(cleanId)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBlock(userId: String, item: BlockedItem): Result<Unit> {
        val blockId = sanitizeDocId(item.id, "blk")
        val path = "users/$userId/blocks/$blockId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            db.collection("users").document(uid).collection("blocks").document(blockId)
                .set(item.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBlock(userId: String, id: String): Result<Unit> {
        val blockId = sanitizeDocId(id, "blk")
        val path = "users/$userId/blocks/$blockId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            db.collection("users").document(uid).collection("blocks").document(blockId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
