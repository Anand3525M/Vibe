package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AvatarTone
import com.example.data.SeedData
import com.example.ui.SafetyTarget
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.auth.signOut
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton

private enum class MeSubPage { Profile, Safety, Moderation, Blocks }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
    viewedStudentId: String?,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isOwnProfile = viewedStudentId == null || viewedStudentId == state.profile.id || viewedStudentId == state.currentUserId
    val displayedProfile = if (isOwnProfile) {
        state.profile
    } else {
        state.discoverableStudents.firstOrNull { it.id == viewedStudentId }
            ?: state.campusProfiles.firstOrNull { it.id == viewedStudentId }
            ?: SeedData.STUDENTS.firstOrNull { it.id == viewedStudentId }
            ?: state.profile
    }

    var page by remember(viewedStudentId) { mutableStateOf(MeSubPage.Profile) }
    var editing by remember { mutableStateOf(false) }
    var ageConfirmDialogOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = page != MeSubPage.Profile || editing) {
        editing = false
        page = MeSubPage.Profile
    }

    var nameDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.name) }
    var pseudonymDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.pseudonym) }
    var majorDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.major) }
    var yearDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.year) }
    var bioDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.bio) }
    var lookingForDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.lookingFor) }
    var intentDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.intent) }
    var handleDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.handle) }
    var toneDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.avatarTone) }
    var interestsDraft by remember(displayedProfile.id, editing) { mutableStateOf(displayedProfile.interests.toSet()) }

    val studentPosts = remember(state.visiblePosts, displayedProfile.id, displayedProfile.handle, isOwnProfile) {
        state.visiblePosts.filter { post ->
            if (post.anonymous) {
                false
            } else if (isOwnProfile) {
                !SeedData.isStarterSeededPostId(post.id) && post.authorId == displayedProfile.id
            } else {
                val starterAuthor = SeedData.resolveSeededAuthor(post)
                (starterAuthor?.id ?: post.authorId) == displayedProfile.id ||
                    (SeedData.isStarterSeededPostId(post.id) && post.handle.equals(displayedProfile.handle, ignoreCase = true))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                if (isOwnProfile) {
                    ScreenHeader(
                        title = when (page) {
                            MeSubPage.Profile -> stringResource(R.string.me_title)
                            MeSubPage.Safety -> "Privacy & safety"
                            MeSubPage.Moderation -> "Moderation queue"
                            MeSubPage.Blocks -> "Blocked items"
                        },
                        eyebrow = stringResource(R.string.me_eyebrow),
                        subtitle = if (page == MeSubPage.Profile) stringResource(R.string.me_subtitle) else null,
                        action = {
                            if (page == MeSubPage.Profile && !editing) {
                                VibeIconButton(
                                    icon = Icons.Outlined.Edit,
                                    contentDescription = "Edit profile",
                                    accent = true,
                                    onClick = { editing = true },
                                    modifier = Modifier.testTag("edit_profile_button")
                                )
                            } else {
                                VibeIconButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    onClick = {
                                        editing = false
                                        page = MeSubPage.Profile
                                    }
                                )
                            }
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VibeIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayedProfile.name, style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                            Text("@${displayedProfile.handle}", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (page == MeSubPage.Profile && !editing) {
                item(key = "profile_card") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                VibeAvatar(
                                    initials = displayedProfile.initials,
                                    size = 64.dp,
                                    toneKey = displayedProfile.avatarTone
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = displayedProfile.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "@${displayedProfile.handle} · ${displayedProfile.campus}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = scheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = scheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (state.campusVerified) {
                                            "Verified campus · ${displayedProfile.cityCluster} cluster · ${displayedProfile.pseudonym}"
                                        } else {
                                            "${displayedProfile.cityCluster} cluster · ${displayedProfile.pseudonym}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onPrimaryContainer
                                    )
                                }
                            }

                            Text(
                                text = "${displayedProfile.year} · ${displayedProfile.major}",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )

                            if (displayedProfile.lookingFor.isNotBlank()) {
                                Text(
                                    text = "Looking for: ${displayedProfile.lookingFor}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.primary
                                )
                            }

                            if (displayedProfile.bio.isNotBlank()) {
                                Text(
                                    text = displayedProfile.bio,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurface
                                )
                            }

                            Text(
                                text = if (isOwnProfile) "Your interests" else "Interests",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                displayedProfile.interests.forEach { interest ->
                                    VibeChip(label = interest)
                                }
                            }

                            if (isOwnProfile) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(scheme.surfaceContainerLow)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Profile edits sync live across your campus card. Your email stays strictly private.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                VibeButton(
                                    label = "Say hi",
                                    onClick = {
                                        val chatId = viewModel.startOrOpenConversation(
                                            person = displayedProfile,
                                            context = "From ${displayedProfile.name}'s profile",
                                            accepted = false
                                        )
                                        if (chatId != null) onOpenConversation(chatId)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (isOwnProfile) {
                    item(key = "controls") {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeading(title = "Safety & controls", detail = "Privacy disclosures, moderation queue, and blocks")
                                VibeButton(
                                    label = "Privacy & safety",
                                    icon = Icons.Outlined.Shield,
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { page = MeSubPage.Safety },
                                    modifier = Modifier.fillMaxWidth().testTag("me_safety_button")
                                )
                                VibeButton(
                                    label = "Moderation queue (${state.reports.size})",
                                    icon = Icons.Outlined.VerifiedUser,
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { page = MeSubPage.Moderation },
                                    modifier = Modifier.fillMaxWidth().testTag("me_moderation_button")
                                )
                                VibeButton(
                                    label = "Blocked users & threads (${state.blocks.size})",
                                    icon = Icons.Outlined.Block,
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { page = MeSubPage.Blocks },
                                    modifier = Modifier.fillMaxWidth().testTag("me_blocks_button")
                                )
                                VibeButton(
                                    label = if (state.testingTelegram) "Checking media relay…" else "Check cloud media backup",
                                    icon = Icons.Outlined.PermMedia,
                                    variant = VibeButtonVariant.Tonal,
                                    enabled = !state.testingTelegram,
                                    onClick = { viewModel.testTelegramConnection() },
                                    modifier = Modifier.fillMaxWidth().testTag("me_test_telegram_button")
                                )
                                VibeButton(
                                    label = "Edit campus onboarding",
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { viewModel.resetToOnboarding() },
                                    modifier = Modifier.fillMaxWidth().testTag("me_onboarding_button")
                                )
                                val context = LocalContext.current
                                val scope = rememberCoroutineScope()
                                val credentialManager = remember(context) { CredentialManager.create(context) }
                                VibeButton(
                                    label = "Sign out of Google",
                                    icon = Icons.AutoMirrored.Rounded.Logout,
                                    variant = VibeButtonVariant.Error,
                                    onClick = { signOut(credentialManager, scope) },
                                    modifier = Modifier.fillMaxWidth().testTag("me_signout_button")
                                )
                            }
                        }
                    }
                }

                item(key = "around_campus_heading") {
                    SectionHeading(
                        title = "Around campus",
                        detail = if (isOwnProfile) "Posts shared with your profile" else "Posts by ${displayedProfile.firstName}",
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                if (studentPosts.isEmpty()) {
                    item(key = "no_student_posts") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text(
                                text = "No public posts from this profile yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(studentPosts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            voted = state.isPostVoted(post),
                            shouldBlur = state.shouldShowBlurred(post),
                            mediaUrls = state.mediaUrls,
                            onEnsureMediaUrl = { viewModel.ensureTelegramMediaUrl(it) },
                            onRefreshMediaUrl = { viewModel.refreshTelegramMediaUrl(it) },
                            onReveal = { viewModel.revealPostForSession(post.id) },
                            onHideSensitive = { viewModel.hidePostForSession(post.id) },
                            onVote = { viewModel.toggleVote(post.id) },
                            onOpen = { onOpenPost(post.id) },
                            onProfile = {},
                            onMessage = {
                                val chatId = viewModel.startPostConversation(post)
                                if (chatId != null) onOpenConversation(chatId)
                            },
                            onSafety = {
                                viewModel.openSafety(
                                    SafetyTarget(
                                        kind = "post",
                                        entityId = post.id,
                                        displayName = post.author,
                                        preview = post.body
                                    )
                                )
                            }
                        )
                    }
                }
            } else if (page == MeSubPage.Profile && editing) {
                item(key = "edit_profile") {
                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outline,
                        focusedTextColor = scheme.onSurface,
                        unfocusedTextColor = scheme.onSurface,
                    )
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Display name", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, singleLine = true, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                            Text("Masked pseudonym", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            OutlinedTextField(value = pseudonymDraft, onValueChange = { pseudonymDraft = it }, singleLine = true, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                            Text("Public handle", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            OutlinedTextField(value = handleDraft, onValueChange = { handleDraft = it }, singleLine = true, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                            Text("Major", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            OutlinedTextField(value = majorDraft, onValueChange = { majorDraft = it }, singleLine = true, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                            Text("Year", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SeedData.YEARS.forEach { yr ->
                                    VibeChip(label = yr, selected = yearDraft == yr, onClick = { yearDraft = yr })
                                }
                            }

                            Text("What are you looking for?", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            OutlinedTextField(value = lookingForDraft, onValueChange = { lookingForDraft = it.take(160) }, singleLine = true, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                            Text("Bio", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            OutlinedTextField(value = bioDraft, onValueChange = { bioDraft = it.take(240) }, minLines = 3, shape = RoundedCornerShape(20.dp), colors = fieldColors, modifier = Modifier.fillMaxWidth())

                            Text("Avatar tone", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AvatarTone.entries.forEach { tone ->
                                    VibeChip(label = tone.label, selected = toneDraft == tone.key, onClick = { toneDraft = tone.key })
                                }
                            }

                            Text("Looking for intent", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SeedData.INTENT_OPTIONS.filter { it != "All" }.forEach { opt ->
                                    VibeChip(label = opt, selected = intentDraft == opt, onClick = { intentDraft = opt })
                                }
                            }

                            Text("Choose at least 3 interests (${interestsDraft.size})", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SeedData.INTEREST_OPTIONS.forEach { item ->
                                    VibeChip(
                                        label = item,
                                        selected = item in interestsDraft,
                                        onClick = {
                                            interestsDraft = if (item in interestsDraft) interestsDraft - item else interestsDraft + item
                                        }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VibeButton(
                                    label = "Cancel",
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { editing = false },
                                    modifier = Modifier.weight(1f)
                                )
                                VibeButton(
                                    label = "Save profile",
                                    icon = Icons.Rounded.Check,
                                    onClick = {
                                        val saved = viewModel.saveProfile(
                                            name = nameDraft,
                                            pseudonym = pseudonymDraft,
                                            major = majorDraft,
                                            year = yearDraft,
                                            bio = bioDraft,
                                            lookingFor = lookingForDraft,
                                            handle = handleDraft,
                                            avatarTone = toneDraft,
                                            interests = interestsDraft.toList(),
                                            intent = intentDraft,
                                        )
                                        if (saved) editing = false
                                    },
                                    modifier = Modifier.weight(1f).testTag("save_profile_button")
                                )
                            }
                        }
                    }
                }
            } else if (page == MeSubPage.Safety) {
                item(key = "safety_toggles") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeading(title = "Content & privacy controls", detail = "After-Dark blur, lockscreen discretion & alerts")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Display sensitive / 18+ After-Dark media", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                                    Text(
                                        text = if (state.showSensitiveMedia) "Auto-showing sensitive posts (After-Dark stays screenshot-blocked)." else "Blurred by default until you tap View.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.showSensitiveMedia,
                                    onCheckedChange = { checked ->
                                        if (checked && !state.age18Confirmed) {
                                            ageConfirmDialogOpen = true
                                        } else {
                                            viewModel.setShowSensitiveMedia(checked, state.age18Confirmed || checked)
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_sensitive_media")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Discreet lockscreen notifications", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                                    Text("Hides message text & After-Dark details from your lockscreen.", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.discreetNotifications,
                                    onCheckedChange = { viewModel.setDiscreetNotifications(it) },
                                    modifier = Modifier.testTag("toggle_discreet_notifications")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Background message & reply alerts", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                                    Text("Checks for unread campus replies cleanly in the background.", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.notificationsEnabled,
                                    onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                                    modifier = Modifier.testTag("toggle_notifications_enabled")
                                )
                            }
                        }
                    }
                }
                item(key = "safety_facts") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeading(title = "Privacy, plainly", detail = "How Vibe handles identity, media, and moderation")
                            SafetyFact("Pan-India City Cluster + Optional Badge", "Every Indian college joins via instant City Cluster. Students with .ac.in, .edu.in, or .edu emails can also unlock a Verified College Badge.")
                            SafetyFact("Zero-PII discovery & anti-doxx shield", "Discover cards show only your pseudonym, branch, intent, and shared interests. Phone numbers, UPI IDs, and WhatsApp links are blocked.")
                            SafetyFact("Mutual-consent 3-stage reveal", "Chats start masked with screenshot protection active. Mutual consent from both students is required for every reveal stage (no automatic message-count reveal).")
                            SafetyFact("Compressed media & Photo Picker", "Photos are compressed client-side and videos (<=20 MB) use Android's zero-permission Photo Picker; Vibes auto-expire in 1–48h.")
                            SafetyFact("3-report auto-hide & verified moderators", "Three distinct student reports reversibly hide an item. Final moderation actions are restricted to verified moderators.")
                        }
                    }
                }
            } else if (page == MeSubPage.Moderation) {
                if (state.reports.isEmpty()) {
                    item(key = "empty_reports") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text("No reports in the moderation queue.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(state.reports, key = { it.id }) { report ->
                        val distinctCount = state.reports.count { it.targetId == report.targetId }
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Eyebrow("${report.targetType} · ${report.status.replace('_', ' ')}")
                                Text(report.targetName, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                Text("Reason: ${report.reason}", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                                if (report.preview.isNotBlank()) {
                                    Text(report.preview, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "$distinctCount distinct report(s) · ${if (distinctCount >= 3) "Auto-hidden pending review" else "Below 3-report hide threshold"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                if (report.status in listOf("pending", "under_review")) {
                                    if (state.isAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            VibeButton(
                                                label = "Action",
                                                variant = VibeButtonVariant.Tonal,
                                                onClick = { viewModel.updateReportStatus(report.id, "actioned") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            VibeButton(
                                                label = "Dismiss",
                                                variant = VibeButtonVariant.Outline,
                                                onClick = { viewModel.updateReportStatus(report.id, "dismissed") },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Auto-hides at 3 reports · Locked to verified moderators",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (page == MeSubPage.Blocks) {
                if (state.blocks.isEmpty()) {
                    item(key = "empty_blocks") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text("You haven’t blocked any profiles or conversations.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(state.blocks, key = { it.id }) { block ->
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(block.label, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                    Text(
                                        text = if (block.kind == "thread") "Hidden conversation" else "Blocked profile",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                VibeButton(
                                    label = "Unblock",
                                    icon = Icons.Outlined.RemoveCircleOutline,
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { viewModel.unblock(block.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (ageConfirmDialogOpen) {
        AlertDialog(
            onDismissRequest = { ageConfirmDialogOpen = false },
            containerColor = scheme.surfaceContainer,
            title = { Text("Confirm 18+ to auto-reveal") },
            text = {
                Text(
                    "After-Dark & sensitive campus posts stay blurred by default. Confirm you are 18+ to show them without tapping View. Screenshot protection remains active inside After-Dark."
                )
            },
            confirmButton = {
                VibeButton(
                    label = "I am 18+ · Enable",
                    onClick = {
                        viewModel.setShowSensitiveMedia(enabled = true, confirmed18 = true)
                        ageConfirmDialogOpen = false
                    },
                    modifier = Modifier.testTag("confirm_18_plus_button")
                )
            },
            dismissButton = {
                VibeButton(
                    label = "Keep blurred",
                    variant = VibeButtonVariant.Outline,
                    onClick = { ageConfirmDialogOpen = false }
                )
            }
        )
    }
}

@Composable
private fun SafetyFact(title: String, body: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            Text(body, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        }
    }
}
