package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PanTool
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ai.AiUiState
import com.example.data.SeedData
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton

private const val MAX_PHOTO_BYTES = 10L * 1024L * 1024L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VibeModals(
    state: VibeUiState,
    viewModel: VibeViewModel,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    if (state.composerOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var composeText by remember { mutableStateOf("") }
        var composeTag by remember { mutableStateOf("Campus life") }
        var composeAnonymous by remember { mutableStateOf(false) }
        var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val sizeBytes = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            } ?: 0L
            if (sizeBytes > MAX_PHOTO_BYTES) {
                viewModel.notify("Photo exceeds the 10 MB PRD cap.")
            } else {
                pickedImageUri = uri
            }
        }

        val postTags = remember { listOf("Campus life", "Study buddies", "Design + making", "Campus confessions", "Tech projects", "Music") }

        ModalBottomSheet(
            onDismissRequest = { viewModel.setComposerOpen(false) },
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
                    Column {
                        Eyebrow("START A CAMPUS CONVERSATION")
                        Text("New post", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close composer",
                        onClick = { viewModel.setComposerOpen(false) }
                    )
                }

                OutlinedTextField(
                    value = composeText,
                    onValueChange = { composeText = it.take(500) },
                    placeholder = { Text("What’s on your mind? Keep it kind.") },
                    minLines = 4,
                    maxLines = 6,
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

                val polishState by viewModel.postPolishState.collectAsStateWithLifecycle()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VibeChip(
                        label = if (polishState is AiUiState.Loading) "Polishing…" else "AI Polish · Gemini",
                        icon = Icons.Outlined.AutoAwesome,
                        selected = polishState is AiUiState.Success,
                        onClick = {
                            if (polishState !is AiUiState.Loading) {
                                viewModel.polishPostDraft(composeText, composeTag)
                            }
                        },
                        modifier = Modifier.testTag("composer_ai_polish_button")
                    )
                    if (polishState !is AiUiState.Idle) {
                        Text(
                            text = "Dismiss",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { viewModel.clearPostPolish() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                when (val ps = polishState) {
                    is AiUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = scheme.primary)
                            Text("Refining draft with Gemini…", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                    is AiUiState.Error -> {
                        GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                            Text(ps.message, style = MaterialTheme.typography.bodyMedium, color = scheme.error)
                        }
                    }
                    is AiUiState.Success -> {
                        GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Eyebrow("GEMINI SUGGESTION · ${ps.data.suggestedTag.uppercase()}")
                                Text(ps.data.polishedBody, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                Text(ps.data.kindnessNote, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                                VibeButton(
                                    label = "Apply draft & tag",
                                    variant = VibeButtonVariant.Tonal,
                                    onClick = {
                                        composeText = ps.data.polishedBody.take(500)
                                        if (ps.data.suggestedTag in postTags) {
                                            composeTag = ps.data.suggestedTag
                                        }
                                        viewModel.clearPostPolish()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    else -> Unit
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    postTags.forEach { tag ->
                        VibeChip(
                            label = tag,
                            selected = composeTag == tag,
                            onClick = { composeTag = tag }
                        )
                    }
                }

                if (pickedImageUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = pickedImageUri,
                            contentDescription = "Selected photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                        )
                        VibeIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Remove photo",
                            onClick = { pickedImageUri = null },
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        )
                    }
                }

                VibeButton(
                    label = if (pickedImageUri == null) "Attach photo (<=10 MB)" else "Change photo",
                    icon = Icons.Outlined.Image,
                    variant = VibeButtonVariant.Outline,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (composeAnonymous) scheme.primaryContainer else scheme.surfaceContainerLow)
                        .border(1.dp, if (composeAnonymous) scheme.primary else scheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable { composeAnonymous = !composeAnonymous }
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
                            text = if (composeAnonymous) "Displays a masked alias; reports can still attribute locally." else "Your profile is shown on this post.",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (composeAnonymous) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = scheme.primary)
                    }
                }

                VibeButton(
                    label = if (composeAnonymous) "Share as Anonymous Comet" else "Share with campus",
                    icon = Icons.Rounded.ArrowUpward,
                    enabled = composeText.trim().isNotEmpty(),
                    onClick = {
                        viewModel.publishPost(
                            body = composeText,
                            tag = composeTag,
                            anonymous = composeAnonymous,
                            customMediaUri = pickedImageUri?.toString()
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
}
