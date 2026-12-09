package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.SensitivityLevel
import com.example.data.VibePost
import com.example.ui.screens.PostCard
import com.example.ui.screens.SensitivityOverlayBox
import com.example.ui.theme.VibeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VibeUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app label in strings xml matches Vibe`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Vibe", context.getString(R.string.app_name))
    }

    @Test
    fun `After-Dark PostCard renders X-style blur overlay until View pill is tapped`() {
        var shouldBlur by mutableStateOf(true)
        var hideClicked = false
        val post = VibePost(
            id = "ad_post_1",
            author = "Quiet Comet",
            initials = "QC",
            body = "Late night hostel rooftop confessions are live.",
            tag = "After-Dark 🌙",
            sensitivityLevel = SensitivityLevel.ADULT_18.key,
            upvotes = 12L,
            commentCount = 3L,
        )

        composeTestRule.setContent {
            VibeTheme {
                PostCard(
                    post = post,
                    voted = false,
                    shouldBlur = shouldBlur,
                    onReveal = { shouldBlur = false },
                    onHideSensitive = {
                        hideClicked = true
                        shouldBlur = true
                    },
                    onVote = {},
                    onOpen = {},
                    onProfile = {},
                    onMessage = {},
                    onSafety = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        // Overlay badge and View button are shown while blurred
        composeTestRule.onNodeWithText("18+ After-Dark").assertIsDisplayed()
        composeTestRule.onNodeWithText("18+ Adult / After-Dark content warning").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reveal_post_ad_post_1").assertIsDisplayed()

        // Tapping View reveals post and surfaces Hide chip
        composeTestRule.onNodeWithTag("reveal_post_ad_post_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("18+ After-Dark · Hide").assertIsDisplayed()
        composeTestRule.onNodeWithText("18+ After-Dark · Hide").performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, hideClicked)
        composeTestRule.onNodeWithTag("reveal_post_ad_post_1").assertIsDisplayed()
    }

    @Test
    fun `Distressing SensitivityOverlayBox reveals only after explicit tap`() {
        var revealed = false
        var blur by mutableStateOf(true)
        composeTestRule.setContent {
            VibeTheme {
                SensitivityOverlayBox(
                    postId = "distress_1",
                    sensitivity = SensitivityLevel.DISTRESSING,
                    shouldBlur = blur,
                    onReveal = {
                        revealed = true
                        blur = false
                    },
                    onOpen = {},
                ) {
                    androidx.compose.material3.Text("Heavy exam burnout thread")
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mental health / heavy").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reveal_post_distress_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, revealed)
        composeTestRule.onNodeWithText("Heavy exam burnout thread").assertIsDisplayed()
    }

    @Test
    fun `DiscoverProfileCard renders compatibility badge and toggles connect state`() {
        var pending by mutableStateOf(false)
        val student = com.example.data.SeedData.STUDENTS.first()
        composeTestRule.setContent {
            VibeTheme {
                com.example.ui.screens.DiscoverProfileCard(
                    student = student,
                    sharedScore = 2,
                    compatibilityPercent = 82,
                    activeVibeTitle = "Library 3rd floor Systems sprint",
                    activeVibeCategory = "Study",
                    requestPending = pending,
                    alreadyConnected = false,
                    onConnect = { pending = true },
                    onReport = {},
                    onBlock = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("82% match").assertIsDisplayed()
        composeTestRule.onNodeWithText("Request connection").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discover_connect_${student.id}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Request pending").assertIsDisplayed()
    }
}
