package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VibeAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class PolishedPostSuggestion(
    val polishedBody: String,
    val suggestedTag: String,
    val kindnessNote: String,
)

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Streaming(val partialText: String) : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

class VibeAiRepository {

    private val postPolishSchema = Schema.obj(
        properties = mapOf(
            "polishedBody" to Schema.string(description = "Warm, concise campus post text (max 360 chars) keeping the student's authentic voice."),
            "suggestedTag" to Schema.enumeration(
                values = listOf(
                    "Campus life",
                    "Study buddies",
                    "Design + making",
                    "Campus confessions",
                    "Tech projects",
                    "Music"
                ),
                description = "Most fitting Pulse tag for this post."
            ),
            "kindnessNote" to Schema.string(description = "Short 1-line explanation of what improved.")
        )
    )

    private val icebreakersSchema = Schema.obj(
        properties = mapOf(
            "starters" to Schema.array(
                items = Schema.string(description = "One warm, natural first message grounded in the conversation context (max 140 chars)."),
                description = "Exactly 3 tailored campus conversation starters."
            )
        )
    )

    private fun postPolishConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = postPolishSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun icebreakerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = icebreakersSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val polishInstruction = content {
        text(
            "You help university students in the Vibe campus social app refine drafts into warm, clear, low-pressure posts. Keep the student's genuine voice, never sound corporate, and keep the campus vibe respectful."
        )
    }

    private val icebreakerInstruction = content {
        text(
            "You craft thoughtful, low-pressure first messages for college students starting a context-first DM on Vibe. Avoid clichés, keep each starter under 140 characters, and directly reference the shared context."
        )
    }

    private val recapInstruction = content {
        text(
            "You summarize campus discussion threads on Vibe in 2 concise, warm sentences highlighting the main ask/topic and helpful replies."
        )
    }

    private val primaryPolishModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = postPolishConfig(ThinkingLevel.LOW),
            systemInstruction = polishInstruction
        )
    }

    private val fallbackPolishModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = postPolishConfig(ThinkingLevel.MINIMAL),
            systemInstruction = polishInstruction
        )
    }

    private val primaryIcebreakerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = icebreakerConfig(ThinkingLevel.LOW),
            systemInstruction = icebreakerInstruction
        )
    }

    private val fallbackIcebreakerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = icebreakerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = icebreakerInstruction
        )
    }

    private val primaryRecapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = textConfig(ThinkingLevel.LOW),
            systemInstruction = recapInstruction
        )
    }

    private val fallbackRecapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
            systemInstruction = recapInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun polishCampusPost(draftText: String, currentTag: String, campus: String): Result<PolishedPostSuggestion> {
        return try {
            val prompt = buildString {
                append("Campus: ").append(campus).append('\n')
                append("Selected tag: ").append(currentTag).append('\n')
                if (draftText.isBlank()) {
                    append("The student hasn't typed a draft yet. Suggest a friendly, authentic campus post idea that fits the selected tag.")
                } else {
                    append("Draft text: ").append(draftText.trim())
                }
            }
            val jsonString = runWithFallback(primaryPolishModel, fallbackPolishModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }
            val json = JSONObject(jsonString)
            val suggestion = PolishedPostSuggestion(
                polishedBody = json.getString("polishedBody").take(500),
                suggestedTag = json.optString("suggestedTag", currentTag).ifBlank { currentTag },
                kindnessNote = json.optString("kindnessNote", "Refined for clarity and warmth.")
            )
            Result.success(suggestion)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Post polish timed out after fallback attempt", e)
            Result.failure(IllegalStateException("Request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to polish post with Gemini", e)
            Result.failure(e)
        }
    }

    suspend fun suggestIcebreakers(contextText: String, counterpartAlias: String, campus: String): Result<List<String>> {
        return try {
            val prompt = """
                Campus: $campus
                Conversation context: $contextText
                Counterpart displayed name: $counterpartAlias
                Generate 3 tailored, friendly conversation openers.
            """.trimIndent()
            val jsonString = runWithFallback(primaryIcebreakerModel, fallbackIcebreakerModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned empty icebreakers."))
            }
            val json = JSONObject(jsonString)
            val array = json.getJSONArray("starters")
            val starters = (0 until array.length()).map { array.getString(it) }.filter { it.isNotBlank() }
            if (starters.isEmpty()) {
                Result.failure(IllegalStateException("No starters were generated."))
            } else {
                Result.success(starters)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Icebreaker generation timed out after fallback attempt", e)
            Result.failure(IllegalStateException("Icebreaker generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate icebreakers with Gemini", e)
            Result.failure(e)
        }
    }

    fun streamThreadRecap(postBody: String, tag: String, repliesText: List<String>): Flow<AiUiState<String>> = flow {
        emit(AiUiState.Loading)
        try {
            val prompt = buildString {
                append("Post (").append(tag).append("): ").append(postBody).append('\n')
                if (repliesText.isEmpty()) {
                    append("No replies yet. Summarize what kind of reply would be most helpful.")
                } else {
                    append("Replies:\n")
                    repliesText.take(20).forEachIndexed { idx, reply ->
                        append(idx + 1).append(". ").append(reply).append('\n')
                    }
                }
            }
            val fullText = runWithFallback(primaryRecapModel, fallbackRecapModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiUiState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiUiState.Success(fullText))
            } else {
                emit(AiUiState.Error("Gemini returned an empty recap."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Thread recap timed out after fallback attempt", e)
            emit(AiUiState.Error("Recap timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Thread recap streaming failed", e)
            emit(AiUiState.Error(e.localizedMessage ?: "Failed to summarize thread."))
        }
    }
}
