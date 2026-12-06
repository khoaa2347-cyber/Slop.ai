package com.example.offline

import android.content.Context
import com.example.core.TextNormalizer
import com.example.data.local.KnowledgeDao
import com.example.data.local.KnowledgeEntity
import com.example.data.local.KnowledgeSeedData
import com.example.data.model.AttachmentKind
import com.example.data.model.PendingAttachment
import com.example.data.model.StudySubject
import com.example.data.model.UiChatMessage
import kotlinx.coroutines.flow.Flow

class OfflineTutorEngine(
    private val knowledgeDao: KnowledgeDao,
    private val ocrEngine: OfflineOcrEngine = OfflineOcrEngine(),
) {
    val allEntries: Flow<List<KnowledgeEntity>> = knowledgeDao.observeAll()

    @Volatile
    private var lastMatchedEntry: KnowledgeEntity? = null

    private data class ScoredEntry(
        val entry: KnowledgeEntity,
        val score: Int,
        val matchedTokens: Int,
    )

    suspend fun ensureSeeded() {
        val seed = KnowledgeSeedData.buildEntries()
        if (knowledgeDao.count() < seed.size) {
            knowledgeDao.insertAll(seed)
        }
    }

    /**
     * Returns an instant local answer ONLY when the prompt is clearly:
     * 1. Casual Vietnamese greeting / thanks / goodbye / self-intro
     * 2. Contextual follow-up ("cho ví dụ", "giải thích kỹ hơn")
     * 3. A solvable math expression / equation / derivative / conversion
     * 4. A very strong match (score >= 18) in the built-in curriculum database
     *
     * Used when running Wi-Fi live search without Firebase so general questions go straight to Wikipedia.
     */
    suspend fun tryStrongLocalAnswer(
        userPrompt: String,
        history: List<UiChatMessage> = emptyList(),
    ): String? {
        ensureSeeded()
        val raw = userPrompt.trim()
        if (raw.isBlank()) return null
        val norm = TextNormalizer.normalize(raw)

        tryConversationalReply(norm, raw)?.let { return it }

        if (isFollowUpRequest(norm)) {
            val contextEntry = lastMatchedEntry ?: inferEntryFromHistory(history)
            if (contextEntry != null) return buildFollowUpReply(norm, contextEntry)
        }

        MathSolverEngine.trySolve(raw)?.let { mathSolution ->
            return buildString {
                appendLine("Chào bạn, mình cùng giải bài này từng bước nhé!")
                appendLine()
                appendLine(mathSolution)
                appendLine()
                appendLine("_Nếu có bước nào chưa rõ hoặc muốn đổi số làm thêm bài tương tự, bạn cứ nhắn nhé!_")
            }.trim()
        }

        val top = matchKnowledgeStrictly(raw).firstOrNull { it.score >= 18 } ?: return null
        lastMatchedEntry = top.entry
        val e = top.entry
        val subj = StudySubject.fromRaw(e.subject).label
        return buildString {
            appendLine("Mình tìm thấy đúng chuyên đề **$subj** (*${e.level}*) cho bạn nè:")
            appendLine()
            appendLine("### ${e.title}")
            appendLine("**1. Ý chính:** ${e.summary}")
            if (e.formula.isNotBlank()) {
                appendLine()
                appendLine("**2. Công thức chuẩn:**")
                appendLine("```math")
                appendLine(e.formula)
                appendLine("```")
            }
            appendLine()
            appendLine("**${if (e.formula.isNotBlank()) "3" else "2"}. Giải thích dễ hiểu:**")
            appendLine(e.explanation)
            if (e.example.isNotBlank()) {
                appendLine()
                appendLine("**${if (e.formula.isNotBlank()) "4" else "3"}. Ví dụ minh họa:**")
                e.example.lines().filter { it.isNotBlank() }.forEach { line ->
                    appendLine("- ${line.trim()}")
                }
            }
            appendLine()
            appendLine("_Bạn có thể nhắn **\"cho ví dụ\"** hoặc hỏi thêm khái niệm khác — có Wi-Fi mình cũng tra cứu trực tuyến luôn được nha!_")
        }.trim()
    }

    /**
     * Used by the Knowledge Screen manual search bar (supports quick prefix/substring lookup).
     */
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
                val normSummary = TextNormalizer.normalize(entry.summary)
                if (normTitle == normQuery) score += 30
                else if (normTitle.contains(normQuery)) score += 16
                if (entry.keywordsNormalized.contains(normQuery)) score += 10
                if (normSummary.contains(normQuery)) score += 6
                for (token in tokens) {
                    if (token in TextNormalizer.vietnameseStopwords) continue
                    if (normTitle.contains(token)) score += 5
                    else if (entry.keywordsNormalized.contains(token)) score += 3
                    else if (normSummary.contains(token)) score += 1
                }
                entry to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /**
     * Strict, stopword-aware semantic scoring for chat Q&A so irrelevant messages never dump random cards.
     */
    private suspend fun matchKnowledgeStrictly(query: String): List<ScoredEntry> {
        ensureSeeded()
        val normQuery = TextNormalizer.normalize(query)
        val meaningful = TextNormalizer.tokenizeMeaningful(query)
        if (meaningful.isEmpty()) return emptyList()

        val subjectHint = detectSubjectHint(normQuery)
        val queryWords = TextNormalizer.wordSet(normQuery)
        val entries = knowledgeDao.getAllSnapshot()

        return entries.mapNotNull { entry ->
            val normTitle = TextNormalizer.normalize(entry.title)
            val titleWords = TextNormalizer.wordSet(normTitle)
            val keywordPhrases = entry.keywordsNormalized
                .split(',', ';', '|')
                .map { it.trim() }
                .filter { it.length >= 2 }
            val keywordWords = TextNormalizer.wordSet(entry.keywordsNormalized)
            val summaryWords = TextNormalizer.wordSet(entry.summary)

            var score = 0
            var matchedCount = 0

            // Exact or full phrase title hit
            if (normTitle == normQuery) {
                score += 40
            } else if (normQuery.length >= 4 && normTitle.contains(normQuery)) {
                score += 24
            } else if (normTitle.length >= 5 && normQuery.contains(normTitle)) {
                score += 28
            }

            // Multi-word keyword phrase hit (e.g. "dinh luat om", "hang dang thuc", "phuong trinh bac 2")
            for (phrase in keywordPhrases) {
                if (phrase.contains(' ') && phrase.length >= 4 && normQuery.contains(phrase)) {
                    score += 18
                } else if (!phrase.contains(' ') && phrase.length >= 2 && phrase in queryWords) {
                    score += 8
                }
            }

            // Whole-word token scoring (prevents "ali" matching "kali" or "la" matching random words)
            for (token in meaningful) {
                when {
                    token in titleWords -> {
                        score += 9
                        matchedCount++
                    }
                    token in keywordWords -> {
                        score += 6
                        matchedCount++
                    }
                    token in summaryWords -> {
                        score += 2
                        matchedCount++
                    }
                }
            }

            // Subject boost only when at least one meaningful word already matched
            if (score > 0 && subjectHint != null && entry.subject == subjectHint.name) {
                score += 4
            }

            // Require real overlap ratio when query has multiple meaningful tokens
            if (meaningful.size >= 3 && matchedCount == 1 && score < 18) {
                score = (score * 0.6f).toInt()
            }

            if (score > 0) ScoredEntry(entry, score, matchedCount) else null
        }.sortedByDescending { it.score }
    }

    private fun detectSubjectHint(norm: String): StudySubject? = when {
        listOf("toan", "phuong trinh", "dao ham", "tich phan", "luong giac", "hinh hoc", "xac suat", "logarit").any { it in norm } ->
            StudySubject.TOAN
        listOf("vat ly", "mon ly", "dien tro", "van toc", "gia toc", "dao dong", "song anh sang", "con lac", "dong luong").any { it in norm } ->
            StudySubject.LY
        listOf("hoa hoc", "mon hoa", "phan ung", "mol", "nong do", "axit", "bazo", "oxit", "bang tuan hoan", "ph ").any { it in norm } ->
            StudySubject.HOA
        listOf("sinh hoc", "mon sinh", "te bao", "adn", "arn", "menden", "quang hop", "ho hap", "di truyen", "dot bien").any { it in norm } ->
            StudySubject.SINH
        listOf("meo vat", "so cuu", "nha bep", "pomodoro", "tiet kiem pin", "tay vet", "bong").any { it in norm } ->
            StudySubject.MEO_VAT
        else -> null
    }

    /**
     * Generates a warm, step-by-step Vietnamese tutor response strictly on-device (no internet required).
     */
    suspend fun answerOffline(
        context: Context,
        userPrompt: String,
        attachment: PendingAttachment? = null,
        history: List<UiChatMessage> = emptyList(),
    ): String {
        ensureSeeded()
        val sb = StringBuilder()
        val rawPrompt = userPrompt.trim()
        var effectiveQuery = rawPrompt

        // Step 1: Handle offline attachment (image OCR / unsupported audio-video notice)
        if (attachment != null) {
            when (attachment.kind) {
                AttachmentKind.IMAGE -> {
                    val ocrResult = ocrEngine.extractText(context, attachment.uri)
                    ocrResult.fold(
                        onSuccess = { extracted ->
                            sb.appendLine("Mình đã quét ảnh bài tập của bạn bằng **OCR ngoại tuyến** và đọc được nội dung sau:")
                            sb.appendLine("```text")
                            sb.appendLine(extracted)
                            sb.appendLine("```")
                            sb.appendLine()
                            effectiveQuery = listOf(rawPrompt, extracted)
                                .filter { it.isNotBlank() }
                                .joinToString("\n")
                        },
                        onFailure = { err ->
                            sb.appendLine("Ôi, mình chưa đọc rõ được chữ trong ảnh này khi ngoại tuyến 😅")
                            sb.appendLine(err.localizedMessage ?: "Ảnh có thể hơi mờ, nghiêng hoặc thiếu sáng. Bạn thử chụp thẳng và rõ hơn, hoặc gõ nhanh phép tính bằng **bàn phím ký hiệu Casio (fx)** bên dưới nhé!")
                            sb.appendLine()
                        }
                    )
                }
                AttachmentKind.VIDEO, AttachmentKind.AUDIO -> {
                    sb.appendLine("Hiện tại mình đang ở chế độ **Ngoại tuyến** nên chưa xem/nghe trực tiếp được tệp **${attachment.kind.label.lowercase()}**.")
                    sb.appendLine("Bạn có thể chụp ảnh bài tập để mình quét OCR ngay trên máy, hoặc bật mạng (kèm cấu hình Firebase) để Gemini phân tích tệp này nhé!")
                    return sb.toString().trim()
                }
            }
        }

        val norm = TextNormalizer.normalize(effectiveQuery)

        // Step 2: Try friendly conversational intents BEFORE math/knowledge lookup (when no image attached)
        if (attachment == null) {
            tryConversationalReply(norm, rawPrompt)?.let { return it }
        }

        // Step 3: Try contextual follow-up ("cho ví dụ", "giải thích kỹ hơn", "công thức là gì"...)
        if (attachment == null && isFollowUpRequest(norm)) {
            val contextEntry = lastMatchedEntry ?: inferEntryFromHistory(history)
            if (contextEntry != null) {
                return buildFollowUpReply(norm, contextEntry)
            }
        }

        // Step 4: Try step-by-step on-device Math Solver (full query, then line-by-line for OCR)
        val mathSolution = MathSolverEngine.trySolve(effectiveQuery)
            ?: effectiveQuery.lines()
                .map { it.trim() }
                .firstNotNullOfOrNull { line ->
                    if (line.length >= 3) MathSolverEngine.trySolve(line) else null
                }

        if (mathSolution != null) {
            sb.appendLine("Chào bạn, mình cùng giải bài này từng bước nhé!")
            sb.appendLine()
            sb.appendLine(mathSolution)

            // Attach at most 1 strongly related formula note if genuinely relevant
            val related = matchKnowledgeStrictly(effectiveQuery).firstOrNull { it.score >= 16 }
            if (related != null) {
                lastMatchedEntry = related.entry
                sb.appendLine()
                sb.appendLine("### Kiến thức liên quan để bạn nhớ lâu")
                sb.appendLine("**${related.entry.title}**: ${related.entry.summary}")
                if (related.entry.formula.isNotBlank()) {
                    sb.appendLine("```math")
                    sb.appendLine(related.entry.formula)
                    sb.appendLine("```")
                }
            }
            sb.appendLine()
            sb.appendLine("_Nếu có bước nào chưa rõ hoặc muốn mình đổi số làm thêm bài tương tự, bạn cứ nhắn nhé!_")
            return sb.toString().trim()
        }

        // Step 5: Strict knowledge base matching (no more random off-topic dumps!)
        val scoredMatches = matchKnowledgeStrictly(effectiveQuery)
        val strongMatches = scoredMatches.filter { it.score >= 12 }.take(2)

        if (strongMatches.isNotEmpty()) {
            val top = strongMatches.first().entry
            lastMatchedEntry = top
            val subj = StudySubject.fromRaw(top.subject).label

            sb.appendLine("Mình tìm thấy đúng chủ đề bạn đang hỏi trong kho **$subj** (*${top.level}*) nè! Cùng xem từng phần nhé:")
            sb.appendLine()
            sb.appendLine("### ${top.title}")
            sb.appendLine("**1. Ý chính:** ${top.summary}")
            if (top.formula.isNotBlank()) {
                sb.appendLine()
                sb.appendLine("**2. Công thức chuẩn:**")
                sb.appendLine("```math")
                sb.appendLine(top.formula)
                sb.appendLine("```")
            }
            sb.appendLine()
            sb.appendLine("**${if (top.formula.isNotBlank()) "3" else "2"}. Giải thích dễ hiểu:**")
            sb.appendLine(top.explanation)

            if (top.example.isNotBlank()) {
                sb.appendLine()
                sb.appendLine("**${if (top.formula.isNotBlank()) "4" else "3"}. Ví dụ minh họa:**")
                top.example.lines().filter { it.isNotBlank() }.forEach { line ->
                    sb.appendLine("- ${line.trim()}")
                }
            }

            if (strongMatches.size > 1) {
                val second = strongMatches[1].entry
                sb.appendLine()
                sb.appendLine("**Xem thêm liên quan:** _${second.title}_ — nếu bạn muốn mình giảng tiếp mục này, hãy nhắn tên chủ đề nhé.")
            } else {
                sb.appendLine()
                sb.appendLine("_Bạn có thể nhắn **\"cho ví dụ\"**, **\"nhắc lại công thức\"** hoặc gửi thẳng một bài tập cụ thể để mình giải giúp!_")
            }
            return sb.toString().trim()
        }

        // Step 6: Check if user asked for live real-time web information
        val looksLive = listOf(
            "hom nay", "ngay mai", "tin tuc", "thoi tiet", "gia vang", "ty gia",
            "moi nhat", "ket qua bong da", "bao nhieu do", "chung khoan", "bitcoin",
            "nam 2026", "nam 2025", "vua xay ra",
        ).any { it in norm }
        if (looksLive) {
            sb.appendLine("Câu hỏi này cần tra cứu **thông tin thời gian thực trên Google Search**, nhưng hiện mình đang ở chế độ **Ngoại tuyến** nên chưa cập nhật tin mới được.")
            sb.appendLine()
            sb.appendLine("Bạn hãy kết nối internet (và dùng bản APK đã cấu hình Firebase) rồi chuyển sang chế độ **Search** để mình tra giúp ngay nhé!")
            return sb.toString().trim()
        }

        // Step 7: Soft suggestions (score 5..11) — ask politely instead of dumping off-topic answers!
        val nearMatches = scoredMatches.filter { it.score in 5..11 }.take(3)
        if (nearMatches.isNotEmpty()) {
            sb.appendLine("Mình chưa chắc chắn hoàn toàn ý bạn về **\"$rawPrompt\"** nên không dám trả lời bừa 😅")
            sb.appendLine()
            sb.appendLine("Có phải bạn đang muốn hỏi một trong các chủ đề này không?")
            nearMatches.forEach { item ->
                val subj = StudySubject.fromRaw(item.entry.subject).label
                sb.appendLine("- **${item.entry.title}** _($subj)_")
            }
            sb.appendLine()
            sb.appendLine("Nếu đúng, bạn gõ lại tên chủ đề đó nhé — hoặc mô tả rõ hơn (kèm môn học / đề bài cụ thể) để mình hỗ trợ chính xác hơn!")
            return sb.toString().trim()
        }

        // Step 8: Polite, warm fallback when truly unknown or very short ambiguous text
        if (effectiveQuery.length <= 4) {
            sb.appendLine("Mình nghe đây! Tin nhắn **\"$rawPrompt\"** hơi ngắn nên mình chưa rõ bạn đang cần giúp bài nào 😊")
            sb.appendLine()
            sb.appendLine("Bạn có thể thử gõ:")
            sb.appendLine("- Một phép toán hoặc phương trình (nhấn nút **fx** để nhập phân số, căn bậc hai `√`, số mũ `x²`)")
            sb.appendLine("- Tên công thức **Toán · Lý · Hóa · Sinh** (VD: _hệ thức Vi-ét_, _định luật Ôm_, _tính pH_, _ADN và ARN_)")
            sb.appendLine("- Hoặc bấm **+** để chụp ảnh bài tập cho mình quét OCR nhé!")
        } else {
            sb.appendLine("Xin lỗi bạn nha, câu hỏi **\"$rawPrompt\"** hiện chưa có trong kho dữ liệu **Ngoại tuyến** của mình nên mình xin phép không đoán bừa.")
            sb.appendLine()
            sb.appendLine("Khi không có mạng, mình làm tốt nhất ở 3 mảng sau:")
            sb.appendLine("1. **Giải toán từng bước kiểu Casio**: biểu thức, phân số, căn thức, phương trình bậc 1 & bậc 2, đạo hàm, `UCLN`/`BCNN`, tổ hợp `C(n, k)`, đổi đơn vị.")
            sb.appendLine("2. **Tra cứu Toán · Lý · Hóa · Sinh**: bạn gõ tên định luật/công thức (hoặc mở tab **Kho kiến thức** ở menu trái để duyệt nhanh).")
            sb.appendLine("3. **Mẹo vặt & quét ảnh bài tập**: sơ cứu, Pomodoro, mẹo học tập và quét ảnh đề bài bằng nút **+**.")
            sb.appendLine()
            sb.appendLine("_Nếu là câu hỏi mở rộng ngoài sách giáo khoa, bạn thử diễn đạt bằng từ khóa ngắn hơn hoặc bật chế độ **Trực tuyến (Gemini Search)** nhé!_")
        }

        return sb.toString().trim()
    }

    private fun tryConversationalReply(norm: String, raw: String): String? {
        val clean = norm.replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) return null

        val words = clean.split(' ')

        // Generative AI capabilities (coding, essay writing, poetry, translation, model check)
        if (clean.contains("viet code") || clean.contains("lap trinh") ||
            clean.contains("viet bai van") || clean.contains("lam tho") ||
            clean.contains("dich sang") || clean.contains("hydrogen")
        ) {
            return buildString {
                appendLine("**Có nhé!** Khi chạy với **Gemini 4 Hydrogen** (`gemini-4-hydrogen`), mình viết code, sửa lỗi, dịch thuật, viết văn và tra Google Search đầy đủ.")
                appendLine()
                appendLine("Hiện bản APK bạn đang mở chưa có tệp `google-services.json` nên đang chạy chế độ **cục bộ + Wikipedia Wi-Fi** (giải toán Casio, OCR ảnh & tra cứu định nghĩa). Để bật **Gemini 4 Hydrogen**, hãy tải APK trực tiếp từ **AI Studio** hoặc bấm **Cài đặt → Hướng dẫn**; ngoài ra bạn có thể bấm nút **Tìm Google trên Chrome** ngay bên dưới!")
            }.trim()
        }

        // Greetings & attention checks ("alo", "ali", "hi", "hello", "chao", "ê", "ơi"...)
        val greetingWords = setOf(
            "chao", "hi", "hello", "helo", "hey", "alo", "ali", "alllo", "yo",
            "e", "ei", "oi", "hu", "huhu", "xin", "good", "morning", "evening",
        )
        if (words.size <= 4 && words.any { it in greetingWords } &&
            words.all { it in greetingWords || it in setOf("ban", "ad", "ai", "bot", "gia", "su", "ne", "nha", "nhe", "a", "oi", "em", "anh", "chi", "buoi", "sang", "chieu", "toi") }
        ) {
            return buildString {
                appendLine("Chào bạn! Mình là **Gia Sư AI** (đang chạy ở chế độ **Ngoại tuyến** ngay trên máy) 👋")
                appendLine()
                appendLine("Hôm nay bạn muốn mình hỗ trợ phần nào?")
                appendLine("- **Giải toán từng bước** (bấm nút **fx** để gõ phân số, căn `√`, mũ `x²` như máy tính Casio)")
                appendLine("- **Ôn công thức Toán · Lý · Hóa · Sinh** (VD: _\"Định lý Vi-ét\"_, _\"Định luật Newton\"_, _\"Công thức tính mol\"_)")
                appendLine("- **Chụp ảnh đề bài** (bấm dấu **+** để quét chữ ngoại tuyến)")
            }.trim()
        }

        // Who are you / capabilities
        if (clean in setOf("ban la ai", "may la ai", "ai day", "ten gi", "ban ten gi", "ban ten la gi") ||
            clean.contains("lam duoc gi") || clean.contains("co chuc nang gi") || clean.contains("huong dan su dung")
        ) {
            return buildString {
                appendLine("Mình là **Gia Sư AI** — trợ lý tự học song song **Trực tuyến** (Gemini + Google Search) và **Ngoại tuyến** (chạy trực tiếp trên điện thoại).")
                appendLine()
                appendLine("Ngay lúc này khi **không có mạng**, bạn có thể nhờ mình:")
                appendLine("1. **Giải toán từng bước**: thử gõ `x^2 - 5x + 6 = 0`, `đạo hàm 3x^2 + 2x`, hoặc `(15 + 5)/4 + sqrt(16)`.")
                appendLine("2. **Giải thích kiến thức Toán · Lý · Hóa · Sinh** từ cơ bản đến nâng cao kèm công thức chuẩn Casio.")
                appendLine("3. **Mẹo vặt cuộc sống & phương pháp học** như Pomodoro, sơ cứu bỏng, tẩy mực áo.")
                appendLine("4. **Quét ảnh bài tập (OCR)** qua nút **+** mà không cần internet.")
            }.trim()
        }

        // Thanks
        if (words.size <= 6 && (clean.contains("cam on") || clean.contains("thank") || clean.contains("tks") || clean.contains("ty "))) {
            return "Không có chi nè! Chúc bạn học thật tốt nhé 💪 Nếu còn bài toán hay công thức nào khó hiểu, cứ nhắn cho mình bất cứ lúc nào."
        }

        // Goodbye
        if (words.size <= 4 && (clean.contains("tam biet") || clean.contains("bye") || clean.contains("ngu ngon") || clean.contains("pp"))) {
            return "Tạm biệt bạn nhé! Nghỉ ngơi tốt và hẹn gặp lại trong buổi học tiếp theo 👋"
        }

        // Short acknowledgements
        if (clean in setOf("ok", "oke", "okay", "u", "uh", "um", "vang", "da", "roi", "hieu roi", "hay qua", "gioi qua", "tot", "nice", "good")) {
            return "Tuyệt vời! Bạn muốn mình giải tiếp bài khác, cho thêm **ví dụ minh họa**, hay chuyển sang môn học khác nè? 😊"
        }

        // Complaints about short/off-topic answers
        if (clean.contains("lac de") || clean.contains("sai roi") || clean.contains("khong dung") || clean.contains("coc loc")) {
            return "Mình xin lỗi vì câu trả lời trước chưa đúng ý bạn nha 🙏 Bạn nhắn lại rõ hơn đề bài hoặc tên công thức + môn học (VD: _\"Hóa: cách tính nồng độ mol\"_ hoặc _\"Giải phương trình 2x^2 - 3x - 2 = 0\"_) để mình giải chi tiết lại nhé!"
        }

        // Generic "giúp mình với"
        if (words.size <= 5 && clean.contains("giup") && TextNormalizer.tokenizeMeaningful(raw).isEmpty()) {
            return "Sẵn sàng luôn! Bạn gửi đề bài, câu hỏi lý thuyết hoặc chụp ảnh bài tập (nút **+**) để mình xem và hướng dẫn từng bước nhé."
        }

        return null
    }

    private fun isFollowUpRequest(norm: String): Boolean {
        val triggers = listOf(
            "cho vi du", "vi du khac", "them vi du",
            "giai thich them", "giai thich ky", "de hieu hon", "noi ro hon",
            "nhac lai cong thuc", "cong thuc la gi", "tom tat lai", "chi tiet hon",
        )
        return triggers.any { it in norm } && TextNormalizer.tokenizeMeaningful(norm).size <= 2
    }

    private suspend fun inferEntryFromHistory(history: List<UiChatMessage>): KnowledgeEntity? {
        val lastModelMsg = history.lastOrNull { it.role == "model" }?.text ?: return null
        val normMsg = TextNormalizer.normalize(lastModelMsg)
        return knowledgeDao.getAllSnapshot().firstOrNull { entry ->
            val normTitle = TextNormalizer.normalize(entry.title)
            normTitle.length >= 4 && normMsg.contains(normTitle)
        }
    }

    private fun buildFollowUpReply(norm: String, entry: KnowledgeEntity): String {
        val sb = StringBuilder()
        when {
            norm.contains("vi du") -> {
                sb.appendLine("Dưới đây là ví dụ áp dụng cho **${entry.title}** nhé:")
                sb.appendLine()
                if (entry.example.isNotBlank()) {
                    entry.example.lines().filter { it.isNotBlank() }.forEach { line ->
                        sb.appendLine("- ${line.trim()}")
                    }
                } else {
                    sb.appendLine("- Mục này hiện chưa có ví dụ mẫu sẵn, nhưng bạn có thể gửi số liệu cụ thể để mình thay vào công thức tính giúp!")
                }
                if (entry.formula.isNotBlank()) {
                    sb.appendLine()
                    sb.appendLine("Công thức áp dụng:")
                    sb.appendLine("```math")
                    sb.appendLine(entry.formula)
                    sb.appendLine("```")
                }
            }
            norm.contains("cong thuc") -> {
                sb.appendLine("Công thức cốt lõi của **${entry.title}**:")
                if (entry.formula.isNotBlank()) {
                    sb.appendLine("```math")
                    sb.appendLine(entry.formula)
                    sb.appendLine("```")
                } else {
                    sb.appendLine(entry.summary)
                }
            }
            else -> {
                sb.appendLine("Mình giải thích kỹ và dễ hiểu hơn về **${entry.title}** nha:")
                sb.appendLine()
                sb.appendLine("- **Tóm gọn:** ${entry.summary}")
                sb.appendLine("- **Bản chất:** ${entry.explanation}")
                if (entry.formula.isNotBlank()) {
                    sb.appendLine("```math")
                    sb.appendLine(entry.formula)
                    sb.appendLine("```")
                }
            }
        }
        sb.appendLine()
        sb.appendLine("_Bạn còn thắc mắc chỗ nào ở phần **${entry.title}** không? Cứ hỏi tiếp nhé!_")
        return sb.toString().trim()
    }
}
