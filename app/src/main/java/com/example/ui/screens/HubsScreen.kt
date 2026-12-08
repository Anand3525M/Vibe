package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Hub
import com.example.data.SeedData
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.theme.LocalVibeColors

fun hubIconFor(key: String): ImageVector = when (key) {
    "code" -> Icons.Outlined.Code
    "music" -> Icons.Outlined.MusicNote
    "sports" -> Icons.Outlined.SportsBasketball
    "flash" -> Icons.Outlined.FlashOn
    "gaming" -> Icons.Outlined.SportsEsports
    "masked" -> Icons.Outlined.VisibilityOff
    else -> Icons.Outlined.Group
}

@Composable
fun HubsScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
    onOpenHub: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val filteredHubs = remember(state.hubs, state.hubCategory, state.hubSearch) {
        val q = state.hubSearch.trim()
        state.hubs.filter { hub ->
            val catMatch = state.hubCategory == "All" || hub.category.equals(state.hubCategory, ignoreCase = true)
            val queryMatch = q.isBlank() ||
                hub.name.contains(q, ignoreCase = true) ||
                hub.description.contains(q, ignoreCase = true) ||
                hub.pinnedEvent.contains(q, ignoreCase = true)
            catMatch && queryMatch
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
                    title = stringResource(R.string.hubs_title),
                    eyebrow = stringResource(R.string.hubs_eyebrow),
                    subtitle = stringResource(R.string.hubs_subtitle),
                    action = {
                        VibeChip(
                            label = "New Hub",
                            icon = Icons.Rounded.Add,
                            onClick = { viewModel.setHubComposerOpen(true) },
                            modifier = Modifier.testTag("new_hub_button")
                        )
                    }
                )
            }

            item(key = "search_and_categories") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.hubSearch,
                        onValueChange = { viewModel.setHubSearch(it) },
                        placeholder = { Text("Search campus hubs") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (state.hubSearch.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setHubSearch("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        tint = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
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
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("hub_search_input")
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SeedData.HUB_CATEGORIES, key = { it }) { cat ->
                            VibeChip(
                                label = cat,
                                selected = state.hubCategory == cat,
                                onClick = { viewModel.setHubCategory(cat) }
                            )
                        }
                    }

                    SectionHeading(
                        title = "Made for your interests",
                        detail = "${state.joinedHubIds.size} joined · tap in to explore",
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                    )
                }
            }

            if (filteredHubs.isEmpty()) {
                item(key = "empty_hubs") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("No hubs match that filter", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                            Text("Clear your search or switch back to All categories.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            VibeButton(
                                label = "Reset filters",
                                variant = VibeButtonVariant.Tonal,
                                onClick = {
                                    viewModel.setHubSearch("")
                                    viewModel.setHubCategory("All")
                                }
                            )
                        }
                    }
                }
            } else {
                items(filteredHubs, key = { it.id }) { hub ->
                    val joined = (state.currentUserId in hub.memberUids) || (hub.id in state.joinedHubIds)
                    HubCard(
                        hub = hub,
                        joined = joined,
                        onOpen = { onOpenHub(hub.id) },
                        onToggle = { viewModel.toggleHub(hub) }
                    )
                }

                if (state.canLoadMoreHubs) {
                    item(key = "load_more_hubs") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VibeButton(
                                label = "Load more hubs",
                                variant = VibeButtonVariant.Outline,
                                onClick = { viewModel.loadMoreHubs() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("load_more_hubs_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HubCoverBox(
    cover: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerHigh)
    ) {
        if (cover != null) {
            val drawableRes = when (cover) {
                "study" -> R.drawable.img_campus_study
                "event" -> R.drawable.img_campus_showcase
                else -> R.drawable.img_campus_community
            }
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.25f), vibeColors.scrim.copy(alpha = 0.72f))
                        )
                    )
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = scheme.surfaceContainerHigh)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.25f, size.height * 0.25f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.25f),
                    radius = size.width * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.tertiary.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.85f),
                        radius = size.width * 0.55f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.85f),
                    radius = size.width * 0.55f
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            content = content
        )
    }
}

@Composable
private fun HubCard(
    hub: Hub,
    joined: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("hub_card_${hub.id}"),
        contentPadding = PaddingValues(0.dp)
    ) {
        HubCoverBox(
            cover = hub.cover,
            modifier = Modifier
                .height(156.dp)
                .clickable(onClick = onOpen)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(vibeColors.glassFill)
                        .border(1.dp, vibeColors.glassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = hubIconFor(hub.iconKey),
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(vibeColors.glassFill)
                        .border(1.dp, vibeColors.glassBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(scheme.primary)
                    )
                    Text(
                        text = "${hub.active} active",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = hub.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onPrimaryContainer
                )
                Text(
                    text = hub.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = hub.description,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant
            )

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
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "${hub.pinnedEvent} · ${hub.eventTime}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Group,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${hub.members} members",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                VibeButton(
                    label = if (joined) "Joined" else "Join",
                    variant = if (joined) VibeButtonVariant.Tonal else VibeButtonVariant.Primary,
                    icon = if (joined) Icons.Rounded.Check else Icons.Rounded.Add,
                    onClick = onToggle,
                    modifier = Modifier.testTag("hub_join_button_${hub.id}")
                )
            }
        }
    }
}
