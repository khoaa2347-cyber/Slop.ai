package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.core.isBillingOrFreeTierError
import com.example.data.model.AiChatMode
import com.example.data.model.AttachmentKind
import com.example.data.model.Citation
import com.example.data.model.PendingAttachment
import com.example.data.model.UiChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val THINKING_TIMEOUT_MS = 55_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // < 20MB Firebase AI limit

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

private const val TUTOR_SYSTEM_PROMPT = """
Bạn là Gia Sư AI — trợ lý học tập và tra cứu thông minh, thân thiện, chuẩn xác dành cho học sinh và người Việt.
Nguyên tắc trả lời:
1. Trả lời bằng tiếng Việt tự nhiên, rõ ràng, trình bày đẹp bằng Markdown (tiêu đề ###, in đậm **...**, danh sách gạch đầu dòng, khối công thức ```...```).
2. Với bài tập Toán, Lý, Hóa, Sinh: luôn giải từng bước rõ ràng (Tóm tắt → Công thức → Thay số → Kết luận), kiểm tra lại phép tính cẩn thận.
3. Khi có công cụ Google Search: ưu tiên tra cứu thông tin cập nhật thời gian thực cho tin tức, sự kiện, giá cả, thời tiết, số liệu mới nhất và nêu rõ bối cảnh thời gian.
4. Khi phân tích ảnh bài tập, video hoặc âm thanh: đọc kỹ nội dung, trích lại đề bài ngắn gọn rồi hướng dẫn giải chi tiết.
5. Nếu câu hỏi liên quan đến mẹo vặt đời sống hoặc sức khỏe/sơ cứu: đưa ra hướng dẫn an toàn, khoa học, tránh mẹo dân gian sai lệch.
"""

data class AiReplyResult(
    val text: String,
    val citations: List<Citation>,
    val usedFallbackModel: Boolean = false,
)

enum class ImageAspectOption(val label: String, val sdkValue: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    PORTRAIT_3_4("3:4", AspectRatio.PORTRAIT_3x4),
    LANDSCAPE_4_3("4:3", AspectRatio.LANDSCAPE_4x3),
    PORTRAIT_9_16("9:16", AspectRatio.PORTRAIT_9x16),
    LANDSCAPE_16_9("16:9", AspectRatio.LANDSCAPE_16x9),
}

enum class ImageSizeOption(val label: String, val sdkValue: ImageSize) {
    SIZE_1K("1K", ImageSize.SIZE_1K),
    SIZE_2K("2K", ImageSize.SIZE_2K),
    SIZE_4K("4K", ImageSize.SIZE_4K),
}

enum class ImageModelOption(val label: String, val modelName: String) {
    FAST("Nano Banana 2.1 (Nhanh)", "gemini-nano-banana-2.1"),
    PRO("Pro Image (Chất lượng cao)", "gemini-3-pro-image"),
}

class GeminiAiRepository {

    private val systemInstructionContent: Content by lazy {
        content { text(TUTOR_SYSTEM_PROMPT.trimIndent()) }
    }

