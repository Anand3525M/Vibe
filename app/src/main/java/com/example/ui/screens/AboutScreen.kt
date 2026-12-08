package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.Eyebrow
import com.example.ui.components.GlassCard
import com.example.ui.components.VibeButton
import com.example.ui.components.VibeButtonVariant
import com.example.ui.components.VibeIconButton
import com.example.ui.components.Wordmark

private val aboutReminders = listOf(
    "You sign in with Google via Jetpack Credential Manager. Every post, Vibe, inbox thread, report, and block is stored in Cloud Firestore scoped to your account.",
    "College email checks (.edu or @coet.in) validate domain formatting locally to unlock the campus badge; no external university SSO directory is queried.",
    "Masked aliases in the feed and anonymous DMs protect display identity inside your workspace while preserving moderation tracking.",
    "Report and block controls write directly to Firestore's moderation queue, demonstrating the 3-distinct-reports auto-hide threshold and state locks.",
    "Messages and 3-stage progressive identity reveals sync in real time with Cloud Firestore and support Gemini-powered icebreakers and post polish via Firebase AI Logic + App Check.",
    "Photo Picker selections use Android's zero-permission system picker; Vibes expire automatically after their 1–24 hour window."
)

@Composable
fun AboutScreen(onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Wordmark(compact = true)
                VibeIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close prototype information",
                    onClick = onClose,
                    modifier = Modifier.testTag("close_about_button")
                )
            }

            Column(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Eyebrow("ABOUT THE PROTOTYPE")
                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = scheme.onSurface
                )
                Text(
                    text = stringResource(R.string.about_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurfaceVariant
                )
            }

            aboutReminders.forEachIndexed { index, reminder ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = reminder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            VibeButton(
                label = "Back to Vibe",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                variant = VibeButtonVariant.Tonal,
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 24.dp)
                    .testTag("back_from_about_button")
            )
        }
    }
}
