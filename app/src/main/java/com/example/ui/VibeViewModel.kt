package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnonDmRequest
import com.example.data.AvatarTone
import com.example.data.BlockedItem
import com.example.data.CampusInfo
import com.example.data.CampusVibe
import com.example.data.ChatMessage
import com.example.data.ContentSafetyGuard
import com.example.data.Conversation
import com.example.data.Hub
import com.example.data.IndianCollegesCatalog
import com.example.data.PeerContextNote
import com.example.data.PersistedAppState
import com.example.data.PostComment
import com.example.data.PrivatePostRef
import com.example.data.SafetyReport
import com.example.data.SeedData
import com.example.data.SensitivityLevel
import com.example.data.StudentProfile
import com.example.data.TelegramStorageRepository
import com.example.data.UiState
import com.example.data.VibePost
import com.example.data.VibeRepository
import com.example.notifications.VibeNotificationHelper
import com.example.notifications.VibeSyncWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "VibeViewModel"

data class SafetyTarget(
    val kind: String,
    val entityId: String,
    val displayName: String,
    val preview: String = "",
)

data class VibeUiState(
    val ready: Boolean = false,
    val syncError: String? = null,
    val currentUserId: String = "",
    val isAdmin: Boolean = false,
    val campusId: String = "iitd",
    val cityCluster: String = "Delhi NCR",
    val cityClusterVerified: Boolean = true,
    val finishedOnboarding: Boolean = false,
    val campusVerified: Boolean = false,
    val checkingCampus: Boolean = false,
    val bannerDismissed: Boolean = false,
    val showSensitiveMedia: Boolean = false,
    val age18Confirmed: Boolean = false,
    val discreetNotifications: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val profile: StudentProfile = SeedData.INITIAL_PROFILE,
    val customCampuses: List<CampusInfo> = emptyList(),
    val campusProfiles: List<StudentProfile> = emptyList(),
    val posts: List<VibePost> = emptyList(),
    val vibes: List<CampusVibe> = emptyList(),
    val hubs: List<Hub> = emptyList(),
    val votedPostIds: Set<String> = emptySet(),
    val joinedHubIds: Set<String> = setOf("tech", "music"),
    val conversations: List<Conversation> = emptyList(),
    val privatePosts: List<PrivatePostRef> = emptyList(),
    val incomingAnonRequests: List<AnonDmRequest> = emptyList(),
    val reports: List<SafetyReport> = emptyList(),
    val blocks: List<BlockedItem> = emptyList(),
    val activePostId: String? = null,
    val activePostComments: List<PostComment> = emptyList(),
    val activePostContextNotes: List<PeerContextNote> = emptyList(),
    val activeConversationId: String? = null,
    val activeConversationMessages: List<ChatMessage> = emptyList(),
    val feedFilter: String = "For you",
    val hubCategory: String = "All",
    val hubSearch: String = "",
    val discoverFilter: String = "All",
    val discoverIntentFilter: String = "All",
    val discoverBlindDeckMode: Boolean = false,
    val inboxMode: String = "Messages",
    val composerOpen: Boolean = false,
    val composerDraftText: String = "",
    val composerDraftTag: String = "Campus life",
    val composerDraftSensitivity: SensitivityLevel = SensitivityLevel.NONE,
    val composerDraftAnonymous: Boolean = false,
    val vibeComposerOpen: Boolean = false,
    val hubComposerOpen: Boolean = false,
    val inboxPickerOpen: Boolean = false,
    val addCollegeModalOpen: Boolean = false,
    val uploadingMedia: Boolean = false,
    val telegramConfigured: Boolean = false,
    val testingTelegram: Boolean = false,
    val mediaUrls: Map<String, String> = emptyMap(),
    val revealedPostIds: Set<String> = emptySet(),
    val safetyTarget: SafetyTarget? = null,
    val toastMessage: String? = null,
    val postLimit: Long = 25,
    val hubLimit: Long = 50,
    val googleEmailMatchedCampus: Boolean = false,
    val onboardingCityCluster: String = "All India",
    val onboardingCampusId: String = "iitd",
    val onboardingCampus: String = SeedData.INITIAL_PROFILE.campus,
    val onboardingEmail: String = "",
    val onboardingName: String = SeedData.INITIAL_PROFILE.name,
    val onboardingPseudonym: String = SeedData.INITIAL_PROFILE.pseudonym,
    val onboardingYear: String = SeedData.INITIAL_PROFILE.year,
    val onboardingMajor: String = SeedData.INITIAL_PROFILE.major,
    val onboardingBio: String = SeedData.INITIAL_PROFILE.bio,
    val onboardingLookingFor: String = SeedData.INITIAL_PROFILE.lookingFor,
    val onboardingIntent: String = SeedData.INITIAL_PROFILE.intent,
    val onboardingAvatarTone: String = AvatarTone.DEEP.key,
    val onboardingInterests: Set<String> = setOf("Dev / Tech", "Music", "Design"),
) {
    val allCampuses: List<CampusInfo>
        get() = (customCampuses + IndianCollegesCatalog.ALL_CAMPUSES).distinctBy { it.id }

    val blockedIds: Set<String>
        get() = blocks.map { it.id }.toSet()

    val canLoadMorePosts: Boolean get() = posts.size.toLong() >= postLimit
    val canLoadMoreHubs: Boolean get() = hubs.size.toLong() >= hubLimit

    val hiddenByReportsIds: Set<String>
        get() = reports
            .filter { it.status == "pending" || it.status == "under_review" || it.status == "actioned" }
            .groupBy { it.targetId }
            .filterValues { group ->
                group.any { it.status == "actioned" } || group.map { it.reporterId }.distinct().size >= 3
            }
            .keys

    val visiblePosts: List<VibePost>
        get() = posts.filter { post ->
            !post.hiddenByModeration &&
                !blockedIds.contains(post.authorId) &&
                !hiddenByReportsIds.contains(post.id)
        }

    val discoverableStudents: List<StudentProfile>
        get() {
            val realIds = campusProfiles.map { it.id }.toSet()
            val campusName = SeedData.campusById(campusId, customCampuses).name
            val starterPeers = SeedData.STUDENTS
                .filter { it.id !in realIds }
                .map { it.copy(campus = campusName, campusId = campusId, cityCluster = cityCluster) }
            return (campusProfiles + starterPeers).filter {
                it.id != currentUserId &&
                    it.id !in blockedIds &&
                    it.id !in hiddenByReportsIds
            }
        }

    val pendingAnonRequests: List<AnonDmRequest>
        get() = incomingAnonRequests.filter {
            it.status == "pending" && it.senderUid != currentUserId && it.conversationId !in blockedIds
        }

    val pendingRequestCount: Int
        get() = conversations.count { convo ->
            !convo.accepted && !isConversationBlocked(convo)
        } + pendingAnonRequests.size

    fun isPostVoted(post: VibePost): Boolean =
        (currentUserId.isNotBlank() && currentUserId in post.upvotedBy) || post.id in votedPostIds

    fun shouldShowBlurred(post: VibePost): Boolean {
        val effective = ContentSafetyGuard.resolveSensitivity(post.sensitivity, post.tag)
        return effective.requiresBlur && !showSensitiveMedia && post.id !in revealedPostIds
    }

    fun isConversationBlocked(conversation: Conversation): Boolean {
        if (blockedIds.contains(conversation.id)) return true
        val otherId = conversation.memberUids.firstOrNull { it != currentUserId } ?: conversation.participantId
        if (!conversation.anonymous && blockedIds.contains(otherId)) return true
        if (conversation.anonymous && conversation.anonymousTargetId != null && blockedIds.contains(conversation.anonymousTargetId)) return true
        return false
    }

    fun sharedInterestScore(student: StudentProfile): Int {
        return student.interests.count { it in profile.interests }
    }

    fun compatibilityPercent(student: StudentProfile): Int {
        val shared = sharedInterestScore(student)
        val sameIntent = if (student.intent.equals(profile.intent, ignoreCase = true)) 12 else 0
        val sameYear = if (student.year.equals(profile.year, ignoreCase = true)) 6 else 0
        return (48 + shared * 11 + sameIntent + sameYear).coerceIn(52, 98)
    }
}

private data class TransientState(
    val isAdmin: Boolean = false,
    val checkingCampus: Boolean = false,
    val seedError: String? = null,
    val activePostId: String? = null,
    val activeConversationId: String? = null,
    val feedFilter: String = "For you",
    val hubCategory: String = "All",
    val hubSearch: String = "",
    val discoverFilter: String = "All",
    val discoverIntentFilter: String = "All",
    val discoverBlindDeckMode: Boolean = false,
    val inboxMode: String = "Messages",
    val composerOpen: Boolean = false,
    val composerDraftText: String = "",
    val composerDraftTag: String = "Campus life",
    val composerDraftSensitivity: SensitivityLevel = SensitivityLevel.NONE,
    val composerDraftAnonymous: Boolean = false,
    val vibeComposerOpen: Boolean = false,
    val hubComposerOpen: Boolean = false,
    val inboxPickerOpen: Boolean = false,
    val addCollegeModalOpen: Boolean = false,
    val uploadingMedia: Boolean = false,
    val testingTelegram: Boolean = false,
    val mediaUrls: Map<String, String> = emptyMap(),
    val revealedPostIds: Set<String> = emptySet(),
    val safetyTarget: SafetyTarget? = null,
    val toastMessage: String? = null,
    val postLimit: Long = 25,
    val hubLimit: Long = 50,
    val conversationLimit: Long = 50,
    val googleEmailMatchedCampus: Boolean = false,
    val onboardingCityCluster: String = "All India",
    val onboardingCampusId: String = "iitd",
    val onboardingCampus: String = SeedData.INITIAL_PROFILE.campus,
    val onboardingEmail: String = "",
    val onboardingName: String = SeedData.INITIAL_PROFILE.name,
    val onboardingPseudonym: String = SeedData.INITIAL_PROFILE.pseudonym,
    val onboardingYear: String = SeedData.INITIAL_PROFILE.year,
    val onboardingMajor: String = SeedData.INITIAL_PROFILE.major,
    val onboardingBio: String = SeedData.INITIAL_PROFILE.bio,
    val onboardingLookingFor: String = SeedData.INITIAL_PROFILE.lookingFor,
    val onboardingIntent: String = SeedData.INITIAL_PROFILE.intent,
    val onboardingAvatarTone: String = AvatarTone.DEEP.key,
    val onboardingInterests: Set<String> = setOf("Dev / Tech", "Music", "Design"),
)

