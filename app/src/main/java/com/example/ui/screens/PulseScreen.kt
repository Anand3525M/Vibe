package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CampusVibe
import com.example.data.ContentSafetyGuard
import com.example.data.SeedData
import com.example.data.SensitivityLevel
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
    onOpenMe: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val filteredPosts = remember(state.visiblePosts, state.feedFilter) {
        when (state.feedFilter) {
            "For you" -> state.visiblePosts
            "After-Dark 🌙" -> state.visiblePosts.filter {
                it.tag.contains("dark", ignoreCase = true) ||
                it.tag.contains("confess", ignoreCase = true) ||
                it.tag.contains("nsfw", ignoreCase = true) ||
                it.anonymous
            }
            "Blind match 💌" -> state.visiblePosts.filter {
                it.tag.contains("blind", ignoreCase = true) ||
                it.tag.contains("match", ignoreCase = true) ||
                it.tag.contains("crush", ignoreCase = true) ||
                it.tag.contains("dating", ignoreCase = true)
            }
            "Confessions" -> state.visiblePosts.filter { it.tag.contains("confess", ignoreCase = true) || it.anonymous }
            "Meetups" -> state.visiblePosts.filter {
                !it.isAfterDark && (
                    it.media != null || it.hasAttachableMedia ||
                        it.tag.contains("meetup", ignoreCase = true) ||
                        it.tag.contains("study", ignoreCase = true) ||
                        it.tag.contains("design", ignoreCase = true)
                    )
            }
            else -> state.visiblePosts.filter { it.tag.equals(state.feedFilter, ignoreCase = true) }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = stringResource(R.string.pulse_title),
                    subtitle = stringResource(R.string.pulse_subtitle),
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

            item(key = "filters") {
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

            if (state.feedFilter.contains("After-Dark", ignoreCase = true)) {
                item(key = "after_dark_shield_banner") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "Screenshot protection active",
                                tint = scheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "After-Dark shield active · Screenshots blocked & sensitive posts blurred by default.",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Eyebrow("ACTIVE VIBES · 24H EPHEMERAL")
                            Text(
                                text = "Short-lived plans around campus",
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
                    detail = "${state.profile.campus} · live feed",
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

                if (state.canLoadMorePosts) {
                    item(key = "load_more_posts") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VibeButton(
                                label = "Load older posts",
                                variant = VibeButtonVariant.Outline,
                                onClick = { viewModel.loadMorePosts() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("load_more_posts_button")
                            )
                        }
                    }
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
                .padding(end = 20.dp, bottom = 108.dp)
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
fun CampusPostMedia(
    post: VibePost,
    mediaUrls: Map<String, String>,
    onEnsureMediaUrl: (String?) -> Unit,
    onRefreshMediaUrl: (String?) -> Unit = {},
    heightDp: Int = 184,
) {
    val scheme = MaterialTheme.colorScheme
    var videoDialogUrl by remember { mutableStateOf<String?>(null) }
    var retriedMain by remember(post.telegramFileId) { mutableStateOf(false) }
    var retriedThumb by remember(post.telegramThumbFileId) { mutableStateOf(false) }

    LaunchedEffect(post.telegramFileId, post.telegramThumbFileId) {
        if (!post.telegramFileId.isNullOrBlank()) {
            onEnsureMediaUrl(post.telegramFileId)
        }
        if (!post.telegramThumbFileId.isNullOrBlank()) {
            onEnsureMediaUrl(post.telegramThumbFileId)
        }
    }

    val resolvedMainUrl = post.telegramFileId?.let { mediaUrls[it] } ?: post.customMediaUri
    val resolvedThumbUrl = post.telegramThumbFileId?.let { mediaUrls[it] }
    val isVideo = post.mediaType == "video"

    if (post.hasAttachableMedia) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerHigh)
                .let {
                    if (isVideo && resolvedMainUrl != null) {
                        it.clickable { videoDialogUrl = resolvedMainUrl }
                    } else {
                        it
                    }
                }
        ) {
            if (isVideo) {
                if (resolvedThumbUrl != null) {
                    AsyncImage(
                        model = resolvedThumbUrl,
                        contentDescription = "Campus video thumbnail",
                        contentScale = ContentScale.Crop,
                        onError = {
                            if (!retriedThumb && !post.telegramThumbFileId.isNullOrBlank()) {
                                retriedThumb = true
                                onRefreshMediaUrl(post.telegramThumbFileId)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (resolvedMainUrl == null) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = "Play campus video",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (resolvedMainUrl != null) "Tap to play video" else "Loading video…",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                if (resolvedMainUrl != null) {
                    AsyncImage(
                        model = Uri.parse(resolvedMainUrl),
                        contentDescription = "Attached campus photo",
                        contentScale = ContentScale.Crop,
                        onError = {
                            if (!retriedMain && !post.telegramFileId.isNullOrBlank()) {
                                retriedMain = true
                                onRefreshMediaUrl(post.telegramFileId)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = scheme.primary
                        )
                    }
                }
            }
        }
    } else if (post.media != null) {
        val drawableRes = if (post.media == "study") R.drawable.img_campus_study else R.drawable.img_campus_showcase
        val caption = if (post.media == "study") "Study circle" else "Campus showcase"
        val captionIcon = if (post.media == "study") Icons.Outlined.Book else Icons.Outlined.Explore
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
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
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = captionIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    }

    if (videoDialogUrl != null) {
        Dialog(
            onDismissRequest = { videoDialogUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .padding(16.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setVideoURI(Uri.parse(videoDialogUrl))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(18.dp))
                )
                VibeIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close video player",
                    onClick = { videoDialogUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 24.dp, end = 8.dp)
                )
            }
        }
    }
}

@Composable
fun SensitivityOverlayBox(
    postId: String,
    sensitivity: SensitivityLevel,
    shouldBlur: Boolean,
    onReveal: () -> Unit,
    onOpen: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (!shouldBlur) {
        val clickModifier = if (onOpen != null) {
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpen)
        } else {
            Modifier
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickModifier),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 196.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerHigh)
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .blur(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(scheme.surfaceContainerLowest.copy(alpha = 0.80f))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = scheme.primaryContainer,
            ) {
                Text(
                    text = sensitivity.badgeLabel.ifBlank { "Sensitive" },
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = sensitivity.overlayTitle.ifBlank { "Content warning" },
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (sensitivity.overlaySubtitle.isNotBlank()) {
                Text(
                    text = sensitivity.overlaySubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = scheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, scheme.primary),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onReveal)
                    .testTag("reveal_post_$postId")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = "View sensitive post",
                        tint = scheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "View",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PostCard(
    post: VibePost,
    voted: Boolean,
    shouldBlur: Boolean = false,
    mediaUrls: Map<String, String> = emptyMap(),
    onEnsureMediaUrl: (String?) -> Unit = {},
    onRefreshMediaUrl: (String?) -> Unit = {},
    onReveal: () -> Unit = {},
    onHideSensitive: () -> Unit = {},
    onVote: () -> Unit,
    onOpen: () -> Unit,
    onProfile: () -> Unit,
    onMessage: () -> Unit,
    onSafety: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val totalComments = remember(post.comments, post.commentCount) {
        post.resolvedCommentCount()
    }
    val effectiveSensitivity = remember(post.sensitivityLevel, post.tag) {
        ContentSafetyGuard.resolveSensitivity(post.sensitivity, post.tag)
    }
    val displayVotes = post.upvotes
    val timeLabel = remember(post.id, post.createdAtMillis, post.time) {
        post.displayTimeLabel()
    }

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
                            text = "$timeLabel · ${post.tag}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (effectiveSensitivity.requiresBlur && !shouldBlur) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = scheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onHideSensitive)
                        ) {
                            Text(
                                text = "${effectiveSensitivity.badgeLabel} · Hide",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    VibeIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = "Post safety actions",
                        onClick = onSafety
                    )
                }
            }

            SensitivityOverlayBox(
                postId = post.id,
                sensitivity = effectiveSensitivity,
                shouldBlur = shouldBlur,
                onReveal = onReveal,
                onOpen = onOpen,
            ) {
                Text(
                    text = post.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface
                )

                CampusPostMedia(
                    post = post,
                    mediaUrls = mediaUrls,
                    onEnsureMediaUrl = onEnsureMediaUrl,
                    onRefreshMediaUrl = onRefreshMediaUrl,
                    heightDp = 176
                )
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
