package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CampusVibe
import com.example.data.SeedData
import com.example.data.VibePost
import com.example.ui.SafetyTarget
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton
import com.example.ui.theme.LocalVibeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PulseScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
    onOpenAbout: () -> Unit,
    onOpenMe: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val filteredPosts = remember(state.visiblePosts, state.feedFilter) {
        when (state.feedFilter) {
            "For you" -> state.visiblePosts
            "Confessions" -> state.visiblePosts.filter { it.tag.contains("confess", ignoreCase = true) || it.anonymous }
            "Meetups" -> state.visiblePosts.filter { it.media != null || it.tag.contains("study", ignoreCase = true) || it.tag.contains("design", ignoreCase = true) }
            else -> state.visiblePosts.filter { it.tag.equals(state.feedFilter, ignoreCase = true) }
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
                ScreenHeader(
                    title = stringResource(R.string.pulse_title),
                    subtitle = stringResource(R.string.pulse_subtitle),
                    onAbout = onOpenAbout,
                    action = {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LocalVibeColors.current.glassFill,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onOpenMe() }
                                .testTag("header_me_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = state.profile.firstName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onSurface
                                )
                                VibeAvatar(
                                    initials = state.profile.initials,
                                    size = 34.dp,
                                    toneKey = state.profile.avatarTone
                                )
                            }
                        }
                    }
                )
            }

            item(key = "intro_and_filters") {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Eyebrow("THE CAMPUS CONVERSATION")
                    Text(
                        text = "Good things start with a little context.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SeedData.FEED_FILTERS, key = { it }) { filter ->
                        VibeChip(
                            label = filter,
                            selected = state.feedFilter == filter,
                            onClick = { viewModel.setFeedFilter(filter) },
                            modifier = Modifier.testTag("feed_filter_${filter.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            item(key = "quick_composer") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("pulse_quick_composer"),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { viewModel.setComposerOpen(true) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VibeAvatar(
                            initials = state.profile.initials,
                            size = 40.dp,
                            toneKey = state.profile.avatarTone
                        )
                        Text(
                            text = "What's happening on campus?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(scheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Create post",
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            item(key = "active_vibes") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Eyebrow("ACTIVE VIBES · 24H EPHEMERAL")
                            Text(
                                text = "Location stays off until an approved campus boundary is configured.",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        VibeChip(
                            label = "New Vibe",
                            icon = Icons.Rounded.Add,
                            onClick = { viewModel.setVibeComposerOpen(true) },
                            modifier = Modifier.testTag("new_vibe_button")
                        )
                    }
                    if (state.vibes.isEmpty()) {
                        Text(
                            text = "No active Vibes right now. Share what you’re up for.",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.vibes, key = { it.id }) { vibe ->
                                VibeTrayCard(
                                    vibe = vibe,
                                    isMine = vibe.authorId == state.currentUserId || vibe.userId == state.currentUserId,
                                    onDelete = { viewModel.deleteVibe(vibe.id) }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "happening_near_you") {
                SectionHeading(
                    title = "Happening near you",
                    detail = "${state.profile.campus} · from your interests",
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary)
                            )
                            Text(
                                text = "${filteredPosts.size} posts",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    },
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }

            if (filteredPosts.isEmpty()) {
                item(key = "empty_posts") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "No posts in ${state.feedFilter} yet.",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Start a conversation or switch back to For you.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                            VibeButton(
                                label = "Show For you",
                                variant = VibeButtonVariant.Tonal,
                                onClick = { viewModel.setFeedFilter("For you") }
                            )
                        }
                    }
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        voted = state.isPostVoted(post),
                        onVote = { viewModel.toggleVote(post.id) },
                        onOpen = { onOpenPost(post.id) },
                        onProfile = {
                            if (post.anonymous) {
                                viewModel.notify("Masked identities stay separate from student profiles.")
                            } else {
                                onOpenProfile(post.authorId)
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

        FloatingActionButton(
            onClick = { viewModel.setComposerOpen(true) },
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 104.dp)
                .testTag("pulse_compose_fab")
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = "New post")
        }
    }
}

@Composable
private fun VibeTrayCard(
    vibe: CampusVibe,
    isMine: Boolean,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val formatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val expiryText = remember(vibe.expiresAtMillis) { formatter.format(Date(vibe.expiresAtMillis)) }

    GlassCard(
        modifier = Modifier.width(268.dp),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Eyebrow("${vibe.category} · ${vibe.hours}h")
                if (isMine) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete Vibe",
                        tint = scheme.error,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onDelete)
                    )
                }
            }
            Text(
                text = vibe.title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (vibe.description.isNotBlank()) {
                Text(
                    text = vibe.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${vibe.pseudonym} · expires $expiryText",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary
            )
        }
    }
}

@Composable
fun PostCard(
    post: VibePost,
    voted: Boolean,
    onVote: () -> Unit,
    onOpen: () -> Unit,
    onProfile: () -> Unit,
    onMessage: () -> Unit,
    onSafety: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val totalComments = remember(post.comments) {
        post.comments.sumOf { 1 + it.replies.size }
    }
    val displayVotes = post.upvotes

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("post_card_${post.id}"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onProfile),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VibeAvatar(
                        initials = post.initials,
                        size = 44.dp,
                        masked = post.anonymous,
                        toneKey = post.avatarTone
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (post.anonymous) post.alias ?: "Anonymous student" else post.author,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (post.anonymous) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = "Anonymous post",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "${post.time} · ${post.tag}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                VibeIconButton(
                    icon = Icons.Outlined.MoreHoriz,
                    contentDescription = "Post safety actions",
                    onClick = onSafety
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpen),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = post.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface
                )

                if (post.customMediaUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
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
                            .height(168.dp)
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
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(scheme.outlineVariant)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (voted) scheme.primary else scheme.surfaceContainerLow,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(
                                1.dp,
                                if (voted) scheme.primary else scheme.outlineVariant,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable(onClick = onVote)
                            .testTag("vote_button_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (voted) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (voted) "Remove upvote" else "Upvote post",
                                tint = if (voted) scheme.onPrimary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            AnimatedContent(
                                targetState = displayVotes,
                                transitionSpec = {
                                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                                },
                                label = "vote_count"
                            ) { count ->
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (voted) scheme.onPrimary else scheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpen)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$totalComments",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onMessage)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MarkChatUnread,
                        contentDescription = "Say hi",
                        tint = scheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Say hi",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
