package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.serialization.Serializable

enum class AvatarTone(val key: String, val label: String) {
    VIOLET("violet", "Violet"),
    DEEP("deep", "Deep tone"),
    SLATE("slate", "Slate tone");

    companion object {
        fun fromKey(key: String): AvatarTone = entries.firstOrNull { it.key == key } ?: DEEP
    }
}

enum class RevealStage(val level: Int, val label: String) {
    STAGE_1_MASKED(1, "Stage 1 · masked"),
    STAGE_2_PARTIAL(2, "Stage 2 · limited profile"),
    STAGE_3_UNVEILED(3, "Stage 3 · full profile");
}

@Serializable
data class CampusInfo(
    val id: String,
    val name: String,
    val location: String,
    val domain: String,
    val cityCluster: String = "Delhi NCR",
)

@Keep
@IgnoreExtraProperties
data class CustomCampusDoc(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val location: String = "",
    val cityCluster: String = "Delhi NCR",
    val domain: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCampusInfo(): CampusInfo = CampusInfo(
        id = id.ifBlank { docId },
        name = name,
        location = location,
        domain = domain,
        cityCluster = cityCluster.ifBlank { "All India Campus Cluster" },
    )
}

@Keep
@IgnoreExtraProperties
@Serializable
data class StudentProfile(
    val id: String = "",
    val name: String = "",
    val pseudonym: String = "",
    val initials: String = "",
    val handle: String = "",
    val year: String = "",
    val major: String = "",
    val bio: String = "",
    val lookingFor: String = "Study partners & campus friends",
    val campus: String = "IIT Delhi",
    val campusId: String = "iitd",
    val cityCluster: String = "Delhi NCR",
    val intent: String = "Friends & Vibe",
    val gender: String = "",
    val lookingForGender: String = "Everyone",
    val cityClusterVerified: Boolean = true,
    val email: String = "aarav@iitd.ac.in",
    val avatarTone: String = AvatarTone.DEEP.key,
    val interests: List<String> = emptyList(),
    val activity: String = "",
    @get:Exclude val socialHandles: Map<String, String> = emptyMap(),
) {
    @get:Exclude
    val firstName: String
        get() = name.trim().split(Regex("\\s+")).firstOrNull().orEmpty().ifBlank { pseudonym }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(128).ifBlank { "student" },
        "name" to name.take(80).ifBlank { "Student" },
        "pseudonym" to pseudonym.take(60).ifBlank { "Quiet Comet" },
        "initials" to initials.take(4).ifBlank { "ST" },
        "handle" to handle.take(60).ifBlank { "student" },
        "year" to year.take(40).ifBlank { "2nd year" },
        "major" to major.take(80).ifBlank { "Computer Science" },
        "bio" to bio.take(300),
        "lookingFor" to lookingFor.take(200),
        "campus" to campus.take(160).ifBlank { SeedData.CAMPUSES.first().name },
        "campusId" to campusId.take(128).ifBlank { "iitd" },
        "cityCluster" to cityCluster.take(80).ifBlank { "Delhi NCR" },
        "intent" to intent.take(80).ifBlank { "Friends & Vibe" },
        "gender" to gender.take(40),
        "lookingForGender" to lookingForGender.take(40).ifBlank { "Everyone" },
        "cityClusterVerified" to cityClusterVerified,
        "email" to email.take(160),
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "interests" to interests.take(20),
        "activity" to activity.take(200),
    )

    fun toPublicCampusProfileMap(
        ownerUid: String,
        targetCampusId: String,
        campusVerified: Boolean,
        seeded: Boolean = false,
    ): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "iitd" },
        "cityCluster" to cityCluster.take(80).ifBlank { "Delhi NCR" },
        "name" to name.take(80).ifBlank { "Student" },
        "pseudonym" to pseudonym.take(60).ifBlank { "Quiet Comet" },
        "initials" to initials.take(4).ifBlank { "ST" },
        "handle" to handle.take(60).ifBlank { "student" },
        "year" to year.take(40).ifBlank { "2nd year" },
        "major" to major.take(80).ifBlank { "Computer Science" },
        "bio" to bio.take(300),
        "lookingFor" to lookingFor.take(200),
        "intent" to intent.take(80).ifBlank { "Friends & Vibe" },
        "gender" to gender.take(40),
        "lookingForGender" to lookingForGender.take(40).ifBlank { "Everyone" },
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "interests" to interests.take(20),
        "activity" to activity.take(200).ifBlank { "Active on Vibe" },
        "campusVerified" to campusVerified,
        "cityClusterVerified" to cityClusterVerified,
        "seeded" to seeded,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CampusProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val cityCluster: String = "Delhi NCR",
    val name: String = "",
    val pseudonym: String = "",
    val initials: String = "",
    val handle: String = "",
    val year: String = "",
    val major: String = "",
    val bio: String = "",
    val lookingFor: String = "",
    val intent: String = "Friends & Vibe",
    val gender: String = "",
    val lookingForGender: String = "Everyone",
    val avatarTone: String = AvatarTone.DEEP.key,
    val interests: List<String> = emptyList(),
    val activity: String = "",
    val campusVerified: Boolean = false,
    val cityClusterVerified: Boolean = true,
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toStudentProfile(campusName: String): StudentProfile = StudentProfile(
        id = id,
        name = name,
        pseudonym = pseudonym,
        initials = initials,
        handle = handle,
        year = year,
        major = major,
        bio = bio,
        lookingFor = lookingFor,
        campus = campusName,
        campusId = campusId,
        cityCluster = cityCluster,
        intent = intent.ifBlank { "Friends & Vibe" },
        gender = gender,
        lookingForGender = lookingForGender.ifBlank { "Everyone" },
        cityClusterVerified = cityClusterVerified,
        email = "",
        avatarTone = avatarTone,
        interests = interests,
        activity = activity,
    )
}

