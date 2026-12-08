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

    fun observePosts(userId: String): Flow<List<VibePost>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/posts"
        return db.collection("users").document(userId).collection("posts")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VibePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeVibes(userId: String): Flow<List<CampusVibe>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/vibes"
        return db.collection("users").document(userId).collection("vibes")
            .orderBy("expiresAtMillis", Query.Direction.ASCENDING)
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
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/conversations"
        return db.collection("users").document(userId).collection("conversations")
            .orderBy("updatedOrder", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeReports(userId: String): Flow<List<SafetyReport>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/reports"
        return db.collection("users").document(userId).collection("reports")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun ensureSeeded(
        userId: String,
        googleDisplayName: String?,
        googleEmail: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing seed." }

            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()
            if (snapshot.exists()) return Result.success(Unit)

            val now = System.currentTimeMillis()
            val cleanName = googleDisplayName?.trim()?.take(80)?.ifBlank { null } ?: SeedData.INITIAL_PROFILE.name
            val initials = cleanName.split(Regex("\\s+"))
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .take(2)
                .joinToString("")
                .ifBlank { "MR" }
            val handle = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').ifBlank { "student" }
            val seededProfile = SeedData.INITIAL_PROFILE.copy(
                id = uid,
                name = cleanName,
                initials = initials,
                handle = handle.take(60),
                email = googleEmail?.trim()?.take(160)?.ifBlank { null } ?: SeedData.INITIAL_PROFILE.email,
            )

            val batch = db.batch()
            val workspacePayload = mapOf(
                "userId" to uid,
                "finishedOnboarding" to false,
                "campusVerified" to false,
                "bannerDismissed" to false,
                "profile" to seededProfile.toMap(),
                "votedPostIds" to emptyList<String>(),
                "joinedHubIds" to listOf("tech", "music"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(userRef, workspacePayload)

            SeedData.INITIAL_POSTS.forEachIndexed { idx, post ->
                val postId = sanitizeDocId(post.id, "post")
                val adjusted = post.copy(
                    authorId = if (post.authorId == "maya") uid else post.authorId,
                    createdAtMillis = now - idx * 60_000L
                )
                batch.set(userRef.collection("posts").document(postId), adjusted.toCreateMap(uid))
            }

            SeedData.initialVibes(now).forEach { vibe ->
                val vibeId = sanitizeDocId(vibe.id, "vibe")
                batch.set(userRef.collection("vibes").document(vibeId), vibe.toCreateMap(uid))
            }

            SeedData.INITIAL_CONVERSATIONS.forEachIndexed { idx, convo ->
                val convoId = sanitizeDocId(convo.id, "chat")
                val adjusted = convo.copy(updatedOrder = now - idx * 60_000L)
                batch.set(userRef.collection("conversations").document(convoId), adjusted.toCreateMap(uid))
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

    suspend fun createPost(userId: String, post: VibePost): Result<Unit> {
        val postId = sanitizeDocId(post.id, "post")
        val path = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(post.body.isNotBlank() && post.body.length <= 1000) { "Post body must be 1..1000 chars." }
            db.collection("users").document(uid).collection("posts").document(postId)
                .set(post.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostComments(userId: String, postId: String, comments: List<PostComment>): Result<Unit> {
        val cleanId = sanitizeDocId(postId, "post")
        val path = "users/$userId/posts/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(comments.size <= 100) { "Comments list exceeds 100 limit." }
            db.collection("users").document(uid).collection("posts").document(cleanId)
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

    suspend fun createVibe(userId: String, vibe: CampusVibe): Result<Unit> {
        val vibeId = sanitizeDocId(vibe.id, "vibe")
        val path = "users/$userId/vibes/$vibeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(vibe.title.isNotBlank() && vibe.title.length <= 120) { "Vibe title must be 1..120 chars." }
            db.collection("users").document(uid).collection("vibes").document(vibeId)
                .set(vibe.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVibe(userId: String, vibeId: String): Result<Unit> {
        val cleanId = sanitizeDocId(vibeId, "vibe")
        val path = "users/$userId/vibes/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            db.collection("users").document(uid).collection("vibes").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createConversation(userId: String, conversation: Conversation): Result<Unit> {
        val convoId = sanitizeDocId(conversation.id, "chat")
        val path = "users/$userId/conversations/$convoId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            db.collection("users").document(uid).collection("conversations").document(convoId)
                .set(conversation.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversation(userId: String, conversationId: String, fields: Map<String, Any>): Result<Unit> {
        val convoId = sanitizeDocId(conversationId, "chat")
        val path = "users/$userId/conversations/$convoId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("conversations").document(convoId)
                .update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createReport(userId: String, report: SafetyReport): Result<Unit> {
        val reportId = sanitizeDocId(report.id, "rep")
        val path = "users/$userId/reports/$reportId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            db.collection("users").document(uid).collection("reports").document(reportId)
                .set(report.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(userId: String, reportId: String, status: String): Result<Unit> {
        val cleanId = sanitizeDocId(reportId, "rep")
        val path = "users/$userId/reports/$cleanId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(status in listOf("pending", "under_review", "actioned", "dismissed")) { "Invalid report status." }
            db.collection("users").document(uid).collection("reports").document(cleanId)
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
