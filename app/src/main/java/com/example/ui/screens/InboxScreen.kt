package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Conversation
import com.example.data.RevealStage
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton

@Composable
fun InboxScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
    onOpenConversation: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val visibleConversations = remember(state.conversations, state.blockedIds) {
        state.conversations.filter { !state.isConversationBlocked(it) }
    }
    val messagesList = remember(visibleConversations) {
        visibleConversations.filter { it.accepted }
    }
    val requestsList = remember(visibleConversations) {
        visibleConversations.filter { !it.accepted }
    }
    val anonRequests = state.pendingAnonRequests
    val totalRequestsBadge = requestsList.size + anonRequests.size
    val activeList = if (state.inboxMode == "Requests") requestsList else messagesList

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = stringResource(R.string.inbox_title),
                    eyebrow = stringResource(R.string.inbox_eyebrow),
                    subtitle = stringResource(R.string.inbox_subtitle),
                    action = {
                        VibeIconButton(
                            icon = Icons.Outlined.EditNote,
                            contentDescription = "Pick a student to message",
                            accent = true,
                            onClick = { viewModel.setInboxPickerOpen(true) },
                            modifier = Modifier.testTag("inbox_compose_button")
                        )
                    }
                )
            }

            item(key = "segmented_toggle") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Messages", "Requests").forEach { mode ->
                            val selected = state.inboxMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable { viewModel.setInboxMode(mode) }
                                    .testTag("inbox_tab_${mode.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = mode,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant
                                    )
                                    if (mode == "Requests" && totalRequestsBadge > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(scheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$totalRequestsBadge",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = scheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "context_banner") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Context travels with every hello.",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        VibeChip(
                            label = "Pick student",
                            icon = Icons.Rounded.Add,
                            onClick = { viewModel.setInboxPickerOpen(true) },
                            modifier = Modifier.testTag("inbox_new_request_button")
                        )
                    }
                }
            }

            if (state.inboxMode == "Requests" && anonRequests.isNotEmpty()) {
                items(anonRequests, key = { "anon_req_${it.id}" }) { req ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("anon_request_card_${req.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Anonymous post reply · ${req.senderAlias}",
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface
                            )
                            Text(
                                text = req.context,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VibeButton(
                                    label = "Accept",
                                    onClick = {
                                        viewModel.acceptAnonDmRequest(req)
                                        onOpenConversation(req.conversationId)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                VibeButton(
                                    label = "Decline",
                                    variant = VibeButtonVariant.Outline,
                                    onClick = { viewModel.declineAnonDmRequest(req) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (activeList.isEmpty() && !(state.inboxMode == "Requests" && anonRequests.isNotEmpty())) {
                item(key = "empty_inbox") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (state.inboxMode == "Requests") "No pending requests" else "No active conversations yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Tap “Pick student” above, “Say hi” on Pulse, or “Request connection” in Discover.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(activeList, key = { it.id }) { conversation ->
                    ConversationRowCard(
                        conversation = conversation,
                        currentUserId = state.currentUserId,
                        onClick = {
                            viewModel.markConversationRead(conversation.id)
                            onOpenConversation(conversation.id)
                        }
                    )
                }

                if (activeList.size >= 50) {
                    item(key = "load_more_convos") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VibeButton(
                                label = "Load more conversations",
                                variant = VibeButtonVariant.Outline,
                                onClick = { viewModel.loadMoreConversations() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("load_more_convos_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRowCard(
    conversation: Conversation,
    currentUserId: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val masked = conversation.stage == RevealStage.STAGE_1_MASKED
    val title = conversation.visibleDisplayName(currentUserId)
    val isUnread = conversation.isUnreadFor(currentUserId)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("conversation_row_${conversation.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VibeAvatar(
                initials = if (masked) "?" else conversation.initials,
                size = 50.dp,
                masked = masked,
                online = isUnread && conversation.accepted,
                toneKey = conversation.avatarTone
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = conversation.time,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = conversation.context,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = conversation.preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = conversation.stage.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary
                )
            }
            if (isUnread) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant
                )
            }
        }
    }
}
