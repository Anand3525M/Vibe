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
    val campus: String = "",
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
        "campus" to campus.take(120).ifBlank { SeedData.DEMO_CAMPUSES.first() },
        "email" to email.take(160),
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "interests" to interests.take(20),
        "activity" to activity.take(200),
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
    val authorId: String = "",
    val author: String = "",
    val initials: String = "",
    val handle: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val time: String = "",
    val body: String = "",
    val tag: String = "",
    val upvotes: Long = 0L,
    val comments: List<PostComment> = emptyList(),
    val hubIds: List<String> = emptyList(),
    val anonymous: Boolean = false,
    val alias: String? = null,
    val media: String? = null,
    val customMediaUri: String? = null,
    val reaction: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "authorId" to authorId.take(128).ifBlank { ownerUid },
        "author" to author.take(80).ifBlank { "Student" },
        "initials" to initials.take(4).ifBlank { "?" },
        "handle" to handle.take(60).ifBlank { "masked" },
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "time" to time.take(40).ifBlank { "just now" },
        "body" to body.take(1000),
        "tag" to tag.take(60).ifBlank { "Campus life" },
        "upvotes" to upvotes.coerceAtLeast(0L),
        "comments" to comments.take(100).map { it.toMap() },
        "hubIds" to hubIds.take(20),
        "anonymous" to anonymous,
        "alias" to alias?.take(80)?.takeIf { it.isNotBlank() },
        "media" to media?.take(200)?.takeIf { it.isNotBlank() },
        "customMediaUri" to customMediaUri?.take(1000)?.takeIf { it.isNotBlank() },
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

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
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

@Serializable
data class Hub(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val iconKey: String,
    val cover: String? = null,
    val members: Int,
    val active: Int,
    val pinnedEvent: String,
    val eventTime: String,
)