    // Primary general model with Google Search grounding (ThinkingLevel.LOW required; NEVER MINIMAL)
    private val searchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = systemInstructionContent,
        )
    }

    // Primary general model WITHOUT search (for multimodal attachments if needed)
    private val generalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemInstructionContent,
        )
    }

    // Deep Thinking model for complex STEM problems
    private val thinkingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = systemInstructionContent,
        )
    }

    // Ultra-fast low-latency model & automatic fallback
    private val fastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemInstructionContent,
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun streamChatReply(
        context: Context,
        mode: AiChatMode,
        historyMessages: List<UiChatMessage>,
        userPrompt: String,
        attachment: PendingAttachment?,
        customContext: String = "",
        onDeltaText: (String) -> Unit,
    ): AiReplyResult {
        val recentHistory = historyMessages.takeLast(14).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val enrichedPrompt = if (customContext.isNotBlank()) {
            buildString {
                appendLine("[NGỮ CẢNH & DỮ LIỆU RIÊNG DO NGƯỜI DÙNG NẠP — HÃY ƯU TIÊN TUÂN THỦ VÀ THAM CHIẾU TRƯỚC KHI TRẢ LỜI]")
                appendLine(customContext)
                appendLine("[HẾT NGỮ CẢNH RIÊNG]")
                appendLine()
                append(userPrompt)
            }
        } else userPrompt

        val outgoingContent = buildOutgoingContent(context, enrichedPrompt, attachment)

        val primary: GenerativeModel
        val primaryTimeout: Long
        when (mode) {
            AiChatMode.SEARCH -> {
                primary = if (attachment == null) searchModel else generalModel
                primaryTimeout = PRIMARY_TIMEOUT_MS
            }
            AiChatMode.THINKING -> {
                primary = thinkingModel
                primaryTimeout = THINKING_TIMEOUT_MS
            }
            AiChatMode.FAST -> {
                val res = withTimeout(FALLBACK_TIMEOUT_MS) {
                    collectStream(fastFallbackModel, recentHistory, outgoingContent, onDeltaText)
                }
                return res
            }
            AiChatMode.OFFLINE -> {
                error("Offline mode should be routed to OfflineTutorEngine.")
            }
        }

        try {
            return withTimeout(primaryTimeout) {
                collectStream(primary, recentHistory, outgoingContent, onDeltaText)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeout}ms; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e) && !isBillingOrFreeTierError(e)) throw e
            Log.w(TAG, "Primary model failed (${e.message}); trying flash-lite fallback", e)
        }

        val fallback = withTimeout(FALLBACK_TIMEOUT_MS) {
            collectStream(fastFallbackModel, recentHistory, outgoingContent, onDeltaText)
        }
        return fallback.copy(usedFallbackModel = true)
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        history: List<Content>,
        outgoing: Content,
        onDeltaText: (String) -> Unit,
    ): AiReplyResult {
        val chat = model.startChat(history = history)
        val accumulated = StringBuilder()
        val citationMap = LinkedHashMap<String, Citation>()

        chat.sendMessageStream(outgoing).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onDeltaText(accumulated.toString())
            }
            chunk.candidates.forEach { candidate ->
                candidate.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                    val web = gChunk.web
                    val url = web?.uri
                    if (!url.isNullOrBlank() && !citationMap.containsKey(url)) {
                        val title = web.title?.takeIf { it.isNotBlank() }
                            ?: Uri.parse(url).host
                            ?: "Nguồn Google"
                        citationMap[url] = Citation(title = title, url = url)
                    }
                }
            }
        }

        return AiReplyResult(
            text = accumulated.toString().trim(),
            citations = citationMap.values.take(8),
        )
    }

    private suspend fun buildOutgoingContent(
        context: Context,
        userPrompt: String,
        attachment: PendingAttachment?,
    ): Content = withContext(Dispatchers.IO) {
        if (attachment == null) {
            return@withContext content("user") { text(userPrompt) }
        }
        val effectivePrompt = userPrompt.ifBlank {
            when (attachment.kind) {
                AttachmentKind.IMAGE -> "Hãy đọc kỹ hình ảnh này. Nếu là bài tập, hãy trích đề và giải chi tiết từng bước bằng tiếng Việt."
                AttachmentKind.VIDEO -> "Hãy phân tích nội dung chính của video này và tóm tắt các điểm quan trọng bằng tiếng Việt."
                AttachmentKind.AUDIO -> "Hãy chép lại nội dung (transcribe) và tóm tắt ý chính của đoạn âm thanh này bằng tiếng Việt."
            }
        }
        when (attachment.kind) {
            AttachmentKind.IMAGE -> {
                val bitmap = decodeScaledBitmap(context, attachment.uri, maxDim = 1600)
                    ?: throw IllegalArgumentException("Không thể đọc tệp hình ảnh đã chọn.")
                content("user") {
                    image(bitmap)
                    text(effectivePrompt)
                }
            }
            AttachmentKind.VIDEO, AttachmentKind.AUDIO -> {
                val bytes = context.contentResolver.openInputStream(attachment.uri)?.use { stream ->
                    stream.readBytes()
                } ?: throw IllegalArgumentException("Không thể đọc tệp ${attachment.kind.label.lowercase()}.")
                if (bytes.size > MAX_INLINE_BYTES) {
                    throw IllegalArgumentException("Tệp vượt quá giới hạn 18MB để gửi trực tiếp cho Gemini. Hãy chọn tệp ngắn hơn.")
                }
                val safeMime = attachment.mimeType.ifBlank {
                    if (attachment.kind == AttachmentKind.VIDEO) "video/mp4" else "audio/mpeg"
                }
                content("user") {
                    inlineData(bytes, safeMime)
                    text(effectivePrompt)
                }
            }
        }
    }

    suspend fun generateOrEditImage(
        context: Context,
        prompt: String,
        modelOption: ImageModelOption,
        aspectOption: ImageAspectOption,
        sizeOption: ImageSizeOption,
        referenceImageUri: Uri? = null,
    ): Bitmap {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectOption.sdkValue)
                .setImageSize(sizeOption.sdkValue)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = modelOption.modelName,
            generationConfig = config,
        )

        val refBitmap = if (referenceImageUri != null) {
            withContext(Dispatchers.IO) {
                decodeScaledBitmap(context, referenceImageUri, maxDim = 1536)
            }
        } else null

        val response = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            if (refBitmap != null) {
                imageModel.generateContent(
                    content {
                        image(refBitmap)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
        }

        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException("Mô hình không trả về hình ảnh. Hãy thử mô tả chi tiết hơn.")
    }

    companion object {
        fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            return context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
    }
}
