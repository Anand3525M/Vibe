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
)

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
    val campus: String = "Northstar University",
    val campusId: String = "northstar",
    val email: String = "maya@northstar.edu",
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
        "major" to major.take(80).ifBlank { "Undeclared" },
        "bio" to bio.take(300),
        "lookingFor" to lookingFor.take(200),
        "campus" to campus.take(120).ifBlank { SeedData.CAMPUSES.first().name },
        "campusId" to campusId.take(128).ifBlank { "northstar" },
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
        "campusId" to targetCampusId.take(128).ifBlank { "northstar" },
        "name" to name.take(80).ifBlank { "Student" },
        "pseudonym" to pseudonym.take(60).ifBlank { "Quiet Comet" },
        "initials" to initials.take(4).ifBlank { "ST" },
        "handle" to handle.take(60).ifBlank { "student" },
        "year" to year.take(40).ifBlank { "2nd year" },
        "major" to major.take(80).ifBlank { "Undeclared" },
        "bio" to bio.take(300),
        "lookingFor" to lookingFor.take(200),
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "interests" to interests.take(20),
        "activity" to activity.take(200).ifBlank { "Active on Vibe" },
        "campusVerified" to campusVerified,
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
    val campusId: String = "northstar",
    val name: String = "",
    val pseudonym: String = "",
    val initials: String = "",
    val handle: String = "",
    val year: String = "",
    val major: String = "",
    val bio: String = "",
    val lookingFor: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val interests: List<String> = emptyList(),
    val activity: String = "",
    val campusVerified: Boolean = false,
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
    val authorId: String = "",
    val author: String = "",
    val initials: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val body: String = "",
    val time: String = "",
    val anonymous: Boolean = false,
    val alias: String? = null,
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
}

