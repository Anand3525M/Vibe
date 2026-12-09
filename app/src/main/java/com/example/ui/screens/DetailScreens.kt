package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContentSafetyGuard
import com.example.data.PostComment
import com.example.data.RevealStage
import com.example.data.SeedData
import com.example.data.VibePost
import com.example.ui.SafetyTarget
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton
import com.example.ui.theme.LocalVibeColors
import java.util.Locale

@Composable
private fun DetailHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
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
            onClick = onBack,
            modifier = Modifier.testTag("detail_back_button")
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (action != null) action()
    }
}

private fun buildCommentTree(
    legacyComments: List<PostComment>,
    subComments: List<PostComment>,
): List<PostComment> {
    val merged = (legacyComments + subComments).distinctBy { it.id }
    val repliesByParent = merged
        .filter { !it.parentCommentId.isNullOrBlank() }
        .groupBy { it.parentCommentId!! }
    val rootIds = merged.filter { it.parentCommentId.isNullOrBlank() }.map { it.id }.toSet()
    val roots = merged.filter { it.parentCommentId.isNullOrBlank() || it.parentCommentId !in rootIds }
    return roots.map { root ->
        val childReplies = (root.replies + repliesByParent[root.id].orEmpty()).distinctBy { it.id }
        root.copy(replies = childReplies)
    }
}

