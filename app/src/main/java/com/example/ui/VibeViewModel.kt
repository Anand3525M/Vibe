package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvatarTone
import com.example.data.BlockedItem
import com.example.data.CampusVibe
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.Hub
import com.example.data.PersistedAppState
import com.example.data.PostComment
import com.example.data.SafetyReport
import com.example.data.SeedData
import com.example.data.StudentProfile
import com.example.data.TelegramStorageRepository
import com.example.data.UiState
import com.example.data.VibePost
import com.example.data.VibeRepository
import com.example.notifications.VibeNotificationHelper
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val campusId: String = "northstar",
    val finishedOnboarding: Boolean = false,
    val campusVerified: Boolean = false,
    val checkingCampus: Boolean = false,
    val bannerDismissed: Boolean = false,
    val profile: StudentProfile = SeedData.INITIAL_PROFILE,
    val campusProfiles: List<StudentProfile> = emptyList(),
    val posts: List<VibePost> = emptyList(),
    val vibes: List<CampusVibe> = emptyList(),
    val hubs: List<Hub> = emptyList(),
    val votedPostIds: Set<String> = emptySet(),
    val joinedHubIds: Set<String> = setOf("tech", "music"),
    val conversations: List<Conversation> = emptyList(),
    val reports: List<SafetyReport> = emptyList(),
    val blocks: List<BlockedItem> = emptyList(),
    val feedFilter: String = "For you",
    val hubCategory: String = "All",
    val hubSearch: String = "",
    val discoverFilter: String = "All",
    val inboxMode: String = "Messages",
    val composerOpen: Boolean = false,
    val vibeComposerOpen: Boolean = false,
    val hubComposerOpen: Boolean = false,
    val uploadingMedia: Boolean = false,
    val telegramConfigured: Boolean = false,
    val testingTelegram: Boolean = false,
    val mediaUrls: Map<String, String> = emptyMap(),
    val safetyTarget: SafetyTarget? = null,
    val toastMessage: String? = null,
    val postLimit: Long = 25,
    val hubLimit: Long = 50,
    val googleEmailMatchedCampus: Boolean = false,
    val onboardingCampusId: String = "northstar",
    val onboardingCampus: String = SeedData.INITIAL_PROFILE.campus,
    val onboardingEmail: String = "maya@northstar.edu",
    val onboardingName: String = SeedData.INITIAL_PROFILE.name,
    val onboardingPseudonym: String = SeedData.INITIAL_PROFILE.pseudonym,
    val onboardingYear: String = SeedData.INITIAL_PROFILE.year,
    val onboardingMajor: String = SeedData.INITIAL_PROFILE.major,
    val onboardingBio: String = SeedData.INITIAL_PROFILE.bio,
    val onboardingLookingFor: String = SeedData.INITIAL_PROFILE.lookingFor,
    val onboardingAvatarTone: String = AvatarTone.VIOLET.key,
    val onboardingInterests: Set<String> = setOf("Dev / Tech", "Music", "Design"),
) {
    val blockedIds: Set<String> get() = blocks.map { it.id }.toSet()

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
            !blockedIds.contains(post.authorId) && !hiddenByReportsIds.contains(post.id)
        }

    val discoverableStudents: List<StudentProfile>
        get() = campusProfiles.filter { it.id != currentUserId && it.id !in blockedIds }

    val pendingRequestCount: Int
        get() = conversations.count { convo ->
            !convo.accepted && !isConversationBlocked(convo)
        }

    fun isPostVoted(post: VibePost): Boolean =
        (currentUserId.isNotBlank() && currentUserId in post.upvotedBy) || post.id in votedPostIds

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
}

