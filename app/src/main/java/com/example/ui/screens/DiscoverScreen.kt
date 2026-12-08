package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SeedData
import com.example.data.StudentProfile
import com.example.ui.SafetyTarget
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.VibeIconButton
import com.example.ui.theme.LocalVibeColors

@Composable
fun DiscoverScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
    onOpenAbout: () -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val discoverFilters = remember { listOf("All", "Shared interests", "1st year", "2nd year", "3rd year", "4th year", "Graduate") }

    val visibleStudents = remember(state.discoverableStudents, state.discoverFilter, state.profile.interests) {
        state.discoverableStudents
            .filter { student ->
                when (state.discoverFilter) {
                    "All" -> true
                    "Shared interests" -> state.sharedInterestScore(student) > 0
                    else -> student.year.equals(state.discoverFilter, ignoreCase = true)
                }
            }
            .sortedByDescending { state.sharedInterestScore(it) }
    }

    val pendingStudentIds = remember(state.conversations) {
        state.conversations
            .filter { !it.accepted }
            .flatMap { listOf(it.participantId) + it.memberUids }
            .toSet()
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
                    title = stringResource(R.string.discover_title),
                    eyebrow = "STAGE 1 · MASKED PROFILES",
                    subtitle = stringResource(R.string.discover_subtitle),
                    onAbout = onOpenAbout
                )
            }

            item(key = "filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(discoverFilters, key = { it }) { filter ->
                        VibeChip(
                            label = filter,
                            selected = state.discoverFilter == filter,
                            onClick = { viewModel.setDiscoverFilter(filter) }
                        )
                    }
                }
            }

            if (visibleStudents.isEmpty()) {
                item(key = "empty_discover") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("No profiles match right now", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                            Text(
                                text = "Email and student IDs are always hidden from discovery. Try switching back to All.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                            VibeButton(
                                label = "Show all profiles",
                                variant = VibeButtonVariant.Tonal,
                                onClick = { viewModel.setDiscoverFilter("All") }
                            )
                        }
                    }
                }
            } else {
                items(visibleStudents, key = { it.id }) { student ->
                    val score = state.sharedInterestScore(student)
                    val activeVibe = state.vibes.firstOrNull { it.authorId == student.id }
                    val requestPending = student.id in pendingStudentIds
                    val alreadyConnected = state.conversations.any {
                        (it.participantId == student.id || student.id in it.memberUids) && it.accepted
                    }

                    DiscoverProfileCard(
                        student = student,
                        sharedScore = score,
                        activeVibeTitle = activeVibe?.title,
                        activeVibeCategory = activeVibe?.category,
                        requestPending = requestPending,
                        alreadyConnected = alreadyConnected,
                        onConnect = {
                            if (alreadyConnected) {
                                val existing = state.conversations.firstOrNull {
                                    (it.participantId == student.id || student.id in it.memberUids) && it.accepted
                                }
                                if (existing != null) onOpenConversation(existing.id)
                            } else {
                                viewModel.requestDiscoveryConnection(student)
                            }
                        },
                        onReport = {
                            viewModel.openSafety(
                                SafetyTarget(
                                    kind = "profile",
                                    entityId = student.id,
                                    displayName = student.pseudonym,
                                    preview = "${student.major} · ${student.year}"
                                )
                            )
                        },
                        onBlock = {
                            viewModel.confirmBlock(
                                SafetyTarget(
                                    kind = "profile",
                                    entityId = student.id,
                                    displayName = student.pseudonym
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverProfileCard(
    student: StudentProfile,
    sharedScore: Int,
    activeVibeTitle: String?,
    activeVibeCategory: String?,
    requestPending: Boolean,
    alreadyConnected: Boolean,
    onConnect: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("discover_card_${student.id}"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VibeAvatar(
                    initials = student.initials,
                    size = 56.dp,
                    masked = true,
                    toneKey = student.avatarTone
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = student.pseudonym,
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${student.major} · ${student.year}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VibeIconButton(
                        icon = Icons.Outlined.Flag,
                        contentDescription = "Report ${student.pseudonym}",
                        onClick = onReport
                    )
                    VibeIconButton(
                        icon = Icons.Outlined.Block,
                        contentDescription = "Block ${student.pseudonym}",
                        onClick = onBlock
                    )
                }
            }

            if (sharedScore > 0) {
                Eyebrow("Shared interest score · $sharedScore")
            }

            if (!activeVibeTitle.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(1.dp, vibeColors.glassBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(activeVibeTitle, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                        Text(activeVibeCategory ?: "Active Vibe", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
            }

            if (student.lookingFor.isNotBlank()) {
                Text(
                    text = "Looking for: ${student.lookingFor}",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary
                )
            }

            Text(
                text = "Interests: ${student.interests.joinToString(" · ")}",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )

            VibeButton(
                label = when {
                    alreadyConnected -> "Open conversation"
                    requestPending -> "Request pending"
                    else -> "Request connection"
                },
                icon = if (requestPending) Icons.Outlined.Schedule else Icons.AutoMirrored.Outlined.Send,
                variant = if (requestPending) VibeButtonVariant.Tonal else VibeButtonVariant.Primary,
                enabled = !requestPending,
                onClick = onConnect,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_connect_${student.id}")
            )
        }
    }
}
