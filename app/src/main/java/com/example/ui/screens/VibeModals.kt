package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ContentSafetyGuard
import com.example.data.IndianCollegesCatalog
import com.example.data.SeedData
import com.example.data.SensitivityLevel
import com.example.data.TelegramStorageRepository
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton

private const val MAX_PHOTO_BYTES = 10L * 1024L * 1024L
private const val MAX_VIDEO_BYTES = 20L * 1024L * 1024L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VibeModals(
    state: VibeUiState,
    viewModel: VibeViewModel,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val mediaInspector = remember { TelegramStorageRepository() }

    if (state.composerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }
        var pickedIsVideo by remember { mutableStateOf(false) }

        val composeText = state.composerDraftText
        val composeTag = state.composerDraftTag
        val composeSensitivity = state.composerDraftSensitivity
        val composeAnonymous = state.composerDraftAnonymous ||
            composeSensitivity == SensitivityLevel.ADULT_18 ||
            composeTag.contains("After-Dark", ignoreCase = true)

        val inlineSafety = remember(composeText) {
            if (composeText.isBlank()) null else ContentSafetyGuard.validateContentSafety(composeText)
        }

        val mediaPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val (isVideo, sizeBytes) = mediaInspector.inspectMedia(context, uri)
            val maxBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_PHOTO_BYTES
            if (sizeBytes > maxBytes) {
                val limitLabel = if (isVideo) "20 MB" else "10 MB"
                viewModel.notify("Media exceeds the $limitLabel upload cap.")
            } else {
                pickedMediaUri = uri
                pickedIsVideo = isVideo
            }
        }

        val postTags = remember {
            listOf(
                "Campus life",
                "After-Dark 🌙",
                "Blind match 💌",
                "Confessions",
                "Meetups",
                "Study buddies",
                "Design + making",
                "Tech projects",
                "Music",
                "Gaming",
                "Sports"
            )
        }

        ModalBottomSheet(
            onDismissRequest = { if (!state.uploadingMedia) viewModel.setComposerOpen(false) },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Eyebrow("START A CAMPUS CONVERSATION")
                        Text("New post", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close composer",
                        onClick = { if (!state.uploadingMedia) viewModel.setComposerOpen(false) }
                    )
                }

                OutlinedTextField(
                    value = composeText,
                    onValueChange = { viewModel.updateComposerDraft(text = it.take(500)) },
                    placeholder = { Text("What’s on your mind? No phone numbers, UPI, or external links.") },
                    minLines = 3,
                    maxLines = 6,
                    enabled = !state.uploadingMedia,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outline,
                        focusedTextColor = scheme.onSurface,
                        unfocusedTextColor = scheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_text_input")
                )

                if (inlineSafety != null && !inlineSafety.allowed) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.errorContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = scheme.onErrorContainer, modifier = Modifier.size(16.dp))
                            Text(
                                text = inlineSafety.violationMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onErrorContainer
                            )
                        }
                    }
                }

                Text("Topic tag", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    postTags.forEach { tag ->
                        VibeChip(
                            label = tag,
                            selected = composeTag == tag,
                            onClick = {
                                if (!state.uploadingMedia) {
                                    val isAfterDarkTag = tag.contains("After-Dark", ignoreCase = true)
                                    val autoSens = when {
                                        isAfterDarkTag -> SensitivityLevel.ADULT_18
                                        composeSensitivity == SensitivityLevel.ADULT_18 -> SensitivityLevel.NONE
                                        else -> composeSensitivity
                                    }
                                    viewModel.updateComposerDraft(
                                        tag = tag,
                                        sensitivity = autoSens,
                                        anonymous = if (isAfterDarkTag || tag.contains("Confessions", ignoreCase = true)) true else composeAnonymous
                                    )
                                }
                            }
                        )
                    }
                }

                Text("Sensitivity blur (X-style content gate)", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SensitivityLevel.entries.forEach { tier ->
                        val label = when (tier) {
                            SensitivityLevel.NONE -> "Standard"
                            SensitivityLevel.SENSITIVE -> "Sensitive media"
                            SensitivityLevel.ADULT_18 -> "18+ After-Dark"
                            SensitivityLevel.DISTRESSING -> "Mental health / heavy"
                        }
                        VibeChip(
                            label = label,
                            selected = composeSensitivity == tier,
                            onClick = {
                                if (!state.uploadingMedia) {
                                    viewModel.updateComposerDraft(sensitivity = tier)
                                }
                            },
                            modifier = Modifier.testTag("composer_sensitivity_${tier.key}")
                        )
                    }
                }

                if (pickedMediaUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainerHigh)
                    ) {
                        if (!pickedIsVideo) {
                            AsyncImage(
                                model = pickedMediaUri,
                                contentDescription = "Selected photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = "Selected video preview",
                                        tint = scheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "Video clip ready (<=20 MB)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSurface
                                    )
                                }
                            }
                        }
                        if (!state.uploadingMedia) {
                            VibeIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = "Remove media",
                                onClick = { pickedMediaUri = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            )
                        }
                    }
                }

                VibeButton(
                    label = when {
                        pickedMediaUri == null -> "Attach photo (compressed) or video (<=20 MB)"
                        pickedIsVideo -> "Change video clip"
                        else -> "Change photo"
                    },
                    icon = Icons.Outlined.PermMedia,
                    variant = VibeButtonVariant.Outline,
                    enabled = !state.uploadingMedia,
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_pick_media_button")
                )

                if (!state.telegramConfigured) {
                    Text(
                        text = "Local media preview active; connect cloud media relay for cross-device media sync.",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                if (state.uploadingMedia) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.primaryContainer)
                            .padding(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = scheme.onPrimaryContainer
                        )
                        Text(
                            text = "Compressing & uploading media…",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onPrimaryContainer
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (composeAnonymous) scheme.primaryContainer else scheme.surfaceContainerLow)
                        .border(1.dp, if (composeAnonymous) scheme.primary else scheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable {
                            if (!state.uploadingMedia && composeSensitivity != SensitivityLevel.ADULT_18) {
                                viewModel.updateComposerDraft(anonymous = !composeAnonymous)
                            }
                        }
                        .padding(12.dp)
                        .testTag("composer_anonymous_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (composeAnonymous) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = scheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Post anonymously", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                        Text(
                            text = if (composeAnonymous) "Zero-knowledge alias — your UID is stripped from the public post." else "Your profile card is shown on this post.",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (composeAnonymous) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = scheme.primary)
                    }
                }

                VibeButton(
                    label = when {
                        state.uploadingMedia -> "Uploading…"
                        composeAnonymous -> "Share as ${state.profile.pseudonym.ifBlank { "Anonymous Comet" }}"
                        else -> "Share with campus"
                    },
                    icon = Icons.Rounded.ArrowUpward,
                    enabled = composeText.trim().isNotEmpty() &&
                        (inlineSafety?.allowed != false) &&
                        !state.uploadingMedia,
                    onClick = {
                        viewModel.publishPost(
                            context = context,
                            body = composeText,
                            tag = composeTag,
                            anonymous = composeAnonymous,
                            sensitivity = composeSensitivity,
                            customMediaUri = pickedMediaUri
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .testTag("composer_publish_button")
                )
            }
        }
    }

    if (state.vibeComposerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Spontaneous") }
        var hours by remember { mutableIntStateOf(6) }

        ModalBottomSheet(
            onDismissRequest = { viewModel.setVibeComposerOpen(false) },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Eyebrow("EPHEMERAL CAMPUS MOMENT")
                        Text("Create a Vibe", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close Vibe composer",
                        onClick = { viewModel.setVibeComposerOpen(false) }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    placeholder = { Text("What are you up for?") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().testTag("vibe_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(240) },
                    placeholder = { Text("Add a little context (optional)") },
                    minLines = 2,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Spontaneous", "Study", "Hangout", "Music", "Sports").forEach { cat ->
                        VibeChip(label = cat, selected = category == cat, onClick = { category = cat })
                    }
                }
                Text("Expires after", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 6, 24).forEach { h ->
                        VibeChip(label = "${h}h", selected = hours == h, onClick = { hours = h })
                    }
                }
                Text(
                    text = "No precise GPS location is collected. Vibes expire automatically from the tray.",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                VibeButton(
                    label = "Post Vibe",
                    enabled = title.trim().isNotEmpty(),
                    onClick = { viewModel.createVibe(title, description, category, hours) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp).testTag("post_vibe_button")
                )
            }
        }
    }

    val safetyTarget = state.safetyTarget
    if (safetyTarget != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var action by remember(safetyTarget) { mutableStateOf("Report") }
        var reason by remember(safetyTarget) { mutableStateOf(SeedData.REPORT_REASONS.first()) }
        val canBlock = safetyTarget.kind !in setOf("hub", "comment")

        ModalBottomSheet(
            onDismissRequest = { viewModel.openSafety(null) },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Eyebrow("SAFETY CONTROL")
                        Text("$action ${safetyTarget.kind}", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close safety controls",
                        onClick = { viewModel.openSafety(null) }
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VibeChip(label = "Report", icon = Icons.Outlined.Flag, selected = action == "Report", onClick = { action = "Report" })
                    if (canBlock) {
                        VibeChip(label = "Block", icon = Icons.Outlined.PanTool, selected = action == "Block", onClick = { action = "Block" })
                    }
                }

                if (action == "Report") {
                    Text(
                        text = "Three distinct student reports reversibly hide an item into the moderation queue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeedData.REPORT_REASONS.forEach { item ->
                            VibeChip(label = item, selected = reason == item, onClick = { reason = item })
                        }
                    }
                } else {
                    Text(
                        text = "Hide ${safetyTarget.displayName} from your local feed and inbox?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VibeButton(
                        label = "Cancel",
                        variant = VibeButtonVariant.Outline,
                        onClick = { viewModel.openSafety(null) },
                        modifier = Modifier.weight(1f)
                    )
                    VibeButton(
                        label = if (action == "Report") "Submit report" else "Confirm block",
                        variant = if (action == "Block") VibeButtonVariant.Error else VibeButtonVariant.Primary,
                        onClick = {
                            if (action == "Report") {
                                viewModel.submitReport(safetyTarget, reason)
                            } else {
                                viewModel.confirmBlock(safetyTarget)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (state.hubComposerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var hubName by remember { mutableStateOf("") }
        var hubCategory by remember { mutableStateOf("Tech") }
        var hubDescription by remember { mutableStateOf("") }
        var hubEvent by remember { mutableStateOf("") }
        var hubEventTime by remember { mutableStateOf("Thu, 6:30 PM") }
        val categories = remember { SeedData.HUB_CATEGORIES.filter { it != "All" } }

        ModalBottomSheet(
            onDismissRequest = { viewModel.setHubComposerOpen(false) },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Eyebrow("LIVE CAMPUS CORNER")
                        Text("Create a Hub", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close Hub composer",
                        onClick = { viewModel.setHubComposerOpen(false) }
                    )
                }

                OutlinedTextField(
                    value = hubName,
                    onValueChange = { hubName = it.take(80) },
                    placeholder = { Text("Hub name (e.g. Robotics Guild)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_name_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        VibeChip(
                            label = cat,
                            selected = hubCategory == cat,
                            onClick = { hubCategory = cat }
                        )
                    }
                }

                OutlinedTextField(
                    value = hubDescription,
                    onValueChange = { hubDescription = it.take(260) },
                    placeholder = { Text("What brings people to this corner?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_description_input")
                )

                OutlinedTextField(
                    value = hubEvent,
                    onValueChange = { hubEvent = it.take(120) },
                    placeholder = { Text("Pinned meetup or kickoff (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = hubEventTime,
                    onValueChange = { hubEventTime = it.take(50) },
                    placeholder = { Text("When (e.g. Thu, 6:30 PM)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                VibeButton(
                    label = "Launch Hub",
                    enabled = hubName.trim().isNotEmpty(),
                    onClick = {
                        viewModel.createHub(
                            name = hubName,
                            category = hubCategory,
                            description = hubDescription,
                            pinnedEvent = hubEvent,
                            eventTime = hubEventTime,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .testTag("create_hub_submit_button")
                )
            }
        }
    }

    if (state.addCollegeModalOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var collegeName by remember { mutableStateOf("") }
        var collegeCity by remember { mutableStateOf("") }
        var collegeCluster by remember(state.onboardingCityCluster) {
            mutableStateOf(
                state.onboardingCityCluster.takeIf { it in IndianCollegesCatalog.CITY_CLUSTERS }
                    ?: IndianCollegesCatalog.CITY_CLUSTERS.first()
            )
        }
        var collegeDomain by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { viewModel.setAddCollegeModalOpen(false) },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Eyebrow("PAN-INDIA CAMPUS EXPANSION")
                        Text("Add your college", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close add college dialog",
                        onClick = { viewModel.setAddCollegeModalOpen(false) }
                    )
                }

                OutlinedTextField(
                    value = collegeName,
                    onValueChange = { collegeName = it.take(140) },
                    placeholder = { Text("Full college or university name") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("custom_college_name_input")
                )
                OutlinedTextField(
                    value = collegeCity,
                    onValueChange = { collegeCity = it.take(80) },
                    placeholder = { Text("City & State (e.g. Jaipur, Rajasthan)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("custom_college_city_input")
                )
                Text("City cluster", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndianCollegesCatalog.CITY_CLUSTERS.take(10).forEach { cluster ->
                        VibeChip(
                            label = cluster,
                            selected = collegeCluster == cluster,
                            onClick = { collegeCluster = cluster }
                        )
                    }
                }
                OutlinedTextField(
                    value = collegeDomain,
                    onValueChange = { collegeDomain = it.take(100) },
                    placeholder = { Text("Official domain (optional, e.g. rtu.ac.in)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                VibeButton(
                    label = "Add & join campus",
                    icon = Icons.Outlined.School,
                    enabled = collegeName.trim().length >= 3,
                    onClick = {
                        viewModel.addCustomCollege(
                            name = collegeName,
                            location = collegeCity,
                            cityCluster = collegeCluster,
                            domain = collegeDomain
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                        .testTag("submit_custom_college_button")
                )
            }
        }
    }

    if (state.inboxPickerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var peerQuery by remember { mutableStateOf("") }
        var introNote by remember { mutableStateOf("") }
        val peers = remember(state.discoverableStudents, peerQuery) {
            val q = peerQuery.trim()
            if (q.isBlank()) state.discoverableStudents
            else state.discoverableStudents.filter {
                it.pseudonym.contains(q, ignoreCase = true) ||
                    it.major.contains(q, ignoreCase = true) ||
                    it.intent.contains(q, ignoreCase = true) ||
                    it.interests.any { tag -> tag.contains(q, ignoreCase = true) }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { viewModel.setInboxPickerOpen(false) },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Eyebrow("STAGE 1 · MASKED DISCOVER PICKER")
                        Text("Pick a student to message", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close peer picker",
                        onClick = { viewModel.setInboxPickerOpen(false) }
                    )
                }

                OutlinedTextField(
                    value = introNote,
                    onValueChange = { introNote = it.take(140) },
                    placeholder = { Text("Add 1-line context (e.g. Same OS lab or Blind match)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("inbox_picker_note_input")
                )

                OutlinedTextField(
                    value = peerQuery,
                    onValueChange = { peerQuery = it },
                    placeholder = { Text("Search masked students by interest, major, intent…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().testTag("inbox_picker_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (peers.isEmpty()) {
                        item {
                            Text(
                                text = "No students match that filter right now.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(peers, key = { it.id }) { student ->
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("inbox_picker_student_${student.id}"),
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    viewModel.startDirectConversationFromInbox(student, introNote)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    VibeAvatar(
                                        initials = student.initials,
                                        size = 44.dp,
                                        masked = true,
                                        toneKey = student.avatarTone
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${student.pseudonym} · ${state.compatibilityPercent(student)}% match",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = scheme.onSurface
                                        )
                                        Text(
                                            text = "${student.major} · ${student.year} · ${student.intent}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.primaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                                contentDescription = "Message ${student.pseudonym}",
                                                tint = scheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