private data class TransientState(
    val checkingCampus: Boolean = false,
    val seedError: String? = null,
    val feedFilter: String = "For you",
    val hubCategory: String = "All",
    val hubSearch: String = "",
    val discoverFilter: String = "All",
    val inboxMode: String = "Messages",
    val composerOpen: Boolean = false,
    val vibeComposerOpen: Boolean = false,
    val hubComposerOpen: Boolean = false,
    val uploadingMedia: Boolean = false,
    val testingTelegram: Boolean = false,
    val mediaUrls: Map<String, String> = emptyMap(),
    val safetyTarget: SafetyTarget? = null,
    val toastMessage: String? = null,
    val postLimit: Long = 25,
    val hubLimit: Long = 50,
    val conversationLimit: Long = 50,
    val googleEmailMatchedCampus: Boolean = false,
    val onboardingCampusId: String = "northstar",
    val onboardingCampus: String = SeedData.INITIAL_PROFILE.campus,
    val onboardingEmail: String = "maya@northstar.edu",
    val onboardingName: String = SeedData.INITIAL_PROFILE.name,
    val onboardingPseudonym: String = SeedData.INITIAL_PROFILE.pseudonym,
    val onboardingYear: String = SeedData.INITIAL_PROFILE.year,
    val onboardingMajor: String = SeedData.INITIAL_PROFILE.major,
    val onboardingBio: String = SeedData.INITIAL_PROFILE.bio,
    val onboardingLookingFor: String = SeedData.INITIAL_PROFILE.lookingFor,
    val onboardingAvatarTone: String = AvatarTone.VIOLET.key,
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

    private val isInitialEmailCampusFormat = initialEmail != null && Regex(
        "^[^\\s@]+@([^\\s@]+\\.(edu|ac\\.in)|coet\\.in)$",
        RegexOption.IGNORE_CASE
    ).matches(initialEmail.trim())

    private val matchedInitialCampus = SeedData.CAMPUSES.firstOrNull { c ->
        initialEmail?.trim()?.endsWith("@${c.domain}", ignoreCase = true) == true
    }

    private val transient = MutableStateFlow(
        TransientState(
            onboardingCampusId = matchedInitialCampus?.id ?: "northstar",
            onboardingCampus = matchedInitialCampus?.name ?: SeedData.INITIAL_PROFILE.campus,
            onboardingName = initialDisplayName?.trim()?.take(80)?.ifBlank { null } ?: SeedData.INITIAL_PROFILE.name,
            onboardingEmail = initialEmail?.trim()?.take(160)?.ifBlank { null } ?: "maya@northstar.edu",
            googleEmailMatchedCampus = isInitialEmailCampusFormat,
        )
    )
    private var lastToastTime = 0L
    private val resolvingFileIds = mutableSetOf<String>()

    private val seenMessageIds = mutableSetOf<String>()
    private val seenCommentIds = mutableSetOf<String>()
    private var initialConversationsLoaded = false
    private var initialPostsLoaded = false

    init {
        seedWorkspaceIfNeeded()
    }

    fun seedWorkspaceIfNeeded() {
        viewModelScope.launch {
            transient.update { it.copy(seedError = null) }
            val result = repository.ensureWorkspaceAndCampusSeeded(currentUserId, initialDisplayName, initialEmail)
            result.onSuccess { resolvedCampusId ->
                val campus = SeedData.campusById(resolvedCampusId)
                transient.update { tr ->
                    tr.copy(
                        onboardingCampusId = campus.id,
                        onboardingCampus = campus.name,
                    )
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

    private val activeCampusIdFlow: Flow<String> = combine(
        appStateFlow,
        transient.map { it.onboardingCampusId }.distinctUntilChanged(),
    ) { appState, onboardingCampusId ->
        val persisted = (appState as? UiState.Success)?.data
        if (persisted != null && persisted.finishedOnboarding) {
            persisted.campusId.ifBlank { "northstar" }
        } else {
            onboardingCampusId.ifBlank { persisted?.campusId ?: "northstar" }
        }
    }.distinctUntilChanged()

    private val campusBundleFlow: Flow<CampusBundle> = combine(
        activeCampusIdFlow,
        transient.map { it.postLimit }.distinctUntilChanged(),
        transient.map { it.hubLimit }.distinctUntilChanged(),
    ) { campusId, postLimit, hubLimit ->
        Triple(campusId, postLimit, hubLimit)
    }.flatMapLatest { (campusId, postLimit, hubLimit) ->
        combine(
            repository.observeCampusProfiles(campusId).asSafeUiState("profiles"),
            repository.observePosts(campusId, postLimit).asSafeUiState("posts"),
            repository.observeVibes(campusId).asSafeUiState("vibes"),
            repository.observeHubs(campusId, hubLimit).asSafeUiState("hubs"),
            repository.observeReports(campusId).asSafeUiState("reports"),
        ) { profiles, posts, vibes, hubs, reports ->
            CampusBundle(campusId, profiles, posts, vibes, hubs, reports)
        }
    }

    private val personalBundleFlow = combine(
        appStateFlow,
        conversationsFlow,
        blocksFlow,
    ) { appState, conversations, blocks ->
        PersonalBundle(appState, conversations, blocks)
    }

    private fun checkNotificationDeltas(conversations: List<Conversation>, posts: List<VibePost>) {
        val ctx = appContext ?: return

        if (!initialConversationsLoaded) {
            conversations.forEach { c -> c.messages.forEach { seenMessageIds.add(it.id) } }
            initialConversationsLoaded = true
        } else {
            conversations.forEach { convo ->
                if (convo.accepted) {
                    convo.messages.forEach { msg ->
                        if (msg.senderId.isNotBlank() && msg.senderId != currentUserId && seenMessageIds.add(msg.id)) {
                            VibeNotificationHelper.notifyNewMessage(
                                context = ctx,
                                conversationId = convo.id,
                                senderName = convo.visibleDisplayName(currentUserId),
                                messageText = msg.text
                            )
                        }
                    }
                } else if (currentUserId in convo.unreadByUids && seenMessageIds.add("req_${convo.id}")) {
                    VibeNotificationHelper.notifyNewRequest(
                        context = ctx,
                        conversationId = convo.id,
                        senderAlias = convo.alias.ifBlank { "Campus student" },
                        contextText = convo.context.ifBlank { "Wants to connect" }
                    )
                }
            }
        }

        val myPosts = posts.filter { it.userId == currentUserId || it.authorId == currentUserId }
        if (!initialPostsLoaded) {
            myPosts.forEach { p -> p.comments.forEach { seenCommentIds.add(it.id) } }
            initialPostsLoaded = true
        } else {
            myPosts.forEach { post ->
                post.comments.forEach { comment ->
                    if (comment.authorId.isNotBlank() && comment.authorId != currentUserId && seenCommentIds.add(comment.id)) {
                        VibeNotificationHelper.notifyPostReply(
                            context = ctx,
                            postId = post.id,
                            replyAuthor = comment.author.ifBlank { "Student" },
                            replyText = comment.body
                        )
                    }
                }
            }
        }
    }

    val uiState: StateFlow<VibeUiState> = combine(
        personalBundleFlow,
        campusBundleFlow,
        transient,
    ) { personal, campus, tr ->
        val workspaceState = personal.appState
        val persisted = (workspaceState as? UiState.Success)?.data
        val profiles = (campus.profiles as? UiState.Success)?.data ?: emptyList()
        val posts = (campus.posts as? UiState.Success)?.data ?: emptyList()
        val vibes = (campus.vibes as? UiState.Success)?.data ?: emptyList()
        val hubs = (campus.hubs as? UiState.Success)?.data ?: emptyList()
        val reports = (campus.reports as? UiState.Success)?.data ?: emptyList()
        val conversations = (personal.conversations as? UiState.Success)?.data ?: emptyList()
        val blocks = (personal.blocks as? UiState.Success)?.data ?: emptyList()

        checkNotificationDeltas(conversations, posts)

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
            campusId = campus.campusId,
            finishedOnboarding = persisted?.finishedOnboarding ?: false,
            campusVerified = persisted?.campusVerified ?: tr.googleEmailMatchedCampus,
            checkingCampus = tr.checkingCampus,
            bannerDismissed = persisted?.bannerDismissed ?: false,
            profile = persisted?.profile ?: SeedData.INITIAL_PROFILE.copy(id = currentUserId),
            campusProfiles = profiles,
            posts = posts,
            vibes = vibes,
            hubs = hubs,
            votedPostIds = persisted?.votedPostIds ?: emptySet(),
            joinedHubIds = persisted?.joinedHubIds ?: setOf("tech", "music"),
            conversations = conversations,
            reports = reports,
            blocks = blocks,
            feedFilter = tr.feedFilter,
            hubCategory = tr.hubCategory,
            hubSearch = tr.hubSearch,
            discoverFilter = tr.discoverFilter,
            inboxMode = tr.inboxMode,
            composerOpen = tr.composerOpen,
            vibeComposerOpen = tr.vibeComposerOpen,
            hubComposerOpen = tr.hubComposerOpen,
            uploadingMedia = tr.uploadingMedia,
            telegramConfigured = telegramStorage.isConfigured(),
            testingTelegram = tr.testingTelegram,
            mediaUrls = tr.mediaUrls,
            safetyTarget = tr.safetyTarget,
            toastMessage = tr.toastMessage,
            postLimit = tr.postLimit,
            hubLimit = tr.hubLimit,
            googleEmailMatchedCampus = tr.googleEmailMatchedCampus,
            onboardingCampusId = tr.onboardingCampusId,
            onboardingCampus = tr.onboardingCampus,
            onboardingEmail = tr.onboardingEmail,
            onboardingName = tr.onboardingName,
            onboardingPseudonym = tr.onboardingPseudonym,
            onboardingYear = tr.onboardingYear,
            onboardingMajor = tr.onboardingMajor,
            onboardingBio = tr.onboardingBio,
            onboardingLookingFor = tr.onboardingLookingFor,
            onboardingAvatarTone = tr.onboardingAvatarTone,
            onboardingInterests = tr.onboardingInterests,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VibeUiState(currentUserId = currentUserId)
    )

    fun notify(message: String) {
        val stamp = System.currentTimeMillis()
        lastToastTime = stamp
        transient.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2500)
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
                    notify(error.localizedMessage ?: "Failed to sync change to Firestore.")
                }
        }
    }

    fun dismissBanner() {
        launchWrite {
            repository.updateWorkspace(currentUserId, mapOf("bannerDismissed" to true))
        }
    }

    // --- Onboarding ---

    fun setOnboardingEmail(email: String) {
        transient.update { it.copy(onboardingEmail = email) }
        if (uiState.value.campusVerified) {
            launchWrite {
                repository.updateWorkspace(currentUserId, mapOf("campusVerified" to false))
            }
        }
    }

    fun selectCampus(campusId: String) {
        val campus = SeedData.campusById(campusId)
        val currentEmail = transient.value.onboardingEmail.trim()
        val isSampleEmail = currentEmail == "maya@northstar.edu" ||
            SeedData.CAMPUSES.any { currentEmail.equals("maya@${it.domain}", ignoreCase = true) }
        val nextEmail = if (isSampleEmail) "maya@${campus.domain}" else currentEmail

        transient.update {
            it.copy(
                onboardingCampusId = campus.id,
                onboardingCampus = campus.name,
                onboardingEmail = nextEmail
            )
        }
        viewModelScope.launch {
            repository.ensureCampusSeeded(currentUserId, campus.id)
            val updates = mutableMapOf<String, Any>("campusId" to campus.id)
            if (uiState.value.campusVerified) {
                updates["campusVerified"] = false
            }
            repository.updateWorkspace(currentUserId, updates)
        }
    }

    fun cycleDemoCampus() {
        val campuses = SeedData.CAMPUSES
        val currentId = transient.value.onboardingCampusId
        val idx = campuses.indexOfFirst { it.id == currentId }
        val next = campuses[(idx + 1) % campuses.size]
        selectCampus(next.id)
    }

    fun setOnboardingName(name: String) = transient.update { it.copy(onboardingName = name) }
    fun setOnboardingPseudonym(p: String) = transient.update { it.copy(onboardingPseudonym = p) }
    fun shuffleOnboardingPseudonym() {
        val current = transient.value.onboardingPseudonym
        val options = SeedData.PSEUDONYM_POOL.filter { it != current }
        val next = options.randomOrNull() ?: SeedData.PSEUDONYM_POOL.first()
        transient.update { it.copy(onboardingPseudonym = next) }
    }
    fun setOnboardingYear(year: String) = transient.update { it.copy(onboardingYear = year) }
    fun setOnboardingMajor(major: String) = transient.update { it.copy(onboardingMajor = major) }
    fun setOnboardingBio(bio: String) = transient.update { it.copy(onboardingBio = bio) }
    fun setOnboardingLookingFor(lookingFor: String) = transient.update { it.copy(onboardingLookingFor = lookingFor) }
    fun setOnboardingAvatarTone(tone: String) = transient.update { it.copy(onboardingAvatarTone = tone) }

    fun toggleOnboardingInterest(interest: String) {
        transient.update { state ->
            val updated = if (interest in state.onboardingInterests) {
                state.onboardingInterests - interest
            } else {
                state.onboardingInterests + interest
            }
            state.copy(onboardingInterests = updated)
        }
    }

    fun verifyDemoCampus() {
        val email = transient.value.onboardingEmail.trim()
        val valid = Regex("^[^\\s@]+@([^\\s@]+\\.(edu|ac\\.in)|coet\\.in)$", RegexOption.IGNORE_CASE).matches(email)
        if (!valid) {
            notify("Use a .edu, .ac.in, or @coet.in campus email address.")
            return
        }
        transient.update { it.copy(checkingCampus = true) }
        viewModelScope.launch {
            delay(300)
            transient.update { it.copy(checkingCampus = false) }
            repository.updateWorkspace(currentUserId, mapOf("campusVerified" to true))
                .onSuccess { notify("Campus domain verified.") }
                .onFailure { notify(it.localizedMessage ?: "Failed to save verification.") }
        }
    }

    fun completeOnboarding() {
        val state = uiState.value
        if (!state.campusVerified || state.onboardingInterests.size < 3) return
        val campus = SeedData.campusById(state.onboardingCampusId)
        val cleanName = state.onboardingName.trim().ifBlank { SeedData.INITIAL_PROFILE.name }.take(80)
        val initials = cleanName.split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "MR" }
        val handle = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), ".").trim('.').take(60)
        val updatedProfile = state.profile.copy(
            id = currentUserId,
            name = cleanName,
            pseudonym = state.onboardingPseudonym.trim().ifBlank { "Quiet Comet" }.take(60),
            initials = initials,
            handle = handle.ifBlank { "student" },
            campus = campus.name,
            campusId = campus.id,
            email = state.onboardingEmail.trim().take(160),
            year = state.onboardingYear.take(40),
            major = state.onboardingMajor.trim().ifBlank { "Computer Science" }.take(80),
            bio = state.onboardingBio.trim().take(300),
            lookingFor = state.onboardingLookingFor.trim().ifBlank { "Study partners & campus friends" }.take(200),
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
                    "finishedOnboarding" to true,
                    "profile" to updatedProfile.toMap()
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
                campusVerified = true,
            ).onSuccess {
                notify("Welcome live to ${campus.name}.")
            }.onFailure {
                notify(it.localizedMessage ?: "Saved locally, but could not publish campus card.")
            }
        }
    }

    fun resetToOnboarding() {
        launchWrite("Returned to campus setup.") {
            repository.updateWorkspace(currentUserId, mapOf("finishedOnboarding" to false))
        }
    }

    // --- Pulse & Vibes ---

    fun setFeedFilter(filter: String) = transient.update { it.copy(feedFilter = filter) }
    fun setComposerOpen(open: Boolean) {
        transient.update { it.copy(composerOpen = open) }
    }
    fun setVibeComposerOpen(open: Boolean) = transient.update { it.copy(vibeComposerOpen = open) }
    fun setHubComposerOpen(open: Boolean) = transient.update { it.copy(hubComposerOpen = open) }

    fun ensureTelegramMediaUrl(fileId: String?) {
        val cleanId = fileId?.takeIf { it.isNotBlank() } ?: return
        if (transient.value.mediaUrls.containsKey(cleanId)) return
        if (!telegramStorage.isConfigured()) return
        synchronized(resolvingFileIds) {
            if (!resolvingFileIds.add(cleanId)) return
        }
        viewModelScope.launch {
            try {
                telegramStorage.resolveFileUrl(cleanId).onSuccess { url ->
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

    fun loadMorePosts() {
        transient.update { it.copy(postLimit = it.postLimit + 25) }
    }

    fun loadMoreHubs() {
        transient.update { it.copy(hubLimit = it.hubLimit + 25) }
    }

    fun loadMoreConversations() {
        transient.update { it.copy(conversationLimit = it.conversationLimit + 25) }
    }

    fun testTelegramConnection() {
        if (!telegramStorage.isConfigured()) {
            notify("Telegram secrets are not configured in AI Studio Secrets.")
            return
        }
        notify("Testing Telegram Bot connection…")
        transient.update { it.copy(testingTelegram = true) }
        viewModelScope.launch {
            val result = telegramStorage.verifyConnection()
            transient.update { it.copy(testingTelegram = false) }
            result.onSuccess { msg ->
                notify(msg)
            }.onFailure { err ->
                notify(err.localizedMessage ?: "Telegram connection test failed.")
            }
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

    fun publishPost(
        body: String,
        tag: String,
        anonymous: Boolean,
        hubId: String? = null,
    ) {
        publishPost(
            context = null,
            body = body,
            tag = tag,
            anonymous = anonymous,
            customMediaUri = null,
            hubId = hubId,
        )
    }

    fun publishPost(
        context: Context?,
        body: String,
        tag: String,
        anonymous: Boolean,
        customMediaUri: Uri? = null,
        hubId: String? = null,
    ) {
        val clean = body.trim().take(1000)
        if (clean.isBlank()) return
        val state = uiState.value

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
                        notify(uploadResult.exceptionOrNull()?.localizedMessage ?: "Telegram media upload failed.")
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
            val newPost = VibePost(
                id = postId,
                userId = currentUserId,
                campusId = state.campusId,
                authorId = if (anonymous) "anon-$postId" else currentUserId,
                author = if (anonymous) "Anonymous student" else state.profile.name,
                initials = if (anonymous) "?" else state.profile.initials,
                handle = if (anonymous) "masked" else state.profile.handle,
                avatarTone = if (anonymous) AvatarTone.DEEP.key else state.profile.avatarTone,
                time = "just now",
                body = clean,
                tag = tag.take(60),
                hubIds = listOfNotNull(hubId),
                upvotes = 0L,
                upvotedBy = emptyList(),
                comments = emptyList(),
                anonymous = anonymous,
                alias = if (anonymous) state.profile.pseudonym.ifBlank { "Anonymous Comet" } else null,
                customMediaUri = fallbackLocalUri,
                telegramFileId = uploadedFileId,
                telegramThumbFileId = uploadedThumbId,
                telegramMessageId = uploadedMessageId,
                mediaType = resolvedMediaType,
                createdAtMillis = now,
            )

            repository.createPost(state.campusId, newPost)
                .onSuccess {
                    transient.update { it.copy(composerOpen = false, feedFilter = "For you") }
                    val successMsg = when {
                        uploadedFileId != null -> "Shared live with Telegram media!"
                        fallbackLocalUri != null -> "Posted with local preview (configure Telegram Secrets for live media)."
                        else -> "Post shared live to ${state.profile.campus}."
                    }
                    notify(successMsg)
                }
                .onFailure {
                    notify(it.localizedMessage ?: "Could not publish post.")
                }
        }
    }

    fun createVibe(title: String, description: String, category: String, hours: Int) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isBlank()) return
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

    fun addComment(postId: String, body: String, anonymous: Boolean, replyToCommentId: String?) {
        val clean = body.trim().take(500)
        if (clean.isBlank()) return
        val state = uiState.value
        val post = state.posts.firstOrNull { it.id == postId } ?: return
        if (post.comments.size >= 100 && replyToCommentId == null) {
            notify("Comment thread reached the 100 comment limit.")
            return
        }
        val now = System.currentTimeMillis()
        val comment = PostComment(
            id = "c-$now",
            authorId = if (anonymous) "anon-comment-$now" else currentUserId,
            author = if (anonymous) "Anonymous student" else state.profile.name,
            initials = if (anonymous) "?" else state.profile.initials,
            avatarTone = if (anonymous) AvatarTone.DEEP.key else state.profile.avatarTone,
            body = clean,
            time = "now",
            anonymous = anonymous,
            alias = if (anonymous) state.profile.pseudonym.ifBlank { "Night Owl" } else null,
        )
        val updatedComments = if (replyToCommentId == null) {
            post.comments + comment
        } else {
            post.comments.map { parent ->
                if (parent.id == replyToCommentId) {
                    parent.copy(replies = parent.replies + comment.copy(id = "r-$now"))
                } else {
                    parent
                }
            }
        }
        launchWrite(if (replyToCommentId != null) "Reply added to thread." else "Comment added.") {
            repository.updatePostComments(state.campusId, post.id, updatedComments)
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

    // --- Discover ---

    fun setDiscoverFilter(filter: String) = transient.update { it.copy(discoverFilter = filter) }

    fun requestDiscoveryConnection(student: StudentProfile): String? {
        return startOrOpenConversation(
            person = student,
            context = "Connected through Discover · ${student.major}",
            anonymous = true,
            alias = student.pseudonym,
            accepted = false,
            notifyMessage = "Stage 1 connection request sent to ${student.pseudonym}."
        )
    }

    // --- Inbox & Progressive Identity Reveal ---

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
        val rawTargetId = person?.id ?: (if (anonymous) anonymousTargetId ?: "anon-${state.conversations.size + 1}" else "anon")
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

        // Determine if target is a real Firebase user or a seeded campus neighbor
        val matchedCampusDoc = state.campusProfiles.firstOrNull { it.id == rawTargetId }
        val isRealLivePeer = matchedCampusDoc != null && !matchedCampusDoc.id.startsWith("${state.campusId}_") && SeedData.STUDENTS.none { it.id == matchedCampusDoc.id }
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
        if (!post.anonymous && post.authorId == currentUserId) {
            notify("That’s your own post.")
            return null
        }
        val person = if (post.anonymous) null else resolveAuthorProfile(post.authorId)
        val snippet = post.body.take(56) + if (post.body.length > 56) "…" else ""
        return startOrOpenConversation(
            person = person,
            context = "About: “$snippet”",
            anonymous = post.anonymous,
            alias = post.alias,
            anonymousTargetId = if (post.anonymous) post.authorId else null,
            accepted = false,
        )
    }

    fun startCommentConversation(comment: PostComment, post: VibePost): String? {
        if (!comment.anonymous && comment.authorId == currentUserId) {
            notify("That’s your own comment; try replying instead.")
            return null
        }
        val person = if (comment.anonymous) null else (
            resolveAuthorProfile(comment.authorId)
                ?: uiState.value.campusProfiles.firstOrNull { it.name == comment.author }
                ?: SeedData.STUDENTS.firstOrNull { it.name == comment.author }
            )
        if (!comment.anonymous && person == null) {
            notify("Could not find a campus profile for this comment.")
            return null
        }
        val snippet = comment.body.trim().replace(Regex("\\s+"), " ").take(46)
        return startOrOpenConversation(
            person = person,
            context = "Comment on ${post.tag}: “$snippet”",
            anonymous = comment.anonymous,
            alias = comment.alias,
            anonymousTargetId = if (comment.anonymous) "anon-comment-${comment.id}" else null,
            accepted = false,
        )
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
            repository.addBlock(
                currentUserId,
                BlockedItem(id = convo.id, userId = currentUserId, kind = "thread", label = convo.alias.take(120))
            ).onSuccess {
                notify("Request declined and hidden.")
            }.onFailure {
                notify(it.localizedMessage ?: "Could not decline request.")
            }
        }
    }

    fun sendMessage(conversationId: String, text: String) {
        val body = text.trim().take(300)
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        if (body.isBlank() || !convo.accepted) return
        if (convo.messages.size >= 300) {
            notify("Conversation reached the 300-message cap.")
            return
        }
        val now = System.currentTimeMillis()
        val newMsg = ChatMessage(
            id = "m-$now",
            senderId = currentUserId,
            text = body,
            mine = true,
            time = "now"
        )
        val updatedMessages = (convo.messages + newMsg).map { it.toMap() }
        val recipientUids = convo.memberUids.filter { it != currentUserId }
        val nextStage = if (convo.messages.size + 1 >= 20 && convo.stageLevel < 3L) 3L else convo.stageLevel
        launchWrite {
            repository.updateConversation(
                convo.id,
                mapOf(
                    "preview" to body,
                    "time" to "now",
                    "unread" to false,
                    "unreadByUids" to recipientUids,
                    "messages" to updatedMessages,
                    "stageLevel" to nextStage,
                    "updatedOrder" to now
                )
            )
        }
    }

    fun optInReveal(conversationId: String, simulateMutualConsent: Boolean = false) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        val nextOptInUids = (convo.optInUids + currentUserId).distinct().take(2)
        val otherOptedIn = if (convo.seededPeer) {
            simulateMutualConsent || convo.otherOptIn
        } else {
            convo.memberUids.any { it != currentUserId && it in nextOptInUids }
        }
        val nextStage = when {
            otherOptedIn && convo.stageLevel >= 2L -> 3L
            otherOptedIn -> 2L
            convo.stageLevel == 1L && convo.eligibleForStage2(currentUserId) -> 2L
            else -> convo.stageLevel
        }
        val msg = if (nextStage > convo.stageLevel) {
            "Mutual consent confirmed — moved to Stage $nextStage."
        } else {
            "Your opt-in is saved. Waiting for mutual consent."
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
        val pingMsg = ChatMessage(
            id = "ping-$now",
            senderId = currentUserId,
            text = "Sent a campus meetup invitation (no location shared).",
            mine = true,
            time = "now",
            kind = "meetup_ping"
        )
        val updatedMessages = (convo.messages + pingMsg).takeLast(300).map { it.toMap() }
        val recipientUids = convo.memberUids.filter { it != currentUserId }
        launchWrite("Meetup invitation sent. No location was shared.") {
            repository.updateConversation(
                convo.id,
                mapOf(
                    "preview" to "Meetup invitation sent",
                    "time" to "now",
                    "unreadByUids" to recipientUids,
                    "messages" to updatedMessages,
                    "updatedOrder" to now
                )
            )
        }
    }

    fun endConversation(conversationId: String) {
        val convo = uiState.value.conversations.firstOrNull { it.id == conversationId } ?: return
        val earlyClose = convo.messages.size < 3
        val msg = if (earlyClose) {
            "Conversation ended (<3 messages; early-close trust note logged)."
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

    // --- Safety, Reports & Blocks ---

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
                    notify("Report added to the campus moderation queue.")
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
    ) {
        if (interests.size < 3) {
            notify("Choose at least 3 interests.")
            return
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
    }

    private data class PersonalBundle(
        val appState: UiState<PersistedAppState?>,
        val conversations: UiState<List<Conversation>>,
        val blocks: UiState<List<BlockedItem>>,
    )

    private data class CampusBundle(
        val campusId: String,
        val profiles: UiState<List<StudentProfile>>,
        val posts: UiState<List<VibePost>>,
        val vibes: UiState<List<CampusVibe>>,
        val hubs: UiState<List<Hub>>,
        val reports: UiState<List<SafetyReport>>,
    )
}
