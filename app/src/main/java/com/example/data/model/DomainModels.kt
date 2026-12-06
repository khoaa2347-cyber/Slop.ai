package com.example.data.model

import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppDestination(val label: String) {
    CHAT("Trò chuyện AI"),
    KNOWLEDGE("Kho kiến thức Offline"),
    IMAGE_STUDIO("Studio tạo ảnh AI"),
    NOTES("Sổ tay ghi chú"),
}

enum class AiChatMode(val label: String, val shortLabel: String, val description: String) {
    SEARCH("Cân bằng + Google Search", "Search", "Tra cứu web thời gian thực với Gemini 4"),
    THINKING("Suy luận sâu", "Suy luận", "Giải toán, Lý, Hóa phức tạp từng bước"),
    FAST("Phản hồi nhanh", "Nhanh", "Độ trễ thấp với Flash-Lite"),
    OFFLINE("Ngoại tuyến cục bộ", "Offline", "Kho kiến thức, giải toán & OCR trên máy");

    companion object {
        fun fromRaw(raw: String?): AiChatMode =
            entries.firstOrNull { it.name == raw } ?: SEARCH
    }
}

enum class MessageModeTag(val badge: String) {
    SEARCH("Google Search"),
    WIKI("Wikipedia · Wi-Fi"),
    THINKING("Suy luận sâu"),
    FAST("Nhanh"),
    OFFLINE("Ngoại tuyến"),
    CUSTOM_DATA("Dữ liệu của bạn"),
    MULTIMODAL("Đa phương tiện"),
    USER("");

    companion object {
        fun fromRaw(raw: String?): MessageModeTag =
            entries.firstOrNull { it.name == raw } ?: SEARCH
    }
}

enum class StudySubject(val label: String) {
    TOAN("Toán học"),
    VAN("Ngữ văn"),
    LY("Vật lý"),
    HOA("Hóa học"),
    SINH("Sinh học"),
    MEO_VAT("Mẹo vặt"),
    KHAC("Khác");

    companion object {
        fun fromRaw(raw: String?): StudySubject =
            entries.firstOrNull { it.name == raw } ?: KHAC
    }
}

data class CustomAiProfile(
    val name: String = "",
    val style: String = "",
    val facts: List<String> = emptyList(),
) {
    val isEmpty: Boolean
        get() = name.isBlank() && style.isBlank() && facts.isEmpty()

    val ruleCount: Int
        get() = (if (name.isNotBlank()) 1 else 0) +
            (if (style.isNotBlank()) 1 else 0) +
            facts.size

    fun mergeWith(incoming: CustomAiProfile): CustomAiProfile {
        val mergedFacts = (facts + incoming.facts)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return CustomAiProfile(
            name = incoming.name.trim().ifBlank { name },
            style = incoming.style.trim().ifBlank { style },
            facts = mergedFacts,
        )
    }

    fun toPromptContext(): String = buildString {
        if (name.isNotBlank()) appendLine("- Tên/vai trò AI do người dùng đặt: $name")
        if (style.isNotBlank()) appendLine("- Phong cách trả lời ưu tiên: $style")
        if (facts.isNotEmpty()) {
            appendLine("- Thông tin & quy tắc riêng người dùng đã dạy:")
            facts.forEach { appendLine("  • $it") }
        }
    }.trim()
}

enum class AppThemeMode(val label: String) {
    LIGHT("Sáng ấm"),
    DARK("Tối dịu"),
    SYSTEM("Theo hệ thống");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class OfflineSwitchPolicy(val label: String, val description: String) {
    AUTO("Tự động chuyển", "Tự chuyển sang Offline ngay khi mất mạng và hiện banner trạng thái."),
    ASK_FIRST("Hỏi xác nhận", "Hiển thị hộp thoại/banner hỏi trước khi dùng dữ liệu cục bộ khi rớt mạng."),
    MANUAL("Chỉ thủ công", "Giữ nguyên chế độ hiện tại; bạn tự bật/tắt bằng công tắc trên thanh đầu.");

    companion object {
        fun fromRaw(raw: String?): OfflineSwitchPolicy =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class AttachmentKind(val label: String) {
    IMAGE("Ảnh bài tập"),
    VIDEO("Video ngắn"),
    AUDIO("Âm thanh"),
}

data class PendingAttachment(
    val uri: Uri,
    val kind: AttachmentKind,
    val displayName: String,
    val mimeType: String,
)

data class Citation(
    val title: String,
    val url: String,
)

// Unified UI models used across both Cloud (Firestore) and Offline (Room) modes
data class UiChatSession(
    val id: String,
    val title: String,
    val mode: AiChatMode,
    val lastMessagePreview: String,
    val updatedAtMillis: Long,
    val isLocalOnly: Boolean = false,
)

data class UiChatMessage(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val modeTag: MessageModeTag,
    val citations: List<Citation> = emptyList(),
    val attachmentLabel: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class UiStudyNote(
    val id: String,
    val title: String,
    val content: String,
    val subject: StudySubject,
    val pinned: Boolean,
    val updatedAtMillis: Long,
    val isLocalOnly: Boolean = false,
)

// --- Firestore DTOs (strictly matching firestore.rules & firebase-blueprint.json) ---

@Keep
@IgnoreExtraProperties
data class ChatSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = AiChatMode.SEARCH.name,
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): UiChatSession = UiChatSession(
        id = id,
        title = title.ifBlank { "Cuộc trò chuyện mới" },
        mode = AiChatMode.fromRaw(mode),
        lastMessagePreview = lastMessagePreview,
        updatedAtMillis = updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: 0L,
        isLocalOnly = false,
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val modeTag: String = MessageModeTag.USER.name,
    val citationTitles: List<String> = emptyList(),
    val citationUrls: List<String> = emptyList(),
    val attachmentLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toUi(): UiChatMessage {
        val pairs = citationTitles.zip(citationUrls).map { (t, u) -> Citation(t, u) }
        return UiChatMessage(
            id = id,
            role = role,
            text = text,
            modeTag = MessageModeTag.fromRaw(modeTag),
            citations = pairs,
            attachmentLabel = attachmentLabel,
            createdAtMillis = createdAt?.toDate()?.time ?: 0L,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class StudyNoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val subject: String = StudySubject.KHAC.name,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toUi(): UiStudyNote = UiStudyNote(
        id = id,
        title = title,
        content = content,
        subject = StudySubject.fromRaw(subject),
        pinned = pinned,
        updatedAtMillis = updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: 0L,
        isLocalOnly = false,
    )
}
