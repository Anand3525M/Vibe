package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AvatarTone
import com.example.data.CampusInfo
import com.example.data.IndianCollegesCatalog
import com.example.data.SeedData
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip
import com.example.ui.components.Wordmark
import com.example.ui.theme.LocalVibeColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 5 })

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    val selectedCampus = remember(state.onboardingCampusId, state.customCampuses) {
        SeedData.campusById(state.onboardingCampusId, state.customCampuses)
    }

    val canContinue = state.onboardingInterests.size >= 3 &&
        state.onboardingName.trim().isNotEmpty()

    val initials = state.onboardingName.trim()
        .split(Regex("\\s+"))
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifBlank { "MR" }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = scheme.surfaceContainerLow,
        unfocusedContainerColor = scheme.surfaceContainerLow,
        focusedBorderColor = scheme.primary,
        unfocusedBorderColor = scheme.outline,
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        focusedPlaceholderColor = scheme.onSurfaceVariant,
        unfocusedPlaceholderColor = scheme.onSurfaceVariant,
    )

    val progressFraction by animateFloatAsState(
        targetValue = (pagerState.currentPage + 1) / 5f,
        label = "onboarding_progress"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Top Wordmark + Step Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Wordmark(compact = true)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vibeColors.glassFill,
                    border = BorderStroke(1.dp, vibeColors.glassBorder)
                ) {
                    Text(
                        text = "Step ${pagerState.currentPage + 1} of 5",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Segmented animated progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(5) { idx ->
                    val filled = idx <= pagerState.currentPage
                    val barColor by animateColorAsState(
                        targetValue = if (filled) vibeColors.seedLime else scheme.surfaceContainerHigh,
                        label = "step_segment_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }

            // 5 Interactive Micro-Slides (no full-page exam form)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("onboarding_pager")
            ) { page ->
                when (page) {
                    0 -> CampusSlide(
                        allCampuses = state.allCampuses,
                        selectedCityCluster = state.onboardingCityCluster,
                        selectedCampusId = state.onboardingCampusId,
                        onSelectCityCluster = { viewModel.setOnboardingCityCluster(it) },
                        onSelectCampus = { id -> viewModel.selectCampus(id) },
                        onOpenAddCollege = { viewModel.setAddCollegeModalOpen(true) }
                    )
                    1 -> EmailVerificationSlide(
                        selectedCampus = selectedCampus,
                        email = state.onboardingEmail,
                        checking = state.checkingCampus,
                        verified = state.campusVerified,
                        googleMatched = state.googleEmailMatchedCampus,
                        fieldColors = fieldColors,
                        onEmailChange = { viewModel.setOnboardingEmail(it) },
                        onVerify = { viewModel.verifyCampusEmailBadge() }
                    )
                    2 -> PersonaStudioSlide(
                        initials = initials,
                        name = state.onboardingName,
                        pseudonym = state.onboardingPseudonym,
                        avatarTone = state.onboardingAvatarTone,
                        fieldColors = fieldColors,
                        onNameChange = { viewModel.setOnboardingName(it) },
                        onPseudonymChange = { viewModel.setOnboardingPseudonym(it) },
                        onShufflePseudonym = { viewModel.shuffleOnboardingPseudonym() },
                        onToneChange = { viewModel.setOnboardingAvatarTone(it) }
                    )
                    3 -> AcademicMoodSlide(
                        year = state.onboardingYear,
                        major = state.onboardingMajor,
                        intent = state.onboardingIntent,
                        lookingFor = state.onboardingLookingFor,
                        bio = state.onboardingBio,
                        fieldColors = fieldColors,
                        onYearChange = { viewModel.setOnboardingYear(it) },
                        onMajorChange = { viewModel.setOnboardingMajor(it) },
                        onIntentChange = { viewModel.setOnboardingIntent(it) },
                        onLookingForChange = { viewModel.setOnboardingLookingFor(it) },
                        onBioChange = { viewModel.setOnboardingBio(it) }
                    )
                    else -> InterestsLaunchSlide(
                        selectedCampus = selectedCampus,
                        selectedInterests = state.onboardingInterests,
                        campusVerified = state.campusVerified,
                        hasName = state.onboardingName.trim().isNotEmpty(),
                        onToggleInterest = { viewModel.toggleOnboardingInterest(it) },
                        onJumpToPersona = {
                            scope.launch { pagerState.animateScrollToPage(2) }
                        }
                    )
                }
            }

            // Pinned Back / Next or Launch Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    VibeButton(
                        label = "Back",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        variant = VibeButtonVariant.Outline,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (pagerState.currentPage < 4) {
                    val stepHint = when (pagerState.currentPage) {
                        0 -> "Next: City & Badge"
                        1 -> if (state.campusVerified) "Next: Vibe persona" else "Continue via City Cluster"
                        2 -> "Next: Branch & mood"
                        else -> "Next: Interests"
                    }
                    VibeButton(
                        label = stepHint,
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("onboarding_next_button")
                    )
                } else {
                    VibeButton(
                        label = if (canContinue) "Enter Campus Live" else "Pick 3+ & add name",
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        enabled = canContinue,
                        onClick = { viewModel.completeOnboarding() },
                        modifier = Modifier
                            .weight(1.6f)
                            .testTag("complete_onboarding_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun CampusSlide(
    allCampuses: List<CampusInfo>,
    selectedCityCluster: String,
    selectedCampusId: String,
    onSelectCityCluster: (String) -> Unit,
    onSelectCampus: (String) -> Unit,
    onOpenAddCollege: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    val clusterFilters = remember {
        listOf("All India") + IndianCollegesCatalog.CITY_CLUSTERS
    }
    val filteredCampuses = remember(allCampuses, searchQuery, selectedCityCluster) {
        val q = searchQuery.trim()
        allCampuses.filter { campus ->
            val clusterOk = selectedCityCluster == "All India" ||
                selectedCityCluster == "All India Campus Cluster" ||
                campus.cityCluster.equals(selectedCityCluster, ignoreCase = true)
            val queryOk = q.isBlank() ||
                campus.name.contains(q, ignoreCase = true) ||
                campus.location.contains(q, ignoreCase = true) ||
                campus.cityCluster.contains(q, ignoreCase = true) ||
                campus.domain.contains(q, ignoreCase = true)
            clusterOk && queryOk
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow("SLIDE 1 · PAN-INDIA CAMPUS DIRECTORY")
            Text(
                text = "Pick your college or city cluster.",
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface
            )
            Text(
                text = "1,000+ Indian institutions synced — or add your college in 5 seconds.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search college name, city, state…") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campus_search_input"),
            shape = RoundedCornerShape(14.dp),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(clusterFilters, key = { it }) { cluster ->
                VibeChip(
                    label = cluster,
                    selected = selectedCityCluster == cluster,
                    onClick = { onSelectCityCluster(cluster) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(filteredCampuses, key = { it.id }) { campus ->
                val selected = campus.id == selectedCampusId
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) scheme.primary else scheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectCampus(campus.id) }
                        .testTag("campus_option_${campus.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (selected) scheme.primary else scheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = campus.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val domainSuffix = if (campus.domain.isNotBlank()) " · @${campus.domain}" else ""
                            Text(
                                text = "${campus.location} · ${campus.cityCluster}$domainSuffix",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected campus",
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item(key = "add_custom_college_cta") {
                VibeButton(
                    label = "Can’t find your college? Add it",
                    variant = VibeButtonVariant.Tonal,
                    onClick = onOpenAddCollege,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("open_add_college_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmailVerificationSlide(
    selectedCampus: CampusInfo,
    email: String,
    checking: Boolean,
    verified: Boolean,
    googleMatched: Boolean,
    fieldColors: TextFieldColors,
    onEmailChange: (String) -> Unit,
    onVerify: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow("SLIDE 2 · CITY CLUSTER + OPTIONAL BADGE")
            Text(
                text = "Join instantly via City Cluster.",
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface
            )
            Text(
                text = "Most Indian colleges don’t issue .edu emails — your ${selectedCampus.cityCluster} cluster is unlocked right away.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = vibeColors.seedLime,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${selectedCampus.cityCluster} Cluster · Enabled ✓",
                        style = MaterialTheme.typography.titleMedium,
                        color = vibeColors.seedLime
                    )
                    Text(
                        text = "${selectedCampus.name} · No college email required to post, match, or chat.",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (googleMatched && verified) {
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
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Badge matched from your Google account",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Optional: Verify College Badge (.ac.in · .edu.in · .edu)",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = {
                        Text(
                            if (selectedCampus.domain.isNotBlank()) "Optional: you@${selectedCampus.domain}"
                            else "Optional: student@college.ac.in"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_email_input")
                )

                val quickDomains = listOfNotNull(
                    selectedCampus.domain.takeIf { it.isNotBlank() },
                    "iitd.ac.in",
                    "du.ac.in"
                ).distinct()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickDomains.forEach { domain ->
                        VibeChip(
                            label = "@$domain",
                            selected = email.endsWith("@$domain", ignoreCase = true),
                            onClick = {
                                val local = email.substringBefore("@").ifBlank { "student" }
                                onEmailChange("$local@$domain")
                            }
                        )
                    }
                }

                VibeButton(
                    label = if (checking) "Checking…" else if (verified) "Verified College Badge ✓" else "Verify Badge (Optional)",
                    variant = if (verified) VibeButtonVariant.Tonal else VibeButtonVariant.Outline,
                    enabled = !checking,
                    onClick = onVerify,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_campus_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonaStudioSlide(
    initials: String,
    name: String,
    pseudonym: String,
    avatarTone: String,
    fieldColors: TextFieldColors,
    onNameChange: (String) -> Unit,
    onPseudonymChange: (String) -> Unit,
    onShufflePseudonym: () -> Unit,
    onToneChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow("SLIDE 3 · VIBE PERSONA")
            Text(
                text = "Design your campus card.",
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface
            )
        }

        // Live updating card preview
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VibeAvatar(
                    initials = initials,
                    size = 52.dp,
                    toneKey = avatarTone
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = name.ifBlank { "Your Name" },
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Stage 1 mask: ${pseudonym.ifBlank { "Quiet Comet" }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Display name", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text("Name shown after mutual consent") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Masked pseudonym (Discover & Confessions)", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            OutlinedTextField(
                value = pseudonym,
                onValueChange = onPseudonymChange,
                placeholder = { Text("e.g. Quiet Comet") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = onShufflePseudonym) {
                        Icon(
                            imageVector = Icons.Outlined.Casino,
                            contentDescription = "Shuffle pseudonym",
                            tint = scheme.primary
                        )
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_pseudonym_input")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Avatar glow tone", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarTone.entries.forEach { tone ->
                    val selected = avatarTone == tone.key
                    val dotColor = when (tone) {
                        AvatarTone.VIOLET -> scheme.primary
                        AvatarTone.DEEP -> scheme.primaryContainer
                        AvatarTone.SLATE -> scheme.surfaceContainerHighest
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (selected) scheme.primary else scheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToneChange(tone.key) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.dp, scheme.outline, CircleShape)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tone.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicMoodSlide(
    year: String,
    major: String,
    intent: String,
    lookingFor: String,
    bio: String,
    fieldColors: TextFieldColors,
    onYearChange: (String) -> Unit,
    onMajorChange: (String) -> Unit,
    onIntentChange: (String) -> Unit,
    onLookingForChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val intentChoices = remember { SeedData.INTENT_OPTIONS.filter { it != "All" } }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow("SLIDE 4 · INTENT & CONTEXT")
            Text(
                text = "Quick campus snapshot.",
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Primary Vibe intent", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                intentChoices.forEach { option ->
                    VibeChip(
                        label = option,
                        selected = intent.equals(option, ignoreCase = true),
                        onClick = { onIntentChange(option) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Year of study", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeedData.YEARS.take(5).forEach { yr ->
                    VibeChip(
                        label = yr,
                        selected = year == yr,
                        onClick = { onYearChange(yr) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Branch or major", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            OutlinedTextField(
                value = major,
                onValueChange = onMajorChange,
                placeholder = { Text("e.g. Computer Science") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeedData.MAJOR_SUGGESTIONS.take(3).forEach { suggestion ->
                    VibeChip(
                        label = suggestion,
                        selected = major.equals(suggestion, ignoreCase = true),
                        onClick = { onMajorChange(suggestion) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = lookingFor,
            onValueChange = { onLookingForChange(it.take(160)) },
            placeholder = { Text("Looking for: chai walks, startups, blind match…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_looking_for_input")
        )

        OutlinedTextField(
            value = bio,
            onValueChange = { onBioChange(it.take(180)) },
            placeholder = { Text("1-line bio (optional)…") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InterestsLaunchSlide(
    selectedCampus: CampusInfo,
    selectedInterests: Set<String>,
    campusVerified: Boolean,
    hasName: Boolean,
    onToggleInterest: (String) -> Unit,
    onJumpToPersona: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val readyCount = selectedInterests.size

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow("SLIDE 5 · MATCHING & LAUNCH")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pick 3+ interests.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (readyCount >= 3) vibeColors.seedLime.copy(alpha = 0.18f) else scheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (readyCount >= 3) vibeColors.seedLime else scheme.outline)
                ) {
                    Text(
                        text = if (readyCount >= 3) "$readyCount unlocked ✓" else "$readyCount / 3 needed",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (readyCount >= 3) vibeColors.seedLime else scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Text(
                text = "Used to rank shared campus Vibes, Hubs, and Blind Match compatibility.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeedData.INTEREST_OPTIONS.forEach { interest ->
                    VibeChip(
                        label = interest,
                        selected = interest in selectedInterests,
                        onClick = { onToggleInterest(interest) },
                        modifier = Modifier.testTag("interest_chip_$interest")
                    )
                }
            }
        }

        if (!hasName) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add a display name in Slide 3 before entering.",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.error
                    )
                    VibeButton(
                        label = "Go to display name (Slide 3)",
                        variant = VibeButtonVariant.Tonal,
                        onClick = onJumpToPersona,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            val badgeNote = if (campusVerified) "Verified College Badge" else "${selectedCampus.cityCluster} Cluster"
            Text(
                text = "All set for ${selectedCampus.name} ($badgeNote). Your email stays private.",
                style = MaterialTheme.typography.labelMedium,
                color = vibeColors.seedLime,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