@Keep
@IgnoreExtraProperties
data class VibePost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "northstar",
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
    val hubIds: List<String> = emptyList(),
    val anonymous: Boolean = false,
    val alias: String? = null,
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
        get() = !telegramFileId.isNullOrBlank() || !customMediaUri.isNullOrBlank()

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
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "northstar" },
        "authorId" to authorId.take(128).ifBlank { ownerUid },
        "author" to author.take(80).ifBlank { "Student" },
        "initials" to initials.take(4).ifBlank { "?" },
        "handle" to handle.take(60).ifBlank { "masked" },
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "time" to time.take(40).ifBlank { "just now" },
        "body" to body.take(1000),
        "tag" to tag.take(60).ifBlank { "Campus life" },
        "upvotes" to upvotes.coerceAtLeast(0L),
        "upvotedBy" to upvotedBy.take(500),
        "comments" to comments.take(100).map { it.toMap() },
        "hubIds" to hubIds.take(20),
        "anonymous" to anonymous,
        "alias" to alias?.take(80)?.takeIf { it.isNotBlank() },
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
    val campusId: String = "northstar",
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
        "campusId" to targetCampusId.take(128).ifBlank { "northstar" },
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
    val campusId: String = "northstar",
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
        "campusId" to targetCampusId.take(128).ifBlank { "northstar" },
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
    val text: String = "",
    val mine: Boolean = false,
    val time: String = "",
    val kind: String = "text", // "text" | "meetup_ping"
) {
    fun isFromUser(uid: String): Boolean = if (senderId.isNotBlank()) senderId == uid else mine

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "senderId" to senderId,
        "text" to text,
        "mine" to mine,
        "time" to time,
        "kind" to kind,
    )
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campusId: String = "northstar",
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
    val accepted: Boolean = false,
    val unread: Boolean = false,
    val unreadByUids: List<String> = emptyList(),
    val context: String = "",
    val preview: String = "",
    val time: String = "",
    val messages: List<ChatMessage> = emptyList(),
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

    @get:Exclude val totalMessages: Int get() = messages.size
    @get:Exclude val myMessageCount: Int get() = messages.count { it.mine }
    @get:Exclude val theirMessageCount: Int get() = messages.count { !it.mine }

    fun isUnreadFor(uid: String): Boolean =
        if (!seededPeer) uid in unreadByUids else unread || (uid in unreadByUids)

    fun hasUserOptedIn(uid: String): Boolean =
        (uid in optInUids) || (seededPeer && myOptIn)

    fun hasOtherOptedIn(uid: String): Boolean =
        if (seededPeer) otherOptIn else memberUids.any { it != uid && it in optInUids }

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

    fun balanceRatioFor(uid: String): Float {
        if (messages.isEmpty()) return 0f
        val mineCount = messages.count { it.isFromUser(uid) }
        val otherCount = messages.size - mineCount
        val maxCount = maxOf(mineCount, otherCount)
        if (maxCount == 0) return 0f
        return minOf(mineCount, otherCount).toFloat() / maxCount.toFloat()
    }

    fun eligibleForStage2(uid: String): Boolean =
        totalMessages >= 5 && balanceRatioFor(uid) >= 0.40f

    fun toCreateMap(ownerUid: String, targetCampusId: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campusId" to targetCampusId.take(128).ifBlank { "northstar" },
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
        "accepted" to accepted,
        "unread" to unread,
        "unreadByUids" to unreadByUids.take(2),
        "context" to context.take(240).ifBlank { "Campus hello" },
        "preview" to preview.take(300),
        "time" to time.take(40).ifBlank { "now" },
        "messages" to messages.take(300).map { it.toMap() },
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
    val campusId: String = "northstar",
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
        "campusId" to targetCampusId.take(128).ifBlank { "northstar" },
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
    val campusId: String = "northstar",
    val finishedOnboarding: Boolean = false,
    val campusVerified: Boolean = false,
    val bannerDismissed: Boolean = false,
    val profile: StudentProfile = SeedData.INITIAL_PROFILE,
    val votedPostIds: List<String> = emptyList(),
    val joinedHubIds: List<String> = listOf("tech", "music"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object SeedData {
    val CAMPUSES = listOf(
        CampusInfo("coet", "MGMCoET · Noida", "Noida, UP", "coet.in"),
        CampusInfo("iitb", "IIT Bombay", "Mumbai, MH", "iitb.ac.in"),
        CampusInfo("iitd", "IIT Delhi", "New Delhi, DL", "iitd.ac.in"),
        CampusInfo("iitm", "IIT Madras", "Chennai, TN", "smail.iitm.ac.in"),
        CampusInfo("iitkgp", "IIT Kharagpur", "Kharagpur, WB", "iitkgp.ac.in"),
        CampusInfo("iitkanpur", "IIT Kanpur", "Kanpur, UP", "iitk.ac.in"),
        CampusInfo("iitr", "IIT Roorkee", "Roorkee, UK", "iitr.ac.in"),
        CampusInfo("iith", "IIT Hyderabad", "Hyderabad, TS", "iith.ac.in"),
        CampusInfo("iitg", "IIT Guwahati", "Guwahati, AS", "iitg.ac.in"),
        CampusInfo("iitbhu", "IIT (BHU) Varanasi", "Varanasi, UP", "iitbhu.ac.in"),
        CampusInfo("du", "Delhi University (DU)", "New Delhi, DL", "du.ac.in"),
        CampusInfo("srcc", "SRCC, Delhi University", "New Delhi, DL", "srcc.edu"),
        CampusInfo("stephens", "St. Stephen's College", "New Delhi, DL", "ststephens.edu"),
        CampusInfo("hindu", "Hindu College, DU", "New Delhi, DL", "hinducollege.ac.in"),
        CampusInfo("bits", "BITS Pilani", "Pilani, RJ", "pilani.bits-pilani.ac.in"),
        CampusInfo("bitsgoa", "BITS Pilani, Goa Campus", "Goa, GA", "goa.bits-pilani.ac.in"),
        CampusInfo("bitshyd", "BITS Pilani, Hyderabad Campus", "Hyderabad, TS", "hyderabad.bits-pilani.ac.in"),
        CampusInfo("vit", "VIT Vellore", "Vellore, TN", "vit.ac.in"),
        CampusInfo("vitchennai", "VIT Chennai", "Chennai, TN", "vit.ac.in"),
        CampusInfo("srm", "SRM Institute of Science & Tech", "Chennai, TN", "srmist.edu.in"),
        CampusInfo("nittrichy", "NIT Trichy", "Tiruchirappalli, TN", "nitt.edu"),
        CampusInfo("nitsurathkal", "NIT Surathkal", "Mangalore, KA", "nitk.edu.in"),
        CampusInfo("nitwarangal", "NIT Warangal", "Warangal, TS", "nitw.ac.in"),
        CampusInfo("nitsurat", "SVNIT Surat", "Surat, GJ", "svnit.ac.in"),
        CampusInfo("vnit", "VNIT Nagpur", "Nagpur, MH", "vnit.ac.in"),
        CampusInfo("mnnit", "MNNIT Allahabad", "Prayagraj, UP", "mnnit.ac.in"),
        CampusInfo("nitrourkela", "NIT Rourkela", "Rourkela, OD", "nitrkl.ac.in"),
        CampusInfo("iimahd", "IIM Ahmedabad", "Ahmedabad, GJ", "iima.ac.in"),
        CampusInfo("iimbangalore", "IIM Bangalore", "Bengaluru, KA", "iimb.ac.in"),
        CampusInfo("iimcalcutta", "IIM Calcutta", "Kolkata, WB", "iimcal.ac.in"),
        CampusInfo("iimlucknow", "IIM Lucknow", "Lucknow, UP", "iiml.ac.in"),
        CampusInfo("iimkozhikode", "IIM Kozhikode", "Kozhikode, KL", "iimk.ac.in"),
        CampusInfo("iimindore", "IIM Indore", "Indore, MP", "iimidr.ac.in"),
        CampusInfo("manipal", "MAHE Manipal", "Manipal, KA", "manipal.edu"),
        CampusInfo("amrita", "Amrita Vishwa Vidyapeetham", "Coimbatore, TN", "amrita.edu"),
        CampusInfo("thapar", "Thapar Institute (TIET)", "Patiala, PB", "thapar.edu"),
        CampusInfo("amity", "Amity University, Noida", "Noida, UP", "amity.edu"),
        CampusInfo("shivnadar", "Shiv Nadar University", "Greater Noida, UP", "snu.edu.in"),
        CampusInfo("ashoka", "Ashoka University", "Sonipat, HR", "ashoka.edu.in"),
        CampusInfo("christ", "Christ University", "Bengaluru, KA", "christuniversity.in"),
        CampusInfo("pes", "PES University", "Bengaluru, KA", "pes.edu"),
        CampusInfo("rvce", "RV College of Engineering", "Bengaluru, KA", "rvce.edu.in"),
        CampusInfo("bmsce", "BMS College of Engineering", "Bengaluru, KA", "bmsce.ac.in"),
        CampusInfo("kiit", "KIIT Bhubaneswar", "Bhubaneswar, OD", "kiit.ac.in"),
        CampusInfo("soa", "SOA University", "Bhubaneswar, OD", "soa.ac.in"),
        CampusInfo("lpu", "Lovely Professional University (LPU)", "Phagwara, PB", "lpu.co.in"),
        CampusInfo("chandigarh", "Chandigarh University", "Mohali, PB", "cumail.in"),
        CampusInfo("nmims", "NMIMS Mumbai", "Mumbai, MH", "nmims.edu"),
        CampusInfo("symbiosis", "Symbiosis International (SIU)", "Pune, MH", "siu.edu.in"),
        CampusInfo("jnu", "Jawaharlal Nehru University (JNU)", "New Delhi, DL", "jnu.ac.in"),
        CampusInfo("jamia", "Jamia Millia Islamia", "New Delhi, DL", "jmi.ac.in"),
        CampusInfo("uohyd", "University of Hyderabad", "Hyderabad, TS", "uohyd.ac.in"),
        CampusInfo("bhu", "Banaras Hindu University (BHU)", "Varanasi, UP", "bhu.ac.in"),
        CampusInfo("amu", "Aligarh Muslim University (AMU)", "Aligarh, UP", "amu.ac.in"),
        CampusInfo("sppu", "SPPU (Pune University)", "Pune, MH", "unipune.ac.in"),
        CampusInfo("mumbaiuniv", "University of Mumbai", "Mumbai, MH", "mu.ac.in"),
        CampusInfo("annauniv", "Anna University", "Chennai, TN", "annauniv.edu"),
        CampusInfo("jadavpur", "Jadavpur University", "Kolkata, WB", "jaduniv.edu.in"),
        CampusInfo("presidency", "Presidency University", "Kolkata, WB", "presiuniv.ac.in"),
        CampusInfo("osmania", "Osmania University", "Hyderabad, TS", "osmania.ac.in"),
        CampusInfo("bangaloreuniv", "Bangalore University", "Bengaluru, KA", "bangaloreuniversity.ac.in"),
        CampusInfo("calcuttauniv", "Calcutta University", "Kolkata, WB", "caluniv.ac.in"),
        CampusInfo("panjabuniv", "Panjab University", "Chandigarh, CH", "pu.ac.in"),
        CampusInfo("cusat", "Cochin University (CUSAT)", "Kochi, KL", "cusat.ac.in"),
        CampusInfo("aiimsdelhi", "AIIMS New Delhi", "New Delhi, DL", "aiims.edu"),
        CampusInfo("northstar", "Northstar University", "Boston, MA", "northstar.edu"),
    )

    fun campusById(id: String): CampusInfo = CAMPUSES.firstOrNull { it.id == id } ?: CAMPUSES.first()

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
        "Coffee"
    )

    val YEARS = listOf("1st year", "2nd year", "3rd year", "4th year", "Graduate", "Class of 2027", "Class of 2028")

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
        "Design",
        "ECE / Hardware",
        "Business",
        "Media & Film",
        "Architecture",
    )

    val LOOKING_FOR_SUGGESTIONS = listOf(
        "Study partners & coffee walks",
        "Hackathon & build teammates",
        "Music jams & photo walks",
        "Late-night exam crew",
        "New friends on campus",
    )

    val REPORT_REASONS = listOf(
        "Harassment or bullying",
        "Spam or misleading",
        "Fake identity",
        "Explicit content",
        "Out of bounds"
    )

    val INITIAL_PROFILE = StudentProfile(
        id = "maya",
        name = "Maya Rivera",
        pseudonym = "Quiet Comet",
        initials = "MR",
        handle = "maya.r",
        year = "2nd year",
        major = "Computer Science",
        bio = "Building little things, collecting playlists, and always down for a coffee walk.",
        lookingFor = "Study partners & side project collaborators",
        campus = "Northstar University",
        campusId = "northstar",
        email = "maya@northstar.edu",
        avatarTone = AvatarTone.DEEP.key,
        interests = listOf("Dev / Tech", "Music", "Design", "Film"),
        activity = "Found 2 study buddies this week"
    )

    val STUDENTS = listOf(
        StudentProfile(
            id = "amara",
            name = "Amara Lewis",
            pseudonym = "Matcha Circuit",
            initials = "AL",
            handle = "amara.l",
            year = "2nd year",
            major = "Computer Science",
            bio = "Learning in public. Currently deep in systems, playlists, and iced matcha.",
            lookingFor = "Systems midterm study crew",
            campus = "Northstar University",
            campusId = "northstar",
            avatarTone = AvatarTone.VIOLET.key,
            interests = listOf("Dev / Tech", "Music", "Study groups", "AI & ML"),
            activity = "Looking for a Sunday build crew"
        ),
        StudentProfile(
            id = "kieran",
            name = "Kieran Park",
            pseudonym = "Paper Sketch",
            initials = "KP",
            handle = "kieran.makes",
            year = "3rd year",
            major = "Interaction Design",
            bio = "Designing for the in-between moments. Bring a sketch, leave with a friend.",
            lookingFor = "Tiny Things Show & Tell co-hosts",
            campus = "Northstar University",
            campusId = "northstar",
            avatarTone = AvatarTone.DEEP.key,
            interests = listOf("Design", "Dev / Tech", "Film", "Photography"),
            activity = "Hosting Tiny Things Show & Tell"
        ),
        StudentProfile(
            id = "noah",
            name = "Noah Kim",
            pseudonym = "Soft Landing",
            initials = "NK",
            handle = "noah.k",
            year = "1st year",
            major = "Media & Culture",
            bio = "New to campus. Camera roll mostly sunsets and the cat behind the library.",
            lookingFor = "Golden hour photo walk buddies",
            campus = "Northstar University",
            campusId = "northstar",
            avatarTone = AvatarTone.SLATE.key,
            interests = listOf("Film", "Music", "Photography", "Coffee"),
            activity = "Shared a campus photo walk"
        ),
        StudentProfile(
            id = "leo",
            name = "Leo Thomas",
            pseudonym = "Late Night Solver",
            initials = "LT",
            handle = "leo.codes",
            year = "4th year",
            major = "Applied Mathematics",
            bio = "Hack nights, questionable puns, and making the next thing together.",
            lookingFor = "Hackathon teammates & pickup soccer",
            campus = "Northstar University",
            campusId = "northstar",
            avatarTone = AvatarTone.DEEP.key,
            interests = listOf("Dev / Tech", "Sports", "Gaming", "Startups"),
            activity = "Posted a project teammate call"
        )
    )

    val HUBS = listOf(
        Hub(
            id = "tech",
            cover = "study",
            name = "Build / Tech",
            category = "Tech",
            description = "Ideas, side projects, debugging buddies. Build in good company.",
            iconKey = "code",
            members = 842,
            active = 36,
            pinnedEvent = "Northstar Hack Night · Studio 3",
            eventTime = "Thu, 6:30 PM"
        ),
        Hub(
            id = "music",
            cover = "event",
            name = "Music Room",
            category = "Arts",
            description = "Trade playlists, find bandmates, and hear what’s on repeat.",
            iconKey = "music",
            members = 521,
            active = 22,
            pinnedEvent = "Open decks on the quad",
            eventTime = "Fri, 7:00 PM"
        ),
        Hub(
            id = "sports",
            name = "Pickup Club",
            category = "Sports",
            description = "Casual games, no tryouts. Show up and play.",
            iconKey = "sports",
            members = 408,
            active = 18,
            pinnedEvent = "Sunset five-a-side · East field",
            eventTime = "Today, 5:45 PM"
        ),
        Hub(
            id = "hackathons",
            cover = "study",
            name = "Hackathons",
            category = "Tech",
            description = "Find your crew, shape the idea, make the weekend count.",
            iconKey = "flash",
            members = 294,
            active = 13,
            pinnedEvent = "Civic Tech Jam · Sign-up closes soon",
            eventTime = "Sat, all day"
        ),
        Hub(
            id = "gaming",
            name = "Games Lounge",
            category = "Gaming",
            description = "Find co-op teammates, talk favorite worlds, and keep it friendly.",
            iconKey = "gaming",
            members = 674,
            active = 27,
            pinnedEvent = "Co-op night · Student Center lounge",
            eventTime = "Fri, 8:00 PM"
        ),
        Hub(
            id = "study_together",
            cover = "study",
            name = "Study Together",
            category = "Academic",
            description = "Silent Pomodoro sessions, midterm prep pods, and shared notes.",
            iconKey = "study",
            members = 630,
            active = 24,
            pinnedEvent = "Library 3rd floor silent sprint",
            eventTime = "Daily, 7:00 PM"
        ),
        Hub(
            id = "confessions",
            cover = "community",
            name = "Confessions",
            category = "Community",
            description = "A softer place for anonymous questions and honest replies.",
            iconKey = "masked",
            members = 1256,
            active = 49,
            pinnedEvent = "Community care circle · Student Center",
            eventTime = "Wed, 5:00 PM"
        )
    )

    fun initialVibes(campusId: String, now: Long = System.currentTimeMillis()): List<CampusVibe> = listOf(
        CampusVibe(
            id = "vibe-study-$campusId",
            campusId = campusId,
            authorId = "amara",
            pseudonym = "Matcha Circuit",
            title = "Library 3rd floor Systems sprint",
            description = "Quiet coworking + snack break at 8 PM.",
            category = "Study",
            hours = 6,
            createdAtMillis = now - 30 * 60_000L,
            expiresAtMillis = now + 5 * 3_600_000L
        ),
        CampusVibe(
            id = "vibe-walk-$campusId",
            campusId = campusId,
            authorId = "noah",
            pseudonym = "Soft Landing",
            title = "Golden hour campus photo walk",
            description = "East gate fountain -> botanical terrace, bring any camera.",
            category = "Spontaneous",
            hours = 3,
            createdAtMillis = now - 20 * 60_000L,
            expiresAtMillis = now + 2 * 3_600_000L
        ),
        CampusVibe(
            id = "vibe-coffee-$campusId",
            campusId = campusId,
            authorId = "kieran",
            pseudonym = "Paper Sketch",
            title = "Sketchbook & iced espresso",
            description = "Studio courtyard tables for the next hour.",
            category = "Hangout",
            hours = 1,
            createdAtMillis = now - 10 * 60_000L,
            expiresAtMillis = now + 50 * 60_000L
        )
    )

    val INITIAL_POSTS = listOf(
        VibePost(
            id = "post-study",
            authorId = "amara",
            author = "Amara Lewis",
            initials = "AL",
            handle = "amara.l",
            avatarTone = AvatarTone.VIOLET.key,
            time = "12 min ago",
            body = "Anyone else revising Systems tonight? Library 3rd floor, around 7. Bring your questions, I’ll bring the snacks.",
            tag = "Study buddies",
            hubIds = listOf("tech", "hackathons", "study_together"),
            upvotes = 24,
            media = "study",
            comments = listOf(
                PostComment(
                    id = "c-study-1",
                    authorId = "noah",
                    author = "Noah Kim",
                    initials = "NK",
                    avatarTone = AvatarTone.SLATE.key,
                    body = "I’m in — finally a reason to leave my room 😅",
                    time = "4 min",
                    replies = listOf(
                        PostComment(
                            id = "c-study-1-r1",
                            authorId = "amara",
                            author = "Amara Lewis",
                            initials = "AL",
                            avatarTone = AvatarTone.VIOLET.key,
                            body = "See you there! I’ll save the window table.",
                            time = "2 min"
                        )
                    )
                )
            )
        ),
        VibePost(
            id = "post-anon",
            authorId = "anon-post-anon",
            author = "Anonymous student",
            initials = "?",
            handle = "masked",
            avatarTone = AvatarTone.DEEP.key,
            time = "38 min ago",
            body = "Is it normal to feel like everyone found their people already? First-year things, I guess.",
            tag = "Campus confessions",
            hubIds = listOf("confessions"),
            upvotes = 56,
            anonymous = true,
            alias = "Campus Ghost",
            reaction = "You’re not alone",
            comments = listOf(
                PostComment(
                    id = "c-anon-1",
                    authorId = "anon-comment-1",
                    author = "Anonymous student",
                    initials = "?",
                    avatarTone = AvatarTone.VIOLET.key,
                    body = "You’re not behind. Most people are figuring it out quietly too. Want to grab lunch sometime?",
                    time = "12 min",
                    anonymous = true,
                    alias = "Soft Landing"
                )
            )
        ),
        VibePost(
            id = "post-show",
            authorId = "kieran",
            author = "Kieran Park",
            initials = "KP",
            handle = "kieran.makes",
            avatarTone = AvatarTone.DEEP.key,
            time = "1 hr ago",
            body = "Tiny Things Show & Tell is tonight. Bring one thing you’re building (or just bring yourself). No decks, no pressure, just good people.",
            tag = "Design + making",
            upvotes = 38,
            media = "event"
        ),
        VibePost(
            id = "post-espresso",
            authorId = "noah",
            author = "Noah Kim",
            initials = "NK",
            handle = "noah.k",
            avatarTone = AvatarTone.SLATE.key,
            time = "2 hrs ago",
            body = "East gate espresso cart has a tiny cinnamon bun special and nobody told me. Consider this your public service announcement.",
            tag = "Campus life",
            upvotes = 17
        ),
        VibePost(
            id = "post-build",
            authorId = "leo",
            author = "Leo Thomas",
            initials = "LT",
            handle = "leo.codes",
            avatarTone = AvatarTone.DEEP.key,
            time = "45 min ago",
            body = "Looking for two people to prototype a campus bus tracker at Thursday’s build night. Rough ideas very welcome.",
            tag = "Tech projects",
            hubIds = listOf("tech", "hackathons"),
            upvotes = 21
        ),
        VibePost(
            id = "post-pickup",
            authorId = "leo",
            author = "Leo Thomas",
            initials = "LT",
            handle = "leo.codes",
            avatarTone = AvatarTone.DEEP.key,
            time = "1 hr ago",
            body = "Casual five-a-side at East field before sunset. No tryouts, no teams needed — just bring water.",
            tag = "Sports",
            hubIds = listOf("sports"),
            upvotes = 13
        ),
        VibePost(
            id = "post-music",
            authorId = "noah",
            author = "Noah Kim",
            initials = "NK",
            handle = "noah.k",
            avatarTone = AvatarTone.SLATE.key,
            time = "35 min ago",
            body = "Open decks on the quad this Friday. Bring a playlist, a friend, or just your listening ears.",
            tag = "Music",
            hubIds = listOf("music"),
            upvotes = 19
        ),
        VibePost(
            id = "post-game",
            authorId = "kieran",
            author = "Kieran Park",
            initials = "KP",
            handle = "kieran.makes",
            avatarTone = AvatarTone.DEEP.key,
            time = "52 min ago",
            body = "Need one more co-op teammate for Friday night. Chill difficulty, snacks provided, no lore homework.",
            tag = "Gaming",
            hubIds = listOf("gaming"),
            upvotes = 16
        )
    )

    fun initialConversations(uid: String, myName: String, campusId: String): List<Conversation> = listOf(
        Conversation(
            id = "chat-$uid-amara",
            userId = uid,
            campusId = campusId,
            memberUids = listOf(uid),
            initiatorId = uid,
            initiatorName = myName,
            participantId = "amara",
            name = "Amara Lewis",
            alias = "Matcha Circuit",
            initials = "AL",
            avatarTone = AvatarTone.VIOLET.key,
            accepted = true,
            unread = true,
            unreadByUids = listOf(uid),
            context = "From “Systems study crew”",
            preview = "I’ll save that window table!",
            time = "2m",
            stageLevel = 3,
            myOptIn = true,
            otherOptIn = true,
            optInUids = listOf(uid, "amara"),
            seededPeer = true,
            messages = listOf(
                ChatMessage("m-a1", "amara", "Hey! Saw your study buddy post — I’m taking Systems too.", mine = false, time = "7:12"),
                ChatMessage("m-a2", uid, "Nice, want to compare notes before the quiz?", mine = true, time = "7:15"),
                ChatMessage("m-a3", "amara", "I’ll save that window table!", mine = false, time = "7:17")
            )
        ),
        Conversation(
            id = "chat-$uid-ghost",
            userId = uid,
            campusId = campusId,
            memberUids = listOf(uid),
            initiatorId = "noah",
            initiatorName = "Noah Kim",
            participantId = "noah",
            name = "Noah Kim",
            alias = "Soft Landing",
            initials = "NK",
            avatarTone = AvatarTone.VIOLET.key,
            anonymous = true,
            anonymousTargetId = "anon-comment-1",
            accepted = false,
            unread = true,
            unreadByUids = listOf(uid),
            context = "Replying to an anonymous campus question",
            preview = "No pressure at all. Lunch tomorrow?",
            time = "18m",
            stageLevel = 1,
            seededPeer = true,
            messages = listOf(
                ChatMessage("m-g1", "noah", "Your post sounded familiar. This place felt huge to me at first too.", mine = false, time = "10:05"),
                ChatMessage("m-g2", uid, "Thanks for saying that. I’m still finding my people.", mine = true, time = "10:08"),
                ChatMessage("m-g3", "noah", "No pressure at all. Lunch tomorrow?", mine = false, time = "10:12")
            )
        ),
        Conversation(
            id = "chat-$uid-kieran",
            userId = uid,
            campusId = campusId,
            memberUids = listOf(uid),
            initiatorId = uid,
            initiatorName = myName,
            participantId = "kieran",
            name = "Kieran Park",
            alias = "Paper Sketch",
            initials = "KP",
            avatarTone = AvatarTone.DEEP.key,
            accepted = true,
            unread = false,
            unreadByUids = emptyList(),
            context = "From the Tiny Things hub",
            preview = "Bring whatever’s half-finished.",
            time = "1h",
            stageLevel = 2,
            seededPeer = true,
            messages = listOf(
                ChatMessage("m-k1", uid, "Would a sketchbook count as a thing I’m building?", mine = true, time = "Yesterday"),
                ChatMessage("m-k2", "kieran", "Absolutely. Half-finished things are the whole point.", mine = false, time = "Yesterday"),
                ChatMessage("m-k3", "kieran", "Bring whatever’s half-finished.", mine = false, time = "Yesterday")
            )
        )
    )
}
