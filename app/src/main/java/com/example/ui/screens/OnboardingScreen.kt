package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarTone
import com.example.data.SeedData
import com.example.ui.VibeUiState
import com.example.ui.VibeViewModel
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    state: VibeUiState,
    viewModel: VibeViewModel,
    onOpenAbout: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val canContinue = state.campusVerified &&
        state.onboardingInterests.size >= 3 &&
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

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(
                title = stringResource(R.string.onboarding_title),
                eyebrow = stringResource(R.string.onboarding_eyebrow),
                subtitle = stringResource(R.string.onboarding_subtitle),
                onAbout = onOpenAbout
            )

            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Eyebrow("SAMPLE CAMPUS")
                            Text(
                                text = state.onboardingCampus,
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface
                            )
                        }
                        VibeChip(
                            label = "Change",
                            icon = Icons.Outlined.SwapHoriz,
                            onClick = { viewModel.cycleDemoCampus() },
                            modifier = Modifier.testTag("change_campus_button")
                        )
                    }

                    Text(
                        text = "Choose a sample campus for this prototype (.edu or @coet.in).",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )

                    Text("Campus email", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    OutlinedTextField(
                        value = state.onboardingEmail,
                        onValueChange = { viewModel.setOnboardingEmail(it) },
                        placeholder = { Text("you@college.edu or @coet.in") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(20.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_email_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.campusVerified) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                            contentDescription = null,
                            tint = if (state.campusVerified) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (state.campusVerified) "Format accepted · simulated" else "No real verification email is sent.",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    VibeButton(
                        label = if (state.checkingCampus) "Checking…" else if (state.campusVerified) "Verified (.edu / @coet.in)" else "Check campus email",
                        variant = if (state.campusVerified) VibeButtonVariant.Tonal else VibeButtonVariant.Primary,
                        enabled = !state.checkingCampus,
                        onClick = { viewModel.verifyDemoCampus() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verify_campus_button")
                    )
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Eyebrow("YOUR CAMPUS CARD")
                            Text(
                                text = "A few details help people say hello.",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface
                            )
                        }
                        VibeAvatar(
                            initials = initials,
                            size = 48.dp,
                            toneKey = state.onboardingAvatarTone
                        )
                    }

                    Text("Display name", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    OutlinedTextField(
                        value = state.onboardingName,
                        onValueChange = { viewModel.setOnboardingName(it) },
                        placeholder = { Text("Name you want to use") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    Text("Masked pseudonym (Stage 1)", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    OutlinedTextField(
                        value = state.onboardingPseudonym,
                        onValueChange = { viewModel.setOnboardingPseudonym(it) },
                        placeholder = { Text("e.g. Quiet Comet") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_pseudonym_input")
                    )

                    Text("Year of study", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SeedData.YEARS.forEach { yr ->
                            VibeChip(
                                label = yr,
                                selected = state.onboardingYear == yr,
                                onClick = { viewModel.setOnboardingYear(yr) }
                            )
                        }
                    }

                    Text("Branch or major", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    OutlinedTextField(
                        value = state.onboardingMajor,
                        onValueChange = { viewModel.setOnboardingMajor(it) },
                        placeholder = { Text("e.g. Computer Science") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Bio", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    OutlinedTextField(
                        value = state.onboardingBio,
                        onValueChange = { viewModel.setOnboardingBio(it.take(180)) },
                        placeholder = { Text("A small thing you'd love to find on campus…") },
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Avatar tone", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarTone.entries.forEach { tone ->
                            VibeChip(
                                label = tone.label,
                                selected = state.onboardingAvatarTone == tone.key,
                                onClick = { viewModel.setOnboardingAvatarTone(tone.key) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Choose your interests", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                        Text(
                            text = "${state.onboardingInterests.size} selected · 3 min",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SeedData.INTEREST_OPTIONS.forEach { interest ->
                            VibeChip(
                                label = interest,
                                selected = interest in state.onboardingInterests,
                                onClick = { viewModel.toggleOnboardingInterest(interest) },
                                modifier = Modifier.testTag("interest_chip_$interest")
                            )
                        }
                    }
                }
            }

            VibeButton(
                label = "Step into Vibe",
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                enabled = canContinue,
                onClick = { viewModel.completeOnboarding() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("complete_onboarding_button")
            )

            Text(
                text = "Campus email format check is simulated; your workspace syncs to Cloud Firestore under your Google account.",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
