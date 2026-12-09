package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import java.io.ByteArrayOutputStream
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
        const val MAX_IMAGE_DIMENSION_PX = 1600
        const val JPEG_QUALITY = 80
        private const val URL_CACHE_TTL_MS = 45L * 60L * 1000L
        private const val PLACEHOLDER_TOKEN = "YOUR_TELEGRAM_BOT_TOKEN"
        private const val PLACEHOLDER_CHAT_ID = "YOUR_TELEGRAM_CHANNEL_OR_CHAT_ID"
        private const val PLACEHOLDER_PROXY = "YOUR_CLOUDFLARE_WORKER_PROXY_URL"
    }

    private data class CachedFileUrl(
        val url: String,
        val cachedAtMillis: Long,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val resolvedUrlCache = ConcurrentHashMap<String, CachedFileUrl>()

    private fun botToken(): String = BuildConfig.TELEGRAM_BOT_TOKEN.trim()
    private fun rawChatId(): String = BuildConfig.TELEGRAM_CHAT_ID.trim()
    private fun rawProxyUrl(): String = runCatching { BuildConfig.TELEGRAM_PROXY_URL.trim() }.getOrDefault("")

    fun normalizeProxyUrl(raw: String): String {
        var clean = raw.trim().trim('"', '\'', '`', '<', '>', ' ').trimEnd('/')
        if (clean.isBlank() || clean == PLACEHOLDER_PROXY) return ""
        val markdownMatch = Regex("\\[(?:[^\\]]*)]\\((https?://[^)\\s]+)\\)").find(clean)
        if (markdownMatch != null) {
            clean = markdownMatch.groupValues[1].trim()
        }
        clean = clean.trimEnd('/')
        listOf("/health", "/upload", "/file").forEach { suffix ->
            if (clean.endsWith(suffix, ignoreCase = true)) {
                clean = clean.dropLast(suffix.length).trimEnd('/')
            }
        }
        return if (clean.startsWith("https://") || clean.startsWith("http://")) clean else ""
    }

    fun isProxyMode(): Boolean = normalizeProxyUrl(rawProxyUrl()).isNotBlank()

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
        if (isProxyMode()) return true
        val token = botToken()
        val chat = chatId()
        return token.isNotBlank() &&
            chat.isNotBlank() &&
            token != PLACEHOLDER_TOKEN &&
            chat != PLACEHOLDER_CHAT_ID
    }

    fun invalidateUrl(fileId: String) {
        if (fileId.isNotBlank()) {
            resolvedUrlCache.remove(fileId)
        }
    }

    internal fun putCachedUrlForTest(fileId: String, url: String, cachedAtMillis: Long = System.currentTimeMillis()) {
        resolvedUrlCache[fileId] = CachedFileUrl(url, cachedAtMillis)
    }

    internal fun hasCachedUrl(fileId: String): Boolean = resolvedUrlCache.containsKey(fileId)

    suspend fun verifyConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Cloud media backup is not configured yet for this build.")
            )
        }
        val proxy = normalizeProxyUrl(rawProxyUrl())
        if (proxy.isNotBlank()) {
            return@withContext try {
                val healthUrl = URL("$proxy/health")
                val conn = (healthUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 12_000
                }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) {
                    Result.success("Connected via secure media relay.")
                } else {
                    Result.failure(IllegalStateException("Media relay responded with status $code."))
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Could not reach media relay: ${e.localizedMessage}"))
            }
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
                    IllegalStateException("Media credentials check failed ($meCode). Verify bot configuration.")
                )
            }
            val meJson = json.parseToJsonElement(meBody).jsonObject
            if (meJson["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                val desc = meJson["description"]?.jsonPrimitive?.content ?: "Unauthorized"
                return@withContext Result.failure(IllegalStateException("Media service rejected request: $desc"))
            }
            val meResult = meJson["result"]?.jsonObject
            botHandle = meResult?.get("username")?.jsonPrimitive?.content?.let { "@$it" } ?: "MediaRelay"
        } catch (e: Exception) {
            return@withContext Result.failure(IllegalStateException("Media service unreachable: ${e.localizedMessage}"))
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
                        "$botHandle verified, but destination '$targetChatId' was not found."
                    targetChatId.contains("t.me/+") || targetChatId.contains("joinchat") ->
                        "$botHandle verified, but invite link was provided. Use numeric ID (-100...) or @public_handle."
                    !desc.isNullOrBlank() ->
                        "$botHandle verified, but channel error: $desc"
                    else ->
                        "$botHandle verified, but cannot access '$targetChatId' ($chatCode)."
                }
                return@withContext Result.failure(IllegalStateException(hint))
            }
        } catch (e: Exception) {
            return@withContext Result.success("$botHandle verified. Channel check timed out (${e.localizedMessage}).")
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

    fun compressBitmapToJpeg(bitmap: Bitmap, maxEdge: Int = MAX_IMAGE_DIMENSION_PX, quality: Int = JPEG_QUALITY): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val scaled = if (width > maxEdge || height > maxEdge) {
            val ratio = maxEdge.toFloat() / maxOf(width, height).toFloat()
            val targetW = (width * ratio).toInt().coerceAtLeast(1)
            val targetH = (height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return out.toByteArray()
    }

    private fun compressImageUriToJpeg(context: Context, uri: Uri): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var inSampleSize = 1
            while ((bounds.outWidth / inSampleSize) > MAX_IMAGE_DIMENSION_PX * 2 ||
                (bounds.outHeight / inSampleSize) > MAX_IMAGE_DIMENSION_PX * 2
            ) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val bytes = compressBitmapToJpeg(decoded)
            decoded.recycle()
            bytes
        } catch (_: Exception) {
            null
        }
    }

    suspend fun uploadMedia(
        context: Context,
        uri: Uri,
        caption: String,
    ): Result<TelegramUploadResult> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Shared cloud media isn't configured in this build.")
            )
        }

        val proxy = normalizeProxyUrl(rawProxyUrl())
        val token = botToken()
        val targetChatId = chatId()
        val (isVideo, queriedSize) = inspectMedia(context, uri)
        val capBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_PHOTO_BYTES

        if (isVideo && queriedSize > capBytes) {
            return@withContext Result.failure(
                IllegalArgumentException("Video exceeds the 20 MB upload limit.")
            )
        }

        val compressedPhotoBytes: ByteArray? = if (!isVideo) compressImageUriToJpeg(context, uri) else null
        if (!isVideo && compressedPhotoBytes != null && compressedPhotoBytes.size > capBytes) {
            return@withContext Result.failure(
                IllegalArgumentException("Photo still exceeds 10 MB after compression.")
            )
        }
        if (!isVideo && compressedPhotoBytes == null && queriedSize > capBytes) {
            return@withContext Result.failure(
                IllegalArgumentException("Photo exceeds the 10 MB upload limit.")
            )
        }

        val mime = when {
            isVideo -> context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "video/mp4"
            compressedPhotoBytes != null -> "image/jpeg"
            else -> context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "image/jpeg"
        }
        val ext = when {
            isVideo && mime.contains("webm") -> "webm"
            isVideo -> "mp4"
            compressedPhotoBytes != null -> "jpg"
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
            val url = if (proxy.isNotBlank()) {
                URL("$proxy/upload/$endpoint")
            } else {
                URL("https://api.telegram.org/bot$token/$endpoint")
            }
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

                if (proxy.isBlank()) {
                    writeFormField("chat_id", targetChatId)
                }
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

                if (compressedPhotoBytes != null) {
                    out.write(compressedPhotoBytes)
                } else {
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
                                    IllegalArgumentException("${if (isVideo) "Video" else "Photo"} exceeds the $mb MB upload limit.")
                                )
                            }
                            out.write(buffer, 0, read)
                        }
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
                        "Media destination channel not found."
                    rawDesc?.contains("Unauthorized", ignoreCase = true) == true ->
                        "Media credentials rejected. Please refresh your configuration."
                    !rawDesc.isNullOrBlank() ->
                        "Media upload failed: $rawDesc"
                    else ->
                        "Media upload failed (status $code). Please retry."
                }
                return@withContext Result.failure(IllegalStateException(friendly))
            }

            if (root == null) {
                return@withContext Result.failure(IllegalStateException("Empty media server response."))
            }

            val ok = root["ok"]?.jsonPrimitive?.booleanOrNull == true
            if (!ok) {
                return@withContext Result.failure(IllegalStateException(rawDesc ?: "Media server rejected upload."))
            }

            val resultObj = root["result"]?.jsonObject
                ?: return@withContext Result.failure(IllegalStateException("Missing media result payload."))
            val messageId = resultObj["message_id"]?.jsonPrimitive?.longOrNull ?: 0L

            if (isVideo) {
                val videoObj = resultObj["video"]?.jsonObject
                    ?: resultObj["document"]?.jsonObject
                    ?: return@withContext Result.failure(IllegalStateException("No video reference returned."))
                val fileId = videoObj["file_id"]?.jsonPrimitive?.content.orEmpty()
                val thumbId = (videoObj["thumbnail"] ?: videoObj["thumb"])
                    ?.jsonObject
                    ?.get("file_id")
                    ?.jsonPrimitive
                    ?.content
                if (fileId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty video reference returned."))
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
                    return@withContext Result.failure(IllegalStateException("Empty photo reference returned."))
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
            Result.failure(IllegalStateException(e.localizedMessage ?: "Media upload failed."))
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun resolveFileUrl(fileId: String, forceRefresh: Boolean = false): Result<String> = withContext(Dispatchers.IO) {
        if (fileId.isBlank() || !isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Media playback unavailable."))
        }

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = resolvedUrlCache[fileId]
            if (cached != null && now - cached.cachedAtMillis < URL_CACHE_TTL_MS) {
                return@withContext Result.success(cached.url)
            }
        } else {
            resolvedUrlCache.remove(fileId)
        }

        val proxy = normalizeProxyUrl(rawProxyUrl())
        if (proxy.isNotBlank()) {
            val encodedId = URLEncoder.encode(fileId, "UTF-8")
            val proxiedUrl = "$proxy/file?file_id=$encodedId"
            resolvedUrlCache[fileId] = CachedFileUrl(proxiedUrl, now)
            return@withContext Result.success(proxiedUrl)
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
                return@withContext Result.failure(IllegalStateException("Could not load media (status $code)."))
            }
            val root = json.parseToJsonElement(bodyText).jsonObject
            if (root["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                return@withContext Result.failure(IllegalStateException("Media link expired or unavailable."))
            }
            val filePath = root["result"]?.jsonObject?.get("file_path")?.jsonPrimitive?.content.orEmpty()
            if (filePath.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Media path unavailable."))
            }
            val fullUrl = "https://api.telegram.org/file/bot$token/$filePath"
            resolvedUrlCache[fileId] = CachedFileUrl(fullUrl, now)
            Result.success(fullUrl)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to load media."))
        } finally {
            connection?.disconnect()
        }
    }
}
