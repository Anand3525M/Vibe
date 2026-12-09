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
    val cityClusterVerified: Boolean,
    val cityCluster: String,
    val showSensitiveMedia: Boolean,
    val age18Confirmed: Boolean,
    val discreetNotifications: Boolean,
    val notificationsEnabled: Boolean,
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
            ?: throw IllegalStateException("Please sign in with Google before continuing.")
    }

    private fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "${fallbackPrefix}-${System.currentTimeMillis()}" }
    }

    private fun <T> Flow<T>.handleFirestoreCatch(
        operation: OperationType,
        path: String,
        requireCurrentUser: Boolean = true,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (!requireCurrentUser || auth.currentUser != null) {
            handleFirestoreError(firestoreError ?: error, operation, path)
        }
        throw error
    }

    // --- 1. Private User Workspace, Blocks & Zero-Knowledge Ownership ---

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
                    campusId = doc.campusId.ifBlank { "iitd" },
                    finishedOnboarding = doc.finishedOnboarding,
                    campusVerified = doc.campusVerified,
                    cityClusterVerified = doc.cityClusterVerified,
                    cityCluster = doc.cityCluster.ifBlank {
                        SeedData.campusById(doc.campusId.ifBlank { "iitd" }).cityCluster
                    },
                    showSensitiveMedia = doc.showSensitiveMedia,
                    age18Confirmed = doc.age18Confirmed,
                    discreetNotifications = doc.discreetNotifications,
                    notificationsEnabled = doc.notificationsEnabled,
                    bannerDismissed = doc.bannerDismissed,
                    profile = doc.profile,
                    votedPostIds = doc.votedPostIds.toSet(),
                    joinedHubIds = doc.joinedHubIds.toSet(),
                )
            }
            .handleFirestoreCatch(OperationType.GET, path)
    }

    fun observeBlocks(userId: String): Flow<List<BlockedItem>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/blocks"
        return db.collection("users").document(userId).collection("blocks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BlockedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observePrivatePosts(userId: String): Flow<List<PrivatePostRef>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/privatePosts"
        return db.collection("users").document(userId).collection("privatePosts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PrivatePostRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeCustomCampuses(): Flow<List<CampusInfo>> {
        val path = "customCampuses"
        return db.collection("customCampuses")
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CustomCampusDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toCampusInfo() }
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    suspend fun createCustomCampus(campus: CampusInfo): Result<CampusInfo> {
        val campusId = sanitizeDocId(campus.id, "campus")
        val path = "customCampuses/$campusId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "id" to campusId,
                "name" to campus.name.trim().take(160),
                "shortName" to campus.name.trim().take(60),
                "location" to campus.location.trim().take(100).ifBlank { campus.cityCluster },
                "cityCluster" to campus.cityCluster.trim().take(80).ifBlank { "All India Campus Cluster" },
                "domain" to campus.domain.trim().lowercase().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("customCampuses").document(campusId).set(payload).await()
            Result.success(campus.copy(id = campusId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- 2. Shared Live Campus Streams ---

    fun observeCampusProfiles(campusId: String, customCampuses: List<CampusInfo> = emptyList(), limit: Long = 60): Flow<List<StudentProfile>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val path = "campuses/$cleanCampus/profiles"
        val campusName = SeedData.campusById(cleanCampus, customCampuses).name
        return db.collection("campuses").document(cleanCampus).collection("profiles")
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CampusProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .map { it.toStudentProfile(campusName) }
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observePosts(campusId: String, limit: Long = 35): Flow<List<VibePost>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val path = "campuses/$cleanCampus/posts"
        return db.collection("campuses").document(cleanCampus).collection("posts")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VibePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observePostComments(campusId: String, postId: String, limit: Long = 200): Flow<List<PostComment>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val path = "campuses/$cleanCampus/posts/$cleanPost/comments"
        return db.collection("campuses").document(cleanCampus).collection("posts").document(cleanPost)
            .collection("comments")
            .orderBy("createdAtMillis", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeContextNotes(campusId: String, postId: String, limit: Long = 25): Flow<List<PeerContextNote>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val path = "campuses/$cleanCampus/posts/$cleanPost/contextNotes"
        return db.collection("campuses").document(cleanCampus).collection("posts").document(cleanPost)
            .collection("contextNotes")
            .orderBy("createdAtMillis", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PeerContextNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeAnonRequestsForPost(campusId: String, postId: String): Flow<List<AnonDmRequest>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val path = "campuses/$cleanCampus/posts/$cleanPost/anonRequests"
        return db.collection("campuses").document(cleanCampus).collection("posts").document(cleanPost)
            .collection("anonRequests")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AnonDmRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeAnonRequestsForComment(campusId: String, postId: String, commentId: String): Flow<List<AnonDmRequest>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val cleanComment = sanitizeDocId(commentId, "c")
        val path = "campuses/$cleanCampus/posts/$cleanPost/comments/$cleanComment/anonRequests"
        return db.collection("campuses").document(cleanCampus).collection("posts").document(cleanPost)
            .collection("comments").document(cleanComment).collection("anonRequests")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AnonDmRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeVibes(campusId: String, limit: Long = 50): Flow<List<CampusVibe>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val path = "campuses/$cleanCampus/vibes"
        return db.collection("campuses").document(cleanCampus).collection("vibes")
            .orderBy("expiresAtMillis", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CampusVibe::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.isExpired }
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeHubs(campusId: String, limit: Long = 50): Flow<List<Hub>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val path = "campuses/$cleanCampus/hubs"
        return db.collection("campuses").document(cleanCampus).collection("hubs")
            .orderBy("members", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Hub::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeReports(campusId: String, limit: Long = 50): Flow<List<SafetyReport>> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val path = "campuses/$cleanCampus/reports"
        return db.collection("campuses").document(cleanCampus).collection("reports")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    // --- 3. Two-Party Live Conversations & Subcollection Messages ---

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
            .handleFirestoreCatch(OperationType.LIST, path)
    }

    fun observeConversationMessages(conversationId: String, limit: Long = 200): Flow<List<ChatMessage>> {
        val cleanId = sanitizeDocId(conversationId, "chat")
        val path = "conversations/$cleanId/messages"
        return db.collection("conversations").document(cleanId).collection("messages")
            .orderBy("createdAtMillis", Query.Direction.ASCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .handleFirestoreCatch(OperationType.LIST, path)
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
                .ifBlank { "AS" }
            val handle = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').ifBlank { "student" }
            val cleanEmail = googleEmail?.trim()?.take(160)?.ifBlank { null }
            val resolvedEmail = cleanEmail ?: ""
            val isAcademicEmail = cleanEmail != null && ContentSafetyGuard.isValidAcademicEmail(cleanEmail)
            val matchedCampus = SeedData.CAMPUSES.firstOrNull { c ->
                c.domain.isNotBlank() && cleanEmail?.endsWith("@${c.domain}", ignoreCase = true) == true
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val resolvedCampusId: String

            if (!userSnap.exists()) {
                resolvedCampusId = matchedCampus?.id ?: "iitd"
                val campusInfo = matchedCampus ?: SeedData.campusById(resolvedCampusId)
                val seededProfile = SeedData.INITIAL_PROFILE.copy(
                    id = uid,
                    name = cleanName,
                    initials = initials,
                    handle = handle.take(60),
                    campusId = resolvedCampusId,
                    campus = campusInfo.name,
                    cityCluster = campusInfo.cityCluster,
                    cityClusterVerified = true,
                    email = resolvedEmail,
                )
                val workspacePayload = mapOf(
                    "userId" to uid,
                    "campusId" to resolvedCampusId,
                    "finishedOnboarding" to false,
                    "campusVerified" to isAcademicEmail,
                    "cityClusterVerified" to true,
                    "cityCluster" to campusInfo.cityCluster,
                    "showSensitiveMedia" to false,
                    "age18Confirmed" to false,
                    "discreetNotifications" to true,
                    "notificationsEnabled" to true,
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
                resolvedCampusId = sanitizeDocId(existingDoc?.campusId ?: "iitd", "iitd")
                if (existingDoc != null && !existingDoc.campusVerified && isAcademicEmail) {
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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

            // Note: Starter student profiles are supplied in-memory without writing spoofed seeded docs to /profiles.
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
                if (adjusted.anonymous) {
                    batch.set(
                        db.collection("users").document(uid).collection("privatePosts").document(postId),
                        mapOf(
                            "userId" to uid,
                            "campusId" to cleanCampus,
                            "postId" to postId,
                            "targetType" to "post",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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
                        "cityCluster" to profile.cityCluster.take(80).ifBlank { "Delhi NCR" },
                        "name" to profile.name.take(80).ifBlank { "Student" },
                        "pseudonym" to profile.pseudonym.take(60).ifBlank { "Quiet Comet" },
                        "initials" to profile.initials.take(4).ifBlank { "ST" },
                        "handle" to profile.handle.take(60).ifBlank { "student" },
                        "year" to profile.year.take(40).ifBlank { "2nd year" },
                        "major" to profile.major.take(80).ifBlank { "Computer Science" },
                        "bio" to profile.bio.take(300),
                        "lookingFor" to profile.lookingFor.take(200),
                        "intent" to profile.intent.take(80).ifBlank { "Friends & Vibe" },
                        "gender" to profile.gender.take(40),
                        "lookingForGender" to profile.lookingForGender.take(40).ifBlank { "Everyone" },
                        "avatarTone" to AvatarTone.fromKey(profile.avatarTone).key,
                        "interests" to profile.interests.take(20),
                        "activity" to profile.activity.take(200).ifBlank { "Active on Vibe" },
                        "campusVerified" to campusVerified,
                        "cityClusterVerified" to profile.cityClusterVerified,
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

    // --- 6. Shared Posts, Comments, Context Notes, Vibes & Hubs ---

    suspend fun createPost(campusId: String, post: VibePost): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val postId = sanitizeDocId(post.id, "post")
        val path = "campuses/$cleanCampus/posts/$postId"
        return try {
            val uid = requireUserId()
            val safety = ContentSafetyGuard.validateContentSafety(post.body)
            require(safety.allowed) { safety.violationMessage ?: "Post blocked by safety policy." }
            require(post.body.isNotBlank() && post.body.length <= 1000) { "Post body must be 1..1000 chars." }

            val batch = db.batch()
            if (post.anonymous) {
                batch.set(
                    db.collection("users").document(uid).collection("privatePosts").document(postId),
                    mapOf(
                        "userId" to uid,
                        "campusId" to cleanCampus,
                        "postId" to postId,
                        "targetType" to "post",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.set(
                db.collection("campuses").document(cleanCampus).collection("posts").document(postId),
                post.toCreateMap(uid, cleanCampus)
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

    suspend fun addSubcollectionComment(
        campusId: String,
        postId: String,
        comment: PostComment,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val commentId = sanitizeDocId(comment.id, "c")
        val path = "campuses/$cleanCampus/posts/$cleanPost/comments/$commentId"
        return try {
            val uid = requireUserId()
            val safety = ContentSafetyGuard.validateContentSafety(comment.body)
            require(safety.allowed) { safety.violationMessage ?: "Comment blocked by safety policy." }

            val postRef = db.collection("campuses").document(cleanCampus).collection("posts").document(cleanPost)
            val batch = db.batch()
            if (comment.anonymous) {
                batch.set(
                    db.collection("users").document(uid).collection("privatePosts").document(commentId),
                    mapOf(
                        "userId" to uid,
                        "campusId" to cleanCampus,
                        "postId" to commentId,
                        "parentPostId" to cleanPost,
                        "targetType" to "comment",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.set(
                postRef.collection("comments").document(commentId),
                comment.copy(id = commentId).toSubcollectionCreateMap(uid, cleanCampus, cleanPost)
            )
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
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

    suspend fun addContextNote(
        campusId: String,
        postId: String,
        note: PeerContextNote,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val noteId = sanitizeDocId(note.id, "note")
        val path = "campuses/$cleanCampus/posts/$cleanPost/contextNotes/$noteId"
        return try {
            val uid = requireUserId()
            val safety = ContentSafetyGuard.validateContentSafety(note.body)
            require(safety.allowed) { safety.violationMessage ?: "Note blocked by safety policy." }
            require(note.body.trim().length in 5..400) { "Context note must be 5..400 characters." }

            db.collection("campuses").document(cleanCampus)
                .collection("posts").document(cleanPost)
                .collection("contextNotes").document(noteId)
                .set(note.copy(id = noteId).toCreateMap(uid, cleanCampus, cleanPost))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleContextNoteHelpful(
        campusId: String,
        postId: String,
        note: PeerContextNote,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val noteId = sanitizeDocId(note.id, "note")
        val path = "campuses/$cleanCampus/posts/$cleanPost/contextNotes/$noteId"
        return try {
            val uid = requireUserId()
            val nextHelpful = if (uid in note.helpfulUids) {
                note.helpfulUids.filter { it != uid }
            } else {
                (note.helpfulUids + uid).distinct().take(500)
            }
            db.collection("campuses").document(cleanCampus)
                .collection("posts").document(cleanPost)
                .collection("contextNotes").document(noteId)
                .update(
                    mapOf(
                        "helpfulUids" to nextHelpful,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostUpvote(userId: String, campusId: String, post: VibePost, nextVotedIds: List<String>, addingVote: Boolean): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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

    suspend fun createVibe(campusId: String, vibe: CampusVibe): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val vibeId = sanitizeDocId(vibe.id, "vibe")
        val path = "campuses/$cleanCampus/vibes/$vibeId"
        return try {
            val uid = requireUserId()
            val safety = ContentSafetyGuard.validateContentSafety("${vibe.title} ${vibe.description}")
            require(safety.allowed) { safety.violationMessage ?: "Vibe blocked by safety policy." }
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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

    // --- 7. Live 2-Party Conversations, Zero-Knowledge Anon Requests & Messages ---

    suspend fun createConversation(campusId: String, conversation: Conversation): Result<Unit> {
        val convoId = sanitizeDocId(conversation.id, "chat")
        val path = "conversations/$convoId"
        return try {
            val uid = requireUserId()
            val cleanCampus = sanitizeDocId(campusId, "iitd")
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

    suspend fun createAnonDmConversationAndInvite(
        campusId: String,
        postId: String,
        commentId: String?,
        conversation: Conversation,
        senderAlias: String,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(postId, "post")
        val cleanComment = commentId?.let { sanitizeDocId(it, "c") }
        val convoId = sanitizeDocId(conversation.id, "chat")
        val path = "conversations/$convoId"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.set(
                db.collection("conversations").document(convoId),
                conversation.copy(
                    id = convoId,
                    anonPostId = cleanPost,
                    anonCommentId = cleanComment,
                    anonCampusId = cleanCampus,
                ).toCreateMap(uid, cleanCampus)
            )
            val invite = AnonDmRequest(
                id = convoId,
                conversationId = convoId,
                postId = cleanPost,
                commentId = cleanComment,
                senderUid = uid,
                senderAlias = senderAlias,
                context = conversation.context,
            )
            val reqRef = if (!cleanComment.isNullOrBlank()) {
                db.collection("campuses").document(cleanCampus)
                    .collection("posts").document(cleanPost)
                    .collection("comments").document(cleanComment)
                    .collection("anonRequests").document(convoId)
            } else {
                db.collection("campuses").document(cleanCampus)
                    .collection("posts").document(cleanPost)
                    .collection("anonRequests").document(convoId)
            }
            batch.set(reqRef, invite.toCreateMap(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptAnonDmRequest(
        campusId: String,
        request: AnonDmRequest,
    ): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(request.postId, "post")
        val cleanConvo = sanitizeDocId(request.conversationId, "chat")
        val path = "conversations/$cleanConvo"
        return try {
            val uid = requireUserId()
            val reqRef = if (!request.commentId.isNullOrBlank()) {
                val cleanComment = sanitizeDocId(request.commentId, "c")
                db.collection("campuses").document(cleanCampus)
                    .collection("posts").document(cleanPost)
                    .collection("comments").document(cleanComment)
                    .collection("anonRequests").document(cleanConvo)
            } else {
                db.collection("campuses").document(cleanCampus)
                    .collection("posts").document(cleanPost)
                    .collection("anonRequests").document(cleanConvo)
            }

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("conversations").document(cleanConvo),
                mapOf(
                    "memberUids" to listOf(request.senderUid, uid).distinct(),
                    "accepted" to true,
                    "unread" to false,
                    "unreadByUids" to emptyList<String>(),
                    "preview" to "Anonymous hello accepted · Say hi!",
                    "updatedOrder" to System.currentTimeMillis(),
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

    suspend fun declineAnonDmRequest(campusId: String, request: AnonDmRequest): Result<Unit> {
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanPost = sanitizeDocId(request.postId, "post")
        val cleanConvo = sanitizeDocId(request.conversationId, "chat")
        val path = "campuses/$cleanCampus/posts/$cleanPost/anonRequests/$cleanConvo"
        return try {
            requireUserId()
            val reqRef = if (!request.commentId.isNullOrBlank()) {
                val cleanComment = sanitizeDocId(request.commentId, "c")
                db.collection("campuses").document(cleanCampus)
                    .collection("posts").document(cleanPost)
                    .collection("comments").document(cleanComment)
                    .collection("anonRequests").document(cleanConvo)
            } else {
                db.collection("campuses").document(cleanCampus)
                    .collection("posts").document(cleanPost)
                    .collection("anonRequests").document(cleanConvo)
            }
            reqRef.update(
                mapOf(
                    "status" to "declined",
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

    suspend fun sendConversationMessage(
        convo: Conversation,
        message: ChatMessage,
        senderUid: String,
        senderDisplayName: String,
        summaryFields: Map<String, Any>,
    ): Result<Unit> {
        val convoId = sanitizeDocId(convo.id, "chat")
        val msgId = sanitizeDocId(message.id, "msg")
        val path = "conversations/$convoId/messages/$msgId"
        return try {
            val uid = requireUserId()
            check(uid == senderUid) { "Sender mismatch." }
            val safety = ContentSafetyGuard.validateContentSafety(message.displayBody)
            require(safety.allowed) { safety.violationMessage ?: "Message blocked by safety policy." }

            val convoRef = db.collection("conversations").document(convoId)
            val batch = db.batch()
            batch.set(
                convoRef.collection("messages").document(msgId),
                message.copy(id = msgId).toSubcollectionCreateMap(uid, senderDisplayName)
            )
            val payload = summaryFields.toMutableMap().apply {
                put("messagesCount", FieldValue.increment(1L))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(convoRef, payload)
            batch.commit().await()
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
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
        val cleanCampus = sanitizeDocId(campusId, "iitd")
        val cleanReport = sanitizeDocId(reportId, "rep")
        val path = "campuses/$cleanCampus/reports/$cleanReport"
        return try {
            requireUserId()
            require(status in listOf("under_review", "actioned", "dismissed")) { "Unsupported report status." }
            db.collection("campuses").document(cleanCampus).collection("reports").document(cleanReport)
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
