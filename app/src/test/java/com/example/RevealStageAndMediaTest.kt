package com.example

import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.SeedData
import com.example.data.TelegramStorageRepository
import com.example.data.VibePost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RevealStageAndMediaTest {

    @Test
    fun `reveal stage never auto-unveils by message count and requires mutual consent`() {
        val manyMessages = (1..40).map { i ->
            ChatMessage(
                id = "m$i",
                senderId = if (i % 2 == 0) "uid_a" else "uid_b",
                body = "Message $i",
            )
        }
        val conversation = Conversation(
            id = "conv_1",
            memberUids = listOf("uid_a", "uid_b"),
            initiatorId = "uid_a",
            initiatorName = "Aarav Sharma",
            name = "Ananya Nair",
            alias = "Matcha Circuit",
            messages = manyMessages,
            messagesCount = 40L,
            stageLevel = 1L,
            optInUids = emptyList(),
        )

        // Even with 40 messages, 0 opt-ins stays Stage 1 (masked)
        assertEquals(1L, conversation.computeStageFromOptIns(emptyList()))
        assertTrue(conversation.requiresScreenshotProtection)

        // Single opt-in moves only to Stage 2 (partial), still screenshot-protected
        assertEquals(2L, conversation.computeStageFromOptIns(listOf("uid_a")))
        assertTrue(conversation.copy(stageLevel = 2L).requiresScreenshotProtection)

        // Only mutual consent reaches Stage 3 (unveiled)
        assertEquals(3L, conversation.computeStageFromOptIns(listOf("uid_a", "uid_b")))
    }

    @Test
    fun `screenshot protection stays active on After-Dark and Blind match Stage 3 chats`() {
        val afterDarkStage3 = Conversation(
            id = "conv_ad",
            stageLevel = 3L,
            anonymous = false,
            context = "After-Dark 🌙 thread reply",
        )
        assertTrue(afterDarkStage3.requiresScreenshotProtection)

        val blindMatchStage3 = Conversation(
            id = "conv_bm",
            stageLevel = 3L,
            anonymous = false,
            context = "Blind match 💌 prompt",
        )
        assertTrue(blindMatchStage3.requiresScreenshotProtection)

        val standardStage3 = Conversation(
            id = "conv_std",
            stageLevel = 3L,
            anonymous = false,
            context = "Study buddies hangout",
        )
        assertFalse(standardStage3.requiresScreenshotProtection)
    }

    @Test
    fun `anonymous VibePost strips real UID and identity from public create map`() {
        val post = VibePost(
            id = "post_anon_1",
            body = "Secret library crush confession",
            tag = "Confessions",
            anonymous = true,
            alias = "Neon Chai",
        )
        val map = post.toCreateMap(ownerUid = "secret_real_uid_999", targetCampusId = "iitd")
        assertEquals("anonymous", map["userId"])
        assertEquals("anon", map["authorId"])
        assertEquals("Anonymous student", map["author"])
        assertEquals("?", map["initials"])
        assertFalse(map.values.any { it.toString().contains("secret_real_uid_999") })
    }

    @Test
    fun `normalizeProxyUrl handles plain URLs, markdown brackets, quotes, and endpoint suffixes`() {
        val repo = TelegramStorageRepository()
        val expected = "https://vibe-media-proxy.anand-tr-2005.workers.dev"

        assertEquals(expected, repo.normalizeProxyUrl(expected))
        assertEquals(expected, repo.normalizeProxyUrl("$expected/"))
        assertEquals(expected, repo.normalizeProxyUrl("$expected/health"))
        assertEquals(expected, repo.normalizeProxyUrl("\"$expected/upload\""))
        assertEquals(expected, repo.normalizeProxyUrl("[$expected]($expected)"))
        assertEquals("", repo.normalizeProxyUrl("YOUR_CLOUDFLARE_WORKER_PROXY_URL"))
        assertEquals("", repo.normalizeProxyUrl("not-a-url"))
    }

    @Test
    fun `SeedData starter post and author helpers distinguish starter vs user posts`() {
        val seededStudyPost = VibePost(
            id = "post-study_iitd",
            authorId = "real_uid_123",
            author = "Ananya Nair",
            handle = "ananya.n",
            anonymous = false,
        )
        assertTrue(SeedData.isStarterSeededPostId(seededStudyPost.id))
        assertEquals("ananya", SeedData.resolveSeededAuthor(seededStudyPost)?.id)

        val seededAnonPost = VibePost(
            id = "post-afterdark_iitd",
            authorId = "anon",
            anonymous = true,
            alias = "Midnight Chalk",
        )
        assertTrue(SeedData.isStarterSeededPostId(seededAnonPost.id))
        assertNull(SeedData.resolveSeededAuthor(seededAnonPost))

        val userPost = VibePost(
            id = "post-1765300000123",
            authorId = "real_uid_123",
            author = "Real Student",
            anonymous = false,
        )
        assertFalse(SeedData.isStarterSeededPostId(userPost.id))
        assertNull(SeedData.resolveSeededAuthor(userPost))
    }
}