@Keep
@IgnoreExtraProperties
@Serializable
data class ChatMessage(
    val id: String = "",
    val text: String = "",
    val mine: Boolean = false,
    val time: String = "",
    val kind: String = "text", // "text" | "meetup_ping"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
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
    val participantId: String = "",
    val name: String = "",
    val alias: String = "",
    val initials: String = "",
    val avatarTone: String = AvatarTone.DEEP.key,
    val anonymous: Boolean = false,
    val anonymousTargetId: String? = null,
    val accepted: Boolean = false,
    val unread: Boolean = false,
    val context: String = "",
    val preview: String = "",
    val time: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val stageLevel: Long = 1L,
    val myOptIn: Boolean = false,
    val otherOptIn: Boolean = false,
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
    @get:Exclude val balanceRatio: Float
        get() {
            val maxCount = maxOf(myMessageCount, theirMessageCount)
            if (maxCount == 0) return 0f
            return minOf(myMessageCount, theirMessageCount).toFloat() / maxCount.toFloat()
        }

    @get:Exclude val eligibleForStage2: Boolean
        get() = totalMessages >= 5 && balanceRatio >= 0.40f

    @get:Exclude val eligibleForStage3: Boolean
        get() = totalMessages >= 20 || (myOptIn && otherOptIn)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "participantId" to participantId.take(128).ifBlank { "student" },
        "name" to name.take(80).ifBlank { "Anonymous student" },
        "alias" to alias.take(80).ifBlank { "Campus Ghost" },
        "initials" to initials.take(4).ifBlank { "?" },
        "avatarTone" to AvatarTone.fromKey(avatarTone).key,
        "anonymous" to anonymous,
        "anonymousTargetId" to anonymousTargetId?.take(128)?.takeIf { it.isNotBlank() },
        "accepted" to accepted,
        "unread" to unread,
        "context" to context.take(240).ifBlank { "Campus hello" },
        "preview" to preview.take(300),
        "time" to time.take(40).ifBlank { "now" },
        "messages" to messages.take(300).map { it.toMap() },
        "stageLevel" to stageLevel.coerceIn(1L, 3L),
        "myOptIn" to myOptIn,
        "otherOptIn" to otherOptIn,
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
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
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
    val DEMO_CAMPUSES = listOf(
        "Northstar University",
        "MGMCoET · Noida (@coet.in)",
        "Westlake College",
        "Lakeview Institute"
    )

    val INTEREST_OPTIONS = listOf(
        "Dev / Tech",
        "Gaming",
        "Music",
        "Design",
        "Sports",
        "Film",
        "Study groups",
        "Photography"
    )

    val YEARS = listOf("1st year", "2nd year", "3rd year", "4th year", "Graduate")

    val FEED_FILTERS = listOf(
        "For you",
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

    val HUB_CATEGORIES = listOf("All", "Tech", "Gaming", "Arts", "Sports", "Community")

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
        campus = "Northstar University",
        email = "maya@northstar.edu",
        avatarTone = AvatarTone.DEEP.key,
        interests = listOf("Dev / Tech", "Music", "Design", "Film"),
        activity = "Found 2 study buddies this week"
    )

    val STUDENTS = listOf(
        INITIAL_PROFILE,
        StudentProfile(
            id = "amara",
            name = "Amara Lewis",
            pseudonym = "Matcha Circuit",
            initials = "AL",
            handle = "amara.l",
            year = "2nd year",
            major = "Computer Science",
            bio = "Learning in public. Currently deep in systems, playlists, and iced matcha.",
            campus = "Northstar University",
            avatarTone = AvatarTone.VIOLET.key,
            interests = listOf("Dev / Tech", "Music", "Study groups"),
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
            campus = "Northstar University",
            avatarTone = AvatarTone.DEEP.key,
            interests = listOf("Design", "Dev / Tech", "Film"),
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
            campus = "Northstar University",
            avatarTone = AvatarTone.SLATE.key,
            interests = listOf("Film", "Music", "Photography"),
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
            campus = "Northstar University",
            avatarTone = AvatarTone.DEEP.key,
            interests = listOf("Dev / Tech", "Sports", "Gaming"),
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

    fun initialVibes(now: Long = System.currentTimeMillis()): List<CampusVibe> = listOf(
        CampusVibe(
            id = "vibe-study",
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
            id = "vibe-walk",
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
            id = "vibe-coffee",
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
            hubIds = listOf("tech", "hackathons"),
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
        ),
        VibePost(
            id = "post-welcome",
            authorId = "maya",
            author = "Maya Rivera",
            initials = "MR",
            handle = "maya.r",
            avatarTone = AvatarTone.DEEP.key,
            time = "3 hrs ago",
            body = "Trying to make campus feel a little smaller. If you’re new here too, say hi — coffee walks welcome.",
            tag = "Campus life",
            hubIds = listOf("confessions"),
            upvotes = 31
        )
    )

    val INITIAL_CONVERSATIONS = listOf(
        Conversation(
            id = "chat-amara",
            participantId = "amara",
            name = "Amara Lewis",
            alias = "Matcha Circuit",
            initials = "AL",
            avatarTone = AvatarTone.VIOLET.key,
            accepted = true,
            unread = true,
            context = "From “Systems study crew”",
            preview = "I’ll save that window table!",
            time = "2m",
            stageLevel = 3,
            myOptIn = true,
            otherOptIn = true,
            messages = listOf(
                ChatMessage("m-a1", "Hey! Saw your study buddy post — I’m taking Systems too.", mine = false, time = "7:12"),
                ChatMessage("m-a2", "Nice, want to compare notes before the quiz?", mine = true, time = "7:15"),
                ChatMessage("m-a3", "I’ll save that window table!", mine = false, time = "7:17")
            )
        ),
        Conversation(
            id = "chat-ghost",
            participantId = "noah",
            name = "Noah Kim",
            alias = "Soft Landing",
            initials = "NK",
            avatarTone = AvatarTone.VIOLET.key,
            anonymous = true,
            anonymousTargetId = "anon-comment-1",
            accepted = false,
            unread = true,
            context = "Replying to an anonymous campus question",
            preview = "No pressure at all. Lunch tomorrow?",
            time = "18m",
            stageLevel = 1,
            messages = listOf(
                ChatMessage("m-g1", "Your post sounded familiar. This place felt huge to me at first too.", mine = false, time = "10:05"),
                ChatMessage("m-g2", "Thanks for saying that. I’m still finding my people.", mine = true, time = "10:08"),
                ChatMessage("m-g3", "No pressure at all. Lunch tomorrow?", mine = false, time = "10:12")
            )
        ),
        Conversation(
            id = "chat-kieran",
            participantId = "kieran",
            name = "Kieran Park",
            alias = "Paper Sketch",
            initials = "KP",
            avatarTone = AvatarTone.DEEP.key,
            accepted = true,
            unread = false,
            context = "From the Tiny Things hub",
            preview = "Bring whatever’s half-finished.",
            time = "1h",
            stageLevel = 2,
            messages = listOf(
                ChatMessage("m-k1", "Would a sketchbook count as a thing I’m building?", mine = true, time = "Yesterday"),
                ChatMessage("m-k2", "Absolutely. Half-finished things are the whole point.", mine = false, time = "Yesterday"),
                ChatMessage("m-k3", "Bring whatever’s half-finished.", mine = false, time = "Yesterday")
            )
        )
    )
}
