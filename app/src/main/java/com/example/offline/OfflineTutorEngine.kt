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
    val userCustomEntries: Flow<List<KnowledgeEntity>> = knowledgeDao.observeUserCustom()

    data class LocalAnswer(
        val text: String,
        val usedCustomData: Boolean = false,
    )

    @Volatile
    private var lastMatchedEntry: KnowledgeEntity? = null

    private data class ScoredEntry(
        val entry: KnowledgeEntity,
        val score: Int,
        val matchedTokens: Int,
    )

    suspend fun ensureSeeded() {
        val seed = KnowledgeSeedData.buildEntries()
        if (knowledgeDao.countBuiltIn() < seed.size) {
            knowledgeDao.insertAll(seed)
        }
    }

    suspend fun saveUserEntries(entries: List<KnowledgeEntity>) {
        if (entries.isEmpty()) return
        knowledgeDao.insertAll(entries)
    }

    suspend fun deleteUserEntry(id: String) {
        knowledgeDao.deleteById(id)
    }

    suspend fun deleteAllUserEntries() {
        knowledgeDao.deleteAllUserCustom()
    }

    suspend fun getUserEntriesSnapshot(): List<KnowledgeEntity> =
        knowledgeDao.getUserCustomSnapshot()

    /**
     * Builds prioritized custom context (AI profile + top matched user-authored entries)
     * to inject into Online Gemini calls so user-written data leads answers everywhere.
     */
    suspend fun buildOnlineCustomContext(
        userPrompt: String,
        profile: com.example.data.model.CustomAiProfile,
    ): String {
        val userEntries = knowledgeDao.getUserCustomSnapshot()
        if (profile.isEmpty && userEntries.isEmpty()) return ""

        val matchedUser = if (userEntries.isNotEmpty() && userPrompt.isNotBlank()) {
            matchKnowledgeStrictly(userPrompt)
                .filter { it.entry.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX) && it.score >= 8 }
                .take(4)
                .map { it.entry }
        } else emptyList()

        // If user has only a few custom entries and none hit directly, skip noise unless <= 2 short ones
        val sb = StringBuilder()
        if (!profile.isEmpty) {
            sb.appendLine("### Hồ sơ & quy tắc AI của người dùng:")
            sb.appendLine(profile.toPromptContext())
        }
        if (matchedUser.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.appendLine()
            sb.appendLine("### Kiến thức riêng người dùng đã nạp (ưu tiên sử dụng khi trả lời):")
            matchedUser.forEach { e ->
                sb.appendLine("- **${e.title}** (${StudySubject.fromRaw(e.subject).label} · ${e.level}): ${e.summary}")
                if (e.formula.isNotBlank()) sb.appendLine("  Khung/Công thức: ${e.formula.replace("\n", " | ")}")
                if (e.explanation.isNotBlank() && e.explanation != e.summary) sb.appendLine("  Chi tiết: ${e.explanation}")
                if (e.example.isNotBlank()) sb.appendLine("  Ví dụ/Dẫn chứng: ${e.example}")
            }
        }
        return sb.toString().trim()
    }

    /**
     * Returns an instant local answer ONLY when the prompt is clearly:
     * 1. Casual Vietnamese greeting / thanks / goodbye / self-intro / custom AI memory check
     * 2. Contextual follow-up ("cho ví dụ", "giải thích kỹ hơn")
     * 3. A solvable math expression / equation / derivative / conversion
     * 4. A pasted poem/passage analysis request (LiteratureAnalyzerEngine)
     * 5. A user-authored custom entry match (score >= 12) or very strong built-in match (score >= 18)
     */
    suspend fun tryStrongLocalAnswerDetailed(
        userPrompt: String,
        history: List<UiChatMessage> = emptyList(),
        profile: com.example.data.model.CustomAiProfile = com.example.data.model.CustomAiProfile(),
    ): LocalAnswer? {
        ensureSeeded()
        val raw = userPrompt.trim()
        if (raw.isBlank()) return null
        val norm = TextNormalizer.normalize(raw)

        tryConversationalReply(norm, raw, profile)?.let { (reply, usedCustom) ->
            return LocalAnswer(reply, usedCustom)
        }

        if (isFollowUpRequest(norm)) {
            val contextEntry = lastMatchedEntry ?: inferEntryFromHistory(history)
            if (contextEntry != null) {
                return LocalAnswer(
                    buildFollowUpReply(norm, contextEntry),
                    usedCustomData = contextEntry.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX),
                )
            }
        }

        MathSolverEngine.trySolve(raw)?.let { mathSolution ->
            val text = buildString {
                appendLine("Chào bạn, mình cùng giải bài này từng bước nhé!")
                appendLine()
                appendLine(mathSolution)
                appendLine()
                appendLine("_Nếu có bước nào chưa rõ hoặc muốn đổi số làm thêm bài tương tự, bạn cứ nhắn nhé!_")
            }.trim()
            return LocalAnswer(text, usedCustomData = false)
        }

        LiteratureAnalyzerEngine.tryAnalyze(raw)?.let { litAnalysis ->
            return LocalAnswer(litAnalysis, usedCustomData = false)
        }

        val scored = matchKnowledgeStrictly(raw)
        val topCustom = scored.firstOrNull {
            it.entry.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX) && it.score >= 16
        }
        val top = topCustom ?: scored.firstOrNull { it.score >= 18 } ?: return null
        lastMatchedEntry = top.entry
        val isCustom = top.entry.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX)
        return LocalAnswer(
            text = formatEntryReply(top.entry, isCustom = isCustom, includeOnlineTip = true),
            usedCustomData = isCustom,
        )
    }

    suspend fun tryStrongLocalAnswer(
        userPrompt: String,
        history: List<UiChatMessage> = emptyList(),
    ): String? = tryStrongLocalAnswerDetailed(userPrompt, history)?.text

    private fun formatEntryReply(
        e: KnowledgeEntity,
        isCustom: Boolean,
        includeOnlineTip: Boolean,
    ): String {
        val subj = StudySubject.fromRaw(e.subject).label
        val isLiterature = e.subject == StudySubject.VAN.name
        val hasMiddleBlock = e.formula.isNotBlank()
        return buildString {
            if (isCustom) {
                appendLine("Mình trả lời theo **dữ liệu riêng bạn đã nạp** (**$subj** · _${e.level}_):")
            } else {
                appendLine("Mình tìm thấy đúng chuyên đề **$subj** (*${e.level}*) cho bạn nè:")
            }
            appendLine()
            appendLine("### ${e.title}")
            appendLine("**1. ${if (isLiterature) "Khái quát" else "Ý chính"}:** ${e.summary}")
            if (hasMiddleBlock) {
                appendLine()
                if (isLiterature || e.subject == StudySubject.MEO_VAT.name || e.subject == StudySubject.KHAC.name) {
                    appendLine("**2. ${if (isLiterature) "Dàn ý & luận điểm trọng tâm" else "Khung ghi nhớ"}:**")
                    e.formula.lines().filter { it.isNotBlank() }.forEach { line ->
                        appendLine("> ${line.trim()}")
                    }
                } else {
                    appendLine("**2. Công thức chuẩn:**")
                    appendLine("```math")
                    appendLine(e.formula)
                    appendLine("```")
                }
            }
            appendLine()
            appendLine("**${if (hasMiddleBlock) "3" else "2"}. ${if (isLiterature) "Phân tích & giá trị nổi bật" else "Giải thích dễ hiểu"}:**")
            appendLine(e.explanation)
            if (e.example.isNotBlank()) {
                appendLine()
                appendLine("**${if (hasMiddleBlock) "4" else "3"}. ${if (isLiterature) "Dẫn chứng tiêu biểu" else "Ví dụ minh họa"}:**")
                e.example.lines().filter { it.isNotBlank() }.forEach { line ->
                    appendLine("- ${line.trim()}")
                }
            }
            if (includeOnlineTip) {
                appendLine()
                appendLine(
                    if (isLiterature)
                        "_Bạn có thể dán trực tiếp 1 **đoạn thơ/đoạn văn** để mình nhận diện thể thơ, biện pháp tu từ và lập dàn ý phân tích ngay!_"
                    else
                        "_Bạn có thể nhắn **\"cho ví dụ\"** hoặc nạp thêm ghi chú riêng trong **Kho kiến thức → Nạp code AI** nha!_"
                )
            }
        }.trim()
    }

    /**
     * Used by the Knowledge Screen manual search bar (supports quick prefix/substring lookup).
     */
    suspend fun searchKnowledge(
        query: String,
        subjectFilter: StudySubject? = null,
        onlyCustom: Boolean = false,
    ): List<KnowledgeEntity> {
        ensureSeeded()
        val entries = knowledgeDao.getAllSnapshot()
            .let { list ->
                if (!onlyCustom) list else list.filter { it.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX) }
            }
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

            // Prioritize user-authored custom entries whenever there is a genuine match
            if (score >= 6 && entry.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX)) {
                score += 12
            }

            if (score > 0) ScoredEntry(entry, score, matchedCount) else null
        }.sortedByDescending { it.score }
    }

    private fun detectSubjectHint(norm: String): StudySubject? = when {
        listOf("toan", "phuong trinh", "dao ham", "tich phan", "luong giac", "hinh hoc", "xac suat", "logarit").any { it in norm } ->
            StudySubject.TOAN
        listOf(
            "ngu van", "mon van", "van hoc", "phan tich", "bai tho", "doan tho", "kho tho",
            "tac pham", "nhan vat", "tu tu", "nghi luan", "dan y", "the tho", "luc bat", "ptbd",
        ).any { it in norm } ->
            StudySubject.VAN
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
        profile: com.example.data.model.CustomAiProfile = com.example.data.model.CustomAiProfile(),
    ): String = answerOfflineDetailed(context, userPrompt, attachment, history, profile).text

    suspend fun answerOfflineDetailed(
        context: Context,
        userPrompt: String,
        attachment: PendingAttachment? = null,
        history: List<UiChatMessage> = emptyList(),
        profile: com.example.data.model.CustomAiProfile = com.example.data.model.CustomAiProfile(),
    ): LocalAnswer {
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
                    return LocalAnswer(sb.toString().trim(), usedCustomData = false)
                }
            }
        }

        val norm = TextNormalizer.normalize(effectiveQuery)

        // Step 2: Try friendly conversational intents BEFORE math/knowledge lookup (when no image attached)
        if (attachment == null) {
            tryConversationalReply(norm, rawPrompt, profile)?.let { (reply, usedCustom) ->
                return LocalAnswer(reply, usedCustom)
            }
        }

        // Step 3: Try contextual follow-up ("cho ví dụ", "giải thích kỹ hơn", "công thức là gì"...)
        if (attachment == null && isFollowUpRequest(norm)) {
            val contextEntry = lastMatchedEntry ?: inferEntryFromHistory(history)
            if (contextEntry != null) {
                return LocalAnswer(
                    buildFollowUpReply(norm, contextEntry),
                    usedCustomData = contextEntry.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX),
                )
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
            return LocalAnswer(sb.toString().trim(), usedCustomData = false)
        }

        // Step 4.5: On-device Literature poem/passage analyzer (poetic form + devices + outline)
        LiteratureAnalyzerEngine.tryAnalyze(effectiveQuery)?.let { litAnalysis ->
            sb.append(litAnalysis)
            return LocalAnswer(sb.toString().trim(), usedCustomData = false)
        }

        // Step 5: Strict knowledge base matching (prioritizing user-authored entries!)
        val scoredMatches = matchKnowledgeStrictly(effectiveQuery)
        val strongMatches = scoredMatches.filter { it.score >= 12 }.take(2)

        if (strongMatches.isNotEmpty()) {
            val top = strongMatches.first().entry
            lastMatchedEntry = top
            val isCustom = top.id.startsWith(com.example.data.local.USER_KNOWLEDGE_ID_PREFIX)

            sb.append(formatEntryReply(top, isCustom = isCustom, includeOnlineTip = false))

            if (strongMatches.size > 1) {
                val second = strongMatches[1].entry
                sb.appendLine()
                sb.appendLine()
                sb.appendLine("**Xem thêm liên quan:** _${second.title}_ — nếu bạn muốn mình giảng tiếp mục này, hãy nhắn tên chủ đề nhé.")
            } else {
                sb.appendLine()
                sb.appendLine()
                sb.appendLine(
                    if (top.subject == StudySubject.VAN.name)
                        "_Bạn có thể dán trực tiếp một **đoạn thơ/đoạn văn** để mình phân tích thể thơ, biện pháp tu từ và gợi ý dàn ý 3 phần!_"
                    else
                        "_Bạn có thể nhắn **\"cho ví dụ\"**, **\"nhắc lại công thức\"** hoặc gửi thẳng một bài tập cụ thể để mình giải giúp!_"
                )
            }
            return LocalAnswer(sb.toString().trim(), usedCustomData = isCustom)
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
            sb.appendLine("Bạn hãy kết nối internet rồi chuyển sang chế độ **Search** để mình tra giúp ngay nhé!")
            return LocalAnswer(sb.toString().trim(), usedCustomData = false)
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
            sb.appendLine("Nếu đúng, bạn gõ lại tên chủ đề đó nhé — hoặc bạn có thể tự dạy chủ đề này cho mình trong **Kho kiến thức → Nạp code AI**!")
            return LocalAnswer(sb.toString().trim(), usedCustomData = false)
        }

        // Step 8: Polite, warm fallback when truly unknown or very short ambiguous text
        if (effectiveQuery.length <= 4) {
            sb.appendLine("Mình nghe đây! Tin nhắn **\"$rawPrompt\"** hơi ngắn nên mình chưa rõ bạn đang cần giúp bài nào 😊")
            sb.appendLine()
            sb.appendLine("Bạn có thể thử gõ:")
            sb.appendLine("- Một phép toán hoặc phương trình (nhấn nút **fx** để nhập phân số, căn `√`, số mũ `x²`)")
            sb.appendLine("- Tên tác phẩm **Ngữ văn** hoặc dán 1 đoạn thơ để phân tích (VD: _Tây Tiến_, _Truyện Kiều_, _12 biện pháp tu từ_)")
            sb.appendLine("- Tên công thức **Toán · Lý · Hóa · Sinh** hoặc tự nạp dữ liệu riêng bằng **Nạp code AI**")
        } else {
            sb.appendLine("Xin lỗi bạn nha, câu hỏi **\"$rawPrompt\"** hiện chưa có trong kho dữ liệu **Ngoại tuyến** của mình nên mình xin phép không đoán bừa.")
            sb.appendLine()
            sb.appendLine("Khi không có mạng, mình làm tốt nhất ở 4 mảng sau:")
            sb.appendLine("1. **Giải toán từng bước kiểu Casio**: biểu thức, phân số, căn thức, phương trình bậc 1 & 2, đạo hàm, `UCLN`/`BCNN`, tổ hợp `C(n, k)`, đổi đơn vị.")
            sb.appendLine("2. **Phân tích Ngữ văn THCS & THPT**: 30 tác phẩm & kỹ năng làm văn, plus tự nhận diện thể thơ & biện pháp tu từ khi bạn dán đoạn thơ.")
            sb.appendLine("3. **Tra cứu Toán · Lý · Hóa · Sinh & Mẹo vặt** (mở tab **Kho kiến thức** để xem đủ 88+ chuyên đề).")
            sb.appendLine("4. **Dữ liệu bạn tự nạp bằng Code**: vào **Kho kiến thức → Nạp code AI** để dạy mình thêm bất kỳ bài học nào bằng JSON hoặc Markdown!")
        }

        return LocalAnswer(sb.toString().trim(), usedCustomData = false)
    }

    private fun tryConversationalReply(
        norm: String,
        raw: String,
        profile: com.example.data.model.CustomAiProfile = com.example.data.model.CustomAiProfile(),
    ): Pair<String, Boolean>? {
        val clean = norm.replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) return null

        val words = clean.split(' ')
        val aiName = profile.name.ifBlank { "Gia Sư AI" }

        // User asks what the AI remembers from their custom @ai profile
        if (
            clean.contains("nho gi ve minh") || clean.contains("nho gi ve toi") ||
            clean.contains("thong tin cua minh") || clean.contains("ho so ai") ||
            clean.contains("quy tac cua ban")
        ) {
            return if (!profile.isEmpty) {
                buildString {
                    appendLine("Đây là **hồ sơ & thông tin riêng** bạn đã nạp cho mình:")
                    appendLine()
                    appendLine(profile.toPromptContext())
                    appendLine()
                    appendLine("_Bạn có thể cập nhật bất cứ lúc nào trong **Kho kiến thức → Nạp code AI** nhé!_")
                }.trim() to true
            } else {
                "Bạn chưa nạp thông tin riêng nào cho mình. Hãy vào **Menu (☰) → Kho kiến thức → Nạp code AI** và dùng khối `@ai` (Markdown) hoặc `ai_profile` (JSON) để dạy mình tên, phong cách trả lời và ghi nhớ riêng của bạn nhé!" to false
            }
        }

        // Generative AI capabilities (coding, essay writing, poetry, translation, model check)
        if (clean.contains("viet code") || clean.contains("lap trinh") ||
            clean.contains("viet bai van") || clean.contains("lam tho") ||
            clean.contains("dich sang") || clean.contains("hydrogen")
        ) {
            return (buildString {
                appendLine("**Có nhé!** Ngoài chế độ **Gemini 4 Hydrogen** khi có Billing trực tuyến, bạn còn có thể **tự viết code JSON hoặc Markdown** để nạp thêm kiến thức và thông tin riêng cho mình ngay trong **Kho kiến thức → Nạp code AI** (có sẵn hướng dẫn & mẫu 1 chạm).")
                appendLine()
                appendLine("Còn về **Ngữ văn**, bạn có thể hỏi dàn ý nghị luận, phân tích tác phẩm THCS/THPT hoặc **dán trực tiếp 1 đoạn thơ/văn** để mình nhận diện thể thơ & biện pháp tu từ ngay trên máy!")
            }.trim() to false)
        }

        // Greetings & attention checks ("alo", "ali", "hi", "hello", "chao", "ê", "ơi"...)
        val greetingWords = setOf(
            "chao", "hi", "hello", "helo", "hey", "alo", "ali", "alllo", "aloo", "alooo", "yo",
            "e", "ei", "oi", "hu", "huhu", "xin", "good", "morning", "evening",
        )
        if (words.size <= 4 && words.any { it in greetingWords } &&
            words.all { it in greetingWords || it in setOf("ban", "ad", "ai", "bot", "gia", "su", "ne", "nha", "nhe", "a", "oi", "em", "anh", "chi", "buoi", "sang", "chieu", "toi") }
        ) {
            return (buildString {
                appendLine("Chào bạn! Mình là **$aiName** 👋")
                if (profile.style.isNotBlank()) {
                    appendLine("_Phong cách đang áp dụng: ${profile.style}_")
                }
                appendLine()
                appendLine("Hôm nay bạn muốn mình hỗ trợ phần nào?")
                appendLine("- **Giải toán Casio từng bước** (bấm nút **fx** để gõ phân số, căn `√`, mũ `x²`)")
                appendLine("- **Phân tích Ngữ văn THCS & THPT** (hỏi tên tác phẩm hoặc dán đoạn thơ cần tìm biện pháp tu từ)")
                appendLine("- **Ôn Toán · Lý · Hóa · Sinh & dữ liệu tự nạp** (vào **Kho kiến thức → Nạp code AI** để dạy thêm cho mình)")
            }.trim() to !profile.isEmpty)
        }

        // Who are you / capabilities
        if (clean in setOf("ban la ai", "may la ai", "ai day", "ten gi", "ban ten gi", "ban ten la gi") ||
            clean.contains("lam duoc gi") || clean.contains("co chuc nang gi") || clean.contains("huong dan su dung")
        ) {
            return (buildString {
                appendLine("Mình là **$aiName** — trợ lý tự học song song **Trực tuyến** và **Ngoại tuyến** ngay trên điện thoại.")
                appendLine()
                appendLine("Bạn có thể nhờ mình:")
                appendLine("1. **Giải toán từng bước**: `x^2 - 5x + 6 = 0`, `đạo hàm 3x^2 + 2x`, `(15 + 5)/4 + sqrt(16)`.")
                appendLine("2. **Phân tích Ngữ văn THCS & THPT**: tác phẩm trọng tâm, dàn ý nghị luận, nhận diện thể thơ & 12 biện pháp tu từ.")
                appendLine("3. **Tra cứu Toán · Lý · Hóa · Sinh & Mẹo vặt** (88+ chuyên đề có sẵn).")
                appendLine("4. **Học từ code của bạn**: tự nạp gói JSON/Markdown trong **Kho kiến thức → Nạp code AI**.")
            }.trim() to !profile.isEmpty)
        }

        // Thanks
        if (words.size <= 6 && (clean.contains("cam on") || clean.contains("thank") || clean.contains("tks") || clean.contains("ty "))) {
            return ("Không có chi nè! Chúc bạn học thật tốt nhé 💪 Nếu còn bài toán, đoạn thơ hay kiến thức nào khó hiểu, cứ nhắn cho mình bất cứ lúc nào." to false)
        }

        // Goodbye
        if (words.size <= 4 && (clean.contains("tam biet") || clean.contains("bye") || clean.contains("ngu ngon") || clean.contains("pp"))) {
            return ("Tạm biệt bạn nhé! Nghỉ ngơi tốt và hẹn gặp lại trong buổi học tiếp theo 👋" to false)
        }

        // Short acknowledgements
        if (clean in setOf("ok", "oke", "okay", "u", "uh", "um", "vang", "da", "roi", "hieu roi", "hay qua", "gioi qua", "tot", "nice", "good")) {
            return ("Tuyệt vời! Bạn muốn mình giải tiếp bài khác, cho thêm **ví dụ minh họa**, hay phân tích một tác phẩm **Ngữ văn** nè? 😊" to false)
        }

        // Complaints about short/off-topic answers
        if (clean.contains("lac de") || clean.contains("sai roi") || clean.contains("khong dung") || clean.contains("coc loc")) {
            return ("Mình xin lỗi vì câu trả lời trước chưa đúng ý bạn nha 🙏 Bạn nhắn lại rõ hơn đề bài hoặc tên tác phẩm/công thức + môn học để mình trả lời chính xác hơn nhé!" to false)
        }

        // Generic "giúp mình với"
        if (words.size <= 5 && clean.contains("giup") && TextNormalizer.tokenizeMeaningful(raw).isEmpty()) {
            return ("Sẵn sàng luôn! Bạn gửi đề bài, đoạn thơ cần phân tích hoặc chụp ảnh bài tập (nút **+**) để mình xem và hướng dẫn từng bước nhé." to false)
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