@Keep
@IgnoreExtraProperties
@Serializable
data class PostComment(
    val id: String = "",
    val postId: String = "",
    val campusId: String = "",
    val userId: String = "",
    val authorId: String = "",
    val author: String = "",
    val initials: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val body: String = "",
    val time: String = "",
    val anonymous: Boolean = false,
    val alias: String? = null,
    val parentCommentId: String? = null,
    val hiddenByModeration: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val replies: List<PostComment> = emptyList(),
) {
    fun toMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "id" to id,
            "authorId" to authorId,
            "author" to author,
            "initials" to initials,
            "avatarTone" to AvatarTone.fromKey(avatarTone).key,
            "body" to body,
            "time" to time,
            "anonymous" to anonymous,
            "replies" to replies.map { it.toMap() },
        )
        if (!alias.isNullOrBlank()) base["alias"] = alias.take(80)
        return base
    }

    fun toSubcollectionCreateMap(
        ownerUid: String,
        targetCampusId: String,
        targetPostId: String,
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "id" to id.take(128),
            "postId" to targetPostId.take(128),
            "campusId" to targetCampusId.take(128),
            "userId" to if (anonymous) "anonymous" else ownerUid,
            "authorId" to if (anonymous) "anon" else ownerUid,
            "author" to author.take(80).ifBlank { if (anonymous) "Anonymous student" else "Student" },
            "initials" to initials.take(4).ifBlank { if (anonymous) "?" else "ST" },
            "avatarTone" to AvatarTone.fromKey(avatarTone).key,
            "body" to body.take(600),
            "time" to time.take(40).ifBlank { "just now" },
            "anonymous" to anonymous,
            "hiddenByModeration" to hiddenByModeration,
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!parentCommentId.isNullOrBlank()) {
            map["parentCommentId"] = parentCommentId.take(128)
        }
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class PeerContextNote(
    @DocumentId val id: String = "",
    val postId: String = "",
    val campusId: String = "",
    val userId: String = "",
    val authorLabel: String = "Campus peer note",
    val body: String = "",
    val helpfulUids: List<String> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String, targetCampusId: String, targetPostId: String): Map<String, Any> = mapOf(
        "id" to id.take(128),
        "postId" to targetPostId.take(128),
        "campusId" to targetCampusId.take(128),
        "userId" to ownerUid,
        "authorLabel" to authorLabel.take(80).ifBlank { "Campus peer note" },
        "body" to body.take(400),
        "helpfulUids" to helpfulUids.take(500),
        "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class AnonDmRequest(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val postId: String = "",
    val commentId: String? = null,
    val senderUid: String = "",
    val senderAlias: String = "",
    val context: String = "",
    val status: String = "pending", // "pending" | "accepted" | "declined"
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(senderUid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "conversationId" to conversationId.take(128),
            "postId" to postId.take(128),
            "senderUid" to senderUid,
            "senderAlias" to senderAlias.take(80).ifBlank { "Campus Peer" },
            "context" to context.take(240).ifBlank { "Replying to your anonymous post" },
            "status" to "pending",
            "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!commentId.isNullOrBlank()) {
            map["commentId"] = commentId.take(128)
        }
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class PrivatePostRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "",
    val postId: String = "",
    val parentPostId: String? = null,
    val targetType: String = "post", // "post" | "comment"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VibePost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val cityCluster: String = "Delhi NCR",
    val authorId: String = "",
    val author: String = "",
    val initials: String = "",
    val handle: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val time: String = "",
    val body: String = "",
    val tag: String = "",
    val upvotes: Long = 0L,
    val upvotedBy: List<String> = emptyList(),
    val comments: List<PostComment> = emptyList(),
    val commentCount: Long = 0L,
    val hubIds: List<String> = emptyList(),
    val anonymous: Boolean = false,
    val alias: String? = null,
    val sensitivityLevel: String = SensitivityLevel.NONE.key,
    val blurReason: String = "",
    val hiddenByModeration: Boolean = false,
    val media: String? = null,
    val customMediaUri: String? = null,
    val telegramFileId: String? = null,
    val telegramThumbFileId: String? = null,
    val telegramMessageId: Long? = null,
    val mediaType: String? = null, // "image" | "video"
    val reaction: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val hasAttachableMedia: Boolean
        get() = !telegramFileId.isNullOrBlank() || !customMediaUri.isNullOrBlank() || !media.isNullOrBlank()

    @get:Exclude
    val sensitivity: SensitivityLevel
        get() = SensitivityLevel.fromKey(sensitivityLevel)

    @get:Exclude
    val isAfterDark: Boolean
        get() = tag.contains("After-Dark", ignoreCase = true) ||
            sensitivity == SensitivityLevel.ADULT_18

    fun resolvedCommentCount(subcommentsCount: Int = 0): Int =
        maxOf(comments.sumOf { 1 + it.replies.size }, commentCount.toInt(), subcommentsCount)

    fun displayTimeLabel(nowMillis: Long = System.currentTimeMillis()): String {
        if (createdAtMillis <= 0L) return time.ifBlank { "recently" }
        val diff = (nowMillis - createdAtMillis).coerceAtLeast(0L)
        return when {
            diff < 60_000L -> "just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            else -> "${diff / 86_400_000L}d ago"
        }
    }

    fun toCreateMap(ownerUid: String, targetCampusId: String): Map<String, Any> = mapOf(
        "userId" to if (anonymous) "anonymous" else ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "iitd" },
        "cityCluster" to cityCluster.take(80).ifBlank { "Delhi NCR" },
        "authorId" to if (anonymous) "anon" else ownerUid,
        "author" to if (anonymous) "Anonymous student" else author.take(80).ifBlank { "Student" },
        "initials" to if (anonymous) "?" else initials.take(4).ifBlank { "ST" },
        "handle" to if (anonymous) "anonymous" else handle.take(60).ifBlank { "student" },
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "time" to time.take(40).ifBlank { "just now" },
        "body" to body.take(1000),
        "tag" to tag.take(60).ifBlank { "Campus life" },
        "upvotes" to upvotes.coerceAtLeast(0L),
        "upvotedBy" to upvotedBy.take(500),
        "comments" to comments.take(100).map { it.toMap() },
        "commentCount" to commentCount.coerceAtLeast(0L),
        "hubIds" to hubIds.take(20),
        "anonymous" to anonymous,
        "alias" to alias?.take(80)?.takeIf { it.isNotBlank() },
        "sensitivityLevel" to SensitivityLevel.fromKey(sensitivityLevel).key,
        "blurReason" to blurReason.take(120),
        "hiddenByModeration" to hiddenByModeration,
        "media" to media?.take(200)?.takeIf { it.isNotBlank() },
        "customMediaUri" to customMediaUri?.take(1000)?.takeIf { it.isNotBlank() },
        "telegramFileId" to telegramFileId?.take(256)?.takeIf { it.isNotBlank() },
        "telegramThumbFileId" to telegramThumbFileId?.take(256)?.takeIf { it.isNotBlank() },
        "telegramMessageId" to telegramMessageId?.coerceAtLeast(0L),
        "mediaType" to mediaType?.takeIf { it == "image" || it == "video" },
        "reaction" to reaction?.take(120)?.takeIf { it.isNotBlank() },
        "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CampusVibe(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val authorId: String = "",
    val pseudonym: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val hours: Long = 6L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = System.currentTimeMillis() + 6 * 3_600_000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val isExpired: Boolean get() = System.currentTimeMillis() > expiresAtMillis

    fun toCreateMap(ownerUid: String, targetCampusId: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "iitd" },
        "authorId" to authorId.take(128).ifBlank { ownerUid },
        "pseudonym" to pseudonym.take(60).ifBlank { "Quiet Comet" },
        "title" to title.take(120),
        "description" to description.take(300),
        "category" to category.take(60).ifBlank { "Spontaneous" },
        "hours" to hours.coerceIn(1L, 48L),
        "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
        "expiresAtMillis" to expiresAtMillis.coerceAtLeast(createdAtMillis.coerceAtLeast(0L)),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class Hub(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val name: String = "",
    val category: String = "Community",
    val description: String = "",
    val iconKey: String = "group",
    val cover: String? = null,
    val members: Long = 1L,
    val active: Long = 1L,
    val memberUids: List<String> = emptyList(),
    val pinnedEvent: String = "",
    val eventTime: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String, targetCampusId: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "iitd" },
        "name" to name.take(80).ifBlank { "Campus Hub" },
        "category" to category.take(40).ifBlank { "Community" },
        "description" to description.take(300).ifBlank { "A campus interest community." },
        "iconKey" to iconKey.take(40).ifBlank { "group" },
        "cover" to cover?.take(60)?.takeIf { it.isNotBlank() },
        "members" to members.coerceAtLeast(0L),
        "active" to active.coerceAtLeast(0L),
        "memberUids" to memberUids.take(500),
        "pinnedEvent" to pinnedEvent.take(160),
        "eventTime" to eventTime.take(60),
        "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
@Serializable
data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val body: String = "",
    val mine: Boolean = false,
    val time: String = "",
    val kind: String = "text", // "text" | "meetup_ping"
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    @get:Exclude
    val displayBody: String get() = body.ifBlank { text }

    fun isFromUser(uid: String): Boolean = if (senderId.isNotBlank()) senderId == uid else mine

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "senderId" to senderId,
        "text" to displayBody,
        "mine" to mine,
        "time" to time,
        "kind" to kind,
    )

    fun toSubcollectionCreateMap(senderUid: String, displayName: String): Map<String, Any> = mapOf(
        "id" to id.take(128),
        "senderId" to senderUid,
        "senderName" to displayName.take(80).ifBlank { "Student" },
        "body" to displayBody.take(2000),
        "time" to time.take(40).ifBlank { "now" },
        "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val memberUids: List<String> = emptyList(),
    val initiatorId: String = "",
    val initiatorName: String = "",
    val participantId: String = "",
    val name: String = "",
    val alias: String = "",
    val initials: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val anonymous: Boolean = false,
    val anonymousTargetId: String? = null,
    val anonPostId: String? = null,
    val anonCommentId: String? = null,
    val anonCampusId: String? = null,
    val accepted: Boolean = false,
    val unread: Boolean = false,
    val unreadByUids: List<String> = emptyList(),
    val context: String = "",
    val preview: String = "",
    val time: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val messagesCount: Long = 0L,
    val stageLevel: Long = 1L,
    val myOptIn: Boolean = false,
    val otherOptIn: Boolean = false,
    val optInUids: List<String> = emptyList(),
    val seededPeer: Boolean = false,
    val updatedOrder: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val stage: RevealStage
        get() = when {
            stageLevel >= 3L -> RevealStage.STAGE_3_UNVEILED
            stageLevel == 2L -> RevealStage.STAGE_2_PARTIAL
            else -> RevealStage.STAGE_1_MASKED
        }

    @get:Exclude
    val requiresScreenshotProtection: Boolean
        get() = stageLevel < 3L || anonymous || context.contains("After-Dark", ignoreCase = true) || context.contains("Blind match", ignoreCase = true)

    fun effectiveTotalMessages(subcollectionMessages: List<ChatMessage> = emptyList()): Int =
        maxOf(messages.size, messagesCount.toInt(), subcollectionMessages.size)

    fun isUnreadFor(uid: String): Boolean =
        if (!seededPeer) uid in unreadByUids else unread || (uid in unreadByUids)

    fun hasUserOptedIn(uid: String): Boolean =
        (uid in optInUids) || (seededPeer && myOptIn)

    fun hasOtherOptedIn(uid: String): Boolean =
        if (seededPeer) otherOptIn else memberUids.any { it != uid && it in optInUids }

    /**
     * Computes reveal stage strictly from explicit mutual opt-in consent.
     * NEVER auto-unmasks purely from message counts.
     */
    fun computeStageFromOptIns(nextOptInUids: List<String>, nextOtherOptIn: Boolean = otherOptIn): Long {
        if (seededPeer) {
            val meIn = optInUids.isNotEmpty() || nextOptInUids.isNotEmpty()
            return when {
                meIn && nextOtherOptIn -> 3L
                meIn || nextOtherOptIn -> 2L
                else -> 1L
            }
        }
        val activeMembers = memberUids.distinct()
        val distinctConsents = nextOptInUids.distinct()
        return when {
            activeMembers.size >= 2 && activeMembers.all { it in distinctConsents } -> 3L
            distinctConsents.isNotEmpty() -> 2L
            else -> 1L
        }
    }

    fun counterpartFullName(currentUid: String): String {
        if (seededPeer || currentUid == initiatorId || initiatorName.isBlank()) return name
        return initiatorName
    }

    fun visibleDisplayName(currentUid: String): String {
        val fullName = counterpartFullName(currentUid)
        return when {
            stage == RevealStage.STAGE_3_UNVEILED -> fullName
            stage == RevealStage.STAGE_2_PARTIAL && !anonymous -> fullName.split(" ").firstOrNull() ?: alias
            else -> alias
        }
    }

    fun balanceRatio(loadedMessages: List<ChatMessage>, uid: String): Float {
        if (loadedMessages.isEmpty()) return 0f
        val mineCount = loadedMessages.count { it.isFromUser(uid) }
        val otherCount = loadedMessages.size - mineCount
        val maxCount = maxOf(mineCount, otherCount)
        if (maxCount == 0) return 0f
        return minOf(mineCount, otherCount).toFloat() / maxCount.toFloat()
    }

    fun eligibleForMutualPrompt(loadedMessages: List<ChatMessage>, uid: String): Boolean =
        loadedMessages.size >= 5 && balanceRatio(loadedMessages, uid) >= 0.40f

    fun toCreateMap(ownerUid: String, targetCampusId: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "iitd" },
        "memberUids" to memberUids.ifEmpty { listOf(ownerUid) }.take(2),
        "initiatorId" to initiatorId.take(128).ifBlank { ownerUid },
        "initiatorName" to initiatorName.take(80).ifBlank { "Student" },
        "participantId" to participantId.take(128).ifBlank { "student" },
        "name" to name.take(80).ifBlank { "Anonymous student" },
        "alias" to alias.take(80).ifBlank { "Campus Ghost" },
        "initials" to initials.take(4).ifBlank { "?" },
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "anonymous" to anonymous,
        "anonymousTargetId" to anonymousTargetId?.take(128)?.takeIf { it.isNotBlank() },
        "anonPostId" to anonPostId?.take(128)?.takeIf { it.isNotBlank() },
        "anonCommentId" to anonCommentId?.take(128)?.takeIf { it.isNotBlank() },
        "anonCampusId" to anonCampusId?.take(128)?.takeIf { it.isNotBlank() },
        "accepted" to accepted,
        "unread" to unread,
        "unreadByUids" to unreadByUids.take(2),
        "context" to context.take(240).ifBlank { "Campus hello" },
        "preview" to preview.take(300),
        "time" to time.take(40).ifBlank { "now" },
        "messages" to messages.take(300).map { it.toMap() },
        "messagesCount" to maxOf(messages.size.toLong(), messagesCount).coerceAtLeast(0L),
        "stageLevel" to stageLevel.coerceIn(1L, 3L),
        "myOptIn" to myOptIn,
        "otherOptIn" to otherOptIn,
        "optInUids" to optInUids.take(2),
        "seededPeer" to seededPeer,
        "updatedOrder" to updatedOrder.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val targetType: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val preview: String = "",
    val reason: String = "",
    val reporterId: String = "",
    val status: String = "pending",
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String, targetCampusId: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "iitd" },
        "targetType" to targetType.take(60).ifBlank { "post" },
        "targetId" to targetId.take(128).ifBlank { "unknown" },
        "targetName" to targetName.take(100).ifBlank { "Student" },
        "preview" to preview.take(400),
        "reason" to reason.take(120).ifBlank { SeedData.REPORT_REASONS.first() },
        "reporterId" to reporterId.take(128).ifBlank { ownerUid },
        "status" to status.takeIf { it in listOf("pending", "under_review", "actioned", "dismissed") }.orEmpty().ifBlank { "pending" },
        "createdAtMillis" to createdAtMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class BlockedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = "profile", // "profile" | "thread"
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "kind" to if (kind == "thread") "thread" else "profile",
        "label" to label.take(120).ifBlank { "Hidden item" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class UserWorkspaceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "iitd",
    val finishedOnboarding: Boolean = false,
    val campusVerified: Boolean = false,
    val cityClusterVerified: Boolean = true,
    val cityCluster: String = "Delhi NCR",
    val showSensitiveMedia: Boolean = false,
    val age18Confirmed: Boolean = false,
    val discreetNotifications: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val bannerDismissed: Boolean = false,
    val profile: StudentProfile = SeedData.INITIAL_PROFILE,
    val votedPostIds: List<String> = emptyList(),
    val joinedHubIds: List<String> = listOf("tech", "music"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object SeedData {
    val CAMPUSES: List<CampusInfo> get() = IndianCollegesCatalog.ALL_CAMPUSES

    fun campusById(id: String, customCampuses: List<CampusInfo> = emptyList()): CampusInfo =
        customCampuses.firstOrNull { it.id == id }
            ?: CAMPUSES.firstOrNull { it.id == id }
            ?: CAMPUSES.first()

    val INTEREST_OPTIONS = listOf(
        "Dev / Tech",
        "Music",
        "Design",
        "Gaming",
        "Sports",
        "Film",
        "Study groups",
        "Photography",
        "Startups",
        "AI & ML",
        "Fitness",
        "Reading",
        "Chai & Coffee"
    )

    val INTENT_OPTIONS = listOf(
        "All",
        "Dating / Crush",
        "Study & Startups",
        "Friends & Vibe",
        "After-Dark 🌙",
    )

    val GENDER_OPTIONS = listOf("Prefer not to say", "Woman", "Man", "Non-binary")
    val LOOKING_FOR_GENDER_OPTIONS = listOf("Everyone", "Women", "Men", "Non-binary")

    val YEARS = listOf("1st year", "2nd year", "3rd year", "4th year", "Postgrad", "Class of 2027", "Class of 2028")

    val FEED_FILTERS = listOf(
        "For you",
        "After-Dark 🌙",
        "Blind match 💌",
        "Confessions",
        "Meetups",
        "Campus life",
        "Study buddies",
        "Design + making",
        "Tech projects",
        "Music",
        "Gaming",
        "Sports"
    )

    val HUB_CATEGORIES = listOf("All", "Tech", "Sports", "Arts", "Gaming", "Academic", "Social", "Community")

    val PSEUDONYM_POOL = listOf(
        "Quiet Comet",
        "Matcha Circuit",
        "Neon Chai",
        "Solar Fox",
        "Rooftop Echo",
        "Paper Rocket",
        "Velvet Rain",
        "Midnight Chalk",
    )

    val MAJOR_SUGGESTIONS = listOf(
        "Computer Science",
        "Electronics & ECE",
        "Design & Media",
        "Commerce & Econ",
        "Mechanical Engg",
        "Medicine / Biotech",
    )

    val LOOKING_FOR_SUGGESTIONS = listOf(
        "Study partners & chai walks",
        "Blind match or real campus crush",
        "Hackathon & startup co-founders",
        "Music jams & photo walks",
        "Late-night hostel hangout crew",
    )

    val REPORT_REASONS = listOf(
        "Harassment or bullying",
        "Doxxing or private info leak",
        "Spam or misleading",
        "Non-consensual or illegal 18+",
        "Fake identity"
    )

    val INITIAL_PROFILE = StudentProfile(
        id = "aarav",
        name = "Aarav Sharma",
        pseudonym = "Quiet Comet",
        initials = "AS",
        handle = "aarav.s",
        year = "2nd year",
        major = "Computer Science",
        bio = "Shipping late-night side projects, lo-fi playlists, and always down for tapri chai after labs.",
        lookingFor = "Study partners & late-night build buddies",
        campus = "IIT Delhi",
        campusId = "iitd",
        cityCluster = "Delhi NCR",
        intent = "Study & Startups",
        email = "aarav@iitd.ac.in",
        avatarTone = AvatarTone.DEEP.key,
        interests = listOf("Dev / Tech", "Music", "Startups", "Chai & Coffee"),
        activity = "Found 2 hackathon teammates this week"
    )

    val STUDENTS = listOf(
        StudentProfile(
            id = "ananya",
            name = "Ananya Nair",
            pseudonym = "Matcha Circuit",
            initials = "AN",
            handle = "ananya.n",
            year = "2nd year",
            major = "Computer Science",
            bio = "Learning in public. Currently deep in distributed systems, filter coffee, and acoustic covers.",
            lookingFor = "Blind match or serious systems study buddy",
            campus = "IIT Delhi",
            campusId = "iitd",
            cityCluster = "Delhi NCR",
            intent = "Dating / Crush",
            gender = "Woman",
            lookingForGender = "Everyone",
            avatarTone = AvatarTone.VIOLET.key,
            interests = listOf("Dev / Tech", "Music", "Study groups", "AI & ML"),
            activity = "Looking for a Sunday cafe study partner"
        ),
        StudentProfile(
            id = "kabir",
            name = "Kabir Mehta",
            pseudonym = "Paper Rocket",
            initials = "KM",
            handle = "kabir.makes",
            year = "3rd year",
            major = "Interaction Design",
            bio = "Designing micro-interactions and shooting 35mm film around campus gates.",
            lookingFor = "Creative co-founders & film walk buddies",
            campus = "IIT Delhi",
            campusId = "iitd",
            cityCluster = "Delhi NCR",
            intent = "Study & Startups",
            gender = "Man",
            lookingForGender = "Everyone",
            avatarTone = AvatarTone.DEEP.key,
            interests = listOf("Design", "Dev / Tech", "Film", "Photography"),
            activity = "Hosting Midnight Demo & Chai"
        ),
        StudentProfile(
            id = "riya",
            name = "Riya Deshmukh",
            pseudonym = "Velvet Rain",
            initials = "RD",
            handle = "riya.d",
            year = "1st year",
            major = "Media & Culture",
            bio = "New to the city. Camera roll is 80% monsoon skies and campus dogs.",
            lookingFor = "Honest late-night talks or a Blind match",
            campus = "IIT Delhi",
            campusId = "iitd",
            cityCluster = "Delhi NCR",
            intent = "After-Dark 🌙",
            gender = "Woman",
            lookingForGender = "Everyone",
            avatarTone = AvatarTone.SLATE.key,
            interests = listOf("Film", "Music", "Photography", "Chai & Coffee"),
            activity = "Active in After-Dark & Blind match"
        ),
        StudentProfile(
            id = "devansh",
            name = "Devansh Kulkarni",
            pseudonym = "Neon Chai",
            initials = "DK",
            handle = "dev.builds",
            year = "4th year",
            major = "Electronics & ECE",
            bio = "Hack nights, bad puns, and 5v5 hostel football before midnight curfew.",
            lookingFor = "Hackathon teammates & pickup football",
            campus = "IIT Delhi",
            campusId = "iitd",
            cityCluster = "Delhi NCR",
            intent = "Friends & Vibe",
            gender = "Man",
            lookingForGender = "Everyone",
            avatarTone = AvatarTone.DEEP.key,
            interests = listOf("Dev / Tech", "Sports", "Gaming", "Startups"),
            activity = "Posted a teammate call in Build Hub"
        )
    )

    val HUBS = listOf(
        Hub(
            id = "tech",
            cover = "study",
            name = "Build / Tech",
            category = "Tech",
            description = "Ideas, side projects, placements, and debugging buddies.",
            iconKey = "code",
            members = 842,
            active = 36,
            pinnedEvent = "Campus Hack Night · SAC Studio",
            eventTime = "Thu, 8:30 PM"
        ),
        Hub(
            id = "music",
            cover = "event",
            name = "Music & Jam Room",
            category = "Arts",
            description = "Trade late-night playlists, find bandmates, and jam on the lawns.",
            iconKey = "music",
            members = 521,
            active = 22,
            pinnedEvent = "Acoustic session on OAT steps",
            eventTime = "Fri, 7:30 PM"
        ),
        Hub(
            id = "sports",
            name = "Hostel Sports & Runs",
            category = "Sports",
            description = "Evening badminton, 5v5 football, and morning 5k runs.",
            iconKey = "sports",
            members = 408,
            active = 18,
            pinnedEvent = "Sunset five-a-side · Main ground",
            eventTime = "Today, 5:45 PM"
        ),
        Hub(
            id = "hackathons",
            cover = "study",
            name = "Hackathons & Startups",
            category = "Tech",
            description = "Find your crew for SIH, ETHIndia, and weekend sprints.",
            iconKey = "flash",
            members = 294,
            active = 13,
            pinnedEvent = "Founder Pitch & Chai · Incubation Wing",
            eventTime = "Sat, 5:00 PM"
        ),
        Hub(
            id = "gaming",
            name = "Games Lounge",
            category = "Gaming",
            description = "Valo 5-stacks, FIFA hostel leagues, and co-op chill sessions.",
            iconKey = "gaming",
            members = 674,
            active = 27,
            pinnedEvent = "Hostel LAN Night · Common Room",
            eventTime = "Fri, 10:00 PM"
        ),
        Hub(
            id = "study_together",
            cover = "study",
            name = "Exam & Study Pods",
            category = "Academic",
            description = "Silent Pomodoro sprints, midsem notes, and placement prep.",
            iconKey = "study",
            members = 630,
            active = 24,
            pinnedEvent = "Central Library 3rd floor sprint",
            eventTime = "Daily, 8:00 PM"
        ),
        Hub(
            id = "confessions",
            cover = "community",
            name = "Confessions & After-Dark",
            category = "Community",
            description = "Unfiltered late-night campus thoughts, crushes, and honest advice.",
            iconKey = "masked",
            members = 1256,
            active = 49,
            pinnedEvent = "Midnight AMA · Strictly consensual & blurred",
            eventTime = "Nightly, 11:00 PM"
        )
    )

    fun initialVibes(campusId: String, now: Long = System.currentTimeMillis()): List<CampusVibe> = listOf(
        CampusVibe(
            id = "vibe-study-$campusId",
            campusId = campusId,
            authorId = "ananya",
            pseudonym = "Matcha Circuit",
            title = "Library 3rd floor Systems sprint",
            description = "Quiet coworking + tapri chai break at 9 PM.",
            category = "Study",
            hours = 6,
            createdAtMillis = now - 30 * 60_000L,
            expiresAtMillis = now + 5 * 3_600_000L
        ),
        CampusVibe(
            id = "vibe-walk-$campusId",
            campusId = campusId,
            authorId = "riya",
            pseudonym = "Velvet Rain",
            title = "Evening photowalk near main lawns",
            description = "Bring any phone/camera, chill banter only.",
            category = "Spontaneous",
            hours = 3,
            createdAtMillis = now - 20 * 60_000L,
            expiresAtMillis = now + 2 * 3_600_000L
        ),
        CampusVibe(
            id = "vibe-blind-$campusId",
            campusId = campusId,
            authorId = "kabir",
            pseudonym = "Paper Rocket",
            title = "Anyone up for a blind coffee vibe?",
            description = "Stage 1 masked chat first, coffee near canteen only if we click.",
            category = "Blind match",
            hours = 2,
            createdAtMillis = now - 10 * 60_000L,
            expiresAtMillis = now + 110 * 60_000L
        )
    )

    val INITIAL_POSTS = listOf(
        VibePost(
            id = "post-study",
            authorId = "ananya",
            author = "Ananya Nair",
            initials = "AN",
            handle = "ananya.n",
            avatarTone = AvatarTone.VIOLET.key,
            time = "12 min ago",
            body = "Anyone else revising OS / Systems tonight? Central library 3rd floor around 8 PM. Bring your doubts, I'll grab biscuits from Nescafe.",
            tag = "Study buddies",
            hubIds = listOf("tech", "hackathons", "study_together"),
            upvotes = 24,
            commentCount = 2,
            media = "study",
            comments = listOf(
                PostComment(
                    id = "c-study-1",
                    authorId = "riya",
                    author = "Riya Deshmukh",
                    initials = "RD",
                    avatarTone = AvatarTone.SLATE.key,
                    body = "I'm in — finally a reason to step out of hostel 😅",
                    time = "4 min",
                    replies = listOf(
                        PostComment(
                            id = "c-study-1-r1",
                            authorId = "ananya",
                            author = "Ananya Nair",
                            initials = "AN",
                            avatarTone = AvatarTone.VIOLET.key,
                            body = "See you there! I'll save the corner window table.",
                            time = "2 min"
                        )
                    )
                )
            )
        ),
        VibePost(
            id = "post-afterdark",
            authorId = "anon",
            author = "Anonymous student",
            initials = "?",
            handle = "anonymous",
            avatarTone = AvatarTone.DEEP.key,
            time = "24 min ago",
            body = "Unpopular After-Dark take: half of campus relationships only survive midsems because library AC works better than hostel coolers. What's your most honest situationship lesson from this semester?",
            tag = "After-Dark 🌙",
            hubIds = listOf("confessions"),
            upvotes = 42,
            commentCount = 1,
            anonymous = true,
            alias = "Midnight Chalk",
            sensitivityLevel = SensitivityLevel.ADULT_18.key,
            blurReason = "18+ After-Dark campus banter & dating",
            reaction = "18+ blurred by default",
        ),
        VibePost(
            id = "post-blindmatch",
            authorId = "anon",
            author = "Anonymous student",
            initials = "?",
            handle = "anonymous",
            avatarTone = AvatarTone.VIOLET.key,
            time = "38 min ago",
            body = "Looking for a genuine Blind Match before fest week — 3rd year design/tech person, into indie Hindi music, late-night walks, and terrible puns. Say hi if you want Stage 1 masked chat.",
            tag = "Blind match 💌",
            hubIds = listOf("confessions"),
            upvotes = 31,
            anonymous = true,
            alias = "Neon Chai",
            reaction = "Mutual opt-in only",
        ),
        VibePost(
            id = "post-anon",
            authorId = "anon",
            author = "Anonymous student",
            initials = "?",
            handle = "anonymous",
            avatarTone = AvatarTone.DEEP.key,
            time = "48 min ago",
            body = "Is it normal to feel like everyone found their friend group in week one except you? 1st year hostel blues hitting hard tonight.",
            tag = "Confessions",
            hubIds = listOf("confessions"),
            upvotes = 56,
            commentCount = 1,
            anonymous = true,
            alias = "Campus Ghost",
            sensitivityLevel = SensitivityLevel.DISTRESSING.key,
            blurReason = "Mental health & loneliness",
            reaction = "You're not alone",
            comments = listOf(
                PostComment(
                    id = "c-anon-1",
                    authorId = "anon",
                    author = "Anonymous student",
                    initials = "?",
                    avatarTone = AvatarTone.VIOLET.key,
                    body = "You're definitely not behind. Most friend circles in 1st sem are temporary. Happy to grab chai tomorrow!",
                    time = "12 min",
                    anonymous = true,
                    alias = "Velvet Rain"
                )
            )
        ),
        VibePost(
            id = "post-show",
            authorId = "kabir",
            author = "Kabir Mehta",
            initials = "KM",
            handle = "kabir.makes",
            avatarTone = AvatarTone.DEEP.key,
            time = "1 hr ago",
            body = "Midnight Demo & Chai is tonight near SAC steps. Bring any tiny app, sketch, or synth patch you're tinkering with — no pitch decks.",
            tag = "Design + making",
            upvotes = 38,
            media = "event"
        ),
        VibePost(
            id = "post-build",
            authorId = "devansh",
            author = "Devansh Kulkarni",
            initials = "DK",
            handle = "dev.builds",
            avatarTone = AvatarTone.DEEP.key,
            time = "45 min ago",
            body = "Need one Android/Kotlin teammate for this weekend's hackathon — problem statement is campus carpooling & mess menu alerts.",
            tag = "Tech projects",
            hubIds = listOf("tech", "hackathons"),
            upvotes = 21
        ),
    )

    fun initialConversations(uid: String, myName: String, campusId: String): List<Conversation> = listOf(
        Conversation(
            id = "chat-$uid-ananya",
            userId = uid,
            campusId = campusId,
            memberUids = listOf(uid),
            initiatorId = uid,
            initiatorName = myName,
            participantId = "ananya",
            name = "Ananya Nair",
            alias = "Matcha Circuit",
            initials = "AN",
            avatarTone = AvatarTone.VIOLET.key,
            accepted = true,
            unread = true,
            unreadByUids = listOf(uid),
            context = "From “Systems study pod”",
            preview = "I'll save that window table!",
            time = "2m",
            stageLevel = 3,
            myOptIn = true,
            otherOptIn = true,
            optInUids = listOf(uid, "ananya"),
            seededPeer = true,
            messagesCount = 3,
            messages = listOf(
                ChatMessage("m-a1", "ananya", "Ananya Nair", "Hey! Saw your study buddy post — I'm revising OS too.", "Hey! Saw your study buddy post — I'm revising OS too.", mine = false, time = "7:12"),
                ChatMessage("m-a2", uid, myName, "Nice, want to compare notes near Library 3rd floor?", "Nice, want to compare notes near Library 3rd floor?", mine = true, time = "7:15"),
                ChatMessage("m-a3", "ananya", "Ananya Nair", "I'll save that window table!", "I'll save that window table!", mine = false, time = "7:17")
            )
        ),
        Conversation(
            id = "chat-$uid-ghost",
            userId = uid,
            campusId = campusId,
            memberUids = listOf(uid),
            initiatorId = "riya",
            initiatorName = "Riya Deshmukh",
            participantId = "riya",
            name = "Riya Deshmukh",
            alias = "Velvet Rain",
            initials = "VR",
            avatarTone = AvatarTone.VIOLET.key,
            anonymous = true,
            anonymousTargetId = "c-anon-1",
            accepted = false,
            unread = true,
            unreadByUids = listOf(uid),
            context = "Blind match · Stage 1 masked hello",
            preview = "No pressure at all. Tapri chai tomorrow?",
            time = "18m",
            stageLevel = 1,
            seededPeer = true,
            messagesCount = 3,
            messages = listOf(
                ChatMessage("m-g1", "riya", "Velvet Rain", "Your post sounded super relatable. Campus felt huge to me too in sem 1.", "Your post sounded super relatable. Campus felt huge to me too in sem 1.", mine = false, time = "10:05"),
                ChatMessage("m-g2", uid, "Quiet Comet", "Thanks for saying that. Still finding my crew.", "Thanks for saying that. Still finding my crew.", mine = true, time = "10:08"),
                ChatMessage("m-g3", "riya", "Velvet Rain", "No pressure at all. Tapri chai tomorrow?", "No pressure at all. Tapri chai tomorrow?", mine = false, time = "10:12")
            )
        ),
        Conversation(
            id = "chat-$uid-kabir",
            userId = uid,
            campusId = campusId,
            memberUids = listOf(uid),
            initiatorId = uid,
            initiatorName = myName,
            participantId = "kabir",
            name = "Kabir Mehta",
            alias = "Paper Rocket",
            initials = "KM",
            avatarTone = AvatarTone.DEEP.key,
            accepted = true,
            unread = false,
            unreadByUids = emptyList(),
            context = "From Design & Tech hub",
            preview = "Bring whatever prototype you have.",
            time = "1h",
            stageLevel = 2,
            myOptIn = true,
            otherOptIn = false,
            optInUids = listOf(uid),
            seededPeer = true,
            messagesCount = 3,
            messages = listOf(
                ChatMessage("m-k1", uid, myName, "Would a rough Figma flow count for Midnight Demo?", "Would a rough Figma flow count for Midnight Demo?", mine = true, time = "Yesterday"),
                ChatMessage("m-k2", "kabir", "Kabir Mehta", "100%. Half-finished ideas are literally the whole point.", "100%. Half-finished ideas are literally the whole point.", mine = false, time = "Yesterday"),
                ChatMessage("m-k3", "kabir", "Kabir Mehta", "Bring whatever prototype you have.", "Bring whatever prototype you have.", mine = false, time = "Yesterday")
            )
        )
    )

    private val STARTER_POST_IDS: Set<String> by lazy { INITIAL_POSTS.map { it.id }.toSet() }

    fun isStarterSeededPostId(postId: String): Boolean =
        STARTER_POST_IDS.any { base -> postId == base || postId.startsWith("${base}_") }

    fun isStarterSeededCommentId(commentId: String): Boolean =
        commentId == "c-study-1" || commentId == "c-study-1-r1" || commentId == "c-anon-1"

    fun resolveSeededAuthor(post: VibePost): StudentProfile? {
        if (!isStarterSeededPostId(post.id) || post.anonymous) return null
        val base = INITIAL_POSTS.firstOrNull { b -> post.id == b.id || post.id.startsWith("${b.id}_") }
        return STUDENTS.firstOrNull { it.id == base?.authorId }
            ?: STUDENTS.firstOrNull { it.handle == post.handle || it.name == post.author }
    }

    fun resolveSeededCommentAuthor(comment: PostComment): StudentProfile? {
        if (!isStarterSeededCommentId(comment.id) || comment.anonymous) return null
        return STUDENTS.firstOrNull { it.id == comment.authorId || it.name == comment.author }
    }
}
