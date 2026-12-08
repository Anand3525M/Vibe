package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreHoriz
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiUiState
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

@Composable
fun PostDetailScreen(
    postId: String,
    state: VibeUiState,
    viewModel: VibeViewModel,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val post = state.posts.firstOrNull { it.id == postId }
    if (post == null) {
        onBack()
        return
    }
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val voted = state.isPostVoted(post)
    val commentCount = remember(post.comments) { post.comments.sumOf { 1 + it.replies.size } }
    var commentText by remember { mutableStateOf("") }
    var commentAnonymous by remember { mutableStateOf(false) }
    var replyTargetId by remember { mutableStateOf<String?>(null) }
    val replyRoot = post.comments.firstOrNull { it.id == replyTargetId }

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
                subtitle = "$commentCount replies · ${post.time}",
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
                                        text = "${if (post.anonymous) "Masked identity" else "@${post.handle}"} · ${post.time}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(text = post.body, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                            if (post.customMediaUri != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(scheme.surfaceContainerHigh)
                                ) {
                                    AsyncImage(
                                        model = Uri.parse(post.customMediaUri),
                                        contentDescription = "Attached campus photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else if (post.media != null) {
                                val drawableRes = if (post.media == "study") R.drawable.img_campus_study else R.drawable.img_campus_showcase
                                val caption = if (post.media == "study") "A little study circle" else "Tiny things, big ideas"
                                val captionIcon = if (post.media == "study") Icons.Outlined.Book else Icons.Outlined.AutoAwesome
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(scheme.surfaceContainerHigh)
                                ) {
                                    Image(
                                        painter = painterResource(id = drawableRes),
                                        contentDescription = caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(vibeColors.scrim.copy(alpha = 0.65f))
                                    )
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = captionIcon,
                                            contentDescription = null,
                                            tint = scheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = caption,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.onSurface
                                        )
                                    }
                                }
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

                item(key = "ai_thread_recap") {
                    val recapState by viewModel.threadRecapState.collectAsStateWithLifecycle()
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
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                    Eyebrow("GEMINI THREAD RECAP")
                                }
                                VibeChip(
                                    label = if (recapState is AiUiState.Loading || recapState is AiUiState.Streaming) "Recapping…" else "Catch up",
                                    onClick = {
                                        if (recapState !is AiUiState.Loading) {
                                            viewModel.recapThread(post)
                                        }
                                    },
                                    modifier = Modifier.testTag("thread_recap_button")
                                )
                            }
                            when (val rs = recapState) {
                                is AiUiState.Idle -> {
                                    Text(
                                        text = "Tap Catch up to stream a quick 2-sentence summary of this campus conversation.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                                is AiUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = scheme.primary)
                                        Text("Reading thread with Gemini…", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                    }
                                }
                                is AiUiState.Streaming -> {
                                    Text(rs.partialText, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                }
                                is AiUiState.Success -> {
                                    Text(rs.data, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                }
                                is AiUiState.Error -> {
                                    Text(rs.message, style = MaterialTheme.typography.bodyMedium, color = scheme.error)
                                }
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

                if (post.comments.isEmpty()) {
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
                    items(post.comments, key = { it.id }) { comment ->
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
                            viewModel.addComment(post.id, commentText, commentAnonymous, replyTargetId)
                            commentText = ""
                            replyTargetId = null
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
        onBack()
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
                                label = "Start a hub hello",
                                icon = Icons.Outlined.ChatBubbleOutline,
                                variant = VibeButtonVariant.Outline,
                                onClick = {
                                    val chatId = viewModel.startOrOpenConversation(
                                        context = "From ${hub.name}: ${hub.pinnedEvent}",
                                        anonymous = true,
                                        alias = "${hub.category} Neighbor",
                                        accepted = false
                                    )
                                    if (chatId != null) onOpenConversation(chatId)
                                },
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
                                    viewModel.publishPost(body = quickPostText, tag = hub.category, anonymous = false, hubId = hub.id)
                                    quickPostText = ""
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
                            onVote = { viewModel.toggleVote(post.id) },
                            onOpen = { onOpenPost(post.id) },
                            onProfile = { if (!post.anonymous) onOpenProfile(post.authorId) },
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
    val conversation = state.conversations.firstOrNull { it.id == conversationId }
    if (conversation == null) {
        onBack()
        return
    }
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val currentUid = state.currentUserId
    val blocked = state.isConversationBlocked(conversation)
    val masked = conversation.stage == RevealStage.STAGE_1_MASKED
    val title = conversation.visibleDisplayName(currentUid)
    val userOptedIn = conversation.hasUserOptedIn(currentUid)
    val isOutgoingLiveRequest = !conversation.accepted && !conversation.seededPeer && conversation.initiatorId == currentUid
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

                    if (!conversation.accepted) {
                        item(key = "request_card") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Eyebrow(if (isOutgoingLiveRequest) "OUTGOING REQUEST" else "MESSAGE REQUEST")
                                    Text(
                                        text = if (isOutgoingLiveRequest) "Waiting for ${conversation.alias} to accept." else "A hello with a little context.",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = if (isOutgoingLiveRequest) {
                                            "Your request is live. Once they accept, you can chat while masked until mutual opt-in."
                                        } else {
                                            "Accept to open this conversation. Messaging starts masked until both people consent."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                    if (isOutgoingLiveRequest) {
                                        VibeButton(
                                            label = "Withdraw request",
                                            variant = VibeButtonVariant.Outline,
                                            onClick = {
                                                viewModel.declineRequest(conversation.id)
                                                onBack()
                                            },
                                            modifier = Modifier.fillMaxWidth()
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
                                    val ratioText = String.format(Locale.US, "%.2f", conversation.balanceRatioFor(currentUid))
                                    Text(
                                        text = when (conversation.stage) {
                                            RevealStage.STAGE_1_MASKED -> "Stage 1: identity masked. Reach 5+ messages (balance >= 0.40) and mutual opt-in for Stage 2."
                                            RevealStage.STAGE_2_PARTIAL -> "Stage 2: limited profile (first name visible). Mutual opt-in or 20+ messages unlocks Stage 3."
                                            RevealStage.STAGE_3_UNVEILED -> "Stage 3: full profile unveiled. Email & student ID remain hidden."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Exchanged: ${conversation.totalMessages} msgs · balance ratio $ratioText",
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
                                            icon = Icons.Outlined.AutoAwesome,
                                            variant = VibeButtonVariant.Tonal,
                                            onClick = { viewModel.sendMeetupPing(conversation.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (conversation.messages.isEmpty() && conversation.accepted) {
                        item(key = "empty_chat") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Start with the reason you both showed up.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(conversation.messages, key = { it.id }) { msg ->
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
                                        text = msg.text,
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
                    val icebreakerState by viewModel.icebreakerState.collectAsStateWithLifecycle()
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            VibeChip(
                                label = if (icebreakerState is AiUiState.Loading) "Thinking…" else "Suggest hello · Gemini",
                                icon = Icons.Outlined.AutoAwesome,
                                selected = icebreakerState is AiUiState.Success,
                                onClick = {
                                    if (icebreakerState !is AiUiState.Loading) {
                                        viewModel.generateIcebreakers(conversation)
                                    }
                                },
                                modifier = Modifier.testTag("gemini_icebreaker_button")
                            )
                            if (icebreakerState !is AiUiState.Idle) {
                                Text(
                                    text = "Hide",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { viewModel.clearIcebreakers() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        when (val isState = icebreakerState) {
                            is AiUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = scheme.primary)
                                    Text("Crafting context-first openers…", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                }
                            }
                            is AiUiState.Error -> {
                                Text(isState.message, style = MaterialTheme.typography.bodyMedium, color = scheme.error)
                            }
                            is AiUiState.Success -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    isState.data.forEach { starter ->
                                        GlassCard(
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            onClick = {
                                                messageInput = starter
                                                viewModel.clearIcebreakers()
                                            }
                                        ) {
                                            Text(starter, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                        }
                                    }
                                }
                            }
                            else -> Unit
                        }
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
                                    viewModel.sendMessage(conversation.id, messageInput)
                                    messageInput = ""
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
                    if (conversation.messages.size < 3)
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
