package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class TelegramUploadResult(
    val fileId: String,
    val thumbFileId: String?,
    val messageId: Long,
    val mediaType: String, // "image" | "video"
)

class TelegramStorageRepository {
    companion object {
        const val MAX_PHOTO_BYTES = 10L * 1024L * 1024L
        const val MAX_VIDEO_BYTES = 20L * 1024L * 1024L
        private const val URL_CACHE_TTL_MS = 45L * 60L * 1000L
        private const val PLACEHOLDER_TOKEN = "YOUR_TELEGRAM_BOT_TOKEN"
        private const val PLACEHOLDER_CHAT_ID = "YOUR_TELEGRAM_CHANNEL_OR_CHAT_ID"
    }

    private data class CachedFileUrl(
        val url: String,
        val cachedAtMillis: Long,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val resolvedUrlCache = ConcurrentHashMap<String, CachedFileUrl>()

    private fun botToken(): String = BuildConfig.TELEGRAM_BOT_TOKEN.trim()
    private fun rawChatId(): String = BuildConfig.TELEGRAM_CHAT_ID.trim()

    fun normalizeChatId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("https://t.me/") || trimmed.startsWith("http://t.me/") || trimmed.startsWith("t.me/")) {
            val path = trimmed.substringAfter("t.me/").trim('/')
            if (path.startsWith("+") || path.startsWith("joinchat/")) {
                return trimmed
            }
            return if (path.isNotBlank()) "@$path" else trimmed
        }
        if (trimmed.startsWith("-") || (trimmed.isNotEmpty() && trimmed.all { it.isDigit() })) {
            return trimmed
        }
        if (!trimmed.startsWith("@") && !trimmed.contains("/") && !trimmed.contains(" ") && trimmed.length in 3..64) {
            return "@$trimmed"
        }
        return trimmed
    }

    fun chatId(): String = normalizeChatId(rawChatId())

    fun isConfigured(): Boolean {
        val token = botToken()
        val chat = chatId()
        return token.isNotBlank() &&
            chat.isNotBlank() &&
            token != PLACEHOLDER_TOKEN &&
            chat != PLACEHOLDER_CHAT_ID
    }

    suspend fun verifyConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Telegram storage secrets are not configured in AI Studio Secrets.")
            )
        }
        val token = botToken()
        val targetChatId = chatId()
        var botHandle = ""

        try {
            val meUrl = URL("https://api.telegram.org/bot$token/getMe")
            val meConn = (meUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
            }
            val meCode = meConn.responseCode
            val meBody = (if (meCode in 200..299) meConn.inputStream else meConn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            meConn.disconnect()

            if (meCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Telegram bot token verification failed (HTTP $meCode). Check TELEGRAM_BOT_TOKEN.")
                )
            }
            val meJson = json.parseToJsonElement(meBody).jsonObject
            if (meJson["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                val desc = meJson["description"]?.jsonPrimitive?.content ?: "Unauthorized"
                return@withContext Result.failure(IllegalStateException("Telegram Bot rejected: $desc"))
            }
            val meResult = meJson["result"]?.jsonObject
            botHandle = meResult?.get("username")?.jsonPrimitive?.content?.let { "@$it" } ?: "Bot"
        } catch (e: Exception) {
            return@withContext Result.failure(IllegalStateException("Could not reach Telegram API: ${e.localizedMessage}"))
        }

        try {
            val encodedChat = URLEncoder.encode(targetChatId, "UTF-8")
            val chatUrl = URL("https://api.telegram.org/bot$token/getChat?chat_id=$encodedChat")
            val chatConn = (chatUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
            }
            val chatCode = chatConn.responseCode
            val chatBody = (if (chatCode in 200..299) chatConn.inputStream else chatConn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            chatConn.disconnect()

            val chatJson = runCatching { json.parseToJsonElement(chatBody).jsonObject }.getOrNull()
            val chatOk = chatJson?.get("ok")?.jsonPrimitive?.booleanOrNull == true
            if (chatCode in 200..299 && chatOk) {
                val chatTitle = chatJson["result"]?.jsonObject?.get("title")?.jsonPrimitive?.content
                    ?: targetChatId
                return@withContext Result.success("Connected! $botHandle has access to '$chatTitle'.")
            } else {
                val desc = chatJson?.get("description")?.jsonPrimitive?.content
                val hint = when {
                    desc?.contains("chat not found", ignoreCase = true) == true ->
                        "$botHandle verified, but chat '$targetChatId' was not found. Add the bot as an Administrator to your channel."
                    targetChatId.contains("t.me/+") || targetChatId.contains("joinchat") ->
                        "$botHandle verified, but invite link was provided. Use numeric channel ID (-100...) or @public_handle."
                    !desc.isNullOrBlank() ->
                        "$botHandle verified, but channel error: $desc"
                    else ->
                        "$botHandle verified, but cannot access chat '$targetChatId' (HTTP $chatCode)."
                }
                return@withContext Result.failure(IllegalStateException(hint))
            }
        } catch (e: Exception) {
            return@withContext Result.success("$botHandle verified. Note: chat check timed out (${e.localizedMessage}).")
        }
    }

    fun inspectMedia(context: Context, uri: Uri): Pair<Boolean, Long> {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val isVideo = mime.startsWith("video/")
        val sizeBytes = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
            } else {
                0L
            }
        } ?: 0L
        return isVideo to sizeBytes
    }

    suspend fun uploadMedia(
        context: Context,
        uri: Uri,
        caption: String,
    ): Result<TelegramUploadResult> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Telegram storage secrets are not configured in AI Studio Secrets.")
            )
        }

        val token = botToken()
        val targetChatId = chatId()
        val (isVideo, queriedSize) = inspectMedia(context, uri)
        val capBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_PHOTO_BYTES
        if (queriedSize > capBytes) {
            val mb = if (isVideo) 20 else 10
            return@withContext Result.failure(
                IllegalArgumentException("${if (isVideo) "Video" else "Photo"} exceeds the $mb MB Telegram Bot API limit.")
            )
        }

        val mime = context.contentResolver.getType(uri)
            ?.takeIf { it.isNotBlank() }
            ?: if (isVideo) "video/mp4" else "image/jpeg"
        val ext = when {
            isVideo && mime.contains("webm") -> "webm"
            isVideo -> "mp4"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }

        val endpoint = if (isVideo) "sendVideo" else "sendPhoto"
        val fieldName = if (isVideo) "video" else "photo"
        val boundary = "----VibeBoundary${UUID.randomUUID()}"
        val lineEnd = "\r\n"

        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.telegram.org/bot$token/$endpoint")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doInput = true
                doOutput = true
                useCaches = false
                connectTimeout = 20_000
                readTimeout = 90_000
                setChunkedStreamingMode(64 * 1024)
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            DataOutputStream(BufferedOutputStream(connection.outputStream)).use { out ->
                fun writeFormField(name: String, value: String) {
                    out.writeBytes("--$boundary$lineEnd")
                    out.writeBytes("Content-Disposition: form-data; name=\"$name\"$lineEnd$lineEnd")
                    out.write(value.toByteArray(Charsets.UTF_8))
                    out.writeBytes(lineEnd)
                }

                writeFormField("chat_id", targetChatId)
                if (caption.isNotBlank()) {
                    writeFormField("caption", caption.take(900))
                }
                if (isVideo) {
                    writeFormField("supports_streaming", "true")
                }

                out.writeBytes("--$boundary$lineEnd")
                out.writeBytes(
                    "Content-Disposition: form-data; name=\"$fieldName\"; filename=\"vibe_media.$ext\"$lineEnd"
                )
                out.writeBytes("Content-Type: $mime$lineEnd$lineEnd")

                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to read selected media file."))

                input.use { stream ->
                    val buffer = ByteArray(16 * 1024)
                    var totalWritten = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        totalWritten += read
                        if (totalWritten > capBytes) {
                            val mb = if (isVideo) 20 else 10
                            return@withContext Result.failure(
                                IllegalArgumentException("${if (isVideo) "Video" else "Photo"} exceeds the $mb MB Telegram Bot API limit.")
                            )
                        }
                        out.write(buffer, 0, read)
                    }
                }

                out.writeBytes(lineEnd)
                out.writeBytes("--$boundary--$lineEnd")
                out.flush()
            }

            val code = connection.responseCode
            val bodyText = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()

            val root = runCatching { json.parseToJsonElement(bodyText).jsonObject }.getOrNull()
            val rawDesc = root?.get("description")?.jsonPrimitive?.content

            if (code !in 200..299) {
                val friendly = when {
                    rawDesc?.contains("chat not found", ignoreCase = true) == true ->
                        "Chat not found. Add your bot as an Administrator to the channel ($targetChatId)."
                    rawDesc?.contains("bot was blocked", ignoreCase = true) == true ->
                        "The Telegram bot was blocked by the destination chat ($targetChatId)."
                    rawDesc?.contains("Unauthorized", ignoreCase = true) == true ->
                        "Telegram bot token is unauthorized. Check TELEGRAM_BOT_TOKEN in Secrets."
                    targetChatId.contains("t.me/+") || targetChatId.contains("joinchat") ->
                        "Private invite links cannot be used directly as chat_id. Use numeric ID (-100...) or @public_handle."
                    !rawDesc.isNullOrBlank() ->
                        "Telegram upload failed (HTTP $code): $rawDesc"
                    else ->
                        "Telegram upload failed (HTTP $code). Verify bot permissions and chat ID."
                }
                return@withContext Result.failure(IllegalStateException(friendly))
            }

            if (root == null) {
                return@withContext Result.failure(IllegalStateException("Empty Telegram response."))
            }

            val ok = root["ok"]?.jsonPrimitive?.booleanOrNull == true
            if (!ok) {
                val desc = rawDesc ?: "Telegram rejected media upload."
                return@withContext Result.failure(IllegalStateException(desc))
            }

            val resultObj = root["result"]?.jsonObject
                ?: return@withContext Result.failure(IllegalStateException("Missing Telegram result payload."))
            val messageId = resultObj["message_id"]?.jsonPrimitive?.longOrNull ?: 0L

            if (isVideo) {
                val videoObj = resultObj["video"]?.jsonObject
                    ?: resultObj["document"]?.jsonObject
                    ?: return@withContext Result.failure(IllegalStateException("Telegram did not return a video file_id."))
                val fileId = videoObj["file_id"]?.jsonPrimitive?.content.orEmpty()
                val thumbId = (videoObj["thumbnail"] ?: videoObj["thumb"])
                    ?.jsonObject
                    ?.get("file_id")
                    ?.jsonPrimitive
                    ?.content
                if (fileId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty Telegram video file_id."))
                }
                Result.success(
                    TelegramUploadResult(
                        fileId = fileId,
                        thumbFileId = thumbId,
                        messageId = messageId,
                        mediaType = "video",
                    )
                )
            } else {
                val photos = resultObj["photo"]?.jsonArray
                val bestPhoto = photos?.lastOrNull()?.jsonObject
                val fileId = bestPhoto?.get("file_id")?.jsonPrimitive?.content
                    ?: resultObj["document"]?.jsonObject?.get("file_id")?.jsonPrimitive?.content
                    ?: ""
                if (fileId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty Telegram photo file_id."))
                }
                Result.success(
                    TelegramUploadResult(
                        fileId = fileId,
                        thumbFileId = null,
                        messageId = messageId,
                        mediaType = "image",
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Telegram media upload failed."))
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun resolveFileUrl(fileId: String): Result<String> = withContext(Dispatchers.IO) {
        if (fileId.isBlank() || !isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Telegram media resolution unavailable."))
        }

        val now = System.currentTimeMillis()
        val cached = resolvedUrlCache[fileId]
        if (cached != null && now - cached.cachedAtMillis < URL_CACHE_TTL_MS) {
            return@withContext Result.success(cached.url)
        }

        val token = botToken()
        var connection: HttpURLConnection? = null
        try {
            val encodedId = URLEncoder.encode(fileId, "UTF-8")
            val url = URL("https://api.telegram.org/bot$token/getFile?file_id=$encodedId")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
            }
            val code = connection.responseCode
            val bodyText = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Telegram getFile failed (HTTP $code)."))
            }
            val root = json.parseToJsonElement(bodyText).jsonObject
            if (root["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                return@withContext Result.failure(IllegalStateException("Telegram getFile returned not ok."))
            }
            val filePath = root["result"]?.jsonObject?.get("file_path")?.jsonPrimitive?.content.orEmpty()
            if (filePath.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Telegram returned an empty file_path."))
            }
            val fullUrl = "https://api.telegram.org/file/bot$token/$filePath"
            resolvedUrlCache[fileId] = CachedFileUrl(fullUrl, now)
            Result.success(fullUrl)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to resolve Telegram media."))
        } finally {
            connection?.disconnect()
        }
    }
}
