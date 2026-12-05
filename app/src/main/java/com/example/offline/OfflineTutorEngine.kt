package com.example.offline

import android.content.Context
import com.example.core.TextNormalizer
import com.example.data.local.KnowledgeDao
import com.example.data.local.KnowledgeEntity
import com.example.data.local.KnowledgeSeedData
import com.example.data.model.AttachmentKind
import com.example.data.model.PendingAttachment
import com.example.data.model.StudySubject
import kotlinx.coroutines.flow.Flow

class OfflineTutorEngine(
    private val knowledgeDao: KnowledgeDao,
    private val ocrEngine: OfflineOcrEngine = OfflineOcrEngine(),
) {
    val allEntries: Flow<List<KnowledgeEntity>> = knowledgeDao.observeAll()

    suspend fun ensureSeeded() {
        if (knowledgeDao.count() == 0) {
            knowledgeDao.insertAll(KnowledgeSeedData.buildEntries())
        }
    }

    suspend fun searchKnowledge(query: String, subjectFilter: StudySubject? = null): List<KnowledgeEntity> {
        ensureSeeded()
        val entries = knowledgeDao.getAllSnapshot()
            .let { list ->
                if (subjectFilter == null) list else list.filter { it.subject == subjectFilter.name }
            }
        if (query.isBlank()) return entries

        val normQuery = TextNormalizer.normalize(query)
        val tokens = TextNormalizer.tokenize(query)

        return entries
            .map { entry ->
                var score = 0
                val normTitle = TextNormalizer.normalize(entry.title)
                if (normTitle.contains(normQuery)) score += 12
                if (entry.keywordsNormalized.contains(normQuery)) score += 8
                for (token in tokens) {
                    if (normTitle.contains(token)) score += 4
                    else if (entry.keywordsNormalized.contains(token)) score += 2
                }
                entry to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /**
     * Generates a complete Vietnamese response strictly on-device (no network required).
     */
    suspend fun answerOffline(
        context: Context,
        userPrompt: String,
        attachment: PendingAttachment? = null,
    ): String {
        ensureSeeded()
        val sb = StringBuilder()
        var effectiveQuery = userPrompt.trim()

        // Step 1: Handle offline attachment
        if (attachment != null) {
            when (attachment.kind) {
                AttachmentKind.IMAGE -> {
                    val ocrResult = ocrEngine.extractText(context, attachment.uri)
                    ocrResult.fold(
                        onSuccess = { extracted ->
                            sb.appendLine("### 📷 Văn bản quét từ ảnh (ML Kit OCR ngoại tuyến)")
                            sb.appendLine("```")
                            sb.appendLine(extracted)
                            sb.appendLine("```")
                            sb.appendLine()
                            effectiveQuery = listOf(userPrompt, extracted)
                                .filter { it.isNotBlank() }
                                .joinToString("\n")
                        },
                        onFailure = { err ->
                            sb.appendLine("### ⚠️ Không đọc được ảnh ngoại tuyến")
                            sb.appendLine(err.localizedMessage ?: "Ảnh quá mờ hoặc thiếu ánh sáng. Hãy chụp rõ chữ/phép tính hơn hoặc bật mạng để Gemini phân tích trực quan.")
                            sb.appendLine()
                        }
                    )
                }
                AttachmentKind.VIDEO, AttachmentKind.AUDIO -> {
                    sb.appendLine("### ℹ️ Tệp ${attachment.kind.label.lowercase()} cần kết nối mạng")
                    sb.appendLine("Chế độ ngoại tuyến chỉ hỗ trợ **quét ảnh OCR**, **giải toán** và **tra cứu kho kiến thức nạp sẵn**. Hãy bật kết nối internet để phân tích video/âm thanh bằng Gemini.")
                    sb.appendLine()
                    if (effectiveQuery.isBlank()) return sb.toString().trim()
                }
            }
        }

        // Step 2: Try step-by-step on-device Math Solver (try full query, then line-by-line for OCR)
        val mathSolution = MathSolverEngine.trySolve(effectiveQuery)
            ?: effectiveQuery.lines()
                .map { it.trim() }
                .firstNotNullOfOrNull { line ->
                    if (line.length >= 3) MathSolverEngine.trySolve(line) else null
                }

        if (mathSolution != null) {
            sb.appendLine(mathSolution)
            sb.appendLine()
        }

        // Step 3: Search pre-seeded local knowledge base
        val matches = searchKnowledge(effectiveQuery).take(if (mathSolution != null) 1 else 3)
        if (matches.isNotEmpty()) {
            if (mathSolution != null) {
                sb.appendLine("### 📚 Kiến thức liên quan")
            } else {
                sb.appendLine("### 📚 Tra cứu từ kho kiến thức ngoại tuyến")
            }
            matches.forEachIndexed { idx, entry ->
                val subj = StudySubject.fromRaw(entry.subject).label
                if (idx > 0) sb.appendLine()
                sb.appendLine("**${entry.title}** _(${subj} · ${entry.level})_")
                sb.appendLine(entry.summary)
                if (entry.formula.isNotBlank()) {
                    sb.appendLine("```")
                    sb.appendLine(entry.formula)
                    sb.appendLine("```")
                }
                sb.appendLine(entry.explanation)
                if (entry.example.isNotBlank()) {
                    sb.appendLine("- **Ví dụ:** ${entry.example.replace("\n", " | ")}")
                }
            }
        } else if (mathSolution == null) {
            // Check if the user asked for live web info
            val norm = TextNormalizer.normalize(effectiveQuery)
            val looksLive = listOf("hom nay", "tin tuc", "thoi tiet", "gia vang", "ty gia", "moi nhat", "ket qua bong da")
                .any { it in norm }
            if (looksLive) {
                sb.appendLine("### 🌐 Không thể tra cứu thời gian thực khi ngoại tuyến")
                sb.appendLine("Câu hỏi của bạn cần cập nhật thông tin mới từ **Google Search**, nhưng thiết bị đang ở chế độ **Ngoại tuyến**.")
                sb.appendLine("Hãy kết nối internet và gạt công tắc sang **Trực tuyến** để Gia Sư AI tra cứu ngay.")
            } else {
                sb.appendLine("### 📴 Chưa tìm thấy mục khớp trong kho cục bộ")
                sb.appendLine("Ở chế độ **Ngoại tuyến**, mình có thể giúp bạn:")
                sb.appendLine("- **Giải toán từng bước**: biểu thức (`(15 + 5) * 3 - sqrt(16)`), phương trình (`x^2 - 5x + 6 = 0`), đạo hàm (`đạo hàm 3x^2 + 2x`), `UCLN(24, 36)`, `C(5, 2)`, đổi đơn vị (`72 km/h`).")
                sb.appendLine("- **Tra cứu Toán · Lý · Hóa · Sinh**: hằng đẳng thức, Vi-ét, lượng giác, đạo hàm, tích phân, định luật Newton, Ôm, dao động, sóng Y-âng, mol/nồng độ, pH, ADN/ARN, Menđen...")
                sb.appendLine("- **Mẹo vặt đời sống**: Pomodoro, sơ cứu bỏng/chảy máu cam, tẩy mực áo trắng, mẹo nhà bếp, tiết kiệm pin.")
                sb.appendLine("- **Quét ảnh bài tập**: nhấn nút `+` để chọn/chụp ảnh, ML Kit sẽ đọc chữ & giải ngay không cần mạng.")
            }
        }

        return sb.toString().trim()
    }
}