@Composable
fun PostDetailScreen(
    postId: String,
    state: VibeUiState,
    viewModel: VibeViewModel,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    DisposableEffect(postId) {
        viewModel.setActivePostId(postId)
        onDispose { viewModel.setActivePostId(null) }
    }

    val post = state.posts.firstOrNull { it.id == postId }
    if (post == null) {
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()) {
                DetailHeader(title = "Conversation", onBack = onBack)
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!state.ready) {
                                CircularProgressIndicator()
                                Text("Loading post…", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text("This post is no longer available.", style = MaterialTheme.typography.titleMedium)
                                VibeButton(label = "Go back", onClick = onBack, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
        return
    }
    val scheme = MaterialTheme.colorScheme
    val voted = state.isPostVoted(post)
    val effectiveSensitivity = remember(post.sensitivityLevel, post.tag) {
        ContentSafetyGuard.resolveSensitivity(post.sensitivity, post.tag)
    }
    val allComments = remember(post.comments, state.activePostComments) {
        buildCommentTree(post.comments, state.activePostComments)
    }
    val visibleComments = remember(allComments, state.hiddenByReportsIds, state.blockedIds) {
        allComments.filter {
            !it.hiddenByModeration &&
                it.id !in state.hiddenByReportsIds &&
                it.authorId !in state.blockedIds
        }
    }
    val hiddenComments = remember(allComments, state.hiddenByReportsIds) {
        allComments.filter { it.hiddenByModeration || it.id in state.hiddenByReportsIds }
    }
    val commentCount = remember(allComments, post.commentCount) {
        maxOf(post.resolvedCommentCount(state.activePostComments.size), allComments.sumOf { 1 + it.replies.size })
    }
    var commentText by remember { mutableStateOf("") }
    var commentAnonymous by remember { mutableStateOf(false) }
    var replyTargetId by remember { mutableStateOf<String?>(null) }
    var contextNoteInput by remember { mutableStateOf("") }
    var showNoteComposer by remember { mutableStateOf(false) }
    var showHiddenReplies by remember { mutableStateOf(false) }
    val replyRoot = allComments.firstOrNull { it.id == replyTargetId }

    val postTimeLabel = remember(post.id, post.createdAtMillis, post.time) { post.displayTimeLabel() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            DetailHeader(
                title = "Conversation",
                subtitle = "$commentCount replies · $postTimeLabel",
                onBack = onBack,
                action = {
                    VibeIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = "Post safety actions",
                        onClick = {
                            viewModel.openSafety(
                                SafetyTarget(
                                    kind = "post",
                                    entityId = post.id,
                                    displayName = if (post.anonymous) post.alias ?: "Anonymous student" else post.author,
                                    preview = post.body
                                )
                            )
                        }
                    )
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "post_hero") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                VibeAvatar(
                                    initials = post.initials,
                                    size = 44.dp,
                                    masked = post.anonymous,
                                    toneKey = post.avatarTone
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (post.anonymous) post.alias ?: "Masked student" else post.author,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "${if (post.anonymous) "Masked identity" else "@${post.handle}"} · $postTimeLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }

                            SensitivityOverlayBox(
                                postId = post.id,
                                sensitivity = effectiveSensitivity,
                                shouldBlur = state.shouldShowBlurred(post),
                                onReveal = { viewModel.revealPostForSession(post.id) },
                                onOpen = {}
                            ) {
                                Text(text = post.body, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                                CampusPostMedia(
                                    post = post,
                                    mediaUrls = state.mediaUrls,
                                    onEnsureMediaUrl = { viewModel.ensureTelegramMediaUrl(it) },
                                    onRefreshMediaUrl = { viewModel.refreshTelegramMediaUrl(it) },
                                    heightDp = 192
                                )
                            }

                            VibeChip(label = post.tag)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                VibeButton(
                                    label = "${post.upvotes}",
                                    icon = if (voted) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    variant = if (voted) VibeButtonVariant.Primary else VibeButtonVariant.Outline,
                                    onClick = { viewModel.toggleVote(post.id) }
                                )
                                VibeButton(
                                    label = "Context DM",
                                    icon = Icons.Outlined.ChatBubbleOutline,
                                    variant = VibeButtonVariant.Tonal,
                                    onClick = {
                                        val chatId = viewModel.startPostConversation(post)
                                        if (chatId != null) onOpenConversation(chatId)
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "peer_context_notes") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                    Text("Campus Context Notes", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                }
                                VibeChip(
                                    label = if (showNoteComposer) "Cancel" else "Add note",
                                    onClick = { showNoteComposer = !showNoteComposer }
                                )
                            }

                            if (state.activePostContextNotes.isEmpty() && !showNoteComposer) {
                                Text(
                                    text = "Peers can add helpful campus fact-checks or trigger context without silencing the post.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            } else {
                                state.activePostContextNotes.forEach { note ->
                                    val helpful = state.currentUserId in note.helpfulUids
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = scheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, scheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(note.authorLabel, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                                            Text(note.body, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { viewModel.toggleContextNoteHelpful(post.id, note) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ThumbUp,
                                                    contentDescription = "Mark note helpful",
                                                    tint = if (helpful) scheme.primary else scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Helpful (${note.helpfulUids.size})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (helpful) scheme.primary else scheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (showNoteComposer) {
                                OutlinedTextField(
                                    value = contextNoteInput,
                                    onValueChange = { contextNoteInput = it.take(360) },
                                    placeholder = { Text("Add neutral campus context (e.g. Verified SAC room change)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("context_note_input")
                                )
                                VibeButton(
                                    label = "Publish context note",
                                    enabled = contextNoteInput.trim().length >= 5,
                                    onClick = {
                                        if (viewModel.addContextNote(post.id, contextNoteInput)) {
                                            contextNoteInput = ""
                                            showNoteComposer = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("add_context_note_button")
                                )
                            }
                        }
                    }
                }

                item(key = "thread_heading") {
                    SectionHeading(
                        title = "The thread",
                        detail = "$commentCount comments and replies",
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                if (visibleComments.isEmpty() && hiddenComments.isEmpty()) {
                    item(key = "empty_thread") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text(
                                text = "A quiet thread is a good place to say something kind.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(visibleComments, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            rootId = comment.id,
                            post = post,
                            onReply = {
                                replyTargetId = comment.id
                                viewModel.notify("Replying to ${if (comment.anonymous) comment.alias ?: "masked student" else comment.author}.")
                            },
                            onMessage = {
                                val chatId = viewModel.startCommentConversation(comment, post)
                                if (chatId != null) onOpenConversation(chatId)
                            },
                            onReport = {
                                val name = if (comment.anonymous) comment.alias ?: "Masked student" else comment.author
                                viewModel.openSafety(SafetyTarget("comment", comment.id, name, comment.body))
                            }
                        )
                    }

                    if (hiddenComments.isNotEmpty()) {
                        item(key = "hidden_replies_drawer") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VibeButton(
                                    label = if (showHiddenReplies) "Hide flagged replies (${hiddenComments.size})" else "Show hidden replies (${hiddenComments.size})",
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { showHiddenReplies = !showHiddenReplies },
                                    modifier = Modifier.fillMaxWidth().testTag("toggle_hidden_replies_button")
                                )
                                if (showHiddenReplies) {
                                    hiddenComments.forEach { hidden ->
                                        CommentRow(
                                            comment = hidden,
                                            rootId = hidden.id,
                                            post = post,
                                            onReply = { replyTargetId = hidden.id },
                                            onMessage = {
                                                val chatId = viewModel.startCommentConversation(hidden, post)
                                                if (chatId != null) onOpenConversation(chatId)
                                            },
                                            onReport = {
                                                val name = if (hidden.anonymous) hidden.alias ?: "Masked student" else hidden.author
                                                viewModel.openSafety(SafetyTarget("comment", hidden.id, name, hidden.body))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerLowest)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (replyRoot != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Replying to ${if (replyRoot.anonymous) replyRoot.alias ?: "a masked student" else replyRoot.author}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        VibeIconButton(icon = Icons.Outlined.Close, contentDescription = "Cancel reply", onClick = { replyTargetId = null })
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text(if (replyRoot != null) "Write a kind reply…" else "Add something kind…") },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = scheme.surfaceContainerLow,
                            unfocusedContainerColor = scheme.surfaceContainerLow,
                            focusedBorderColor = scheme.primary,
                            unfocusedBorderColor = scheme.outline,
                            focusedTextColor = scheme.onSurface,
                            unfocusedTextColor = scheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    VibeIconButton(
                        icon = if (commentAnonymous) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Post reply anonymously",
                        accent = commentAnonymous,
                        onClick = { commentAnonymous = !commentAnonymous }
                    )
                    VibeIconButton(
                        icon = Icons.Rounded.ArrowUpward,
                        contentDescription = "Send comment",
                        accent = true,
                        onClick = {
                            if (viewModel.addComment(post.id, commentText, commentAnonymous, replyTargetId)) {
                                commentText = ""
                                replyTargetId = null
                            }
                        },
                        modifier = Modifier.testTag("send_comment_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: PostComment,
    rootId: String,
    post: VibePost,
    depth: Int = 0,
    onReply: () -> Unit,
    onMessage: () -> Unit,
    onReport: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val displayName = if (comment.anonymous) comment.alias ?: "Masked student" else comment.author

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (depth > 0) 28.dp else 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VibeAvatar(
                initials = comment.initials,
                size = 34.dp,
                masked = comment.anonymous,
                toneKey = comment.avatarTone
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(displayName, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    Text(comment.time, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                }
                Text(comment.body, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.clickable(onClick = onReply).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
                        Text("Reply", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                    }
                    Row(
                        modifier = Modifier.clickable(onClick = onMessage).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
                        Text("Message", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                    }
                    Row(
                        modifier = Modifier.clickable(onClick = onReport).padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Text("Report", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
        comment.replies.forEach { reply ->
            CommentRow(
                comment = reply,
                rootId = rootId,
                post = post,
                depth = depth + 1,
                onReply = onReply,
                onMessage = onMessage,
                onReport = onReport
            )
        }
    }
}

@Composable
fun HubDetailScreen(
    hubId: String,
    state: VibeUiState,
    viewModel: VibeViewModel,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val hub = state.hubs.firstOrNull { it.id == hubId } ?: SeedData.HUBS.firstOrNull { it.id == hubId }
    if (hub == null) {
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()) {
                DetailHeader(title = "Campus Hub", onBack = onBack)
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!state.ready) {
                                CircularProgressIndicator()
                                Text("Loading hub…", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text("This hub is not available right now.", style = MaterialTheme.typography.titleMedium)
                                VibeButton(label = "Go back", onClick = onBack, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
        return
    }
    val scheme = MaterialTheme.colorScheme
    val joined = (state.currentUserId in hub.memberUids) || (hub.id in state.joinedHubIds)
    val hubPosts = remember(state.visiblePosts, hub.id) {
        state.visiblePosts.filter { hub.id in it.hubIds }
    }
    var quickPostText by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            DetailHeader(
                title = hub.name,
                subtitle = "${hub.members} members · ${hub.active} active",
                onBack = onBack,
                action = {
                    VibeIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = "Hub safety actions",
                        onClick = { viewModel.openSafety(SafetyTarget("hub", hub.id, hub.name, hub.description)) }
                    )
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "hub_hero") {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        HubCoverBox(cover = hub.cover, modifier = Modifier.height(150.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(hubIconFor(hub.iconKey), contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
                            }
                            Column {
                                Eyebrow("${hub.category} · CAMPUS HUB")
                                Text(hub.name, style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                            }
                        }
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(hub.description, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(scheme.surfaceContainerLow)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hub.pinnedEvent, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                                    Text("${hub.eventTime} · Pinned campus event", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                }
                            }
                            VibeButton(
                                label = if (joined) "Joined · tap to leave" else "Join this hub",
                                icon = if (joined) Icons.Rounded.Check else Icons.Rounded.Add,
                                variant = if (joined) VibeButtonVariant.Tonal else VibeButtonVariant.Primary,
                                onClick = { viewModel.toggleHub(hub) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            VibeButton(
                                label = "Message a peer about this hub",
                                icon = Icons.Outlined.ChatBubbleOutline,
                                variant = VibeButtonVariant.Outline,
                                onClick = { viewModel.setInboxPickerOpen(true) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item(key = "hub_quick_post") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Share in ${hub.name}", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                            OutlinedTextField(
                                value = quickPostText,
                                onValueChange = { quickPostText = it },
                                placeholder = { Text("Share a thought, question, or meetup…") },
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = scheme.surfaceContainerLow,
                                    unfocusedContainerColor = scheme.surfaceContainerLow,
                                    focusedBorderColor = scheme.primary,
                                    unfocusedBorderColor = scheme.outline,
                                    focusedTextColor = scheme.onSurface,
                                    unfocusedTextColor = scheme.onSurface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            VibeButton(
                                label = "Post to hub",
                                enabled = quickPostText.trim().isNotEmpty(),
                                onClick = {
                                    if (viewModel.publishPost(body = quickPostText, tag = hub.category, anonymous = false, hubId = hub.id)) {
                                        quickPostText = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item(key = "hub_posts_heading") {
                    SectionHeading(
                        title = "Inside this hub",
                        detail = "${hubPosts.size} posts",
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                if (hubPosts.isEmpty()) {
                    item(key = "empty_hub_posts") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text("The next campus moment could start here.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(hubPosts, key = { it.id }) { post ->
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
                            onProfile = {
                                if (post.anonymous) {
                                    viewModel.notify("Masked identities stay separate from student profiles.")
                                } else {
                                    onOpenProfile(SeedData.resolveSeededAuthor(post)?.id ?: post.authorId)
                                }
                            },
                            onMessage = {
                                val chatId = viewModel.startPostConversation(post)
                                if (chatId != null) onOpenConversation(chatId)
                            },
                            onSafety = {
                                viewModel.openSafety(
                                    SafetyTarget(
                                        kind = "post",
                                        entityId = post.id,
                                        displayName = if (post.anonymous) post.alias ?: "Anonymous student" else post.author,
                                        preview = post.body
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationScreen(
    conversationId: String,
    state: VibeUiState,
    viewModel: VibeViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    DisposableEffect(conversationId) {
        viewModel.setActiveConversationId(conversationId)
        onDispose { viewModel.setActiveConversationId(null) }
    }
    val conversation = state.conversations.firstOrNull { it.id == conversationId }
    if (conversation == null) {
        Box(modifier = Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()) {
                DetailHeader(title = "Conversation", onBack = onBack)
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!state.ready) {
                                CircularProgressIndicator()
                                Text("Loading conversation…", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text("Conversation unavailable.", style = MaterialTheme.typography.titleMedium)
                                VibeButton(label = "Go back", onClick = onBack, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
        return
    }
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val currentUid = state.currentUserId
    val blocked = state.isConversationBlocked(conversation)
    val allMessages = remember(conversation.messages, state.activeConversationMessages) {
        (conversation.messages + state.activeConversationMessages)
            .distinctBy { it.id }
            .sortedBy { it.createdAtMillis }
    }
    val totalMsgs = conversation.effectiveTotalMessages(state.activeConversationMessages)
    val balanceRatio = remember(allMessages, currentUid) {
        conversation.balanceRatio(allMessages, currentUid)
    }
    val title = conversation.visibleDisplayName(currentUid)
    val userOptedIn = conversation.hasUserOptedIn(currentUid)
    val isOutgoingRequest = !conversation.accepted && conversation.initiatorId == currentUid
    var messageInput by remember { mutableStateOf("") }
    var revealDialogOpen by remember { mutableStateOf(false) }
    var endDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(conversation.id, conversation.isUnreadFor(currentUid)) {
        if (conversation.isUnreadFor(currentUid)) {
            viewModel.markConversationRead(conversation.id)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxSize()) {
            DetailHeader(
                title = title,
                subtitle = conversation.context,
                onBack = onBack,
                action = {
                    VibeIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = "Conversation safety actions",
                        onClick = {
                            viewModel.openSafety(
                                SafetyTarget(
                                    kind = if (conversation.anonymous) "anonymous conversation" else "conversation",
                                    entityId = conversation.id,
                                    displayName = title,
                                    preview = conversation.context
                                )
                            )
                        }
                    )
                }
            )

            if (blocked) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.Block, contentDescription = null, tint = scheme.error, modifier = Modifier.size(34.dp))
                            Text(
                                text = if (conversation.anonymous) "This anonymous conversation is hidden" else "This conversation is blocked",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Blocked threads stay hidden locally until you undo the block.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                            VibeButton(
                                label = "Undo block",
                                variant = VibeButtonVariant.Outline,
                                onClick = { viewModel.unblock(conversation.id) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "context_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(scheme.primaryContainer)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Conversation context", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
                                Text(conversation.context, style = MaterialTheme.typography.labelMedium, color = scheme.onPrimaryContainer)
                            }
                        }
                    }

                    if (conversation.requiresScreenshotProtection) {
                        item(key = "screenshot_shield_pill") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(scheme.surfaceContainerHigh)
                                    .border(1.dp, scheme.outlineVariant, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = "Screenshot protection active",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Screenshot protection active for masked & After-Dark chats.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!conversation.accepted) {
                        item(key = "request_card") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Eyebrow(if (isOutgoingRequest) "OUTGOING REQUEST" else "MESSAGE REQUEST")
                                    Text(
                                        text = if (isOutgoingRequest) "Waiting for ${conversation.alias} to accept." else "A hello with a little context.",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = if (isOutgoingRequest) {
                                            "Your request is live. Once they accept, you can chat while masked until mutual opt-in."
                                        } else {
                                            "Accept to open this conversation. Messaging starts masked until both people consent."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                    if (isOutgoingRequest) {
                                        if (conversation.seededPeer) {
                                            VibeButton(
                                                label = "Simulate peer accept",
                                                icon = Icons.Rounded.Check,
                                                onClick = { viewModel.acceptRequest(conversation.id) },
                                                modifier = Modifier.fillMaxWidth().testTag("simulate_peer_accept_button")
                                            )
                                        }
                                        VibeButton(
                                            label = "Withdraw request",
                                            variant = VibeButtonVariant.Outline,
                                            onClick = {
                                                viewModel.declineRequest(conversation.id)
                                                onBack()
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("withdraw_request_button")
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            VibeButton(
                                                label = "Accept request",
                                                icon = Icons.Rounded.Check,
                                                onClick = { viewModel.acceptRequest(conversation.id) },
                                                modifier = Modifier.weight(1f).testTag("accept_request_button")
                                            )
                                            VibeButton(
                                                label = "Decline",
                                                variant = VibeButtonVariant.Outline,
                                                onClick = {
                                                    viewModel.declineRequest(conversation.id)
                                                    onBack()
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "progressive_reveal_card") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Eyebrow(conversation.stage.label)
                                    val ratioText = String.format(Locale.US, "%.2f", balanceRatio)
                                    Text(
                                        text = when (conversation.stage) {
                                            RevealStage.STAGE_1_MASKED -> "Stage 1: identity masked. Mutual consent from both students is required for every reveal stage (no automatic message-count reveal)."
                                            RevealStage.STAGE_2_PARTIAL -> "Stage 2: partial preview unlocked. Both students must opt in for Stage 3 full reveal."
                                            RevealStage.STAGE_3_UNVEILED -> "Stage 3: full profile unveiled. Email & student ID remain hidden."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Exchanged: $totalMsgs msgs · balance ratio $ratioText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.primary
                                    )
                                    if (conversation.stage != RevealStage.STAGE_3_UNVEILED) {
                                        val buttonLabel = when {
                                            userOptedIn && conversation.seededPeer -> "Opted in · simulate mutual consent"
                                            userOptedIn -> "Opted in · waiting for partner"
                                            else -> "Opt in to unveiling"
                                        }
                                        VibeButton(
                                            label = buttonLabel,
                                            icon = Icons.Outlined.Visibility,
                                            variant = VibeButtonVariant.Tonal,
                                            enabled = !userOptedIn || conversation.seededPeer,
                                            onClick = { revealDialogOpen = true },
                                            modifier = Modifier.fillMaxWidth().testTag("opt_in_reveal_button")
                                        )
                                    } else {
                                        VibeButton(
                                            label = "Send meetup ping (no location)",
                                            icon = Icons.Outlined.CalendarToday,
                                            variant = VibeButtonVariant.Tonal,
                                            onClick = { viewModel.sendMeetupPing(conversation.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (allMessages.isEmpty() && conversation.accepted) {
                        item(key = "empty_chat") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Start with the reason you both showed up.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(allMessages, key = { it.id }) { msg ->
                            val isMeetup = msg.kind == "meetup_ping"
                            val isMine = msg.isFromUser(currentUid)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 310.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 20.dp,
                                                topEnd = 20.dp,
                                                bottomStart = if (isMine) 20.dp else 6.dp,
                                                bottomEnd = if (isMine) 6.dp else 20.dp
                                            )
                                        )
                                        .background(
                                            when {
                                                isMeetup -> scheme.tertiary.copy(alpha = 0.22f)
                                                isMine -> scheme.primaryContainer
                                                else -> scheme.surfaceContainerHigh
                                            }
                                        )
                                        .border(
                                            1.dp,
                                            if (isMeetup) scheme.tertiary else vibeColors.glassBorder,
                                            RoundedCornerShape(20.dp)
                                        )
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = msg.displayBody,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isMine) scheme.onPrimaryContainer else scheme.onSurface
                                    )
                                    Text(
                                        text = msg.time,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isMine) scheme.onPrimaryContainer.copy(alpha = 0.78f) else scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (conversation.accepted) {
                        item(key = "thread_safety_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VibeButton(
                                    label = "Report",
                                    icon = Icons.Outlined.Flag,
                                    variant = VibeButtonVariant.Outline,
                                    onClick = {
                                        viewModel.openSafety(SafetyTarget("conversation", conversation.id, title, conversation.context))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                VibeButton(
                                    label = "End chat",
                                    variant = VibeButtonVariant.Error,
                                    onClick = { endDialogOpen = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (conversation.accepted) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(scheme.surfaceContainerLowest)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = messageInput,
                                onValueChange = { messageInput = it },
                                placeholder = { Text("Write a thoughtful hello…") },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = scheme.surfaceContainerLow,
                                    unfocusedContainerColor = scheme.surfaceContainerLow,
                                    focusedBorderColor = scheme.primary,
                                    unfocusedBorderColor = scheme.outline,
                                    focusedTextColor = scheme.onSurface,
                                    unfocusedTextColor = scheme.onSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )
                            VibeIconButton(
                                icon = Icons.Rounded.ArrowUpward,
                                contentDescription = "Send message",
                                accent = true,
                                onClick = {
                                    if (viewModel.sendMessage(conversation.id, messageInput)) {
                                        messageInput = ""
                                    }
                                },
                                modifier = Modifier.testTag("send_message_button")
                            )
                        }
                    }
                }
            }
        }
    }

    if (revealDialogOpen) {
        AlertDialog(
            onDismissRequest = { revealDialogOpen = false },
            containerColor = scheme.surfaceContainer,
            title = { Text("Consent-first identity reveal") },
            text = {
                Text(
                    "Thresholds can invite disclosure, but nothing is revealed without explicit consent from both people. Email and student ID are never shared automatically."
                )
            },
            confirmButton = {
                if (conversation.seededPeer) {
                    VibeButton(
                        label = "Mutual consent · advance stage",
                        onClick = {
                            viewModel.optInReveal(conversation.id, simulateMutualConsent = true)
                            revealDialogOpen = false
                        }
                    )
                } else {
                    VibeButton(
                        label = "Opt in to unveil",
                        onClick = {
                            viewModel.optInReveal(conversation.id, simulateMutualConsent = false)
                            revealDialogOpen = false
                        }
                    )
                }
            },
            dismissButton = {
                if (conversation.seededPeer) {
                    VibeButton(
                        label = "Opt in only",
                        variant = VibeButtonVariant.Outline,
                        onClick = {
                            viewModel.optInReveal(conversation.id, simulateMutualConsent = false)
                            revealDialogOpen = false
                        }
                    )
                } else {
                    VibeButton(
                        label = "Cancel",
                        variant = VibeButtonVariant.Outline,
                        onClick = { revealDialogOpen = false }
                    )
                }
            }
        )
    }

    if (endDialogOpen) {
        AlertDialog(
            onDismissRequest = { endDialogOpen = false },
            containerColor = scheme.surfaceContainer,
            title = { Text("End this conversation?") },
            text = {
                Text(
                    if (totalMsgs < 3)
                        "Closing before 3 exchanged messages logs an early-close note locally. It does not ban an account."
                    else
                        "This closes and hides the thread from your Inbox."
                )
            },
            confirmButton = {
                VibeButton(
                    label = "End conversation",
                    variant = VibeButtonVariant.Error,
                    onClick = {
                        viewModel.endConversation(conversation.id)
                        endDialogOpen = false
                        onBack()
                    }
                )
            },
            dismissButton = {
                VibeButton(
                    label = "Keep open",
                    variant = VibeButtonVariant.Outline,
                    onClick = { endDialogOpen = false }
                )
            }
        )
    }
}