@OptIn(ExperimentalCoroutinesApi::class)
class VibeViewModel(
    private val repository: VibeRepository,
    private val telegramStorage: TelegramStorageRepository,
    private val currentUserId: String,
    private val initialDisplayName: String? = null,
    private val initialEmail: String? = null,
    private val appContext: Context? = null,
) : ViewModel() {

    private val isInitialEmailCampusFormat = initialEmail != null &&
        ContentSafetyGuard.isValidAcademicEmail(initialEmail)

    private val matchedInitialCampus = SeedData.CAMPUSES.firstOrNull { c ->
        c.domain.isNotBlank() && initialEmail?.trim()?.endsWith("@${c.domain}", ignoreCase = true) == true
    }

    private val transient = MutableStateFlow(
        TransientState(
            onboardingCampusId = matchedInitialCampus?.id ?: "iitd",
            onboardingCampus = matchedInitialCampus?.name ?: SeedData.INITIAL_PROFILE.campus,
            onboardingCityCluster = matchedInitialCampus?.cityCluster ?: "All India",
            onboardingName = initialDisplayName?.trim()?.take(80)?.ifBlank { null } ?: SeedData.INITIAL_PROFILE.name,
            onboardingEmail = initialEmail?.trim()?.take(160).orEmpty(),
            googleEmailMatchedCampus = isInitialEmailCampusFormat,
        )
    )
    private var lastToastTime = 0L
    private val resolvingFileIds = mutableSetOf<String>()

    private val seenMessageIds = mutableSetOf<String>()
    private val seenCommentIds = mutableSetOf<String>()
    private val seenPostCommentCounts = mutableMapOf<String, Long>()
    private var initialConversationsLoaded = false
    private var initialPostsLoaded = false
    private var onboardingDraftTouched = false

    private fun hydrateOnboardingDrafts(campusId: String, cityCluster: String, savedProfile: StudentProfile) {
        val resolvedCampusId = campusId.ifBlank { "iitd" }
        val campus = SeedData.campusById(resolvedCampusId, uiState.value.customCampuses)
        transient.update { tr ->
            tr.copy(
                onboardingCampusId = resolvedCampusId,
                onboardingCampus = savedProfile.campus.ifBlank { campus.name },
                onboardingCityCluster = cityCluster.ifBlank { savedProfile.cityCluster.ifBlank { campus.cityCluster } },
                onboardingEmail = savedProfile.email.ifBlank { tr.onboardingEmail },
                onboardingName = savedProfile.name.ifBlank { tr.onboardingName },
                onboardingPseudonym = savedProfile.pseudonym.ifBlank { tr.onboardingPseudonym },
                onboardingYear = savedProfile.year.ifBlank { tr.onboardingYear },
                onboardingMajor = savedProfile.major.ifBlank { tr.onboardingMajor },
                onboardingBio = savedProfile.bio,
                onboardingLookingFor = savedProfile.lookingFor,
                onboardingIntent = savedProfile.intent.ifBlank { tr.onboardingIntent },
                onboardingAvatarTone = savedProfile.avatarTone.ifBlank { tr.onboardingAvatarTone },
                onboardingInterests = savedProfile.interests.toSet().ifEmpty { tr.onboardingInterests },
            )
        }
    }

    private fun checkAdminClaim() {
        viewModelScope.launch {
            try {
                val user = Firebase.auth.currentUser ?: return@launch
                val tokenResult = user.getIdToken(false).await()
                val adminClaim = tokenResult.claims["admin"] as? Boolean ?: false
                transient.update { it.copy(isAdmin = adminClaim) }
            } catch (_: Exception) {
                // Non-admin by default or FirebaseApp absent in unit tests
            }
        }
    }

    fun seedWorkspaceIfNeeded() {
        viewModelScope.launch {
            transient.update { it.copy(seedError = null) }
            val result = repository.ensureWorkspaceAndCampusSeeded(currentUserId, initialDisplayName, initialEmail)
            result.onSuccess { resolvedCampusId ->
                if (!onboardingDraftTouched) {
                    val campus = SeedData.campusById(resolvedCampusId)
                    transient.update { tr ->
                        tr.copy(
                            onboardingCampusId = campus.id,
                            onboardingCampus = campus.name,
                            onboardingCityCluster = campus.cityCluster,
                        )
                    }
                }
            }.onFailure { error ->
                transient.update {
                    it.copy(seedError = error.localizedMessage ?: "Failed to initialize cloud workspace.")
                }
            }
        }
    }

    private fun <T> Flow<T>.asSafeUiState(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }

    private val appStateFlow = repository.observeAppState(currentUserId).asSafeUiState("workspace")
    private val conversationsFlow = transient.map { it.conversationLimit }.distinctUntilChanged().flatMapLatest { limit ->
        repository.observeConversations(currentUserId, limit).asSafeUiState("conversations")
    }
    private val blocksFlow = repository.observeBlocks(currentUserId).asSafeUiState("blocks")
    private val privatePostsFlow = repository.observePrivatePosts(currentUserId).asSafeUiState("privatePosts")
    private val customCampusesFlow = repository.observeCustomCampuses().asSafeUiState("customCampuses")

    private val activeCampusIdFlow: Flow<String> = combine(
        appStateFlow,
        transient.map { it.onboardingCampusId }.distinctUntilChanged(),
    ) { appState, onboardingCampusId ->
        val persisted = (appState as? UiState.Success)?.data
        if (persisted != null && persisted.finishedOnboarding) {
            persisted.campusId.ifBlank { "iitd" }
        } else {
            onboardingCampusId.ifBlank { persisted?.campusId ?: "iitd" }
        }
    }.distinctUntilChanged()

    private val activePostStreamFlow: Flow<Pair<List<PostComment>, List<PeerContextNote>>> = combine(
        activeCampusIdFlow,
        transient.map { it.activePostId }.distinctUntilChanged(),
    ) { campusId, postId -> campusId to postId }
        .flatMapLatest { (campusId, postId) ->
            if (postId.isNullOrBlank()) {
                flowOf(emptyList<PostComment>() to emptyList<PeerContextNote>())
            } else {
                combine(
                    repository.observePostComments(campusId, postId).catch { emit(emptyList()) },
                    repository.observeContextNotes(campusId, postId).catch { emit(emptyList()) },
                ) { comments, notes -> comments to notes }
            }
        }

    private val activeConversationMessagesFlow: Flow<List<ChatMessage>> = transient
        .map { it.activeConversationId }
        .distinctUntilChanged()
        .flatMapLatest { convoId ->
            if (convoId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeConversationMessages(convoId).catch { emit(emptyList()) }
            }
        }

    private val incomingAnonRequestsFlow: Flow<List<AnonDmRequest>> = privatePostsFlow
        .map { state ->
            (state as? UiState.Success)?.data.orEmpty()
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
                .sortedBy { SeedData.isStarterSeededPostId(it.postId) }
                .take(10)
        }
        .distinctUntilChanged()
        .flatMapLatest { refs ->
            if (refs.isEmpty()) {
                flowOf(emptyList())
            } else {
                val requestFlows = refs.mapNotNull { ref ->
                    val refPostId = ref.postId.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val refCampusId = ref.campusId.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    if (ref.targetType == "comment" && !ref.parentPostId.isNullOrBlank()) {
                        repository.observeAnonRequestsForComment(refCampusId, ref.parentPostId, refPostId)
                            .catch { emit(emptyList()) }
                    } else if (ref.targetType == "post") {
                        repository.observeAnonRequestsForPost(refCampusId, refPostId)
                            .catch { emit(emptyList()) }
                    } else {
                        null
                    }
                }
                if (requestFlows.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(requestFlows) { arrays ->
                        arrays.flatMap { it }.sortedByDescending { it.createdAtMillis }
                    }
                }
            }
        }

    private val campusBundleFlow: Flow<CampusBundle> = combine(
        activeCampusIdFlow,
        transient.map { it.postLimit }.distinctUntilChanged(),
        transient.map { it.hubLimit }.distinctUntilChanged(),
        customCampusesFlow.map { (it as? UiState.Success)?.data.orEmpty() },
    ) { campusId, postLimit, hubLimit, customCampuses ->
        CampusQueryKey(campusId, postLimit, hubLimit, customCampuses)
    }.flatMapLatest { key ->
        combine(
            repository.observeCampusProfiles(key.campusId, key.customCampuses).asSafeUiState("profiles"),
            repository.observePosts(key.campusId, key.postLimit).asSafeUiState("posts"),
            repository.observeVibes(key.campusId).asSafeUiState("vibes"),
            repository.observeHubs(key.campusId, key.hubLimit).asSafeUiState("hubs"),
            repository.observeReports(key.campusId).asSafeUiState("reports"),
        ) { profiles, posts, vibes, hubs, reports ->
            CampusBundle(key.campusId, profiles, posts, vibes, hubs, reports)
        }
    }

    private val personalBundleFlow = combine(
        appStateFlow,
        conversationsFlow,
        blocksFlow,
        privatePostsFlow,
        customCampusesFlow,
    ) { appState, conversations, blocks, privatePosts, customCampuses ->
        PersonalBundle(appState, conversations, blocks, privatePosts, customCampuses)
    }

    private val detailBundleFlow = combine(
        activePostStreamFlow,
        activeConversationMessagesFlow,
        incomingAnonRequestsFlow,
    ) { postStreams, activeMsgs, anonReqs ->
        DetailBundle(
            activePostComments = postStreams.first,
            activePostContextNotes = postStreams.second,
            activeConversationMessages = activeMsgs,
            incomingAnonRequests = anonReqs,
        )
    }

    private fun checkNotificationDeltas(
        conversations: List<Conversation>,
        posts: List<VibePost>,
        persisted: PersistedAppState?,
    ) {
        val ctx = appContext ?: return
        val alertsEnabled = persisted?.notificationsEnabled ?: true
        if (!alertsEnabled) return
        val discreet = persisted?.discreetNotifications ?: true

        if (!initialConversationsLoaded) {
            conversations.forEach { c ->
                c.messages.forEach { seenMessageIds.add(it.id) }
                if (c.accepted && !c.seededPeer && currentUserId in c.unreadByUids) {
                    seenMessageIds.add("live_msg_${c.id}_${c.updatedOrder}")
                }
                if (!c.accepted && currentUserId in c.unreadByUids) {
                    seenMessageIds.add("req_${c.id}")
                }
            }
            initialConversationsLoaded = true
        } else {
            conversations.forEach { convo ->
                if (convo.accepted) {
                    var notifiedViaLegacy = false
                    convo.messages.forEach { msg ->
                        if (msg.senderId.isNotBlank() && msg.senderId != currentUserId && seenMessageIds.add(msg.id)) {
                            notifiedViaLegacy = true
                            VibeNotificationHelper.notifyNewMessage(
                                context = ctx,
                                conversationId = convo.id,
                                senderName = convo.visibleDisplayName(currentUserId),
                                messageText = msg.displayBody,
                                discreet = discreet,
                            )
                        }
                    }
                    if (!notifiedViaLegacy &&
                        !convo.seededPeer &&
                        currentUserId in convo.unreadByUids &&
                        convo.id != transient.value.activeConversationId &&
                        seenMessageIds.add("live_msg_${convo.id}_${convo.updatedOrder}")
                    ) {
                        VibeNotificationHelper.notifyNewMessage(
                            context = ctx,
                            conversationId = convo.id,
                            senderName = convo.visibleDisplayName(currentUserId),
                            messageText = convo.preview.ifBlank { "New message" },
                            discreet = discreet,
                        )
                    }
                } else if (currentUserId in convo.unreadByUids && seenMessageIds.add("req_${convo.id}")) {
                    VibeNotificationHelper.notifyNewRequest(
                        context = ctx,
                        conversationId = convo.id,
                        senderAlias = convo.alias.ifBlank { "Campus student" },
                        contextText = convo.context.ifBlank { "Wants to connect" },
                        discreet = discreet,
                    )
                }
            }
        }

        val myPosts = posts.filter {
            !SeedData.isStarterSeededPostId(it.id) && (it.userId == currentUserId || it.authorId == currentUserId)
        }
        if (!initialPostsLoaded) {
            myPosts.forEach { p ->
                p.comments.forEach { seenCommentIds.add(it.id) }
                seenPostCommentCounts[p.id] = p.commentCount
            }
            initialPostsLoaded = true
        } else {
            myPosts.forEach { post ->
                var notifiedViaLegacy = false
                post.comments.forEach { comment ->
                    if (comment.authorId.isNotBlank() && comment.authorId != currentUserId && seenCommentIds.add(comment.id)) {
                        notifiedViaLegacy = true
                        VibeNotificationHelper.notifyPostReply(
                            context = ctx,
                            postId = post.id,
                            replyAuthor = comment.author.ifBlank { "Student" },
                            replyText = comment.body,
                            discreet = discreet,
                        )
                    }
                }
                val prevCount = seenPostCommentCounts[post.id] ?: 0L
                if (post.commentCount > prevCount) {
                    seenPostCommentCounts[post.id] = post.commentCount
                    if (!notifiedViaLegacy && post.id != transient.value.activePostId) {
                        VibeNotificationHelper.notifyPostReply(
                            context = ctx,
                            postId = post.id,
                            replyAuthor = "Campus student",
                            replyText = "New reply on your post",
                            discreet = discreet,
                        )
                    }
                }
            }
        }
    }

    val uiState: StateFlow<VibeUiState> = combine(
        personalBundleFlow,
        campusBundleFlow,
        detailBundleFlow,
        transient,
    ) { personal, campus, details, tr ->
        val workspaceState = personal.appState
        val persisted = (workspaceState as? UiState.Success)?.data
        val profiles = (campus.profiles as? UiState.Success)?.data ?: emptyList()
        val posts = (campus.posts as? UiState.Success)?.data ?: emptyList()
        val vibes = (campus.vibes as? UiState.Success)?.data?.filter { !it.isExpired } ?: emptyList()
        val hubs = (campus.hubs as? UiState.Success)?.data ?: emptyList()
        val reports = (campus.reports as? UiState.Success)?.data ?: emptyList()
        val conversations = (personal.conversations as? UiState.Success)?.data ?: emptyList()
        val blocks = (personal.blocks as? UiState.Success)?.data ?: emptyList()
        val privatePosts = (personal.privatePosts as? UiState.Success)?.data ?: emptyList()
        val customCampuses = (personal.customCampuses as? UiState.Success)?.data ?: emptyList()

        runCatching {
            checkNotificationDeltas(conversations, posts, persisted)
        }

        val firstError = tr.seedError
            ?: (workspaceState as? UiState.Error)?.message
            ?: (campus.profiles as? UiState.Error)?.message
            ?: (campus.posts as? UiState.Error)?.message
            ?: (campus.vibes as? UiState.Error)?.message
            ?: (campus.hubs as? UiState.Error)?.message
            ?: (campus.reports as? UiState.Error)?.message
            ?: (personal.conversations as? UiState.Error)?.message
            ?: (personal.blocks as? UiState.Error)?.message

        VibeUiState(
            ready = persisted != null || firstError != null,
            syncError = if (persisted == null) firstError else null,
            currentUserId = currentUserId,
            isAdmin = tr.isAdmin,
            campusId = campus.campusId,
            cityCluster = persisted?.cityCluster ?: tr.onboardingCityCluster,
            cityClusterVerified = persisted?.cityClusterVerified ?: true,
            finishedOnboarding = persisted?.finishedOnboarding ?: false,
            campusVerified = persisted?.campusVerified ?: tr.googleEmailMatchedCampus,
            checkingCampus = tr.checkingCampus,
            bannerDismissed = persisted?.bannerDismissed ?: false,
            showSensitiveMedia = persisted?.showSensitiveMedia ?: false,
            age18Confirmed = persisted?.age18Confirmed ?: false,
            discreetNotifications = persisted?.discreetNotifications ?: true,
            notificationsEnabled = persisted?.notificationsEnabled ?: true,
            profile = persisted?.profile ?: SeedData.INITIAL_PROFILE.copy(id = currentUserId),
            customCampuses = customCampuses,
            campusProfiles = profiles,
            posts = posts,
            vibes = vibes,
            hubs = hubs,
            votedPostIds = persisted?.votedPostIds ?: emptySet(),
            joinedHubIds = persisted?.joinedHubIds ?: setOf("tech", "music"),
            conversations = conversations,
            privatePosts = privatePosts,
            incomingAnonRequests = details.incomingAnonRequests,
            reports = reports,
            blocks = blocks,
            activePostId = tr.activePostId,
            activePostComments = details.activePostComments,
            activePostContextNotes = details.activePostContextNotes,
            activeConversationId = tr.activeConversationId,
            activeConversationMessages = details.activeConversationMessages,
            feedFilter = tr.feedFilter,
            hubCategory = tr.hubCategory,
            hubSearch = tr.hubSearch,
            discoverFilter = tr.discoverFilter,
            discoverIntentFilter = tr.discoverIntentFilter,
            discoverBlindDeckMode = tr.discoverBlindDeckMode,
            inboxMode = tr.inboxMode,
            composerOpen = tr.composerOpen,
            composerDraftText = tr.composerDraftText,
            composerDraftTag = tr.composerDraftTag,
            composerDraftSensitivity = tr.composerDraftSensitivity,
            composerDraftAnonymous = tr.composerDraftAnonymous,
            vibeComposerOpen = tr.vibeComposerOpen,
            hubComposerOpen = tr.hubComposerOpen,
            inboxPickerOpen = tr.inboxPickerOpen,
            addCollegeModalOpen = tr.addCollegeModalOpen,
            uploadingMedia = tr.uploadingMedia,
            telegramConfigured = telegramStorage.isConfigured(),
            testingTelegram = tr.testingTelegram,
            mediaUrls = tr.mediaUrls,
            revealedPostIds = tr.revealedPostIds,
            safetyTarget = tr.safetyTarget,
            toastMessage = tr.toastMessage,
            postLimit = tr.postLimit,
            hubLimit = tr.hubLimit,
            googleEmailMatchedCampus = tr.googleEmailMatchedCampus,
            onboardingCityCluster = tr.onboardingCityCluster,
            onboardingCampusId = tr.onboardingCampusId,
            onboardingCampus = tr.onboardingCampus,
            onboardingEmail = tr.onboardingEmail,
            onboardingName = tr.onboardingName,
            onboardingPseudonym = tr.onboardingPseudonym,
            onboardingYear = tr.onboardingYear,
            onboardingMajor = tr.onboardingMajor,
            onboardingBio = tr.onboardingBio,
            onboardingLookingFor = tr.onboardingLookingFor,
            onboardingIntent = tr.onboardingIntent,
            onboardingAvatarTone = tr.onboardingAvatarTone,
            onboardingInterests = tr.onboardingInterests,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VibeUiState(currentUserId = currentUserId)
    )

    // These jobs access appStateFlow and uiState, so start them only after both are initialized.
    init {
        seedWorkspaceIfNeeded()
        checkAdminClaim()
        viewModelScope.launch {
            appStateFlow.collect { state ->
                val persisted = (state as? UiState.Success)?.data ?: return@collect
                if (!onboardingDraftTouched) {
                    hydrateOnboardingDrafts(persisted.campusId, persisted.cityCluster, persisted.profile)
                }
            }
        }
    }

    fun notify(message: String) {
        val stamp = System.currentTimeMillis()
        lastToastTime = stamp
        transient.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2800)
            if (lastToastTime == stamp) {
                transient.update { it.copy(toastMessage = null) }
            }
        }
    }

    private fun launchWrite(onSuccessMessage: String? = null, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block()
                .onSuccess { if (onSuccessMessage != null) notify(onSuccessMessage) }
                .onFailure { error ->
                    notify(error.localizedMessage ?: "Could not save changes. Please retry.")
                }
        }
    }

    fun setActivePostId(postId: String?) {
        transient.update { it.copy(activePostId = postId) }
    }

    fun setActiveConversationId(conversationId: String?) {
        transient.update { it.copy(activeConversationId = conversationId) }
    }

    fun dismissBanner() {
        launchWrite {
            repository.updateWorkspace(currentUserId, mapOf("bannerDismissed" to true))
        }
    }

    // --- Onboarding, Pan-India City Cluster & Optional Badge Verification ---

    fun setOnboardingCityCluster(cluster: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingCityCluster = cluster) }
    }
    fun setAddCollegeModalOpen(open: Boolean) = transient.update { it.copy(addCollegeModalOpen = open) }

    fun setOnboardingEmail(email: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingEmail = email) }
        if (uiState.value.campusVerified) {
            launchWrite {
                repository.updateWorkspace(currentUserId, mapOf("campusVerified" to false))
            }
        }
    }

    fun selectCampus(campusId: String) {
        onboardingDraftTouched = true
        val state = uiState.value
        val campus = SeedData.campusById(campusId, state.customCampuses)
        val currentEmail = transient.value.onboardingEmail.trim()
        val matchedDomain = ContentSafetyGuard.isValidAcademicEmail(currentEmail, state.allCampuses)

        transient.update {
            it.copy(
                onboardingCampusId = campus.id,
                onboardingCampus = campus.name,
                onboardingCityCluster = campus.cityCluster,
            )
        }
        viewModelScope.launch {
            repository.ensureCampusSeeded(currentUserId, campus.id)
            val updates = mutableMapOf<String, Any>(
                "campusId" to campus.id,
                "cityCluster" to campus.cityCluster,
                "cityClusterVerified" to true,
            )
            if (uiState.value.campusVerified && !matchedDomain) {
                updates["campusVerified"] = false
            }
            repository.updateWorkspace(currentUserId, updates)
        }
    }

    fun addCustomCollege(name: String, location: String, cityCluster: String, domain: String) {
        val cleanName = name.trim().take(160)
        val cleanLocation = location.trim().ifBlank { cityCluster }.take(100)
        val cleanCluster = cityCluster.trim().ifBlank { "All India Campus Cluster" }.take(80)
        val cleanDomain = domain.trim().lowercase().removePrefix("@").take(120)
        if (cleanName.length < 3) {
            notify("Enter at least 3 characters for your college name.")
            return
        }
        val safety = ContentSafetyGuard.validateContentSafety("$cleanName $cleanLocation")
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "College details violate safety guidelines.")
            return
        }
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40).ifBlank { "campus" }
        val campusId = "custom_${slug}_${System.currentTimeMillis().toString().takeLast(5)}"
        val campus = CampusInfo(
            id = campusId,
            name = cleanName,
            location = cleanLocation,
            domain = cleanDomain,
            cityCluster = cleanCluster,
        )
        viewModelScope.launch {
            repository.createCustomCampus(campus)
                .onSuccess { saved ->
                    transient.update { it.copy(addCollegeModalOpen = false) }
                    selectCampus(saved.id)
                    notify("Added ${saved.name} to Vibe India directory!")
                }
                .onFailure {
                    notify(it.localizedMessage ?: "Could not save custom college.")
                }
        }
    }

    fun setOnboardingName(name: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingName = name) }
    }
    fun setOnboardingPseudonym(p: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingPseudonym = p) }
    }
    fun shuffleOnboardingPseudonym() {
        onboardingDraftTouched = true
        val current = transient.value.onboardingPseudonym
        val options = SeedData.PSEUDONYM_POOL.filter { it != current }
        val next = options.randomOrNull() ?: SeedData.PSEUDONYM_POOL.first()
        transient.update { it.copy(onboardingPseudonym = next) }
    }
    fun setOnboardingYear(year: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingYear = year) }
    }
    fun setOnboardingMajor(major: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingMajor = major) }
    }
    fun setOnboardingBio(bio: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingBio = bio) }
    }
    fun setOnboardingLookingFor(lookingFor: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingLookingFor = lookingFor) }
    }
    fun setOnboardingIntent(intent: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingIntent = intent) }
    }
    fun setOnboardingAvatarTone(tone: String) {
        onboardingDraftTouched = true
        transient.update { it.copy(onboardingAvatarTone = tone) }
    }

    fun toggleOnboardingInterest(interest: String) {
        onboardingDraftTouched = true
        transient.update { state ->
            val updated = if (interest in state.onboardingInterests) {
                state.onboardingInterests - interest
            } else {
                state.onboardingInterests + interest
            }
            state.copy(onboardingInterests = updated)
        }
    }

    fun verifyCampusEmailBadge() {
        val email = transient.value.onboardingEmail.trim()
        val valid = ContentSafetyGuard.isValidAcademicEmail(email, uiState.value.allCampuses)
        if (!valid) {
            notify("Use a .ac.in, .edu.in, .edu, or known campus domain for a Verified Badge—or continue directly via City Cluster.")
            return
        }
        transient.update { it.copy(checkingCampus = true) }
        viewModelScope.launch {
            delay(250)
            transient.update { it.copy(checkingCampus = false) }
            repository.updateWorkspace(currentUserId, mapOf("campusVerified" to true))
                .onSuccess { notify("Verified College Badge unlocked!") }
                .onFailure { notify(it.localizedMessage ?: "Failed to save badge verification.") }
        }
    }

    fun completeOnboarding() {
        val state = uiState.value
        if (state.onboardingName.trim().isEmpty()) {
            notify("Add a display name first.")
            return
        }
        if (state.onboardingInterests.size < 3) {
            notify("Pick at least 3 interests to match better.")
            return
        }
        val cleanEmail = state.onboardingEmail.trim().take(160)
        if (cleanEmail.isNotBlank() && !ContentSafetyGuard.isValidGeneralEmail(cleanEmail)) {
            notify("Enter a valid email address or leave it blank for instant City Cluster access.")
            return
        }

        val campus = SeedData.campusById(state.onboardingCampusId, state.customCampuses)
        val hasAcademicBadge = state.campusVerified ||
            ContentSafetyGuard.isValidAcademicEmail(cleanEmail, state.allCampuses)
        val cleanName = state.onboardingName.trim().ifBlank { SeedData.INITIAL_PROFILE.name }.take(80)
        val initials = cleanName.split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "AS" }
        val handle = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').take(60)
        val updatedProfile = state.profile.copy(
            id = currentUserId,
            name = cleanName,
            pseudonym = state.onboardingPseudonym.trim().ifBlank { "Quiet Comet" }.take(60),
            initials = initials,
            handle = handle.ifBlank { "student" },
            campus = campus.name,
            campusId = campus.id,
            cityCluster = campus.cityCluster,
            cityClusterVerified = true,
            intent = state.onboardingIntent.ifBlank { "Friends & Vibe" },
            email = cleanEmail,
            year = state.onboardingYear.take(40),
            major = state.onboardingMajor.trim().ifBlank { "Computer Science" }.take(80),
            bio = state.onboardingBio.trim().take(300),
            lookingFor = state.onboardingLookingFor.trim().ifBlank { "Study partners & chai walks" }.take(200),
            avatarTone = state.onboardingAvatarTone,
            interests = state.onboardingInterests.toList().take(20),
            activity = "Active on ${campus.name}",
        )
        viewModelScope.launch {
            repository.ensureCampusSeeded(currentUserId, campus.id)
            val workspaceRes = repository.updateWorkspace(
                currentUserId,
                mapOf(
                    "campusId" to campus.id,
                    "cityCluster" to campus.cityCluster,
                    "cityClusterVerified" to true,
                    "campusVerified" to hasAcademicBadge,
                    "finishedOnboarding" to true,
                    "profile" to updatedProfile.toMap(),
                )
            )
            if (workspaceRes.isFailure) {
                notify(workspaceRes.exceptionOrNull()?.localizedMessage ?: "Could not save onboarding.")
                return@launch
            }
            repository.upsertPublicCampusProfile(
                userId = currentUserId,
                campusId = campus.id,
                profile = updatedProfile,
                campusVerified = hasAcademicBadge,
            ).onSuccess {
                onboardingDraftTouched = false
                val modeNote = if (hasAcademicBadge) "Verified campus badge" else "${campus.cityCluster} cluster"
                notify("Welcome live to ${campus.name} ($modeNote)!")
            }.onFailure {
                notify(it.localizedMessage ?: "Saved workspace, but could not publish campus card.")
            }
        }
    }

    fun resetToOnboarding() {
        val current = uiState.value
        onboardingDraftTouched = false
        hydrateOnboardingDrafts(current.campusId, current.cityCluster, current.profile)
        launchWrite("Returned to campus setup.") {
            repository.updateWorkspace(currentUserId, mapOf("finishedOnboarding" to false))
        }
    }

    // --- Pulse, X-Style Sensitivity, Drafts & Vibes ---

    fun setFeedFilter(filter: String) = transient.update { it.copy(feedFilter = filter) }

    fun setComposerOpen(open: Boolean) {
        transient.update { it.copy(composerOpen = open) }
    }

    fun updateComposerDraft(
        text: String? = null,
        tag: String? = null,
        sensitivity: SensitivityLevel? = null,
        anonymous: Boolean? = null,
    ) {
        transient.update { tr ->
            tr.copy(
                composerDraftText = text ?: tr.composerDraftText,
                composerDraftTag = tag ?: tr.composerDraftTag,
                composerDraftSensitivity = sensitivity ?: tr.composerDraftSensitivity,
                composerDraftAnonymous = anonymous ?: tr.composerDraftAnonymous,
            )
        }
    }

    fun revealPostForSession(postId: String) {
        transient.update { it.copy(revealedPostIds = it.revealedPostIds + postId) }
    }

    fun hidePostForSession(postId: String) {
        transient.update { it.copy(revealedPostIds = it.revealedPostIds - postId) }
    }

    fun setVibeComposerOpen(open: Boolean) = transient.update { it.copy(vibeComposerOpen = open) }
    fun setHubComposerOpen(open: Boolean) = transient.update { it.copy(hubComposerOpen = open) }
    fun setInboxPickerOpen(open: Boolean) = transient.update { it.copy(inboxPickerOpen = open) }

    fun ensureTelegramMediaUrl(fileId: String?, forceRefresh: Boolean = false) {
        val cleanId = fileId?.takeIf { it.isNotBlank() } ?: return
        if (!forceRefresh && transient.value.mediaUrls.containsKey(cleanId)) return
        if (!telegramStorage.isConfigured()) return
        synchronized(resolvingFileIds) {
            if (!resolvingFileIds.add(cleanId)) return
        }
        viewModelScope.launch {
            try {
                telegramStorage.resolveFileUrl(cleanId, forceRefresh = forceRefresh).onSuccess { url ->
                    transient.update { tr ->
                        tr.copy(mediaUrls = tr.mediaUrls + (cleanId to url))
                    }
                }
            } finally {
                synchronized(resolvingFileIds) {
                    resolvingFileIds.remove(cleanId)
                }
            }
        }
    }

    fun refreshTelegramMediaUrl(fileId: String?) {
        val cleanId = fileId?.takeIf { it.isNotBlank() } ?: return
        telegramStorage.invalidateUrl(cleanId)
        transient.update { it.copy(mediaUrls = it.mediaUrls - cleanId) }
        ensureTelegramMediaUrl(cleanId, forceRefresh = true)
    }

    fun loadMorePosts() = transient.update { it.copy(postLimit = it.postLimit + 25) }
    fun loadMoreHubs() = transient.update { it.copy(hubLimit = it.hubLimit + 25) }
    fun loadMoreConversations() = transient.update { it.copy(conversationLimit = it.conversationLimit + 25) }

    fun testTelegramConnection() {
        if (!telegramStorage.isConfigured()) {
            notify("Cloud media relay is not configured in this build.")
            return
        }
        notify("Checking cloud media backup…")
        transient.update { it.copy(testingTelegram = true) }
        viewModelScope.launch {
            val result = telegramStorage.verifyConnection()
            transient.update { it.copy(testingTelegram = false) }
            result.onSuccess { msg -> notify(msg) }
                .onFailure { err -> notify(err.localizedMessage ?: "Media connection check failed.") }
        }
    }

    fun toggleVote(postId: String) {
        val current = uiState.value
        val post = current.posts.firstOrNull { it.id == postId } ?: return
        val currentlyVoted = current.isPostVoted(post)
        val addingVote = !currentlyVoted
        val nextVotedIds = if (addingVote) {
            (current.votedPostIds + postId).toList()
        } else {
            (current.votedPostIds - postId).toList()
        }
        launchWrite {
            repository.togglePostUpvote(
                userId = currentUserId,
                campusId = current.campusId,
                post = post,
                nextVotedIds = nextVotedIds,
                addingVote = addingVote,
            )
        }
    }

    private fun matchesFeedFilter(post: VibePost, filter: String): Boolean = when (filter) {
        "For you" -> true
        "After-Dark 🌙" -> post.tag.contains("dark", ignoreCase = true) ||
            post.tag.contains("confess", ignoreCase = true) ||
            post.tag.contains("nsfw", ignoreCase = true) ||
            post.anonymous
        "Blind match 💌" -> post.tag.contains("blind", ignoreCase = true) ||
            post.tag.contains("match", ignoreCase = true) ||
            post.tag.contains("crush", ignoreCase = true) ||
            post.tag.contains("dating", ignoreCase = true)
        "Confessions" -> post.tag.contains("confess", ignoreCase = true) || post.anonymous
        "Meetups" -> !post.isAfterDark && (
            post.media != null || post.hasAttachableMedia ||
                post.tag.contains("meetup", ignoreCase = true) ||
                post.tag.contains("study", ignoreCase = true) ||
                post.tag.contains("design", ignoreCase = true)
            )
        else -> post.tag.equals(filter, ignoreCase = true)
    }

    fun publishPost(
        body: String,
        tag: String,
        anonymous: Boolean,
        hubId: String? = null,
    ): Boolean {
        return publishPost(
            context = null,
            body = body,
            tag = tag,
            anonymous = anonymous,
            sensitivity = SensitivityLevel.NONE,
            customMediaUri = null,
            hubId = hubId,
        )
    }

    fun publishPost(
        context: Context?,
        body: String,
        tag: String,
        anonymous: Boolean,
        sensitivity: SensitivityLevel = SensitivityLevel.NONE,
        customMediaUri: Uri? = null,
        hubId: String? = null,
    ): Boolean {
        val clean = body.trim().take(1000)
        if (clean.isBlank()) return false

        val safety = ContentSafetyGuard.validateContentSafety(clean)
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Post blocked by safety guidelines.")
            return false
        }

        val state = uiState.value
        val resolvedSensitivity = ContentSafetyGuard.resolveSensitivity(sensitivity, tag)

        viewModelScope.launch {
            var uploadedFileId: String? = null
            var uploadedThumbId: String? = null
            var uploadedMessageId: Long? = null
            var resolvedMediaType: String? = null
            var fallbackLocalUri: String? = null

            if (customMediaUri != null && context != null) {
                val (isVideo, _) = telegramStorage.inspectMedia(context, customMediaUri)
                resolvedMediaType = if (isVideo) "video" else "image"

                if (telegramStorage.isConfigured()) {
                    transient.update { it.copy(uploadingMedia = true) }
                    val caption = "#vibe #${state.campusId} · ${clean.take(120)}"
                    val uploadResult = telegramStorage.uploadMedia(context, customMediaUri, caption)
                    transient.update { it.copy(uploadingMedia = false) }
                    if (uploadResult.isFailure) {
                        notify(uploadResult.exceptionOrNull()?.localizedMessage ?: "Media upload failed. Draft preserved.")
                        return@launch
                    }
                    val uploaded = uploadResult.getOrThrow()
                    uploadedFileId = uploaded.fileId
                    uploadedThumbId = uploaded.thumbFileId
                    uploadedMessageId = uploaded.messageId
                    resolvedMediaType = uploaded.mediaType
                    ensureTelegramMediaUrl(uploaded.fileId)
                    ensureTelegramMediaUrl(uploaded.thumbFileId)
                } else {
                    fallbackLocalUri = customMediaUri.toString().take(1000)
                }
            }

            val now = System.currentTimeMillis()
            val postId = "post-$now"
            val campus = SeedData.campusById(state.campusId, state.customCampuses)
            val effectiveAnon = anonymous || resolvedSensitivity == SensitivityLevel.ADULT_18
            val newPost = VibePost(
                id = postId,
                userId = if (effectiveAnon) "anonymous" else currentUserId,
                campusId = state.campusId,
                cityCluster = campus.cityCluster,
                authorId = if (effectiveAnon) "anon" else currentUserId,
                author = if (effectiveAnon) "Anonymous student" else state.profile.name,
                initials = if (effectiveAnon) "?" else state.profile.initials,
                handle = if (effectiveAnon) "anonymous" else state.profile.handle,
                avatarTone = if (effectiveAnon) AvatarTone.DEEP.key else state.profile.avatarTone,
                time = "just now",
                body = clean,
                tag = tag.take(60),
                hubIds = listOfNotNull(hubId),
                upvotes = 0L,
                upvotedBy = emptyList(),
                comments = emptyList(),
                commentCount = 0L,
                anonymous = effectiveAnon,
                alias = if (effectiveAnon) state.profile.pseudonym.ifBlank { "Anonymous Comet" } else null,
                sensitivityLevel = resolvedSensitivity.key,
                blurReason = resolvedSensitivity.overlayTitle,
                customMediaUri = fallbackLocalUri,
                telegramFileId = uploadedFileId,
                telegramThumbFileId = uploadedThumbId,
                telegramMessageId = uploadedMessageId,
                mediaType = resolvedMediaType,
                createdAtMillis = now,
            )

            repository.createPost(state.campusId, newPost)
                .onSuccess {
                    transient.update {
                        val nextFilter = if (matchesFeedFilter(newPost, it.feedFilter)) it.feedFilter else "For you"
                        it.copy(
                            composerOpen = false,
                            composerDraftText = "",
                            composerDraftSensitivity = SensitivityLevel.NONE,
                            composerDraftAnonymous = false,
                            feedFilter = nextFilter,
                        )
                    }
                    val successMsg = when {
                        uploadedFileId != null -> "Shared live with compressed cloud media!"
                        fallbackLocalUri != null -> "Posted to campus feed (local media preview)."
                        else -> "Shared live to ${campus.name}."
                    }
                    notify(successMsg)
                }
                .onFailure {
                    notify(it.localizedMessage ?: "Could not publish post. Your draft was saved.")
                }
        }
        return true
    }

    fun createVibe(title: String, description: String, category: String, hours: Int) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isBlank()) return
        val safety = ContentSafetyGuard.validateContentSafety("$cleanTitle $description")
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Vibe blocked by safety policy.")
            return
        }
        val state = uiState.value
        val now = System.currentTimeMillis()
        val safeHours = hours.coerceIn(1, 48)
        val vibe = CampusVibe(
            id = "vibe-$now",
            userId = currentUserId,
            campusId = state.campusId,
            authorId = currentUserId,
            pseudonym = state.profile.pseudonym.ifBlank { state.profile.firstName }.take(60),
            title = cleanTitle,
            description = description.trim().take(300),
            category = category.trim().ifBlank { "Spontaneous" }.take(60),
            hours = safeHours.toLong(),
            createdAtMillis = now,
            expiresAtMillis = now + safeHours * 3_600_000L,
        )
        viewModelScope.launch {
            repository.createVibe(state.campusId, vibe)
                .onSuccess {
                    transient.update { it.copy(vibeComposerOpen = false) }
                    notify("Live Vibe posted. Expires in ${safeHours}h.")
                }
                .onFailure { notify(it.localizedMessage ?: "Could not create Vibe.") }
        }
    }

    fun deleteVibe(vibeId: String) {
        val campusId = uiState.value.campusId
        launchWrite("Vibe removed.") {
            repository.deleteVibe(campusId, vibeId)
        }
    }

    // --- Unlimited Subcollection Comments & Peer Context Notes ---

    fun addComment(postId: String, body: String, anonymous: Boolean, replyToCommentId: String?): Boolean {
        val clean = body.trim().take(600)
        if (clean.isBlank()) return false
        val safety = ContentSafetyGuard.validateContentSafety(clean)
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Reply blocked by safety guidelines.")
            return false
        }
        val state = uiState.value
        val now = System.currentTimeMillis()
        val alias = state.profile.pseudonym.ifBlank { "Night Owl" }
        val comment = PostComment(
            id = "c-$now",
            postId = postId,
            campusId = state.campusId,
            userId = if (anonymous) "anonymous" else currentUserId,
            authorId = if (anonymous) "anon" else currentUserId,
            author = if (anonymous) alias else state.profile.name,
            initials = if (anonymous) "?" else state.profile.initials,
            avatarTone = if (anonymous) AvatarTone.DEEP.key else state.profile.avatarTone,
            body = clean,
            time = "just now",
            anonymous = anonymous,
            alias = if (anonymous) alias else null,
            parentCommentId = replyToCommentId,
            createdAtMillis = now,
        )
        launchWrite(if (replyToCommentId != null) "Reply added to thread." else "Comment posted.") {
            repository.addSubcollectionComment(state.campusId, postId, comment)
        }
        return true
    }

    fun addContextNote(postId: String, body: String): Boolean {
        val clean = body.trim().take(400)
        if (clean.length < 5) {
            notify("Context note needs at least 5 characters.")
            return false
        }
        val safety = ContentSafetyGuard.validateContentSafety(clean)
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Note blocked by safety guidelines.")
            return false
        }
        val state = uiState.value
        val now = System.currentTimeMillis()
        val label = if (state.campusVerified) "Verified campus peer" else "${state.cityCluster} peer"
        val note = PeerContextNote(
            id = "note-$now",
            postId = postId,
            campusId = state.campusId,
            userId = currentUserId,
            authorLabel = label,
            body = clean,
            helpfulUids = listOf(currentUserId),
            createdAtMillis = now,
        )
        launchWrite("Peer Context Note added.") {
            repository.addContextNote(state.campusId, postId, note)
        }
        return true
    }

    fun toggleContextNoteHelpful(postId: String, note: PeerContextNote) {
        val campusId = uiState.value.campusId
        launchWrite {
            repository.toggleContextNoteHelpful(campusId, postId, note)
        }
    }

    // --- Hubs ---

    fun setHubCategory(category: String) = transient.update { it.copy(hubCategory = category) }
    fun setHubSearch(query: String) = transient.update { it.copy(hubSearch = query) }

    fun toggleHub(hub: Hub) {
        val state = uiState.value
        val joined = (currentUserId in hub.memberUids) || (hub.id in state.joinedHubIds)
        val nextJoined = if (joined) state.joinedHubIds - hub.id else state.joinedHubIds + hub.id
        launchWrite(if (joined) "Left ${hub.name}." else "Joined ${hub.name}.") {
            repository.toggleHubMembership(
                userId = currentUserId,
                campusId = state.campusId,
                hub = hub,
                joining = !joined,
                nextJoinedHubIds = nextJoined.toList(),
            )
        }
    }

    fun createHub(
        name: String,
        category: String,
        description: String,
        pinnedEvent: String,
        eventTime: String,
    ) {
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return
        val safety = ContentSafetyGuard.validateContentSafety("$cleanName $description $pinnedEvent")
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Hub blocked by safety guidelines.")
            return
        }
        val state = uiState.value
        val now = System.currentTimeMillis()
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(32).ifBlank { "hub" }
        val hubId = "hub_${slug}_$now"
        val iconKey = when (category) {
            "Tech" -> "code"
            "Arts" -> "music"
            "Sports" -> "sports"
            "Gaming" -> "gaming"
            "Academic" -> "study"
            else -> "group"
        }
        val hub = Hub(
            id = hubId,
            userId = currentUserId,
            campusId = state.campusId,
            name = cleanName,
            category = category.ifBlank { "Community" },
            description = description.trim().ifBlank { "A live campus space started by ${state.profile.firstName}." }.take(300),
            iconKey = iconKey,
            cover = null,
            members = 1L,
            active = 1L,
            memberUids = listOf(currentUserId),
            pinnedEvent = pinnedEvent.trim().ifBlank { "First campus kickoff" }.take(160),
            eventTime = eventTime.trim().ifBlank { "This week" }.take(60),
            createdAtMillis = now,
        )
        val nextJoined = (state.joinedHubIds + hubId).toList()
        viewModelScope.launch {
            repository.createHub(currentUserId, state.campusId, hub, nextJoined)
                .onSuccess {
                    transient.update { it.copy(hubComposerOpen = false) }
                    notify("Created $cleanName hub live.")
                }
                .onFailure {
                    notify(it.localizedMessage ?: "Could not create hub.")
                }
        }
    }

    // --- Discover & Blind Match Deck ---

    fun setDiscoverFilter(filter: String) = transient.update { it.copy(discoverFilter = filter) }
    fun setDiscoverIntentFilter(intent: String) = transient.update { it.copy(discoverIntentFilter = intent) }
    fun setDiscoverBlindDeckMode(enabled: Boolean) = transient.update { it.copy(discoverBlindDeckMode = enabled) }

    fun requestDiscoveryConnection(student: StudentProfile, customContext: String? = null): String? {
        val contextStr = customContext?.trim()?.take(200)?.ifBlank { null }
            ?: "Blind match · ${student.intent} · ${student.major}"
        return startOrOpenConversation(
            person = student,
            context = contextStr,
            anonymous = true,
            alias = student.pseudonym,
            accepted = false,
            notifyMessage = "Stage 1 masked hello sent to ${student.pseudonym}."
        )
    }

    // --- Inbox, Zero-Knowledge Anon Requests & Mutual-Only Identity Reveal ---

    fun setInboxMode(mode: String) = transient.update { it.copy(inboxMode = mode) }

    fun markConversationRead(conversationId: String) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        if (!convo.isUnreadFor(currentUserId)) return
        val remainingUnread = convo.unreadByUids.filter { it != currentUserId }
        viewModelScope.launch {
            repository.updateConversation(
                convo.id,
                mapOf(
                    "unread" to false,
                    "unreadByUids" to remainingUnread,
                )
            )
        }
    }

    fun startDirectConversationFromInbox(student: StudentProfile, note: String = ""): String? {
        val cleanNote = note.trim().take(160)
        val safety = ContentSafetyGuard.validateContentSafety(cleanNote)
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Message note blocked by safety guidelines.")
            return null
        }
        val contextText = if (cleanNote.isNotBlank()) {
            "Inbox hello: $cleanNote"
        } else {
            "Inbox hello · ${student.intent}"
        }
        val chatId = startOrOpenConversation(
            person = student,
            context = contextText,
            anonymous = true,
            alias = student.pseudonym,
            accepted = false,
            notifyMessage = "Message request sent to ${student.pseudonym}."
        )
        if (chatId != null) {
            transient.update { it.copy(inboxPickerOpen = false) }
        }
        return chatId
    }

    fun startOrOpenConversation(
        person: StudentProfile? = null,
        context: String,
        anonymous: Boolean = false,
        alias: String? = null,
        anonymousTargetId: String? = null,
        accepted: Boolean = false,
        notifyMessage: String? = null,
    ): String? {
        val state = uiState.value
        val rawTargetId = person?.id ?: (if (anonymous) anonymousTargetId ?: "anon-${state.conversations.size + 1}" else null)
        if (rawTargetId == null) {
            transient.update { it.copy(inboxPickerOpen = true) }
            return null
        }
        if (rawTargetId == currentUserId) {
            notify("That’s your own profile.")
            return null
        }
        if (!anonymous && rawTargetId in state.blockedIds) {
            notify("Unblock this profile in Me before starting a conversation.")
            return null
        }
        if (anonymousTargetId != null && anonymousTargetId in state.blockedIds) {
            notify("This masked identity is blocked in your settings.")
            return null
        }
        val existing = state.conversations.firstOrNull { convo ->
            (convo.participantId == rawTargetId || rawTargetId in convo.memberUids) && convo.context == context
        }
        if (existing != null) {
            if (state.isConversationBlocked(existing)) {
                notify("This conversation is blocked. Unblock it in Me -> Blocked.")
                return null
            }
            transient.update { it.copy(inboxMode = if (existing.accepted) "Messages" else "Requests") }
            return existing.id
        }

        val isRealLivePeer = state.campusProfiles.any { it.id == rawTargetId }
        val members = if (isRealLivePeer) {
            listOf(currentUserId, rawTargetId).distinct()
        } else {
            listOf(currentUserId)
        }
        val unreadFor = if (isRealLivePeer) listOf(rawTargetId) else emptyList()

        val now = System.currentTimeMillis()
        val safeParticipant = rawTargetId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
        val created = Conversation(
            id = "chat-$safeParticipant-$now",
            userId = currentUserId,
            campusId = state.campusId,
            memberUids = members,
            initiatorId = currentUserId,
            initiatorName = state.profile.name,
            participantId = rawTargetId.take(128),
            name = (person?.name ?: "Anonymous student").take(80),
            alias = (alias ?: person?.pseudonym ?: "Campus Ghost").take(80),
            initials = (person?.initials ?: "?").take(4),
            avatarTone = person?.avatarTone ?: AvatarTone.DEEP.key,
            anonymous = anonymous,
            anonymousTargetId = if (anonymous) (anonymousTargetId ?: rawTargetId).take(128) else null,
            accepted = accepted,
            unread = false,
            unreadByUids = unreadFor,
            context = context.take(240),
            preview = if (accepted) "Say hi — start with why you connected." else "Message request · awaiting response",
            time = "now",
            messages = emptyList(),
            messagesCount = 0L,
            stageLevel = if (anonymous) 1L else 2L,
            seededPeer = !isRealLivePeer,
            updatedOrder = now,
        )
        viewModelScope.launch {
            repository.createConversation(state.campusId, created)
                .onSuccess {
                    transient.update { it.copy(inboxMode = if (accepted) "Messages" else "Requests") }
                    if (notifyMessage != null) notify(notifyMessage)
                }
                .onFailure { notify(it.localizedMessage ?: "Failed to create conversation.") }
        }
        return created.id
    }

    private fun resolveAuthorProfile(authorId: String): StudentProfile? {
        return uiState.value.campusProfiles.firstOrNull { it.id == authorId }
            ?: SeedData.STUDENTS.firstOrNull { it.id == authorId }
    }

    fun startPostConversation(post: VibePost): String? {
        val state = uiState.value
        val isStarterPost = SeedData.isStarterSeededPostId(post.id)
        val isOwnPrivateAnon = !isStarterPost && post.anonymous && state.privatePosts.any { it.postId == post.id }
        val isOwnNamed = !isStarterPost && !post.anonymous && post.authorId == currentUserId
        if (isOwnPrivateAnon || isOwnNamed) {
            notify("That’s your own post.")
            return null
        }

        val snippet = post.body.take(56) + if (post.body.length > 56) "…" else ""
        if (post.anonymous && isStarterPost) {
            val maskedPeer = post.alias?.let { alias ->
                SeedData.STUDENTS.firstOrNull { it.pseudonym.equals(alias, ignoreCase = true) }
            }
            return startOrOpenConversation(
                person = maskedPeer,
                context = "About: “$snippet”",
                anonymous = true,
                alias = post.alias ?: maskedPeer?.pseudonym ?: "Masked student",
                anonymousTargetId = post.id,
                accepted = false,
                notifyMessage = "Stage 1 masked hello sent.",
            )
        }

        if (post.anonymous) {
            val existingAnon = state.conversations.firstOrNull { it.anonPostId == post.id }
            if (existingAnon != null) return existingAnon.id

            val now = System.currentTimeMillis()
            val convoId = "chat-anon-$now"
            val convo = Conversation(
                id = convoId,
                userId = currentUserId,
                campusId = state.campusId,
                memberUids = listOf(currentUserId),
                initiatorId = currentUserId,
                initiatorName = state.profile.name,
                participantId = "anon",
                name = "Anonymous author",
                alias = post.alias ?: "Masked student",
                initials = "?",
                avatarTone = post.avatarTone,
                anonymous = true,
                anonymousTargetId = post.id,
                anonPostId = post.id,
                anonCampusId = state.campusId,
                accepted = false,
                unread = false,
                unreadByUids = emptyList(),
                context = "About: “$snippet”",
                preview = "Anonymous hello sent · awaiting accept",
                time = "now",
                stageLevel = 1L,
                seededPeer = false,
                updatedOrder = now,
            )
            viewModelScope.launch {
                repository.createAnonDmConversationAndInvite(
                    campusId = state.campusId,
                    postId = post.id,
                    commentId = null,
                    conversation = convo,
                    senderAlias = state.profile.pseudonym.ifBlank { "Campus Peer" },
                ).onSuccess {
                    transient.update { it.copy(inboxMode = "Requests") }
                    notify("Anonymous DM invite sent securely.")
                }.onFailure {
                    notify(it.localizedMessage ?: "Could not send anonymous invite.")
                }
            }
            return convoId
        }

        val person = SeedData.resolveSeededAuthor(post) ?: resolveAuthorProfile(post.authorId)
        return startOrOpenConversation(
            person = person,
            context = "About: “$snippet”",
            anonymous = false,
            alias = post.alias ?: person?.pseudonym,
            accepted = false,
        )
    }

    fun startCommentConversation(comment: PostComment, post: VibePost): String? {
        val state = uiState.value
        val isStarterComment = SeedData.isStarterSeededCommentId(comment.id)
        val isOwnAnon = !isStarterComment && comment.anonymous && state.privatePosts.any { it.postId == comment.id }
        val isOwnNamed = !isStarterComment && !comment.anonymous && comment.authorId == currentUserId
        if (isOwnAnon || isOwnNamed) {
            notify("That’s your own comment; try replying in the thread.")
            return null
        }

        val snippet = comment.body.trim().replace(Regex("\\s+"), " ").take(46)
        if (comment.anonymous && isStarterComment) {
            val maskedPeer = comment.alias?.let { alias ->
                SeedData.STUDENTS.firstOrNull { it.pseudonym.equals(alias, ignoreCase = true) }
            }
            return startOrOpenConversation(
                person = maskedPeer,
                context = "Comment on ${post.tag}: “$snippet”",
                anonymous = true,
                alias = comment.alias ?: maskedPeer?.pseudonym ?: "Masked student",
                anonymousTargetId = comment.id,
                accepted = false,
                notifyMessage = "Stage 1 masked hello sent.",
            )
        }

        if (comment.anonymous) {
            val existing = state.conversations.firstOrNull { it.anonCommentId == comment.id }
            if (existing != null) return existing.id

            val now = System.currentTimeMillis()
            val convoId = "chat-anon-c-$now"
            val convo = Conversation(
                id = convoId,
                userId = currentUserId,
                campusId = state.campusId,
                memberUids = listOf(currentUserId),
                initiatorId = currentUserId,
                initiatorName = state.profile.name,
                participantId = "anon",
                name = "Anonymous commenter",
                alias = comment.alias ?: comment.author.ifBlank { "Masked student" },
                initials = "?",
                avatarTone = comment.avatarTone,
                anonymous = true,
                anonymousTargetId = comment.id,
                anonPostId = post.id,
                anonCommentId = comment.id,
                anonCampusId = state.campusId,
                accepted = false,
                unread = false,
                unreadByUids = emptyList(),
                context = "Comment on ${post.tag}: “$snippet”",
                preview = "Anonymous hello sent · awaiting accept",
                time = "now",
                stageLevel = 1L,
                seededPeer = false,
                updatedOrder = now,
            )
            viewModelScope.launch {
                repository.createAnonDmConversationAndInvite(
                    campusId = state.campusId,
                    postId = post.id,
                    commentId = comment.id,
                    conversation = convo,
                    senderAlias = state.profile.pseudonym.ifBlank { "Campus Peer" },
                ).onSuccess {
                    transient.update { it.copy(inboxMode = "Requests") }
                    notify("Anonymous reply invite sent.")
                }.onFailure {
                    notify(it.localizedMessage ?: "Could not send anonymous invite.")
                }
            }
            return convoId
        }

        val person = SeedData.resolveSeededCommentAuthor(comment)
            ?: resolveAuthorProfile(comment.authorId)
            ?: state.campusProfiles.firstOrNull { it.name == comment.author }
            ?: SeedData.STUDENTS.firstOrNull { it.name == comment.author }
        if (person == null) {
            notify("Could not find a campus profile for this comment.")
            return null
        }
        return startOrOpenConversation(
            person = person,
            context = "Comment on ${post.tag}: “$snippet”",
            anonymous = false,
            alias = comment.alias ?: person.pseudonym,
            accepted = false,
        )
    }

    fun acceptAnonDmRequest(request: AnonDmRequest) {
        val campusId = uiState.value.campusId
        viewModelScope.launch {
            repository.acceptAnonDmRequest(campusId, request)
                .onSuccess {
                    transient.update { it.copy(inboxMode = "Messages") }
                    notify("Anonymous hello accepted — conversation opened!")
                }
                .onFailure {
                    notify(it.localizedMessage ?: "Could not accept anonymous invite.")
                }
        }
    }

    fun declineAnonDmRequest(request: AnonDmRequest) {
        val campusId = uiState.value.campusId
        launchWrite("Invite declined.") {
            repository.declineAnonDmRequest(campusId, request)
        }
    }

    fun acceptRequest(conversationId: String) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        viewModelScope.launch {
            repository.updateConversation(
                convo.id,
                mapOf(
                    "accepted" to true,
                    "unread" to false,
                    "unreadByUids" to emptyList<String>(),
                    "updatedOrder" to System.currentTimeMillis()
                )
            ).onSuccess {
                transient.update { it.copy(inboxMode = "Messages") }
                notify("Request accepted.")
            }.onFailure {
                notify(it.localizedMessage ?: "Could not accept request.")
            }
        }
    }

    fun declineRequest(conversationId: String) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        viewModelScope.launch {
            repository.updateConversation(
                convo.id,
                mapOf(
                    "accepted" to false,
                    "unread" to false,
                    "unreadByUids" to emptyList<String>(),
                )
            )
            val isInitiator = convo.initiatorId == currentUserId
            val successMsg = if (isInitiator) "Request withdrawn." else "Request declined and hidden."
            repository.addBlock(
                currentUserId,
                BlockedItem(id = convo.id, userId = currentUserId, kind = "thread", label = convo.alias.take(120))
            ).onSuccess {
                notify(successMsg)
            }.onFailure {
                notify(it.localizedMessage ?: if (isInitiator) "Could not withdraw request." else "Could not decline request.")
            }
        }
    }

    fun sendMessage(conversationId: String, text: String): Boolean {
        val body = text.trim().take(2000)
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return false
        if (body.isBlank() || !convo.accepted) return false

        val safety = ContentSafetyGuard.validateContentSafety(body)
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Message blocked by safety guidelines.")
            return false
        }

        val state = uiState.value
        val now = System.currentTimeMillis()
        val senderName = if (convo.stageLevel < 3L) state.profile.pseudonym else state.profile.name
        val newMsg = ChatMessage(
            id = "m-$now",
            senderId = currentUserId,
            senderName = senderName,
            text = body,
            body = body,
            mine = true,
            time = "just now",
            createdAtMillis = now,
        )
        val recipientUids = convo.memberUids.filter { it != currentUserId }
        val summaryUpdates = mapOf<String, Any>(
            "preview" to body.take(300),
            "time" to "just now",
            "unread" to false,
            "unreadByUids" to recipientUids,
            "updatedOrder" to now,
        )

        viewModelScope.launch {
            if (convo.seededPeer) {
                val updatedLegacy = (convo.messages + newMsg).takeLast(300).map { it.toMap() }
                repository.updateConversation(
                    convo.id,
                    summaryUpdates + mapOf(
                        "messages" to updatedLegacy,
                        "messagesCount" to updatedLegacy.size.toLong(),
                    )
                ).onFailure {
                    notify(it.localizedMessage ?: "Could not send message.")
                }
            } else {
                repository.sendConversationMessage(
                    convo = convo,
                    message = newMsg,
                    senderUid = currentUserId,
                    senderDisplayName = senderName,
                    summaryFields = summaryUpdates,
                ).onFailure {
                    notify(it.localizedMessage ?: "Could not send message.")
                }
            }
        }
        return true
    }

    fun optInReveal(conversationId: String, simulateMutualConsent: Boolean = false) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        val nextOptInUids = (convo.optInUids + currentUserId).distinct().take(2)
        val otherOptedIn = if (convo.seededPeer) {
            simulateMutualConsent || convo.otherOptIn
        } else {
            convo.memberUids.any { it != currentUserId && it in nextOptInUids }
        }
        val nextStage = convo.computeStageFromOptIns(nextOptInUids, otherOptedIn)
        val msg = if (nextStage > convo.stageLevel) {
            "Mutual consent confirmed — moved to Stage $nextStage."
        } else {
            "Your consent is saved. Identity stays protected until both people opt in."
        }
        launchWrite(msg) {
            repository.updateConversation(
                convo.id,
                mapOf(
                    "myOptIn" to true,
                    "otherOptIn" to otherOptedIn,
                    "optInUids" to nextOptInUids,
                    "stageLevel" to nextStage
                )
            )
        }
    }

    fun sendMeetupPing(conversationId: String) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        if (convo.stageLevel < 3L) {
            notify("Meetup ping unlocks at Stage 3 · Full profile.")
            return
        }
        val now = System.currentTimeMillis()
        val state = uiState.value
        val pingMsg = ChatMessage(
            id = "ping-$now",
            senderId = currentUserId,
            senderName = state.profile.name,
            text = "Sent a campus meetup invitation (no location shared).",
            body = "Sent a campus meetup invitation (no location shared).",
            mine = true,
            time = "just now",
            kind = "meetup_ping",
            createdAtMillis = now,
        )
        val recipientUids = convo.memberUids.filter { it != currentUserId }
        val summaryUpdates = mapOf<String, Any>(
            "preview" to "Meetup invitation sent",
            "time" to "just now",
            "unreadByUids" to recipientUids,
            "updatedOrder" to now,
        )
        launchWrite("Meetup invitation sent. No location was shared.") {
            if (convo.seededPeer) {
                val updatedLegacy = (convo.messages + pingMsg).takeLast(300).map { it.toMap() }
                repository.updateConversation(
                    convo.id,
                    summaryUpdates + mapOf(
                        "messages" to updatedLegacy,
                        "messagesCount" to updatedLegacy.size.toLong(),
                    )
                )
            } else {
                repository.sendConversationMessage(
                    convo = convo,
                    message = pingMsg,
                    senderUid = currentUserId,
                    senderDisplayName = state.profile.name,
                    summaryFields = summaryUpdates,
                )
            }
        }
    }

    fun endConversation(conversationId: String) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        val totalMsgs = convo.effectiveTotalMessages(uiState.value.activeConversationMessages)
        val earlyClose = totalMsgs < 3
        val msg = if (earlyClose) {
            "Conversation ended (<3 messages; early-close note logged locally)."
        } else {
            "Conversation ended."
        }
        launchWrite(msg) {
            repository.addBlock(
                currentUserId,
                BlockedItem(id = convo.id, userId = currentUserId, kind = "thread", label = convo.alias.take(120))
            )
        }
    }

    // --- Safety, Sensitivity Preferences, Reports & Blocks ---

    fun setShowSensitiveMedia(enabled: Boolean, confirmed18: Boolean = uiState.value.age18Confirmed) {
        if (enabled && !confirmed18) {
            notify("Please confirm you are 18+ to auto-reveal After-Dark & sensitive content.")
            return
        }
        launchWrite(if (enabled) "18+ / Sensitive auto-reveal enabled." else "Sensitive media blur restored.") {
            repository.updateWorkspace(
                currentUserId,
                mapOf(
                    "showSensitiveMedia" to enabled,
                    "age18Confirmed" to confirmed18,
                )
            )
        }
    }

    fun setDiscreetNotifications(discreet: Boolean) {
        launchWrite(if (discreet) "Lockscreen alerts set to discreet." else "Full notification previews enabled.") {
            repository.updateWorkspace(currentUserId, mapOf("discreetNotifications" to discreet))
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        appContext?.let { ctx ->
            if (enabled) VibeSyncWorker.schedule(ctx) else VibeSyncWorker.cancel(ctx)
        }
        launchWrite(if (enabled) "Background alerts enabled." else "Background alerts paused.") {
            repository.updateWorkspace(currentUserId, mapOf("notificationsEnabled" to enabled))
        }
    }

    fun openSafety(target: SafetyTarget?) {
        transient.update { it.copy(safetyTarget = target) }
    }

    fun submitReport(target: SafetyTarget, reason: String) {
        val state = uiState.value
        val existingCount = state.reports.count {
            it.targetId == target.entityId && it.reporterId == currentUserId
        }
        if (existingCount > 0) {
            transient.update { it.copy(safetyTarget = null) }
            notify("You already reported this item. Only one report per student counts.")
            return
        }
        val now = System.currentTimeMillis()
        val report = SafetyReport(
            id = "rep-$now",
            userId = currentUserId,
            campusId = state.campusId,
            targetType = target.kind.take(60),
            targetId = target.entityId.take(128),
            targetName = target.displayName.take(100),
            preview = target.preview.take(400),
            reason = reason.take(120),
            reporterId = currentUserId.take(128),
            status = "pending",
            createdAtMillis = now,
        )
        viewModelScope.launch {
            repository.createReport(state.campusId, report)
                .onSuccess {
                    transient.update { it.copy(safetyTarget = null) }
                    notify("Report logged. Items auto-hide at 3 distinct reports.")
                }
                .onFailure { notify(it.localizedMessage ?: "Could not submit report.") }
        }
    }

    fun confirmBlock(target: SafetyTarget) {
        val kind = if (target.kind == "anonymous conversation" || target.kind == "conversation") "thread" else "profile"
        val block = BlockedItem(
            id = target.entityId,
            userId = currentUserId,
            kind = kind,
            label = target.displayName.take(120)
        )
        viewModelScope.launch {
            repository.addBlock(currentUserId, block)
                .onSuccess {
                    transient.update { it.copy(safetyTarget = null) }
                    notify("${target.displayName} hidden from your feed and inbox.")
                }
                .onFailure { notify(it.localizedMessage ?: "Could not apply block.") }
        }
    }

    fun unblock(id: String) {
        launchWrite("Block removed.") {
            repository.removeBlock(currentUserId, id)
        }
    }

    fun updateReportStatus(reportId: String, status: String) {
        val state = uiState.value
        if (!state.isAdmin) {
            notify("Only verified campus moderators can finalize reports.")
            return
        }
        val report = state.reports.firstOrNull { it.id == reportId } ?: return
        if (report.status !in listOf("pending", "under_review")) {
            notify("This report is already finalized as ${report.status}.")
            return
        }
        launchWrite("Report marked ${status.replace('_', ' ')}.") {
            repository.updateReportStatus(state.campusId, report.id, status)
        }
    }

    // --- Profile Editing ---

    fun saveProfile(
        name: String,
        pseudonym: String,
        major: String,
        year: String,
        bio: String,
        lookingFor: String,
        handle: String,
        avatarTone: String,
        interests: List<String>,
        intent: String = uiState.value.profile.intent,
    ): Boolean {
        if (interests.size < 3) {
            notify("Choose at least 3 interests.")
            return false
        }
        val safety = ContentSafetyGuard.validateContentSafety("$name $bio $lookingFor $handle")
        if (!safety.allowed) {
            notify(safety.violationMessage ?: "Profile edit blocked by safety guidelines.")
            return false
        }
        val current = uiState.value
        val cleanName = name.trim().ifBlank { current.profile.name }.take(80)
        val initials = cleanName.split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { current.profile.initials }
        val updatedProfile = current.profile.copy(
            id = currentUserId,
            name = cleanName,
            pseudonym = pseudonym.trim().ifBlank { current.profile.pseudonym }.take(60),
            initials = initials,
            major = major.trim().ifBlank { current.profile.major }.take(80),
            year = year.take(40),
            bio = bio.trim().take(300),
            lookingFor = lookingFor.trim().ifBlank { current.profile.lookingFor }.take(200),
            intent = intent.take(80).ifBlank { current.profile.intent },
            handle = handle.trim().ifBlank { current.profile.handle }.take(60),
            avatarTone = avatarTone,
            interests = interests.take(20),
        )
        viewModelScope.launch {
            val wsRes = repository.updateWorkspace(currentUserId, mapOf("profile" to updatedProfile.toMap()))
            if (wsRes.isFailure) {
                notify(wsRes.exceptionOrNull()?.localizedMessage ?: "Failed to save profile.")
                return@launch
            }
            repository.upsertPublicCampusProfile(
                userId = currentUserId,
                campusId = current.campusId,
                profile = updatedProfile,
                campusVerified = current.campusVerified,
            ).onSuccess {
                notify("Profile updated live across ${current.profile.campus}.")
            }.onFailure {
                notify(it.localizedMessage ?: "Saved workspace, but campus card update failed.")
            }
        }
        return true
    }

    private data class CampusQueryKey(
        val campusId: String,
        val postLimit: Long,
        val hubLimit: Long,
        val customCampuses: List<CampusInfo>,
    )

    private data class PersonalBundle(
        val appState: UiState<PersistedAppState?>,
        val conversations: UiState<List<Conversation>>,
        val blocks: UiState<List<BlockedItem>>,
        val privatePosts: UiState<List<PrivatePostRef>>,
        val customCampuses: UiState<List<CampusInfo>>,
    )

    private data class CampusBundle(
        val campusId: String,
        val profiles: UiState<List<StudentProfile>>,
        val posts: UiState<List<VibePost>>,
        val vibes: UiState<List<CampusVibe>>,
        val hubs: UiState<List<Hub>>,
        val reports: UiState<List<SafetyReport>>,
    )

    private data class DetailBundle(
        val activePostComments: List<PostComment>,
        val activePostContextNotes: List<PeerContextNote>,
        val activeConversationMessages: List<ChatMessage>,
        val incomingAnonRequests: List<AnonDmRequest>,
    )
}
